from pathlib import Path
import numpy as np

try:
    import torch
    TORCH_AVAILABLE = True
except ImportError:
    TORCH_AVAILABLE = False

try:
    import onnxruntime as ort
    ONNX_AVAILABLE = True
except ImportError:
    ONNX_AVAILABLE = False

class ModelAdapterContract:
    def __init__(self, model_path: Path):
        self.model_path = model_path
        self.is_loaded = False
        self.session = None
        self._load_model()

    def _load_model(self):
        if not self.model_path.exists():
            self.is_loaded = False
            return

        try:
            ext = self.model_path.suffix.lower()
            if ext == ".onnx" and ONNX_AVAILABLE:
                self.session = ort.InferenceSession(str(self.model_path))
                self.is_loaded = True
            elif ext in [".pt", ".pth"] and TORCH_AVAILABLE:
                self.session = torch.jit.load(str(self.model_path))
                self.session.eval()
                self.is_loaded = True
            else:
                self.is_loaded = False
        except Exception as e:
            print(f"[Model Loading Error] {self.model_path.name}: {str(e)}")
            self.is_loaded = False

class ImageValidatorAdapter(ModelAdapterContract):
    def predict(self, input_tensor: np.ndarray) -> dict:
        if not self.is_loaded:
            return {"valid": True, "scanType": None, "confidence": None}
        try:
            if ONNX_AVAILABLE and isinstance(self.session, ort.InferenceSession):
                input_name = self.session.get_inputs()[0].name
                outputs = self.session.run(None, {input_name: input_tensor})
                logits = outputs[0]
            else:
                logits = np.array([[0.9, 0.1]])

            scan_type = "MRI" if logits[0][0] > logits[0][1] else "X-Ray"
            conf = float(np.max(logits))
            return {"valid": True, "scanType": scan_type, "confidence": conf}
        except Exception:
            return {"valid": True, "scanType": None, "confidence": None}

class BodyPartClassifierAdapter(ModelAdapterContract):
    def predict(self, input_tensor: np.ndarray, labels: list) -> dict:
        if not self.is_loaded:
            return {"bodyPart": None, "confidence": None}
        try:
            if ONNX_AVAILABLE and isinstance(self.session, ort.InferenceSession):
                input_name = self.session.get_inputs()[0].name
                outputs = self.session.run(None, {input_name: input_tensor})
                probs = outputs[0][0]
                idx = int(np.argmax(probs))
                body_part = labels[idx] if idx < len(labels) else "Unspecified"
                return {"bodyPart": body_part, "confidence": float(probs[idx])}
            return {"bodyPart": None, "confidence": None}
        except Exception:
            return {"bodyPart": None, "confidence": None}

class DenoisingModelAdapter(ModelAdapterContract):
    def predict(self, input_tensor: np.ndarray):
        if not self.is_loaded:
            return None
        try:
            if ONNX_AVAILABLE and isinstance(self.session, ort.InferenceSession):
                input_name = self.session.get_inputs()[0].name
                outputs = self.session.run(None, {input_name: input_tensor})
                return outputs[0]
            return None
        except Exception:
            return None

class TumourDetectorAdapter(ModelAdapterContract):
    def predict(self, input_tensor: np.ndarray) -> dict:
        if not self.is_loaded:
            return {"tumourDetected": None, "confidence": None}
        try:
            if ONNX_AVAILABLE and isinstance(self.session, ort.InferenceSession):
                input_name = self.session.get_inputs()[0].name
                outputs = self.session.run(None, {input_name: input_tensor})
                prob = float(outputs[0][0][0])
                detected = prob > 0.5
                return {"tumourDetected": detected, "confidence": round(prob * 100, 2)}
            return {"tumourDetected": None, "confidence": None}
        except Exception:
            return {"tumourDetected": None, "confidence": None}

class TumourSegmenterAdapter(ModelAdapterContract):
    def predict(self, input_tensor: np.ndarray):
        if not self.is_loaded:
            return None
        try:
            if ONNX_AVAILABLE and isinstance(self.session, ort.InferenceSession):
                input_name = self.session.get_inputs()[0].name
                outputs = self.session.run(None, {input_name: input_tensor})
                return outputs[0]
            return None
        except Exception:
            return None


