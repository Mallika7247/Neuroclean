const multer = require('multer');
const path = require('path');
const fs = require('fs');

const tempDir = path.join(__dirname, '../../uploads/temp');
if (!fs.existsSync(tempDir)) {
  fs.mkdirSync(tempDir, { recursive: true });
}

const upload = multer({
  dest: tempDir,
  limits: { fileSize: 25 * 1024 * 1024 }, // 25MB max limit
  fileFilter: (req, file, cb) => {
    const allowedMime = ['image/jpeg', 'image/png', 'image/webp', 'image/bmp', 'application/dicom', 'image/x-dicom'];
    if (allowedMime.includes(file.mimetype) || file.originalname.match(/\.(jpg|jpeg|png|webp|bmp|dcm|dicom)$/i)) {
      cb(null, true);
    } else {
      cb(new Error('Invalid medical image format. Only JPEG, PNG, WEBP, BMP, or DICOM files are allowed.'));
    }
  }
});

module.exports = upload;
