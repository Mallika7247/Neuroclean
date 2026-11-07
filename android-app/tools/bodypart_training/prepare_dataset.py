import os
import glob
from PIL import Image

TARGET_CLASSES = ["bone", "brain", "breast", "chest", "skin"]

def prepare_dataset(dataset_dir=r"E:\NeuroClean_AI\datasets\BodyPart_Dataset\train", output_dir="tools/bodypart_training/output"):
    os.makedirs(output_dir, exist_ok=True)
    print("=" * 80)
    print("NEUROCLEAN DATASET PREPARATION & AUDIT")
    print("=" * 80)
    print(f"Dataset Root: {dataset_dir}")
    print(f"Target Classes ({len(TARGET_CLASSES)}): {TARGET_CLASSES}")
    print("-" * 80)

    if not os.path.exists(dataset_dir):
        print(f"[ERROR] Dataset directory does not exist: {dataset_dir}")
        return False

    counts = {}
    corrupted_cnt = 0

    for cls_name in TARGET_CLASSES:
        cls_dir = os.path.join(dataset_dir, cls_name)
        if not os.path.exists(cls_dir):
            print(f"[ERROR] Missing class folder: {cls_name}")
            counts[cls_name] = 0
            continue

        files = [f for f in glob.glob(os.path.join(cls_dir, "**", "*.*"), recursive=True) 
                 if f.lower().endswith(('.jpg', '.jpeg', '.png'))]
        
        valid_files = 0
        for f in files:
            try:
                with Image.open(f) as img:
                    img.verify()
                valid_files += 1
            except Exception:
                corrupted_cnt += 1
        
        counts[cls_name] = valid_files

    print("\nClass Counts:")
    for cls_name in TARGET_CLASSES:
        print(f"  {cls_name:<10}: {counts[cls_name]:>6} images")

    print(f"\nCorrupted Images Found: {corrupted_cnt}")

    # Check if any class has 0 images
    missing = [c for c, count in counts.items() if count == 0]
    if missing:
        print(f"\n[FATAL ERROR] Insufficient or missing data for classes: {missing}")
        return False

    # Generate labels.txt mapping exact class index to label name
    labels_file = os.path.join(output_dir, "labels.txt")
    sorted_classes = sorted(TARGET_CLASSES)  # Alphabetical index ordering matching Keras flow_from_directory
    with open(labels_file, "w", encoding="utf-8") as f:
        for idx, cls_name in enumerate(sorted_classes):
            f.write(f"{idx}={cls_name}\n")

    print(f"\n[SUCCESS] Dataset preparation complete.")
    print(f"Generated Label Map ({labels_file}):")
    for idx, cls_name in enumerate(sorted_classes):
        print(f"  Index {idx} -> {cls_name}")

    return True

if __name__ == "__main__":
    prepare_dataset()
