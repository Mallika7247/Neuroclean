import React, { useEffect, useState } from 'react';
import { NeuroCleanLogo } from './NeuroCleanLogo';
import { MedicalBackground } from './MedicalBackground';

interface SplashScreenProps {
  onFinish: () => void;
  durationMs?: number;
}

export const SplashScreen: React.FC<SplashScreenProps> = ({
  onFinish,
  durationMs = 3000
}) => {
  const [progress, setProgress] = useState(0);

  useEffect(() => {
    const startTime = Date.now();
    const interval = setInterval(() => {
      const elapsed = Date.now() - startTime;
      const pct = Math.min(100, Math.floor((elapsed / durationMs) * 100));
      setProgress(pct);

      if (elapsed >= durationMs) {
        clearInterval(interval);
        onFinish();
      }
    }, 50);

    return () => clearInterval(interval);
  }, [onFinish, durationMs]);

  return (
    <div
      style={{
        position: 'fixed',
        top: 0,
        left: 0,
        right: 0,
        bottom: 0,
        background: 'linear-gradient(160deg, #FFFFFF 0%, #EFF8FF 52%, #ECFEFF 100%)',
        display: 'flex',
        flexDirection: 'column',
        alignItems: 'center',
        justifyContent: 'center',
        zIndex: 9999,
        padding: 24
      }}
    >
      <MedicalBackground />
      <div
        style={{
          position: 'relative',
          zIndex: 1,
          display: 'flex',
          flexDirection: 'column',
          alignItems: 'center',
          textAlign: 'center'
        }}
      >
        <div style={{ marginBottom: 24 }}>
          <NeuroCleanLogo size={80} showText={false} />
        </div>

        <h1
          style={{
            fontSize: '2rem',
            fontWeight: 700,
            color: 'var(--text-dark)',
            letterSpacing: '0.05em',
            marginBottom: 8
          }}
        >
          NEUROCLEAN
        </h1>

        <p
          style={{
            fontSize: '1rem',
            fontWeight: 500,
            color: 'var(--text-muted)',
            marginBottom: 48
          }}
        >
          AI Medical Image Support
        </p>

        {/* Minimal Progress Indicator */}
        <div
          style={{
            width: 180,
            height: 4,
            backgroundColor: '#E0F2FE',
            borderRadius: 2,
            overflow: 'hidden',
            marginBottom: 16
          }}
        >
          <div
            style={{
              width: `${progress}%`,
              height: '100%',
              background: 'var(--gradient-medical)',
              transition: 'width 0.05s linear'
            }}
          />
        </div>

        <button
          onClick={onFinish}
          style={{
            background: 'none',
            border: 'none',
            color: 'var(--text-light)',
            fontSize: '0.85rem',
            cursor: 'pointer',
            marginTop: 8
          }}
        >
          Skip Intro →
        </button>
      </div>
    </div>
  );
};
