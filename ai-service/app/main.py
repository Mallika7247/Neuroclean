"""
NeuroClean Python AI Service REST API
FastAPI microservice providing real medical image validation, body part classification,
neural autoencoder denoising, Grad-CAM explainability, and multi-organ classification.
"""

import io
import os
import time
import base64
import requests
from pathlib import Path
from typing import Optional, Dict, Any

try:
    _keras_cfg = Path.home() / ".keras" / "keras.json"
    with open(_keras_cfg, "rb"):
        pass
except Exception:
    os.environ.setdefault("KERAS_HOME", str(Path(__file__).resolve().parent.parent / ".keras_cache"))

from fastapi import FastAPI, File, UploadFile, Form, HTTPException
from fastapi.middleware.cors import CORSMiddleware
from pydantic import BaseModel
import numpy as np
from PIL import Image, ImageOps

try:
    import tensorflow as tf
except ImportError:
    tf = None

try:
    from skimage.metrics import peak_signal_noise_ratio as psnr, structural_similarity as ssim
except ImportError:
    psnr, ssim = None, None

def _load_local_env():
    root_dir = Path(__file__).resolve().parent.parent
    candidate_envs = [
        root_dir / ".env",
        root_dir.parent / "backend" / ".env",
    ]
    for env_path in candidate_envs:
        if not env_path.exists():
            continue
        try:
            for raw_line in env_path.read_text(encoding="utf-8").splitlines():
                line = raw_line.strip()
                if not line or line.startswith("#") or "=" not in line:
                    continue
                key, val = line.split("=", 1)
                key = key.strip()
                val = val.strip().strip('"').strip("'")
                if key and not os.environ.get(key):
                    os.environ[key] = val
        except Exception:
            pass


_load_local_env()

HOST = os.getenv("AI_SERVICE_HOST", "0.0.0.0")
PORT = int(os.getenv("AI_SERVICE_PORT", 8000))

app = FastAPI(
    title="NeuroClean AI Microservice API",
    description="Medical Image Validation, Body Part Classification, Denoising, Grad-CAM & Tumour Classification",
    version="2.1.0"
)

app.add_middleware(
    CORSMiddleware,
    allow_origins=["*"],
    allow_credentials=True,
    allow_methods=["*"],
    allow_headers=["*"],
)

# Paths to models
BASE_DIR = Path(__file__).resolve().parent.parent
MODEL_SEARCH_PATHS = [
    BASE_DIR.parent / "android-app" / "app" / "src" / "main" / "assets",
    Path(r"E:\NeuroClean_AI"),
    Path(r"E:\NeuroClean_AI\models"),
    BASE_DIR.parent / "models",
    Path(r"C:\Users\malli\AndroidStudioProjects\NeuroClean2\app\src\main\assets")
]

BODYPART_CLASSES = ["bone", "brain", "breast", "chest", "skin"]
BRAIN_TUMOR_CLASSES = ["glioma", "meningioma", "notumor", "pituitary"]
INVALID_IMAGE_MESSAGE = "please upload valid image"


def find_model_path(filename: str) -> Optional[Path]:
    for p in MODEL_SEARCH_PATHS:
        candidate = p / filename
        if candidate.exists():
            return candidate
    return None


class ModelManager:
    def __init__(self):
        self.bp_interp = None
        self.ae_interp = None
        self.brain_interp = None
        self.brain_feat_idx = None
        self.brain_weight_idx = None
        self.chest_interp = None
        self.bone_interp = None
        self.load_errors: Dict[str, str] = {}
        self._init_models()

    def _find_cam_indices(self, interp):
        try:
            details = interp.get_tensor_details()
            feat_idx = None
            weight_idx = None
            for t in details:
                shape = tuple(int(x) for x in t["shape"])
                name = str(t.get("name", ""))
                if len(shape) == 4 and shape[1] == 7 and shape[2] == 7 and shape[3] == 1280:
                    if "top_activation" in name or feat_idx is None:
                        feat_idx = t["index"]
                if len(shape) == 2 and 1280 in shape and "dense" in name.lower():
                    weight_idx = t["index"]
            return feat_idx, weight_idx
        except Exception:
            return None, None

    def _init_models(self):
        if tf is None:
            print("[AI Service Warning] TensorFlow not available.")
            self.load_errors["tensorflow"] = "TensorFlow runtime not available."
            return

        # 1. Body Part Classifier
        bp_path = find_model_path("bodypart_model.tflite")
        if bp_path:
            try:
                self.bp_interp = tf.lite.Interpreter(model_path=str(bp_path))
                self.bp_interp.allocate_tensors()
                print(f"[AI Service] Loaded BodyPart model from {bp_path}")
            except Exception as e:
                self.load_errors["bodyPart"] = str(e)
                print(f"[AI Service] Failed to load BodyPart model: {e}")

        # 2. Autoencoder Denoiser
        ae_path = find_model_path("autoencoder.tflite")
        if ae_path:
            try:
                self.ae_interp = tf.lite.Interpreter(model_path=str(ae_path))
                self.ae_interp.allocate_tensors()
                print(f"[AI Service] Loaded Autoencoder model from {ae_path}")
            except Exception as e:
                self.load_errors["autoencoder"] = str(e)
                print(f"[AI Service] Failed to load Autoencoder model: {e}")
        else:
            self.load_errors["autoencoder"] = "autoencoder.tflite not found in MODEL_SEARCH_PATHS"

        # 3. Brain Tumor Classifier (preserve intermediate tensors for Grad-CAM / CAM)
        bt_path = find_model_path("brain_tumor_model.tflite")
        if bt_path:
            try:
                try:
                    self.brain_interp = tf.lite.Interpreter(
                        model_path=str(bt_path),
                        experimental_preserve_all_tensors=True
                    )
                except TypeError:
                    self.brain_interp = tf.lite.Interpreter(model_path=str(bt_path))
                self.brain_interp.allocate_tensors()
                self.brain_feat_idx, self.brain_weight_idx = self._find_cam_indices(self.brain_interp)
                print(f"[AI Service] Loaded Brain Tumor model from {bt_path} (CAM feat={self.brain_feat_idx}, weights={self.brain_weight_idx})")
            except Exception as e:
                self.load_errors["brainTumor"] = str(e)
                print(f"[AI Service] Failed to load Brain Tumor model: {e}")

        # 4. Chest Model
        chest_path = find_model_path("chest_xray_model.tflite")
        if chest_path:
            try:
                self.chest_interp = tf.lite.Interpreter(model_path=str(chest_path))
                self.chest_interp.allocate_tensors()
                print(f"[AI Service] Loaded Chest X-Ray model from {chest_path}")
            except Exception as e:
                self.load_errors["chest"] = str(e)
                print(f"[AI Service] Failed to load Chest model: {e}")

        # 5. Bone Model
        bone_path = find_model_path("bone_fracture_model.tflite")
        if bone_path:
            try:
                self.bone_interp = tf.lite.Interpreter(model_path=str(bone_path))
                self.bone_interp.allocate_tensors()
                print(f"[AI Service] Loaded Bone Fracture model from {bone_path}")
            except Exception as e:
                self.load_errors["bone"] = str(e)
                print(f"[AI Service] Failed to load Bone model: {e}")


