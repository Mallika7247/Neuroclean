import React, { useState, useEffect } from 'react';
import { User, ScanRecord } from './types';
import { fetchCurrentUser, logoutUser, fetchScanHistory } from './services/api';

import { Topbar, SidebarNav, BottomMobileNav, NavTab } from './components/Navigation';
import { SplashScreen } from './components/SplashScreen';

import { DashboardPage } from './pages/DashboardPage';
import { UploadScanPage } from './pages/UploadScanPage';
import { ResultPage } from './pages/ResultPage';
import { HistoryPage } from './pages/HistoryPage';
import { ProfilePage } from './pages/ProfilePage';
import { AIAssistantPage } from './pages/AIAssistantPage';
import { AuthPages } from './pages/AuthPages';

export function App() {
  const [user, setUser] = useState<User | null>(null);
  const [scans, setScans] = useState<ScanRecord[]>([]);
  const [loading, setLoading] = useState(true);
  const [showSplash, setShowSplash] = useState(true);
  const [activeTab, setActiveTab] = useState<NavTab>('dashboard');
  const [selectedScan, setSelectedScan] = useState<ScanRecord | null>(null);
  const [scanOriginTab, setScanOriginTab] = useState<NavTab>('dashboard');
  const [assistantScanContext, setAssistantScanContext] = useState<ScanRecord | null>(null);

  // Sync state with browser history (Step F: Back Navigation)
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

  useEffect(() => {
    async function loadData() {
      try {
        const u = await fetchCurrentUser();
        setUser(u);
        if (u) {
          try {
            const history = await fetchScanHistory();
            setScans(history);
          } catch (err) {
            setScans([]);
          }
        }
      } catch (e) {
        setUser(null);
      } finally {
        setLoading(false);
      }
    }
    loadData();
  }, []);

  const refreshScans = async () => {
    if (!user) return;
    try {
      const history = await fetchScanHistory();
      setScans(history);
    } catch (e) {}
  };

  const handleLogout = async () => {
    await logoutUser();
    setUser(null);
    setScans([]);
    setSelectedScan(null);
    setAssistantScanContext(null);
  };

  if (showSplash) {
    return <SplashScreen onFinish={() => setShowSplash(false)} durationMs={1500} />;
  }

  if (loading) {
    return (
      <div style={{ display: 'flex', minHeight: '100vh', alignItems: 'center', justifyContent: 'center', color: 'var(--primary-blue)', fontWeight: 600 }}>
        Loading NeuroClean...
      </div>
    );
  }

  if (!user) {
    return <AuthPages onLoginSuccess={(u) => { setUser(u); refreshScans(); }} />;
  }

  return (
    <div style={{ display: 'flex', flexDirection: 'column', minHeight: '100vh', backgroundColor: 'var(--bg-main)' }}>
      <Topbar
        user={user}
        onSelectTab={handleTabChange}
      />

      <div style={{ display: 'flex', flex: 1 }}>
        <SidebarNav
          currentTab={activeTab}
          onSelectTab={handleTabChange}
          user={user}
          onLogout={handleLogout}
        />

        <main style={{ flex: 1, padding: '28px 36px', overflowY: 'auto', paddingBottom: 80 }}>
          {selectedScan ? (
            <ResultPage
              scan={selectedScan}
              user={user}
              onBack={() => {
                // Step F: Upload -> Result returns to Dashboard; History -> Result returns to History!
                const destination = scanOriginTab === 'history' ? 'history' : 'dashboard';
                setActiveTab(destination);
                handleScanSelect(null, destination);
                refreshScans();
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
                  onNavigateUpload={() => handleTabChange('upload')}
                  onSelectScan={(s) => handleScanSelect(s, 'dashboard')}
                />
              )}

              {activeTab === 'upload' && (
                <UploadScanPage
                  onScanComplete={(scan) => {
                    handleScanSelect(scan, 'dashboard');
                    refreshScans();
                  }}
                />
              )}

              {activeTab === 'history' && (
                <HistoryPage
                  scans={scans}
                  onSelectScan={(s) => handleScanSelect(s, 'history')}
                  onNavigateUpload={() => handleTabChange('upload')}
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
            </>
          )}
        </main>
      </div>

      {/* Step B: Bottom mobile navigation bar including Upload */}
      <BottomMobileNav
        currentTab={activeTab}
        onSelectTab={handleTabChange}
      />
    </div>
  );
}

export default App;
