import React from 'react';

interface ProcessingProps {
  statusText?: string;
}

export const Processing: React.FC<ProcessingProps> = ({
  statusText = "Executing AI neural denoising filter..."
}) => {
  return (
    <div className="processing-container">
      <div className="processing-card">
        <div className="spinner-large"></div>
        <h2>AI Scan Processing in Progress</h2>
        <p className="processing-step">{statusText}</p>
        <div className="progress-bar-container">
          <div className="progress-bar-fill"></div>
        </div>
        <p className="processing-notice">
          Analyzing spatial frequency & running segmentation pipelines. Please wait...
        </p>
      </div>
    </div>
  );
};
