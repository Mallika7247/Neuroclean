import React from 'react';
import { DashboardPage } from './DashboardPage';
import { ScanRecord, User } from '../models';

interface DashboardProps {
  user: User;
  scans: ScanRecord[];
  onNavigateUpload: () => void;
  onSelectScan: (scan: ScanRecord) => void;
}

export const Dashboard: React.FC<DashboardProps> = (props) => {
  return <DashboardPage {...props} />;
};

export default Dashboard;
