# NeuroClean Web Application

Separated clinical workstation web application built with **React**, **TypeScript**, and **Vite**.

## Architecture & Project Structure

```
web-app/
├── src/
│   ├── components/    # Reusable UI components (Navbar, Sidebar, SplashScreen, Cards)
│   ├── pages/         # 11 distinct workstation pages (Login, Register, ForgotPassword, Dashboard, UploadScan, Processing, Result, History, ScanDetails, AIAssistant, Profile)
│   ├── services/      # REST API & authentication services (api.ts, authService.ts, scanService.ts)
│   ├── models/        # TypeScript interfaces & domain schemas
│   ├── hooks/         # Custom React hooks (useAuth, useScans)
│   ├── utils/         # Utility functions (formatters, local storage)
│   └── styles/        # Clinical design theme CSS
├── public/            # Static assets & web manifest
├── index.html         # Application root HTML
├── package.json       # Dependencies & build scripts
├── tsconfig.json      # TypeScript configuration
├── vite.config.ts     # Vite build tool configuration
└── README.md
```

## Running Development Server

1. Install dependencies:
   ```bash
   cd web-app
   npm install
   ```

2. Start development server:
   ```bash
   npm run dev
   ```
   Open `http://localhost:5173` in your browser.

## Production Build & Verification

```bash
npm run build
```
This runs `tsc` for strict type-checking and builds optimized assets into `dist/`.
To preview the production bundle:
```bash
npm run preview
```
