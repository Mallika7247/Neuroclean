import React, { useState } from 'react';
import { AssistantMessage, ScanRecord } from '../types';
import { queryAIAssistant } from '../services/api';
import { Bot, Send, User as UserIcon, ShieldAlert, Sparkles, HelpCircle } from 'lucide-react';

interface AIAssistantPageProps {
  initialScanContext?: ScanRecord | null;
}

export const AIAssistantPage: React.FC<AIAssistantPageProps> = ({ initialScanContext }) => {
  const [messages, setMessages] = useState<AssistantMessage[]>([
    {
      id: 'msg_init',
      sender: 'assistant',
      text: initialScanContext
        ? `Hello! I see you have a ${initialScanContext.bodyPart} ${initialScanContext.scanType} scan result (${initialScanContext.diseaseName || initialScanContext.tumourStatus} with ${initialScanContext.confidence}% confidence). How can I assist you with understanding this report?`
        : 'Hello! I am your NeuroClean AI Assistant. How can I assist you with understanding MRI scans, denoising filters, brain tumour classification (Glioma, Meningioma, Pituitary), or Grad-CAM heatmaps today?',
      timestamp: new Date().toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' }),
      category: 'NeuroClean AI Assistant',
      disclaimer: 'Clinical Disclaimer: Educational AI support assistant only. Does not replace professional medical diagnosis by a physician.'
    }
  ]);

  const [inputText, setInputText] = useState('');
  const [loading, setLoading] = useState(false);

  const sampleQuestions = [
    "What is MRI?",
    "What is Grad-CAM in NeuroClean?",
    "What does my result mean?",
    "Does the highlighted area definitely mean I have a tumour?",
    "What is the difference between Glioma and Meningioma?"
  ];

  const handleSend = async (queryText?: string) => {
    const text = queryText || inputText;
    if (!text.trim() || loading) return;

    const userMsg: AssistantMessage = {
      id: `usr_${Date.now()}`,
      sender: 'user',
      text: text,
      timestamp: new Date().toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' })
    };

    const updatedMessages = [...messages, userMsg];
    setMessages(updatedMessages);
    if (!queryText) setInputText('');
    setLoading(true);

    const historyList = updatedMessages.slice(-6).map(m => ({
      sender: m.sender,
      text: m.text
    }));

    const contextObj = initialScanContext ? {
      bodyPart: initialScanContext.bodyPart,
      scanType: initialScanContext.scanType,
      diseaseName: initialScanContext.diseaseName || initialScanContext.tumourStatus,
      prediction: initialScanContext.diseaseName || initialScanContext.tumourStatus,
      confidence: initialScanContext.confidence,
      severity: initialScanContext.severity || 'Moderate',
      affectedRegion: initialScanContext.affectedRegion || 'Brain',
      localizationStatus: initialScanContext.localizationStatus || 'GRAD_CAM',
      localizationMethod: initialScanContext.localizationMethod || 'Grad-CAM Heatmap'
    } : undefined;

    try {
      const response = await queryAIAssistant(text, historyList, contextObj);
      const aiMsg: AssistantMessage = {
        id: `ai_${Date.now()}`,
        sender: 'assistant',
        text: response.reply || response.answer,
        timestamp: new Date().toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' }),
        category: response.category,
        provider: response.provider,
        disclaimer: response.disclaimer
      };
      setMessages(prev => [...prev, aiMsg]);
    } catch (err) {
      const errMsg: AssistantMessage = {
        id: `ai_err_${Date.now()}`,
        sender: 'assistant',
        text: 'NeuroClean AI Assistant is currently processing high traffic. Please try again shortly.',
        timestamp: new Date().toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' })
      };
      setMessages(prev => [...prev, errMsg]);
    } finally {
      setLoading(false);
    }
  };

  return (
    <div style={{ maxWidth: 900, margin: '0 auto', display: 'flex', flexDirection: 'column', gap: 20, height: 'calc(100vh - 140px)' }}>
      <div>
        <h1 style={{ fontSize: '1.75rem', fontWeight: 700, color: 'var(--text-dark)' }}>
          AI Medical Knowledge Assistant
        </h1>
        <div
          style={{
            marginTop: 10,
            padding: '10px 14px',
            backgroundColor: 'var(--status-warning-bg)',
            border: '1px solid var(--status-warning-border)',
            borderRadius: 'var(--radius-md)',
            display: 'flex',
            alignItems: 'center',
            gap: 10,
            fontSize: '0.825rem',
            color: 'var(--status-warning-text)'
          }}
        >
          <ShieldAlert size={18} style={{ flexShrink: 0 }} />
          <span>
            <strong>Clinical Disclaimer:</strong> The NeuroClean AI Assistant provides educational information only. It does NOT replace medical evaluation, official radiological reports, or diagnosis by a licensed physician.
          </span>
        </div>
      </div>

      <div style={{ display: 'flex', gap: 8, overflowX: 'auto', paddingBottom: 4 }}>
        {sampleQuestions.map((q, idx) => (
          <button
            key={idx}
            onClick={() => handleSend(q)}
            className="btn-outline"
            style={{ padding: '6px 12px', fontSize: '0.8rem', whiteSpace: 'nowrap', backgroundColor: 'var(--bg-surface)' }}
          >
            <HelpCircle size={14} />
            {q}
          </button>
        ))}
      </div>

      <div
        className="card"
        style={{
          flex: 1,
          overflowY: 'auto',
          display: 'flex',
          flexDirection: 'column',
          gap: 16,
          padding: 20,
          backgroundColor: 'var(--bg-surface)'
        }}
      >
        {messages.map(msg => (
          <div
            key={msg.id}
            style={{
              display: 'flex',
              flexDirection: 'column',
              alignItems: msg.sender === 'user' ? 'flex-end' : 'flex-start'
            }}
          >
            <div
              style={{
                display: 'flex',
                gap: 10,
                maxWidth: '85%',
                flexDirection: msg.sender === 'user' ? 'row-reverse' : 'row'
              }}
            >
              <div
                style={{
                  width: 34,
                  height: 34,
                  borderRadius: '50%',
                  backgroundColor: msg.sender === 'user' ? 'var(--primary-light)' : 'var(--primary-blue)',
                  color: msg.sender === 'user' ? 'var(--primary-blue)' : '#FFFFFF',
                  display: 'flex',
                  alignItems: 'center',
                  justifyContent: 'center',
                  flexShrink: 0
                }}
              >
                {msg.sender === 'user' ? <UserIcon size={18} /> : <Bot size={18} />}
              </div>

              <div
                style={{
                  backgroundColor: msg.sender === 'user' ? 'var(--primary-light)' : 'var(--bg-main)',
                  border: msg.sender === 'user' ? '1px solid var(--primary-border)' : '1px solid var(--border-light)',
                  padding: '12px 16px',
                  borderRadius: 'var(--radius-md)',
                  color: 'var(--text-dark)',
                  fontSize: '0.925rem',
                  lineHeight: 1.5
                }}
              >
                {msg.category && (
                  <span style={{ fontSize: '0.75rem', fontWeight: 600, color: 'var(--primary-blue)', display: 'block', marginBottom: 4 }}>
                    {msg.category} {msg.provider ? `(${msg.provider})` : ''}
                  </span>
                )}
                {msg.text}

                {msg.disclaimer && (
                  <div style={{ marginTop: 8, paddingTop: 6, borderTop: '1px solid var(--border-light)', fontSize: '0.75rem', color: 'var(--text-muted)' }}>
                    {msg.disclaimer}
                  </div>
                )}
              </div>
            </div>
            <span style={{ fontSize: '0.75rem', color: 'var(--text-light)', marginTop: 4, margin: msg.sender === 'user' ? '4px 44px 0 0' : '4px 0 0 44px' }}>
              {msg.timestamp}
            </span>
          </div>
        ))}
        {loading && (
          <div style={{ display: 'flex', gap: 10, alignItems: 'center', color: 'var(--text-muted)', fontSize: '0.875rem' }}>
            <Sparkles size={18} className="animate-spin" />
            NeuroClean AI Assistant processing question...
          </div>
        )}
      </div>

      <form
        onSubmit={e => { e.preventDefault(); handleSend(); }}
        style={{ display: 'flex', gap: 12 }}
      >
        <input
          type="text"
          className="form-input"
          style={{ flex: 1, padding: '12px 16px' }}
          placeholder="Ask a question about MRI, X-Ray, denoising, or scan results..."
          value={inputText}
          onChange={e => setInputText(e.target.value)}
        />
        <button
          type="submit"
          disabled={!inputText.trim() || loading}
          className="btn-primary"
          style={{ padding: '0 24px' }}
        >
          <Send size={18} />
          Ask
        </button>
      </form>
    </div>
  );
};
