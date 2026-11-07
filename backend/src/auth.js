const jwt = require('jsonwebtoken');
const bcrypt = require('bcryptjs');
const { UserDB } = require('./db');

const JWT_SECRET = process.env.JWT_SECRET || 'neuroclean_secure_jwt_secret_key_2026';

function generateToken(user) {
  return jwt.sign(
    { userId: user.id, email: user.email, name: user.name },
    JWT_SECRET,
    { expiresIn: '30d' }
  );
}

function hashPassword(password) {
  return bcrypt.hashSync(password, 10);
}

function comparePassword(password, hash) {
  return bcrypt.compareSync(password, hash);
}

function authenticateToken(req, res, next) {
  const authHeader = req.headers['authorization'];
  const token = authHeader && authHeader.startsWith('Bearer ') ? authHeader.split(' ')[1] : req.query.token;

  if (!token) {
    return res.status(401).json({ error: 'Authentication required. Please log in.' });
  }

  jwt.verify(token, JWT_SECRET, (err, decoded) => {
    if (err) {
      return res.status(403).json({ error: 'Session expired or invalid token. Please log in again.' });
    }

    const user = UserDB.findById(decoded.userId);
    if (!user) {
      return res.status(401).json({ error: 'User account no longer exists.' });
    }

    req.user = {
      id: user.id,
      email: user.email,
      name: user.name
    };
    next();
  });
}

module.exports = {
  generateToken,
  hashPassword,
  comparePassword,
  authenticateToken
};
