const { NotificationDB } = require('../database/db');

const notificationController = {
  list: (req, res) => {
    try {
      const items = NotificationDB.findByUserId(req.user.id);
      const unreadCount = items.filter(n => !n.isRead).length;
      res.json({ notifications: items, unreadCount });
    } catch (err) {
      res.status(500).json({ error: 'Failed to retrieve notifications.' });
    }
  },

  markRead: (req, res) => {
    try {
      const updated = NotificationDB.markAsRead(req.params.id, req.user.id);
      if (!updated) {
        return res.status(404).json({ error: 'Notification not found.' });
      }
      res.json({ notification: updated });
    } catch (err) {
      res.status(500).json({ error: 'Failed to update notification.' });
    }
  },

  markAllRead: (req, res) => {
    try {
      const count = NotificationDB.markAllAsRead(req.user.id);
      res.json({ message: 'All notifications marked as read.', updatedCount: count });
    } catch (err) {
      res.status(500).json({ error: 'Failed to mark notifications as read.' });
    }
  },

  remove: (req, res) => {
    try {
      const deleted = NotificationDB.delete(req.params.id, req.user.id);
      if (!deleted) {
        return res.status(404).json({ error: 'Notification not found.' });
      }
      res.json({ message: 'Notification deleted.' });
    } catch (err) {
      res.status(500).json({ error: 'Failed to delete notification.' });
    }
  }
};

module.exports = notificationController;
