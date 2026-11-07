import os
import glob
import numpy as np
import tensorflow as tf
from PIL import Image

TARGET_CLASSES = ["bone", "brain", "breast", "chest", "skin"]

def test_tflite(tflite_path="tools/bodypart_training/output/bodypart_model.tflite", test_dir=r"E:\NeuroClean_AI\datasets\BodyPart_Dataset\train"):
    if not os.path.exists(tflite_path):
        tflite_path = os.path.join("app", "src", "main", "assets", "bodypart_model.tflite")

    if not os.path.exists(tflite_path):
        print(f"[ERROR] TFLite model file not found at {tflite_path}")
        return

    print("=" * 80)
    print("TESTING CONVERTED TFLITE MODEL ON DATASET IMAGES")
    print("=" * 80)
    print(f"TFLite Model: {tflite_path}")

    interpreter = tf.lite.Interpreter(model_path=tflite_path)
    interpreter.allocate_tensors()
    input_details = interpreter.get_input_details()
    output_details = interpreter.get_output_details()

    test_files = []
    for cls in TARGET_CLASSES:
        cls_dir = os.path.join(test_dir, cls)
        if os.path.exists(cls_dir):
            imgs = [f for f in glob.glob(os.path.join(cls_dir, "*.*")) if f.lower().endswith(('.jpg', '.jpeg', '.png'))][:2]
            for f in imgs:
                test_files.append((cls, f))

    print(f"\n{'Filename':<25} | {'Expected':<10} | {'Predicted':<10} | {'Confidence':<10} | {'Raw Probabilities'}")
    print("-" * 110)

    for expected_cls, img_path in test_files:
        fname = os.path.basename(img_path)
        with Image.open(img_path) as img:
            img_rgb = img.convert('RGB').resize((224, 224), Image.Resampling.BILINEAR)
            img_arr = np.array(img_rgb, dtype=np.float32)

        input_data = np.expand_dims(img_arr, axis=0)
        interpreter.set_tensor(input_details[0]['index'], input_data)
        interpreter.invoke()
        probs = interpreter.get_tensor(output_details[0]['index'])[0]

        pred_idx = np.argmax(probs)
        pred_cls = TARGET_CLASSES[pred_idx]
        conf = float(probs[pred_idx] * 100.0)

        prob_str = "[" + ", ".join([f"{p:.4f}" for p in probs]) + "]"
        print(f"{fname[:24]:<25} | {expected_cls:<10} | {pred_cls:<10} | {conf:>8.2f}% | {prob_str}")

if __name__ == "__main__":
    test_tflite()
