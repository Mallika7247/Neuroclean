# NeuroClean: AI-Powered Medical Image Processing & Clinical Workstation System

NeuroClean is an enterprise medical image enhancement and screening system designed to assist healthcare professionals in processing, denoising, and analyzing **MRI** and **X-Ray** scans.

> **IMPORTANT**: NeuroClean features **TWO COMPLETELY SEPARATE FRONTEND APPLICATIONS** (Native Android App and React Web App) with independent source code, separate build systems, and separate deployment processes. They share the same robust Node.js Backend API and Python AI Service.

---

## 🏗️ Final Project Architecture

```
NeuroClean/
│
├── android-app/          # Native Android Application (Kotlin, Jetpack Compose, Material 3)
│   ├── app/
│   │   └── src/
│   │       ├── main/
│   │       │   ├── java/com/neuroclean/app/
│   │       │   │   ├── ui/screens/        # 12 separate Screen composables
│   │       │   │   ├── ui/components/     # UI Header, BottomNav, StatCard, ScanCard
│   │       │   │   ├── ui/theme/          # Medical design tokens (Colors, Theme)
│   │       │   │   ├── navigation/        # Screen routes & NavGraph
│   │       │   │   ├── data/              # ApiService, RetrofitClient, DTO models
│   │       │   │   └── utils/             # SessionManager
│   │       │   ├── res/
│   │       │   └── AndroidManifest.xml
│   │       ├── test/                      # Unit tests
│   │       └── androidTest/               # Android UI instrumented tests
│   ├── build.gradle.kts
│   ├── settings.gradle.kts
│   └── README.md
│
├── web-app/              # Web Workstation Application (React 18, TypeScript, Vite)
│   ├── src/
│   │   ├── components/    # Navbar, Sidebar, BottomNav, Cards
│   │   ├── pages/         # 11 distinct workstation page views
│   │   ├── services/      # REST API & Auth services (api.ts, authService.ts, scanService.ts)
│   │   ├── models/        # TypeScript interfaces & domain schemas
│   │   ├── hooks/         # Custom hooks (useAuth, useScans)
│   │   └── utils/         # Formatters & Local storage helpers
│   ├── public/            # Web manifest & icons
│   ├── package.json
│   ├── tsconfig.json
│   └── README.md
│
├── backend/              # Node.js + Express REST API Server
│   ├── src/
│   │   ├── routes/        # Auth, Scan, and Dashboard API endpoints
│   │   ├── controllers/   # Request handlers (authController, scanController, dashboardController)
│   │   ├── services/      # Python AI service pipeline client & clinical PDF report generator
│   │   ├── middleware/    # JWT authentication & Multer image file upload validation
│   │   ├── database/      # Persistent JSON data store engine
│   │   └── storage/       # User-isolated image storage manager
│   ├── package.json
│   └── README.md
│
├── ai-service/           # Python FastAPI AI Microservice
│   ├── app/
│   │   ├── models/        # ONNX & PyTorch model adapters
│   │   ├── preprocessing/ # 1-channel grayscale tensor pipeline (256x256)
│   │   ├── inference/     # Pipeline orchestrator
│   │   └── postprocessing/# Tumour segmentation overlay & alpha blend
│   ├── requirements.txt
│   ├── app.py             # Server launcher
│   └── README.md
│
└── README.md             # Top-level repository overview
```

---

## 🎨 Unified Clinical Design Tokens

Both frontends adopt identical visual branding while maintaining zero shared UI code:

* **Background**: Clean White (`#FFFFFF`) / Subtle Tint (`#F8FAFC`)
* **Primary Color**: Medical Blue (`#0284C7`)
* **Secondary Color**: Light Blue (`#E0F2FE`)
* **Text Colors**: Dark Navy (`#0F172A`) / Slate (`#334155`) / Muted (`#64748B`)
* **Cards**: White with subtle borders and shadows
* **Style**: Minimalist, Clinical, Professional

---

## 🔄 End-to-End Execution Pipeline

```
Native Android App ──┐
                     ├──► Shared REST API Backend ──► Python AI Service ──► ONNX ML Models
React Web App ───────┘    (Port 5000)                (Port 8000)
```

1. **Authentication**: Users log in via `POST /api/auth/login` and receive a JWT session token.
2. **Scan Upload**: MRI or X-Ray scan is uploaded via `POST /api/scans/upload`.
3. **AI Processing**: Backend streams image payload to Python AI Service (`/predict`).
4. **Pipeline Execution**:
   - Resized to 256x256, converted to 1-channel grayscale tensor.
   - Anatomical classification & denoising filter applied.
   - Tumour detection & segmentation mask overlay generated.
5. **Results & Reports**: Denoised scan and localized heatmaps rendered on both frontends; downloadable PDF diagnostic reports generated.

---

## 💻 Quick Start & Run Commands

### 1. Android Application (`android-app`)
* **Open**: Open `android-app` directory in Android Studio.
* **Build Debug APK**: `./gradlew assembleDebug`
* **Build Release AAB**: `./gradlew bundleRelease`
* **Run**: Select device/emulator and press **Run 'app'** (`Shift + F10`).

### 2. Web Application (`web-app`)
```bash
cd web-app
npm install
npm run dev        # Starts dev server on http://localhost:5173
npm run build      # Produces production bundle in dist/
```

### 3. Shared Backend API (`backend`)
```bash
cd backend
npm install
npm start          # Starts Express API server on http://localhost:5000
```

### 4. AI Microservice (`ai-service`)
```bash
cd ai-service
python -m venv venv
# Windows: .\venv\Scripts\Activate.ps1  |  Linux/macOS: source venv/bin/activate
pip install -r requirements.txt
python app.py      # Starts FastAPI microservice on http://localhost:8000
```

---

## 🛡️ Medical Disclaimer

NeuroClean is an AI-assisted screening tool for educational and diagnostic support purposes only. Results produced by the system must be reviewed by a certified healthcare professional before making clinical decisions.
