import React, { useState } from 'react';
import { User, ThemeMode, LanguageCode, UserPreferences } from '../types';
import { TranslationBundle } from '../i18n/translations';
import {
  updateUserProfile,
  changeUserPassword,
  updateUserPreferences,
  exportAccountData,
  clearAllScans,
  deleteAccountPermanently
} from '../services/api';
import {
  UserCog, KeyRound, Sun, Moon, Monitor, Globe, Bell, Shield,
  Database, HelpCircle, Info, LogOut, Download, Trash2, CheckCircle2, AlertCircle
} from 'lucide-react';

interface SettingsPageProps {
  user: User;
  preferences: UserPreferences;
  onUserUpdated: (user: User) => void;
  onPreferencesChange: (prefs: UserPreferences) => void;
  onOpenHelp: () => void;
  onScansCleared: () => void;
  onLogout: () => void;
  t: TranslationBundle;
}

export const SettingsPage: React.FC<SettingsPageProps> = ({
  user,
  preferences,
  onUserUpdated,
  onPreferencesChange,
  onOpenHelp,
  onScansCleared,
  onLogout,
  t
}) => {
  // Profile edit state
  const [name, setName] = useState(user.name);
  const [phone, setPhone] = useState(user.phone || '');
  const [specialization, setSpecialization] = useState(user.specialization || '');

  // Password change state
  const [currentPassword, setCurrentPassword] = useState('');
  const [newPassword, setNewPassword] = useState('');
  const [confirmPassword, setConfirmPassword] = useState('');

  // Status feedback
  const [feedback, setFeedback] = useState<{ type: 'success' | 'error'; text: string } | null>(null);
  const [busy, setBusy] = useState(false);
  const [showAbout, setShowAbout] = useState(false);

  const showMessage = (type: 'success' | 'error', text: string) => {
    setFeedback({ type, text });
    setTimeout(() => setFeedback(null), 5000);
  };

  const handleSaveProfile = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!name.trim()) {
      showMessage('error', 'Name cannot be empty.');
      return;
    }
    setBusy(true);
    try {
      const updated = await updateUserProfile(name.trim(), phone.trim(), specialization.trim());
      onUserUpdated(updated);
      showMessage('success', t.settings.savedToast);
    } catch (err: any) {
      showMessage('error', err.message || t.errors.generic);
    } finally {
      setBusy(false);
    }
  };

  const handleChangePassword = async (e: React.FormEvent) => {
    e.preventDefault();
    if (newPassword.length < 6) {
      showMessage('error', t.errors.passwordShort);
      return;
    }
    if (newPassword !== confirmPassword) {
      showMessage('error', t.errors.passwordMismatch);
      return;
    }
    setBusy(true);
    try {
      const msg = await changeUserPassword(currentPassword, newPassword);
      setCurrentPassword('');
      setNewPassword('');
      setConfirmPassword('');
      showMessage('success', msg);
    } catch (err: any) {
      showMessage('error', err.message || t.errors.generic);
    } finally {
      setBusy(false);
    }
  };

  const patchPrefs = async (partial: Partial<UserPreferences>) => {
    const nextPrefs: UserPreferences = { ...preferences, ...partial };
    onPreferencesChange(nextPrefs);
    try {
      const saved = await updateUserPreferences(partial);
      onPreferencesChange(saved);
      showMessage('success', t.settings.savedToast);
    } catch (err: any) {
      showMessage('error', err.message || t.errors.generic);
    }
  };

  const handleExportData = async () => {
    setBusy(true);
    try {
      const payload = await exportAccountData();
      const blob = new Blob([JSON.stringify(payload, null, 2)], { type: 'application/json' });
      const url = URL.createObjectURL(blob);
      const a = document.createElement('a');
      a.href = url;
      a.download = `NeuroClean_Export_${user.id}.json`;
      document.body.appendChild(a);
      a.click();
      document.body.removeChild(a);
      URL.revokeObjectURL(url);
      showMessage('success', 'Data export downloaded.');
    } catch (err: any) {
      showMessage('error', err.message || t.errors.generic);
    } finally {
      setBusy(false);
    }
  };

  const handleClearScans = async () => {
    if (!window.confirm('Clear all uploaded scan records from your archive? This cannot be undone.')) return;
    setBusy(true);
    try {
      const count = await clearAllScans();
      onScansCleared();
      showMessage('success', `Cleared ${count} scan records.`);
    } catch (err: any) {
      showMessage('error', err.message || t.errors.generic);
    } finally {
      setBusy(false);
    }
  };

  const handleDeleteAccount = async () => {
    if (!window.confirm('Permanently delete your NeuroClean account and all associated scans?')) return;
    setBusy(true);
    try {
      await deleteAccountPermanently();
      onLogout();
    } catch (err: any) {
      showMessage('error', err.message || t.errors.generic);
      setBusy(false);
    }
  };

  return (
    <div style={{ maxWidth: 880, margin: '0 auto', display: 'flex', flexDirection: 'column', gap: 22 }}>
      <div>
        <h1 style={{ fontSize: '1.75rem', fontWeight: 700, color: 'var(--text-dark)' }}>
          {t.settings.title}
        </h1>
        <p style={{ fontSize: '0.95rem', color: 'var(--text-muted)', marginTop: 4 }}>
          {t.settings.subtitle}
        </p>
      </div>

      {feedback && (
        <div
          style={{
            padding: '12px 16px',
            borderRadius: 'var(--radius-md)',
            backgroundColor: feedback.type === 'success' ? 'var(--status-success-bg)' : 'var(--status-danger-bg)',
            border: `1px solid ${feedback.type === 'success' ? 'var(--status-success-border)' : 'var(--status-danger-border)'}`,
            color: feedback.type === 'success' ? 'var(--status-success-text)' : 'var(--status-danger-text)',
            display: 'flex',
            alignItems: 'center',
            gap: 10,
            fontSize: '0.9rem',
            fontWeight: 500
          }}
        >
          {feedback.type === 'success' ? <CheckCircle2 size={18} /> : <AlertCircle size={18} />}
          {feedback.text}
        </div>
      )}

      {/* 1. ACCOUNT SETTINGS */}
      <div className="card">
        <div style={{ display: 'flex', alignItems: 'center', gap: 10, marginBottom: 14 }}>
          <UserCog size={20} style={{ color: 'var(--primary-blue)' }} />
          <h2 style={{ fontSize: '1.15rem', fontWeight: 700, color: 'var(--text-dark)' }}>{t.settings.accountSettings}</h2>
        </div>
        <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(200px, 1fr))', gap: 14 }}>
          <div style={{ padding: 12, borderRadius: 'var(--radius-md)', backgroundColor: 'var(--bg-main)', border: '1px solid var(--border-light)' }}>
            <span style={{ fontSize: '0.78rem', color: 'var(--text-muted)' }}>Portal Role</span>
            <div style={{ fontWeight: 700, color: 'var(--primary-blue)' }}>{user.role || 'Patient'}</div>
          </div>
          <div style={{ padding: 12, borderRadius: 'var(--radius-md)', backgroundColor: 'var(--bg-main)', border: '1px solid var(--border-light)' }}>
            <span style={{ fontSize: '0.78rem', color: 'var(--text-muted)' }}>Email</span>
            <div style={{ fontWeight: 600, color: 'var(--text-dark)' }}>{user.email}</div>
          </div>
          <div style={{ padding: 12, borderRadius: 'var(--radius-md)', backgroundColor: 'var(--bg-main)', border: '1px solid var(--border-light)' }}>
            <span style={{ fontSize: '0.78rem', color: 'var(--text-muted)' }}>Account ID</span>
            <div style={{ fontWeight: 600, color: 'var(--text-dark)', fontSize: '0.85rem' }}>{user.id}</div>
          </div>
        </div>
      </div>

      {/* 2. EDIT PROFILE */}
      <form className="card" onSubmit={handleSaveProfile}>
        <h2 style={{ fontSize: '1.15rem', fontWeight: 700, color: 'var(--text-dark)', marginBottom: 16 }}>
          {t.settings.editProfile}
        </h2>
        <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(240px, 1fr))', gap: 16 }}>
          <div className="form-group" style={{ marginBottom: 0 }}>
            <label className="form-label">{t.auth.fullName}</label>
            <input className="form-input" value={name} onChange={e => setName(e.target.value)} required />
          </div>
          <div className="form-group" style={{ marginBottom: 0 }}>
            <label className="form-label">Phone</label>
            <input className="form-input" value={phone} onChange={e => setPhone(e.target.value)} placeholder="+91 98765 43210" />
          </div>
          {user.role === 'Doctor' && (
            <div className="form-group" style={{ marginBottom: 0 }}>
              <label className="form-label">Medical Specialization</label>
              <input className="form-input" value={specialization} onChange={e => setSpecialization(e.target.value)} placeholder="Neuro-Radiologist" />
            </div>
          )}
        </div>
        <div style={{ marginTop: 16 }}>
          <button type="submit" disabled={busy} className="btn-primary">
            {t.settings.saveProfile}
          </button>
        </div>
      </form>

      {/* 3. CHANGE PASSWORD */}
      <form className="card" onSubmit={handleChangePassword}>
        <div style={{ display: 'flex', alignItems: 'center', gap: 10, marginBottom: 16 }}>
          <KeyRound size={20} style={{ color: 'var(--primary-blue)' }} />
          <h2 style={{ fontSize: '1.15rem', fontWeight: 700, color: 'var(--text-dark)' }}>{t.settings.changePassword}</h2>
        </div>
        <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(220px, 1fr))', gap: 16 }}>
          <div className="form-group" style={{ marginBottom: 0 }}>
            <label className="form-label">Current Password</label>
            <input type="password" className="form-input" value={currentPassword} onChange={e => setCurrentPassword(e.target.value)} required />
          </div>
          <div className="form-group" style={{ marginBottom: 0 }}>
            <label className="form-label">New Password</label>
            <input type="password" className="form-input" value={newPassword} onChange={e => setNewPassword(e.target.value)} required />
          </div>
          <div className="form-group" style={{ marginBottom: 0 }}>
            <label className="form-label">{t.auth.confirmPassword}</label>
            <input type="password" className="form-input" value={confirmPassword} onChange={e => setConfirmPassword(e.target.value)} required />
          </div>
        </div>
        <div style={{ marginTop: 16 }}>
          <button type="submit" disabled={busy} className="btn-secondary">
            {t.settings.updatePassword}
          </button>
        </div>
      </form>

      {/* 4. THEME PREFERENCES */}
      <div className="card">
        <div style={{ display: 'flex', alignItems: 'center', gap: 10, marginBottom: 14 }}>
          <Sun size={20} style={{ color: 'var(--primary-blue)' }} />
          <h2 style={{ fontSize: '1.15rem', fontWeight: 700, color: 'var(--text-dark)' }}>{t.settings.themePreferences}</h2>
        </div>
        <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(160px, 1fr))', gap: 12 }}>
          {([
            { mode: 'light' as ThemeMode, label: t.settings.themeLight, icon: <Sun size={18} /> },
            { mode: 'dark' as ThemeMode, label: t.settings.themeDark, icon: <Moon size={18} /> },
            { mode: 'system' as ThemeMode, label: t.settings.themeSystem, icon: <Monitor size={18} /> }
          ]).map(opt => {
            const active = preferences.themeMode === opt.mode;
            return (
              <button
                key={opt.mode}
                type="button"
                onClick={() => patchPrefs({ themeMode: opt.mode })}
                className={active ? 'btn-primary' : 'btn-outline'}
                style={{ justifyContent: 'center', padding: '12px 16px' }}
              >
                {opt.icon}
                {opt.label}
              </button>
            );
          })}
        </div>
      </div>

      {/* 5. LANGUAGE PREFERENCES */}
      <div className="card">
        <div style={{ display: 'flex', alignItems: 'center', gap: 10, marginBottom: 14 }}>
          <Globe size={20} style={{ color: 'var(--primary-blue)' }} />
          <h2 style={{ fontSize: '1.15rem', fontWeight: 700, color: 'var(--text-dark)' }}>{t.settings.languagePreferences}</h2>
        </div>
        <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(160px, 1fr))', gap: 12 }}>
          {([
            { code: 'en' as LanguageCode, label: 'English' },
            { code: 'te' as LanguageCode, label: 'తెలుగు (Telugu)' },
            { code: 'hi' as LanguageCode, label: 'हिन्दी (Hindi)' }
          ]).map(lang => {
            const active = preferences.language === lang.code;
            return (
              <button
                key={lang.code}
                type="button"
                onClick={() => patchPrefs({ language: lang.code })}
                className={active ? 'btn-primary' : 'btn-outline'}
                style={{ justifyContent: 'center', padding: '12px 16px' }}
              >
                {lang.label}
              </button>
            );
          })}
        </div>
      </div>

      {/* 6. NOTIFICATION PREFERENCES */}
      <div className="card">
        <div style={{ display: 'flex', alignItems: 'center', gap: 10, marginBottom: 14 }}>
          <Bell size={20} style={{ color: 'var(--primary-blue)' }} />
          <h2 style={{ fontSize: '1.15rem', fontWeight: 700, color: 'var(--text-dark)' }}>{t.settings.notificationPreferences}</h2>
        </div>
        <div style={{ display: 'flex', flexDirection: 'column', gap: 12 }}>
          {([
            { key: 'notificationsEnabled' as const, label: t.settings.enableNotifications },
            { key: 'scanCompletionAlerts' as const, label: t.settings.scanAlerts },
            { key: 'reportAlerts' as const, label: t.settings.reportAlerts },
            { key: 'generalAlerts' as const, label: t.settings.generalAlerts }
          ]).map(item => (
            <label
              key={item.key}
              style={{
                display: 'flex',
                justifyContent: 'space-between',
                alignItems: 'center',
                padding: '10px 14px',
                borderRadius: 'var(--radius-md)',
                backgroundColor: 'var(--bg-main)',
                border: '1px solid var(--border-light)',
                cursor: 'pointer'
              }}
            >
              <span style={{ fontSize: '0.92rem', fontWeight: 500, color: 'var(--text-dark)' }}>{item.label}</span>
              <input
                type="checkbox"
                checked={preferences[item.key]}
                onChange={(e) => patchPrefs({ [item.key]: e.target.checked })}
                style={{ width: 18, height: 18, accentColor: 'var(--primary-blue)' }}
              />
            </label>
          ))}
        </div>
      </div>

      {/* 7. PRIVACY SETTINGS */}
      <div className="card">
        <div style={{ display: 'flex', alignItems: 'center', gap: 10, marginBottom: 14 }}>
          <Shield size={20} style={{ color: 'var(--primary-blue)' }} />
          <h2 style={{ fontSize: '1.15rem', fontWeight: 700, color: 'var(--text-dark)' }}>{t.settings.privacySettings}</h2>
        </div>
        <div style={{ display: 'flex', flexDirection: 'column', gap: 12 }}>
          <label
            style={{
              display: 'flex',
              justifyContent: 'space-between',
              alignItems: 'center',
              padding: '10px 14px',
              borderRadius: 'var(--radius-md)',
              backgroundColor: 'var(--bg-main)',
              border: '1px solid var(--border-light)',
              cursor: 'pointer'
            }}
          >
            <span style={{ fontSize: '0.92rem', color: 'var(--text-dark)' }}>{t.settings.shareAnalytics}</span>
            <input
              type="checkbox"
              checked={preferences.shareAnalytics}
              onChange={(e) => patchPrefs({ shareAnalytics: e.target.checked })}
              style={{ width: 18, height: 18, accentColor: 'var(--primary-blue)' }}
            />
          </label>
          <label
            style={{
              display: 'flex',
              justifyContent: 'space-between',
              alignItems: 'center',
              padding: '10px 14px',
              borderRadius: 'var(--radius-md)',
              backgroundColor: 'var(--bg-main)',
              border: '1px solid var(--border-light)',
              cursor: 'pointer'
            }}
          >
            <span style={{ fontSize: '0.92rem', color: 'var(--text-dark)' }}>{t.settings.shareWithDoctor}</span>
            <input
              type="checkbox"
              checked={preferences.shareWithDoctor !== false}
              onChange={(e) => patchPrefs({ shareWithDoctor: e.target.checked })}
              style={{ width: 18, height: 18, accentColor: 'var(--primary-blue)' }}
            />
          </label>
          <label
            style={{
              display: 'flex',
              justifyContent: 'space-between',
              alignItems: 'center',
              padding: '10px 14px',
              borderRadius: 'var(--radius-md)',
              backgroundColor: 'var(--bg-main)',
              border: '1px solid var(--border-light)',
              cursor: 'pointer'
            }}
          >
            <span style={{ fontSize: '0.92rem', color: 'var(--text-dark)' }}>{t.settings.encryptCache}</span>
            <input
              type="checkbox"
              checked={preferences.encryptLocalCache}
              onChange={(e) => patchPrefs({ encryptLocalCache: e.target.checked })}
              style={{ width: 18, height: 18, accentColor: 'var(--primary-blue)' }}
            />
          </label>
        </div>
      </div>

      {/* 8. DATA MANAGEMENT */}
      <div className="card">
        <div style={{ display: 'flex', alignItems: 'center', gap: 10, marginBottom: 14 }}>
          <Database size={20} style={{ color: 'var(--primary-blue)' }} />
          <h2 style={{ fontSize: '1.15rem', fontWeight: 700, color: 'var(--text-dark)' }}>{t.settings.dataManagement}</h2>
        </div>
        <div style={{ display: 'flex', gap: 12, flexWrap: 'wrap' }}>
          <button type="button" onClick={handleExportData} disabled={busy} className="btn-secondary">
            <Download size={16} />
            {t.settings.exportData}
          </button>
          <button type="button" onClick={handleClearScans} disabled={busy} className="btn-outline" style={{ color: 'var(--status-warning-text)' }}>
            <Trash2 size={16} />
            {t.settings.clearHistory}
          </button>
          <button type="button" onClick={handleDeleteAccount} disabled={busy} className="btn-outline" style={{ color: 'var(--status-danger-text)', borderColor: 'var(--status-danger-border)' }}>
            <Trash2 size={16} />
            {t.settings.deleteAccount}
          </button>
        </div>
      </div>

      {/* 9, 10, 11. HELP, ABOUT & LOGOUT */}
      <div className="card" style={{ display: 'flex', flexDirection: 'column', gap: 12 }}>
        <button type="button" onClick={onOpenHelp} className="btn-outline" style={{ justifyContent: 'flex-start' }}>
          <HelpCircle size={18} style={{ color: 'var(--primary-blue)' }} />
          {t.settings.helpSupport}
        </button>

        <button type="button" onClick={() => setShowAbout(!showAbout)} className="btn-outline" style={{ justifyContent: 'flex-start' }}>
          <Info size={18} style={{ color: 'var(--primary-blue)' }} />
          {t.settings.about}
        </button>

        {showAbout && (
          <div style={{ padding: 14, borderRadius: 'var(--radius-md)', backgroundColor: 'var(--bg-main)', border: '1px solid var(--border-light)', fontSize: '0.88rem', color: 'var(--text-medium)' }}>
            <strong>NeuroClean v2.1.0</strong> — Real-Time AI-Based MRI Denoising, Body Part Classification, Grad-CAM Attention Visualization & Clinical Image Support Platform. All outputs require medical professional review.
          </div>
        )}

        <button
          type="button"
          onClick={onLogout}
          className="btn-outline"
          style={{
            justifyContent: 'flex-start',
            color: 'var(--status-danger-text)',
            borderColor: 'var(--status-danger-border)',
            backgroundColor: 'var(--status-danger-bg)'
          }}
        >
          <LogOut size={18} />
          {t.settings.logout}
        </button>
      </div>
    </div>
  );
};
