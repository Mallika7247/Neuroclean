import os
import glob
import numpy as np
import tensorflow as tf
from PIL import Image

def run_50_test():
    tflite_path = os.path.join("app", "src", "main", "assets", "bodypart_model.tflite")
    interpreter = tf.lite.Interpreter(model_path=tflite_path)
    interpreter.allocate_tensors()
    input_details = interpreter.get_input_details()
    output_details = interpreter.get_output_details()

    classes = ["bone", "brain", "breast", "chest", "skin"]
    train_dir = r"E:\NeuroClean_AI\datasets\BodyPart_Dataset\train"

    results_per_class = {c: {"correct": 0, "total": 0} for c in classes}
    
    print("====================================================================================================")
    print("ACTUAL TFLITE PREDICTIONS (10 IMAGES PER CLASS = 50 IMAGES TOTAL)")
    print("====================================================================================================\n")

    for cls in classes:
        cls_dir = os.path.join(train_dir, cls)
        files = [f for f in glob.glob(os.path.join(cls_dir, "*.*")) if f.lower().endswith(('.jpg', '.jpeg', '.png'))][:10]
        
        print(f"--- CLASS: {cls.upper()} ({len(files)} test images) ---")
        print(f"{'Filename':<25} | {'Expected':<10} | {'Predicted':<10} | {'Confidence':<10} | {'Raw Probabilities [bone, brain, breast, chest, skin]'}")
        print("-" * 110)

        for img_path in files:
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

            results_per_class[cls]["total"] += 1
            if pred_cls == cls:
                results_per_class[cls]["correct"] += 1

            prob_str = "[" + ", ".join([f"{p:.4f}" for p in probs]) + "]"
            print(f"{fname[:24]:<25} | {cls:<10} | {pred_cls:<10} | {conf:>8.2f}% | {prob_str}")
        print()

    print("====================================================================================================")
    print("ACCURACY SUMMARY (50 TEST IMAGES)")
    print("====================================================================================================")
    total_correct = 0
    total_samples = 0
    for cls in classes:
        c = results_per_class[cls]["correct"]
        t = results_per_class[cls]["total"]
        acc = (c / t * 100.0) if t > 0 else 0.0
        total_correct += c
        total_samples += t
        print(f"{cls:<10} accuracy: {acc:.2f}% ({c}/{t})")

    total_acc = (total_correct / total_samples * 100.0) if total_samples > 0 else 0.0
    print("-" * 50)
    print(f"TOTAL ACCURACY   : {total_acc:.2f}% ({total_correct}/{total_samples})")
    print("====================================================================================================")

if __name__ == "__main__":
    run_50_test()
