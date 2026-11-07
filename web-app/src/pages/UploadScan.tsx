import React from 'react';
import { UploadScanPage } from './UploadScanPage';
import { ScanRecord } from '../models';

interface UploadScanProps {
  onScanComplete: (newScan: ScanRecord) => void;
}

export const UploadScan: React.FC<UploadScanProps> = (props) => {
  return <UploadScanPage {...props} />;
};

export default UploadScan;
