const path = require('path');
const fs = require('fs');
const { UserDB, ScanDB, NotificationDB, DEFAULT_PREFERENCES } = require('../database/db');
const { saveFileFromPath, saveBuffer, deleteScanStorage } = require('../storage/storage');
const aiPipeline = require('../services/aiPipeline');
const { generateScanReportHTML, saveScanReport } = require('../services/reportGenerator');

const scanController = {
  getStats: (req, res) => {
    try {
      const user = UserDB.findById(req.user.id);
      const role = user?.role || req.user.role || 'Patient';
      if (role === 'Doctor') {
        const scans = ScanDB.findClinicalForDoctor(req.user.id);
        return res.json({
          totalScans: scans.length,
          mriScans: scans.filter(s => s.scanType === 'MRI').length,
          xrayScans: scans.filter(s => s.scanType === 'X-Ray' || s.scanType === 'XRAY').length
        });
      }
      const stats = ScanDB.getStatsByUserId(req.user.id);
      res.json(stats);
    } catch (err) {
      res.status(500).json({ error: 'Failed to calculate scan statistics.' });
    }
  },

  getHistory: (req, res) => {
    try {
      const user = UserDB.findById(req.user.id);
      const role = user?.role || req.user.role || 'Patient';
      const scans = role === 'Doctor'
        ? ScanDB.findClinicalForDoctor(req.user.id)
        : ScanDB.findByUserId(req.user.id);
      res.json(scans);
    } catch (err) {
      console.error('[Scan History Error]:', err);
      res.status(500).json({ error: 'Failed to retrieve scan history archive.' });
    }
  },

  getScanDetails: (req, res) => {
    try {
      const user = UserDB.findById(req.user.id);
      const role = user?.role || req.user.role || 'Patient';
      const scan = ScanDB.findByIdAndUser(req.params.id, req.user.id, role);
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
    const reqStart = Date.now();
    try {
      if (!req.file) {
        return res.status(400).json({ error: 'please upload valid image' });
      }

      tempFilePath = req.file.path;
      const userScanType = req.body.scanType || null;
      const userBodyPart = req.body.bodyPart || null;

      const scanId = `scn_${Date.now()}_${Math.random().toString(36).substr(2, 6)}`;
      const fileExt = path.extname(req.file.originalname) || '.png';
      const originalFileName = `original${fileExt}`;

      const savedOriginalPath = saveFileFromPath(req.user.id, scanId, originalFileName, tempFilePath);

      const aiResult = await aiPipeline.processMedicalScan(savedOriginalPath, {
        scanType: userScanType,
        bodyPart: userBodyPart
      });

      if (!aiResult.isValidMedicalScan || aiResult.processingStatus === 'REJECTED' || aiResult.processingStatus === 'FAILED') {
        deleteScanStorage(req.user.id, scanId);
        const msg = aiResult.statusMessage || 'please upload valid image';
        return res.status(400).json({
          error: msg,
          statusMessage: msg,
          validationReason: aiResult.validationReason || null,
          processingStatus: aiResult.processingStatus || 'REJECTED'
        });
      }

      // Save genuinely generated Denoised PNG
      let denoisedUrl = null;
      if (aiResult.denoisedImage && aiResult.denoisedImage.startsWith('data:image')) {
        const b64Data = aiResult.denoisedImage.split(',')[1];
        const buffer = Buffer.from(b64Data, 'base64');
        saveBuffer(req.user.id, scanId, 'denoised.png', buffer);
        denoisedUrl = `/api/scans/${scanId}/file/denoised`;
      }

      // Save Grad-CAM Highlighted Overlay & Heatmap PNGs when applicable
      let highlightedUrl = null;
      if (aiResult.highlightedImage && aiResult.highlightedImage.startsWith('data:image')) {
        const b64Data = aiResult.highlightedImage.split(',')[1];
        saveBuffer(req.user.id, scanId, 'highlighted.png', Buffer.from(b64Data, 'base64'));
        highlightedUrl = `/api/scans/${scanId}/file/highlighted`;
      }

      let heatmapUrl = null;
      if (aiResult.heatmapImage && aiResult.heatmapImage.startsWith('data:image')) {
        const b64Data = aiResult.heatmapImage.split(',')[1];
        saveBuffer(req.user.id, scanId, 'heatmap.png', Buffer.from(b64Data, 'base64'));
        heatmapUrl = `/api/scans/${scanId}/file/heatmap`;
      }

      const owner = UserDB.findById(req.user.id);
      const processingTimeMs = aiResult.processingTimeMs ?? (Date.now() - reqStart);

      const scanRecord = ScanDB.create({
        id: scanId,
        userId: req.user.id,
        patientName: owner?.name || req.user.name,
        scanType: aiResult.scanType || 'MRI',
        detectedBodyPart: aiResult.bodyPart || 'Unknown',
        bodyPartConfidence: aiResult.bodyPartConfidence ?? 0.0,
        originalImageUrl: `/api/scans/${scanId}/file/original`,
        denoisedImageUrl: denoisedUrl,
        highlightedImageUrl: highlightedUrl,
        heatmapImageUrl: heatmapUrl,
        denoisingStatus: aiResult.denoisingStatus || (denoisedUrl ? 'COMPLETED' : 'FAILED'),
        denoisingError: aiResult.denoisingError || null,
        denoisingTimeMs: aiResult.denoisingTimeMs ?? null,
        processingTimeMs,
        localizationAvailable: Boolean(aiResult.localizationAvailable && highlightedUrl),
        localizationStatus: aiResult.localizationStatus || 'NOT_APPLICABLE',
        localizationMethod: aiResult.localizationMethod || 'NONE',
        localizationWarning: aiResult.localizationWarning || null,
        tumourStatus: aiResult.diseaseName || 'Analysis Complete',
        diseaseName: aiResult.diseaseName || 'Analysis Complete',
        tumourConfidence: aiResult.confidence ?? 0,
        confidence: aiResult.confidence ?? 0,
        classProbabilities: aiResult.classProbabilities || null,
        severity: aiResult.severity || 'Low',
        affectedRegion: aiResult.affectedRegion || 'N/A',
        psnr: aiResult.psnr ?? null,
        ssim: aiResult.ssim ?? null,
        reportUrl: `/api/scans/${scanId}/file/report`,
        processingStatus: aiResult.processingStatus || 'COMPLETED',
        notes: aiResult.statusMessage || ''
      });

      saveScanReport(scanRecord, owner || req.user);

      // Deliver event-driven notifications respecting user preferences
      const prefs = { ...DEFAULT_PREFERENCES, ...(owner?.preferences || {}) };
      if (prefs.notificationsEnabled !== false) {
        if (prefs.scanCompletionAlerts !== false) {
          NotificationDB.create({
            userId: req.user.id,
            type: 'SCAN_COMPLETE',
            scanId,
            title: 'Scan Processing Completed',
            message: `${scanRecord.detectedBodyPart} ${scanRecord.scanType} analysis completed: ${scanRecord.diseaseName} (${scanRecord.confidence}%). Denoising: ${scanRecord.denoisingStatus}.`
          });
        }
        if (prefs.reportAlerts !== false) {
          NotificationDB.create({
            userId: req.user.id,
            type: 'REPORT_READY',
            scanId,
            title: 'Diagnostic Report Available',
            message: `Clinical AI-assisted screening report for scan ${scanId} is ready to view and download.`
          });
        }
      }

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
      const user = UserDB.findById(req.user.id);
      const role = user?.role || req.user.role || 'Patient';
      const scan = ScanDB.findByIdAndUser(req.params.id, req.user.id, role);
      if (!scan) {
        return res.status(403).json({ error: 'Access denied or scan file not found.' });
      }

      const { fileType } = req.params;
      // Files live under the scan owner's storage directory
      const ownerId = scan.userId || req.user.id;
      const userStorageDir = path.join(__dirname, '../../storage/users', ownerId, 'scans', scan.id);

      if (fileType === 'report') {
        const reportPath = path.join(userStorageDir, 'report.html');
        if (fs.existsSync(reportPath)) {
          return res.sendFile(reportPath);
        } else {
          const owner = UserDB.findById(ownerId) || req.user;
          const html = generateScanReportHTML(scan, owner);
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
