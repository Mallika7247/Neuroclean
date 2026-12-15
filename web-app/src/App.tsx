import React, { useState, useEffect } from 'react';
import { User, ScanRecord, UserPreferences, NotificationItem, ThemeMode, LanguageCode, ScanStats } from './types';
import {
  fetchCurrentUser,
  logoutUser,
  fetchScanHistory,
  fetchScanStats,
  fetchNotifications,
  markNotificationRead,
  markAllNotificationsRead,
  deleteNotification
} from './services/api';
import { TRANSLATIONS } from './i18n/translations';

import { Topbar, SidebarNav, BottomMobileNav, NavTab } from './components/Navigation';
import { SplashScreen } from './components/SplashScreen';
import { MedicalBackground } from './components/MedicalBackground';

import { DashboardPage } from './pages/DashboardPage';
import { UploadScanPage } from './pages/UploadScanPage';
import { ResultPage } from './pages/ResultPage';
import { HistoryPage } from './pages/HistoryPage';
import { ProfilePage } from './pages/ProfilePage';
import { AIAssistantPage } from './pages/AIAssistantPage';
import { NotificationsPage } from './pages/NotificationsPage';
import { SettingsPage } from './pages/SettingsPage';
import { FeedbackPage } from './pages/FeedbackPage';
import { HelpPage } from './pages/HelpPage';
import { AuthPages } from './pages/AuthPages';

const DEFAULT_PREFS: UserPreferences = {
  themeMode: (localStorage.getItem('neuroclean_theme') as ThemeMode) || 'light',
  language: (localStorage.getItem('neuroclean_lang') as LanguageCode) || 'en',
  notificationsEnabled: true,
  scanCompletionAlerts: true,
  reportAlerts: true,
  generalAlerts: true,
  shareAnalytics: false,
  shareWithDoctor: true,
  encryptLocalCache: true
};

