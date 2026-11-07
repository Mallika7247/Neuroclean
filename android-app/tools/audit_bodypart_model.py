import os
import tensorflow as tf

def audit_model():
    tflite_path = os.path.join("app", "src", "main", "assets", "bodypart_model.tflite")
    if not os.path.exists(tflite_path):
        print(f"[ERROR] Model file missing: {tflite_path}")
        return

    interpreter = tf.lite.Interpreter(model_path=tflite_path)
    interpreter.allocate_tensors()
    
    input_details = interpreter.get_input_details()
    output_details = interpreter.get_output_details()

    inp = input_details[0]
    out = output_details[0]

    print("# MODEL AUDIT")
    print(f"Input shape: {inp['shape'].tolist()}")
    print(f"Input dtype: {inp['dtype']}")
    print(f"Input quantization: scale={inp['quantization_parameters']['scales']}, zero_point={inp['quantization_parameters']['zero_points']}")
    print(f"Input name: {inp['name']}")
    
    print(f"Output shape: {out['shape'].tolist()}")
    print(f"Output dtype: {out['dtype']}")
    print(f"Output quantization: scale={out['quantization_parameters']['scales']}, zero_point={out['quantization_parameters']['zero_points']}")
    print(f"Output name: {out['name']}")
    
    num_classes = out['shape'][-1]
    print(f"Number of output values: {num_classes}")

    if num_classes != 5:
        print("\nMODEL DOES NOT HAVE 5-CLASS OUTPUT")
    else:
        print("\nMODEL HAS 5-CLASS OUTPUT TENSOR SIGNATURE")

if __name__ == "__main__":
    audit_model()
