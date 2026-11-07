const { ScanDB } = require('../database/db');

const dashboardController = {
  getStats: (req, res) => {
    try {
      const stats = ScanDB.getStatsByUserId(req.user.id);
      res.json(stats);
    } catch (err) {
      res.status(500).json({ error: 'Failed to retrieve dashboard metrics.' });
    }
  }
};

module.exports = dashboardController;
