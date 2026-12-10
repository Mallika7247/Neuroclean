import React from 'react';
import { ScanRecord, User } from '../types';
import { TranslationBundle, TRANSLATIONS } from '../i18n/translations';
import { PlusCircle, Activity, FileText, Image as ImageIcon, ArrowRight, CheckCircle2, AlertTriangle } from 'lucide-react';

interface DashboardProps {
  user: User;
  scans: ScanRecord[];
  onNavigateUpload: () => void;
  onSelectScan: (scan: ScanRecord) => void;
  t?: TranslationBundle;
}

export const DashboardPage: React.FC<DashboardProps> = ({
  user,
  scans,
  onNavigateUpload,
  onSelectScan,
  t = TRANSLATIONS.en
}) => {
  const isDoctor = user.role === 'Doctor';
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
          <div style={{ display: 'flex', alignItems: 'center', gap: 10 }}>
            <h1 style={{ fontSize: '1.75rem', fontWeight: 700, color: 'var(--text-dark)' }}>
              {t.dashboard.hello}, {user.name}
            </h1>
            <span className="badge badge-blue">{user.role || 'Patient'}</span>
          </div>
          <p style={{ fontSize: '0.95rem', color: 'var(--text-muted)', marginTop: 4 }}>
            {isDoctor ? t.dashboard.doctorSubtitle : t.dashboard.patientSubtitle}
          </p>
        </div>

        <button
          onClick={onNavigateUpload}
          className="btn-primary"
          style={{ padding: '12px 24px', fontSize: '1rem' }}
        >
          <PlusCircle size={20} />
          {t.dashboard.uploadNewScan}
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
              {t.dashboard.totalScans}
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
              backgroundColor: 'var(--info-banner-bg)',
              color: 'var(--primary-blue)',
              display: 'flex',
              alignItems: 'center',
              justifyContent: 'center'
            }}
          >
            <ImageIcon size={26} />
          </div>
          <div>
            <span style={{ fontSize: '0.875rem', color: 'var(--text-muted)', fontWeight: 500 }}>
              {t.dashboard.mriScans}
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
              backgroundColor: 'var(--status-success-bg)',
              color: 'var(--status-success-text)',
              display: 'flex',
              alignItems: 'center',
              justifyContent: 'center'
            }}
          >
            <FileText size={26} />
          </div>
          <div>
            <span style={{ fontSize: '0.875rem', color: 'var(--text-muted)', fontWeight: 500 }}>
              {t.dashboard.xrayScans}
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
              {t.dashboard.recentScans}
            </h2>
            <p style={{ fontSize: '0.85rem', color: 'var(--text-muted)' }}>
              {isDoctor ? t.dashboard.recentDescDoctor : t.dashboard.recentDescPatient}
            </p>
          </div>
        </div>

        {scans.length === 0 ? (
          <div style={{ textAlign: 'center', padding: '40px 0', color: 'var(--text-muted)' }}>
            {t.dashboard.noScans}
          </div>
        ) : (
          <div style={{ display: 'flex', flexDirection: 'column', gap: 12 }}>
            {scans.slice(0, 6).map(scan => {
              const label = (scan.diseaseName || scan.tumourStatus || '').toLowerCase();
              const isAlert =
                label.includes('glioma') ||
                label.includes('meningioma') ||
                label.includes('pituitary') ||
                label.includes('fracture') ||
                label.includes('pneumonia') ||
                label.includes('detected');
              const isNormal = label.includes('no ') || label.includes('normal');
              const showWarning = isAlert && !isNormal;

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
                        src={scan.denoisedImageUrl || scan.originalImageUrl}
                        alt="Scan preview"
                        style={{ width: '100%', height: '100%', objectFit: 'cover' }}
                      />
                    </div>
                    <div>
                      <div style={{ display: 'flex', alignItems: 'center', gap: 8 }}>
                        <span className="badge badge-blue">{scan.scanType}</span>
                        <span style={{ fontWeight: 600, fontSize: '0.95rem', color: 'var(--text-dark)' }}>
                          {scan.detectedBodyPart || scan.bodyPart}
                        </span>
                        {isDoctor && scan.patientName && (
                          <span style={{ fontSize: '0.8rem', color: 'var(--text-muted)' }}>
                            • {scan.patientName}
                          </span>
                        )}
                      </div>
                      <span style={{ fontSize: '0.8rem', color: 'var(--text-muted)', display: 'block', marginTop: 4 }}>
                        {new Date(scan.date).toLocaleDateString(undefined, { month: 'short', day: 'numeric', year: 'numeric' })}
                      </span>
                    </div>
                  </div>

                  <div style={{ display: 'flex', alignItems: 'center', gap: 12 }}>
                    <span className={showWarning ? 'badge badge-warning' : 'badge badge-success'}>
                      {showWarning ? <AlertTriangle size={14} style={{ marginRight: 4 }} /> : <CheckCircle2 size={14} style={{ marginRight: 4 }} />}
                      {scan.diseaseName || scan.tumourStatus} ({typeof scan.confidence === 'number' ? scan.confidence.toFixed(1) : scan.confidence}%)
                    </span>

                    <button
                      onClick={() => onSelectScan(scan)}
                      className="btn-outline"
                      style={{ padding: '6px 14px', fontSize: '0.85rem' }}
                    >
                      {t.dashboard.viewResult}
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
