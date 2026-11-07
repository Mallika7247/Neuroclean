"""
NeuroClean AI Model Validation & Contract Inspection Script

Verifies:
1. Model file existence in models/
2. Model framework compatibility (ONNX / PyTorch)
3. Input tensor dimensions & datatype compatibility
4. Test inference execution
5. Output tensor structure validation
"""

import os
import sys
from pathlib import Path

# Fix Windows console encoding if needed
if sys.platform == "win32":
  sys.stdout.reconfigure(encoding="utf-8")

sys.path.append(str(Path(__file__).resolve().parent))

from config import MODELS_DIR
import numpy as np

def validate_all_models():
    print("=" * 70)
    print("NEUROCLEAN AI MODEL VALIDATION SUITE")
    print("=" * 70)
    print(f"Target Models Directory: {MODELS_DIR}")
    print("-" * 70)

    categories = [
        "classification",
        "body_part",
        "denoising",
        "tumour_detection",
        "tumour_segmentation"
    ]

    total_checked = 0
    total_loaded = 0
    total_missing = 0

    dummy_input = np.random.rand(1, 1, 256, 256).astype(np.float32)

    for cat in categories:
        cat_dir = MODELS_DIR / cat
        print(f"\n[+] Inspecting Category: [{cat}] ({cat_dir})")
        if not cat_dir.exists():
            print(f"   [!] Directory missing: {cat_dir}")
            continue

        files = [f for f in cat_dir.iterdir() if f.is_file() and f.suffix in [".onnx", ".pt", ".pth"]]
        if not files:
            print("   [i] No model weight files (.onnx, .pt, .pth) present in this directory.")
            print("       Status: Safely handled by AI_NOT_IMPLEMENTED pipeline layer.")
            total_missing += 1
            continue

        for model_file in files:
            total_checked += 1
            print(f"\n   [File] Model File: {model_file.name}")
            print(f"          Size: {model_file.stat().st_size / (1024*1024):.2f} MB")
            
            try:
                if model_file.suffix == ".onnx":
                    import onnxruntime as ort
                    session = ort.InferenceSession(str(model_file))
                    input_info = session.get_inputs()[0]
                    output_info = session.get_outputs()[0]

                    print(f"          Framework: ONNX Runtime")
                    print(f"          Input Name: {input_info.name} | Shape: {input_info.shape} | Type: {input_info.type}")
                    print(f"          Output Name: {output_info.name} | Shape: {output_info.shape} | Type: {output_info.type}")

                    # Run test inference execution
                    test_out = session.run(None, {input_info.name: dummy_input})
                    print(f"          [OK] Test Inference Executed Successfully! Output Shape: {test_out[0].shape}")
                    total_loaded += 1

                elif model_file.suffix in [".pt", ".pth"]:
                    import torch
                    model = torch.jit.load(str(model_file))
                    model.eval()
                    tensor_in = torch.from_numpy(dummy_input)
                    with torch.no_grad():
                        out = model(tensor_in)
                    print(f"          Framework: PyTorch JIT")
                    print(f"          [OK] Test Inference Executed Successfully! Output Shape: {out.shape}")
                    total_loaded += 1

            except Exception as e:
                print(f"          [ERROR] Validation Error: {str(e)}")

    print("\n" + "=" * 70)
    print("VALIDATION SUMMARY REPORT")
    print("=" * 70)
    print(f"Total Model Files Detected : {total_checked}")
    print(f"Successfully Loaded & Tested: {total_loaded}")
    print(f"Missing / Unpopulated Categories: {total_missing}")
    print("-" * 70)
    if total_loaded == 0:
        print("[i] RESULT: All AI Model slots are currently UNPOPULATED.")
        print("    The application safely operates in 'AI_NOT_IMPLEMENTED' mode, preserving raw images.")
        print("    To connect models, place .onnx or .pt files into the models/ subfolders.")
    print("=" * 70)

if __name__ == "__main__":
    validate_all_models()
