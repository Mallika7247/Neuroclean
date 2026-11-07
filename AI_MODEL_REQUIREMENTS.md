# NeuroClean AI Model Requirements & Integration Specifications

This document defines the exact technical requirements, tensor contracts, preprocessing, postprocessing, and integration methods for all machine learning models supported by NeuroClean.

---

## 🛡️ Medical Safety Disclosure & Disclaimer Standard

All AI model output descriptions, reports, and UI screens MUST include the following mandatory medical safety disclosure:

> **Medical Safety Notice**: *"AI-assisted screening result. This result is intended for medical image support and should be reviewed by a qualified healthcare professional."*

---

## 📑 Model Registry Summary

| Model Identifier | Purpose | Target Modality | Expected File Format | Expected Location |
| :--- | :--- | :--- | :--- | :--- |
| **Model 1** | Image Validation & Modality Classifier | MRI / X-Ray | `.onnx` or `.pt` | `models/classification/` |
| **Model 2** | Body Part Region Classifier | MRI / X-Ray | `.onnx` or `.pt` | `models/body_part/` |
| **Model 3** | Spatial Denoising Filter | MRI / X-Ray | `.onnx` or `.pt` | `models/denoising/` |
| **Model 4** | Tumour / Focal Lesion Detector | Brain MRI / Chest X-Ray | `.onnx` or `.pt` | `models/tumour_detection/` |
| **Model 5** | Tumour Boundary Segmenter | Brain MRI / Chest X-Ray | `.onnx` or `.pt` | `models/tumour_segmentation/` |

---

## 🔬 Model Specifications & Tensor Contracts

### Model 1: Medical Image Validator & Modality Classifier
1. **Model Purpose**: Verifies if an uploaded file is a valid medical scan (MRI vs X-Ray vs Non-medical).
2. **Framework**: ONNX Runtime (`.onnx`) or PyTorch JIT (`.pt` / `.pth`)
3. **Input Shape**: `[1, 1, 256, 256]` (Batch=1, Channel=1 Grayscale, H=256, W=256)
4. **Input Datatype**: `float32` (`np.float32`)
5. **Preprocessing**:
   - Convert RGB/RGBA image to 1-channel luminance grayscale (`L`)
   - Resize to 256x256 using bilinear interpolation
   - Min-Max pixel intensity normalization to range `[0.0, 1.0]`
6. **Output Shape**: `[1, 2]` (Logits / Softmax probabilities for `[MRI, X-Ray]`)
7. **Output Meaning**: Index 0 = Probability of MRI scan, Index 1 = Probability of X-Ray radiograph.
8. **Postprocessing**: `argMax` class selection; threshold >= 0.5 for modality determination.
9. **Expected Model File**: `mri_validator.onnx` or `xray_validator.onnx`
10. **Model Location**: `models/classification/`
11. **Integration Method**: Ingested via `ImageValidatorAdapter` in `ai-service/models/adapters.py`.

---

### Model 2: Anatomical Body Part Region Classifier
1. **Model Purpose**: Automatically classifies anatomical region (Brain, Chest, Spine, Knee, Abdomen).
2. **Framework**: ONNX Runtime (`.onnx`) or PyTorch JIT (`.pt`)
3. **Input Shape**: `[1, 1, 256, 256]`
4. **Input Datatype**: `float32` (`np.float32`)
5. **Preprocessing**:
   - Grayscale conversion
   - Resizing to 256x256
   - Min-Max normalization `[0.0, 1.0]`
6. **Output Shape**: `[1, N]` where N is number of anatomical class labels (e.g. `[Brain, Spine, Knee, Abdomen]`).
7. **Output Meaning**: Multiclass Softmax probability distribution over body parts.
8. **Postprocessing**: ArgMax mapping to human-readable label string and confidence percentage.
9. **Expected Model File**: `mri_bodypart.onnx` or `xray_bodypart.onnx`
10. **Model Location**: `models/body_part/`
11. **Integration Method**: Ingested via `BodyPartClassifierAdapter` in `ai-service/models/adapters.py`.

