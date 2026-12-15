import React, { useState, useEffect } from 'react';
import { ScanRecord, User } from '../types';
import { TranslationBundle, TRANSLATIONS } from '../i18n/translations';
import {
  Download, CheckCircle2, ArrowLeft, Sliders, Eye, MessageSquare, ShieldAlert, Clock, AlertTriangle
} from 'lucide-react';
import { ReportModal } from '../components/ReportModal';
import { BeforeAfterSlider } from '../components/BeforeAfterSlider';

interface ResultPageProps {
  scan: ScanRecord;
  user: User;
  onBack: () => void;
  onNavigateToAssistant?: (scan: ScanRecord) => void;
  t?: TranslationBundle;
}

export const ResultPage: React.FC<ResultPageProps> = ({
  scan,
  user,
  onBack,
  onNavigateToAssistant,
  t = TRANSLATIONS.en
}) => {
  const hasDenoised = Boolean(scan.denoisedImageUrl);
  const hasGradCam = Boolean(scan.localizationAvailable && scan.highlightedImageUrl);

  const [activeTab, setActiveTab] = useState<'slider' | 'comparison' | 'denoised' | 'original' | 'gradcam'>(
    hasDenoised ? 'slider' : 'original'
  );
  const [showReportModal, setShowReportModal] = useState(false);

  // Reset tab cleanly when viewing a different scan record
  useEffect(() => {
    setActiveTab(scan.denoisedImageUrl ? 'slider' : 'original');
  }, [scan.id, scan.denoisedImageUrl]);

  const isBrainMRI = scan.detectedBodyPart?.toLowerCase() === 'brain';
  const statusText = (scan.tumourStatus || scan.diseaseName || '').toLowerCase();
  const isUncertain =
    statusText.includes('uncertain') ||
    statusText.includes('inconclusive') ||
    statusText.includes('failed') ||
    statusText.includes('unavailable') ||
    statusText.includes('review required');
  const isNoTumour =
    !isUncertain &&
    (statusText.includes('no tumor') || statusText.includes('no brain tumor') || statusText.includes('normal'));

  return (
    <div style={{ maxWidth: 980, margin: '0 auto', display: 'flex', flexDirection: 'column', gap: 24 }}>
      {/* HEADER / BACK NAVIGATION */}
      <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', flexWrap: 'wrap', gap: 12 }}>
        <button
          onClick={onBack}
          className="btn-outline"
          style={{ display: 'flex', alignItems: 'center', gap: 8, padding: '8px 16px', fontSize: '0.9rem' }}
        >
          <ArrowLeft size={16} />
          {t.result.back}
        </button>

        <div style={{ display: 'flex', gap: 10 }}>
          <button
            onClick={() => setShowReportModal(true)}
            className="btn-primary"
            style={{ display: 'flex', alignItems: 'center', gap: 8, padding: '8px 16px', fontSize: '0.9rem' }}
          >
            <Download size={16} />
            {t.result.diagnosticReport}
          </button>
        </div>
      </div>

      {/* MEDICAL DISCLAIMER NOTICE */}
      <div
        style={{
          padding: '14px 18px',
          backgroundColor: 'var(--info-banner-bg)',
          border: '1px solid var(--info-banner-border)',
          borderRadius: 'var(--radius-md)',
          display: 'flex',
          alignItems: 'center',
          gap: 12,
          color: 'var(--info-banner-text)',
          fontSize: '0.88rem'
        }}
      >
        <ShieldAlert size={20} style={{ flexShrink: 0 }} />
        <div>
          <strong>{t.result.disclaimerTitle}</strong> {t.result.disclaimerBody}
        </div>
      </div>

      {/* MAIN DIAGNOSTIC CLASSIFICATION CARD */}
      <div
        className="card"
        style={{
          background: 'var(--gradient-surface-accent)',
          borderColor: 'var(--primary-border)',
          borderLeft: '4px solid var(--accent-teal)'
        }}
      >
        <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'flex-start', flexWrap: 'wrap', gap: 16 }}>
          <div>
            <div style={{ display: 'flex', alignItems: 'center', gap: 8, flexWrap: 'wrap' }}>
              <span className="badge badge-blue">
                {scan.scanType} Scan • {scan.detectedBodyPart || 'Brain'}
              </span>
              <span className={`badge ${scan.severity === 'High' ? 'badge-danger' : scan.severity === 'Moderate' ? 'badge-warning' : 'badge-success'}`}>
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

      {/* METRICS ROW: Body Part, Denoising PSNR/SSIM, Processing Time */}
      <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(220px, 1fr))', gap: 16 }}>
        <div className="card" style={{ padding: 18 }}>
          <span style={{ fontSize: '0.78rem', color: 'var(--text-muted)', textTransform: 'uppercase', letterSpacing: 0.5 }}>
            {t.result.bodyPartLabel}
          </span>
          <div style={{ fontSize: '1.2rem', fontWeight: 700, color: 'var(--text-dark)', marginTop: 4 }}>
            {scan.detectedBodyPart || 'Brain'}
          </div>
          <div style={{ fontSize: '0.85rem', color: 'var(--text-muted)', marginTop: 2 }}>
            Confidence: {scan.bodyPartConfidence ? `${scan.bodyPartConfidence.toFixed(1)}%` : 'Verified'}
          </div>
        </div>

        <div className="card" style={{ padding: 18 }}>
          <span style={{ fontSize: '0.78rem', color: 'var(--text-muted)', textTransform: 'uppercase', letterSpacing: 0.5 }}>
            {t.result.denoisingStatusLabel}
          </span>
          <div style={{ fontSize: '1.2rem', fontWeight: 700, color: hasDenoised ? 'var(--status-success-text)' : 'var(--status-danger-text)', marginTop: 4 }}>
            {hasDenoised ? t.result.enhanced : t.result.denoisingFailed}
          </div>
          <div style={{ fontSize: '0.85rem', color: 'var(--text-muted)', marginTop: 2 }}>
            {hasDenoised
              ? `PSNR: ${scan.psnr !== null && scan.psnr !== undefined ? `${scan.psnr} dB` : 'N/A'} • SSIM: ${scan.ssim !== null && scan.ssim !== undefined ? scan.ssim : 'N/A'}`
              : (scan.denoisingError || 'Autoencoder inference could not generate output')}
          </div>
          {scan.noiseLevel && (
            <div style={{ fontSize: '0.8rem', color: 'var(--text-muted)', marginTop: 4 }}>
              Noise: <strong>{scan.noiseLevel}</strong>
              {scan.inputNoiseSigma !== null && scan.inputNoiseSigma !== undefined && scan.outputNoiseSigma !== null && scan.outputNoiseSigma !== undefined
                ? ` (${scan.inputNoiseSigma}σ → ${scan.outputNoiseSigma}σ${scan.noiseReductionPercent !== null && scan.noiseReductionPercent !== undefined ? `, -${scan.noiseReductionPercent}%` : ''})`
                : ''}
              {scan.edgePreservationRatio !== null && scan.edgePreservationRatio !== undefined
                ? ` • Edge retention: ${Math.round(scan.edgePreservationRatio * 100)}%`
                : ''}
            </div>
          )}
        </div>

        <div className="card" style={{ padding: 18 }}>
          <span style={{ fontSize: '0.78rem', color: 'var(--text-muted)', textTransform: 'uppercase', letterSpacing: 0.5 }}>
            {t.result.processingTime}
          </span>
          <div style={{ fontSize: '1.2rem', fontWeight: 700, color: 'var(--text-dark)', marginTop: 4, display: 'flex', alignItems: 'center', gap: 6 }}>
            <Clock size={18} style={{ color: 'var(--primary-blue)' }} />
            {scan.processingTimeMs ? `${scan.processingTimeMs} ms` : 'Completed'}
          </div>
          <div style={{ fontSize: '0.85rem', color: 'var(--text-muted)', marginTop: 2 }}>
            {scan.denoisingTimeMs ? `Autoencoder: ${scan.denoisingTimeMs} ms` : 'End-to-end TFLite pipeline'}
          </div>
        </div>
      </div>

      {/* CLASS PROBABILITY DISTRIBUTION FOR BRAIN MRI */}
      {isBrainMRI && scan.classProbabilities && (
        <div className="card">
          <h3 style={{ fontSize: '1rem', fontWeight: 700, color: 'var(--text-dark)', marginBottom: 14 }}>
            {t.result.probabilitiesTitle}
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

      {/* UNCERTAIN / LOW-CONFIDENCE NOTICE FOR BRAIN MRI */}
      {isBrainMRI && isUncertain && (
        <div className="card" style={{ backgroundColor: 'var(--status-warning-bg, #FEF3C7)', borderColor: 'var(--status-warning-border, #F59E0B)' }}>
          <div style={{ display: 'flex', alignItems: 'center', gap: 12, color: 'var(--status-warning-text, #92400E)' }}>
            <AlertTriangle size={24} />
            <div>
              <h3 style={{ fontSize: '1.05rem', fontWeight: 700 }}>Uncertain Finding — Clinical Review Required</h3>
              <p style={{ fontSize: '0.875rem', marginTop: 2 }}>
                The classifier confidence or margin between classes is too low to exclude a lesion reliably. Do not treat this result as a normal scan without radiological review.
              </p>
            </div>
          </div>
        </div>
      )}

      {/* NO TUMOR NOTICE FOR BRAIN MRI */}
      {isBrainMRI && isNoTumour && (
        <div className="card" style={{ backgroundColor: 'var(--status-success-bg)', borderColor: 'var(--status-success-border)' }}>
          <div style={{ display: 'flex', alignItems: 'center', gap: 12, color: 'var(--status-success-text)' }}>
            <CheckCircle2 size={24} />
            <div>
              <h3 style={{ fontSize: '1.05rem', fontWeight: 700 }}>No Tumor Predicted by AI Classifier</h3>
              <p style={{ fontSize: '0.875rem', marginTop: 2 }}>
                Normal anatomical brain tissue pattern predicted. Always consult a qualified neurologist or physician for clinical confirmation.
              </p>
            </div>
          </div>
        </div>
      )}

      {/* DENOISING FAILURE WARNING BANNER (if inference failed) */}
      {!hasDenoised && (
        <div className="card" style={{ backgroundColor: 'var(--status-danger-bg)', borderColor: 'var(--status-danger-border)' }}>
          <div style={{ display: 'flex', alignItems: 'center', gap: 12, color: 'var(--status-danger-text)' }}>
            <AlertTriangle size={22} />
            <div>
              <strong>{t.result.denoisingFailed}:</strong> {scan.denoisingError || 'The autoencoder model failed to generate a denoised output for this image.'}
            </div>
          </div>
        </div>
      )}

      {/* SCAN VIEWER SECTION: SLIDER, SIDE-BY-SIDE, DENOISED, ORIGINAL, GRAD-CAM */}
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
                onClick={() => setActiveTab('slider')}
                className={activeTab === 'slider' ? 'btn-primary' : 'btn-outline'}
                style={{ padding: '6px 14px', fontSize: '0.85rem' }}
              >
                {t.result.sliderTab}
              </button>
            )}

            {hasDenoised && (
              <button
                onClick={() => setActiveTab('comparison')}
                className={activeTab === 'comparison' ? 'btn-primary' : 'btn-outline'}
                style={{ padding: '6px 14px', fontSize: '0.85rem' }}
              >
                {t.result.sideBySideTab}
              </button>
            )}

            {hasDenoised && (
              <button
                onClick={() => setActiveTab('denoised')}
                className={activeTab === 'denoised' ? 'btn-primary' : 'btn-outline'}
                style={{ padding: '6px 14px', fontSize: '0.85rem' }}
              >
                {t.result.denoisedTab}
              </button>
            )}

            <button
              onClick={() => setActiveTab('original')}
              className={activeTab === 'original' ? 'btn-primary' : 'btn-outline'}
              style={{ padding: '6px 14px', fontSize: '0.85rem' }}
            >
              {t.result.originalTab}
            </button>

            {hasGradCam && (
              <button
                onClick={() => setActiveTab('gradcam')}
                className={activeTab === 'gradcam' ? 'btn-primary' : 'btn-outline'}
                style={{ padding: '6px 14px', fontSize: '0.85rem' }}
              >
                {t.result.gradcamTab}
              </button>
            )}
          </div>

          {onNavigateToAssistant && (
            <button
              onClick={() => onNavigateToAssistant(scan)}
              className="btn-secondary"
              style={{ padding: '6px 14px', fontSize: '0.85rem' }}
            >
              <MessageSquare size={16} />
              {t.result.askAssistant}
            </button>
          )}
        </div>

        {/* VIEWPORTS */}
        {hasDenoised && activeTab === 'slider' && scan.denoisedImageUrl ? (
          <BeforeAfterSlider
            beforeSrc={scan.originalImageUrl}
            afterSrc={scan.denoisedImageUrl}
            beforeLabel={t.result.originalTab}
            afterLabel={t.result.denoisedTab}
            height={420}
          />
        ) : hasDenoised && activeTab === 'comparison' ? (
          <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(300px, 1fr))', gap: 20 }}>
            <div>
              <div style={{ fontSize: '0.85rem', fontWeight: 600, color: 'var(--text-muted)', marginBottom: 8, display: 'flex', alignItems: 'center', gap: 6 }}>
                <Eye size={16} /> {t.result.originalLabel}
              </div>
              <div style={{ height: 380, backgroundColor: '#000', borderRadius: 'var(--radius-md)', border: '1px solid var(--border-light)', overflow: 'hidden' }}>
                <img src={scan.originalImageUrl} alt="Original Scan" style={{ width: '100%', height: '100%', objectFit: 'contain' }} />
              </div>
            </div>

            <div>
              <div style={{ fontSize: '0.85rem', fontWeight: 600, color: 'var(--primary-blue)', marginBottom: 8, display: 'flex', alignItems: 'center', gap: 6 }}>
                <Sliders size={16} /> {t.result.denoisedLabel}
              </div>
              <div style={{ height: 380, backgroundColor: '#0f172a', borderRadius: 'var(--radius-md)', border: '1px solid var(--border-light)', overflow: 'hidden', display: 'flex', alignItems: 'center', justifyContent: 'center' }}>
                {scan.denoisedImageUrl && (
                  <img src={scan.denoisedImageUrl} alt="Denoised Scan" style={{ width: '100%', height: '100%', objectFit: 'contain' }} />
                )}
              </div>
            </div>
          </div>
        ) : hasGradCam && activeTab === 'gradcam' && scan.highlightedImageUrl ? (
          <div style={{ display: 'flex', flexDirection: 'column', gap: 14 }}>
            <div style={{ padding: '10px 14px', borderRadius: 'var(--radius-md)', backgroundColor: 'var(--status-warning-bg)', border: '1px solid var(--status-warning-border)', color: 'var(--status-warning-text)', fontSize: '0.85rem' }}>
              <strong>Grad-CAM Attention Notice:</strong> {scan.localizationWarning || t.result.gradcamWarning}
            </div>
            <div style={{ display: 'grid', gridTemplateColumns: scan.heatmapImageUrl ? 'repeat(auto-fit, minmax(280px, 1fr))' : '1fr', gap: 16 }}>
              <div>
                <div style={{ fontSize: '0.85rem', fontWeight: 600, color: 'var(--primary-blue)', marginBottom: 8 }}>
                  Grad-CAM Overlay ({scan.localizationMethod || 'Neural Activation'})
                </div>
                <div style={{ height: 360, backgroundColor: '#000', borderRadius: 'var(--radius-md)', overflow: 'hidden', border: '1px solid var(--border-light)' }}>
                  <img src={scan.highlightedImageUrl} alt="Grad-CAM Overlay" style={{ width: '100%', height: '100%', objectFit: 'contain' }} />
                </div>
              </div>
              {scan.heatmapImageUrl && (
                <div>
                  <div style={{ fontSize: '0.85rem', fontWeight: 600, color: 'var(--text-muted)', marginBottom: 8 }}>
                    JET Activation Map
                  </div>
                  <div style={{ height: 360, backgroundColor: '#000', borderRadius: 'var(--radius-md)', overflow: 'hidden', border: '1px solid var(--border-light)' }}>
                    <img src={scan.heatmapImageUrl} alt="Grad-CAM Heatmap" style={{ width: '100%', height: '100%', objectFit: 'contain' }} />
                  </div>
                </div>
              )}
            </div>
          </div>
        ) : (
          <div style={{ height: 420, backgroundColor: '#0f172a', borderRadius: 'var(--radius-md)', border: '1px solid var(--border-light)', overflow: 'hidden', display: 'flex', alignItems: 'center', justifyContent: 'center' }}>
            {activeTab === 'denoised' && hasDenoised && scan.denoisedImageUrl ? (
              <img src={scan.denoisedImageUrl} alt="Denoised Scan" style={{ width: '100%', height: '100%', objectFit: 'contain' }} />
            ) : (
              <img src={scan.originalImageUrl} alt="Original Scan" style={{ width: '100%', height: '100%', objectFit: 'contain' }} />
            )}
          </div>
        )}

        <div style={{ marginTop: 20, padding: 16, backgroundColor: 'var(--bg-main)', borderRadius: 'var(--radius-md)', fontSize: '0.875rem', color: 'var(--text-medium)' }}>
          <strong>Diagnostic Status:</strong> {scan.notes || t.result.disclaimerBody}
        </div>
      </div>

      {/* REPORT MODAL */}
      {showReportModal && (
        <ReportModal scan={scan} user={user} onClose={() => setShowReportModal(false)} />
      )}
    </div>
  );
};
