const fs = require('fs');
const path = require('path');

const DB_DIR = path.join(__dirname, '../../database');
const DB_FILE = path.join(DB_DIR, 'neuroclean.json');

if (!fs.existsSync(DB_DIR)) {
  fs.mkdirSync(DB_DIR, { recursive: true });
}

const DEFAULT_PREFERENCES = {
  themeMode: 'light', // 'light' | 'dark' | 'system'
  language: 'en', // 'en' | 'te' | 'hi'
  notificationsEnabled: true,
  scanCompletionAlerts: true,
  reportAlerts: true,
  generalAlerts: true,
  shareAnalytics: false,
  shareWithDoctor: true,
  encryptLocalCache: true
};

function loadDB() {
  if (fs.existsSync(DB_FILE)) {
    try {
      const data = fs.readFileSync(DB_FILE, 'utf8');
      const parsed = JSON.parse(data);
      return {
        users: Array.isArray(parsed.users) ? parsed.users : [],
        scans: Array.isArray(parsed.scans) ? parsed.scans : [],
        notifications: Array.isArray(parsed.notifications) ? parsed.notifications : [],
        feedback: Array.isArray(parsed.feedback) ? parsed.feedback : []
      };
    } catch (err) {
      console.error('[DB] Error loading database file, initializing clean database:', err);
    }
  }
  return {
    users: [],
    scans: [],
    notifications: [],
    feedback: []
  };
}

let dbCache = loadDB();

function saveDB() {
  try {
    const tempFile = DB_FILE + '.tmp';
    fs.writeFileSync(tempFile, JSON.stringify(dbCache, null, 2), 'utf8');
    fs.renameSync(tempFile, DB_FILE);
  } catch (err) {
    console.error('[DB] Error saving database file:', err);
  }
}

const UserDB = {
  findByEmail(email) {
    if (!email) return null;
    return dbCache.users.find(u => u.email.toLowerCase() === email.toLowerCase()) || null;
  },

  findById(id) {
    return dbCache.users.find(u => u.id === id) || null;
  },

  create(userObj) {
    const allowedRole = userObj.role === 'Doctor' ? 'Doctor' : 'Patient';
    const user = {
      id: `usr_${Date.now()}_${Math.random().toString(36).substr(2, 6)}`,
      name: userObj.name,
      email: userObj.email.toLowerCase(),
      role: allowedRole,
      phone: userObj.phone || '',
      specialization: allowedRole === 'Doctor' ? (userObj.specialization || 'Radiology / Neurology') : '',
      passwordHash: userObj.passwordHash,
      preferences: { ...DEFAULT_PREFERENCES, ...(userObj.preferences || {}) },
      createdAt: new Date().toISOString()
    };
    dbCache.users.push(user);
    saveDB();
    return user;
  },

  update(id, fields) {
    const idx = dbCache.users.findIndex(u => u.id === id);
    if (idx === -1) return null;
    const current = dbCache.users[idx];
    const updated = {
      ...current,
      ...fields,
      preferences: fields.preferences
        ? { ...DEFAULT_PREFERENCES, ...(current.preferences || {}), ...fields.preferences }
        : { ...DEFAULT_PREFERENCES, ...(current.preferences || {}) },
      updatedAt: new Date().toISOString()
    };
    dbCache.users[idx] = updated;
    saveDB();
    return updated;
  },

  delete(id) {
    const before = dbCache.users.length;
    dbCache.users = dbCache.users.filter(u => u.id !== id);
    dbCache.scans = dbCache.scans.filter(s => s.userId !== id);
    dbCache.notifications = dbCache.notifications.filter(n => n.userId !== id);
    dbCache.feedback = dbCache.feedback.filter(f => f.userId !== id);
    const removed = dbCache.users.length < before;
    if (removed) saveDB();
    return removed;
  }
};