models = ModelManager()


def is_valid_medical_image(pil_img: Image.Image) -> tuple:
    w, h = pil_img.size
    if w < 100 or h < 100:
        return False, "Image resolution is too low (< 100x100)."

    thumb = pil_img.resize((64, 64)).convert("RGB")
    arr = np.array(thumb, dtype=np.float32)
    r, g, b = arr[:, :, 0], arr[:, :, 1], arr[:, :, 2]

    mean_lum = float(np.mean(0.299 * r + 0.587 * g + 0.114 * b))
    white_ratio = float(np.mean((r > 230) & (g > 230) & (b > 230)))
    if mean_lum > 215.0 or white_ratio > 0.45:
        return False, "Document or text screenshot detected."

    color_diff = np.abs(r - g) + np.abs(g - b) + np.abs(r - b)
    high_color_ratio = float(np.mean(color_diff > 45))
    if high_color_ratio > 0.25:
        return False, "Image appears to be a colorful non-medical photo."

    return True, "Valid image"


def letterbox_image(pil_img: Image.Image, target_size: int = 224):
    orig_w, orig_h = pil_img.size
    scale = target_size / max(orig_w, orig_h)
    new_w = max(1, min(target_size, int(round(orig_w * scale))))
    new_h = max(1, min(target_size, int(round(orig_h * scale))))

    resized = pil_img.resize((new_w, new_h), Image.Resampling.BILINEAR)
    canvas = Image.new("RGB", (target_size, target_size), (0, 0, 0))
    offset_x = (target_size - new_w) // 2
    offset_y = (target_size - new_h) // 2
    canvas.paste(resized, (offset_x, offset_y))
    return canvas, offset_x, offset_y, new_w, new_h, orig_w, orig_h


def _apply_jet_colormap(norm_map: np.ndarray) -> np.ndarray:
    """Vectorized JET colormap mapping float [0,1] -> uint8 RGB [H,W,3]."""
    x = np.clip(norm_map, 0.0, 1.0)
    r = np.clip(1.5 - np.abs(4.0 * x - 3.0), 0.0, 1.0)
    g = np.clip(1.5 - np.abs(4.0 * x - 2.0), 0.0, 1.0)
    b = np.clip(1.5 - np.abs(4.0 * x - 1.0), 0.0, 1.0)
    rgb = np.stack([r, g, b], axis=-1)
    return (rgb * 255.0).astype(np.uint8)


def _encode_png_b64(pil_img: Image.Image) -> str:
    buf = io.BytesIO()
    pil_img.save(buf, format="PNG")
    return "data:image/png;base64," + base64.b64encode(buf.getvalue()).decode("utf-8")


def generate_brain_gradcam(
    pil_img: Image.Image,
    class_idx: int,
    offset_x: int,
    offset_y: int,
    new_w: int,
    new_h: int,
    orig_w: int,
    orig_h: int,
):
    """Computes class activation map (Grad-CAM equivalent for GAP + Dense head) from brain_tumor_model.tflite."""
    if models.brain_interp is None or models.brain_feat_idx is None or models.brain_weight_idx is None:
        return None, None, "NONE"

    try:
        feat_tensor = models.brain_interp.get_tensor(models.brain_feat_idx)  # [1, 7, 7, 1280]
        weight_tensor = models.brain_interp.get_tensor(models.brain_weight_idx)  # [4, 1280] or [1280, 4]
        if feat_tensor is None or weight_tensor is None:
            return None, None, "NONE"

        feat_map = feat_tensor[0]  # [7, 7, 1280]
        if weight_tensor.shape[0] == 4:
            class_weights = weight_tensor[class_idx]
        else:
            class_weights = weight_tensor[:, class_idx]

        # Exact GAP + Dense Grad-CAM spatial score
        cam = np.tensordot(feat_map, class_weights, axes=([2], [0]))
        cam = np.maximum(cam, 0.0)
        max_val = float(np.max(cam))
        if max_val <= 1e-8:
            return None, None, "NONE"
        cam_norm = cam / max_val

        # Upsample 7x7 CAM to 224x224 canvas, remove letterbox, resize to original dims
        cam_u8 = (cam_norm * 255.0).astype(np.uint8)
        cam_224 = Image.fromarray(cam_u8, mode="L").resize((224, 224), Image.Resampling.BILINEAR)
        cam_unpadded = cam_224.crop((offset_x, offset_y, offset_x + new_w, offset_y + new_h))
        cam_orig = np.array(cam_unpadded.resize((orig_w, orig_h), Image.Resampling.BILINEAR), dtype=np.float32) / 255.0

        jet_rgb = _apply_jet_colormap(cam_orig)
        heatmap_pil = Image.fromarray(jet_rgb, mode="RGB")

        orig_rgb = np.array(pil_img.convert("RGB"), dtype=np.float32)
        alpha = (0.48 * np.clip(cam_orig, 0.0, 1.0))[..., None]
        blended = np.clip((1.0 - alpha) * orig_rgb + alpha * jet_rgb.astype(np.float32), 0.0, 255.0).astype(np.uint8)
        overlay_pil = Image.fromarray(blended, mode="RGB")

        return _encode_png_b64(heatmap_pil), _encode_png_b64(overlay_pil), "Grad-CAM (Neural Activation)"
    except Exception as e:
        print(f"[AI Service Grad-CAM Error] {e}")
        return None, None, "NONE"


