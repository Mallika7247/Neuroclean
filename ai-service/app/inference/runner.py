import numpy as np
from typing import Dict, Any

class InferenceRunner:
    """Orchestrates ML inference execution across connected adapters."""
    def __init__(self, adapters: Dict[str, Any]):
        self.adapters = adapters

    def run_pipeline(self, input_tensor: np.ndarray, scan_type: str, body_part: str) -> Dict[str, Any]:
        results = {
            "scanType": scan_type,
            "bodyPart": body_part,
            "bodyPartConfidence": None,
            "denoisedImage": None,
            "tumourStatus": "AI_NOT_IMPLEMENTED",
            "tumourConfidence": None,
        }

        # 1. Body part classification
        adapter_key = "mri_bodypart" if scan_type == "MRI" else "xray_bodypart"
        if adapter_key in self.adapters and self.adapters[adapter_key].is_loaded:
            labels = ["Brain", "Spine", "Knee", "Abdomen"] if scan_type == "MRI" else ["Chest", "Knee", "Abdomen"]
            bp_res = self.adapters[adapter_key].predict(input_tensor, labels)
            if bp_res.get("bodyPart"):
                results["bodyPart"] = bp_res["bodyPart"]
                results["bodyPartConfidence"] = bp_res["confidence"]

        # 2. Tumour detection
        det_adapter = self.adapters.get("brain_tumour_detector")
        if results["bodyPart"] == "Brain" and det_adapter and det_adapter.is_loaded:
            det_res = det_adapter.predict(input_tensor)
            if det_res.get("tumourDetected") is not None:
                results["tumourStatus"] = "Tumour Detected" if det_res["tumourDetected"] else "No Tumour Detected"
                results["tumourConfidence"] = det_res["confidence"]

        return results
