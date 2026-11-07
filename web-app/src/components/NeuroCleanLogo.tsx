import React from 'react';

interface LogoProps {
  size?: number;
  showText?: boolean;
  textColor?: string;
  subtitle?: string;
}

export const NeuroCleanLogo: React.FC<LogoProps> = ({
  size = 40,
  showText = true,
  textColor = 'var(--primary-blue)',
  subtitle
}) => {
  return (
    <div style={{ display: 'inline-flex', alignItems: 'center', gap: size * 0.3 }}>
      <svg
        width={size}
        height={size}
        viewBox="0 0 48 48"
        fill="none"
        xmlns="http://www.w3.org/2000/svg"
      >
        {/* Medical Shield Outline */}
        <path
          d="M24 44C24 44 40 36 40 22V10L24 4L8 10V22C8 36 24 44 24 44Z"
          fill="#E0F2FE"
          stroke="#0284C7"
          strokeWidth="3.5"
          strokeLinejoin="round"
        />
        {/* Pulse / AI Wave Line */}
        <path
          d="M16 24H20L22.5 17L25.5 31L28 24H32"
          stroke="#0284C7"
          strokeWidth="3.5"
          strokeLinecap="round"
          strokeLinejoin="round"
        />
        {/* Subtle Accent Cross Spark */}
        <circle cx="24" cy="11" r="2" fill="#0284C7" />
      </svg>

      {showText && (
        <div style={{ display: 'flex', flexDirection: 'column' }}>
          <span
            style={{
              fontSize: size * 0.55,
              fontWeight: 700,
              color: textColor,
              letterSpacing: '-0.02em',
              lineHeight: 1.1
            }}
          >
            NEUROCLEAN
          </span>
          {subtitle && (
            <span
              style={{
                fontSize: Math.max(12, size * 0.3),
                fontWeight: 500,
                color: 'var(--text-muted)',
                letterSpacing: '0.01em',
                marginTop: 2
              }}
            >
              {subtitle}
            </span>
          )}
        </div>
      )}
    </div>
  );
};
