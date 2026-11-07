"""
NeuroClean Medical Image Preprocessing Pipeline

Documented Specifications:
- Input Image Format: PNG, JPEG, WEBP, BMP, DICOM
- Target Dimensions: Height=256, Width=256 (configurable per model)
- Channel Count: 1 Channel Grayscale (medical standard for MRI and Radiographs)
- Normalization Method: Min-Max Normalization -> Scaling pixel intensities to [0.0, 1.0]
- Tensor Shape Output: (1, 1, 256, 256) [Batch=1, Channel=1, Height=256, Width=256]
- Data Type: np.float32 / torch.float32
"""

import io
import numpy as np
from PIL import Image

def load_image_bytes(image_bytes: bytes) -> Image.Image:
  """Loads raw image bytes into a PIL Image object."""
  try:
    image = Image.open(io.BytesIO(image_bytes))
    return image
  except Exception as e:
    raise ValueError(f"Failed to decode medical image: {str(e)}")

def preprocess_medical_image(
    image_bytes: bytes,
    target_size=(256, 256),
    grayscale=True,
    normalize_min_max=True
) -> np.ndarray:
  """
  Converts input raw image bytes into a preprocessed 4D tensor numpy array.
  
  Parameters:
    - image_bytes: Raw binary image payload
    - target_size: Tuple (height, width) expected by ML model
    - grayscale: If True, converts 3-channel RGB to 1-channel luminance
    - normalize_min_max: If True, rescales pixel values [0, 255] -> [0.0, 1.0]
    
  Returns:
    - np.ndarray of shape (1, 1, H, W) with dtype np.float32
  """
  pil_image = load_image_bytes(image_bytes)

  # 1. Grayscale Conversion (Luminance L = 0.299R + 0.587G + 0.114B)
  if grayscale:
    pil_image = pil_image.convert("L")
  else:
    pil_image = pil_image.convert("RGB")

  # 2. Resizing with High Quality Bilinear Interpolation
  pil_image = pil_image.resize(target_size, Image.Resampling.BILINEAR)

  # 3. Convert to Numpy Array
  arr = np.array(pil_image, dtype=np.float32)

  # 4. Normalization
  if normalize_min_max:
    max_val = np.max(arr)
    min_val = np.min(arr)
    if max_val > min_val:
      arr = (arr - min_val) / (max_val - min_val)
    else:
      arr = arr / 255.0

  # 5. Reshape to 4D Tensor (Batch, Channel, Height, Width)
  if grayscale:
    tensor = np.expand_dims(arr, axis=(0, 1))  # Shape: (1, 1, H, W)
  else:
    arr = np.transpose(arr, (2, 0, 1))  # (H, W, C) -> (C, H, W)
    tensor = np.expand_dims(arr, axis=0)  # Shape: (1, 3, H, W)

  return tensor.astype(np.float32)
