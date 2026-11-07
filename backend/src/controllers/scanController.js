const path = require('path');
const fs = require('fs');
const { ScanDB } = require('../database/db');
const { saveFileFromPath, saveBuffer, deleteScanStorage } = require('../storage/storage');
const aiPipeline = require('../services/aiPipeline');
const { generateScanReportHTML, saveScanReport } = require('../services/reportGenerator');

const scanController = {
  getStats: (req, res) => {
    try {
      const stats = ScanDB.getStatsByUserId(req.user.id);
      res.json(stats);
    } catch (err) {
      res.status(500).json({ error: 'Failed to calculate scan statistics.' });
    }
  },

  getHistory: (req, res) => {
    try {
      const userScans = ScanDB.findByUserId(req.user.id);
      res.json(userScans);
    } catch (err) {
      console.error('[Scan History Error]:', err);
      res.status(500).json({ error: 'Failed to retrieve scan history archive.' });
    }
  },

  getScanDetails: (req, res) => {
    try {
      const scan = ScanDB.findByIdAndUser(req.params.id, req.user.id);
      if (!scan) {
        return res.status(404).json({ error: 'Scan record not found or access denied.' });
      }
      res.json(scan);
    } catch (err) {
      res.status(500).json({ error: 'Failed to retrieve scan record details.' });
    }
  },

  uploadScan: async (req, res) => {
    let tempFilePath = null;
    try {
      if (!req.file) {
        return res.status(400).json({ error: 'No medical scan image provided. Please select an image file.' });
      }

      tempFilePath = req.file.path;
      const userScanType = req.body.scanType || null;
      const userBodyPart = req.body.bodyPart || null;

      const scanId = `scn_${Date.now()}_${Math.random().toString(36).substr(2, 6)}`;
      const fileExt = path.extname(req.file.originalname) || '.png';
      const originalFileName = `original${fileExt}`;

      const savedOriginalPath = saveFileFromPath(req.user.id, scanId, originalFileName, tempFilePath);

      // Call Shared AI Pipeline
      const aiResult = await aiPipeline.processMedicalScan(savedOriginalPath, {
        scanType: userScanType,
        bodyPart: userBodyPart
      });

      // Pipeline Guard 1: Reject Non-Medical Images or Uncertain Scans
      if (!aiResult.isValidMedicalScan || aiResult.processingStatus === 'REJECTED' || aiResult.processingStatus === 'FAILED') {
        deleteScanStorage(req.user.id, scanId);
        return res.status(400).json({
          error: aiResult.statusMessage || 'Please upload a valid MRI or X-Ray image.',
          statusMessage: aiResult.statusMessage || 'Please upload a valid MRI or X-Ray image.',
          processingStatus: aiResult.processingStatus || 'REJECTED'
        });
      }

      // Step E: Save Denoised Image ONLY when genuinely enhanced
      let denoisedUrl = null;
      if (aiResult.denoisedImage && aiResult.denoisedImage.startsWith('data:image')) {
        const b64Data = aiResult.denoisedImage.split(',')[1];
        const buffer = Buffer.from(b64Data, 'base64');
        saveBuffer(req.user.id, scanId, 'denoised.png', buffer);
        denoisedUrl = `/api/scans/${scanId}/file/denoised`;
      }

      const scanRecord = ScanDB.create({
        id: scanId,
        userId: req.user.id,
        scanType: aiResult.scanType || 'MRI',
        detectedBodyPart: aiResult.bodyPart || 'Unknown',
        bodyPartConfidence: aiResult.bodyPartConfidence || 0.0,
        originalImageUrl: `/api/scans/${scanId}/file/original`,
        denoisedImageUrl: denoisedUrl,
        highlightedImageUrl: null,
        tumourStatus: aiResult.diseaseName || 'Analysis Complete',
        diseaseName: aiResult.diseaseName || 'Analysis Complete',
        tumourConfidence: aiResult.confidence || 0,
        confidence: aiResult.confidence || 0,
        classProbabilities: aiResult.classProbabilities || null,
        severity: aiResult.severity || 'Low',
        affectedRegion: aiResult.affectedRegion || 'N/A',
        localizationStatus: 'NOT_APPLICABLE',
        localizationMethod: 'NONE',
        psnr: aiResult.psnr || null,
        ssim: aiResult.ssim || null,
        reportUrl: `/api/scans/${scanId}/file/report`,
        processingStatus: aiResult.processingStatus || 'COMPLETED',
        notes: aiResult.statusMessage || ''
      });

      saveScanReport(scanRecord, req.user);
      res.status(201).json(scanRecord);
    } catch (err) {
      console.error('[Upload Scan Error]:', err);
      res.status(500).json({ error: err.message || 'Scan upload processing failed.' });
    } finally {
      if (tempFilePath && fs.existsSync(tempFilePath)) {
        try { fs.unlinkSync(tempFilePath); } catch (e) {}
      }
    }
  },

  getFile: (req, res) => {
    try {
      const scan = ScanDB.findByIdAndUser(req.params.id, req.user.id);
      if (!scan) {
        return res.status(403).json({ error: 'Access denied or scan file not found.' });
      }

      const { fileType } = req.params;
      const userStorageDir = path.join(__dirname, '../../storage/users', req.user.id, 'scans', scan.id);

      if (fileType === 'report') {
        const reportPath = path.join(userStorageDir, 'report.html');
        if (fs.existsSync(reportPath)) {
          return res.sendFile(reportPath);
        } else {
          const html = generateScanReportHTML(scan, req.user);
          return res.send(html);
        }
      }

      if (!fs.existsSync(userStorageDir)) {
        return res.status(404).json({ error: 'File directory not found.' });
      }

      const files = fs.readdirSync(userStorageDir);
      const targetFile = files.find(f => f.startsWith(fileType.toLowerCase()));

      if (!targetFile) {
        return res.status(404).json({ error: `File of type '${fileType}' not found.` });
      }

      const filePath = path.join(userStorageDir, targetFile);
      res.sendFile(filePath);
    } catch (err) {
      console.error('[File Download Error]:', err);
      res.status(500).json({ error: 'Failed to retrieve requested file.' });
    }
  },

  deleteScan: (req, res) => {
    try {
      const scanId = req.params.id;
      const deleted = ScanDB.delete(scanId, req.user.id);
      if (!deleted) {
        return res.status(404).json({ error: 'Scan record not found or access denied.' });
      }

      deleteScanStorage(req.user.id, scanId);
      res.json({ message: `Scan record ${scanId} deleted successfully.` });
    } catch (err) {
      res.status(500).json({ error: 'Failed to delete scan record.' });
    }
  }
};

module.exports = scanController;
