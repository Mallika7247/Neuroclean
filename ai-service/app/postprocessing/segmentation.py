import io
import base64
import numpy as np
from PIL import Image, ImageDraw
from typing import Tuple, Optional

def postprocess_segmentation_mask(
    original_image_bytes: bytes,
    mask_tensor: np.ndarray,
    threshold: float = 0.5,
    overlay_color=(239, 68, 68, 100)
) -> Tuple[bool, Optional[str]]:
    if mask_tensor is None:
        return False, None

    mask_2d = np.squeeze(mask_tensor)
    binary_mask = (mask_2d >= threshold).astype(np.uint8)

    pixel_count = np.sum(binary_mask)
    if pixel_count < 10:
        return False, None

    try:
        orig_pil = Image.open(io.BytesIO(original_image_bytes)).convert("RGBA")
        w, h = orig_pil.size

        mask_pil = Image.fromarray((binary_mask * 255).astype(np.uint8), mode="L")
        mask_pil = mask_pil.resize((w, h), Image.Resampling.NEAREST)

        overlay = Image.new("RGBA", (w, h), (0, 0, 0, 0))
        colored_mask = Image.new("RGBA", (w, h), overlay_color)
        overlay = Image.composite(colored_mask, overlay, mask_pil)

        result_image = Image.alpha_composite(orig_pil, overlay).convert("RGB")

        buffered = io.BytesIO()
        result_image.save(buffered, format="JPEG", quality=92)
        img_str = base64.b64encode(buffered.getvalue()).decode("utf-8")

        return True, f"data:image/jpeg;base64,{img_str}"
    except Exception as e:
        print(f"[Postprocessing Error]: {str(e)}")
        return False, None
