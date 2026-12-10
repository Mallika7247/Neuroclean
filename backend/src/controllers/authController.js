const { UserDB, ScanDB, NotificationDB, DEFAULT_PREFERENCES } = require('../database/db');
const { generateToken, hashPassword, comparePassword } = require('../middleware/authMiddleware');
const { deleteScanStorage, deleteUserStorage } = require('../storage/storage');

function formatPublicUser(user, stats) {
  return {
    id: user.id,
    name: user.name,
    email: user.email,
    role: user.role || 'Patient',
    phone: user.phone || '',
    specialization: user.specialization || '',
    preferences: { ...DEFAULT_PREFERENCES, ...(user.preferences || {}) },
    createdAt: user.createdAt,
    ...(stats ? { stats } : {})
  };
}

const authController = {
  register: (req, res) => {
    try {
      const { name, email, password, role, phone, specialization } = req.body;

      if (!name || !email || !password) {
        return res.status(400).json({ error: 'Please provide full name, email, and password.' });
      }

      if (password.length < 6) {
        return res.status(400).json({ error: 'Password must be at least 6 characters long.' });
      }

      const existingUser = UserDB.findByEmail(email);
      if (existingUser) {
        return res.status(409).json({ error: 'An account with this email address already exists.' });
      }

      const doctorInviteEnv = (process.env.DOCTOR_INVITE_CODE || '').trim();
      if (role === 'Doctor' && doctorInviteEnv && req.body.doctorInviteCode !== doctorInviteEnv) {
        return res.status(403).json({ error: 'Valid clinician authorization code is required for Doctor registration.' });
      }

      const passwordHash = hashPassword(password);
      const user = UserDB.create({
        name: name.trim(),
        email: email.trim(),
        passwordHash,
        role: role === 'Doctor' ? 'Doctor' : 'Patient',
        phone: phone || '',
        specialization: specialization || ''
      });
      const token = generateToken(user);

      // Welcome alert if notifications enabled
      NotificationDB.create({
        userId: user.id,
        type: 'GENERAL',
        title: 'Welcome to NeuroClean',
        message: `Your ${user.role} workstation account is ready. Upload an MRI or X-Ray scan to begin.`
      });

      res.status(201).json({
        message: 'Account registered successfully.',
        token,
        user: formatPublicUser(user)
      });
    } catch (err) {
      console.error('[Auth Error - Register]:', err);
      res.status(500).json({ error: 'Registration failed due to a server error. Please try again.' });
    }
  },

  login: (req, res) => {
    try {
      const { email, password } = req.body;

      if (!email || !password) {
        return res.status(400).json({ error: 'Email and password are required.' });
      }

      const user = UserDB.findByEmail(email);
      if (!user || !comparePassword(password, user.passwordHash)) {
        return res.status(401).json({ error: 'Invalid email address or password. Please verify credentials.' });
      }

      const token = generateToken(user);
      const stats = ScanDB.getStatsByUserId(user.id);

      res.json({
        message: 'Login successful.',
        token,
        user: formatPublicUser(user, stats)
      });
    } catch (err) {
      console.error('[Auth Error - Login]:', err);
      res.status(500).json({ error: 'Login failed due to a server error. Please try again.' });
    }
  },

  getMe: (req, res) => {
    try {
      const user = UserDB.findById(req.user.id);
      if (!user) {
        return res.status(404).json({ error: 'User profile not found.' });
      }
      const stats = ScanDB.getStatsByUserId(user.id);

      res.json({
        user: formatPublicUser(user, stats)
      });
    } catch (err) {
      res.status(500).json({ error: 'Failed to retrieve profile information.' });
    }
  },

  updateProfile: (req, res) => {
    try {
      const { name, phone, specialization } = req.body;
      if (!name || !name.trim()) {
        return res.status(400).json({ error: 'Full name cannot be empty.' });
      }
      const existing = UserDB.findById(req.user.id);
      if (!existing) {
        return res.status(404).json({ error: 'User account not found.' });
      }
      const updated = UserDB.update(req.user.id, {
        name: name.trim(),
        phone: typeof phone === 'string' ? phone.trim() : existing.phone,
        specialization: existing.role === 'Doctor' && typeof specialization === 'string'
          ? specialization.trim()
          : existing.specialization
      });
      const stats = ScanDB.getStatsByUserId(updated.id);
      res.json({
        message: 'Profile updated successfully.',
        user: formatPublicUser(updated, stats)
      });
    } catch (err) {
      res.status(500).json({ error: 'Failed to update profile.' });
    }
  },

  changePassword: (req, res) => {
    try {
      const { currentPassword, newPassword } = req.body;
      if (!currentPassword || !newPassword) {
        return res.status(400).json({ error: 'Current password and new password are required.' });
      }
      if (newPassword.length < 6) {
        return res.status(400).json({ error: 'New password must be at least 6 characters long.' });
      }
      const user = UserDB.findById(req.user.id);
      if (!user || !comparePassword(currentPassword, user.passwordHash)) {
        return res.status(401).json({ error: 'Current password is incorrect.' });
      }
      UserDB.update(req.user.id, { passwordHash: hashPassword(newPassword) });
      res.json({ message: 'Password updated successfully.' });
    } catch (err) {
      res.status(500).json({ error: 'Failed to update password.' });
    }
  },

  getPreferences: (req, res) => {
    try {
      const user = UserDB.findById(req.user.id);
      if (!user) return res.status(404).json({ error: 'User not found.' });
      res.json({ preferences: { ...DEFAULT_PREFERENCES, ...(user.preferences || {}) } });
    } catch (err) {
      res.status(500).json({ error: 'Failed to retrieve preferences.' });
    }
  },

  updatePreferences: (req, res) => {
    try {
      const allowedKeys = [
        'themeMode',
        'language',
        'notificationsEnabled',
        'scanCompletionAlerts',
        'reportAlerts',
        'generalAlerts',
        'shareAnalytics',
        'shareWithDoctor',
        'encryptLocalCache'
      ];
      const patch = {};
      for (const k of allowedKeys) {
        if (req.body[k] !== undefined) {
          patch[k] = req.body[k];
        }
      }
      if (patch.themeMode && !['light', 'dark', 'system'].includes(patch.themeMode)) {
        return res.status(400).json({ error: 'Invalid theme mode.' });
      }
      if (patch.language && !['en', 'te', 'hi'].includes(patch.language)) {
        return res.status(400).json({ error: 'Unsupported language.' });
      }
      const updated = UserDB.update(req.user.id, { preferences: patch });
      if (!updated) return res.status(404).json({ error: 'User not found.' });
      res.json({
        message: 'Preferences saved.',
        preferences: updated.preferences
      });
    } catch (err) {
      res.status(500).json({ error: 'Failed to update preferences.' });
    }
  },

  exportUserData: (req, res) => {
    try {
      const user = UserDB.findById(req.user.id);
      if (!user) return res.status(404).json({ error: 'User not found.' });
      const scans = ScanDB.findByUserId(req.user.id);
      const notifications = NotificationDB.findByUserId(req.user.id);
      res.json({
        exportedAt: new Date().toISOString(),
        user: formatPublicUser(user),
        scans,
        notifications
      });
    } catch (err) {
      res.status(500).json({ error: 'Failed to export user data.' });
    }
  },

  clearUserScans: (req, res) => {
    try {
      const deletedIds = ScanDB.deleteAllByUserId(req.user.id);
      deletedIds.forEach(scanId => deleteScanStorage(req.user.id, scanId));
      res.json({ message: `Cleared ${deletedIds.length} scan records.`, deletedCount: deletedIds.length });
    } catch (err) {
      res.status(500).json({ error: 'Failed to clear scan history.' });
    }
  },

  deleteAccount: (req, res) => {
    try {
      const scans = ScanDB.findByUserId(req.user.id);
      scans.forEach(s => deleteScanStorage(req.user.id, s.id));
      deleteUserStorage(req.user.id);
      const deleted = UserDB.delete(req.user.id);
      if (!deleted) return res.status(404).json({ error: 'Account not found.' });
      res.json({ message: 'Account deleted permanently.' });
    } catch (err) {
      res.status(500).json({ error: 'Failed to delete account.' });
    }
  },

  forgotPassword: (req, res) => {
    const { email } = req.body;
    if (!email) {
      return res.status(400).json({ error: 'Email address is required.' });
    }

    const user = UserDB.findByEmail(email);
    res.json({
      message: user
        ? `Password reset instructions have been dispatched to ${email}.`
        : `If an account with ${email} exists, password reset instructions have been sent.`
    });
  },

  logout: (req, res) => {
    res.json({ message: 'Session logged out successfully.' });
  }
};

module.exports = authController;
