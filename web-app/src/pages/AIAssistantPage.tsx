import React, { useEffect, useRef, useState } from 'react';
import { AssistantMessage, ScanRecord } from '../types';
import { queryAIAssistant } from '../services/api';
import { Bot, Send, User as UserIcon, Sparkles, HelpCircle, Activity } from 'lucide-react';

interface AIAssistantPageProps {
  initialScanContext?: ScanRecord | null;
}

const buildWelcomeMessage = (scan?: ScanRecord | null): AssistantMessage => ({
  id: 'msg_init',
  sender: 'assistant',
  text: scan
    ? `Scan context loaded: ${scan.detectedBodyPart || scan.bodyPart} ${scan.scanType} (${scan.diseaseName || scan.tumourStatus}, ${scan.confidence}% confidence). Ask any question about these findings or image metrics.`
    : 'Ask anything about MRI denoising, PSNR/SSIM metrics, brain tumour classes, or your scan results.',
  timestamp: new Date().toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' }),
  category: 'NeuroClean AI'
});

export const AIAssistantPage: React.FC<AIAssistantPageProps> = ({ initialScanContext }) => {
  const [messages, setMessages] = useState<AssistantMessage[]>([buildWelcomeMessage(initialScanContext)]);
  const [inputText, setInputText] = useState('');
  const [loading, setLoading] = useState(false);
  const bottomRef = useRef<HTMLDivElement>(null);

  useEffect(() => {
    setMessages([buildWelcomeMessage(initialScanContext)]);
  }, [initialScanContext?.id]);

  useEffect(() => {
    bottomRef.current?.scrollIntoView({ behavior: 'smooth' });
  }, [messages, loading]);

  const sampleQuestions = [
    'What is PSNR?',
    'What is MRI denoising?',
    'What is Grad-CAM in NeuroClean?',
    'What does my result mean?',
    'Difference between Glioma and Meningioma?'
  ];

  const handleSend = async (queryText?: string) => {
    const text = queryText || inputText;
    if (!text.trim() || loading) return;

    const userMsg: AssistantMessage = {
      id: `usr_${Date.now()}`,
      sender: 'user',
      text,
      timestamp: new Date().toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' })
    };

    const updatedMessages = [...messages, userMsg];
    setMessages(updatedMessages);
    if (!queryText) setInputText('');
    setLoading(true);

    const historyList = updatedMessages.slice(-8).map(m => ({
      sender: m.sender,
      text: m.text
    }));

    const contextObj = initialScanContext
      ? {
          bodyPart: initialScanContext.detectedBodyPart || initialScanContext.bodyPart,
          scanType: initialScanContext.scanType,
          diseaseName: initialScanContext.diseaseName || initialScanContext.tumourStatus,
          prediction: initialScanContext.diseaseName || initialScanContext.tumourStatus,
          confidence: initialScanContext.confidence,
          severity: initialScanContext.severity || 'Moderate',
          affectedRegion: initialScanContext.affectedRegion || 'Brain',
          psnr: initialScanContext.psnr,
          ssim: initialScanContext.ssim,
          denoisingStatus: initialScanContext.denoisingStatus
        }
      : undefined;

    try {
      const response = await queryAIAssistant(text, historyList, contextObj, initialScanContext?.id);
      const aiMsg: AssistantMessage = {
        id: `ai_${Date.now()}`,
        sender: 'assistant',
        text: response.reply || response.answer,
        timestamp: new Date().toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' }),
        category: 'NeuroClean AI'
      };
      setMessages(prev => [...prev, aiMsg]);
    } catch (err: any) {
      const errText =
        err?.message && !/gemini/i.test(err.message)
          ? err.message
          : 'NeuroClean AI Assistant is currently unavailable. Please verify the service is running and try again.';
      const errMsg: AssistantMessage = {
        id: `ai_err_${Date.now()}`,
        sender: 'assistant',
        text: errText,
        timestamp: new Date().toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' }),
        category: 'NeuroClean AI'
      };
      setMessages(prev => [...prev, errMsg]);
    } finally {
      setLoading(false);
    }
  };

  return (
    <div style={{ maxWidth: 920, margin: '0 auto', display: 'flex', flexDirection: 'column', gap: 16, height: 'calc(100vh - 136px)' }}>
      {/* HEADER */}
      <div
        className="card"
        style={{
          padding: '18px 22px',
          background: 'var(--gradient-surface-accent)',
          borderColor: 'var(--primary-border)',
          display: 'flex',
          alignItems: 'center',
          justifyContent: 'space-between',
          flexWrap: 'wrap',
          gap: 12
        }}
      >
        <div style={{ display: 'flex', alignItems: 'center', gap: 14 }}>
          <div
            style={{
              width: 44,
              height: 44,
              borderRadius: '12px',
              background: 'var(--gradient-medical)',
              color: '#FFFFFF',
              display: 'flex',
              alignItems: 'center',
              justifyContent: 'center',
              boxShadow: '0 4px 12px rgba(2, 132, 199, 0.25)',
              flexShrink: 0
            }}
          >
            <Bot size={22} />
          </div>
          <div>
            <h1 style={{ fontSize: '1.35rem', fontWeight: 700, color: 'var(--text-dark)', lineHeight: 1.2 }}>
              NeuroClean AI Assistant
            </h1>
            <p style={{ fontSize: '0.84rem', color: 'var(--text-muted)', marginTop: 2 }}>
              Clear, direct guidance for MRI denoising, quality metrics, and scan reports.
            </p>
          </div>
        </div>

        {initialScanContext && (
          <div
            style={{
              display: 'inline-flex',
              alignItems: 'center',
              gap: 8,
              padding: '6px 12px',
              borderRadius: 'var(--radius-full)',
              backgroundColor: 'var(--bg-surface)',
              border: '1px solid var(--primary-border)',
              fontSize: '0.78rem',
              fontWeight: 600,
              color: 'var(--primary-blue)'
            }}
          >
            <Activity size={14} />
            {initialScanContext.detectedBodyPart || initialScanContext.bodyPart} {initialScanContext.scanType} • {initialScanContext.diseaseName || initialScanContext.tumourStatus}
          </div>
        )}
      </div>

      {/* QUICK SUGGESTION PILLS */}
      <div style={{ display: 'flex', gap: 8, overflowX: 'auto', paddingBottom: 2 }}>
        {sampleQuestions.map((q, idx) => (
          <button
            key={idx}
            onClick={() => handleSend(q)}
            className="btn-outline"
            style={{
              padding: '7px 13px',
              fontSize: '0.8rem',
              whiteSpace: 'nowrap',
              backgroundColor: 'var(--bg-surface)',
              borderColor: 'var(--primary-border)',
              color: 'var(--text-medium)',
              borderRadius: 'var(--radius-full)'
            }}
          >
            <HelpCircle size={13} style={{ color: 'var(--accent-teal)' }} />
            {q}
          </button>
        ))}
      </div>

      {/* CHAT THREAD */}
      <div
        className="card"
        style={{
          flex: 1,
          overflowY: 'auto',
          display: 'flex',
          flexDirection: 'column',
          gap: 18,
          padding: 22,
          backgroundColor: 'var(--bg-surface)'
        }}
      >
        {messages.map(msg => {
          const isUser = msg.sender === 'user';
          return (
            <div
              key={msg.id}
              style={{
                display: 'flex',
                flexDirection: 'column',
                alignItems: isUser ? 'flex-end' : 'flex-start'
              }}
            >
              <div
                style={{
                  display: 'flex',
                  gap: 10,
                  maxWidth: '82%',
                  flexDirection: isUser ? 'row-reverse' : 'row',
                  alignItems: 'flex-start'
                }}
              >
                <div
                  style={{
                    width: 34,
                    height: 34,
                    borderRadius: '50%',
                    background: isUser ? 'var(--primary-light)' : 'var(--gradient-medical)',
                    color: isUser ? 'var(--primary-blue)' : '#FFFFFF',
                    display: 'flex',
                    alignItems: 'center',
                    justifyContent: 'center',
                    flexShrink: 0,
                    boxShadow: isUser ? 'none' : '0 3px 8px rgba(2, 132, 199, 0.2)'
                  }}
                >
                  {isUser ? <UserIcon size={17} /> : <Bot size={17} />}
                </div>

                <div
                  style={{
                    background: isUser ? 'var(--gradient-medical)' : 'var(--bg-surface-solid)',
                    border: isUser ? 'none' : '1px solid var(--border-light)',
                    padding: '13px 17px',
                    borderRadius: isUser ? '16px 4px 16px 16px' : '4px 16px 16px 16px',
                    color: isUser ? '#FFFFFF' : 'var(--text-dark)',
                    fontSize: '0.935rem',
                    lineHeight: 1.6,
                    whiteSpace: 'pre-wrap',
                    boxShadow: 'var(--shadow-sm)'
                  }}
                >
                  {!isUser && msg.category && (
                    <span
                      style={{
                        fontSize: '0.74rem',
                        fontWeight: 700,
                        color: 'var(--accent-teal)',
                        letterSpacing: '0.02em',
                        display: 'block',
                        marginBottom: 4
                      }}
                    >
                      {msg.category}
                    </span>
                  )}
                  {msg.text}
                </div>
              </div>
              <span
                style={{
                  fontSize: '0.73rem',
                  color: 'var(--text-light)',
                  margin: isUser ? '4px 46px 0 0' : '4px 0 0 46px'
                }}
              >
                {msg.timestamp}
              </span>
            </div>
          );
        })}

        {loading && (
          <div style={{ display: 'flex', gap: 10, alignItems: 'center', color: 'var(--primary-blue)', fontSize: '0.88rem', paddingLeft: 44 }}>
            <Sparkles size={17} />
            NeuroClean AI is responding...
          </div>
        )}
        <div ref={bottomRef} />
      </div>

      {/* INPUT BAR */}
      <form
        onSubmit={e => {
          e.preventDefault();
          handleSend();
        }}
        className="card"
        style={{
          display: 'flex',
          gap: 12,
          padding: 12,
          alignItems: 'center'
        }}
      >
        <input
          type="text"
          className="form-input"
          style={{ flex: 1, padding: '12px 16px', border: 'none', backgroundColor: 'var(--bg-main)' }}
          placeholder="Ask about MRI denoising, image metrics, or your scan results..."
          value={inputText}
          onChange={e => setInputText(e.target.value)}
        />
        <button
          type="submit"
          disabled={!inputText.trim() || loading}
          className="btn-primary"
          style={{ padding: '12px 22px' }}
        >
          <Send size={17} />
          Ask
        </button>
      </form>
    </div>
  );
};
