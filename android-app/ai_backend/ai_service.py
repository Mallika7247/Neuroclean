import os
import cv2
import base64
import numpy as np
from flask import Flask, request, jsonify
from tumour_localization_service import TumourLocalizationService
from ai_assistant_service import AIAssistantService

app = Flask(__name__)

# Initialize localization service & AI assistant service
localization_service = None
assistant_service = AIAssistantService()

try:
    localization_service = TumourLocalizationService(r"E:\NeuroClean_AI\models\brain_tumor_model.keras")
    print("[AI Microservice] TumourLocalizationService initialized successfully.")
except Exception as e:
    print(f"[AI Microservice] Warning: Failed to load TumourLocalizationService: {e}")

def decode_image_from_request(req):
    """
    Decodes incoming image from raw file upload or Base64 string.
    Returns RGB image array (numpy mat).
    """
    if 'image' in req.files:
        file = req.files['image']
        img_bytes = file.read()
        nparr = np.frombuffer(img_bytes, np.uint8)
        img_bgr = cv2.imdecode(nparr, cv2.IMREAD_COLOR)
        if img_bgr is not None:
            return cv2.cvtColor(img_bgr, cv2.COLOR_BGR2RGB)
    
    data = req.get_json(silent=True)
    if data and 'image_base64' in data:
        b64_str = data['image_base64']
        if ',' in b64_str:
            b64_str = b64_str.split(',', 1)[1]
        img_bytes = base64.b64decode(b64_str)
        nparr = np.frombuffer(img_bytes, np.uint8)
        img_bgr = cv2.imdecode(nparr, cv2.IMREAD_COLOR)
        if img_bgr is not None:
            return cv2.cvtColor(img_bgr, cv2.COLOR_BGR2RGB)
            
    return None

@app.route('/health', methods=['GET'])
def health():
    return jsonify({
        "status": "ONLINE",
        "service": "NeuroClean AI Microservice",
        "gradcam_supported": localization_service is not None,
        "assistant_active": True,
        "model": "brain_tumor_model.keras"
    })

@app.route('/localize', methods=['POST'])
def localize():
    if localization_service is None:
        return jsonify({
            "localizationStatus": "NOT_AVAILABLE",
            "explanation": "Tumour localization is not available with the current classification model."
        }), 503

    body_part = request.form.get('body_part') or request.form.get('bodyPart', 'Brain')
    scan_type = request.form.get('scan_type') or request.form.get('scanType', 'MRI')
    if request.is_json:
        data = request.get_json() or {}
        body_part = data.get('body_part') or data.get('bodyPart', body_part)
        scan_type = data.get('scan_type') or data.get('scanType', scan_type)

    image_rgb = decode_image_from_request(request)
    if image_rgb is None:
        return jsonify({"error": "Invalid or missing image file/base64"}), 400

    result = localization_service.localize(image_rgb, body_part=body_part, scan_type=scan_type)
    return jsonify(result)

@app.route('/predict', methods=['POST'])
def predict():
    if localization_service is None:
        return jsonify({"error": "AI model not loaded"}), 503

    body_part = request.form.get('body_part') or request.form.get('bodyPart', 'Brain')
    scan_type = request.form.get('scan_type') or request.form.get('scanType', 'MRI')
    if request.is_json:
        data = request.get_json() or {}
        body_part = data.get('body_part') or data.get('bodyPart', body_part)
        scan_type = data.get('scan_type') or data.get('scanType', scan_type)

    image_rgb = decode_image_from_request(request)
    if image_rgb is None:
        return jsonify({"error": "Invalid or missing image file/base64"}), 400

    result = localization_service.localize(image_rgb, body_part=body_part, scan_type=scan_type)
    return jsonify({
        "prediction": result.get("targetClass", "UNKNOWN"),
        "confidence": result.get("targetConfidence", 0.0),
        "localization": result,
        **result
    })

@app.route('/api/ai/assistant', methods=['POST'])
@app.route('/assistant', methods=['POST'])
def assistant_chat():
    """
    Step 5: NeuroClean AI Assistant Endpoint
    """
    data = request.get_json(silent=True) or {}
    message = data.get("message") or request.form.get("message")
    
    if not message:
        return jsonify({
            "status": "ERROR",
            "reply": "Message cannot be empty. Please ask a valid question.",
            "provider": "Validation"
        }), 400

    history = data.get("conversationHistory") or []
    result_context = data.get("resultContext") or {}

    response_data = assistant_service.generate_response(
        user_message=message,
        conversation_history=history,
        result_context=result_context
    )
    return jsonify(response_data)

if __name__ == '__main__':
    port = int(os.environ.get("PORT", 5000))
    print(f"[AI Microservice] Running on http://127.0.0.1:{port}")
    app.run(host='0.0.0.0', port=port, debug=False)
