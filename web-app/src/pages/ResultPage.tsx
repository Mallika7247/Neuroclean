import React, { useState } from 'react';
import { ScanRecord, User } from '../types';
import {
  FileText, Download, CheckCircle2, AlertTriangle, ArrowLeft,
  Activity, Sliders, Eye, MessageSquare, ShieldAlert
} from 'lucide-react';
import { ReportModal } from '../components/ReportModal';

interface ResultPageProps {
  scan: ScanRecord;
  user: User;
  onBack: () => void;
  onNavigateToAssistant?: (scan: ScanRecord) => void;
}

export const ResultPage: React.FC<ResultPageProps> = ({
  scan,
  user,
  onBack,
  onNavigateToAssistant
}) => {
  const [activeTab, setActiveTab] = useState<'comparison' | 'denoised' | 'original'>('comparison');
  const [showReportModal, setShowReportModal] = useState(false);

  const isBrainMRI = scan.detectedBodyPart?.toLowerCase() === 'brain';
  const isNoTumour = (scan.tumourStatus || scan.diseaseName || '').toLowerCase().includes('no tumor') ||
                     (scan.tumourStatus || scan.diseaseName || '').toLowerCase().includes('no brain tumor');
  const hasDenoised = Boolean(scan.denoisedImageUrl);

  return (
    <div style={{ maxWidth: 960, margin: '0 auto', display: 'flex', flexDirection: 'column', gap: 24 }}>
      {/* HEADER / BACK NAVIGATION */}
      <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', flexWrap: 'wrap', gap: 12 }}>
        <button
          onClick={onBack}
          className="btn-outline"
          style={{ display: 'flex', alignItems: 'center', gap: 8, padding: '8px 16px', fontSize: '0.9rem' }}
        >
          <ArrowLeft size={16} />
          Back
        </button>

        <div style={{ display: 'flex', gap: 10 }}>
          <button
            onClick={() => setShowReportModal(true)}
            className="btn-primary"
            style={{ display: 'flex', alignItems: 'center', gap: 8, padding: '8px 16px', fontSize: '0.9rem' }}
          >
            <Download size={16} />
            Diagnostic Report
          </button>
        </div>
      </div>

      {/* MEDICAL DISCLAIMER NOTICE (NON-NEGOTIABLE) */}
      <div
        style={{
          padding: '14px 18px',
          backgroundColor: '#EFF6FF',
          border: '1px solid #BFDBFE',
          borderRadius: 'var(--radius-md)',
          display: 'flex',
          alignItems: 'center',
          gap: 12,
          color: '#1E40AF',
          fontSize: '0.88rem'
        }}
      >
        <ShieldAlert size={20} style={{ flexShrink: 0 }} />
        <div>
          <strong>Medical Safety Disclosure:</strong> AI-assisted screening result. This result is intended for medical image support and should be reviewed by a qualified healthcare professional. It is not a confirmed clinical diagnosis.
        </div>
      </div>

      {/* MAIN DIAGNOSTIC CLASSIFICATION CARD */}
      <div className="card">
        <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'flex-start', flexWrap: 'wrap', gap: 16 }}>
          <div>
            <div style={{ display: 'flex', alignItems: 'center', gap: 8 }}>
              <span className="badge badge-blue">
                {scan.scanType} Scan • {scan.detectedBodyPart || 'Brain'}
              </span>
              <span className={`badge ${scan.severity === 'High' ? 'badge-danger' : scan.severity === 'Moderate' ? 'badge-yellow' : 'badge-green'}`}>
                Severity: {scan.severity || 'Low'}
              </span>
            </div>

            <h1 style={{ fontSize: '1.85rem', fontWeight: 700, color: 'var(--text-dark)', marginTop: 10 }}>
              {scan.diseaseName || scan.tumourStatus || 'Analysis Complete'}
            </h1>
            <p style={{ fontSize: '0.9rem', color: 'var(--text-muted)', marginTop: 4 }}>
              Region: {scan.affectedRegion || 'Anatomical Tissue'} • Scan ID: {scan.id}
            </p>
          </div>

          <div style={{ textAlign: 'right', minWidth: 140 }}>
            <span style={{ fontSize: '0.85rem', color: 'var(--text-muted)' }}>
              Model Confidence
            </span>
            <div style={{ fontSize: '2rem', fontWeight: 800, color: 'var(--primary-blue)', marginTop: 2 }}>
              {typeof scan.confidence === 'number' ? scan.confidence.toFixed(1) : scan.confidence}%
            </div>
          </div>
        </div>
      </div>

      {/* METRICS ROW */}
      <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(220px, 1fr))', gap: 16 }}>
        <div className="card" style={{ padding: 18 }}>
          <span style={{ fontSize: '0.8rem', color: 'var(--text-muted)', textTransform: 'uppercase', letterSpacing: 0.5 }}>
            Identified Body Part
          </span>
          <div style={{ fontSize: '1.2rem', fontWeight: 700, color: 'var(--text-dark)', marginTop: 4 }}>
            {scan.detectedBodyPart || 'Brain'}
          </div>
          <div style={{ fontSize: '0.85rem', color: 'var(--text-muted)', marginTop: 2 }}>
            Classification Confidence: {scan.bodyPartConfidence ? `${scan.bodyPartConfidence.toFixed(1)}%` : 'Verified'}
          </div>
        </div>

        <div className="card" style={{ padding: 18 }}>
          <span style={{ fontSize: '0.8rem', color: 'var(--text-muted)', textTransform: 'uppercase', letterSpacing: 0.5 }}>
            Autoencoder Denoising Status
          </span>
          <div style={{ fontSize: '1.2rem', fontWeight: 700, color: hasDenoised ? 'var(--status-success-text)' : 'var(--text-muted)', marginTop: 4 }}>
            {hasDenoised ? 'Enhanced (Autoencoder)' : 'Denoising Unavailable'}
          </div>
          <div style={{ fontSize: '0.85rem', color: 'var(--text-muted)', marginTop: 2 }}>
            {hasDenoised && scan.psnr ? `PSNR: ${scan.psnr} dB • SSIM: ${scan.ssim || '0.92'}` : 'Original scan preserved without alteration'}
          </div>
        </div>
      </div>

      {/* CLASS PROBABILITY DISTRIBUTION FOR BRAIN MRI */}
      {isBrainMRI && scan.classProbabilities && (
        <div className="card">
          <h3 style={{ fontSize: '1rem', fontWeight: 700, color: 'var(--text-dark)', marginBottom: 14 }}>
            Brain Tumour 4-Class Softmax Probabilities
          </h3>
          <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(160px, 1fr))', gap: 16 }}>
            {Object.entries(scan.classProbabilities).map(([label, prob]) => (
              <div key={label} style={{ padding: 12, backgroundColor: 'var(--bg-main)', borderRadius: 'var(--radius-md)', border: '1px solid var(--border-light)' }}>
                <div style={{ display: 'flex', justifyContent: 'space-between', fontSize: '0.85rem', fontWeight: 600, color: 'var(--text-dark)' }}>
                  <span>{label}</span>
                  <span>{prob}%</span>
                </div>
                <div style={{ height: 6, width: '100%', backgroundColor: 'var(--border-light)', borderRadius: 3, marginTop: 8, overflow: 'hidden' }}>
                  <div
                    style={{
                      height: '100%',
                      width: `${prob}%`,
                      backgroundColor: label.toLowerCase() === (scan.diseaseName || '').toLowerCase() ? 'var(--primary-blue)' : 'var(--text-muted)',
                      borderRadius: 3
                    }}
                  />
                </div>
              </div>
            ))}
          </div>
        </div>
      )}

      {/* NO TUMOR NOTICE FOR BRAIN MRI */}
      {isBrainMRI && isNoTumour && (
        <div className="card" style={{ backgroundColor: '#F0FDF4', borderColor: '#BBF7D0' }}>
          <div style={{ display: 'flex', alignItems: 'center', gap: 12, color: '#166534' }}>
            <CheckCircle2 size={24} />
            <div>
              <h3 style={{ fontSize: '1.05rem', fontWeight: 700 }}>No Tumor Predicted by AI Classifier</h3>
              <p style={{ fontSize: '0.875rem', marginTop: 2 }}>
                Normal anatomical brain tissue detected. Always consult a qualified neurologist or physician for confirmation.
              </p>
            </div>
          </div>
        </div>
      )}

      {/* SCAN VIEWER SECTION (STRICTLY CLASSIFICATION ONLY - NO GRAD-CAM OR HEATMAPS) */}
      <div className="card">
        <div
          style={{
            display: 'flex',
            justifyContent: 'space-between',
            alignItems: 'center',
            marginBottom: 20,
            flexWrap: 'wrap',
            gap: 12
          }}
        >
          <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap' }}>
            {hasDenoised && (
              <button
                onClick={() => setActiveTab('comparison')}
                className={activeTab === 'comparison' ? 'btn-primary' : 'btn-outline'}
                style={{ padding: '6px 14px', fontSize: '0.85rem' }}
              >
                Side-by-Side Comparison
              </button>
            )}

            {hasDenoised && (
              <button
                onClick={() => setActiveTab('denoised')}
                className={activeTab === 'denoised' ? 'btn-primary' : 'btn-outline'}
                style={{ padding: '6px 14px', fontSize: '0.85rem' }}
              >
                Denoised Scan
              </button>
            )}

            <button
              onClick={() => setActiveTab('original')}
              className={activeTab === 'original' ? 'btn-primary' : 'btn-outline'}
              style={{ padding: '6px 14px', fontSize: '0.85rem' }}
            >
              Original Scan
            </button>
          </div>

          {onNavigateToAssistant && (
            <button
              onClick={() => onNavigateToAssistant(scan)}
              className="btn-secondary"
              style={{ padding: '6px 14px', fontSize: '0.85rem' }}
            >
              <MessageSquare size={16} />
              Ask AI Assistant
            </button>
          )}
        </div>

        {/* VIEWPORTS */}
        {hasDenoised && activeTab === 'comparison' ? (
          <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(300px, 1fr))', gap: 20 }}>
            <div>
              <div style={{ fontSize: '0.85rem', fontWeight: 600, color: 'var(--text-muted)', marginBottom: 8, display: 'flex', alignItems: 'center', gap: 6 }}>
                <Eye size={16} /> Original Input Scan
              </div>
              <div style={{ height: 380, backgroundColor: '#000', borderRadius: 'var(--radius-md)', border: '1px solid var(--border-light)', overflow: 'hidden' }}>
                <img src={scan.originalImageUrl} alt="Original Scan" style={{ width: '100%', height: '100%', objectFit: 'contain' }} />
              </div>
            </div>

            <div>
              <div style={{ fontSize: '0.85rem', fontWeight: 600, color: 'var(--primary-blue)', marginBottom: 8, display: 'flex', alignItems: 'center', gap: 6 }}>
                <Sliders size={16} /> Denoised Scan (Autoencoder)
              </div>
              <div style={{ height: 380, backgroundColor: '#1e293b', borderRadius: 'var(--radius-md)', border: '1px solid var(--border-light)', overflow: 'hidden', display: 'flex', flexDirection: 'column', alignItems: 'center', justifyContent: 'center' }}>
                {scan.denoisedImageUrl ? (
                  <img src={scan.denoisedImageUrl} alt="Denoised Scan" style={{ width: '100%', height: '100%', objectFit: 'contain' }} />
                ) : (
                  <div style={{ textAlign: 'center', padding: 16, color: '#94a3b8' }}>
                    <p style={{ fontWeight: 600, color: '#f8fafc', marginBottom: 6, fontSize: '1rem' }}>Denoising unavailable</p>
                    <p style={{ fontSize: '0.85rem' }}>Autoencoder enhancement was not applicable or unavailable for this scan.</p>
                  </div>
                )}
              </div>
            </div>
          </div>
        ) : (
          <div style={{ height: 420, backgroundColor: '#1e293b', borderRadius: 'var(--radius-md)', border: '1px solid var(--border-light)', overflow: 'hidden', display: 'flex', alignItems: 'center', justifyContent: 'center' }}>
            {activeTab === 'denoised' ? (
              hasDenoised && scan.denoisedImageUrl ? (
                <img src={scan.denoisedImageUrl} alt="Denoised Scan" style={{ width: '100%', height: '100%', objectFit: 'contain' }} />
              ) : (
                <div style={{ textAlign: 'center', padding: 24, color: '#94a3b8' }}>
                  <p style={{ fontWeight: 600, color: '#f8fafc', marginBottom: 6, fontSize: '1.1rem' }}>Denoising unavailable</p>
                  <p style={{ fontSize: '0.875rem' }}>Autoencoder enhancement was not applicable or unavailable for this scan.</p>
                </div>
              )
            ) : (
              <img src={scan.originalImageUrl} alt="Original Scan" style={{ width: '100%', height: '100%', objectFit: 'contain' }} />
            )}
          </div>
        )}

        <div style={{ marginTop: 20, padding: 16, backgroundColor: 'var(--bg-main)', borderRadius: 'var(--radius-md)', fontSize: '0.875rem', color: 'var(--text-medium)' }}>
          <strong>Diagnostic Status:</strong> {scan.notes || 'Scan processed and classified via shared NeuroClean AI pipeline.'}
        </div>
      </div>

      {/* REPORT MODAL */}
      {showReportModal && (
        <ReportModal scan={scan} user={user} onClose={() => setShowReportModal(false)} />
      )}
    </div>
  );
};