def classify_body_part(pil_img: Image.Image) -> tuple:
    if models.bp_interp is None:
        raise RuntimeError(models.load_errors.get("bodyPart", "BodyPart model not loaded."))

    canvas, _, _, _, _, _, _ = letterbox_image(pil_img, 224)
    # bodypart_model.tflite has internal Rescaling(1./255), so feed raw float 0..255
    arr = np.array(canvas, dtype=np.float32)
    inp_tensor = np.expand_dims(arr, axis=0)

    inp_info = models.bp_interp.get_input_details()[0]
    out_info = models.bp_interp.get_output_details()[0]
    models.bp_interp.set_tensor(inp_info["index"], inp_tensor)
    models.bp_interp.invoke()
    probs = models.bp_interp.get_tensor(out_info["index"])[0]

    top_idx = int(np.argmax(probs))
    conf = float(probs[top_idx]) * 100.0
    detected_part = BODYPART_CLASSES[top_idx]
    all_probs = {BODYPART_CLASSES[i]: round(float(probs[i]) * 100.0, 2) for i in range(len(BODYPART_CLASSES))}
    return detected_part, conf, all_probs


def _sobel_edge_mean(gray: np.ndarray, mask: np.ndarray) -> float:
    gx = (
        -gray[:-2, :-2] + gray[:-2, 2:]
        - 2.0 * gray[1:-1, :-2] + 2.0 * gray[1:-1, 2:]
        - gray[2:, :-2] + gray[2:, 2:]
    )
    gy = (
        gray[:-2, :-2] + 2.0 * gray[:-2, 1:-1] + gray[:-2, 2:]
        - gray[2:, :-2] - 2.0 * gray[2:, 1:-1] - gray[2:, 2:]
    )
    mag = np.sqrt(gx * gx + gy * gy)
    interior_mask = mask[1:-1, 1:-1]
    vals = mag[interior_mask] if np.any(interior_mask) else mag.ravel()
    return float(np.mean(vals)) if vals.size > 0 else 0.0


def _immerkaer_noise_sigma(gray: np.ndarray, mask: np.ndarray) -> float:
    lap = (
        gray[:-2, :-2] - 2.0 * gray[:-2, 1:-1] + gray[:-2, 2:]
        - 2.0 * gray[1:-1, :-2] + 4.0 * gray[1:-1, 1:-1] - 2.0 * gray[1:-1, 2:]
        + gray[2:, :-2] - 2.0 * gray[2:, 1:-1] + gray[2:, 2:]
    )
    interior_mask = mask[1:-1, 1:-1]
    vals = np.abs(lap[interior_mask]) if np.any(interior_mask) else np.abs(lap.ravel())
    if vals.size == 0:
        return 0.0
    return float(np.median(vals) / 6.0)


def _classify_noise_level(sigma: float) -> str:
    if sigma < 3.0:
        return "Minimal / Low Noise"
    if sigma < 10.0:
        return "Moderate Noise"
    return "Heavy Noise"


def _estimate_noise_metrics(orig_img: Image.Image, denoised_img: Optional[Image.Image] = None) -> dict:
    orig_gray = np.array(orig_img.convert("L"), dtype=np.float32)
    fg_mask = (orig_gray >= 5.0) & (orig_gray <= 250.0)
    if int(np.count_nonzero(fg_mask[1:-1, 1:-1])) < 100:
        fg_mask = np.ones_like(orig_gray, dtype=bool)

    input_sigma = _immerkaer_noise_sigma(orig_gray, fg_mask)
    noise_level = _classify_noise_level(input_sigma)
    if denoised_img is None:
        return {
            "inputNoiseSigma": round(input_sigma, 2),
            "outputNoiseSigma": None,
            "noiseLevel": noise_level,
            "noiseReductionPercent": None,
            "edgePreservationRatio": None,
        }

    den_gray = np.array(denoised_img.convert("L"), dtype=np.float32)
    output_sigma = _immerkaer_noise_sigma(den_gray, fg_mask)
    reduction_pct = (
        max(0.0, (input_sigma - output_sigma) / input_sigma) * 100.0
        if input_sigma >= 0.5
        else 0.0
    )
    orig_edge = _sobel_edge_mean(orig_gray, fg_mask)
    den_edge = _sobel_edge_mean(den_gray, fg_mask)
    edge_ratio = den_edge / orig_edge if orig_edge > 1e-6 else 1.0
    return {
        "inputNoiseSigma": round(input_sigma, 2),
        "outputNoiseSigma": round(output_sigma, 2),
        "noiseLevel": noise_level,
        "noiseReductionPercent": round(reduction_pct, 1),
        "edgePreservationRatio": round(edge_ratio, 3),
    }


