import React from 'react';
import { ProfilePage } from './ProfilePage';
import { ScanRecord, User } from '../models';

interface ProfileProps {
  user: User;
  scans: ScanRecord[];
  onLogout: () => void;
}

export const Profile: React.FC<ProfileProps> = (props) => {
  return <ProfilePage {...props} />;
};

export default Profile;
