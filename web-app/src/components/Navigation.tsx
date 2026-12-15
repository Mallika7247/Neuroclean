import React from 'react';
import { NeuroCleanLogo } from './NeuroCleanLogo';
import { User } from '../types';
import { TranslationBundle } from '../i18n/translations';
import {
  LayoutDashboard,
  UploadCloud,
  History,
  Bot,
  User as UserIcon,
  LogOut,
  Bell,
  Settings,
  MessageSquareHeart,
  HelpCircle
} from 'lucide-react';

export type NavTab = 'dashboard' | 'upload' | 'history' | 'notifications' | 'ai-assistant' | 'feedback' | 'help' | 'profile' | 'settings';

interface NavigationProps {
  currentTab: NavTab;
  onSelectTab: (tab: NavTab) => void;
  user: User | null;
  onLogout: () => void;
  unreadCount: number;
  t: TranslationBundle;
}

export const Topbar: React.FC<{
  user: User | null;
  onSelectTab: (tab: NavTab) => void;
  unreadCount: number;
  t: TranslationBundle;
}> = ({ user, onSelectTab, unreadCount, t }) => {
  return (
    <header className="topbar">
      <div style={{ cursor: 'pointer' }} onClick={() => onSelectTab('dashboard')}>
        <NeuroCleanLogo size={34} subtitle="Clinical Imaging & Diagnostics" />
      </div>

      {user && (
        <div style={{ display: 'flex', alignItems: 'center', gap: 12 }}>
          <button
            onClick={() => onSelectTab('notifications')}
            title={t.nav.notifications}
            aria-label={t.nav.notifications}
            style={{
              position: 'relative',
              width: 38,
              height: 38,
              borderRadius: '50%',
              backgroundColor: 'var(--bg-main)',
              border: '1px solid var(--border-light)',
              color: 'var(--text-dark)',
              display: 'flex',
              alignItems: 'center',
              justifyContent: 'center'
            }}
          >
            <Bell size={18} />
            {unreadCount > 0 && (
              <span
                style={{
                  position: 'absolute',
                  top: -4,
                  right: -4,
                  minWidth: 18,
                  height: 18,
                  padding: '0 4px',
                  borderRadius: 9999,
                  backgroundColor: '#DC2626',
                  color: '#FFFFFF',
                  fontSize: '0.7rem',
                  fontWeight: 700,
                  display: 'flex',
                  alignItems: 'center',
                  justifyContent: 'center'
                }}
              >
                {unreadCount > 99 ? '99+' : unreadCount}
              </span>
            )}
          </button>

          <button
            onClick={() => onSelectTab('settings')}
            title={t.nav.settings}
            aria-label={t.nav.settings}
            style={{
              width: 38,
              height: 38,
              borderRadius: '50%',
              backgroundColor: 'var(--bg-main)',
              border: '1px solid var(--border-light)',
              color: 'var(--text-dark)',
              display: 'flex',
              alignItems: 'center',
              justifyContent: 'center'
            }}
          >
            <Settings size={18} />
          </button>

          <div
            onClick={() => onSelectTab('profile')}
            style={{
              display: 'flex',
              alignItems: 'center',
              gap: 10,
              cursor: 'pointer',
              padding: '5px 12px',
              borderRadius: 'var(--radius-full)',
              backgroundColor: 'var(--bg-main)',
              border: '1px solid var(--border-light)',
              transition: 'all 0.15s ease'
            }}
          >
            <div
              style={{
                width: 30,
                height: 30,
                borderRadius: '50%',
                backgroundColor: 'var(--primary-blue)',
                color: '#FFFFFF',
                display: 'flex',
                alignItems: 'center',
                justifyContent: 'center',
                fontWeight: 700,
                fontSize: '0.85rem'
              }}
            >
              {user.name.charAt(0).toUpperCase()}
            </div>
            <span style={{ fontSize: '0.875rem', fontWeight: 600, color: 'var(--text-dark)' }}>
              {user.name}
            </span>
          </div>
        </div>
      )}
    </header>
  );
};

