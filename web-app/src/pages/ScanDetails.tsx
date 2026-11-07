import React from 'react';
import { ScanRecord, User } from '../models';
import { formatDate } from '../utils/formatters';

interface ScanDetailsProps {
  scan: ScanRecord;
  user: User;
  onBack: () => Unit;
}

type Unit = void;

export const ScanDetails: React.FC<ScanDetailsProps> = ({ scan, user, onBack }) => {
  return (
    <div className="page-container">
      <button onClick={onBack} className="btn btn-outline btn-sm" style={{ marginBottom: '1rem' }}>
        ← Back to Archive
      </button>

      <div className="card">
        <div className="card-header">
          <h3>Scan Reference: {scan.id}</h3>
          <span className="badge badge-info">{scan.scanType}</span>
        </div>
        <div className="card-body">
          <p><strong>Body Region:</strong> {scan.detectedBodyPart || scan.bodyPart || 'Brain'}</p>
          <p><strong>Created:</strong> {formatDate(scan.createdAt)}</p>
          <p><strong>Tumour Status:</strong> <span style={{ color: scan.tumourStatus?.includes('Detected') ? '#DC2626' : '#16A34A', fontWeight: 'bold' }}>{scan.tumourStatus || 'N/A'}</span></p>
          <p><strong>Notes:</strong> {scan.notes || 'None'}</p>

          <div style={{ marginTop: '1.5rem' }}>
            <a href={scan.reportUrl} target="_blank" rel="noopener noreferrer" className="btn btn-primary">
              Download Clinical PDF Report
            </a>
          </div>
        </div>
      </div>
    </div>
  );
};
