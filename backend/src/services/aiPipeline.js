const fs = require('fs');
const path = require('path');
const http = require('http');

class AIServicePipeline {
  constructor() {
    this.aiServiceHost = process.env.AI_SERVICE_HOST || '127.0.0.1';
    this.aiServicePort = parseInt(process.env.AI_SERVICE_PORT || '8000', 10);
    this.safetyNotice = "AI-assisted screening result. This result is intended for medical image support and should be reviewed by a qualified healthcare professional.";
  }

  async processMedicalScan(imagePath, userMetadata = {}) {
    return new Promise((resolve) => {
      if (!fs.existsSync(imagePath)) {
        return resolve({
          scanType: userMetadata.scanType || 'MRI',
          bodyPart: 'Unknown',
          isValidMedicalScan: false,
          processingStatus: 'FAILED',
          statusMessage: 'Image file error: Target image not found on disk.'
        });
      }

      const boundary = '----WebKitFormBoundary' + Math.random().toString(36).substring(2);
      const fileBuffer = fs.readFileSync(imagePath);
      const fileName = path.basename(imagePath);

      const bodyParts = [];
      if (userMetadata.scanType) {
        bodyParts.push(Buffer.from(`--${boundary}\r\nContent-Disposition: form-data; name="scanType"\r\n\r\n${userMetadata.scanType}\r\n`));
      }
      if (userMetadata.bodyPart) {
        bodyParts.push(Buffer.from(`--${boundary}\r\nContent-Disposition: form-data; name="bodyPart"\r\n\r\n${userMetadata.bodyPart}\r\n`));
      }
      bodyParts.push(Buffer.from(`--${boundary}\r\nContent-Disposition: form-data; name="image"; filename="${fileName}"\r\nContent-Type: image/jpeg\r\n\r\n`));
      bodyParts.push(fileBuffer);
      bodyParts.push(Buffer.from(`\r\n--${boundary}--\r\n`));

      const payload = Buffer.concat(bodyParts);

      const options = {
        hostname: this.aiServiceHost,
        port: this.aiServicePort,
        path: '/predict',
        method: 'POST',
        headers: {
          'Content-Type': `multipart/form-data; boundary=${boundary}`,
          'Content-Length': payload.length
        },
        timeout: 45000
      };

      const req = http.request(options, (res) => {
        let data = '';
        res.on('data', chunk => { data += chunk; });
        res.on('end', () => {
          try {
            if (res.statusCode === 200) {
              const aiRes = JSON.parse(data);
              resolve({
                isValidMedicalScan: aiRes.isValidMedicalScan !== false,
                processingStatus: aiRes.processingStatus || 'COMPLETED',
                statusMessage: aiRes.statusMessage || this.safetyNotice,
                validationReason: aiRes.validationReason || null,
                bodyPart: aiRes.bodyPart || 'Unknown',
                bodyPartConfidence: aiRes.bodyPartConfidence ?? 0.0,
                scanType: aiRes.scanType || 'MRI',
                diseaseName: aiRes.diseaseName || 'Analysis Complete',
                targetClass: aiRes.targetClass || 'Analysis Complete',
                confidence: aiRes.confidence ?? 0.0,
                classProbabilities: aiRes.classProbabilities || null,
                severity: aiRes.severity || 'Low',
                affectedRegion: aiRes.affectedRegion || 'N/A',
                localizationAvailable: Boolean(aiRes.localizationAvailable),
                localizationStatus: aiRes.localizationStatus || 'NOT_APPLICABLE',
                localizationMethod: aiRes.localizationMethod || 'NONE',
                localizationWarning: aiRes.localizationWarning || null,
                heatmapImage: aiRes.heatmapImage || null,
                highlightedImage: aiRes.highlightedImage || aiRes.overlayImage || null,
                overlayImage: aiRes.overlayImage || null,
                denoisedImage: aiRes.denoisedImage || null,
                denoisingStatus: aiRes.denoisingStatus || (aiRes.denoisedImage ? 'COMPLETED' : 'FAILED'),
                denoisingError: aiRes.denoisingError || null,
                denoisingTimeMs: aiRes.denoisingTimeMs ?? null,
                processingTimeMs: aiRes.processingTimeMs ?? null,
                psnr: aiRes.psnr ?? null,
                ssim: aiRes.ssim ?? null,
                noiseLevel: aiRes.noiseLevel || null,
                inputNoiseSigma: aiRes.inputNoiseSigma ?? null,
                outputNoiseSigma: aiRes.outputNoiseSigma ?? null,
                noiseReductionPercent: aiRes.noiseReductionPercent ?? null,
                edgePreservationRatio: aiRes.edgePreservationRatio ?? null
              });
            } else {
              resolve(this.getFallbackResponse(userMetadata, `AI service returned status code ${res.statusCode}`));
            }
          } catch (e) {
            resolve(this.getFallbackResponse(userMetadata, 'JSON parse error from AI service'));
          }
        });
      });

      req.on('error', (err) => {
        resolve(this.getFallbackResponse(userMetadata, `Python AI Service offline (${err.message})`));
      });

      req.on('timeout', () => {
        req.destroy();
        resolve(this.getFallbackResponse(userMetadata, 'AI service query timed out.'));
      });

      req.write(payload);
      req.end();
    });
  }

  getFallbackResponse(userMetadata, reason) {
    return {
      isValidMedicalScan: false,
      scanType: userMetadata.scanType || 'MRI',
      bodyPart: 'Unknown',
      diseaseName: 'AI Diagnostic Unavailable',
      confidence: 0.0,
      processingStatus: 'FAILED',
      statusMessage: `AI Service Error: ${reason}. Please ensure the Python AI microservice is running.`
    };
  }
}

module.exports = new AIServicePipeline();