export const SidebarNav: React.FC<NavigationProps> = ({
  currentTab,
  onSelectTab,
  onLogout,
  unreadCount,
  t
}) => {
  const items: { tab: NavTab; label: string; icon: React.ReactNode; badge?: number }[] = [
    { tab: 'dashboard', label: t.nav.dashboard, icon: <LayoutDashboard size={18} /> },
    { tab: 'upload', label: t.nav.upload, icon: <UploadCloud size={18} /> },
    { tab: 'history', label: t.nav.history, icon: <History size={18} /> },
    { tab: 'notifications', label: t.nav.notifications, icon: <Bell size={18} />, badge: unreadCount },
    { tab: 'ai-assistant', label: t.nav.aiAssistant, icon: <Bot size={18} /> },
    { tab: 'feedback', label: t.nav.feedback, icon: <MessageSquareHeart size={18} /> },
    { tab: 'help', label: t.nav.help, icon: <HelpCircle size={18} /> },
    { tab: 'profile', label: t.nav.profile, icon: <UserIcon size={18} /> },
    { tab: 'settings', label: t.nav.settings, icon: <Settings size={18} /> }
  ];

  return (
    <aside className="sidebar-nav">
      <div style={{ display: 'flex', flexDirection: 'column', gap: 6, flex: 1 }}>
        {items.map(item => {
          const isActive = currentTab === item.tab;
          return (
            <button
              key={item.tab}
              onClick={() => onSelectTab(item.tab)}
              style={{
                display: 'flex',
                alignItems: 'center',
                justifyContent: 'space-between',
                padding: '11px 16px',
                borderRadius: 'var(--radius-md)',
                fontSize: '0.925rem',
                fontWeight: isActive ? 600 : 500,
                color: isActive ? 'var(--primary-blue)' : 'var(--text-medium)',
                backgroundColor: isActive ? 'var(--primary-light)' : 'transparent',
                border: 'none',
                textAlign: 'left',
                cursor: 'pointer',
                transition: 'all 0.15s ease'
              }}
            >
              <span style={{ display: 'flex', alignItems: 'center', gap: 12 }}>
                {item.icon}
                {item.label}
              </span>
              {item.badge !== undefined && item.badge > 0 && (
                <span
                  style={{
                    minWidth: 20,
                    height: 20,
                    padding: '0 6px',
                    borderRadius: 9999,
                    backgroundColor: '#DC2626',
                    color: '#FFFFFF',
                    fontSize: '0.72rem',
                    fontWeight: 700,
                    display: 'inline-flex',
                    alignItems: 'center',
                    justifyContent: 'center'
                  }}
                >
                  {item.badge}
                </span>
              )}
            </button>
          );
        })}
      </div>

      <div style={{ paddingTop: 16, borderTop: '1px solid var(--border-light)' }}>
        <button
          onClick={onLogout}
          style={{
            display: 'flex',
            alignItems: 'center',
            gap: 12,
            width: '100%',
            padding: '10px 16px',
            borderRadius: 'var(--radius-md)',
            fontSize: '0.875rem',
            fontWeight: 500,
            color: 'var(--status-danger-text)',
            backgroundColor: 'transparent',
            border: 'none',
            cursor: 'pointer'
          }}
        >
          <LogOut size={18} />
          {t.nav.signOut}
        </button>
      </div>
    </aside>
  );
};

export const BottomMobileNav: React.FC<{
  currentTab: NavTab;
  onSelectTab: (tab: NavTab) => void;
  t: TranslationBundle;
}> = ({ currentTab, onSelectTab, t }) => {
  const items: { tab: NavTab; label: string; icon: React.ReactNode }[] = [
    { tab: 'dashboard', label: t.nav.home, icon: <LayoutDashboard size={20} /> },
    { tab: 'upload', label: t.nav.upload, icon: <UploadCloud size={20} /> },
    { tab: 'history', label: t.nav.history, icon: <History size={20} /> },
    { tab: 'notifications', label: t.nav.notifications, icon: <Bell size={20} /> },
    { tab: 'settings', label: t.nav.settings, icon: <Settings size={20} /> }
  ];

  return (
    <nav className="mobile-nav-bar">
      {items.map(item => {
        const isActive = currentTab === item.tab;
        return (
          <button
            key={item.tab}
            onClick={() => onSelectTab(item.tab)}
            style={{
              display: 'flex',
              flexDirection: 'column',
              alignItems: 'center',
              gap: 3,
              background: 'none',
              border: 'none',
              fontSize: '0.72rem',
              fontWeight: isActive ? 600 : 500,
              color: isActive ? 'var(--primary-blue)' : 'var(--text-muted)',
              cursor: 'pointer'
            }}
          >
            {item.icon}
            {item.label}
          </button>
        );
      })}
    </nav>
  );
};