export function App() {
  const [user, setUser] = useState<User | null>(null);
  const [scans, setScans] = useState<ScanRecord[]>([]);
  const [scanStats, setScanStats] = useState<ScanStats | null>(null);
  const [scansError, setScansError] = useState<string | null>(null);
  const [notifications, setNotifications] = useState<NotificationItem[]>([]);
  const [unreadCount, setUnreadCount] = useState(0);
  const [preferences, setPreferences] = useState<UserPreferences>(DEFAULT_PREFS);
  const [loading, setLoading] = useState(true);
  const [showSplash, setShowSplash] = useState(true);
  const [activeTab, setActiveTab] = useState<NavTab>('dashboard');
  const [selectedScan, setSelectedScan] = useState<ScanRecord | null>(null);
  const [scanOriginTab, setScanOriginTab] = useState<NavTab>('dashboard');
  const [assistantScanContext, setAssistantScanContext] = useState<ScanRecord | null>(null);

  const t = TRANSLATIONS[preferences.language] || TRANSLATIONS.en;

  // Apply Light / Dark / System theme globally
  useEffect(() => {
    localStorage.setItem('neuroclean_theme', preferences.themeMode);
    localStorage.setItem('neuroclean_lang', preferences.language);

    const applyTheme = () => {
      let resolved: 'light' | 'dark' = 'light';
      if (preferences.themeMode === 'dark') {
        resolved = 'dark';
      } else if (preferences.themeMode === 'system') {
        resolved = window.matchMedia && window.matchMedia('(prefers-color-scheme: dark)').matches ? 'dark' : 'light';
      }
      document.documentElement.setAttribute('data-theme', resolved);
    };

    applyTheme();
    const mql = window.matchMedia ? window.matchMedia('(prefers-color-scheme: dark)') : null;
    if (mql && preferences.themeMode === 'system') {
      mql.addEventListener('change', applyTheme);
      return () => mql.removeEventListener('change', applyTheme);
    }
  }, [preferences.themeMode, preferences.language]);

  // Sync state with browser history
  useEffect(() => {
    const handlePopState = (event: PopStateEvent) => {
      if (event.state) {
        if (event.state.selectedScanId) {
          const matched = scans.find(s => s.id === event.state.selectedScanId);
          setSelectedScan(matched || null);
          if (event.state.origin) {
            setScanOriginTab(event.state.origin);
          }
        } else {
          setSelectedScan(null);
          if (event.state.origin) {
            setActiveTab(event.state.origin);
          } else if (event.state.activeTab) {
            setActiveTab(event.state.activeTab);
          }
        }
      } else {
        setSelectedScan(null);
        setActiveTab('dashboard');
      }
    };

    window.addEventListener('popstate', handlePopState);
    return () => window.removeEventListener('popstate', handlePopState);
  }, [scans]);

  const handleTabChange = (tab: NavTab) => {
    setSelectedScan(null);
    setActiveTab(tab);
    window.history.pushState({ activeTab: tab, selectedScanId: null }, '', '#' + tab);
  };

  const handleScanSelect = (scan: ScanRecord | null, origin: NavTab = 'dashboard') => {
    setSelectedScan(scan);
    setScanOriginTab(origin);
    if (scan) {
      window.history.pushState({ activeTab, selectedScanId: scan.id, origin }, '', '#scan-' + scan.id);
    } else {
      window.history.pushState({ activeTab: origin, selectedScanId: null }, '', '#' + origin);
    }
  };

  const refreshScans = async () => {
    try {
      setScansError(null);
      const [history, stats] = await Promise.all([
        fetchScanHistory(),
        fetchScanStats()
      ]);
      setScans(history);
      setScanStats(stats);
    } catch (e: any) {
      setScansError(e?.message || 'Failed to load persisted scans. Please retry.');
    }
  };

  const refreshNotifications = async () => {
    try {
      const res = await fetchNotifications();
      setNotifications(res.notifications || []);
      setUnreadCount(res.unreadCount || 0);
    } catch (e) {}
  };

  useEffect(() => {
    async function loadData() {
      try {
        const u = await fetchCurrentUser();
        setUser(u);
        if (u) {
          if (u.preferences) {
            setPreferences(prev => ({ ...prev, ...u.preferences }));
          }
          await Promise.all([refreshScans(), refreshNotifications()]);
        }
      } catch (e) {
        setUser(null);
      } finally {
        setLoading(false);
      }
    }
    loadData();
  }, []);

  const handleLogout = async () => {
    await logoutUser();
    setUser(null);
    setScans([]);
    setNotifications([]);
    setUnreadCount(0);
    setSelectedScan(null);
    setAssistantScanContext(null);
  };

  if (showSplash) {
    return <SplashScreen onFinish={() => setShowSplash(false)} durationMs={1200} />;
  }

  if (loading) {
    return (
      <div style={{ display: 'flex', minHeight: '100vh', alignItems: 'center', justifyContent: 'center', color: 'var(--primary-blue)', fontWeight: 600 }}>
        Loading NeuroClean...
      </div>
    );
  }

  if (!user) {
    return (
      <AuthPages
        t={t}
        onLoginSuccess={(u) => {
          setUser(u);
          if (u.preferences) {
            setPreferences(prev => ({ ...prev, ...u.preferences }));
          }
          refreshScans();
          refreshNotifications();
        }}
      />
    );
  }

  return (
    <div style={{ position: 'relative', display: 'flex', flexDirection: 'column', minHeight: '100vh', backgroundColor: 'transparent' }}>
      <MedicalBackground />
      <div style={{ position: 'relative', zIndex: 1, display: 'flex', flexDirection: 'column', flex: 1 }}>
      <Topbar
        user={user}
        onSelectTab={handleTabChange}
        unreadCount={unreadCount}
        t={t}
      />

      <div style={{ display: 'flex', flex: 1 }}>
        <SidebarNav
          currentTab={activeTab}
          onSelectTab={handleTabChange}
          user={user}
          onLogout={handleLogout}
          unreadCount={unreadCount}
          t={t}
        />

        <main style={{ flex: 1, padding: '28px 36px', overflowY: 'auto', paddingBottom: 80 }}>
          {selectedScan ? (
            <ResultPage
              scan={selectedScan}
              user={user}
              t={t}
              onBack={() => {
                const destination = scanOriginTab === 'history' ? 'history' : 'dashboard';
                setActiveTab(destination);
                handleScanSelect(null, destination);
                refreshScans();
                refreshNotifications();
              }}
              onNavigateToAssistant={(scanCtx) => {
                setAssistantScanContext(scanCtx);
                handleTabChange('ai-assistant');
              }}
            />
          ) : (
            <>
              {activeTab === 'dashboard' && (
                <DashboardPage
                  user={user}
                  scans={scans}
                  stats={scanStats}
                  t={t}
                  onNavigateUpload={() => handleTabChange('upload')}
                  onSelectScan={(s) => handleScanSelect(s, 'dashboard')}
                />
              )}

              {activeTab === 'upload' && (
                <UploadScanPage
                  t={t}
                  onUploadFailed={() => {
                    refreshScans();
                  }}
                  onScanComplete={(scan) => {
                    handleScanSelect(scan, 'dashboard');
                    refreshScans();
                    refreshNotifications();
                  }}
                />
              )}

              {activeTab === 'history' && (
                <HistoryPage
                  scans={scans}
                  errorMsg={scansError}
                  onRetry={refreshScans}
                  t={t}
                  onSelectScan={(s) => handleScanSelect(s, 'history')}
                  onNavigateUpload={() => handleTabChange('upload')}
                />
              )}

              {activeTab === 'notifications' && (
                <NotificationsPage
                  notifications={notifications}
                  t={t}
                  onMarkRead={async (id) => {
                    await markNotificationRead(id);
                    refreshNotifications();
                  }}
                  onMarkAllRead={async () => {
                    await markAllNotificationsRead();
                    refreshNotifications();
                  }}
                  onDelete={async (id) => {
                    await deleteNotification(id);
                    refreshNotifications();
                  }}
                  onViewScan={(scanId) => {
                    const found = scans.find(s => s.id === scanId);
                    if (found) handleScanSelect(found, 'notifications');
                  }}
                />
              )}

              {activeTab === 'profile' && (
                <ProfilePage
                  user={user}
                  scans={scans}
                  onLogout={handleLogout}
                  onBack={() => handleTabChange('dashboard')}
                />
              )}

              {activeTab === 'ai-assistant' && (
                <AIAssistantPage
                  initialScanContext={assistantScanContext}
                />
              )}

              {activeTab === 'feedback' && (
                <FeedbackPage onBack={() => handleTabChange('dashboard')} />
              )}

              {activeTab === 'help' && (
                <HelpPage
                  onBack={() => handleTabChange('dashboard')}
                  onOpenAssistant={() => handleTabChange('ai-assistant')}
                  onOpenFeedback={() => handleTabChange('feedback')}
                />
              )}

              {activeTab === 'settings' && (
                <SettingsPage
                  user={user}
                  preferences={preferences}
                  t={t}
                  onUserUpdated={(updated) => setUser(updated)}
                  onPreferencesChange={(nextPrefs) => setPreferences(nextPrefs)}
                  onOpenHelp={() => handleTabChange('help')}
                  onScansCleared={() => {
                    setScans([]);
                    setScanStats(null);
                  }}
                  onLogout={handleLogout}
                />
              )}
            </>
          )}
        </main>
      </div>

      <BottomMobileNav
        currentTab={activeTab}
        onSelectTab={handleTabChange}
        t={t}
      />
      </div>
    </div>
  );
}

export default App;
