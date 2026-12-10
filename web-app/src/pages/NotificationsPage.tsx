import React from 'react';
import { NotificationItem } from '../types';
import { TranslationBundle } from '../i18n/translations';
import { Bell, Check, CheckCheck, Trash2, FileText, Activity, Info } from 'lucide-react';

interface NotificationsPageProps {
  notifications: NotificationItem[];
  onMarkRead: (id: string) => void;
  onMarkAllRead: () => void;
  onDelete: (id: string) => void;
  onViewScan?: (scanId: string) => void;
  t: TranslationBundle;
}

export const NotificationsPage: React.FC<NotificationsPageProps> = ({
  notifications,
  onMarkRead,
  onMarkAllRead,
  onDelete,
  onViewScan,
  t
}) => {
  const unreadCount = notifications.filter(n => !n.isRead).length;

  const getTypeIcon = (type: string) => {
    if (type === 'SCAN_COMPLETE') return <Activity size={18} />;
    if (type === 'REPORT_READY') return <FileText size={18} />;
    return <Info size={18} />;
  };

  return (
    <div style={{ maxWidth: 860, margin: '0 auto', display: 'flex', flexDirection: 'column', gap: 24 }}>
      <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', flexWrap: 'wrap', gap: 16 }}>
        <div>
          <div style={{ display: 'flex', alignItems: 'center', gap: 12 }}>
            <h1 style={{ fontSize: '1.75rem', fontWeight: 700, color: 'var(--text-dark)' }}>
              {t.notifications.title}
            </h1>
            {unreadCount > 0 && (
              <span className="badge badge-danger">
                {unreadCount} {t.notifications.unreadCount}
              </span>
            )}
          </div>
          <p style={{ fontSize: '0.95rem', color: 'var(--text-muted)', marginTop: 4 }}>
            {t.notifications.subtitle}
          </p>
        </div>

        {unreadCount > 0 && (
          <button onClick={onMarkAllRead} className="btn-secondary" style={{ fontSize: '0.875rem', padding: '8px 16px' }}>
            <CheckCheck size={16} />
            {t.notifications.markAllRead}
          </button>
        )}
      </div>

      {notifications.length === 0 ? (
        <div className="card" style={{ textAlign: 'center', padding: '56px 24px', color: 'var(--text-muted)' }}>
          <Bell size={36} style={{ margin: '0 auto 12px auto', color: 'var(--primary-blue)', opacity: 0.7 }} />
          <p style={{ fontSize: '0.95rem' }}>{t.notifications.empty}</p>
        </div>
      ) : (
        <div style={{ display: 'flex', flexDirection: 'column', gap: 12 }}>
          {notifications.map(item => (
            <div
              key={item.id}
              className="card"
              style={{
                padding: '18px 20px',
                borderColor: item.isRead ? 'var(--border-light)' : 'var(--primary-blue)',
                backgroundColor: item.isRead ? 'var(--bg-surface)' : 'var(--info-banner-bg)',
                display: 'flex',
                alignItems: 'flex-start',
                justifyContent: 'space-between',
                gap: 16,
                flexWrap: 'wrap'
              }}
            >
              <div style={{ display: 'flex', alignItems: 'flex-start', gap: 14, flex: 1 }}>
                <div
                  style={{
                    width: 40,
                    height: 40,
                    borderRadius: 'var(--radius-md)',
                    backgroundColor: item.isRead ? 'var(--bg-subtle)' : 'var(--primary-light)',
                    color: 'var(--primary-blue)',
                    display: 'flex',
                    alignItems: 'center',
                    justifyContent: 'center',
                    flexShrink: 0
                  }}
                >
                  {getTypeIcon(item.type)}
                </div>

                <div>
                  <div style={{ display: 'flex', alignItems: 'center', gap: 8 }}>
                    <h3 style={{ fontSize: '1rem', fontWeight: 700, color: 'var(--text-dark)' }}>
                      {item.title}
                    </h3>
                    {!item.isRead && <span className="badge badge-blue">New</span>}
                  </div>
                  <p style={{ fontSize: '0.9rem', color: 'var(--text-medium)', marginTop: 4 }}>
                    {item.message}
                  </p>
                  <span style={{ fontSize: '0.78rem', color: 'var(--text-muted)', display: 'block', marginTop: 6 }}>
                    {new Date(item.createdAt).toLocaleString()}
                  </span>
                </div>
              </div>

              <div style={{ display: 'flex', alignItems: 'center', gap: 8 }}>
                {item.scanId && onViewScan && (
                  <button
                    onClick={() => {
                      if (!item.isRead) onMarkRead(item.id);
                      onViewScan(item.scanId!);
                    }}
                    className="btn-primary"
                    style={{ padding: '6px 12px', fontSize: '0.8rem' }}
                  >
                    {t.notifications.viewScan}
                  </button>
                )}

                {!item.isRead && (
                  <button
                    onClick={() => onMarkRead(item.id)}
                    className="btn-outline"
                    style={{ padding: '6px 10px', fontSize: '0.8rem' }}
                    title={t.notifications.markRead}
                  >
                    <Check size={14} />
                    {t.notifications.markRead}
                  </button>
                )}

                <button
                  onClick={() => onDelete(item.id)}
                  className="btn-outline"
                  style={{ padding: '6px 10px', fontSize: '0.8rem', color: 'var(--status-danger-text)' }}
                  title={t.notifications.delete}
                >
                  <Trash2 size={14} />
                </button>
              </div>
            </div>
          ))}
        </div>
      )}
    </div>
  );
};
