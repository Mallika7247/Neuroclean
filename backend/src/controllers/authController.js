const { UserDB, ScanDB } = require('../database/db');
const { generateToken, hashPassword, comparePassword } = require('../middleware/authMiddleware');

const authController = {
  register: (req, res) => {
    try {
      const { name, email, password } = req.body;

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

      const passwordHash = hashPassword(password);
      const user = UserDB.create({ name, email, passwordHash });
      const token = generateToken(user);

      res.status(201).json({
        message: 'Account registered successfully.',
        token,
        user: {
          id: user.id,
          name: user.name,
          email: user.email,
          createdAt: user.createdAt
        }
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
        user: {
          id: user.id,
          name: user.name,
          email: user.email,
          createdAt: user.createdAt,
          stats
        }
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
        user: {
          id: user.id,
          name: user.name,
          email: user.email,
          createdAt: user.createdAt,
          stats
        }
      });
    } catch (err) {
      res.status(500).json({ error: 'Failed to retrieve profile information.' });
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
