import os
import glob
import numpy as np
import tensorflow as tf
from PIL import Image

def run_diagnostic():
    tflite_path = os.path.join("app", "src", "main", "assets", "bodypart_model.tflite")
    if not os.path.exists(tflite_path):
        print(f"[ERROR] TFLite model missing at {tflite_path}")
        return

    interpreter = tf.lite.Interpreter(model_path=tflite_path)
    interpreter.allocate_tensors()
    input_details = interpreter.get_input_details()
    output_details = interpreter.get_output_details()

    classes = ["bone", "brain", "breast", "chest", "skin"]
    train_dir = r"E:\NeuroClean_AI\datasets\BodyPart_Dataset\train"
    
    test_samples = []
    for cls_name in classes:
        cls_dir = os.path.join(train_dir, cls_name)
        if os.path.exists(cls_dir):
            files = [f for f in glob.glob(os.path.join(cls_dir, "*.*")) if f.lower().endswith(('.jpg', '.jpeg', '.png'))][:5]
            for f in files:
                test_samples.append((cls_name, f))

    report_lines = []
    def log(msg=""):
        print(msg)
        report_lines.append(msg)

    log("====================================================================================================")
    log("NEUROCLEAN BODYPART MODEL DIRECT TFLITE DIAGNOSTIC REPORT")
    log("====================================================================================================")
    log(f"TFLite Model File: {tflite_path}")
    log(f"Classes evaluated ({len(classes)}): {classes}")
    log(f"Total Test Samples: {len(test_samples)}")
    log("====================================================================================================\n")

    # 1. Evaluate with Raw Float Inputs [0.0, 255.0] (Expected for bodypart_model.tflite)
    log("--- EVALUATION 1: Raw Float Inputs [0.0, 255.0] ---")
    log(f"{'Filename':<25} | {'Expected':<10} | {'Predicted':<10} | {'Confidence':<10} | {'Raw Probabilities [bone, brain, breast, chest, skin]'}")
    log("-" * 110)

    y_true = []
    y_pred = []
    confidences = []

    matrix = {c_true: {c_pred: 0 for c_pred in classes} for c_true in classes}

    for expected_cls, img_path in test_samples:
        fname = os.path.basename(img_path)
        with Image.open(img_path) as img:
            img_rgb = img.convert('RGB').resize((224, 224), Image.Resampling.BILINEAR)
            img_arr = np.array(img_rgb, dtype=np.float32)

        input_data = np.expand_dims(img_arr, axis=0)
        interpreter.set_tensor(input_details[0]['index'], input_data)
        interpreter.invoke()
        probs = interpreter.get_tensor(output_details[0]['index'])[0]

        pred_idx = np.argmax(probs)
        pred_cls = classes[pred_idx]
        conf = float(probs[pred_idx] * 100.0)

        y_true.append(expected_cls)
        y_pred.append(pred_cls)
        confidences.append(conf)
        matrix[expected_cls][pred_cls] += 1

        prob_str = "[" + ", ".join([f"{p:.4f}" for p in probs]) + "]"
        log(f"{fname[:24]:<25} | {expected_cls:<10} | {pred_cls:<10} | {conf:>8.2f}% | {prob_str}")

    correct_cnt = sum(1 for t, p in zip(y_true, y_pred) if t == p)
    accuracy = (correct_cnt / len(y_true)) * 100.0 if y_true else 0.0
    avg_conf = np.mean(confidences) if confidences else 0.0

    log("\n--- ACCURACY & CONFUSION MATRIX ([0.0, 255.0] Input) ---")
    log(f"Total Correct: {correct_cnt} / {len(y_true)}")
    log(f"Overall Accuracy: {accuracy:.2f}%")
    log(f"Average Confidence: {avg_conf:.2f}%")
    log("\nConfusion Matrix:")
    log(f"{'Actual \\ Pred':<15} | " + " | ".join([f"{c:>8}" for c in classes]))
    log("-" * 65)
    for c_true in classes:
        row_str = " | ".join([f"{matrix[c_true][c_pred]:>8}" for c_pred in classes])
        log(f"{c_true:<15} | {row_str}")

    log("\nPer-Class Accuracy:")
    for c in classes:
        c_tot = sum(1 for t in y_true if t == c)
        c_corr = matrix[c][c]
        c_acc = (c_corr / c_tot * 100.0) if c_tot > 0 else 0.0
        log(f"  {c:<10}: {c_corr}/{c_tot} ({c_acc:.2f}%)")

    # 2. Evaluate with Normalized Inputs [0.0, 1.0] (Old Buggy Android Preprocessing)
    log("\n\n--- EVALUATION 2: Normalized Float Inputs [0.0, 1.0] (Old Buggy Preprocessing) ---")
    log(f"{'Filename':<25} | {'Expected':<10} | {'Predicted':<10} | {'Confidence':<10} | {'Raw Probabilities [bone, brain, breast, chest, skin]'}")
    log("-" * 110)

    y_true_b = []
    y_pred_b = []
    for expected_cls, img_path in test_samples:
        fname = os.path.basename(img_path)
        with Image.open(img_path) as img:
            img_rgb = img.convert('RGB').resize((224, 224), Image.Resampling.BILINEAR)
            img_arr = np.array(img_rgb, dtype=np.float32) / 255.0

        input_data = np.expand_dims(img_arr, axis=0)
        interpreter.set_tensor(input_details[0]['index'], input_data)
        interpreter.invoke()
        probs = interpreter.get_tensor(output_details[0]['index'])[0]

        pred_idx = np.argmax(probs)
        pred_cls = classes[pred_idx]
        conf = float(probs[pred_idx] * 100.0)

        y_true_b.append(expected_cls)
        y_pred_b.append(pred_cls)

        prob_str = "[" + ", ".join([f"{p:.4f}" for p in probs]) + "]"
        log(f"{fname[:24]:<25} | {expected_cls:<10} | {pred_cls:<10} | {conf:>8.2f}% | {prob_str}")

    correct_b = sum(1 for t, p in zip(y_true_b, y_pred_b) if t == p)
    acc_b = (correct_b / len(y_true_b)) * 100.0 if y_true_b else 0.0
    log(f"\nOverall Accuracy under [0.0, 1.0] Normalization: {acc_b:.2f}% ({correct_b}/{len(y_true_b)})")

    # Save to report file
    report_file = os.path.join("tools", "bodypart_diagnostic_report.txt")
    with open(report_file, "w", encoding="utf-8") as f:
        f.write("\n".join(report_lines))
    print(f"\n[INFO] Diagnostic report saved to {report_file}")

if __name__ == "__main__":
    run_diagnostic()
