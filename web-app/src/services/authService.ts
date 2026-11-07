import { loginUser, registerUser, forgotPassword, fetchCurrentUser, logoutUser } from './api';
import { User } from '../models';

export const authService = {
  login: loginUser,
  register: registerUser,
  forgotPassword: forgotPassword,
  getCurrentUser: fetchCurrentUser,
  logout: logoutUser
};