def _compute_psnr_ssim(orig_img: Image.Image, denoised_img: Image.Image):
    orig_arr = np.array(orig_img.convert("RGB"), dtype=np.float32) / 255.0
    den_arr = np.array(denoised_img.convert("RGB"), dtype=np.float32) / 255.0

    mse = float(np.mean((orig_arr - den_arr) ** 2))
    if mse <= 1e-10:
        calc_psnr = 99.99
    elif psnr is not None:
        calc_psnr = round(float(psnr(orig_arr, den_arr, data_range=1.0)), 2)
    else:
        calc_psnr = round(float(10.0 * np.log10(1.0 / mse)), 2)

    calc_ssim = None
    if ssim is not None:
        min_dim = min(orig_arr.shape[0], orig_arr.shape[1])
        win_size = min(7, min_dim if min_dim % 2 == 1 else max(3, min_dim - 1))
        if win_size >= 3:
            calc_ssim = round(float(ssim(orig_arr, den_arr, channel_axis=2, data_range=1.0, win_size=win_size)), 4)
    return calc_psnr, calc_ssim


def _compute_tile_offsets(total_size: int, tile_size: int = 224, stride: int = 176):
    max_start = max(0, total_size - tile_size)
    if max_start == 0:
        return [0]
    offsets = list(range(0, max_start, stride))
    if not offsets or offsets[-1] != max_start:
        offsets.append(max_start)
    return offsets


def _run_tiled_native_autoencoder(pil_img: Image.Image) -> Image.Image:
    """Runs overlapping 224x224 native-resolution inference with tent feathering, matching Android TFliteMriDenoiser."""
    tile = 224
    stride = 176
    feather_margin = 24.0
    max_native_edge = 1920

    rgb_img = pil_img.convert("RGB")
    orig_w, orig_h = rgb_img.size
    max_dim = max(orig_w, orig_h)
    if max_dim > max_native_edge:
        scale = max_native_edge / float(max_dim)
        work_w = max(1, int(round(orig_w * scale)))
        work_h = max(1, int(round(orig_h * scale)))
        work_img = rgb_img.resize((work_w, work_h), Image.Resampling.BILINEAR)
    else:
        work_w, work_h = orig_w, orig_h
        work_img = rgb_img

    src = np.array(work_img, dtype=np.float32) / 255.0
    pad_w = max(tile, work_w)
    pad_h = max(tile, work_h)
    if pad_w != work_w or pad_h != work_h:
        src = np.pad(src, ((0, pad_h - work_h), (0, pad_w - work_w), (0, 0)), mode="edge")

    ramp_idx = np.arange(tile, dtype=np.float32)
    dist = np.minimum(ramp_idx + 1.0, tile - ramp_idx)
    ramp_1d = np.clip(dist / feather_margin, 0.05, 1.0)
    weight_2d = np.outer(ramp_1d, ramp_1d)[..., None].astype(np.float32)

    acc = np.zeros((pad_h, pad_w, 3), dtype=np.float32)
    w_sum = np.zeros((pad_h, pad_w, 1), dtype=np.float32)

    xs = _compute_tile_offsets(pad_w, tile, stride)
    ys = _compute_tile_offsets(pad_h, tile, stride)

    inp_info = models.ae_interp.get_input_details()[0]
    out_info = models.ae_interp.get_output_details()[0]

    for y0 in ys:
        for x0 in xs:
            patch = src[y0:y0 + tile, x0:x0 + tile, :]
            inp_tensor = np.expand_dims(patch, axis=0).astype(np.float32)
            models.ae_interp.set_tensor(inp_info["index"], inp_tensor)
            models.ae_interp.invoke()
            out_patch = models.ae_interp.get_tensor(out_info["index"])[0]
            invalid_mask = ~np.isfinite(out_patch)
            if np.any(invalid_mask):
                if np.all(invalid_mask):
                    raise ValueError("Autoencoder output tensor contained only NaN/Inf values.")
                out_patch = np.where(invalid_mask, patch, out_patch)
            out_patch = np.clip(out_patch, 0.0, 1.0).astype(np.float32)
            acc[y0:y0 + tile, x0:x0 + tile, :] += out_patch * weight_2d
            w_sum[y0:y0 + tile, x0:x0 + tile, :] += weight_2d

    merged = np.clip(acc[:work_h, :work_w, :] / np.maximum(w_sum[:work_h, :work_w, :], 1e-6), 0.0, 1.0)
    # Preserve crisp anatomical edges on already clean scans (< 2.5 sigma); keep 100% autoencoder output on noisy scans.
    work_gray = np.array(work_img.convert("L"), dtype=np.float32)
    fg_mask = (work_gray >= 5.0) & (work_gray <= 250.0)
    if int(np.count_nonzero(fg_mask[1:-1, 1:-1])) < 100:
        fg_mask = np.ones_like(work_gray, dtype=bool)
    work_noise_sigma = _immerkaer_noise_sigma(work_gray, fg_mask)
    if work_noise_sigma < 2.5:
        merged = np.clip(0.65 * merged + 0.35 * src[:work_h, :work_w, :], 0.0, 1.0)

    out_img = Image.fromarray(np.rint(merged * 255.0).astype(np.uint8), mode="RGB")
    if (work_w, work_h) != (orig_w, orig_h):
        out_img = out_img.resize((orig_w, orig_h), Image.Resampling.BILINEAR)
    return out_img


