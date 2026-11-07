const fs = require('fs');
const path = require('path');
const { getFilePath } = require('./storage');

function generateScanReportHTML(scan, user) {
  const isDetected = scan.tumourStatus === 'TUMOUR_DETECTED' || scan.tumourStatus === 'Tumour Detected';
  const statusColor = isDetected ? '#991B1B' : '#166534';
  const statusBg = isDetected ? '#FEF2F2' : '#F0FDF4';

  const html = `<!DOCTYPE html>
<html lang="en">
<head>
  <meta charset="UTF-8">
  <title>NeuroClean Clinical Report - ${scan.id}</title>
  <style>
    body { font-family: 'Inter', system-ui, -apple-system, sans-serif; background: #FFFFFF; color: #0F172A; margin: 0; padding: 40px; }
    .header { display: flex; justify-content: space-between; align-items: center; border-bottom: 2px solid #0284C7; padding-bottom: 20px; margin-bottom: 30px; }
    .brand { color: #0284C7; font-size: 24px; font-weight: bold; letter-spacing: 1px; }
    .subtitle { color: #64748B; font-size: 13px; margin-top: 4px; }
    .meta-box { background: #F8FAFC; border: 1px solid #E2E8F0; border-radius: 8px; padding: 20px; display: grid; grid-template-columns: repeat(2, 1fr); gap: 16px; margin-bottom: 30px; }
    .meta-item label { display: block; font-size: 12px; color: #64748B; font-weight: 500; }
    .meta-item value { font-size: 16px; font-weight: 600; color: #0F172A; }
    .badge { display: inline-block; padding: 4px 12px; border-radius: 999px; font-weight: 600; font-size: 13px; }
    .section-title { font-size: 16px; font-weight: 600; color: #0F172A; margin-bottom: 16px; }
    .images-grid { display: grid; grid-template-columns: repeat(auto-fit, minmax(220px, 1fr)); gap: 20px; margin-bottom: 30px; }
    .image-card { border: 1px solid #E2E8F0; border-radius: 8px; overflow: hidden; background: #000; }
    .image-card img { width: 100%; height: 200px; object-fit: contain; display: block; }
    .image-card p { background: #F8FAFC; margin: 0; padding: 8px 12px; font-size: 12px; font-weight: 600; color: #334155; border-top: 1px solid #E2E8F0; }
    .disclaimer { background: #FFFBEB; border: 1px solid #FDE68A; color: #92400E; padding: 16px; border-radius: 8px; font-size: 13px; line-height: 1.5; margin-top: 40px; }
  </style>
</head>
<body>
  <div class="header">
    <div>
      <div class="brand">NEUROCLEAN</div>
      <div class="subtitle">AI Medical Image Support Platform</div>
    </div>
    <div style="text-align: right; font-size: 13px; color: #64748B;">
      <div><strong>Report ID:</strong> ${scan.id}</div>
      <div><strong>Date:</strong> ${new Date(scan.createdAt).toLocaleString()}</div>
      <div><strong>Practitioner:</strong> ${user ? user.name : 'Clinical Specialist'}</div>
    </div>
  </div>

  <div class="section-title">Scan & Patient Information</div>
  <div class="meta-box">
    <div class="meta-item">
      <label>Scan Type</label>
      <value>${scan.scanType}</value>
    </div>
    <div class="meta-item">
      <label>Anatomical Region</label>
      <value>${scan.detectedBodyPart || scan.bodyPart || 'Unspecified'}</value>
    </div>
    <div class="meta-item">
      <label>Date Captured</label>
      <value>${new Date(scan.createdAt).toLocaleDateString()}</value>
    </div>
    <div class="meta-item">
      <label>Unique Scan ID</label>
      <value>${scan.id}</value>
    </div>
  </div>

  <div class="section-title">AI Diagnostic Analysis</div>
  <div class="meta-box">
    <div class="meta-item">
      <label>Denoising Status</label>
      <value>${scan.processingStatus === 'COMPLETED' ? 'Denoising Complete' : 'Filter Pending / Raw'}</value>
    </div>
    <div class="meta-item">
      <label>Tumour Diagnostic Status</label>
      <value>
        <span class="badge" style="background: ${statusBg}; color: ${statusColor};">
          ${scan.tumourStatus}
        </span>
      </value>
    </div>
    <div class="meta-item">
      <label>AI Model Confidence</label>
      <value>${scan.tumourConfidence ? scan.tumourConfidence + '%' : 'N/A (Pending ML Model)'}</value>
    </div>
    <div class="meta-item">
      <label>Processing Status</label>
      <value>${scan.processingStatus}</value>
    </div>
  </div>

  <div class="section-title">Imaging Captures</div>
  <div class="images-grid">
    <div class="image-card">
      <img src="/api/scans/${scan.id}/file/original" alt="Original Image">
      <p>Original Scan Capture</p>
    </div>
    ${scan.denoisedImageUrl ? `
    <div class="image-card">
      <img src="/api/scans/${scan.id}/file/denoised" alt="Denoised Image">
      <p>Denoised Filter Output</p>
    </div>` : ''}
    ${scan.highlightedImageUrl ? `
    <div class="image-card">
      <img src="/api/scans/${scan.id}/file/highlighted" alt="Highlighted Region">
      <p>Tumour Region Highlight Overlay</p>
    </div>` : ''}
  </div>

  <div class="disclaimer">
    <strong>CLINICAL NOTICE:</strong> AI-generated result for medical image support. This application does not replace professional medical diagnosis. All findings must be evaluated by a certified radiologist or licensed physician.
  </div>
</body>
</html>`;

  return html;
}

function saveScanReport(scan, user) {
  const html = generateScanReportHTML(scan, user);
  const filePath = getFilePath(scan.userId, scan.id, 'report.html');
  fs.writeFileSync(filePath, html, 'utf8');
  return filePath;
}

module.exports = {
  generateScanReportHTML,
  saveScanReport
};
