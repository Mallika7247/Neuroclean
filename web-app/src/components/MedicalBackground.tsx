import React from 'react';

/**
 * Lightweight, low-opacity animated medical & MRI-inspired background layer.
 * Uses GPU-composited CSS transforms and respects prefers-reduced-motion.
 */
export const MedicalBackground: React.FC = () => {
  return (
    <div className="medical-bg-layer" aria-hidden="true">
      {/* Soft clinical ambient gradient glows */}
      <div className="medical-glow medical-glow-blue" />
      <div className="medical-glow medical-glow-teal" />
      <div className="medical-glow medical-glow-cyan" />

      {/* Precision radiology grid overlay */}
      <div className="medical-dot-grid" />

      {/* Slow AI scanning sweep beam */}
      <div className="medical-scan-beam" />

      {/* Rotating concentric MRI calibration rings + subtle axial brain silhouette */}
      <div className="medical-mri-rig medical-mri-rig-right">
        <svg viewBox="0 0 360 360" fill="none" className="medical-mri-svg">
          <circle cx="180" cy="180" r="165" stroke="currentColor" strokeWidth="1" strokeDasharray="8 10" opacity="0.55" />
          <circle cx="180" cy="180" r="132" stroke="currentColor" strokeWidth="1.2" strokeDasharray="24 14" opacity="0.45" />
          <circle cx="180" cy="180" r="96" stroke="#0D9488" strokeWidth="1" strokeDasharray="4 8" opacity="0.45" />
          {/* Subtle axial brain hemisphere contour */}
          <path
            d="M180 96C146 96 121 124 119 162C117 188 124 216 142 238C154 252 169 260 177 260V100M180 96C214 96 239 124 241 162C243 188 236 216 218 238C206 252 191 260 183 260V100"
            stroke="currentColor"
            strokeWidth="1.4"
            strokeLinecap="round"
            opacity="0.5"
          />
          <path
            d="M150 144C160 138 168 148 165 162C162 174 148 179 144 191M210 144C200 138 192 148 195 162C198 174 212 179 216 191"
            stroke="#06B6D4"
            strokeWidth="1.2"
            strokeLinecap="round"
            opacity="0.45"
          />
          <line x1="180" y1="6" x2="180" y2="354" stroke="currentColor" strokeWidth="0.75" strokeDasharray="3 7" opacity="0.3" />
          <line x1="6" y1="180" x2="354" y2="180" stroke="currentColor" strokeWidth="0.75" strokeDasharray="3 7" opacity="0.3" />
        </svg>
      </div>

      {/* Secondary radiology reticle bottom-left */}
      <div className="medical-mri-rig medical-mri-rig-left">
        <svg viewBox="0 0 240 240" fill="none" className="medical-mri-svg-slow">
          <circle cx="120" cy="120" r="108" stroke="#0D9488" strokeWidth="1" strokeDasharray="14 10" opacity="0.45" />
          <circle cx="120" cy="120" r="74" stroke="currentColor" strokeWidth="1" strokeDasharray="4 6" opacity="0.4" />
          <circle cx="120" cy="120" r="36" stroke="#06B6D4" strokeWidth="1" opacity="0.35" />
        </svg>
      </div>

      {/* Soft glowing clinical particles */}
      <span className="medical-particle p1" />
      <span className="medical-particle p2" />
      <span className="medical-particle p3" />
      <span className="medical-particle p4" />
      <span className="medical-particle p5" />
    </div>
  );
};
