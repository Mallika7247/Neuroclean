import os
import tensorflow as tf

def convert_model(model_path="tools/bodypart_training/output/bodypart_model.keras", output_tflite="tools/bodypart_training/output/bodypart_model.tflite"):
    if not os.path.exists(model_path):
        model_path = r"E:\NeuroClean_AI\models\bodypart_model_final.keras"

    if not os.path.exists(model_path):
        print(f"[ERROR] Source Keras model missing at {model_path}")
        return False

    print("=" * 80)
    print("CONVERTING KERAS MODEL TO TFLITE")
    print("=" * 80)
    print(f"Source Model: {model_path}")

    model = tf.keras.models.load_model(model_path)
    converter = tf.lite.TFLiteConverter.from_keras_model(model)
    tflite_model = converter.convert()

    os.makedirs(os.path.dirname(output_tflite), exist_ok=True)
    with open(output_tflite, "wb") as f:
        f.write(tflite_model)

    print(f"[SUCCESS] Saved TFLite model to {output_tflite} ({len(tflite_model):,} bytes)")

    # Inspect generated TFLite model
    interpreter = tf.lite.Interpreter(model_path=output_tflite)
    interpreter.allocate_tensors()
    input_details = interpreter.get_input_details()
    output_details = interpreter.get_output_details()

    inp_shape = input_details[0]['shape'].tolist()
    out_shape = output_details[0]['shape'].tolist()

    print("\nGenerated TFLite Signature Audit:")
    print(f"  Input Shape:  {inp_shape}")
    print(f"  Input DType:  {input_details[0]['dtype']}")
    print(f"  Output Shape: {out_shape}")
    print(f"  Output DType: {output_details[0]['dtype']}")
    print(f"  Output Classes Count: {out_shape[-1]}")

    if out_shape != [1, 5]:
        print("\n[FATAL ERROR] TFLite output shape is not [1, 5]! CONVERSION FAILED.")
        return False
    else:
        print("\n[VERIFIED] TFLite model output shape is valid [1, 5].")
        return True

if __name__ == "__main__":
    convert_model()
