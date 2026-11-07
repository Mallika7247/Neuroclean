import io
import numpy as np
from PIL import Image

def load_image_bytes(image_bytes: bytes) -> Image.Image:
    try:
        return Image.open(io.BytesIO(image_bytes))
    except Exception as e:
        raise ValueError(f"Failed to decode medical image: {str(e)}")

def preprocess_medical_image(
    image_bytes: bytes,
    target_size=(256, 256),
    grayscale=True,
    normalize_min_max=True
) -> np.ndarray:
    pil_image = load_image_bytes(image_bytes)

    if grayscale:
        pil_image = pil_image.convert("L")
    else:
        pil_image = pil_image.convert("RGB")

    pil_image = pil_image.resize(target_size, Image.Resampling.BILINEAR)
    arr = np.array(pil_image, dtype=np.float32)

    if normalize_min_max:
        max_val = np.max(arr)
        min_val = np.min(arr)
        if max_val > min_val:
            arr = (arr - min_val) / (max_val - min_val)
        else:
            arr = arr / 255.0

    if grayscale:
        tensor = np.expand_dims(arr, axis=(0, 1))
    else:
        arr = np.transpose(arr, (2, 0, 1))
        tensor = np.expand_dims(arr, axis=0)

    return tensor.astype(np.float32)