def run_autoencoder_denoising(pil_img: Image.Image):
    t0 = time.perf_counter()
    if models.ae_interp is None:
        elapsed_ms = int(round((time.perf_counter() - t0) * 1000))
        noise_metrics = _estimate_noise_metrics(pil_img, None)
        return None, None, None, noise_metrics, elapsed_ms, models.load_errors.get("autoencoder", "Autoencoder model not initialized.")

    try:
        final_denoised = _run_tiled_native_autoencoder(pil_img)

        calc_psnr, calc_ssim = _compute_psnr_ssim(pil_img, final_denoised)
        noise_metrics = _estimate_noise_metrics(pil_img, final_denoised)
        b64_str = _encode_png_b64(final_denoised)
        elapsed_ms = int(round((time.perf_counter() - t0) * 1000))
        return b64_str, calc_psnr, calc_ssim, noise_metrics, elapsed_ms, None
    except Exception as e:
        elapsed_ms = int(round((time.perf_counter() - t0) * 1000))
        print(f"[AI Service Denoise Error] {e}")
        return None, None, None, _estimate_noise_metrics(pil_img, None), elapsed_ms, str(e)


def classify_tumour(pil_img: Image.Image, body_part: str, body_part_conf: Optional[float] = None) -> dict:
    bp_lower = body_part.lower()
    if bp_lower != "brain":
        if bp_lower == "chest" and models.chest_interp is not None:
            canvas, _, _, _, _, _, _ = letterbox_image(pil_img, 224)
            inp = np.expand_dims(np.array(canvas, dtype=np.float32), axis=0)
            models.chest_interp.set_tensor(models.chest_interp.get_input_details()[0]["index"], inp)
            models.chest_interp.invoke()
            out = models.chest_interp.get_tensor(models.chest_interp.get_output_details()[0]["index"])[0]
            prob = float(out[0])
            is_pneumonia = prob > 0.5
            disease = "Pneumonia Finding" if is_pneumonia else "Normal Pulmonary Structure"
            conf = round((prob if is_pneumonia else 1.0 - prob) * 100.0, 2)
            return {
                "diseaseName": disease,
                "targetClass": disease,
                "confidence": conf,
                "severity": "Moderate" if is_pneumonia else "Low",
                "affectedRegion": "Thoracic Cavity & Pulmonary Parenchyma",
                "classProbabilities": {"Normal": round((1.0 - prob) * 100.0, 2), "Pneumonia": round(prob * 100.0, 2)},
                "localizationAvailable": False,
                "localizationStatus": "NOT_APPLICABLE",
                "localizationMethod": "NONE",
                "heatmapImage": None,
                "highlightedImage": None,
                "overlayImage": None,
                "localizationWarning": None
            }
        elif bp_lower == "bone" and models.bone_interp is not None:
            canvas, _, _, _, _, _, _ = letterbox_image(pil_img, 224)
            inp = np.expand_dims(np.array(canvas, dtype=np.float32), axis=0)
            models.bone_interp.set_tensor(models.bone_interp.get_input_details()[0]["index"], inp)
            models.bone_interp.invoke()
            probs = models.bone_interp.get_tensor(models.bone_interp.get_output_details()[0]["index"])[0]
            top_i = int(np.argmax(probs))
            conf = round(float(probs[top_i]) * 100.0, 2)
            classes = ["Fracture Detected", "Normal Bone Structure", "Bone Deformity"]
            disease = classes[top_i] if top_i < len(classes) else "Bone Scan Analyzed"
            return {
                "diseaseName": disease,
                "targetClass": disease,
                "confidence": conf,
                "severity": "High" if "Fracture" in disease else "Low",
                "affectedRegion": "Skeletal Structure & Articular Joints",
                "classProbabilities": {classes[i]: round(float(probs[i]) * 100.0, 2) for i in range(min(len(classes), len(probs)))},
                "localizationAvailable": False,
                "localizationStatus": "NOT_APPLICABLE",
                "localizationMethod": "NONE",
                "heatmapImage": None,
                "highlightedImage": None,
                "overlayImage": None,
                "localizationWarning": None
            }
        else:
            verified_conf = round(float(body_part_conf), 2) if body_part_conf is not None else 0.0
            return {
                "diseaseName": f"{body_part.capitalize()} Scan Verified (Specialized classifier unavailable)",
                "targetClass": f"{body_part.capitalize()} Scan",
                "confidence": verified_conf,
                "severity": "Informational",
                "affectedRegion": f"{body_part.capitalize()} Anatomical Region",
                "classProbabilities": None,
                "localizationAvailable": False,
                "localizationStatus": "NOT_APPLICABLE",
                "localizationMethod": "NONE",
                "heatmapImage": None,
                "highlightedImage": None,
                "overlayImage": None,
                "localizationWarning": "Brain tumour classification and Grad-CAM localization are restricted to Brain MRI scans."
            }

    # BRAIN MRI 4-CLASS CLASSIFICATION
    if models.brain_interp is None:
        return {
            "diseaseName": "Brain Tumor Model Unavailable",
            "targetClass": "Unavailable",
            "confidence": 0.0,
            "severity": "N/A",
            "affectedRegion": "Cerebral Parenchyma",
            "classProbabilities": None,
            "localizationAvailable": False,
            "localizationStatus": "NOT_APPLICABLE",
            "localizationMethod": "NONE",
            "heatmapImage": None,
            "highlightedImage": None,
            "overlayImage": None,
            "localizationWarning": None
        }

    try:
        # Match 02_Brain_Tumor_Model.ipynb preprocessing: direct resize to 224x224 RGB [0..255]
        orig_w, orig_h = pil_img.size
        canvas = pil_img.convert("RGB").resize((224, 224), Image.Resampling.BILINEAR)
        offset_x, offset_y, new_w, new_h = 0, 0, 224, 224
        # brain_tumor_model has internal Rescaling(1./255), so feed raw float 0..255
        inp_arr = np.array(canvas, dtype=np.float32)
        inp_tensor = np.expand_dims(inp_arr, axis=0)

        inp_info = models.brain_interp.get_input_details()[0]
        out_info = models.brain_interp.get_output_details()[0]
        models.brain_interp.set_tensor(inp_info["index"], inp_tensor)
        models.brain_interp.invoke()
        probs = models.brain_interp.get_tensor(out_info["index"])[0]

        sorted_probs = np.sort(probs)[::-1]
        top_idx = int(np.argmax(probs))
        top_prob = float(probs[top_idx])
        second_prob = float(sorted_probs[1]) if len(sorted_probs) > 1 else 0.0
        margin = top_prob - second_prob
        pred_label = BRAIN_TUMOR_CLASSES[top_idx]
        conf = round(top_prob * 100.0, 2)

        prob_map = {
            "Glioma": round(float(probs[0]) * 100.0, 2),
            "Meningioma": round(float(probs[1]) * 100.0, 2),
            "No Tumor": round(float(probs[2]) * 100.0, 2),
            "Pituitary": round(float(probs[3]) * 100.0, 2),
        }

        heatmap_b64 = None
        overlay_b64 = None
        cam_method = "NONE"
        loc_available = False
        loc_status = "NOT_APPLICABLE"
        loc_warning = None

        is_uncertain = (top_prob < 0.60 or margin < 0.10) or (
            pred_label == "notumor" and (top_prob < 0.65 or margin < 0.15)
        )

        if is_uncertain:
            disease_name = "Uncertain Brain MRI Finding (Clinical Review Required)"
            severity = "Moderate"
            affected_region = "Indeterminate Cerebral Region"
            loc_warning = (
                "Classifier confidence or margin between classes is too low to exclude a lesion reliably. "
                "Specialist radiological review is recommended."
            )
        elif pred_label == "notumor":
            disease_name = "No Brain Tumor Detected"
            severity = "Low"
            affected_region = "Healthy Brain Tissue"
        elif pred_label == "glioma":
            disease_name = "Glioma"
            severity = "High"
            affected_region = "Cerebral Cortex / Glial Cells"
        elif pred_label == "meningioma":
            disease_name = "Meningioma"
            severity = "Moderate"
            affected_region = "Meningeal Membranes"
        elif pred_label == "pituitary":
            disease_name = "Pituitary"
            severity = "Moderate"
            affected_region = "Sella Turcica / Pituitary Gland"
        else:
            disease_name = pred_label.capitalize()
            severity = "Moderate"
            affected_region = "Cerebral Tissue"

        # Generate neural Grad-CAM attention heatmap for confident suspicious brain tumour findings
        if (not is_uncertain) and pred_label in ("glioma", "meningioma", "pituitary"):
            heatmap_b64, overlay_b64, cam_method = generate_brain_gradcam(
                pil_img, top_idx, offset_x, offset_y, new_w, new_h, orig_w, orig_h
            )
            if overlay_b64 is not None:
                loc_available = True
                loc_status = "GRAD_CAM"
                loc_warning = (
                    "Grad-CAM highlights model attention regions influencing the AI prediction. "
                    "It is not a precise tumour boundary or confirmed clinical diagnosis."
                )

        return {
            "diseaseName": disease_name,
            "targetClass": disease_name,
            "confidence": conf,
            "severity": severity,
            "affectedRegion": affected_region,
            "classProbabilities": prob_map,
            "localizationAvailable": loc_available,
            "localizationStatus": loc_status,
            "localizationMethod": cam_method,
            "heatmapImage": heatmap_b64,
            "highlightedImage": overlay_b64,
            "overlayImage": overlay_b64,
            "localizationWarning": loc_warning
        }
    except Exception as e:
        print(f"[AI Service Tumour Error] {e}")
        return {
            "diseaseName": "Brain scan analysis failed",
            "targetClass": "Unknown",
            "confidence": 0.0,
            "severity": "N/A",
            "affectedRegion": "Cerebral Domain",
            "classProbabilities": None,
            "localizationAvailable": False,
            "localizationStatus": "NOT_APPLICABLE",
            "localizationMethod": "NONE",
            "heatmapImage": None,
            "highlightedImage": None,
            "overlayImage": None,
            "localizationWarning": None
        }