const ScanDB = {
  findByUserId(userId) {
    return dbCache.scans
      .filter(s => s.userId === userId)
      .sort((a, b) => new Date(b.createdAt).getTime() - new Date(a.createdAt).getTime());
  },

  findClinicalForDoctor(doctorUserId) {
    return dbCache.scans
      .filter(s => {
        if (s.userId === doctorUserId) return true;
        const owner = UserDB.findById(s.userId);
        // Doctors can view Patient scans only when sharing consent is enabled
        return (
          owner &&
          owner.role === 'Patient' &&
          owner.preferences?.shareWithDoctor !== false &&
          s.shareWithDoctor !== false
        );
      })
      .sort((a, b) => new Date(b.createdAt).getTime() - new Date(a.createdAt).getTime());
  },

  findByIdAndUser(scanId, userId, role = 'Patient') {
    const scan = dbCache.scans.find(s => s.id === scanId) || null;
    if (!scan) return null;
    if (scan.userId === userId) return scan;
    if (role === 'Doctor') {
      const owner = UserDB.findById(scan.userId);
      if (
        owner &&
        owner.role === 'Patient' &&
        owner.preferences?.shareWithDoctor !== false &&
        scan.shareWithDoctor !== false
      ) {
        return scan;
      }
    }
    return null;
  },

  findById(scanId) {
    return dbCache.scans.find(s => s.id === scanId) || null;
  },

  findByRequestId(userId, clientRequestId) {
    if (!userId || !clientRequestId) return null;
    return dbCache.scans.find(s => s.userId === userId && s.clientRequestId === clientRequestId) || null;
  },

  create(scanObj) {
    const scanRecord = {
      id: scanObj.id || `scn_${Date.now()}_${Math.random().toString(36).substr(2, 6)}`,
      userId: scanObj.userId,
      clientRequestId: scanObj.clientRequestId || null,
      patientName: scanObj.patientName || null,
      shareWithDoctor: scanObj.shareWithDoctor !== false,
      scanType: scanObj.scanType || 'MRI',
      detectedBodyPart: scanObj.detectedBodyPart || 'Unspecified',
      bodyPartConfidence: scanObj.bodyPartConfidence !== undefined ? scanObj.bodyPartConfidence : null,
      originalImageUrl: scanObj.originalImageUrl,
      denoisedImageUrl: scanObj.denoisedImageUrl || null,
      highlightedImageUrl: scanObj.highlightedImageUrl || null,
      heatmapImageUrl: scanObj.heatmapImageUrl || null,
      denoisingStatus: scanObj.denoisingStatus || (scanObj.denoisedImageUrl ? 'COMPLETED' : 'FAILED'),
      denoisingError: scanObj.denoisingError || null,
      denoisingTimeMs: scanObj.denoisingTimeMs !== undefined ? scanObj.denoisingTimeMs : null,
      processingTimeMs: scanObj.processingTimeMs !== undefined ? scanObj.processingTimeMs : null,
      localizationAvailable: Boolean(scanObj.localizationAvailable),
      localizationStatus: scanObj.localizationStatus || 'NOT_APPLICABLE',
      localizationMethod: scanObj.localizationMethod || 'NONE',
      localizationWarning: scanObj.localizationWarning || null,
      tumourStatus: scanObj.tumourStatus || 'NO_TUMOUR_DETECTED',
      tumourConfidence: scanObj.tumourConfidence !== undefined ? scanObj.tumourConfidence : 0,
      psnr: scanObj.psnr !== undefined ? scanObj.psnr : null,
      ssim: scanObj.ssim !== undefined ? scanObj.ssim : null,
      noiseLevel: scanObj.noiseLevel || null,
      inputNoiseSigma: scanObj.inputNoiseSigma !== undefined ? scanObj.inputNoiseSigma : null,
      outputNoiseSigma: scanObj.outputNoiseSigma !== undefined ? scanObj.outputNoiseSigma : null,
      noiseReductionPercent: scanObj.noiseReductionPercent !== undefined ? scanObj.noiseReductionPercent : null,
      edgePreservationRatio: scanObj.edgePreservationRatio !== undefined ? scanObj.edgePreservationRatio : null,
      diseaseName: scanObj.diseaseName || scanObj.tumourStatus || 'Analysis Complete',
      confidence: scanObj.confidence !== undefined ? scanObj.confidence : (scanObj.tumourConfidence || 0),
      classProbabilities: scanObj.classProbabilities || null,
      severity: scanObj.severity || 'Low',
      affectedRegion: scanObj.affectedRegion || 'N/A',
      reportUrl: scanObj.reportUrl || null,
      createdAt: new Date().toISOString(),
      processingStatus: scanObj.processingStatus || 'COMPLETED',
      errorMessage: scanObj.errorMessage || null,
      notes: scanObj.notes || ''
    };

    dbCache.scans.push(scanRecord);
    saveDB();
    return scanRecord;
  },

  update(scanId, userId, updateFields) {
    const index = dbCache.scans.findIndex(s => s.id === scanId && s.userId === userId);
    if (index === -1) return null;

    dbCache.scans[index] = {
      ...dbCache.scans[index],
      ...updateFields,
      updatedAt: new Date().toISOString()
    };

    saveDB();
    return dbCache.scans[index];
  },

  delete(scanId, userId) {
    const initialLen = dbCache.scans.length;
    dbCache.scans = dbCache.scans.filter(s => !(s.id === scanId && s.userId === userId));
    const deleted = dbCache.scans.length < initialLen;
    if (deleted) saveDB();
    return deleted;
  },

  deleteAllByUserId(userId) {
    const removed = dbCache.scans.filter(s => s.userId === userId);
    dbCache.scans = dbCache.scans.filter(s => s.userId !== userId);
    if (removed.length > 0) saveDB();
    return removed.map(s => s.id);
  },

  computeStats(scans = []) {
    const totalScans = scans.length;
    const completedScans = scans.filter(s => (s.processingStatus || 'COMPLETED') === 'COMPLETED').length;
    const failedScans = scans.filter(s => s.processingStatus === 'FAILED').length;
    const totalReports = scans.filter(s => (s.processingStatus || 'COMPLETED') === 'COMPLETED' && Boolean(s.reportUrl)).length;
    const mriScans = scans.filter(s => (s.scanType || '').toUpperCase() === 'MRI').length;
    const xrayScans = scans.filter(s => {
      const t = (s.scanType || '').toUpperCase();
      return t === 'X-RAY' || t === 'XRAY';
    }).length;

    const tumourCounts = { glioma: 0, meningioma: 0, pituitary: 0, noTumor: 0 };
    for (const s of scans) {
      if ((s.processingStatus || 'COMPLETED') !== 'COMPLETED') continue;
      const bp = (s.detectedBodyPart || s.bodyPart || '').toLowerCase();
      if (bp !== 'brain') continue;
      const finding = (s.diseaseName || s.tumourStatus || '').toLowerCase();
      if (finding.includes('glioma')) tumourCounts.glioma++;
      else if (finding.includes('meningioma')) tumourCounts.meningioma++;
      else if (finding.includes('pituitary')) tumourCounts.pituitary++;
      else if (finding.includes('no tum') || finding.includes('no_tum') || finding.includes('normal')) tumourCounts.noTumor++;
    }

    return {
      totalScans,
      totalReports,
      completedScans,
      failedScans,
      mriScans,
      xrayScans,
      tumourCounts
    };
  },

  getStatsByUserId(userId) {
    const userScans = dbCache.scans.filter(s => s.userId === userId);
    return this.computeStats(userScans);
  }
};

