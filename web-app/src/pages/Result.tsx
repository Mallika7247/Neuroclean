import React from 'react';
import { ResultPage } from './ResultPage';
import { ScanRecord, User } from '../models';

interface ResultProps {
  scan: ScanRecord;
  user: User;
  onBack: () => void;
}

export const Result: React.FC<ResultProps> = (props) => {
  return <ResultPage {...props} />;
};

export default Result;
