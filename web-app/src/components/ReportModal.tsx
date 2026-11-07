import React from 'react';
import { ScanRecord, User } from '../types';
import { NeuroCleanLogo } from './NeuroCleanLogo';
import { Printer, X } from 'lucide-react';

interface ReportModalProps {
  scan: ScanRecord;
  user: User;
  onClose: () => void;
}

export const ReportModal: React.FC<ReportModalProps> = ({ scan, user, onClose }) => {
  const handlePrint = () => {
    window.print();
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
        backgroundColor: 'rgba(15, 23, 42, 0.5)',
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
          backgroundColor: '#FFFFFF',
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
            borderBottom: '1px solid var(--border-light)',
            paddingBottom: 16
          }}
        >
          <span style={{ fontSize: '0.85rem', fontWeight: 600, color: 'var(--text-muted)' }}>
            CLINICAL DIAGNOSTIC SCAN REPORT
          </span>
          <div style={{ display: 'flex', gap: 10 }}>
            <button onClick={handlePrint} className="btn-outline" style={{ padding: '6px 14px', fontSize: '0.85rem' }}>
              <Printer size={16} />
              Print / Save PDF
            </button>
          </div>
        </div>

        {/* REPORT CONTENT AREA */}
        <div id="printable-report" style={{ color: 'var(--text-dark)' }}>
          {/* LOGO & INSTITUTION HEADER */}
          <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'flex-start', marginBottom: 24 }}>
            <NeuroCleanLogo size={36} subtitle="AI Medical Image Support Platform" />
            <div style={{ textAlign: 'right', fontSize: '0.8rem', color: 'var(--text-muted)' }}>
              <div>Report Reference ID: <strong>{scan.id}</strong></div>
              <div>Issue Date: {new Date(scan.date || scan.createdAt || Date.now()).toLocaleDateString()}</div>
              <div>Physician: {user.name}</div>
            </div>
          </div>

          {/* PATIENT & SCAN METADATA GRID */}
          <div
            style={{
              display: 'grid',
              gridTemplateColumns: 'repeat(3, 1fr)',
              gap: 16,
              padding: 16,
              backgroundColor: 'var(--bg-main)',
              borderRadius: 'var(--radius-md)',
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
              <span style={{ color: 'var(--text-muted)', fontSize: '0.8rem', display: 'block' }}>AI Status</span>
              <strong style={{ color: (scan.tumourStatus || '').includes('Detected') ? 'var(--status-danger-text)' : 'var(--status-success-text)' }}>
                {scan.tumourStatus} ({scan.confidence}%)
              </strong>
            </div>
          </div>

          {/* IMAGE VIEW SECTION */}
          <div style={{ display: 'grid', gridTemplateColumns: hasDenoised ? '1fr 1fr' : '1fr', gap: 16, marginBottom: 24 }}>
            <div>
              <span style={{ fontSize: '0.8rem', fontWeight: 600, color: 'var(--text-muted)', display: 'block', marginBottom: 6 }}>
                ORIGINAL CAPTURE
              </span>
              <div style={{ border: '1px solid var(--border-light)', borderRadius: 'var(--radius-md)', overflow: 'hidden', height: 200, backgroundColor: '#000' }}>
                <img src={scan.originalImageUrl} alt="Original" style={{ width: '100%', height: '100%', objectFit: 'contain' }} />
              </div>
            </div>

            {hasDenoised && (
              <div>
                <span style={{ fontSize: '0.8rem', fontWeight: 600, color: 'var(--text-muted)', display: 'block', marginBottom: 6 }}>
                  DENOISED SCAN (AUTOENCODER)
                </span>
                <div style={{ border: '1px solid var(--border-light)', borderRadius: 'var(--radius-md)', overflow: 'hidden', height: 200, backgroundColor: '#1e293b', display: 'flex', alignItems: 'center', justifyContent: 'center' }}>
                  {scan.denoisedImageUrl ? (
                    <img src={scan.denoisedImageUrl} alt="Denoised" style={{ width: '100%', height: '100%', objectFit: 'contain' }} />
                  ) : (
                    <span style={{ fontSize: '0.85rem', color: '#94a3b8', fontWeight: 500 }}>Denoising unavailable</span>
                  )}
                </div>
              </div>
            )}
          </div>

          {/* CLINICAL FINDINGS & AI DISCLOSURE */}
          <div style={{ marginBottom: 24 }}>
            <h4 style={{ fontSize: '0.95rem', fontWeight: 600, color: 'var(--text-dark)', marginBottom: 8 }}>
              Automated Analysis Summary
            </h4>
            <p style={{ fontSize: '0.875rem', color: 'var(--text-medium)', lineHeight: 1.6, backgroundColor: 'var(--bg-main)', padding: 12, borderRadius: 'var(--radius-md)' }}>
              {scan.notes || 'Scan processed with NeuroClean diagnostic pipeline. Classification model predicted ' + (scan.diseaseName || scan.tumourStatus) + ' for ' + (scan.detectedBodyPart || scan.bodyPart) + ' scan.'}
            </p>
          </div>

          {/* MEDICAL DISCLAIMER FOOTER */}
          <div
            style={{
              padding: 12,
              backgroundColor: '#FFFBEB',
              border: '1px solid #FDE68A',
              borderRadius: 'var(--radius-md)',
              fontSize: '0.78rem',
              color: '#92400E',
              lineHeight: 1.4
            }}
          >
            <strong>IMPORTANT CLINICAL DISCLAIMER:</strong> This report was generated with AI medical image classification models. It serves as an assistive tool for clinical decision-making and DOES NOT constitute a definitive medical diagnosis. All findings must be independently verified by a licensed radiologist or physician.
          </div>
        </div>
      </div>
    </div>
  );
};
