import React, { useState } from 'react';
import { NeuroCleanLogo } from '../components/NeuroCleanLogo';
import { MedicalBackground } from '../components/MedicalBackground';
import { loginUser, registerUser, forgotPassword } from '../services/api';
import { User } from '../types';
import { TranslationBundle } from '../i18n/translations';

interface AuthPagesProps {
  initialMode?: 'welcome' | 'portal' | 'login' | 'register' | 'forgot';
  onLoginSuccess: (user: User) => void;
  t: TranslationBundle;
}

export const AuthPages: React.FC<AuthPagesProps> = ({
  initialMode = 'welcome',
  onLoginSuccess,
  t
}) => {
  const [mode, setMode] = useState<'welcome' | 'portal' | 'login' | 'register' | 'forgot'>(initialMode);
  const [selectedRole, setSelectedRole] = useState<'Doctor' | 'Patient'>('Doctor');

  const [name, setName] = useState('');
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [confirmPassword, setConfirmPassword] = useState('');

  const [loading, setLoading] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [successMsg, setSuccessMsg] = useState<string | null>(null);

  const handleSelectPortal = (role: 'Doctor' | 'Patient') => {
    setSelectedRole(role);
    setError(null);
    setSuccessMsg(null);
    setMode('login');
  };

  const handleLoginSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    setError(null);
    setLoading(true);
    try {
      const res = await loginUser(email, password);
      onLoginSuccess({ ...res.user, role: res.user.role || selectedRole });
    } catch (err: any) {
      setError(err.message || 'Failed to login');
    } finally {
      setLoading(false);
    }
  };

  const handleRegisterSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    setError(null);
    if (password !== confirmPassword) {
      setError(t.errors.passwordMismatch);
      return;
    }
    if (password.length < 6) {
      setError(t.errors.passwordShort);
      return;
    }
    setLoading(true);
    try {
      const res = await registerUser(name, email, password, selectedRole);
      onLoginSuccess({ ...res.user, role: res.user.role || selectedRole });
    } catch (err: any) {
      setError(err.message || 'Registration failed');
    } finally {
      setLoading(false);
    }
  };

  const handleForgotSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    setError(null);
    setLoading(true);
    try {
      const msg = await forgotPassword(email);
      setSuccessMsg(msg);
    } catch (err: any) {
      setError(err.message || 'Action failed');
    } finally {
      setLoading(false);
    }
  };

  return (
    <div
      style={{
        position: 'relative',
        minHeight: '100vh',
        backgroundColor: 'transparent',
        display: 'flex',
        alignItems: 'center',
        justifyContent: 'center',
        padding: '24px 16px'
      }}
    >
      <MedicalBackground />
      <div
        className="card"
        style={{
          position: 'relative',
          zIndex: 1,
          maxWidth: 460,
          width: '100%',
          padding: '40px 32px',
          boxShadow: 'var(--shadow-lg)',
          borderTop: '4px solid var(--primary-blue)'
        }}
      >
        <div style={{ textAlign: 'center', marginBottom: 28 }}>
          <NeuroCleanLogo size={44} showText={false} />
          <h2 style={{ fontSize: '1.5rem', fontWeight: 700, color: 'var(--text-dark)', marginTop: 12 }}>
            NEUROCLEAN
          </h2>
          <p style={{ fontSize: '0.875rem', color: 'var(--text-muted)', marginTop: 4 }}>
            {t.auth.subtitle}
          </p>
        </div>

        {error && (
          <div
            style={{
              padding: '10px 14px',
              backgroundColor: 'var(--status-danger-bg)',
              color: 'var(--status-danger-text)',
              borderRadius: 'var(--radius-md)',
              border: '1px solid var(--status-danger-border)',
              fontSize: '0.875rem',
              marginBottom: 20
            }}
          >
            {error}
          </div>
        )}

        {successMsg && (
          <div
            style={{
              padding: '10px 14px',
              backgroundColor: 'var(--status-success-bg)',
              color: 'var(--status-success-text)',
              borderRadius: 'var(--radius-md)',
              border: '1px solid var(--status-success-border)',
              fontSize: '0.875rem',
              marginBottom: 20
            }}
          >
            {successMsg}
          </div>
        )}

        {/* WELCOME SCREEN */}
        {mode === 'welcome' && (
          <div style={{ textAlign: 'center' }}>
            <h3 style={{ fontSize: '1.3rem', fontWeight: 700, color: 'var(--text-dark)', marginBottom: 10 }}>
              {t.auth.welcomeTitle}
            </h3>
            <p style={{ fontSize: '0.9rem', color: 'var(--text-muted)', lineHeight: 1.6, marginBottom: 24 }}>
              {t.auth.welcomeDesc}
            </p>
            <div style={{ display: 'flex', flexDirection: 'column', gap: 10, textAlign: 'left', marginBottom: 24, padding: 14, borderRadius: 'var(--radius-md)', backgroundColor: 'var(--bg-main)', border: '1px solid var(--border-light)', fontSize: '0.84rem', color: 'var(--text-medium)' }}>
              <div>• Autoencoder MRI &amp; X-Ray denoising preserving anatomy</div>
              <div>• Body-part detection &amp; brain tumour classification</div>
              <div>• Permanent scan history, reports &amp; AI Assistant</div>
            </div>
            <button
              type="button"
              onClick={() => {
                setError(null);
                setSuccessMsg(null);
                setMode('portal');
              }}
              className="btn-primary"
              style={{ width: '100%', padding: '12px 18px', fontSize: '1rem' }}
            >
              {t.auth.getStarted}
            </button>
          </div>
        )}

        {/* PORTAL SELECTION */}
        {mode === 'portal' && (
          <div>
            <div style={{ marginBottom: 16 }}>
              <button
                type="button"
                onClick={() => setMode('welcome')}
                style={{
                  background: 'none',
                  border: 'none',
                  color: 'var(--primary-blue)',
                  fontSize: '0.85rem',
                  fontWeight: 600,
                  cursor: 'pointer',
                  padding: 0
                }}
              >
                ← Back to Welcome
              </button>
            </div>
            <div style={{ marginBottom: 24, textAlign: 'center' }}>
              <h3 style={{ fontSize: '1.25rem', fontWeight: 600, color: 'var(--text-dark)', marginBottom: 4 }}>
                {t.auth.selectPortal}
              </h3>
              <p style={{ fontSize: '0.875rem', color: 'var(--text-muted)' }}>
                {t.auth.selectRoleHint}
              </p>
            </div>

            <div style={{ display: 'flex', flexDirection: 'column', gap: 16 }}>
              <div
                onClick={() => handleSelectPortal('Doctor')}
                style={{
                  padding: '20px',
                  borderRadius: 'var(--radius-md)',
                  border: '1.5px solid var(--border-light)',
                  backgroundColor: 'var(--bg-main)',
                  cursor: 'pointer',
                  display: 'flex',
                  alignItems: 'center',
                  gap: 16,
                  transition: 'all 0.2s ease'
                }}
              >
                <div style={{ width: 44, height: 44, borderRadius: '50%', backgroundColor: 'var(--primary-light)', display: 'flex', alignItems: 'center', justifyContent: 'center', color: 'var(--primary-blue)', fontWeight: 700, flexShrink: 0 }}>
                  DR
                </div>
                <div>
                  <h4 style={{ fontSize: '1.05rem', fontWeight: 600, color: 'var(--text-dark)', marginBottom: 2 }}>{t.auth.doctorPortal}</h4>
                  <p style={{ fontSize: '0.825rem', color: 'var(--text-muted)' }}>{t.auth.doctorDesc}</p>
                </div>
              </div>

              <div
                onClick={() => handleSelectPortal('Patient')}
                style={{
                  padding: '20px',
                  borderRadius: 'var(--radius-md)',
                  border: '1.5px solid var(--border-light)',
                  backgroundColor: 'var(--bg-main)',
                  cursor: 'pointer',
                  display: 'flex',
                  alignItems: 'center',
                  gap: 16,
                  transition: 'all 0.2s ease'
                }}
              >
                <div style={{ width: 44, height: 44, borderRadius: '50%', backgroundColor: 'var(--status-success-bg)', display: 'flex', alignItems: 'center', justifyContent: 'center', color: 'var(--status-success-text)', fontWeight: 700, flexShrink: 0 }}>
                  PT
                </div>
                <div>
                  <h4 style={{ fontSize: '1.05rem', fontWeight: 600, color: 'var(--text-dark)', marginBottom: 2 }}>{t.auth.patientPortal}</h4>
                  <p style={{ fontSize: '0.825rem', color: 'var(--text-muted)' }}>{t.auth.patientDesc}</p>
                </div>
              </div>
            </div>
          </div>
        )}

        {/* LOGIN FORM */}
        {mode === 'login' && (
          <form onSubmit={handleLoginSubmit}>
            <div style={{ marginBottom: 20 }}>
              <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 4 }}>
                <h3 style={{ fontSize: '1.2rem', fontWeight: 600, color: 'var(--text-dark)' }}>
                  {selectedRole} {t.auth.signIn}
                </h3>
                <span className="badge badge-blue">
                  {selectedRole.toUpperCase()} PORTAL
                </span>
              </div>
              <p style={{ fontSize: '0.875rem', color: 'var(--text-muted)' }}>
                {t.auth.selectRoleHint}
              </p>
            </div>

            <div className="form-group">
              <label className="form-label" htmlFor="login-email">{t.auth.email}</label>
              <input
                id="login-email"
                name="email"
                type="email"
                autoComplete="email"
                required
                className="form-input"
                placeholder="name@hospital.org"
                value={email}
                onChange={e => setEmail(e.target.value)}
              />
            </div>

            <div className="form-group">
              <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 6 }}>
                <label className="form-label" htmlFor="login-password" style={{ marginBottom: 0 }}>{t.auth.password}</label>
                <button
                  type="button"
                  onClick={() => { setError(null); setSuccessMsg(null); setMode('forgot'); }}
                  style={{ background: 'none', border: 'none', color: 'var(--primary-blue)', fontSize: '0.8rem', cursor: 'pointer', fontWeight: 500 }}
                >
                  {t.auth.forgotPassword}
                </button>
              </div>
              <input
                id="login-password"
                name="password"
                type="password"
                autoComplete="current-password"
                required
                className="form-input"
                placeholder="••••••••"
                value={password}
                onChange={e => setPassword(e.target.value)}
              />
            </div>

            <button
              type="submit"
              disabled={loading}
              className="btn-primary"
              style={{ width: '100%', marginTop: 8, padding: '12px 0' }}
            >
              {loading ? t.auth.authenticating : `${t.auth.signIn} (${selectedRole})`}
            </button>

            <div style={{ textAlign: 'center', marginTop: 20, fontSize: '0.875rem', color: 'var(--text-muted)' }}>
              <button
                type="button"
                onClick={() => { setError(null); setSuccessMsg(null); setMode('register'); }}
                style={{ background: 'none', border: 'none', color: 'var(--primary-blue)', fontWeight: 600, cursor: 'pointer' }}
              >
                {t.auth.register}
              </button>
            </div>

            <div style={{ textAlign: 'center', marginTop: 12, fontSize: '0.825rem' }}>
              <button
                type="button"
                onClick={() => { setError(null); setSuccessMsg(null); setMode('portal'); }}
                style={{ background: 'none', border: 'none', color: 'var(--text-muted)', cursor: 'pointer' }}
              >
                ← {t.auth.changePortal}
              </button>
            </div>
          </form>
        )}

        {/* REGISTER FORM */}
        {mode === 'register' && (
          <form onSubmit={handleRegisterSubmit}>
            <div style={{ marginBottom: 20 }}>
              <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 4 }}>
                <h3 style={{ fontSize: '1.2rem', fontWeight: 600, color: 'var(--text-dark)' }}>
                  {t.auth.createAccount}
                </h3>
                <span className="badge badge-blue">{selectedRole.toUpperCase()}</span>
              </div>
            </div>

            <div className="form-group">
              <label className="form-label" htmlFor="register-name">{t.auth.fullName}</label>
              <input
                id="register-name"
                name="name"
                type="text"
                autoComplete="name"
                required
                className="form-input"
                placeholder={selectedRole === 'Doctor' ? 'Dr. Sarah Jenkins' : 'John Doe'}
                value={name}
                onChange={e => setName(e.target.value)}
              />
            </div>

            <div className="form-group">
              <label className="form-label" htmlFor="register-email">{t.auth.email}</label>
              <input
                id="register-email"
                name="email"
                type="email"
                autoComplete="email"
                required
                className="form-input"
                placeholder="name@hospital.org"
                value={email}
                onChange={e => setEmail(e.target.value)}
              />
            </div>

            <div className="form-group">
              <label className="form-label" htmlFor="register-password">{t.auth.password}</label>
              <input
                id="register-password"
                name="password"
                type="password"
                autoComplete="new-password"
                required
                className="form-input"
                placeholder="••••••••"
                value={password}
                onChange={e => setPassword(e.target.value)}
              />
            </div>

            <div className="form-group">
              <label className="form-label" htmlFor="register-confirm-password">{t.auth.confirmPassword}</label>
              <input
                id="register-confirm-password"
                name="confirmPassword"
                type="password"
                autoComplete="new-password"
                required
                className="form-input"
                placeholder="••••••••"
                value={confirmPassword}
                onChange={e => setConfirmPassword(e.target.value)}
              />
            </div>

            <button
              type="submit"
              disabled={loading}
              className="btn-primary"
              style={{ width: '100%', marginTop: 8, padding: '12px 0' }}
            >
              {loading ? t.auth.authenticating : t.auth.createAccount}
            </button>

            <div style={{ textAlign: 'center', marginTop: 20, fontSize: '0.875rem', color: 'var(--text-muted)' }}>
              <button
                type="button"
                onClick={() => { setError(null); setSuccessMsg(null); setMode('login'); }}
                style={{ background: 'none', border: 'none', color: 'var(--primary-blue)', fontWeight: 600, cursor: 'pointer' }}
              >
                {t.auth.backToLogin}
              </button>
            </div>
          </form>
        )}

        {/* FORGOT PASSWORD FORM */}
        {mode === 'forgot' && (
          <form onSubmit={handleForgotSubmit}>
            <div style={{ marginBottom: 20 }}>
              <h3 style={{ fontSize: '1.2rem', fontWeight: 600, color: 'var(--text-dark)', marginBottom: 4 }}>
                {t.auth.forgotPassword}
              </h3>
            </div>

            <div className="form-group">
              <label className="form-label">{t.auth.email}</label>
              <input
                type="email"
                required
                className="form-input"
                placeholder="name@hospital.org"
                value={email}
                onChange={e => setEmail(e.target.value)}
              />
            </div>

            <button
              type="submit"
              disabled={loading}
              className="btn-primary"
              style={{ width: '100%', marginTop: 8, padding: '12px 0' }}
            >
              {loading ? '...' : t.auth.forgotPassword}
            </button>

            <div style={{ textAlign: 'center', marginTop: 20, fontSize: '0.875rem' }}>
              <button
                type="button"
                onClick={() => { setError(null); setSuccessMsg(null); setMode('login'); }}
                style={{ background: 'none', border: 'none', color: 'var(--primary-blue)', fontWeight: 500, cursor: 'pointer' }}
              >
                ← {t.auth.backToLogin}
              </button>
            </div>
          </form>
        )}
      </div>
    </div>
  );
};