const NotificationDB = {
  findByUserId(userId) {
    return dbCache.notifications
      .filter(n => n.userId === userId)
      .sort((a, b) => new Date(b.createdAt).getTime() - new Date(a.createdAt).getTime());
  },

  create({ userId, title, message, type = 'GENERAL', scanId = null }) {
    const item = {
      id: `ntf_${Date.now()}_${Math.random().toString(36).substr(2, 6)}`,
      userId,
      title,
      message,
      type, // 'SCAN_COMPLETE' | 'REPORT_READY' | 'GENERAL'
      scanId,
      isRead: false,
      createdAt: new Date().toISOString()
    };
    dbCache.notifications.push(item);
    saveDB();
    return item;
  },

  markAsRead(id, userId) {
    const idx = dbCache.notifications.findIndex(n => n.id === id && n.userId === userId);
    if (idx === -1) return null;
    dbCache.notifications[idx].isRead = true;
    saveDB();
    return dbCache.notifications[idx];
  },

  markAllAsRead(userId) {
    let changed = 0;
    dbCache.notifications.forEach(n => {
      if (n.userId === userId && !n.isRead) {
        n.isRead = true;
        changed++;
      }
    });
    if (changed > 0) saveDB();
    return changed;
  },

  delete(id, userId) {
    const before = dbCache.notifications.length;
    dbCache.notifications = dbCache.notifications.filter(n => !(n.id === id && n.userId === userId));
    const removed = dbCache.notifications.length < before;
    if (removed) saveDB();
    return removed;
  }
};

const FeedbackDB = {
  findByUserId(userId) {
    return dbCache.feedback
      .filter(f => f.userId === userId)
      .sort((a, b) => new Date(b.createdAt).getTime() - new Date(a.createdAt).getTime());
  },

  create({ userId, userName = '', userRole = 'Patient', category = 'General', rating = 5, message }) {
    const parsedRating = Math.min(5, Math.max(1, Number(rating) || 5));
    const entry = {
      id: `fbk_${Date.now()}_${Math.random().toString(36).substr(2, 6)}`,
      userId,
      userName,
      userRole,
      category: String(category || 'General').slice(0, 60),
      rating: parsedRating,
      message: String(message || '').trim(),
      createdAt: new Date().toISOString()
    };
    dbCache.feedback.push(entry);
    saveDB();
    return entry;
  }
};

module.exports = {
  DEFAULT_PREFERENCES,
  UserDB,
  ScanDB,
  NotificationDB,
  FeedbackDB
};
