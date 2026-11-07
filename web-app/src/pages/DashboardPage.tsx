import React from 'react';
import { ScanRecord, User } from '../types';
import { PlusCircle, Activity, FileText, Image as ImageIcon, ArrowRight, CheckCircle2, AlertTriangle } from 'lucide-react';

interface DashboardProps {
  user: User;
  scans: ScanRecord[];
  onNavigateUpload: () => void;
  onSelectScan: (scan: ScanRecord) => void;
}

export const DashboardPage: React.FC<DashboardProps> = ({
  user,
  scans,
  onNavigateUpload,
  onSelectScan
}) => {
  const mriCount = scans.filter(s => s.scanType === 'MRI').length;
  const xrayCount = scans.filter(s => s.scanType === 'X-Ray').length;

  return (
    <div style={{ display: 'flex', flexDirection: 'column', gap: 32 }}>
      {/* GREETING & MAIN CTA */}
      <div
        style={{
          display: 'flex',
          justifyContent: 'space-between',
          alignItems: 'center',
          flexWrap: 'wrap',
          gap: 16,
          backgroundColor: 'var(--bg-surface)',
          padding: '24px 28px',
          borderRadius: 'var(--radius-lg)',
          border: '1px solid var(--border-light)',
          boxShadow: 'var(--shadow-sm)'
        }}
      >
        <div>
          <h1 style={{ fontSize: '1.75rem', fontWeight: 700, color: 'var(--text-dark)' }}>
            Hello, {user.name}
          </h1>
          <p style={{ fontSize: '0.95rem', color: 'var(--text-muted)', marginTop: 4 }}>
            Welcome to your NeuroClean clinical workstation dashboard.
          </p>
        </div>

        <button
          onClick={onNavigateUpload}
          className="btn-primary"
          style={{ padding: '12px 24px', fontSize: '1rem' }}
        >
          <PlusCircle size={20} />
          Upload New Scan
        </button>
      </div>

      {/* STATISTICS CARDS */}
      <div
        style={{
          display: 'grid',
          gridTemplateColumns: 'repeat(auto-fit, minmax(240px, 1fr))',
          gap: 20
        }}
      >
        <div className="card" style={{ display: 'flex', alignItems: 'center', gap: 20 }}>
          <div
            style={{
              width: 52,
              height: 52,
              borderRadius: 'var(--radius-md)',
              backgroundColor: 'var(--primary-light)',
              color: 'var(--primary-blue)',
              display: 'flex',
              alignItems: 'center',
              justifyContent: 'center'
            }}
          >
            <Activity size={26} />
          </div>
          <div>
            <span style={{ fontSize: '0.875rem', color: 'var(--text-muted)', fontWeight: 500 }}>
              Total Scans
            </span>
            <h3 style={{ fontSize: '1.8rem', fontWeight: 700, color: 'var(--text-dark)', marginTop: 2 }}>
              {scans.length}
            </h3>
          </div>
        </div>

        <div className="card" style={{ display: 'flex', alignItems: 'center', gap: 20 }}>
          <div
            style={{
              width: 52,
              height: 52,
              borderRadius: 'var(--radius-md)',
              backgroundColor: '#EFF6FF',
              color: '#2563EB',
              display: 'flex',
              alignItems: 'center',
              justifyContent: 'center'
            }}
          >
            <ImageIcon size={26} />
          </div>
          <div>
            <span style={{ fontSize: '0.875rem', color: 'var(--text-muted)', fontWeight: 500 }}>
              MRI Scans
            </span>
            <h3 style={{ fontSize: '1.8rem', fontWeight: 700, color: 'var(--text-dark)', marginTop: 2 }}>
              {mriCount}
            </h3>
          </div>
        </div>

        <div className="card" style={{ display: 'flex', alignItems: 'center', gap: 20 }}>
          <div
            style={{
              width: 52,
              height: 52,
              borderRadius: 'var(--radius-md)',
              backgroundColor: '#F0FDF4',
              color: '#16A34A',
              display: 'flex',
              alignItems: 'center',
              justifyContent: 'center'
            }}
          >
            <FileText size={26} />
          </div>
          <div>
            <span style={{ fontSize: '0.875rem', color: 'var(--text-muted)', fontWeight: 500 }}>
              X-Ray Scans
            </span>
            <h3 style={{ fontSize: '1.8rem', fontWeight: 700, color: 'var(--text-dark)', marginTop: 2 }}>
              {xrayCount}
            </h3>
          </div>
        </div>
      </div>

      {/* RECENT SCANS SECTION */}
      <div className="card">
        <div
          style={{
            display: 'flex',
            justifyContent: 'space-between',
            alignItems: 'center',
            marginBottom: 20,
            paddingBottom: 12,
            borderBottom: '1px solid var(--border-light)'
          }}
        >
          <div>
            <h2 style={{ fontSize: '1.25rem', fontWeight: 600, color: 'var(--text-dark)' }}>
              Recent Scans
            </h2>
            <p style={{ fontSize: '0.85rem', color: 'var(--text-muted)' }}>
              Latest processed MRI and X-Ray diagnostics
            </p>
          </div>
        </div>

        {scans.length === 0 ? (
          <div style={{ textAlign: 'center', padding: '40px 0', color: 'var(--text-muted)' }}>
            No medical scans uploaded yet. Click "Upload New Scan" to process your first image.
          </div>
        ) : (
          <div style={{ display: 'flex', flexDirection: 'column', gap: 12 }}>
            {scans.slice(0, 5).map(scan => {
              const isDetected = scan.tumourStatus === 'Tumour Detected';
              return (
                <div
                  key={scan.id}
                  style={{
                    display: 'flex',
                    alignItems: 'center',
                    justifyContent: 'space-between',
                    padding: '14px 18px',
                    borderRadius: 'var(--radius-md)',
                    backgroundColor: 'var(--bg-main)',
                    border: '1px solid var(--border-light)',
                    flexWrap: 'wrap',
                    gap: 12
                  }}
                >
                  <div style={{ display: 'flex', alignItems: 'center', gap: 16 }}>
                    <div
                      style={{
                        width: 48,
                        height: 48,
                        borderRadius: 'var(--radius-sm)',
                        overflow: 'hidden',
                        backgroundColor: '#000',
                        border: '1px solid var(--border-light)'
                      }}
                    >
                      <img
                        src={scan.originalImageUrl}
                        alt="Scan preview"
                        style={{ width: '100%', height: '100%', objectFit: 'cover' }}
                      />
                    </div>
                    <div>
                      <div style={{ display: 'flex', alignItems: 'center', gap: 8 }}>
                        <span className="badge badge-blue">{scan.scanType}</span>
                        <span style={{ fontWeight: 600, fontSize: '0.95rem', color: 'var(--text-dark)' }}>
                          {scan.bodyPart} Region
                        </span>
                      </div>
                      <span style={{ fontSize: '0.8rem', color: 'var(--text-muted)', display: 'block', marginTop: 4 }}>
                        Uploaded {new Date(scan.date).toLocaleDateString(undefined, { month: 'short', day: 'numeric', year: 'numeric' })}
                      </span>
                    </div>
                  </div>

                  <div style={{ display: 'flex', alignItems: 'center', gap: 16 }}>
                    <span className={isDetected ? 'badge badge-warning' : 'badge badge-success'}>
                      {isDetected ? (
                        <>
                          <AlertTriangle size={14} style={{ marginRight: 4 }} />
                          Tumour Detected ({scan.confidence}%)
                        </>
                      ) : (
                        <>
                          <CheckCircle2 size={14} style={{ marginRight: 4 }} />
                          No Tumour Detected ({scan.confidence}%)
                        </>
                      )}
                    </span>

                    <button
                      id={`view-result-dashboard-${scan.id}`}
                      onClick={() => onSelectScan(scan)}
                      className="btn-outline"
                      style={{ padding: '6px 14px', fontSize: '0.85rem' }}
                    >
                      View Result
                      <ArrowRight size={14} />
                    </button>
                  </div>
                </div>
              );
            })}
          </div>
        )}
      </div>
    </div>
  );
};