@app.get("/")
def health():
    return {
        "service": "NeuroClean AI Microservice",
        "status": "ONLINE",
        "models": {
            "bodyPartClassifier": models.bp_interp is not None,
            "autoencoderDenoiser": models.ae_interp is not None,
            "brainTumorClassifier": models.brain_interp is not None,
            "chestXRayModel": models.chest_interp is not None,
            "boneFractureModel": models.bone_interp is not None,
        },
        "loadErrors": models.load_errors
    }


@app.post("/predict")
@app.post("/localize")
async def predict_scan(
    image: UploadFile = File(...),
    scanType: Optional[str] = Form(None),
    bodyPart: Optional[str] = Form(None)
):
    total_start = time.perf_counter()
    try:
        raw_bytes = await image.read()
        if not raw_bytes:
            return {
                "isValidMedicalScan": False,
                "processingStatus": "REJECTED",
                "statusMessage": INVALID_IMAGE_MESSAGE,
                "validationReason": "Empty image payload."
            }

        try:
            with Image.open(io.BytesIO(raw_bytes)) as test_img:
                test_img.verify()
            pil_img = ImageOps.exif_transpose(Image.open(io.BytesIO(raw_bytes))).convert("RGB")
        except Exception:
            return {
                "isValidMedicalScan": False,
                "processingStatus": "REJECTED",
                "statusMessage": INVALID_IMAGE_MESSAGE,
                "validationReason": "Corrupted or unsupported image file."
            }

        # Step 1: Pre-validation of medical scan
        valid, reason = is_valid_medical_image(pil_img)
        if not valid:
            return {
                "isValidMedicalScan": False,
                "processingStatus": "REJECTED",
                "statusMessage": INVALID_IMAGE_MESSAGE,
                "validationReason": reason
            }

        # Step 2: Body part classification using real trained model
        pred_body_part, bp_conf, bp_probs = classify_body_part(pil_img)

        # Check model confidence unless bodyPart is explicitly provided by user
        if bp_conf < 60.0 and not (bodyPart and bodyPart.strip()):
            return {
                "isValidMedicalScan": False,
                "processingStatus": "REJECTED",
                "statusMessage": INVALID_IMAGE_MESSAGE,
                "validationReason": f"Low anatomical confidence ({bp_conf:.1f}%)."
            }

        canonical_body_part = bodyPart.strip().capitalize() if (bodyPart and bodyPart.strip()) else pred_body_part.capitalize()
        inferred_scan_type = "MRI" if canonical_body_part in ["Brain"] else "X-Ray"

        # Step 3: Denoising using real autoencoder model + noise metrics
        denoised_b64, calc_psnr, calc_ssim, noise_metrics, denoising_ms, denoise_err = run_autoencoder_denoising(pil_img)

        # Step 4: Tumour / Disease classification + Brain Grad-CAM
        tumour_res = classify_tumour(pil_img, canonical_body_part, bp_conf)

        processing_time_ms = int(round((time.perf_counter() - total_start) * 1000))

        medical_disclaimer = (
            "AI-assisted screening result. This result is intended for medical image support "
            "and should be reviewed by a qualified healthcare professional."
        )

        return {
            "isValidMedicalScan": True,
            "scanType": inferred_scan_type,
            "bodyPart": canonical_body_part,
            "bodyPartConfidence": round(bp_conf, 2),
            "bodyPartProbabilities": bp_probs,
            "diseaseName": tumour_res["diseaseName"],
            "targetClass": tumour_res["targetClass"],
            "confidence": tumour_res["confidence"],
            "classProbabilities": tumour_res.get("classProbabilities"),
            "severity": tumour_res.get("severity", "Low"),
            "affectedRegion": tumour_res.get("affectedRegion", "N/A"),
            "denoisedImage": denoised_b64,
            "denoisingStatus": "COMPLETED" if denoised_b64 is not None else "FAILED",
            "denoisingError": denoise_err,
            "denoisingTimeMs": denoising_ms,
            "processingTimeMs": processing_time_ms,
            "psnr": calc_psnr,
            "ssim": calc_ssim,
            "noiseLevel": noise_metrics.get("noiseLevel"),
            "inputNoiseSigma": noise_metrics.get("inputNoiseSigma"),
            "outputNoiseSigma": noise_metrics.get("outputNoiseSigma"),
            "noiseReductionPercent": noise_metrics.get("noiseReductionPercent"),
            "edgePreservationRatio": noise_metrics.get("edgePreservationRatio"),
            "processingStatus": "COMPLETED",
            "statusMessage": medical_disclaimer,
            "localizationAvailable": tumour_res.get("localizationAvailable", False),
            "localizationStatus": tumour_res.get("localizationStatus", "NOT_APPLICABLE"),
            "localizationMethod": tumour_res.get("localizationMethod", "NONE"),
            "highlightedImage": tumour_res.get("highlightedImage"),
            "heatmapImage": tumour_res.get("heatmapImage"),
            "overlayImage": tumour_res.get("overlayImage"),
            "localizationWarning": tumour_res.get("localizationWarning")
        }

    except Exception as e:
        return {
            "isValidMedicalScan": False,
            "processingStatus": "FAILED",
            "statusMessage": f"AI Service error: {str(e)}"
        }


