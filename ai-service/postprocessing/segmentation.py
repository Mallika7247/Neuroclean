"""
NeuroClean Medical Image Postprocessing & Segmentation Overlay Module

Postprocessing Workflow:
1. Model Output Tensor (Probability Map / Sigmoid logits)
2. Binarization Thresholding (Default threshold = 0.5)
3. Contour Detection & Anomaly Localization (Bounding Box / Polygon)
4. High-contrast Semi-transparent Alpha Overlay on Original Scan
"""

import io
import base64
import numpy as np
from PIL import Image, ImageDraw

def postprocess_segmentation_mask(
    original_image_bytes: bytes,
    mask_tensor: np.ndarray,
    threshold: float = 0.5,
    overlay_color=(239, 68, 68, 100) # RGBA Semi-transparent red
) -> tuple[bool, str | null]:
  """
  Postprocesses a segmentation probability mask and overlays it on the original medical scan.
  
  Returns:
    - localizationAvailable (bool): True if an anomaly mask area > threshold was detected
    - highlightedImageBase64 (str | None): Base64 encoded JPEG/PNG overlay image, or None if no localization
  """
  if mask_tensor is None:
    return False, None

  # Squeeze tensor to 2D numpy array (H, W)
  mask_2d = np.squeeze(mask_tensor)

  # Apply probability threshold binarization
  binary_mask = (mask_2d >= threshold).astype(np.uint8)

  # Check if any significant positive mask region exists
  pixel_count = np.sum(binary_mask)
  if pixel_count < 10:  # Noise threshold cutoff
    return False, None

  try:
    # Load original image
    orig_pil = Image.open(io.BytesIO(original_image_bytes)).convert("RGBA")
    w, h = orig_pil.size

    # Resize binary mask to match original image dimensions
    mask_pil = Image.fromarray((binary_mask * 255).astype(np.uint8), mode="L")
    mask_pil = mask_pil.resize((w, h), Image.Resampling.NEAREST)

    # Create semi-transparent overlay layer
    overlay = Image.new("RGBA", (w, h), (0, 0, 0, 0))
    overlay_draw = ImageDraw.Draw(overlay)

    # Colorize positive mask pixels
    colored_mask = Image.new("RGBA", (w, h), overlay_color)
    overlay = Image.composite(colored_mask, overlay, mask_pil)

    # Blend overlay with original image
    result_image = Image.alpha_composite(orig_pil, overlay).convert("RGB")

    # Encode result to Base64 data URL string
    buffered = io.BytesIO()
    result_image.save(buffered, format="JPEG", quality=92)
    img_str = base64.b64encode(buffered.getvalue()).decode("utf-8")

    return True, f"data:image/jpeg;base64,{img_str}"
  except Exception as e:
    print(f"[Postprocessing Error]: {str(e)}")
    return False, None
