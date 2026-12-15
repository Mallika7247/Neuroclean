import React from 'react';
import { User, ScanRecord } from '../types';
import { Mail, ShieldCheck, LogOut, ArrowLeft, Calendar, FileText } from 'lucide-react';

interface ProfilePageProps {
  user: User;
  scans: ScanRecord[];
  onLogout: () => void;
  onBack?: () => void;
}

export const ProfilePage: React.FC<ProfilePageProps> = ({ user, scans, onLogout, onBack }) => {
  const mriCount = scans.filter(s => s.scanType === 'MRI').length;
  const xrayCount = scans.filter(s => s.scanType === 'X-Ray').length;

  return (
    <div style={{ maxWidth: 720, margin: '0 auto', display: 'flex', flexDirection: 'column', gap: 24 }}>
      {onBack && (
        <div>
          <button
            onClick={onBack}
            className="btn-outline"
            style={{ display: 'flex', alignItems: 'center', gap: 8, padding: '8px 16px', fontSize: '0.9rem' }}
          >
            <ArrowLeft size={16} />
            Back to Dashboard
          </button>
        </div>
      )}

      <div>
        <h1 style={{ fontSize: '1.75rem', fontWeight: 700, color: 'var(--text-dark)' }}>
          User Profile & Credentials
        </h1>
        <p style={{ fontSize: '0.95rem', color: 'var(--text-muted)', marginTop: 4 }}>
          Authenticated account details and diagnostic scan activity.
        </p>
      </div>

      {/* USER CARD */}
      <div
        className="card"
        style={{
          display: 'flex',
          alignItems: 'center',
          gap: 24,
          padding: 28,
          background: 'var(--gradient-surface-accent)',
          borderColor: 'var(--primary-border)'
        }}
      >
        <div
          style={{
            width: 72,
            height: 72,
            borderRadius: '50%',
            background: 'var(--gradient-medical)',
            color: '#FFFFFF',
            display: 'flex',
            alignItems: 'center',
            justifyContent: 'center',
            fontSize: '1.8rem',
            fontWeight: 700,
            boxShadow: '0 6px 16px rgba(2, 132, 199, 0.25)'
          }}
        >
          {user.name.charAt(0).toUpperCase()}
        </div>

        <div style={{ flex: 1 }}>
          <div style={{ display: 'flex', alignItems: 'center', gap: 10, flexWrap: 'wrap' }}>
            <h2 style={{ fontSize: '1.35rem', fontWeight: 700, color: 'var(--text-dark)' }}>
              {user.name}
            </h2>
            <span className="badge badge-blue">
              {user.role === 'Doctor' ? 'Medical Specialist (Doctor)' : 'Clinical Account'}
            </span>
          </div>

          <div style={{ display: 'flex', alignItems: 'center', gap: 6, color: 'var(--text-muted)', fontSize: '0.9rem', marginTop: 4 }}>
            <Mail size={16} />
            {user.email}
          </div>

          <div style={{ display: 'flex', alignItems: 'center', gap: 6, color: 'var(--status-success-text)', fontSize: '0.82rem', marginTop: 8 }}>
            <ShieldCheck size={15} />
            Authenticated User ID: <code style={{ fontSize: '0.78rem' }}>{user.id}</code>
          </div>
        </div>
      </div>

      {/* STATISTICS METRICS GRID */}
      <div className="card">
        <h3 style={{ fontSize: '1.1rem', fontWeight: 600, color: 'var(--text-dark)', marginBottom: 18 }}>
          Diagnostic Activity Summary
        </h3>

        <div style={{ display: 'grid', gridTemplateColumns: 'repeat(3, 1fr)', gap: 16, textAlign: 'center' }}>
          <div style={{ padding: 16, backgroundColor: 'var(--bg-main)', borderRadius: 'var(--radius-md)', border: '1px solid var(--border-light)' }}>
            <span style={{ fontSize: '0.8rem', color: 'var(--text-muted)', display: 'block', marginBottom: 4 }}>
              Total Scans
            </span>
            <span style={{ fontSize: '1.75rem', fontWeight: 700, color: 'var(--text-dark)' }}>
              {scans.length}
            </span>
          </div>

          <div style={{ padding: 16, backgroundColor: 'var(--bg-main)', borderRadius: 'var(--radius-md)', border: '1px solid var(--border-light)' }}>
            <span style={{ fontSize: '0.8rem', color: 'var(--text-muted)', display: 'block', marginBottom: 4 }}>
              MRI Scans
            </span>
            <span style={{ fontSize: '1.75rem', fontWeight: 700, color: 'var(--primary-blue)' }}>
              {mriCount}
            </span>
          </div>

          <div style={{ padding: 16, backgroundColor: 'var(--bg-main)', borderRadius: 'var(--radius-md)', border: '1px solid var(--border-light)' }}>
            <span style={{ fontSize: '0.8rem', color: 'var(--text-muted)', display: 'block', marginBottom: 4 }}>
              X-Ray Scans
            </span>
            <span style={{ fontSize: '1.75rem', fontWeight: 700, color: '#16A34A' }}>
              {xrayCount}
            </span>
          </div>
        </div>
      </div>

      {/* LOGOUT ACTION CARD */}
      <div className="card" style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center' }}>
        <div>
          <h4 style={{ fontSize: '1rem', fontWeight: 600, color: 'var(--text-dark)' }}>
            Sign Out
          </h4>
          <p style={{ fontSize: '0.85rem', color: 'var(--text-muted)' }}>
            Safely end your current session.
          </p>
        </div>

        <button
          onClick={onLogout}
          className="btn-outline"
          style={{ color: 'var(--status-danger-text)', borderColor: 'var(--status-danger-border)', backgroundColor: 'var(--status-danger-bg)' }}
        >
          <LogOut size={16} />
          Logout
        </button>
      </div>
    </div>
  );
};
