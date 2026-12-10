# NeuroClean AI Python Service

Python microservice providing **FastAPI** endpoints for medical image preprocessing, anatomical classification, neural denoising filter, and tumour segmentation localization.

## Project Structure

```
ai-service/
├── app/
│   ├── models/            # Model runtime adapters (ONNX & PyTorch loaders)
│   ├── preprocessing/     # 1-channel grayscale conversion, bilinear resize & min-max normalization
│   ├── inference/         # Pipeline execution runner
│   ├── postprocessing/    # Segmentation mask overlay & alpha blend generator
│   └── main.py            # FastAPI REST application routes (/predict, /health)
├── requirements.txt       # Python dependencies
├── app.py                 # Application launcher entry point
└── README.md
```

## Setup & Running Instructions

### 1. Environment Setup
Create a Python 3.10+ virtual environment:
```bash
cd ai-service
python -m venv venv
```

Activate environment:
* **Windows PowerShell**: `.\venv\Scripts\Activate.ps1`
* **Linux / macOS**: `source venv/bin/activate`

### 2. Install Dependencies
```bash
pip install -r requirements.txt
```

### 3. Launch AI Service Server
```bash
python server.py
```
Or with Uvicorn directly:
```bash
uvicorn app.main:app --host 0.0.0.0 --port 8000 --reload
```

The AI microservice will run at `http://localhost:8000`. Test health status at `http://localhost:8000/`.
