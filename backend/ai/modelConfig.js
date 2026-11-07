const path = require('path');

const MODELS_DIR = path.join(__dirname, '../../models');

/**
 * NeuroClean AI Model Configuration Registry
 * 
 * Defines model locations, input dimensions, preprocessing parameters,
 * confidence thresholds, and modality-specific pipeline mappings.
 */
const modelConfig = {
  // Global AI Service Settings
  aiServiceUrl: process.env.AI_SERVICE_URL || 'http://localhost:8000',
  usePythonAIService: true,
  strictValidation: true,
  defaultConfidenceThreshold: 0.85,

  // Model Paths Directory
  modelsDirectory: MODELS_DIR,

  // Modality & Body-Part Specific Model Mapping Config
  modalities: {
    MRI: {
      imageValidator: {
        enabled: true,
        modelPath: path.join(MODELS_DIR, 'classification/mri_validator.onnx'),
        inputShape: [1, 1, 256, 256],
        normalization: 'min_max'
      },
      bodyPartClassifier: {
        enabled: true,
        modelPath: path.join(MODELS_DIR, 'body_part/mri_bodypart.onnx'),
        labels: ['Brain', 'Spine', 'Knee', 'Abdomen'],
        inputShape: [1, 1, 256, 256]
      },
      denoisingModel: {
        enabled: true,
        modelPath: path.join(MODELS_DIR, 'denoising/mri_denoiser.onnx'),
        inputShape: [1, 1, 256, 256]
      },
      tumourDetection: {
        Brain: {
          enabled: true,
          modelPath: path.join(MODELS_DIR, 'tumour_detection/brain_mri_tumour_detector.onnx'),
          inputShape: [1, 1, 256, 256],
          positiveLabel: 'Tumour Detected',
          negativeLabel: 'No Tumour Detected'
        },
        Spine: {
          enabled: true,
          modelPath: path.join(MODELS_DIR, 'tumour_detection/spine_mri_tumour_detector.onnx'),
          inputShape: [1, 1, 256, 256],
          positiveLabel: 'Tumour Detected',
          negativeLabel: 'No Tumour Detected'
        }
      },
      tumourSegmentation: {
        Brain: {
          enabled: true,
          modelPath: path.join(MODELS_DIR, 'tumour_segmentation/brain_mri_tumour_segmenter.onnx'),
          inputShape: [1, 1, 256, 256],
          threshold: 0.5,
          overlayColor: [239, 68, 68, 0.4] // Red RGBA overlay
        }
      }
    },
    'X-RAY': {
      imageValidator: {
        enabled: true,
        modelPath: path.join(MODELS_DIR, 'classification/xray_validator.onnx'),
        inputShape: [1, 1, 256, 256],
        normalization: 'min_max'
      },
      bodyPartClassifier: {
        enabled: true,
        modelPath: path.join(MODELS_DIR, 'body_part/xray_bodypart.onnx'),
        labels: ['Chest', 'Knee', 'Abdomen', 'Spine'],
        inputShape: [1, 1, 256, 256]
      },
      denoisingModel: {
        enabled: true,
        modelPath: path.join(MODELS_DIR, 'denoising/xray_denoiser.onnx'),
        inputShape: [1, 1, 256, 256]
      },
      tumourDetection: {
        Chest: {
          enabled: true,
          modelPath: path.join(MODELS_DIR, 'tumour_detection/chest_xray_lesion_detector.onnx'),
          inputShape: [1, 1, 256, 256],
          positiveLabel: 'Nodule/Tumour Detected',
          negativeLabel: 'No Tumour Detected'
        }
      },
      tumourSegmentation: {
        Chest: {
          enabled: true,
          modelPath: path.join(MODELS_DIR, 'tumour_segmentation/chest_xray_lesion_segmenter.onnx'),
          inputShape: [1, 1, 256, 256],
          threshold: 0.5,
          overlayColor: [239, 68, 68, 0.4]
        }
      }
    }
  }
};

module.exports = modelConfig;
