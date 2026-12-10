const fs = require('fs');
const path = require('path');
const http = require('http');
const modelConfig = require('../ai/modelConfig');

/**
 * NeuroClean AI Service Pipeline Connection Module
 * 
 * Bridges Node.js backend to Python AI Microservice (FastAPI on port 8000).
 * Enforces medical safety disclosures and fallback handling.
 */
class AIServicePipeline {
  constructor() {
    this.aiServiceUrl = modelConfig.aiServiceUrl;
    this.safetyNotice = "AI-assisted screening result. This result is intended for medical image support and should be reviewed by a qualified healthcare professional.";
  }

  /**
   * Process a medical image scan through the Python AI Service.
   */
  async processMedicalScan(imagePath, userMetadata = {}) {
    return new Promise((resolve) => {
      if (!fs.existsSync(imagePath)) {
        return resolve({
          scanType: userMetadata.scanType || 'MRI',
          bodyPart: userMetadata.bodyPart || 'Unspecified',
          denoisedImagePath: null,
          tumourDetected: null,
          tumourConfidence: null,
          highlightedImagePath: null,
          processingStatus: 'FAILED',
          statusMessage: `Image file error: Target image not found on disk.`
        });
      }

      const boundary = '----WebKitFormBoundary' + Math.random().toString(36).substring(2);
      const fileBuffer = fs.readFileSync(imagePath);
      const fileName = path.basename(imagePath);

      let bodyParts = [];

      // Field: scanType
      bodyParts.push(Buffer.from(`--${boundary}\r\nContent-Disposition: form-data; name="scanType"\r\n\r\n${userMetadata.scanType || 'MRI'}\r\n`));
      // Field: bodyPart
      bodyParts.push(Buffer.from(`--${boundary}\r\nContent-Disposition: form-data; name="bodyPart"\r\n\r\n${userMetadata.bodyPart || 'Brain'}\r\n`));
      // Field: image file
      bodyParts.push(Buffer.from(`--${boundary}\r\nContent-Disposition: form-data; name="image"; filename="${fileName}"\r\nContent-Type: image/jpeg\r\n\r\n`));
      bodyParts.push(fileBuffer);
      bodyParts.push(Buffer.from(`\r\n--${boundary}--\r\n`));

      const payload = Buffer.concat(bodyParts);

      const options = {
        hostname: 'localhost',
        port: 8000,
        path: '/predict',
        method: 'POST',
        headers: {
          'Content-Type': `multipart/form-data; boundary=${boundary}`,
          'Content-Length': payload.length
        },
        timeout: 10000
      };

      const req = http.request(options, (res) => {
        let data = '';
        res.on('data', chunk => data += chunk);
        res.on('end', () => {
          try {
            if (res.statusCode === 200) {
              const aiRes = JSON.parse(data);
              resolve({
                scanType: aiRes.scanType || userMetadata.scanType,
                bodyPart: aiRes.bodyPart || userMetadata.bodyPart,
                denoisedImagePath: aiRes.denoisedImage || null,
                denoisedImage: aiRes.denoisedImage || null,
                psnr: aiRes.psnr || null,
                ssim: aiRes.ssim || null,
                tumourDetected: aiRes.tumourStatus === 'Tumour Detected',
                tumourStatus: aiRes.tumourStatus,
                tumourConfidence: aiRes.tumourConfidence,
                highlightedImagePath: aiRes.highlightedImage || null,
                processingStatus: aiRes.processingStatus || 'COMPLETED',
                statusMessage: `${aiRes.statusMessage || ''} ${this.safetyNotice}`.trim()
              });
            } else {
              resolve(this.getFallbackResponse(userMetadata, `AI service returned status code ${res.statusCode}`));
            }
          } catch (e) {
            resolve(this.getFallbackResponse(userMetadata, `JSON parse error from AI service`));
          }
        });
      });

      req.on('error', (err) => {
        // Safe fallback if Python AI service is offline
        resolve(this.getFallbackResponse(userMetadata, `Python AI Service offline (${err.message}).`));
      });

      req.on('timeout', () => {
        req.destroy();
        resolve(this.getFallbackResponse(userMetadata, `AI service query timed out.`));
      });

      req.write(payload);
      req.end();
    });
  }

  getFallbackResponse(userMetadata, reason) {
    return {
      scanType: userMetadata.scanType || 'MRI',
      bodyPart: userMetadata.bodyPart || 'Unspecified',
      denoisedImagePath: null,
      tumourDetected: null,
      tumourStatus: 'AI Model Pending Integration',
      tumourConfidence: null,
      highlightedImagePath: null,
      processingStatus: 'AI_NOT_IMPLEMENTED',
      statusMessage: `AI Layer Info: ${reason} Raw scan stored safely. ${this.safetyNotice}`
    };
  }
}

module.exports = new AIServicePipeline();
