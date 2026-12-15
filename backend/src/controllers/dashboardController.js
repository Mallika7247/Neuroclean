const { UserDB, ScanDB } = require('../database/db');

const dashboardController = {
  getStats: (req, res) => {
    try {
      const user = UserDB.findById(req.user.id);
      const role = user?.role || req.user.role || 'Patient';
      if (role === 'Doctor') {
        const scans = ScanDB.findClinicalForDoctor(req.user.id);
        return res.json(ScanDB.computeStats(scans));
      }
      const stats = ScanDB.getStatsByUserId(req.user.id);
      res.json(stats);
    } catch (err) {
      res.status(500).json({ error: 'Failed to retrieve dashboard metrics.' });
    }
  }
};

module.exports = dashboardController;
