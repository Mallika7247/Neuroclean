const express = require('express');
const router = express.Router();
const authController = require('../controllers/authController');
const { authenticateToken } = require('../middleware/authMiddleware');

router.post('/register', authController.register);
router.post('/login', authController.login);
router.get('/me', authenticateToken, authController.getMe);
router.put('/profile', authenticateToken, authController.updateProfile);
router.put('/change-password', authenticateToken, authController.changePassword);
router.get('/preferences', authenticateToken, authController.getPreferences);
router.put('/preferences', authenticateToken, authController.updatePreferences);
router.get('/export', authenticateToken, authController.exportUserData);
router.delete('/scans', authenticateToken, authController.clearUserScans);
router.delete('/account', authenticateToken, authController.deleteAccount);
router.post('/forgot-password', authController.forgotPassword);
router.post('/logout', authController.logout);

module.exports = router;
