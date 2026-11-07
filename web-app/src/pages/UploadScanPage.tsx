import React, { useState } from 'react';
import { UploadCloud, FileCheck, AlertCircle, ArrowRight } from 'lucide-react';
import { ScanRecord, ScanType } from '../types';
import { uploadScanFile } from '../services/api';

interface UploadScanPageProps {
  onScanComplete: (scan: ScanRecord) => void;
}

export const UploadScanPage: React.FC<UploadScanPageProps> = ({ onScanComplete }) => {
  const [selectedFile, setSelectedFile] = useState<File | null>(null);
  const [fileName, setFileName] = useState<string | null>(null);
  const [fileSize, setFileSize] = useState<string | null>(null);
  const [previewUrl, setPreviewUrl] = useState<string | null>(null);
  const [scanType, setScanType] = useState<ScanType>('MRI');
  const [isAnalyzing, setIsAnalyzing] = useState(false);
  const [processingStatus, setProcessingStatus] = useState<string | null>(null);
  const [errorMsg, setErrorMsg] = useState<string | null>(null);

  const handleFileChange = (e: React.ChangeEvent<HTMLInputElement>) => {
    if (e.target.files && e.target.files[0]) {
      const file = e.target.files[0];
      setErrorMsg(null);

      const allowedTypes = ['image/jpeg', 'image/png', 'image/webp', 'image/bmp'];
      const isAllowedExt = file.name.match(/\.(jpg|jpeg|png|webp|bmp|dcm|dicom)$/i);

      if (!allowedTypes.includes(file.type) && !isAllowedExt) {
        setErrorMsg('Invalid medical image file format. Supported formats: DICOM, JPEG, PNG, WEBP, BMP.');
        return;
      }

      setSelectedFile(file);
      setFileName(file.name);
      setFileSize((file.size / (1024 * 1024)).toFixed(2) + ' MB');

      const reader = new FileReader();
      reader.onload = () => {
        setPreviewUrl(reader.result as string);
      };
      reader.readAsDataURL(file);
    }
  };

  const handleAnalyze = async () => {
    if (!selectedFile) {
      setErrorMsg('Please select a valid medical scan file first.');
      return;
    }

    setIsAnalyzing(true);
    setErrorMsg(null);
    setProcessingStatus('Uploading scan & initiating neural pipeline...');

    try {
      setProcessingStatus('Running AI anatomical detection & classification...');
      // Note: We do not force/default body part; the neural model will detect it from the image!
      const result = await uploadScanFile(selectedFile, scanType, '');
      setIsAnalyzing(false);
      setProcessingStatus(null);
      onScanComplete(result);
    } catch (err: any) {
      setIsAnalyzing(false);
      setProcessingStatus(null);
      setErrorMsg(err.message || 'Scan processing failed. Please ensure the image is a valid MRI or X-Ray scan.');
    }
  };

  return (
    <div style={{ maxWidth: 800, margin: '0 auto', display: 'flex', flexDirection: 'column', gap: 28 }}>
      <div>
        <h1 style={{ fontSize: '1.75rem', fontWeight: 700, color: 'var(--text-dark)' }}>
          Upload Medical Scan
        </h1>
        <p style={{ fontSize: '0.95rem', color: 'var(--text-muted)', marginTop: 4 }}>
          Upload an MRI or X-Ray image for neural body-part identification, autoencoder denoising, and disease classification.
        </p>
      </div>

      {errorMsg && (
        <div
          style={{
            padding: '14px 18px',
            backgroundColor: 'var(--status-danger-bg)',
            color: 'var(--status-danger-text)',
            borderRadius: 'var(--radius-md)',
            border: '1px solid var(--status-danger-border)',
            display: 'flex',
            alignItems: 'center',
            gap: 12
          }}
        >
          <AlertCircle size={20} style={{ flexShrink: 0 }} />
          <span style={{ fontSize: '0.92rem', fontWeight: 500 }}>{errorMsg}</span>
        </div>
      )}

      <div className="card">
        {/* UPLOAD AREA */}
        <div
          style={{
            border: '2px dashed var(--primary-border)',
            backgroundColor: 'var(--primary-light)',
            borderRadius: 'var(--radius-lg)',
            padding: '44px 24px',
            textAlign: 'center',
            cursor: 'pointer',
            transition: 'all 0.15s ease'
          }}
          onClick={() => document.getElementById('file-upload-input')?.click()}
        >
          <input
            id="file-upload-input"
            type="file"
            accept="image/*,.dcm,.dicom"
            style={{ display: 'none' }}
            onChange={handleFileChange}
          />
          <div
            style={{
              width: 64,
              height: 64,
              borderRadius: '50%',
              backgroundColor: '#FFFFFF',
              color: 'var(--primary-blue)',
              display: 'flex',
              alignItems: 'center',
              justifyContent: 'center',
              margin: '0 auto 16px auto',
              boxShadow: 'var(--shadow-sm)'
            }}
          >
            <UploadCloud size={32} />
          </div>
          <h3 style={{ fontSize: '1.15rem', fontWeight: 600, color: 'var(--text-dark)', marginBottom: 6 }}>
            {previewUrl ? 'Change Selected Scan' : 'Select MRI or X-Ray Scan Image'}
          </h3>
          <p style={{ fontSize: '0.875rem', color: 'var(--text-muted)', marginBottom: 16 }}>
            Supports high-resolution PNG, JPEG, WEBP, BMP, or DICOM scans
          </p>
          <button type="button" className="btn-secondary" style={{ pointerEvents: 'none' }}>
            Choose File from Computer
          </button>
        </div>

        {/* IMAGE PREVIEW & METADATA */}
        {previewUrl && (
          <div
            style={{
              marginTop: 24,
              padding: 20,
              borderRadius: 'var(--radius-md)',
              backgroundColor: 'var(--bg-main)',
              border: '1px solid var(--border-light)',
              display: 'flex',
              gap: 20,
              alignItems: 'center',
              flexWrap: 'wrap'
            }}
          >
            <div
              style={{
                width: 120,
                height: 120,
                borderRadius: 'var(--radius-md)',
                overflow: 'hidden',
                backgroundColor: '#000',
                border: '1px solid var(--border-light)',
                flexShrink: 0
              }}
            >
              <img
                src={previewUrl}
                alt="Selected preview"
                style={{ width: '100%', height: '100%', objectFit: 'contain' }}
              />
            </div>

            <div style={{ flex: 1 }}>
              <div style={{ display: 'flex', alignItems: 'center', gap: 8, color: 'var(--status-success-text)' }}>
                <FileCheck size={18} />
                <span style={{ fontWeight: 600, fontSize: '0.95rem' }}>Image Ready for Processing</span>
              </div>
              <p style={{ fontSize: '0.9rem', fontWeight: 500, color: 'var(--text-dark)', marginTop: 4 }}>
                {fileName}
              </p>
              <p style={{ fontSize: '0.8rem', color: 'var(--text-muted)', marginTop: 2 }}>
                File Size: {fileSize}
              </p>
            </div>
          </div>
        )}

        {/* SCAN MODALITY & AUTO-DETECTION NOTICE */}
        <div
          style={{
            display: 'grid',
            gridTemplateColumns: 'repeat(auto-fit, minmax(260px, 1fr))',
            gap: 20,
            marginTop: 28
          }}
        >
          <div className="form-group">
            <label className="form-label">Expected Scan Modality</label>
            <select
              className="form-input"
              value={scanType}
              onChange={e => setScanType(e.target.value as ScanType)}
            >
              <option value="MRI">MRI (Magnetic Resonance Imaging)</option>
              <option value="X-Ray">X-Ray (Radiograph)</option>
            </select>
          </div>

          <div className="form-group">
            <label className="form-label">Anatomical Region</label>
            <div
              style={{
                padding: '10px 14px',
                borderRadius: 'var(--radius-md)',
                backgroundColor: 'var(--bg-main)',
                border: '1px solid var(--border-light)',
                fontSize: '0.9rem',
                color: 'var(--primary-blue)',
                fontWeight: 600,
                display: 'flex',
                alignItems: 'center',
                height: 42,
                boxSizing: 'border-box'
              }}
            >
              ⚡ Automatic AI Body-Part Detection
            </div>
          </div>
        </div>

        {/* SUBMIT BUTTON */}
        <div style={{ marginTop: 20 }}>
          <button
            onClick={handleAnalyze}
            disabled={!selectedFile || isAnalyzing}
            className="btn-primary"
            style={{
              padding: '14px 28px',
              fontSize: '1rem',
              width: '100%',
              opacity: (!selectedFile || isAnalyzing) ? 0.6 : 1
            }}
          >
            {isAnalyzing ? (
              processingStatus || 'Processing Scan...'
            ) : (
              <>
                Upload & Analyze Scan
                <ArrowRight size={18} />
              </>
            )}
          </button>
        </div>
      </div>
    </div>
  );
};
