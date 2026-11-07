# NeuroClean Self-Contained Body-Part Training & Diagnostic Pipeline

This directory (`tools/bodypart_training/`) contains the complete, self-contained Python training and evaluation pipeline for the **NeuroClean 5-Class Body-Part Classifier** (`bodypart_model.tflite`).

---

## Target Output Classes (5 Classes)
1. `bone` (Skeletal X-Rays / Hand / Arm / Wrist)
2. `brain` (Brain MRI Scans)
3. `breast` (Mammograms / Breast Scans)
4. `chest` (Chest X-Rays)
5. `skin` (Dermatological Photos)

---

## Step-by-Step Execution Guide

### Step 1: Install Dependencies
```bash
python3.12 -m pip install -r tools/bodypart_training/requirements.txt
```

### Step 2: Audit and Prepare Dataset
Scans the dataset directory, validates image integrity across all 5 classes, and generates `tools/bodypart_training/output/labels.txt`:
```bash
python3.12 tools/bodypart_training/prepare_dataset.py
```

### Step 3: Train Body-Part Keras Model
Trains a 5-class MobileNetV2 transfer learning model with data augmentation:
```bash
python3.12 tools/bodypart_training/train_bodypart_model.py
```
*Output Model*: `tools/bodypart_training/output/bodypart_model.keras`

### Step 4: Evaluate Keras Model
Generates full test accuracy, per-class precision, recall, F1 score, and confusion matrix:
```bash
python3.12 tools/bodypart_training/evaluate_bodypart_model.py
```
*Output Report*: `tools/bodypart_training/bodypart_evaluation.txt`

### Step 5: Convert to TFLite Format
Converts the trained Keras model into `bodypart_model.tflite` and verifies the input `[1, 224, 224, 3]` and output `[1, 5]` signature:
```bash
python3.12 tools/bodypart_training/convert_to_tflite.py
```
*Output Model*: `tools/bodypart_training/output/bodypart_model.tflite`

### Step 6: Validate Converted TFLite Model
Tests the converted `bodypart_model.tflite` directly against real dataset images:
```bash
python3.12 tools/bodypart_training/test_tflite_model.py
```

---

## Standalone Diagnostic Audit Scripts

- `python3.12 tools/audit_bodypart_model.py`: Inspects input/output shapes, dtypes, and tensor signatures of `bodypart_model.tflite`.
- `python3.12 tools/test_bodypart_model.py`: Runs direct TFLite diagnostic inference across 25 real dataset images and generates `tools/bodypart_diagnostic_report.txt`.
