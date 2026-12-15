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
        return res.json(ScanDB.computeStats(scans));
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
      const clientRequestId = (req.headers['idempotency-key'] || req.body.clientRequestId || '').toString().trim() || null;
      if (clientRequestId) {
        const existingScan = ScanDB.findByRequestId(req.user.id, clientRequestId);
        if (existingScan) {
          return res.status(200).json(existingScan);
        }
      }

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

      const owner = UserDB.findById(req.user.id);
      const processingTimeMs = aiResult.processingTimeMs ?? (Date.now() - reqStart);

      if (aiResult.processingStatus === 'FAILED') {
        // Persist genuine processing failures cleanly for troubleshooting instead of silently losing the attempt
        const failedRecord = ScanDB.create({
          id: scanId,
          userId: req.user.id,
          clientRequestId,
          patientName: owner?.name || req.user.name,
          shareWithDoctor: owner?.preferences?.shareWithDoctor !== false,
          scanType: aiResult.scanType || userScanType || 'MRI',
          detectedBodyPart: aiResult.bodyPart || userBodyPart || 'Unspecified',
          originalImageUrl: `/api/scans/${scanId}/file/original`,
          denoisedImageUrl: null,
          denoisingStatus: 'FAILED',
          denoisingError: aiResult.statusMessage || 'AI service processing failed.',
          processingTimeMs,
          tumourStatus: 'Processing Failed',
          diseaseName: 'Processing Failed',
          confidence: 0,
          reportUrl: null,
          processingStatus: 'FAILED',
          errorMessage: aiResult.statusMessage || 'AI service processing failed.',
          notes: aiResult.statusMessage || 'AI service processing failed.'
        });
        return res.status(502).json({
          error: aiResult.statusMessage || 'AI scan processing failed. Saved failed scan record for troubleshooting.',
          statusMessage: aiResult.statusMessage || 'AI scan processing failed.',
          processingStatus: 'FAILED',
          scan: failedRecord
        });
      }

      if (!aiResult.isValidMedicalScan || aiResult.processingStatus === 'REJECTED') {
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

      const scanRecord = ScanDB.create({
        id: scanId,
        userId: req.user.id,
        clientRequestId,
        patientName: owner?.name || req.user.name,
        shareWithDoctor: owner?.preferences?.shareWithDoctor !== false,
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
        noiseLevel: aiResult.noiseLevel || null,
        inputNoiseSigma: aiResult.inputNoiseSigma ?? null,
        outputNoiseSigma: aiResult.outputNoiseSigma ?? null,
        noiseReductionPercent: aiResult.noiseReductionPercent ?? null,
        edgePreservationRatio: aiResult.edgePreservationRatio ?? null,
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

  syncScan: (req, res) => {
    const tempFiles = [];
    try {
      const files = req.files || {};
      const origFile = Array.isArray(files.original) ? files.original[0] : null;
      const denFile = Array.isArray(files.denoised) ? files.denoised[0] : null;
      const hiFile = Array.isArray(files.highlighted) ? files.highlighted[0] : null;
      [origFile, denFile, hiFile].forEach(f => {
        if (f && f.path) tempFiles.push(f.path);
      });

      const clientRequestId = (req.headers['idempotency-key'] || req.body.clientRequestId || req.body.reportId || '').toString().trim() || null;
      if (clientRequestId) {
        const existingScan = ScanDB.findByRequestId(req.user.id, clientRequestId) || ScanDB.findByIdAndUser(clientRequestId, req.user.id, req.user.role || 'Patient');
        if (existingScan) {
          return res.status(200).json(existingScan);
        }
      }

      const safeScanId = (req.body.reportId || `scn_${Date.now()}_${Math.random().toString(36).substr(2, 6)}`)
        .toString()
        .replace(/[^a-zA-Z0-9._-]/g, '_');
      if (ScanDB.findById(safeScanId)) {
        const owned = ScanDB.findByIdAndUser(safeScanId, req.user.id, req.user.role || 'Patient');
        if (owned) return res.status(200).json(owned);
        return res.status(409).json({ error: 'Scan ID conflict.' });
      }

      if (origFile) {
        const ext = path.extname(origFile.originalname || '') || '.png';
        saveFileFromPath(req.user.id, safeScanId, `original${ext}`, origFile.path);
      }

      let denoisedUrl = null;
      if (denFile) {
        saveFileFromPath(req.user.id, safeScanId, 'denoised.png', denFile.path);
        denoisedUrl = `/api/scans/${safeScanId}/file/denoised`;
      }

      let highlightedUrl = null;
      if (hiFile) {
        saveFileFromPath(req.user.id, safeScanId, 'highlighted.png', hiFile.path);
        highlightedUrl = `/api/scans/${safeScanId}/file/highlighted`;
      }

      const owner = UserDB.findById(req.user.id);
      const processingStatus = (req.body.processingStatus || 'COMPLETED').toString().toUpperCase() === 'FAILED' ? 'FAILED' : 'COMPLETED';
      const parsedConf = req.body.confidence !== undefined && req.body.confidence !== '' ? Number(req.body.confidence) : 0;
      const parsedPsnr = req.body.psnr !== undefined && req.body.psnr !== '' ? Number(req.body.psnr) : null;
      const parsedSsim = req.body.ssim !== undefined && req.body.ssim !== '' ? Number(req.body.ssim) : null;
      const parsedInSigma = req.body.inputNoiseSigma !== undefined && req.body.inputNoiseSigma !== '' ? Number(req.body.inputNoiseSigma) : null;
      const parsedOutSigma = req.body.outputNoiseSigma !== undefined && req.body.outputNoiseSigma !== '' ? Number(req.body.outputNoiseSigma) : null;
      const parsedNoiseRed = req.body.noiseReductionPercent !== undefined && req.body.noiseReductionPercent !== '' ? Number(req.body.noiseReductionPercent) : null;
      const parsedEdgeRatio = req.body.edgePreservationRatio !== undefined && req.body.edgePreservationRatio !== '' ? Number(req.body.edgePreservationRatio) : null;

      const scanRecord = ScanDB.create({
        id: safeScanId,
        userId: req.user.id,
        clientRequestId: clientRequestId || safeScanId,
        patientName: owner?.name || req.user.name,
        shareWithDoctor: owner?.preferences?.shareWithDoctor !== false,
        scanType: req.body.scanType || 'MRI',
        detectedBodyPart: req.body.bodyPart || 'Brain',
        bodyPartConfidence: req.body.bodyPartConfidence ? Number(req.body.bodyPartConfidence) : null,
        originalImageUrl: origFile ? `/api/scans/${safeScanId}/file/original` : null,
        denoisedImageUrl: denoisedUrl,
        highlightedImageUrl: highlightedUrl,
        denoisingStatus: req.body.denoisingStatus || (denoisedUrl ? 'COMPLETED' : 'FAILED'),
        denoisingError: req.body.errorMessage || null,
        processingTimeMs: req.body.processingTimeMs ? Number(req.body.processingTimeMs) : null,
        localizationAvailable: Boolean(highlightedUrl),
        localizationStatus: highlightedUrl ? 'GRAD_CAM' : 'NOT_APPLICABLE',
        localizationMethod: highlightedUrl ? 'Grad-CAM (Android TFLite)' : 'NONE',
        tumourStatus: req.body.predictionResult || 'Analysis Complete',
        diseaseName: req.body.predictionResult || 'Analysis Complete',
        tumourConfidence: Number.isFinite(parsedConf) ? parsedConf : 0,
        confidence: Number.isFinite(parsedConf) ? parsedConf : 0,
        severity: req.body.severity || 'Low',
        affectedRegion: req.body.brainRegion || 'Anatomical Region',
        psnr: Number.isFinite(parsedPsnr) ? parsedPsnr : null,
        ssim: Number.isFinite(parsedSsim) ? parsedSsim : null,
        noiseLevel: req.body.noiseLevel || null,
        inputNoiseSigma: Number.isFinite(parsedInSigma) ? parsedInSigma : null,
        outputNoiseSigma: Number.isFinite(parsedOutSigma) ? parsedOutSigma : null,
        noiseReductionPercent: Number.isFinite(parsedNoiseRed) ? parsedNoiseRed : null,
        edgePreservationRatio: Number.isFinite(parsedEdgeRatio) ? parsedEdgeRatio : null,
        reportUrl: processingStatus === 'COMPLETED' ? `/api/scans/${safeScanId}/file/report` : null,
        processingStatus,
        errorMessage: req.body.errorMessage || null,
        notes: req.body.notes || 'Synchronized from NeuroClean Android app'
      });

      if (processingStatus === 'COMPLETED') {
        saveScanReport(scanRecord, owner || req.user);
      }

      const prefs = { ...DEFAULT_PREFERENCES, ...(owner?.preferences || {}) };
      if (prefs.notificationsEnabled !== false && prefs.scanCompletionAlerts !== false && processingStatus === 'COMPLETED') {
        NotificationDB.create({
          userId: req.user.id,
          type: 'SCAN_COMPLETE',
          scanId: safeScanId,
          title: 'Scan Synchronized',
          message: `${scanRecord.detectedBodyPart} ${scanRecord.scanType} (${scanRecord.diseaseName}) synchronized from mobile workstation.`
        });
      }

      res.status(201).json(scanRecord);
    } catch (err) {
      console.error('[Sync Scan Error]:', err);
      res.status(500).json({ error: err.message || 'Scan sync failed.' });
    } finally {
      tempFiles.forEach(p => {
        if (p && fs.existsSync(p)) {
          try { fs.unlinkSync(p); } catch (e) {}
        }
      });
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
        if (req.query.download === '1' || req.query.download === 'true') {
          res.setHeader('Content-Disposition', `attachment; filename="NeuroClean_Report_${scan.id}.html"`);
        }
        const reportPath = path.join(userStorageDir, 'report.html');
        if (fs.existsSync(reportPath)) {
          return res.sendFile(reportPath);
        } else {
          const owner = UserDB.findById(ownerId) || req.user;
          const html = generateScanReportHTML(scan, owner);
          res.type('text/html');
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
