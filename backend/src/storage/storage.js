const fs = require('fs');
const path = require('path');

const STORAGE_ROOT = path.join(__dirname, '../../storage/users');

if (!fs.existsSync(STORAGE_ROOT)) {
  fs.mkdirSync(STORAGE_ROOT, { recursive: true });
}

function getUserScanDir(userId, scanId) {
  const userDir = path.join(STORAGE_ROOT, userId, 'scans', scanId);
  if (!fs.existsSync(userDir)) {
    fs.mkdirSync(userDir, { recursive: true });
  }
  return userDir;
}

function saveFileFromPath(userId, scanId, targetFileName, sourceFilePath) {
  const userScanDir = getUserScanDir(userId, scanId);
  const destinationPath = path.join(userScanDir, targetFileName);
  fs.copyFileSync(sourceFilePath, destinationPath);
  return destinationPath;
}

function saveBuffer(userId, scanId, targetFileName, buffer) {
  const userScanDir = getUserScanDir(userId, scanId);
  const destinationPath = path.join(userScanDir, targetFileName);
  fs.writeFileSync(destinationPath, buffer);
  return destinationPath;
}

function getFilePath(userId, scanId, fileName) {
  const userScanDir = getUserScanDir(userId, scanId);
  const filePath = path.join(userScanDir, fileName);
  return fs.existsSync(filePath) ? filePath : null;
}

function deleteScanStorage(userId, scanId) {
  const userScanDir = getUserScanDir(userId, scanId);
  if (fs.existsSync(userScanDir)) {
    fs.rmSync(userScanDir, { recursive: true, force: true });
  }
}

function deleteUserStorage(userId) {
  if (!userId) return;
  const userRootDir = path.join(STORAGE_ROOT, userId);
  if (fs.existsSync(userRootDir)) {
    fs.rmSync(userRootDir, { recursive: true, force: true });
  }
}

module.exports = {
  saveFileFromPath,
  saveBuffer,
  getFilePath,
  deleteScanStorage,
  deleteUserStorage,
  getUserScanDir
};
