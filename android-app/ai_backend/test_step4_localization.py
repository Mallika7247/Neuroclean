import os
import cv2
import numpy as np
from tumour_localization_service import TumourLocalizationService

def run_tests():
    print("==================================================")
    print("      NEUROCLEAN STEP 4 LOCALIZATION AUDIT        ")
    print("==================================================")

    service = TumourLocalizationService(r"E:\NeuroClean_AI\models\brain_tumor_model.keras")

    dataset_base = r"E:\NeuroClean_AI\datasets\brain\Testing"
    test_cases = [
        ("glioma", "BRAIN", True),
        ("meningioma", "BRAIN", True),
        ("pituitary", "BRAIN", True),
        ("notumor", "BRAIN", False),
        ("glioma", "CHEST", False) # Non-brain protection test
    ]

    all_passed = True

    for category, body_part, expect_heatmap in test_cases:
        cat_dir = os.path.join(dataset_base, category)
        if not os.path.exists(cat_dir):
            print(f"[SKIP] Directory not found: {cat_dir}")
            continue

        files = [f for f in os.listdir(cat_dir) if f.endswith(('.jpg', '.png', '.jpeg'))]
        if not files:
            print(f"[SKIP] No images found in {cat_dir}")
            continue

        sample_path = os.path.join(cat_dir, files[0])
        img_bgr = cv2.imread(sample_path)
        if img_bgr is None:
            print(f"[FAIL] Could not load image {sample_path}")
            all_passed = False
            continue

        img_rgb = cv2.cvtColor(img_bgr, cv2.COLOR_BGR2RGB)

        result = service.localize(img_rgb, body_part=body_part)

        status = result["localizationStatus"]
        method = result["localizationMethod"]
        target_class = result["targetClass"]
        confidence = result["targetConfidence"]
        has_heatmap = result["heatmapImage"] is not None
        has_overlay = result["overlayImage"] is not None

        print(f"\n--- TEST: Category={category.upper()} | BodyPart={body_part} ---")
        print(f"File: {files[0]}")
        print(f"Status: {status}")
        print(f"Method: {method}")
        print(f"Target Class: {target_class} ({confidence:.2f}%)")
        print(f"Heatmap Generated: {has_heatmap}")
        print(f"Overlay Generated: {has_overlay}")
        print(f"Explanation: {result['explanation']}")

        if expect_heatmap:
            if status == "GRAD_CAM" and has_heatmap and has_overlay:
                print(">>> VERIFICATION: PASSED (Real Grad-CAM produced)")
            else:
                print(">>> VERIFICATION: FAILED (Expected Grad-CAM output)")
                all_passed = False
        else:
            if status == "NOT_APPLICABLE" and not has_heatmap and not has_overlay:
                print(">>> VERIFICATION: PASSED (Correctly suppressed localization)")
            else:
                print(">>> VERIFICATION: FAILED (Localization should be suppressed)")
                all_passed = False

    print("\n==================================================")
    if all_passed:
        print("  ALL STEP 4 LOCALIZATION TESTS PASSED SUCCESSFULLY! ")
    else:
        print("  SOME TESTS FAILED - REVIEW LOG ABOVE! ")
    print("==================================================")

if __name__ == '__main__':
    run_tests()
