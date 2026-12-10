import React, { useState, useRef } from 'react';

interface BeforeAfterSliderProps {
  beforeSrc: string;
  afterSrc: string;
  beforeLabel?: string;
  afterLabel?: string;
  height?: number;
}

export const BeforeAfterSlider: React.FC<BeforeAfterSliderProps> = ({
  beforeSrc,
  afterSrc,
  beforeLabel = 'Original',
  afterLabel = 'Denoised',
  height = 420
}) => {
  const [sliderPos, setSliderPos] = useState(50);
  const containerRef = useRef<HTMLDivElement>(null);

  const updateFromClientX = (clientX: number) => {
    const el = containerRef.current;
    if (!el) return;
    const rect = el.getBoundingClientRect();
    const pct = Math.max(0, Math.min(100, ((clientX - rect.left) / rect.width) * 100));
    setSliderPos(Math.round(pct));
  };

  return (
    <div style={{ display: 'flex', flexDirection: 'column', gap: 12 }}>
      <div
        ref={containerRef}
        onMouseDown={(e) => updateFromClientX(e.clientX)}
        onMouseMove={(e) => {
          if (e.buttons === 1) updateFromClientX(e.clientX);
        }}
        onTouchMove={(e) => {
          if (e.touches[0]) updateFromClientX(e.touches[0].clientX);
        }}
        style={{
          position: 'relative',
          height,
          backgroundColor: '#000',
          borderRadius: 'var(--radius-md)',
          border: '1px solid var(--border-light)',
          overflow: 'hidden',
          userSelect: 'none',
          cursor: 'ew-resize'
        }}
      >
        {/* Base Layer: Denoised (After) */}
        <img
          src={afterSrc}
          alt={afterLabel}
          draggable={false}
          style={{
            position: 'absolute',
            inset: 0,
            width: '100%',
            height: '100%',
            objectFit: 'contain'
          }}
        />

        {/* Clipped Layer: Original (Before) */}
        <div
          style={{
            position: 'absolute',
            inset: 0,
            clipPath: `inset(0 ${100 - sliderPos}% 0 0)`
          }}
        >
          <img
            src={beforeSrc}
            alt={beforeLabel}
            draggable={false}
            style={{
              width: '100%',
              height: '100%',
              objectFit: 'contain'
            }}
          />
        </div>

        {/* Vertical Divider */}
        <div
          style={{
            position: 'absolute',
            top: 0,
            bottom: 0,
            left: `${sliderPos}%`,
            width: 2,
            backgroundColor: '#38BDF8',
            boxShadow: '0 0 8px rgba(56, 189, 248, 0.9)',
            transform: 'translateX(-1px)',
            pointerEvents: 'none'
          }}
        >
          <div
            style={{
              position: 'absolute',
              top: '50%',
              left: '50%',
              transform: 'translate(-50%, -50%)',
              width: 32,
              height: 32,
              borderRadius: '50%',
              backgroundColor: '#0284C7',
              border: '2px solid #FFFFFF',
              color: '#FFFFFF',
              display: 'flex',
              alignItems: 'center',
              justifyContent: 'center',
              fontSize: '0.75rem',
              fontWeight: 700,
              boxShadow: '0 2px 6px rgba(0,0,0,0.4)'
            }}
          >
            ↔
          </div>
        </div>

        {/* Corner Labels */}
        <span
          style={{
            position: 'absolute',
            top: 12,
            left: 12,
            padding: '4px 10px',
            borderRadius: 6,
            backgroundColor: 'rgba(15, 23, 42, 0.78)',
            color: '#F8FAFC',
            fontSize: '0.78rem',
            fontWeight: 600,
            pointerEvents: 'none'
          }}
        >
          {beforeLabel}
        </span>

        <span
          style={{
            position: 'absolute',
            top: 12,
            right: 12,
            padding: '4px 10px',
            borderRadius: 6,
            backgroundColor: 'rgba(2, 132, 199, 0.88)',
            color: '#FFFFFF',
            fontSize: '0.78rem',
            fontWeight: 600,
            pointerEvents: 'none'
          }}
        >
          {afterLabel}
        </span>
      </div>

      {/* Accessible Range Control */}
      <div style={{ display: 'flex', alignItems: 'center', gap: 12 }}>
        <span style={{ fontSize: '0.8rem', color: 'var(--text-muted)', minWidth: 64 }}>{beforeLabel}</span>
        <input
          type="range"
          min={0}
          max={100}
          value={sliderPos}
          aria-label="Before and after comparison slider"
          onChange={(e) => setSliderPos(Number(e.target.value))}
          style={{ flex: 1, accentColor: 'var(--primary-blue)', cursor: 'pointer' }}
        />
        <span style={{ fontSize: '0.8rem', color: 'var(--primary-blue)', fontWeight: 600, minWidth: 64, textAlign: 'right' }}>
          {afterLabel}
        </span>
      </div>
    </div>
  );
};
