import React from 'react';
import { HistoryPage } from './HistoryPage';
import { ScanRecord } from '../models';

interface HistoryProps {
  scans: ScanRecord[];
  onSelectScan: (scan: ScanRecord) => void;
  onNavigateUpload: () => void;
}

export const History: React.FC<HistoryProps> = (props) => {
  return <HistoryPage {...props} />;
};

export default History;
