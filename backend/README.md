# NeuroClean Backend REST API Service

Shared Express REST API service for both **Android** and **Web** NeuroClean applications.

## Project Structure

```
backend/
├── src/
│   ├── routes/
│   │   ├── authRoutes.js        # POST /login, POST /register, GET /me, POST /forgot-password
│   │   ├── scanRoutes.js        # POST /upload, GET /history, GET /:id, GET /:id/file/:type, DELETE /:id
│   │   └── dashboardRoutes.js   # GET /stats
│   ├── controllers/
│   │   ├── authController.js
│   │   ├── scanController.js
│   │   └── dashboardController.js
│   ├── services/
│   │   ├── aiPipeline.js        # Python AI microservice bridge (HTTP multipart client)
│   │   └── reportGenerator.js   # Clinical PDF/HTML report generator
│   ├── middleware/
│   │   ├── authMiddleware.js    # JWT verification & password hashing
│   │   └── uploadMiddleware.js  # Multer image validation (DICOM, PNG, JPEG)
│   ├── database/
│   │   └── db.js                # JSON persistence engine (users & scans)
│   ├── storage/
│   │   └── storage.js           # User-isolated image file storage
│   └── index.js                 # Application entry point
├── database/                    # Persistent storage file (neuroclean.json)
├── storage/                     # Isolated user scan images
├── uploads/                     # Temp upload buffer
├── package.json
└── README.md
```

## REST API Endpoints Summary

### Authentication API (`/api/auth`)
* `POST /api/auth/register`: Create clinician account
* `POST /api/auth/login`: Authenticate clinician & receive JWT
* `GET /api/auth/me`: Get current user profile & stats
* `POST /api/auth/forgot-password`: Send password reset instructions
* `POST /api/auth/logout`: Invalidate session

### Scan Management API (`/api/scans`)
* `POST /api/scans/upload`: Upload MRI/X-Ray image & run AI denoising pipeline
* `GET /api/scans/history`: Retrieve current user's scan history archive
* `GET /api/scans/:id`: Get detailed information for a scan
* `GET /api/scans/:id/file/:fileType`: Retrieve original, denoised, highlighted image, or diagnostic report
* `DELETE /api/scans/:id`: Delete scan record and associated files

### Dashboard API (`/api/dashboard`)
* `GET /api/dashboard/stats`: Get total scans, MRI count, and X-Ray count

### AI Knowledge Assistant (`/api/ai/assistant`)
* `POST /api/ai/assistant`: Interactive clinical knowledge query endpoint

## Installation & Running

1. Install dependencies:
   ```bash
   cd backend
   npm install
   ```

2. Start the server:
   ```bash
   npm start
   ```
   The backend runs on `http://localhost:5000`.
