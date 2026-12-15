import React, { useState } from 'react';
import { ScanRecord, User } from '../types';
import { downloadScanFileWithAuth } from '../services/api';
import { NeuroCleanLogo } from './NeuroCleanLogo';
import { Download, Printer, X } from 'lucide-react';

interface ReportModalProps {
  scan: ScanRecord;
  user: User;
  onClose: () => void;
}

export const ReportModal: React.FC<ReportModalProps> = ({ scan, user, onClose }) => {
  const [downloadErr, setDownloadErr] = useState<string | null>(null);

  const handlePrint = () => {
    window.print();
  };

  const handleDownloadSaved = async () => {
    setDownloadErr(null);
    try {
      await downloadScanFileWithAuth(scan.id, 'report', `NeuroClean_Report_${scan.id}.html`);
    } catch (err: any) {
      setDownloadErr(err?.message || 'Failed to download saved report.');
    }
  };

  const hasDenoised = Boolean(scan.denoisedImageUrl);

  return (
    <div
      style={{
        position: 'fixed',
        top: 0,
        left: 0,
        right: 0,
        bottom: 0,
        backgroundColor: 'rgba(15, 23, 42, 0.65)',
        display: 'flex',
        alignItems: 'center',
        justifyContent: 'center',
        zIndex: 999,
        padding: 16
      }}
    >
      <div
        className="card"
        style={{
          maxWidth: 750,
          width: '100%',
          maxHeight: '90vh',
          overflowY: 'auto',
          backgroundColor: 'var(--bg-surface)',
          padding: 32,
          position: 'relative'
        }}
      >
        <button
          onClick={onClose}
          style={{
            position: 'absolute',
            top: 20,
            right: 20,
            background: 'none',
            border: 'none',
            color: 'var(--text-muted)',
            cursor: 'pointer'
          }}
        >
          <X size={24} />
        </button>

        {/* PRINT / DOWNLOAD HEADER CONTROLS */}
        <div
          style={{
            display: 'flex',
            justifyContent: 'space-between',
            alignItems: 'center',
            marginBottom: 24,
            borderTop: '4px solid var(--primary-blue)',
            borderBottom: '1px solid var(--primary-border)',
            background: 'var(--gradient-surface-accent)',
            borderRadius: 'var(--radius-md) var(--radius-md) 0 0',
            padding: '12px 16px'
          }}
        >
          <span style={{ fontSize: '0.85rem', fontWeight: 700, color: 'var(--primary-blue)', letterSpacing: '0.03em' }}>
            CLINICAL DIAGNOSTIC SCAN REPORT
          </span>
          <div style={{ display: 'flex', gap: 10 }}>
            {scan.reportUrl && (
              <button onClick={handleDownloadSaved} className="btn-primary" style={{ padding: '6px 14px', fontSize: '0.85rem' }}>
                <Download size={16} />
                Download Report
              </button>
            )}
            <button onClick={handlePrint} className="btn-outline" style={{ padding: '6px 14px', fontSize: '0.85rem' }}>
              <Printer size={16} />
              Print / Save PDF
            </button>
          </div>
        </div>

        {downloadErr && (
          <div style={{ marginBottom: 14, padding: '8px 12px', borderRadius: 'var(--radius-sm)', backgroundColor: 'var(--status-danger-bg)', color: 'var(--status-danger-text)', fontSize: '0.84rem' }}>
            {downloadErr}
          </div>
        )}

        {/* REPORT CONTENT AREA */}
        <div id="printable-report" style={{ color: 'var(--text-dark)' }}>
          <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'flex-start', marginBottom: 24 }}>
            <NeuroCleanLogo size={36} subtitle="AI Medical Image Support Platform" />
            <div style={{ textAlign: 'right', fontSize: '0.8rem', color: 'var(--text-muted)' }}>
              <div>Report Reference ID: <strong>{scan.id}</strong></div>
              <div>Issue Date: {new Date(scan.date || scan.createdAt || Date.now()).toLocaleDateString()}</div>
              <div>Account: {user.name} ({user.role || 'Patient'})</div>
            </div>
          </div>

          <div
            style={{
              display: 'grid',
              gridTemplateColumns: 'repeat(auto-fit, minmax(160px, 1fr))',
              gap: 16,
              padding: 16,
              backgroundColor: 'var(--bg-main)',
              borderRadius: 'var(--radius-md)',
              border: '1px solid var(--border-light)',
              marginBottom: 24,
              fontSize: '0.9rem'
            }}
          >
            <div>
              <span style={{ color: 'var(--text-muted)', fontSize: '0.8rem', display: 'block' }}>Scan Type</span>
              <strong>{scan.scanType}</strong>
            </div>
            <div>
              <span style={{ color: 'var(--text-muted)', fontSize: '0.8rem', display: 'block' }}>Anatomical Region</span>
              <strong>{scan.detectedBodyPart || scan.bodyPart}</strong>
            </div>
            <div>
              <span style={{ color: 'var(--text-muted)', fontSize: '0.8rem', display: 'block' }}>AI Classification</span>
              <strong>{scan.diseaseName || scan.tumourStatus} ({scan.confidence}%)</strong>
            </div>
            <div>
              <span style={{ color: 'var(--text-muted)', fontSize: '0.8rem', display: 'block' }}>Quality Metrics</span>
              <strong>PSNR: {scan.psnr ?? 'N/A'} dB • SSIM: {scan.ssim ?? 'N/A'}</strong>
            </div>
          </div>

          <div style={{ display: 'grid', gridTemplateColumns: hasDenoised ? '1fr 1fr' : '1fr', gap: 16, marginBottom: 24 }}>
            <div>
              <span style={{ fontSize: '0.8rem', fontWeight: 600, color: 'var(--text-muted)', display: 'block', marginBottom: 6 }}>
                ORIGINAL CAPTURE
              </span>
              <div style={{ border: '1px solid var(--border-light)', borderRadius: 'var(--radius-md)', overflow: 'hidden', height: 200, backgroundColor: '#000' }}>
                <img src={scan.originalImageUrl} alt="Original" style={{ width: '100%', height: '100%', objectFit: 'contain' }} />
              </div>
            </div>

            {hasDenoised && scan.denoisedImageUrl && (
              <div>
                <span style={{ fontSize: '0.8rem', fontWeight: 600, color: 'var(--text-muted)', display: 'block', marginBottom: 6 }}>
                  DENOISED SCAN (AUTOENCODER)
                </span>
                <div style={{ border: '1px solid var(--border-light)', borderRadius: 'var(--radius-md)', overflow: 'hidden', height: 200, backgroundColor: '#000' }}>
                  <img src={scan.denoisedImageUrl} alt="Denoised" style={{ width: '100%', height: '100%', objectFit: 'contain' }} />
                </div>
              </div>
            )}
          </div>

          <div style={{ fontSize: '0.8rem', color: 'var(--text-muted)', paddingTop: 12, borderTop: '1px solid var(--border-light)' }}>
            <strong>Clinical Safety Disclosure:</strong> This AI-assisted report supports medical imaging workflows and is NOT a confirmed clinical diagnosis. A licensed radiologist or physician must review all findings.
          </div>
        </div>
      </div>
    </div>
  );
};
