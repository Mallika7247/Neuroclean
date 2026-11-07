import React, { useState } from 'react';
import { forgotPassword } from '../services/api';

interface ForgotPasswordProps {
  onNavigateLogin: () => void;
}

export const ForgotPassword: React.FC<ForgotPasswordProps> = ({ onNavigateLogin }) => {
  const [email, setEmail] = useState('');
  const [msg, setMsg] = useState<string | null>(null);
  const [loading, setLoading] = useState(false);

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    setLoading(true);
    const result = await forgotPassword(email);
    setMsg(result);
    setLoading(false);
  };

  return (
    <div className="auth-card">
      <div className="auth-header">
        <h2>Reset Password</h2>
        <p className="auth-subtitle">Enter registered email for reset instructions.</p>
      </div>

      {msg && <div className="alert alert-success">{msg}</div>}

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

        <button type="submit" disabled={loading} className="btn btn-primary btn-block">
          {loading ? 'Sending Instructions...' : 'Send Reset Link'}
        </button>

        <div className="auth-links">
          <button type="button" onClick={onNavigateLogin} className="btn-link">
            ← Back to Sign In
          </button>
        </div>
      </form>
    </div>
  );
};
