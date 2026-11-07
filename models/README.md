# NeuroClean AI Models Directory

This directory is the designated storage location for all PyTorch (`.pt`, `.pth`), ONNX (`.onnx`), and TorchScript AI/ML weights used by the NeuroClean AI Processing Pipeline.

---

## 📂 Directory Structure & Expected Model Locations

```
models/
├── classification/          # General medical image validation models
├── body_part/               # Anatomical region classification models (Brain, Chest, Spine, Knee, Abdomen)
│   ├── mri_bodypart.onnx
│   └── xray_bodypart.onnx
├── denoising/               # Spatial medical image noise reduction models
│   ├── mri_denoiser.onnx
│   └── xray_denoiser.onnx
├── tumour_detection/        # Anomaly / Tumour classification models
│   ├── brain_mri_tumour_detector.onnx
│   └── chest_xray_lesion_detector.onnx
└── tumour_segmentation/     # Tumour boundary localization & segmentation mask models
    ├── brain_mri_tumour_segmenter.onnx
    └── chest_xray_lesion_segmenter.onnx
```

---

## 📋 Model Placement Instructions

To connect a new trained model to NeuroClean:
1. Export your trained model in **ONNX** (`.onnx`) or **PyTorch** (`.pt`/`.pth`) format.
2. Place the model file in the corresponding subfolder listed above.
3. Update `backend/ai/modelConfig.js` or `ai-service/config.py` with the filename.
4. Run `python ai-service/validate_models.py` to verify tensor shapes, preprocessing compatibility, and inference output contracts.

> **Note**: Do NOT place fake dummy files here. If a model file is missing, NeuroClean safely flags the processing status as `AI_NOT_IMPLEMENTED` and preserves raw scan uploads without fabricating false diagnostic results.
