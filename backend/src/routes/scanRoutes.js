const express = require('express');
const router = express.Router();
const scanController = require('../controllers/scanController');
const { authenticateToken } = require('../middleware/authMiddleware');
const upload = require('../middleware/uploadMiddleware');

router.get('/stats', authenticateToken, scanController.getStats);
router.get('/history', authenticateToken, scanController.getHistory);
router.get('/:id', authenticateToken, scanController.getScanDetails);
router.post('/upload', authenticateToken, upload.single('image'), scanController.uploadScan);
router.post(
  '/sync',
  authenticateToken,
  upload.fields([
    { name: 'original', maxCount: 1 },
    { name: 'denoised', maxCount: 1 },
    { name: 'highlighted', maxCount: 1 }
  ]),
  scanController.syncScan
);
router.get('/:id/file/:fileType', authenticateToken, scanController.getFile);
router.delete('/:id', authenticateToken, scanController.deleteScan);

module.exports = router;
