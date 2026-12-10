const fs = require('fs');
const path = require('path');
const { getUserScanDir } = require('../storage/storage');

function generateScanReportHTML(scan, user) {
  const dateStr = scan.createdAt ? new Date(scan.createdAt).toLocaleString() : new Date().toLocaleString();
  const tumourStatusDisplay = scan.diseaseName || scan.tumourStatus || 'Completed';
  const statusClass = (tumourStatusDisplay || '').toLowerCase().includes('no ') || (tumourStatusDisplay || '').toLowerCase().includes('normal') ? 'success' : 'danger';

  return `
<!DOCTYPE html>
<html lang="en">
<head>
  <meta charset="UTF-8">
  <title>NeuroClean Diagnostic Report - ${scan.id}</title>
  <style>
    body { font-family: 'Segoe UI', Arial, sans-serif; margin: 0; padding: 40px; color: #0f172a; background: #fff; }
    .header { border-bottom: 2px solid #0284c7; padding-bottom: 20px; margin-bottom: 30px; display: flex; justify-content: space-between; align-items: center; }
    .logo { font-size: 24px; font-weight: bold; color: #0284c7; }
    .meta-table { width: 100%; border-collapse: collapse; margin-bottom: 30px; }
    .meta-table td { padding: 10px; border-bottom: 1px solid #e2e8f0; }
    .badge { display: inline-block; padding: 6px 12px; border-radius: 4px; font-weight: bold; font-size: 13px; }
    .badge-success { background: #dcfce7; color: #15803d; }
    .badge-danger { background: #fee2e2; color: #b91c1c; }
    .footer { margin-top: 50px; font-size: 11px; color: #64748b; border-top: 1px solid #e2e8f0; padding-top: 20px; }
  </style>
</head>
<body>
  <div class="header">
    <div class="logo">NEUROCLEAN DIAGNOSTICS</div>
    <div>Report ID: ${scan.id}</div>
  </div>

  <h2>AI-Assisted Clinical Screening Summary</h2>

  <table class="meta-table">
    <tr><td><strong>Account:</strong> ${user.name} (${user.email})</td><td><strong>Scan Modality:</strong> ${scan.scanType}</td></tr>
    <tr><td><strong>Body Region:</strong> ${scan.detectedBodyPart || scan.bodyPart || 'Brain'}</td><td><strong>Capture Date:</strong> ${dateStr}</td></tr>
    <tr><td><strong>AI Classification:</strong> <span class="badge badge-${statusClass}">${tumourStatusDisplay} (${scan.confidence ?? 0}%)</span></td><td><strong>Severity:</strong> ${scan.severity || 'Low'}</td></tr>
    <tr><td><strong>Denoising Status:</strong> ${scan.denoisingStatus || 'COMPLETED'}</td><td><strong>Quality Metrics:</strong> PSNR: ${scan.psnr ?? 'N/A'} dB | SSIM: ${scan.ssim ?? 'N/A'}</td></tr>
    <tr><td><strong>Processing Time:</strong> ${scan.processingTimeMs ? scan.processingTimeMs + ' ms' : 'N/A'}</td><td><strong>Grad-CAM Status:</strong> ${scan.localizationStatus || 'NOT_APPLICABLE'}</td></tr>
  </table>

  <h3>Clinical Safety Notes & Disclosures</h3>
  <p>${scan.notes || 'AI-assisted screening result. Intended for medical image support and requires review by a qualified healthcare professional.'}</p>

  <div class="footer">
    <p><strong>Medical Safety Notice:</strong> NeuroClean AI provides AI-assisted analysis for medical image support and educational screening only. It is NOT a confirmed medical diagnosis. All outputs must be reviewed by a licensed medical practitioner.</p>
  </div>
</body>
</html>
  `;
}

function saveScanReport(scan, user) {
  const htmlContent = generateScanReportHTML(scan, user);
  const userScanDir = getUserScanDir(user.id, scan.id);
  const reportPath = path.join(userScanDir, 'report.html');
  fs.writeFileSync(reportPath, htmlContent, 'utf8');
  return reportPath;
}

module.exports = {
  generateScanReportHTML,
  saveScanReport
};