---

### Model 3: Spatial Denoising Filter Model
1. **Model Purpose**: Removes radiofrequency grain, sensor artifacts, and noise while preserving edge margins.
2. **Framework**: ONNX Runtime (`.onnx`) or PyTorch JIT (`.pt`) (e.g., DnCNN, RED-Net, or UNet Denoiser)
3. **Input Shape**: `[1, 1, 256, 256]`
4. **Input Datatype**: `float32` (`np.float32`)
5. **Preprocessing**:
   - Grayscale conversion
   - Resizing to 256x256
   - Normalization `[0.0, 1.0]`
6. **Output Shape**: `[1, 1, 256, 256]` (Denoised 2D intensity map)
7. **Output Meaning**: Enhanced high-contrast image intensity representation.
8. **Postprocessing**: Rescale `[0.0, 1.0]` back to `[0, 255]` uint8, encode as JPEG/PNG file.
9. **Expected Model File**: `mri_denoiser.onnx` or `xray_denoiser.onnx`
10. **Model Location**: `models/denoising/`
11. **Integration Method**: Ingested via `DenoisingModelAdapter` in `ai-service/models/adapters.py`.

---

### Model 4: Tumour & Focal Lesion Detector
1. **Model Purpose**: Detects presence of hyperintense focal lesions or abnormal masses in target region.
2. **Framework**: ONNX Runtime (`.onnx`) or PyTorch JIT (`.pt`) (e.g. ResNet50, EfficientNet, DenseNet)
3. **Input Shape**: `[1, 1, 256, 256]`
4. **Input Datatype**: `float32` (`np.float32`)
5. **Preprocessing**:
   - Grayscale conversion
   - Resizing to 256x256
   - Mean/Std Z-score normalization or Min-Max `[0.0, 1.0]`
6. **Output Shape**: `[1, 1]` (Sigmoid probability score between 0.0 and 1.0)
7. **Output Meaning**: Probability of lesion/tumour presence.
8. **Postprocessing**:
   - Score >= 0.5 -> `"Tumour Detected"`
   - Score < 0.5 -> `"No Tumour Detected"`
   - Confidence percentage = `score * 100`
9. **Expected Model File**: `brain_mri_tumour_detector.onnx` or `chest_xray_lesion_detector.onnx`
10. **Model Location**: `models/tumour_detection/`
11. **Integration Method**: Ingested via `TumourDetectorAdapter` in `ai-service/models/adapters.py`.

---

### Model 5: Tumour Boundary Segmenter & Localizer
1. **Model Purpose**: Generates pixel-level spatial segmentation mask of detected tumour region.
2. **Framework**: ONNX Runtime (`.onnx`) or PyTorch JIT (`.pt`) (e.g. UNet, Attention UNet, VNet)
3. **Input Shape**: `[1, 1, 256, 256]`
4. **Input Datatype**: `float32` (`np.float32`)
5. **Preprocessing**:
   - Grayscale conversion
   - Resizing to 256x256
   - Min-Max normalization `[0.0, 1.0]`
6. **Output Shape**: `[1, 1, 256, 256]` (2D sigmoid probability segmentation mask)
7. **Output Meaning**: Per-pixel probability of belonging to tumour boundary.
8. **Postprocessing**:
   - Apply binary thresholding at probability >= 0.5
   - If positive mask pixel count > 10, generate high-contrast semi-transparent red RGBA overlay on original scan.
   - Set `localizationAvailable = true` and encode highlighted image as Base64 JPEG.
9. **Expected Model File**: `brain_mri_tumour_segmenter.onnx` or `chest_xray_lesion_segmenter.onnx`
10. **Model Location**: `models/tumour_segmentation/`
11. **Integration Method**: Ingested via `TumourSegmenterAdapter` in `ai-service/models/adapters.py` and postprocessed via `ai-service/postprocessing/segmentation.py`.
