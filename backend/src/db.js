const fs = require('fs');
const path = require('path');

const DB_DIR = path.join(__dirname, '../database');
const DB_FILE = path.join(DB_DIR, 'neuroclean.json');

// Ensure database directory exists
if (!fs.existsSync(DB_DIR)) {
  fs.mkdirSync(DB_DIR, { recursive: true });
}

function loadDB() {
  if (fs.existsSync(DB_FILE)) {
    try {
      const data = fs.readFileSync(DB_FILE, 'utf8');
      return JSON.parse(data);
    } catch (err) {
      console.error('[DB] Error loading database file, initializing clean database:', err);
    }
  }
  return {
    users: [],
    scans: []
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

// User Data Access Methods
const UserDB = {
  findByEmail(email) {
    if (!email) return null;
    return dbCache.users.find(u => u.email.toLowerCase() === email.toLowerCase()) || null;
  },

  findById(id) {
    return dbCache.users.find(u => u.id === id) || null;
  },

  create(userObj) {
    const user = {
      id: `usr_${Date.now()}_${Math.random().toString(36).substr(2, 6)}`,
      name: userObj.name,
      email: userObj.email.toLowerCase(),
      passwordHash: userObj.passwordHash,
      createdAt: new Date().toISOString()
    };
    dbCache.users.push(user);
    saveDB();
    return user;
  }
};

// Scan Data Access Methods
const ScanDB = {
  findByUserId(userId) {
    return dbCache.scans
      .filter(s => s.userId === userId)
      .sort((a, b) => new Date(b.createdAt).getTime() - new Date(a.createdAt).getTime());
  },

  findByIdAndUser(scanId, userId) {
    return dbCache.scans.find(s => s.id === scanId && s.userId === userId) || null;
  },

  findById(scanId) {
    return dbCache.scans.find(s => s.id === scanId) || null;
  },

  create(scanObj) {
    const scanRecord = {
      id: scanObj.id || `scn_${Date.now()}_${Math.random().toString(36).substr(2, 6)}`,
      userId: scanObj.userId,
      scanType: scanObj.scanType || 'MRI', // 'MRI' | 'X-Ray'
      detectedBodyPart: scanObj.detectedBodyPart || 'Unspecified',
      originalImageUrl: scanObj.originalImageUrl,
      denoisedImageUrl: scanObj.denoisedImageUrl || null,
      highlightedImageUrl: scanObj.highlightedImageUrl || null,
      tumourStatus: scanObj.tumourStatus || 'NO_TUMOUR_DETECTED', // 'TUMOUR_DETECTED' | 'NO_TUMOUR_DETECTED' | 'NOT_IMPLEMENTED'
      tumourConfidence: scanObj.tumourConfidence !== undefined ? scanObj.tumourConfidence : 0,
      psnr: scanObj.psnr !== undefined ? scanObj.psnr : null,
      ssim: scanObj.ssim !== undefined ? scanObj.ssim : null,
      diseaseName: scanObj.diseaseName || scanObj.tumourStatus || 'Analysis Complete',
      confidence: scanObj.confidence !== undefined ? scanObj.confidence : (scanObj.tumourConfidence || 0),
      classProbabilities: scanObj.classProbabilities || null,
      severity: scanObj.severity || 'Low',
      affectedRegion: scanObj.affectedRegion || 'N/A',
      reportUrl: scanObj.reportUrl || null,
      createdAt: new Date().toISOString(),
      processingStatus: scanObj.processingStatus || 'COMPLETED', // 'QUEUED' | 'PROCESSING' | 'COMPLETED' | 'FAILED' | 'AI_NOT_IMPLEMENTED'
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

  getStatsByUserId(userId) {
    const userScans = dbCache.scans.filter(s => s.userId === userId);
    const totalScans = userScans.length;
    const mriScans = userScans.filter(s => s.scanType === 'MRI').length;
    const xrayScans = userScans.filter(s => s.scanType === 'X-Ray' || s.scanType === 'XRAY').length;

    return {
      totalScans,
      mriScans,
      xrayScans
    };
  }
};

module.exports = {
  UserDB,
  ScanDB
};
