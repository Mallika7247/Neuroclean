import React from 'react';
import { ArrowLeft, HelpCircle, Bot, ShieldCheck, UploadCloud, FileText } from 'lucide-react';

interface HelpPageProps {
  onBack?: () => void;
  onOpenAssistant: () => void;
  onOpenFeedback: () => void;
}

export const HelpPage: React.FC<HelpPageProps> = ({ onBack, onOpenAssistant, onOpenFeedback }) => {
  const faqs = [
    {
      q: 'What image formats and modalities are supported?',
      a: 'NeuroClean accepts genuine medical MRI and X-Ray scans in PNG, JPEG, WEBP, or BMP format (minimum 100x100 pixels). Unrelated non-medical photos are rejected.'
    },
    {
      q: 'How does NeuroClean MRI Denoising work?',
      a: 'A residual skip-connected autoencoder removes noise patch-by-patch at native resolution while preserving fine anatomical structures and boundaries, reporting PSNR and SSIM quality metrics.'
    },
    {
      q: 'When are Brain Tumour results and Grad-CAM shown?',
      a: 'Tumour classification (Glioma, Meningioma, Pituitary, No Tumor) and Grad-CAM activation maps are generated only when the scan is classified as an eligible Brain image.'
    },
    {
      q: 'Is NeuroClean a confirmed clinical diagnosis?',
      a: 'No. NeuroClean provides AI-assisted analysis for medical image support and screening only. Every report must be reviewed by a qualified medical specialist.'
    }
  ];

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
          <HelpCircle size={26} style={{ color: 'var(--primary-blue)' }} />
          Help &amp; Clinical Support
        </h1>
        <p style={{ fontSize: '0.95rem', color: 'var(--text-muted)', marginTop: 4 }}>
          Guidance on scan uploads, AI denoising interpretation, permanent reports, and support tools.
        </p>
      </div>

      <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(240px, 1fr))', gap: 16 }}>
        <div className="card" style={{ display: 'flex', flexDirection: 'column', gap: 10 }}>
          <Bot size={24} style={{ color: 'var(--primary-blue)' }} />
          <h3 style={{ fontSize: '1.05rem', fontWeight: 700, color: 'var(--text-dark)' }}>Ask AI Assistant</h3>
          <p style={{ fontSize: '0.86rem', color: 'var(--text-muted)', flex: 1 }}>
            Ask questions about NeuroClean features, denoising metrics, or your saved scan reports.
          </p>
          <button type="button" onClick={onOpenAssistant} className="btn-primary">
            Open AI Assistant
          </button>
        </div>

        <div className="card" style={{ display: 'flex', flexDirection: 'column', gap: 10 }}>
          <FileText size={24} style={{ color: 'var(--primary-blue)' }} />
          <h3 style={{ fontSize: '1.05rem', fontWeight: 700, color: 'var(--text-dark)' }}>Submit Feedback</h3>
          <p style={{ fontSize: '0.86rem', color: 'var(--text-muted)', flex: 1 }}>
            Report image issues, quality suggestions, or workflow feedback directly to your account archive.
          </p>
          <button type="button" onClick={onOpenFeedback} className="btn-outline">
            Go to Feedback
          </button>
        </div>
      </div>

      <div className="card" style={{ display: 'flex', flexDirection: 'column', gap: 16 }}>
        <h2 style={{ fontSize: '1.15rem', fontWeight: 700, color: 'var(--text-dark)', display: 'flex', alignItems: 'center', gap: 8 }}>
          <UploadCloud size={18} style={{ color: 'var(--primary-blue)' }} />
          Frequently Asked Questions
        </h2>
        {faqs.map((faq, idx) => (
          <div key={idx} style={{ paddingBottom: 14, borderBottom: idx < faqs.length - 1 ? '1px solid var(--border-light)' : 'none' }}>
            <h4 style={{ fontSize: '0.96rem', fontWeight: 600, color: 'var(--text-dark)', marginBottom: 4 }}>{faq.q}</h4>
            <p style={{ fontSize: '0.88rem', color: 'var(--text-muted)', lineHeight: 1.55, margin: 0 }}>{faq.a}</p>
          </div>
        ))}
      </div>

      <div className="card" style={{ display: 'flex', alignItems: 'flex-start', gap: 12, backgroundColor: 'var(--primary-light)', borderColor: 'var(--primary-blue)' }}>
        <ShieldCheck size={22} style={{ color: 'var(--primary-blue)', flexShrink: 0, marginTop: 2 }} />
        <div style={{ fontSize: '0.86rem', color: 'var(--text-dark)', lineHeight: 1.5 }}>
          <strong>Medical Responsibility Notice:</strong> NeuroClean v2.1 provides AI-assisted clinical image support only and must never replace radiologist or physician evaluation.
        </div>
      </div>
    </div>
  );
};
