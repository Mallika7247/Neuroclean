import React from 'react';
import { ScanRecord, ScanStats, User } from '../types';
import { TranslationBundle, TRANSLATIONS } from '../i18n/translations';
import { PlusCircle, Activity, FileText, Image as ImageIcon, ArrowRight, CheckCircle2, AlertTriangle, XCircle } from 'lucide-react';

interface DashboardProps {
  user: User;
  scans: ScanRecord[];
  stats?: ScanStats | null;
  onNavigateUpload: () => void;
  onSelectScan: (scan: ScanRecord) => void;
  t?: TranslationBundle;
}

export const DashboardPage: React.FC<DashboardProps> = ({
  user,
  scans,
  stats,
  onNavigateUpload,
  onSelectScan,
  t = TRANSLATIONS.en
}) => {
  const isDoctor = user.role === 'Doctor';
  const totalScans = stats?.totalScans ?? scans.length;
  const completedScans = stats?.completedScans ?? scans.filter(s => (s.processingStatus || 'COMPLETED') === 'COMPLETED').length;
  const failedScans = stats?.failedScans ?? scans.filter(s => s.processingStatus === 'FAILED').length;
  const totalReports = stats?.totalReports ?? scans.filter(s => (s.processingStatus || 'COMPLETED') === 'COMPLETED' && Boolean(s.reportUrl)).length;
  const mriCount = stats?.mriScans ?? scans.filter(s => s.scanType === 'MRI').length;
  const xrayCount = stats?.xrayScans ?? scans.filter(s => s.scanType === 'X-Ray').length;
  const tumourCounts = stats?.tumourCounts;
  const hasEligibleBrainTumours = Boolean(
    tumourCounts && (tumourCounts.glioma + tumourCounts.meningioma + tumourCounts.pituitary + tumourCounts.noTumor) > 0
  );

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
          background: 'var(--gradient-surface-accent)',
          backdropFilter: 'blur(10px)',
          padding: '24px 28px',
          borderRadius: 'var(--radius-lg)',
          border: '1px solid var(--primary-border)',
          boxShadow: 'var(--shadow-md)'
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
          gridTemplateColumns: 'repeat(auto-fit, minmax(210px, 1fr))',
          gap: 16
        }}
      >
        <div className="card" style={{ display: 'flex', alignItems: 'center', gap: 16 }}>
          <div style={{ width: 48, height: 48, borderRadius: 'var(--radius-md)', background: 'var(--gradient-surface-accent)', border: '1px solid var(--primary-border)', color: 'var(--primary-blue)', display: 'flex', alignItems: 'center', justifyContent: 'center' }}>
            <Activity size={24} />
          </div>
          <div>
            <span style={{ fontSize: '0.82rem', color: 'var(--text-muted)', fontWeight: 500 }}>{t.dashboard.totalScans}</span>
            <h3 style={{ fontSize: '1.65rem', fontWeight: 700, color: 'var(--text-dark)', marginTop: 2 }}>{totalScans}</h3>
          </div>
        </div>

        <div className="card" style={{ display: 'flex', alignItems: 'center', gap: 16 }}>
          <div style={{ width: 48, height: 48, borderRadius: 'var(--radius-md)', backgroundColor: 'var(--status-success-bg)', border: '1px solid rgba(13, 148, 136, 0.2)', color: 'var(--accent-teal)', display: 'flex', alignItems: 'center', justifyContent: 'center' }}>
            <CheckCircle2 size={24} />
          </div>
          <div>
            <span style={{ fontSize: '0.82rem', color: 'var(--text-muted)', fontWeight: 500 }}>Successful Scans</span>
            <h3 style={{ fontSize: '1.65rem', fontWeight: 700, color: 'var(--text-dark)', marginTop: 2 }}>{completedScans}</h3>
          </div>
        </div>

        <div className="card" style={{ display: 'flex', alignItems: 'center', gap: 16 }}>
          <div style={{ width: 48, height: 48, borderRadius: 'var(--radius-md)', backgroundColor: 'var(--info-banner-bg)', border: '1px solid var(--primary-border)', color: 'var(--accent-cyan)', display: 'flex', alignItems: 'center', justifyContent: 'center' }}>
            <FileText size={24} />
          </div>
          <div>
            <span style={{ fontSize: '0.82rem', color: 'var(--text-muted)', fontWeight: 500 }}>Reports Generated</span>
            <h3 style={{ fontSize: '1.65rem', fontWeight: 700, color: 'var(--text-dark)', marginTop: 2 }}>{totalReports}</h3>
          </div>
        </div>

        <div className="card" style={{ display: 'flex', alignItems: 'center', gap: 16 }}>
          <div style={{ width: 48, height: 48, borderRadius: 'var(--radius-md)', backgroundColor: failedScans > 0 ? 'var(--status-danger-bg)' : 'var(--bg-main)', border: '1px solid var(--border-light)', color: failedScans > 0 ? 'var(--status-danger-text)' : 'var(--text-muted)', display: 'flex', alignItems: 'center', justifyContent: 'center' }}>
            <XCircle size={24} />
          </div>
          <div>
            <span style={{ fontSize: '0.82rem', color: 'var(--text-muted)', fontWeight: 500 }}>Failed / Incomplete</span>
            <h3 style={{ fontSize: '1.65rem', fontWeight: 700, color: 'var(--text-dark)', marginTop: 2 }}>{failedScans}</h3>
          </div>
        </div>

        <div className="card" style={{ display: 'flex', alignItems: 'center', gap: 16 }}>
          <div style={{ width: 48, height: 48, borderRadius: 'var(--radius-md)', background: 'var(--gradient-surface-accent)', border: '1px solid var(--primary-border)', color: 'var(--primary-blue)', display: 'flex', alignItems: 'center', justifyContent: 'center' }}>
            <ImageIcon size={24} />
          </div>
          <div>
            <span style={{ fontSize: '0.82rem', color: 'var(--text-muted)', fontWeight: 500 }}>{t.dashboard.mriScans} / {t.dashboard.xrayScans}</span>
            <h3 style={{ fontSize: '1.4rem', fontWeight: 700, color: 'var(--text-dark)', marginTop: 2 }}>{mriCount} / {xrayCount}</h3>
          </div>
        </div>
      </div>

      {/* ELIGIBLE BRAIN TUMOUR CLASSIFICATION SUMMARY */}
      {hasEligibleBrainTumours && tumourCounts && (
        <div className="card">
          <div style={{ marginBottom: 14 }}>
            <h2 style={{ fontSize: '1.1rem', fontWeight: 600, color: 'var(--text-dark)' }}>
              Brain Scan Classification Summary (Eligible Brain Scans Only)
            </h2>
            <p style={{ fontSize: '0.82rem', color: 'var(--text-muted)' }}>
              AI-assisted screening counts aggregated strictly from persisted Brain MRI results.
            </p>
          </div>
          <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(150px, 1fr))', gap: 12 }}>
            <div style={{ padding: 12, borderRadius: 'var(--radius-md)', backgroundColor: 'var(--bg-main)', border: '1px solid var(--border-light)' }}>
              <span style={{ fontSize: '0.78rem', color: 'var(--text-muted)' }}>Glioma</span>
              <div style={{ fontSize: '1.35rem', fontWeight: 700, color: 'var(--text-dark)' }}>{tumourCounts.glioma}</div>
            </div>
            <div style={{ padding: 12, borderRadius: 'var(--radius-md)', backgroundColor: 'var(--bg-main)', border: '1px solid var(--border-light)' }}>
              <span style={{ fontSize: '0.78rem', color: 'var(--text-muted)' }}>Meningioma</span>
              <div style={{ fontSize: '1.35rem', fontWeight: 700, color: 'var(--text-dark)' }}>{tumourCounts.meningioma}</div>
            </div>
            <div style={{ padding: 12, borderRadius: 'var(--radius-md)', backgroundColor: 'var(--bg-main)', border: '1px solid var(--border-light)' }}>
              <span style={{ fontSize: '0.78rem', color: 'var(--text-muted)' }}>Pituitary</span>
              <div style={{ fontSize: '1.35rem', fontWeight: 700, color: 'var(--text-dark)' }}>{tumourCounts.pituitary}</div>
            </div>
            <div style={{ padding: 12, borderRadius: 'var(--radius-md)', backgroundColor: 'var(--bg-main)', border: '1px solid var(--border-light)' }}>
              <span style={{ fontSize: '0.78rem', color: 'var(--text-muted)' }}>No Tumor</span>
              <div style={{ fontSize: '1.35rem', fontWeight: 700, color: 'var(--status-success-text)' }}>{tumourCounts.noTumor}</div>
            </div>
          </div>
        </div>
      )}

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
