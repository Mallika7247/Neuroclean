import React, { useState } from 'react';
import { ScanRecord } from '../types';
import { TranslationBundle, TRANSLATIONS } from '../i18n/translations';
import { Search, Filter, Calendar, Download, Eye, UploadCloud, FileImage } from 'lucide-react';

interface HistoryPageProps {
  scans: ScanRecord[];
  onSelectScan: (scan: ScanRecord) => void;
  onNavigateUpload: () => void;
  t?: TranslationBundle;
}

export const HistoryPage: React.FC<HistoryPageProps> = ({ scans, onSelectScan, onNavigateUpload, t = TRANSLATIONS.en }) => {
  const [searchTerm, setSearchTerm] = useState('');
  const [typeFilter, setTypeFilter] = useState<'ALL' | 'MRI' | 'X-Ray'>('ALL');
  const [statusFilter, setStatusFilter] = useState<'ALL' | 'ABNORMAL' | 'NORMAL'>('ALL');

  const isAbnormalScan = (scan: ScanRecord) => {
    const lbl = (scan.diseaseName || scan.tumourStatus || '').toLowerCase();
    if (lbl.includes('no ') || lbl.includes('normal')) return false;
    return lbl.includes('glioma') || lbl.includes('meningioma') || lbl.includes('pituitary') || lbl.includes('fracture') || lbl.includes('pneumonia') || lbl.includes('detected');
  };

  const filteredScans = scans.filter(scan => {
    const matchesSearch =
      (scan.detectedBodyPart || scan.bodyPart || '').toLowerCase().includes(searchTerm.toLowerCase()) ||
      (scan.diseaseName || '').toLowerCase().includes(searchTerm.toLowerCase()) ||
      scan.id.toLowerCase().includes(searchTerm.toLowerCase());
    const matchesType = typeFilter === 'ALL' || scan.scanType === typeFilter;
    const abnormal = isAbnormalScan(scan);
    const matchesStatus = statusFilter === 'ALL' || (statusFilter === 'ABNORMAL' ? abnormal : !abnormal);
    return matchesSearch && matchesType && matchesStatus;
  });

  const handleDownloadImage = (scan: ScanRecord) => {
    const link = document.createElement('a');
    link.href = scan.denoisedImageUrl || scan.originalImageUrl;
    link.download = `NeuroClean_${scan.scanType}_${scan.bodyPart}_${scan.id}.png`;
    document.body.appendChild(link);
    link.click();
    document.body.removeChild(link);
  };

  if (scans.length === 0) {
    return (
      <div
        className="card"
        style={{
          maxWidth: 600,
          margin: '60px auto',
          textAlign: 'center',
          padding: '60px 32px',
          display: 'flex',
          flexDirection: 'column',
          alignItems: 'center',
          gap: 16
        }}
      >
        <div
          style={{
            width: 72,
            height: 72,
            borderRadius: '50%',
            backgroundColor: 'var(--primary-light)',
            color: 'var(--primary-blue)',
            display: 'flex',
            alignItems: 'center',
            justifyContent: 'center',
            marginBottom: 8
          }}
        >
          <FileImage size={36} />
        </div>

        <h2 style={{ fontSize: '1.5rem', fontWeight: 700, color: 'var(--text-dark)' }}>
          {t.nav.history}
        </h2>

        <p style={{ fontSize: '0.925rem', color: 'var(--text-muted)', maxWidth: 400 }}>
          {t.dashboard.noScans}
        </p>

        <button
          onClick={onNavigateUpload}
          className="btn-primary"
          style={{ padding: '12px 24px', fontSize: '1rem', marginTop: 12 }}
        >
          <UploadCloud size={20} />
          {t.dashboard.uploadNewScan}
        </button>
      </div>
    );
  }

  return (
    <div style={{ display: 'flex', flexDirection: 'column', gap: 28 }}>
      <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', flexWrap: 'wrap', gap: 16 }}>
        <div>
          <h1 style={{ fontSize: '1.75rem', fontWeight: 700, color: 'var(--text-dark)' }}>
            {t.nav.history}
          </h1>
          <p style={{ fontSize: '0.95rem', color: 'var(--text-muted)', marginTop: 4 }}>
            {t.dashboard.recentDescDoctor}
          </p>
        </div>

        <button onClick={onNavigateUpload} className="btn-primary">
          <UploadCloud size={18} />
          {t.dashboard.uploadNewScan}
        </button>
      </div>

      {/* SEARCH & FILTERS BAR */}
      <div
        className="card"
        style={{
          display: 'flex',
          gap: 16,
          alignItems: 'center',
          flexWrap: 'wrap',
          padding: 16
        }}
      >
        <div style={{ flex: 1, minWidth: 220, position: 'relative' }}>
          <Search size={18} style={{ position: 'absolute', left: 12, top: 12, color: 'var(--text-muted)' }} />
          <input
            type="text"
            className="form-input"
            style={{ paddingLeft: 38 }}
            placeholder="Search by body part, finding, or scan ID..."
            value={searchTerm}
            onChange={e => setSearchTerm(e.target.value)}
          />
        </div>

        <div style={{ display: 'flex', gap: 12, alignItems: 'center', flexWrap: 'wrap' }}>
          <div style={{ display: 'flex', alignItems: 'center', gap: 6 }}>
            <Filter size={16} style={{ color: 'var(--text-muted)' }} />
            <select
              className="form-input"
              style={{ width: 'auto', padding: '8px 12px' }}
              value={typeFilter}
              onChange={e => setTypeFilter(e.target.value as any)}
            >
              <option value="ALL">All Types (MRI & X-Ray)</option>
              <option value="MRI">MRI Only</option>
              <option value="X-Ray">X-Ray Only</option>
            </select>
          </div>

          <select
            className="form-input"
            style={{ width: 'auto', padding: '8px 12px' }}
            value={statusFilter}
            onChange={e => setStatusFilter(e.target.value as any)}
          >
            <option value="ALL">All Findings</option>
            <option value="ABNORMAL">Abnormal / Alerts</option>
            <option value="NORMAL">Normal / Healthy</option>
          </select>
        </div>
      </div>

      {/* SCANS GRID */}
      {filteredScans.length === 0 ? (
        <div className="card" style={{ textAlign: 'center', padding: '48px 0', color: 'var(--text-muted)' }}>
          No scans matched your search filter criteria.
        </div>
      ) : (
        <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fill, minmax(320px, 1fr))', gap: 20 }}>
          {filteredScans.map(scan => {
            const isDetected = isAbnormalScan(scan);
            return (
              <div key={scan.id} className="card" style={{ display: 'flex', flexDirection: 'column', gap: 16 }}>
                <div
                  style={{
                    height: 180,
                    borderRadius: 'var(--radius-md)',
                    overflow: 'hidden',
                    backgroundColor: '#000',
                    border: '1px solid var(--border-light)',
                    position: 'relative'
                  }}
                >
                  <img
                    src={scan.denoisedImageUrl || scan.originalImageUrl}
                    alt={scan.bodyPart}
                    style={{ width: '100%', height: '100%', objectFit: 'contain' }}
                  />
                  <div style={{ position: 'absolute', top: 10, left: 10, display: 'flex', gap: 6 }}>
                    <span className="badge badge-blue">{scan.scanType}</span>
                  </div>
                  <div style={{ position: 'absolute', top: 10, right: 10 }}>
                    <span className={isDetected ? 'badge badge-warning' : 'badge badge-success'}>
                      {scan.diseaseName || scan.tumourStatus}
                    </span>
                  </div>
                </div>

                <div>
                  <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center' }}>
                    <h3 style={{ fontSize: '1.1rem', fontWeight: 600, color: 'var(--text-dark)' }}>
                      {scan.detectedBodyPart || scan.bodyPart} Region
                    </h3>
                    <span style={{ fontSize: '0.78rem', color: 'var(--text-muted)' }}>
                      {scan.denoisedImageUrl ? 'Denoised' : 'Original'}
                    </span>
                  </div>

                  <div style={{ display: 'flex', alignItems: 'center', gap: 6, fontSize: '0.8rem', color: 'var(--text-muted)', marginTop: 6 }}>
                    <Calendar size={14} />
                    {new Date(scan.date).toLocaleDateString(undefined, { month: 'short', day: 'numeric', year: 'numeric' })}
                    <span style={{ marginLeft: 'auto', fontWeight: 500 }}>
                      {scan.psnr ? `PSNR ${scan.psnr} dB` : scan.processingStatus}
                    </span>
                  </div>
                </div>

                <div
                  style={{
                    paddingTop: 12,
                    borderTop: '1px solid var(--border-light)',
                    display: 'flex',
                    justifyContent: 'space-between',
                    alignItems: 'center'
                  }}
                >
                  <button
                    onClick={() => handleDownloadImage(scan)}
                    className="btn-outline"
                    style={{ padding: '6px 12px', fontSize: '0.8rem' }}
                  >
                    <Download size={14} />
                    Save Image
                  </button>

                  <button
                    onClick={() => onSelectScan(scan)}
                    className="btn-primary"
                    style={{ padding: '6px 14px', fontSize: '0.85rem' }}
                  >
                    <Eye size={14} />
                    {t.dashboard.viewResult}
                  </button>
                </div>
              </div>
            );
          })}
        </div>
      )}
    </div>
  );
};
