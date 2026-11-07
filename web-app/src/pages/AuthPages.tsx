import React, { useState } from 'react';
import { NeuroCleanLogo } from '../components/NeuroCleanLogo';
import { loginUser, registerUser, forgotPassword } from '../services/api';
import { User } from '../types';

interface AuthPagesProps {
  initialMode?: 'portal' | 'login' | 'register' | 'forgot';
  onLoginSuccess: (user: User) => void;
}

export const AuthPages: React.FC<AuthPagesProps> = ({
  initialMode = 'portal',
  onLoginSuccess
}) => {
  const [mode, setMode] = useState<'portal' | 'login' | 'register' | 'forgot'>(initialMode);
  const [selectedRole, setSelectedRole] = useState<'Doctor' | 'Patient'>('Doctor');
  
  // Form state
  const [name, setName] = useState('Dr. Sarah Jenkins');
  const [email, setEmail] = useState('sarah.jenkins@hospital.org');
  const [password, setPassword] = useState('password123');
  const [confirmPassword, setConfirmPassword] = useState('password123');
  
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [successMsg, setSuccessMsg] = useState<string | null>(null);

  const handleSelectPortal = (role: 'Doctor' | 'Patient') => {
    setSelectedRole(role);
    if (role === 'Patient') {
      setEmail('john.doe@hospital.org');
      setName('John Doe');
    } else {
      setEmail('sarah.jenkins@hospital.org');
      setName('Dr. Sarah Jenkins');
    }
    setMode('login');
  };

  const handleLoginSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    setError(null);
    setLoading(true);
    try {
      const res = await loginUser(email, password);
      onLoginSuccess({ ...res.user, role: selectedRole });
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
      setError('Passwords do not match.');
      return;
    }
    setLoading(true);
    try {
      const res = await registerUser(name, email, password);
      onLoginSuccess({ ...res.user, role: selectedRole });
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
        minHeight: '100vh',
        backgroundColor: 'var(--bg-main)',
        display: 'flex',
        alignItems: 'center',
        justifyContent: 'center',
        padding: '24px 16px'
      }}
    >
      <div
        className="card"
        style={{
          maxWidth: 440,
          width: '100%',
          padding: '40px 32px',
          boxShadow: 'var(--shadow-md)'
        }}
      >
        <div style={{ textAlign: 'center', marginBottom: 28 }}>
          <NeuroCleanLogo size={44} showText={false} />
          <h2 style={{ fontSize: '1.5rem', fontWeight: 700, color: 'var(--text-dark)', marginTop: 12 }}>
            NEUROCLEAN
          </h2>
          <p style={{ fontSize: '0.875rem', color: 'var(--text-muted)', marginTop: 4 }}>
            AI Medical Image Support Platform
          </p>
        </div>

        {error && (
          <div
            style={{
              padding: '10px 14px',
              backgroundColor: 'var(--status-alert-bg)',
              color: 'var(--status-alert-text)',
              borderRadius: 'var(--radius-md)',
              border: '1px solid var(--status-alert-border)',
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

        {/* PORTAL SELECTION */}
        {mode === 'portal' && (
          <div>
            <div style={{ marginBottom: 24, textAlign: 'center' }}>
              <h3 style={{ fontSize: '1.25rem', fontWeight: 600, color: 'var(--text-dark)', marginBottom: 4 }}>
                Select Your Clinical Portal
              </h3>
              <p style={{ fontSize: '0.875rem', color: 'var(--text-muted)' }}>
                Choose your access level to continue to sign in.
              </p>
            </div>

            <div style={{ display: 'flex', flexDirection: 'column', gap: 16 }}>
              <div
                onClick={() => handleSelectPortal('Doctor')}
                style={{
                  padding: '20px',
                  borderRadius: 'var(--radius-md)',
                  border: '1.5px solid var(--border-color)',
                  backgroundColor: 'white',
                  cursor: 'pointer',
                  display: 'flex',
                  alignItems: 'center',
                  gap: 16,
                  transition: 'all 0.2s ease'
                }}
              >
                <div style={{ width: 44, height: 44, borderRadius: '50%', backgroundColor: '#E0F2FE', display: 'flex', alignItems: 'center', justifyContent: 'center', color: '#0369A1', fontWeight: 700 }}>
                  DR
                </div>
                <div>
                  <h4 style={{ fontSize: '1.05rem', fontWeight: 600, color: 'var(--text-dark)', marginBottom: 2 }}>Doctor Portal</h4>
                  <p style={{ fontSize: '0.825rem', color: 'var(--text-muted)' }}>Analyze MRI scans, denoising, and clinical reports</p>
                </div>
              </div>

              <div
                onClick={() => handleSelectPortal('Patient')}
                style={{
                  padding: '20px',
                  borderRadius: 'var(--radius-md)',
                  border: '1.5px solid var(--border-color)',
                  backgroundColor: 'white',
                  cursor: 'pointer',
                  display: 'flex',
                  alignItems: 'center',
                  gap: 16,
                  transition: 'all 0.2s ease'
                }}
              >
                <div style={{ width: 44, height: 44, borderRadius: '50%', backgroundColor: '#DCFCE7', display: 'flex', alignItems: 'center', justifyContent: 'center', color: '#15803D', fontWeight: 700 }}>
                  PT
                </div>
                <div>
                  <h4 style={{ fontSize: '1.05rem', fontWeight: 600, color: 'var(--text-dark)', marginBottom: 2 }}>Patient Portal</h4>
                  <p style={{ fontSize: '0.825rem', color: 'var(--text-muted)' }}>Upload MRI/X-Ray scans and view diagnostic reports</p>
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
                  {selectedRole} Sign In
                </h3>
                <span style={{ fontSize: '0.75rem', fontWeight: 600, padding: '3px 8px', borderRadius: 6, backgroundColor: selectedRole === 'Doctor' ? '#E0F2FE' : '#DCFCE7', color: selectedRole === 'Doctor' ? '#0369A1' : '#15803D' }}>
                  {selectedRole.toUpperCase()} PORTAL
                </span>
              </div>
              <p style={{ fontSize: '0.875rem', color: 'var(--text-muted)' }}>
                Enter your credentials to access clinical tools.
              </p>
            </div>

            <div className="form-group">
              <label className="form-label">Email Address</label>
              <input
                type="email"
                required
                className="form-input"
                placeholder="doctor@hospital.org"
                value={email}
                onChange={e => setEmail(e.target.value)}
              />
            </div>

            <div className="form-group">
              <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 6 }}>
                <label className="form-label" style={{ marginBottom: 0 }}>Password</label>
                <button
                  type="button"
                  onClick={() => { setError(null); setSuccessMsg(null); setMode('forgot'); }}
                  style={{ background: 'none', border: 'none', color: 'var(--primary-blue)', fontSize: '0.8rem', cursor: 'pointer', fontWeight: 500 }}
                >
                  Forgot Password?
                </button>
              </div>
              <input
                type="password"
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
              {loading ? 'Authenticating...' : `Sign In as ${selectedRole}`}
            </button>

            <div style={{ textAlign: 'center', marginTop: 20, fontSize: '0.875rem', color: 'var(--text-muted)' }}>
              Don't have a clinical account?{' '}
              <button
                type="button"
                onClick={() => { setError(null); setSuccessMsg(null); setMode('register'); }}
                style={{ background: 'none', border: 'none', color: 'var(--primary-blue)', fontWeight: 600, cursor: 'pointer' }}
              >
                Register
              </button>
            </div>

            <div style={{ textAlign: 'center', marginTop: 14, fontSize: '0.825rem' }}>
              <button
                type="button"
                onClick={() => { setError(null); setSuccessMsg(null); setMode('portal'); }}
                style={{ background: 'none', border: 'none', color: 'var(--text-muted)', cursor: 'pointer' }}
              >
                ? Change Portal
              </button>
            </div>
          </form>
        )}

        {/* REGISTER FORM */}
        {mode === 'register' && (
          <form onSubmit={handleRegisterSubmit}>
            <div style={{ marginBottom: 20 }}>
              <h3 style={{ fontSize: '1.2rem', fontWeight: 600, color: 'var(--text-dark)', marginBottom: 4 }}>
                Create {selectedRole} Account
              </h3>
              <p style={{ fontSize: '0.875rem', color: 'var(--text-muted)' }}>
                Register to save MRI/X-Ray scan records.
              </p>
            </div>

            <div className="form-group">
              <label className="form-label">Full Name & Title</label>
              <input
                type="text"
                required
                className="form-input"
                placeholder="Dr. John Doe"
                value={name}
                onChange={e => setName(e.target.value)}
              />
            </div>

            <div className="form-group">
              <label className="form-label">Email Address</label>
              <input
                type="email"
                required
                className="form-input"
                placeholder="name@hospital.org"
                value={email}
                onChange={e => setEmail(e.target.value)}
              />
            </div>

            <div className="form-group">
              <label className="form-label">Password</label>
              <input
                type="password"
                required
                className="form-input"
                placeholder="••••••••"
                value={password}
                onChange={e => setPassword(e.target.value)}
              />
            </div>

            <div className="form-group">
              <label className="form-label">Confirm Password</label>
              <input
                type="password"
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
              {loading ? 'Creating Account...' : 'Register Account'}
            </button>

            <div style={{ textAlign: 'center', marginTop: 24, fontSize: '0.875rem', color: 'var(--text-muted)' }}>
              Already registered?{' '}
              <button
                type="button"
                onClick={() => { setError(null); setSuccessMsg(null); setMode('login'); }}
                style={{ background: 'none', border: 'none', color: 'var(--primary-blue)', fontWeight: 600, cursor: 'pointer' }}
              >
                Sign In
              </button>
            </div>
          </form>
        )}

        {/* FORGOT PASSWORD FORM */}
        {mode === 'forgot' && (
          <form onSubmit={handleForgotSubmit}>
            <div style={{ marginBottom: 20 }}>
              <h3 style={{ fontSize: '1.2rem', fontWeight: 600, color: 'var(--text-dark)', marginBottom: 4 }}>
                Reset Password
              </h3>
              <p style={{ fontSize: '0.875rem', color: 'var(--text-muted)' }}>
                Enter your registered email to receive password reset instructions.
              </p>
            </div>

            <div className="form-group">
              <label className="form-label">Email Address</label>
              <input
                type="email"
                required
                className="form-input"
                placeholder="doctor@hospital.org"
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
              {loading ? 'Sending Request...' : 'Send Reset Instructions'}
            </button>

            <div style={{ textAlign: 'center', marginTop: 24, fontSize: '0.875rem' }}>
              <button
                type="button"
                onClick={() => { setError(null); setSuccessMsg(null); setMode('login'); }}
                style={{ background: 'none', border: 'none', color: 'var(--primary-blue)', fontWeight: 500, cursor: 'pointer' }}
              >
                ? Back to Login
              </button>
            </div>
          </form>
        )}
      </div>
    </div>
  );
};
