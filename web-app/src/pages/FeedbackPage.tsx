import React, { useEffect, useState } from 'react';
import { FeedbackItem } from '../types';
import { fetchFeedback, submitFeedback } from '../services/api';
import { ArrowLeft, Star, Send, MessageSquareHeart, AlertCircle, CheckCircle2, RefreshCw } from 'lucide-react';

interface FeedbackPageProps {
  onBack?: () => void;
}

export const FeedbackPage: React.FC<FeedbackPageProps> = ({ onBack }) => {
  const [category, setCategory] = useState('Denoising Quality');
  const [rating, setRating] = useState(5);
  const [message, setMessage] = useState('');
  const [items, setItems] = useState<FeedbackItem[]>([]);
  const [loading, setLoading] = useState(true);
  const [submitting, setSubmitting] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [success, setSuccess] = useState<string | null>(null);

  const loadHistory = async () => {
    setLoading(true);
    setError(null);
    try {
      const list = await fetchFeedback();
      setItems(list);
    } catch (err: any) {
      setError(err?.message || 'Unable to load previous feedback.');
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadHistory();
  }, []);

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    setError(null);
    setSuccess(null);
    if (!message.trim()) {
      setError('Please enter your feedback comments before submitting.');
      return;
    }
    setSubmitting(true);
    try {
      const created = await submitFeedback(category, rating, message.trim());
      setItems(prev => [created, ...prev]);
      setMessage('');
      setRating(5);
      setSuccess('Thank you! Your feedback has been saved.');
    } catch (err: any) {
      setError(err?.message || 'Failed to submit feedback.');
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <div style={{ maxWidth: 820, margin: '0 auto', display: 'flex', flexDirection: 'column', gap: 24 }}>
      {onBack && (
        <div>
          <button
            onClick={onBack}
            className="btn-outline"
            style={{ display: 'inline-flex', alignItems: 'center', gap: 8, padding: '8px 16px', fontSize: '0.9rem' }}
          >
            <ArrowLeft size={16} />
            Back to Dashboard
          </button>
        </div>
      )}

      <div>
        <h1 style={{ fontSize: '1.75rem', fontWeight: 700, color: 'var(--text-dark)', display: 'flex', alignItems: 'center', gap: 10 }}>
          <MessageSquareHeart size={26} style={{ color: 'var(--primary-blue)' }} />
          Clinical Feedback
        </h1>
        <p style={{ fontSize: '0.95rem', color: 'var(--text-muted)', marginTop: 4 }}>
          Share your observations on MRI denoising clarity, clinical workflow usability, and AI report accuracy.
        </p>
      </div>

      {error && (
        <div style={{ padding: '12px 16px', borderRadius: 'var(--radius-md)', backgroundColor: 'var(--status-danger-bg)', color: 'var(--status-danger-text)', border: '1px solid var(--status-danger-border)', display: 'flex', alignItems: 'center', justifyContent: 'space-between', gap: 12 }}>
          <span style={{ display: 'flex', alignItems: 'center', gap: 8, fontSize: '0.9rem' }}>
            <AlertCircle size={18} />
            {error}
          </span>
          <button type="button" onClick={loadHistory} className="btn-outline" style={{ padding: '4px 10px', fontSize: '0.8rem' }}>
            <RefreshCw size={14} /> Retry
          </button>
        </div>
      )}

      {success && (
        <div style={{ padding: '12px 16px', borderRadius: 'var(--radius-md)', backgroundColor: 'var(--status-success-bg)', color: 'var(--status-success-text)', border: '1px solid var(--status-success-border)', display: 'flex', alignItems: 'center', gap: 8, fontSize: '0.9rem' }}>
          <CheckCircle2 size={18} />
          {success}
        </div>
      )}

      <form onSubmit={handleSubmit} className="card" style={{ display: 'flex', flexDirection: 'column', gap: 18 }}>
        <div>
          <label className="form-label">Feedback Category</label>
          <select className="form-input" value={category} onChange={e => setCategory(e.target.value)}>
            <option value="Denoising Quality">Denoising Quality</option>
            <option value="AI Classification & Reports">AI Classification &amp; Reports</option>
            <option value="Dashboard & History">Dashboard &amp; History</option>
            <option value="General">General</option>
          </select>
        </div>

        <div>
          <label className="form-label">Experience Rating ({rating}/5)</label>
          <div style={{ display: 'flex', gap: 8, marginTop: 4 }}>
            {[1, 2, 3, 4, 5].map(star => (
              <button
                key={star}
                type="button"
                onClick={() => setRating(star)}
                aria-label={`Rate ${star} star`}
                style={{
                  padding: '8px 12px',
                  borderRadius: 'var(--radius-md)',
                  border: '1px solid var(--border-light)',
                  backgroundColor: star <= rating ? 'var(--primary-light)' : 'var(--bg-main)',
                  color: star <= rating ? 'var(--primary-blue)' : 'var(--text-muted)',
                  cursor: 'pointer',
                  display: 'flex',
                  alignItems: 'center',
                  gap: 4
                }}
              >
                <Star size={16} fill={star <= rating ? 'currentColor' : 'none'} />
              </button>
            ))}
          </div>
        </div>

        <div>
          <label className="form-label">Comments &amp; Suggestions</label>
          <textarea
            className="form-input"
            rows={4}
            placeholder="Describe what worked well or what needs improvement..."
            value={message}
            onChange={e => setMessage(e.target.value)}
            required
          />
        </div>

        <div>
          <button type="submit" disabled={submitting} className="btn-primary">
            <Send size={16} />
            {submitting ? 'Submitting...' : 'Submit Feedback'}
          </button>
        </div>
      </form>

      <div className="card" style={{ display: 'flex', flexDirection: 'column', gap: 14 }}>
        <h2 style={{ fontSize: '1.1rem', fontWeight: 700, color: 'var(--text-dark)' }}>
          Your Submitted Feedback ({items.length})
        </h2>
        {loading ? (
          <p style={{ fontSize: '0.9rem', color: 'var(--text-muted)' }}>Loading saved feedback...</p>
        ) : items.length === 0 ? (
          <p style={{ fontSize: '0.9rem', color: 'var(--text-muted)' }}>
            No feedback submitted yet. Your submissions will be stored safely here.
          </p>
        ) : (
          items.map(item => (
            <div
              key={item.id}
              style={{
                padding: 14,
                borderRadius: 'var(--radius-md)',
                backgroundColor: 'var(--bg-main)',
                border: '1px solid var(--border-light)'
              }}
            >
              <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', gap: 8, flexWrap: 'wrap', marginBottom: 6 }}>
                <span className="badge badge-blue">{item.category}</span>
                <span style={{ fontSize: '0.8rem', color: 'var(--text-muted)' }}>
                  Rating: {item.rating}/5 • {new Date(item.createdAt).toLocaleDateString()}
                </span>
              </div>
              <p style={{ fontSize: '0.9rem', color: 'var(--text-dark)', margin: 0, lineHeight: 1.5 }}>
                {item.message}
              </p>
            </div>
          ))
        )}
      </div>
    </div>
  );
};
