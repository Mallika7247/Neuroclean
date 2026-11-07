import React, { useState } from 'react';
import { ScanRecord } from '../types';
import { Search, Filter, Calendar, Download, Eye, AlertTriangle, CheckCircle2, UploadCloud, FileImage } from 'lucide-react';
import { getFileUrl } from '../services/api';

interface HistoryPageProps {
  scans: ScanRecord[];
  onSelectScan: (scan: ScanRecord) => void;
  onNavigateUpload: () => void;
}

export const HistoryPage: React.FC<HistoryPageProps> = ({ scans, onSelectScan, onNavigateUpload }) => {
  const [searchTerm, setSearchTerm] = useState('');
  const [typeFilter, setTypeFilter] = useState<'ALL' | 'MRI' | 'X-Ray'>('ALL');
  const [statusFilter, setStatusFilter] = useState<'ALL' | 'Tumour Detected' | 'No Tumour Detected'>('ALL');

  const filteredScans = scans.filter(scan => {
    const matchesSearch = scan.bodyPart.toLowerCase().includes(searchTerm.toLowerCase()) ||
                          scan.id.toLowerCase().includes(searchTerm.toLowerCase());
    const matchesType = typeFilter === 'ALL' || scan.scanType === typeFilter;
    const matchesStatus = statusFilter === 'ALL' || scan.tumourStatus === statusFilter;
    return matchesSearch && matchesType && matchesStatus;
  });

  const handleDownloadImage = (scan: ScanRecord) => {
    const link = document.createElement('a');
    link.href = scan.denoisedImageUrl || scan.originalImageUrl;
    link.download = `NeuroClean_${scan.scanType}_${scan.bodyPart}_${scan.id}.jpg`;
    document.body.appendChild(link);
    link.click();
    document.body.removeChild(link);
  };

  // EMPTY STATE WHEN USER HAS NO SCANS AT ALL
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
          No Scans Yet
        </h2>
        
        <p style={{ fontSize: '0.925rem', color: 'var(--text-muted)', maxWidth: 400 }}>
          You haven't uploaded any MRI or X-Ray scans to your workstation archive yet.
        </p>

        <button
          onClick={onNavigateUpload}
          className="btn-primary"
          style={{ padding: '12px 24px', fontSize: '1rem', marginTop: 12 }}
        >
          <UploadCloud size={20} />
          Upload Your First Scan
        </button>
      </div>
    );
  }

  return (
    <div style={{ display: 'flex', flexDirection: 'column', gap: 28 }}>
      <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', flexWrap: 'wrap', gap: 16 }}>
        <div>
          <h1 style={{ fontSize: '1.75rem', fontWeight: 700, color: 'var(--text-dark)' }}>
            Scan History & Archive
          </h1>
          <p style={{ fontSize: '0.95rem', color: 'var(--text-muted)', marginTop: 4 }}>
            Access and inspect previous MRI and X-Ray diagnostic records.
          </p>
        </div>

        <button onClick={onNavigateUpload} className="btn-primary">
          <UploadCloud size={18} />
          Upload New Scan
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
            placeholder="Search by body part or scan ID..."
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
            <option value="ALL">All Diagnostic Statuses</option>
            <option value="Tumour Detected">Tumour Detected</option>
            <option value="No Tumour Detected">No Tumour Detected</option>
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
            const isDetected = scan.tumourStatus === 'Tumour Detected' || scan.tumourStatus === 'TUMOUR_DETECTED';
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
                      {scan.tumourStatus}
                    </span>
                  </div>
                </div>

                <div>
                  <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center' }}>
                    <h3 style={{ fontSize: '1.1rem', fontWeight: 600, color: 'var(--text-dark)' }}>
                      {scan.bodyPart} Region
                    </h3>
                    <span style={{ fontSize: '0.8rem', color: 'var(--text-muted)' }}>
                      {scan.id}
                    </span>
                  </div>

                  <div style={{ display: 'flex', alignItems: 'center', gap: 6, fontSize: '0.8rem', color: 'var(--text-muted)', marginTop: 6 }}>
                    <Calendar size={14} />
                    {new Date(scan.date).toLocaleDateString(undefined, { month: 'short', day: 'numeric', year: 'numeric' })}
                    <span style={{ marginLeft: 'auto', fontWeight: 500 }}>
                      Status: {scan.processingStatus}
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
                    id={`view-result-history-${scan.id}`}
                    onClick={() => onSelectScan(scan)}
                    className="btn-primary"
                    style={{ padding: '6px 14px', fontSize: '0.85rem' }}
                  >
                    <Eye size={14} />
                    View Result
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
