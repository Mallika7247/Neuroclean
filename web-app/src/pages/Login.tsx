import React, { useState } from 'react';
import { User } from '../models';
import { loginUser } from '../services/api';

interface LoginProps {
  onLoginSuccess: (user: User) => void;
  onNavigateRegister: () => void;
  onNavigateForgot: () => void;
}

export const Login: React.FC<LoginProps> = ({
  onLoginSuccess,
  onNavigateRegister,
  onNavigateForgot
}) => {
  const [email, setEmail] = useState('doctor@hospital.org');
  const [password, setPassword] = useState('password123');
  const [error, setError] = useState<string | null>(null);
  const [loading, setLoading] = useState(false);

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    setError(null);
    setLoading(true);

    try {
      const res = await loginUser(email, password);
      onLoginSuccess(res.user);
    } catch (err: any) {
      setError(err.message || 'Login failed.');
    } finally {
      setLoading(false);
    }
  };

  return (
    <div className="auth-card">
      <div className="auth-header">
        <h2>Clinical Workstation Sign In</h2>
        <p className="auth-subtitle">Sign in to access AI medical image diagnostic tools.</p>
      </div>

      {error && <div className="alert alert-error">{error}</div>}

      <form onSubmit={handleSubmit} className="auth-form">
        <div className="form-group">
          <label htmlFor="email">Email Address</label>
          <input
            id="email"
            type="email"
            required
            value={email}
            onChange={(e) => setEmail(e.target.value)}
            placeholder="doctor@hospital.org"
          />
        </div>

        <div className="form-group">
          <label htmlFor="password">Password</label>
          <input
            id="password"
            type="password"
            required
            value={password}
            onChange={(e) => setPassword(e.target.value)}
            placeholder="••••••••"
          />
        </div>

        <button type="submit" disabled={loading} className="btn btn-primary btn-block">
          {loading ? 'Authenticating...' : 'Sign In to Workstation'}
        </button>

        <div className="auth-links">
          <button type="button" onClick={onNavigateForgot} className="btn-link">
            Forgot Password?
          </button>
          <button type="button" onClick={onNavigateRegister} className="btn-link">
            Don't have an account? Register
          </button>
        </div>
      </form>
    </div>
  );
};