class AssistantRequest(BaseModel):
    message: Optional[str] = None
    prompt: Optional[str] = None
    conversationHistory: Optional[list] = None
    resultContext: Optional[dict] = None


@app.post("/api/ai/assistant")
async def ai_assistant(req: AssistantRequest):
    user_query = req.message or req.prompt or ""
    query_lower = user_query.lower().strip()
    result_context = req.resultContext or {}
    disclaimer = "Clinical Disclaimer: The NeuroClean AI Assistant provides educational and screening support only. It does NOT replace medical evaluation, official radiological reports, or diagnosis by a licensed physician."

    if not user_query.strip():
        return {
            "status": "ERROR",
            "reply": "Message cannot be empty. Please ask a valid question.",
            "answer": "Message cannot be empty. Please ask a valid question.",
            "provider": "Validation",
            "disclaimer": disclaimer
        }

    # Safety Guard 1: Medication / Prescriptions / Dosage
    if any(k in query_lower for k in ["dosage", "prescribe", "dose", "mg", "pill", "stop medication", "start medication", "drug", "medicine"]):
        reply = (
            "Clinical Safety Notice: As an AI clinical support assistant, I cannot prescribe medication, recommend specific drug dosages, "
            "or advise altering any pharmaceutical treatment plan. Medication decisions must be made in direct consultation "
            "with a licensed physician or specialist."
        )
        return {"status": "SUCCESS", "reply": reply, "answer": reply, "provider": "Clinical-Safety-Guard", "disclaimer": disclaimer}

    # Safety Guard 2: Direct Diagnosis Certainty
    if any(k in query_lower for k in ["definitely have", "do i have", "diagnose me", "confirm my illness"]):
        reply = (
            "Clinical Safety Notice: NeuroClean provides automated AI screening assistance, not formal clinical diagnoses. "
            "I cannot claim diagnostic certainty or provide a formal medical diagnosis. "
            "Please consult a certified neurologist, radiologist, or medical doctor for comprehensive clinical evaluation."
        )
        return {"status": "SUCCESS", "reply": reply, "answer": reply, "provider": "Clinical-Safety-Guard", "disclaimer": disclaimer}

    gemini_key = os.environ.get("GEMINI_API_KEY", "").strip()
    if not gemini_key:
        err_msg = (
            "Gemini AI is not connected: GEMINI_API_KEY environment variable is not set. "
            "Please configure GEMINI_API_KEY in your local system environment variables to connect Google Gemini."
        )
        return {"status": "ERROR", "reply": err_msg, "answer": err_msg, "provider": "Configuration", "disclaimer": disclaimer}

    system_instruction = (
        "You are NeuroClean AI, a concise, helpful clinical imaging assistant. "
        "Follow these strict response rules:\n"
        "1. Answer the user's exact question directly starting with the first sentence.\n"
        "2. Keep answers clear, concise, point-to-point, and written in simple English.\n"
        "3. Use bullet points or numbered lists only when they genuinely clarify multiple items.\n"
        "4. Do NOT start with greetings ('Hello!'), self-introductions ('I am NeuroClean AI Assistant...'), "
        "or filler phrases ('Let me explain', 'How NeuroClean works', 'Here is how NeuroClean works', 'Welcome to NeuroClean AI').\n"
        "5. Do NOT add unnecessary headings, long summaries, or sign-off conclusions.\n"
        "6. Give short 1-3 sentence answers for simple questions (no bullets unless needed); give detailed explanations only when asked for details.\n"
        "7. For scan questions, rely strictly on the provided scan context fields and never invent numbers, findings, or diagnoses.\n"
        "8. ONLY when answering medical, diagnostic, symptom, or scan-result questions, give responsible educational information and add one brief sentence stating that AI results are not a confirmed medical diagnosis (never prescribe medications or dosages).\n"
        "9. Maintain conversation context naturally for follow-up questions."
    )

    # Build structured multi-turn conversation for Gemini API
    contents = []
    raw_history = req.conversationHistory or []
    # Skip only the last user turn if the caller already appended the current query to history
    trimmed_history = raw_history[-8:]
    if trimmed_history and isinstance(trimmed_history[-1], dict):
        last_txt = str(trimmed_history[-1].get("text", "")).strip()
        if trimmed_history[-1].get("sender") == "user" and last_txt == user_query.strip():
            trimmed_history = trimmed_history[:-1]

    for item in trimmed_history:
        if not isinstance(item, dict):
            continue
        txt = str(item.get("text", "")).strip()
        if not txt:
            continue
        # Avoid seeding canned greeting messages that cause Gemini to mimic greetings
        if item.get("sender") == "assistant" and not contents and txt.startswith("Hello!"):
            continue
        role = "model" if item.get("sender") == "assistant" else "user"
        if contents and contents[-1]["role"] == role:
            contents[-1]["parts"][0]["text"] += f"\n{txt}"
        else:
            contents.append({"role": role, "parts": [{"text": txt}]})

    user_turn_text = user_query.strip()
    if result_context:
        user_turn_text = f"Saved scan data: {result_context}\n\nQuestion: {user_turn_text}"

    if contents and contents[-1]["role"] == "user":
        contents[-1]["parts"][0]["text"] += f"\n\n{user_turn_text}"
    else:
        contents.append({"role": "user", "parts": [{"text": user_turn_text}]})

    models_list = [
        'gemini-flash-lite-latest',
        'gemini-3.1-flash-lite',
        'gemini-3-flash-preview',
        'gemini-2.5-flash',
    ]
    last_error = None
    for model_name in models_list:
        url = f"https://generativelanguage.googleapis.com/v1beta/models/{model_name}:generateContent"
        headers = {
            "Content-Type": "application/json",
            "x-goog-api-key": gemini_key
        }
        payload = {
            "systemInstruction": {"parts": [{"text": system_instruction}]},
            "contents": contents,
            "generationConfig": {"temperature": 0.2, "maxOutputTokens": 1024}
        }
        try:
            resp = requests.post(url, headers=headers, json=payload, timeout=25)
            if resp.status_code == 200:
                data = resp.json()
                candidates = data.get("candidates", [])
                if candidates:
                    parts = candidates[0].get("content", {}).get("parts", [])
                    text_parts = [p.get("text", "") for p in parts if isinstance(p, dict) and p.get("text")]
                    if text_parts:
                        text = "\n".join(text_parts).strip()
                        return {"status": "SUCCESS", "reply": text, "answer": text, "provider": f"Google Gemini ({model_name})", "disclaimer": disclaimer}
            elif resp.status_code in [400, 403]:
                if "API_KEY_INVALID" in resp.text or "not valid" in resp.text.lower() or "forbidden" in resp.text.lower():
                    return {"status": "ERROR", "reply": "Gemini API Error: Invalid API key. Please check your GEMINI_API_KEY.", "answer": "Gemini API Error: Invalid API key. Please check your GEMINI_API_KEY.", "provider": "Google Gemini", "disclaimer": disclaimer}
                last_error = f"Gemini API Error HTTP {resp.status_code}"
            elif resp.status_code == 429:
                return {"status": "ERROR", "reply": "Gemini API Error: Quota or rate limit exceeded. Please try again later.", "answer": "Gemini API Error: Quota or rate limit exceeded. Please try again later.", "provider": "Google Gemini", "disclaimer": disclaimer}
            else:
                last_error = f"Gemini API Error HTTP {resp.status_code}"
        except (requests.exceptions.ConnectionError, requests.exceptions.Timeout):
            last_error = "Gemini API Network Error: Unable to reach Google Gemini services. Please check network connectivity."
            continue
        except Exception as e:
            last_error = str(e)

    return {"status": "ERROR", "reply": f"Gemini API request failed: {last_error}", "answer": f"Gemini API request failed: {last_error}", "provider": "Google Gemini", "disclaimer": disclaimer}


if __name__ == "__main__":
    import uvicorn
    uvicorn.run(app, host=HOST, port=PORT)
