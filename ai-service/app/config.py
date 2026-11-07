import os
from pathlib import Path

BASE_DIR = Path(__file__).resolve().parent.parent
MODELS_DIR = BASE_DIR.parent / "models"

HOST = os.getenv("AI_SERVICE_HOST", "0.0.0.0")
PORT = int(os.getenv("AI_SERVICE_PORT", 8000))

CLASSIFICATION_DIR = MODELS_DIR / "classification"
BODY_PART_DIR = MODELS_DIR / "body_part"
DENOISING_DIR = MODELS_DIR / "denoising"
TUMOUR_DETECTION_DIR = MODELS_DIR / "tumour_detection"
TUMOUR_SEGMENTATION_DIR = MODELS_DIR / "tumour_segmentation"

DEFAULT_IMAGE_SIZE = (256, 256)
NORMALIZE_RANGE = (0.0, 1.0)
CHANNELS = 1

TUMOUR_CONFIDENCE_THRESHOLD = 0.85
SEGMENTATION_MASK_THRESHOLD = 0.5
