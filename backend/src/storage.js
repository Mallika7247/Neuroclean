const fs = require('fs');
const path = require('path');

const STORAGE_BASE = path.join(__dirname, '../storage');

// Ensure base storage directory exists
if (!fs.existsSync(STORAGE_BASE)) {
  fs.mkdirSync(STORAGE_BASE, { recursive: true });
}

function getScanDir(userId, scanId) {
  const dirPath = path.join(STORAGE_BASE, 'users', userId, 'scans', scanId);
  if (!fs.existsSync(dirPath)) {
    fs.mkdirSync(dirPath, { recursive: true });
  }
  return dirPath;
}

function getFilePath(userId, scanId, filename) {
  const scanDir = getScanDir(userId, scanId);
  return path.join(scanDir, filename);
}

function saveBuffer(userId, scanId, filename, buffer) {
  const filePath = getFilePath(userId, scanId, filename);
  fs.writeFileSync(filePath, buffer);
  return filePath;
}

function saveFileFromPath(userId, scanId, filename, tempFilePath) {
  const targetPath = getFilePath(userId, scanId, filename);
  fs.copyFileSync(tempFilePath, targetPath);
  return targetPath;
}

function deleteScanStorage(userId, scanId) {
  const dirPath = path.join(STORAGE_BASE, 'users', userId, 'scans', scanId);
  if (fs.existsSync(dirPath)) {
    fs.rmSync(dirPath, { recursive: true, force: true });
  }
}

module.exports = {
  STORAGE_BASE,
  getScanDir,
  getFilePath,
  saveBuffer,
  saveFileFromPath,
  deleteScanStorage
};