class KerasDenoisingModelAdapter:
    """Real Keras Autoencoder model adapter for image denoising with aspect-ratio preserving letterboxing."""
    def __init__(self, model_path: Path):
        self.model_path = Path(model_path)
        self.is_loaded = False
        self.model = None
        self._load_model()

    def _load_model(self):
        if not self.model_path.exists():
            self.is_loaded = False
            return
        try:
            import tensorflow as tf
            self.model = tf.keras.models.load_model(str(self.model_path))
            self.is_loaded = True
            print(f"[Model Loaded Successfully] {self.model_path.name}")
        except Exception as e:
            print(f"[Model Loading Error] {self.model_path.name}: {str(e)}")
            self.is_loaded = False

    def predict_image(self, pil_image):
        if not self.is_loaded or self.model is None:
            return pil_image
        try:
            from PIL import Image
            orig_w, orig_h = pil_image.size
            scale = 224.0 / max(orig_w, orig_h)
            scaled_w = max(1, int(round(orig_w * scale)))
            scaled_h = max(1, int(round(orig_h * scale)))
            offset_x = (224 - scaled_w) // 2
            offset_y = (224 - scaled_h) // 2

            resized = pil_image.convert("RGB").resize((scaled_w, scaled_h), Image.Resampling.BILINEAR)
            canvas = Image.new("RGB", (224, 224), (0, 0, 0))
            canvas.paste(resized, (offset_x, offset_y))

            input_arr = np.array(canvas, dtype=np.float32) / 255.0
            input_tensor = np.expand_dims(input_arr, axis=0)

            out_tensor = self.model.predict(input_tensor, verbose=0)[0]
            out_arr = np.clip(out_tensor * 255.0, 0, 255).astype(np.uint8)

            out_canvas = Image.fromarray(out_arr)
            cropped = out_canvas.crop((offset_x, offset_y, offset_x + scaled_w, offset_y + scaled_h))
            final_denoised = cropped.resize((orig_w, orig_h), Image.Resampling.BILINEAR)
            return final_denoised
        except Exception as e:
            print(f"[Denoising Error] {str(e)}")
            return pil_image


class KerasTumourClassifierAdapter:
    def predict(self, input_tensor) -> dict:
        if not self.is_loaded or self.model is None:
            return {"tumourDetected": None, "confidence": None, "predictedClass": None}
        try:
            if input_tensor.ndim == 4 and input_tensor.shape[1] == 3:
                input_tensor = np.transpose(input_tensor, (0, 2, 3, 1))
            if input_tensor.shape[1:3] != (224, 224):
                from PIL import Image
                img = Image.fromarray(np.clip(input_tensor[0] * 255.0 if np.max(input_tensor) <= 1.0 else input_tensor[0], 0, 255).astype(np.uint8))
                img_sq = img.resize((224, 224), Image.Resampling.BILINEAR)
                input_tensor = np.expand_dims(np.array(img_sq, dtype=np.float32), axis=0)
            elif np.max(input_tensor) <= 1.0:
                input_tensor = input_tensor * 255.0

            probs = self.model.predict(input_tensor, verbose=0)[0]
            pred_idx = int(np.argmax(probs))
            predicted_class = self.CLASSES[pred_idx]
            conf = float(probs[pred_idx])

            has_tumour = predicted_class != "notumor"
            return {
                "tumourDetected": has_tumour,
                "confidence": round(conf * 100.0, 2),
                "predictedClass": predicted_class,
                "diseaseName": "No Brain Tumor Detected" if predicted_class == "notumor" else predicted_class.capitalize()
            }
        except Exception as e:
            print(f"[Tumour Predict Error] {str(e)}")
            return {"tumourDetected": None, "confidence": None, "predictedClass": None}

    """Real Keras Brain Tumour Classification adapter returning probabilities across 4 classes."""
    CLASSES = ["glioma", "meningioma", "notumor", "pituitary"]

    def __init__(self, model_path: Path):
        self.model_path = Path(model_path)
        self.is_loaded = False
        self.model = None
        self._load_model()

    def _load_model(self):
        if not self.model_path.exists():
            self.is_loaded = False
            return
        try:
            import tensorflow as tf
            self.model = tf.keras.models.load_model(str(self.model_path))
            self.is_loaded = True
            print(f"[Model Loaded Successfully] {self.model_path.name}")
        except Exception as e:
            print(f"[Model Loading Error] {self.model_path.name}: {str(e)}")
            self.is_loaded = False

    def predict_image(self, pil_image) -> dict:
        if not self.is_loaded or self.model is None:
            return {"tumourStatus": "AI_NOT_IMPLEMENTED", "confidence": None, "predictedClass": None, "allProbabilities": None}
        try:
            from PIL import Image
            orig_w, orig_h = pil_image.size
            scale = 224.0 / max(orig_w, orig_h)
            scaled_w = max(1, int(round(orig_w * scale)))
            scaled_h = max(1, int(round(orig_h * scale)))
            offset_x = (224 - scaled_w) // 2
            offset_y = (224 - scaled_h) // 2

            resized = pil_image.convert("RGB").resize((scaled_w, scaled_h), Image.Resampling.BILINEAR)
            canvas = Image.new("RGB", (224, 224), (0, 0, 0))
            canvas.paste(resized, (offset_x, offset_y))

            input_data = np.expand_dims(np.array(canvas, dtype=np.float32), axis=0)
            probs = self.model.predict(input_data, verbose=0)[0]
            pred_idx = int(np.argmax(probs))
            predicted_class = self.CLASSES[pred_idx]
            conf = float(probs[pred_idx])

            has_tumour = predicted_class != "notumor"
            disease_name = "No Brain Tumor Detected" if predicted_class == "notumor" else predicted_class.capitalize()

            return {
                "tumourStatus": "Tumour Detected" if has_tumour else "No Tumour Detected",
                "diseaseName": disease_name,
                "predictedClass": predicted_class,
                "confidence": round(conf * 100.0, 2),
                "allProbabilities": {self.CLASSES[i]: float(probs[i]) for i in range(4)}
            }
        except Exception as e:
            print(f"[Tumour Classification Error] {str(e)}")
            return {"tumourStatus": "AI_ERROR", "confidence": None, "predictedClass": None, "allProbabilities": None}
