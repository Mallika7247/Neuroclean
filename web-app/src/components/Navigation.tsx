import React from 'react';
import { NeuroCleanLogo } from './NeuroCleanLogo';
import { User } from '../types';
import { LayoutDashboard, UploadCloud, History, Bot, User as UserIcon, LogOut } from 'lucide-react';

export type NavTab = 'dashboard' | 'upload' | 'history' | 'ai-assistant' | 'profile';

interface NavigationProps {
  currentTab: NavTab;
  onSelectTab: (tab: NavTab) => void;
  user: User | null;
  onLogout: () => void;
}

export const Topbar: React.FC<{ user: User | null; onSelectTab: (tab: NavTab) => void }> = ({ user, onSelectTab }) => {
  return (
    <header className="topbar">
      <div style={{ cursor: 'pointer' }} onClick={() => onSelectTab('dashboard')}>
        <NeuroCleanLogo size={34} subtitle="Clinical Imaging & Diagnostics" />
      </div>

      {user && (
        <div
          onClick={() => onSelectTab('profile')}
          style={{
            display: 'flex',
            alignItems: 'center',
            gap: 10,
            cursor: 'pointer',
            padding: '6px 14px',
            borderRadius: 'var(--radius-full)',
            backgroundColor: 'var(--bg-main)',
            border: '1px solid var(--border-light)',
            transition: 'all 0.15s ease'
          }}
        >
          <div
            style={{
              width: 32,
              height: 32,
              borderRadius: '50%',
              backgroundColor: 'var(--primary-blue)',
              color: '#FFFFFF',
              display: 'flex',
              alignItems: 'center',
              justifyContent: 'center',
              fontWeight: 700,
              fontSize: '0.9rem'
            }}
          >
            {user.name.charAt(0)}
          </div>
          <span style={{ fontSize: '0.875rem', fontWeight: 600, color: 'var(--text-dark)' }}>
            {user.name}
          </span>
        </div>
      )}
    </header>
  );
};

export const SidebarNav: React.FC<NavigationProps> = ({ currentTab, onSelectTab, onLogout }) => {
  const items: { tab: NavTab; label: string; icon: React.ReactNode }[] = [
    { tab: 'dashboard', label: 'Dashboard', icon: <LayoutDashboard size={18} /> },
    { tab: 'upload', label: 'Upload Scan', icon: <UploadCloud size={18} /> },
    { tab: 'history', label: 'Scan History', icon: <History size={18} /> },
    { tab: 'ai-assistant', label: 'AI Assistant', icon: <Bot size={18} /> },
    { tab: 'profile', label: 'Profile', icon: <UserIcon size={18} /> }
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
                gap: 12,
                padding: '12px 16px',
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
              {item.icon}
              {item.label}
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
          Sign Out
        </button>
      </div>
    </aside>
  );
};

export const BottomMobileNav: React.FC<{ currentTab: NavTab; onSelectTab: (tab: NavTab) => void }> = ({ currentTab, onSelectTab }) => {
  // Step B: Include Home, Upload, History/Reports, AI Assistant, and Profile
  const items: { tab: NavTab; label: string; icon: React.ReactNode }[] = [
    { tab: 'dashboard', label: 'Home', icon: <LayoutDashboard size={20} /> },
    { tab: 'upload', label: 'Upload', icon: <UploadCloud size={20} /> },
    { tab: 'history', label: 'History', icon: <History size={20} /> },
    { tab: 'ai-assistant', label: 'AI Assistant', icon: <Bot size={20} /> },
    { tab: 'profile', label: 'Profile', icon: <UserIcon size={20} /> }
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
              gap: 4,
              background: 'none',
              border: 'none',
              fontSize: '0.75rem',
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
