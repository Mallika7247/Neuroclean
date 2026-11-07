import os
import numpy as np
import tensorflow as tf
from sklearn.metrics import classification_report, confusion_matrix

TARGET_CLASSES = ["bone", "brain", "breast", "chest", "skin"]

def evaluate_model(model_path="tools/bodypart_training/output/bodypart_model.keras", val_dir=r"E:\NeuroClean_AI\datasets\BodyPart_Dataset\val_split"):
    if not os.path.exists(model_path):
        model_path = r"E:\NeuroClean_AI\models\bodypart_model_final.keras"

    if not os.path.exists(model_path):
        print(f"[ERROR] Trained Keras model not found at {model_path}")
        return

    print("=" * 80)
    print("EVALUATING KERAS BODYPART CLASSIFIER MODEL")
    print("=" * 80)
    print(f"Loading Keras Model: {model_path}")

    model = tf.keras.models.load_model(model_path)

    val_datagen = tf.keras.preprocessing.image.ImageDataGenerator()
    val_generator = val_datagen.flow_from_directory(
        val_dir,
        target_size=(224, 224),
        batch_size=32,
        class_mode='categorical',
        classes=TARGET_CLASSES,
        shuffle=False
    )

    preds = model.predict(val_generator)
    y_pred = np.argmax(preds, axis=1)
    y_true = val_generator.classes

    clf_report = classification_report(y_true, y_pred, target_names=TARGET_CLASSES)
    cm = confusion_matrix(y_true, y_pred)

    lines = []
    lines.append("====================================================================================================")
    lines.append("NEUROCLEAN BODYPART CLASSIFIER EVALUATION REPORT")
    lines.append("====================================================================================================")
    lines.append(f"Model File: {model_path}")
    lines.append(f"Validation Samples: {len(y_true)}")
    lines.append("====================================================================================================\n")
    lines.append("Classification Report:")
    lines.append(clf_report)
    lines.append("\nConfusion Matrix:")
    lines.append(str(cm))

    report_path = "tools/bodypart_training/bodypart_evaluation.txt"
    with open(report_path, "w", encoding="utf-8") as f:
        f.write("\n".join(lines))

    print("\n" + "\n".join(lines))
    print(f"\n[INFO] Evaluation report saved to {report_path}")

if __name__ == "__main__":
    evaluate_model()
