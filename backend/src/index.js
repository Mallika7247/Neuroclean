const express = require('express');
const cors = require('cors');
const path = require('path');
const fs = require('fs');

function loadLocalEnv() {
  const envPath = path.join(__dirname, '../.env');
  if (!fs.existsSync(envPath)) return;
  try {
    const lines = fs.readFileSync(envPath, 'utf8').split(/\r?\n/);
    for (const rawLine of lines) {
      const line = rawLine.trim();
      if (!line || line.startsWith('#') || !line.includes('=')) continue;
      const eqIdx = line.indexOf('=');
      const key = line.slice(0, eqIdx).trim();
      const val = line.slice(eqIdx + 1).trim().replace(/^["']|["']$/g, '');
      if (key && process.env[key] === undefined) {
        process.env[key] = val;
      }
    }
  } catch (e) {}
}
loadLocalEnv();

const authRoutes = require('./routes/authRoutes');
const scanRoutes = require('./routes/scanRoutes');
const dashboardRoutes = require('./routes/dashboardRoutes');
const notificationRoutes = require('./routes/notificationRoutes');
const { authenticateToken } = require('./middleware/authMiddleware');
const { ScanDB, FeedbackDB, NotificationDB, UserDB, DEFAULT_PREFERENCES } = require('./database/db');

const app = express();
const PORT = process.env.PORT || 5000;

// Enable CORS for web app and mobile client
app.use(cors({
  origin: '*',
  methods: ['GET', 'POST', 'PUT', 'PATCH', 'DELETE', 'OPTIONS'],
  allowedHeaders: ['Content-Type', 'Authorization', 'Idempotency-Key']
}));

app.use(express.json());
app.use(express.urlencoded({ extended: true }));

// Ensure upload temp directory exists
const tempDir = path.join(__dirname, '../uploads/temp');
if (!fs.existsSync(tempDir)) {
  fs.mkdirSync(tempDir, { recursive: true });
}

// MOUNT REST API ROUTES
app.use('/api/auth', authRoutes);
app.use('/api/scans', scanRoutes);
app.use('/api/dashboard', dashboardRoutes);
app.use('/api/notifications', notificationRoutes);

app.get('/api/health', (req, res) => {
  res.json({ status: 'ONLINE', service: 'NeuroClean Backend API', port: PORT });
});

// PERSISTENT USER FEEDBACK ENDPOINTS
app.get('/api/feedback', authenticateToken, (req, res) => {
  try {
    const items = FeedbackDB.findByUserId(req.user.id);
    res.json({ feedback: items });
  } catch (err) {
    res.status(500).json({ error: 'Failed to load feedback submissions.' });
  }
});

app.post('/api/feedback', authenticateToken, (req, res) => {
  try {
    const { message, rating, category } = req.body;
    if (!message || !String(message).trim()) {
      return res.status(400).json({ error: 'Feedback message cannot be empty.' });
    }
    const user = UserDB.findById(req.user.id);
    const created = FeedbackDB.create({
      userId: req.user.id,
      userName: user?.name || req.user.name || '',
      userRole: user?.role || req.user.role || 'Patient',
      category: category || 'General',
      rating: rating ?? 5,
      message: String(message).trim()
    });
    const prefs = { ...DEFAULT_PREFERENCES, ...(user?.preferences || {}) };
    if (prefs.notificationsEnabled !== false && prefs.generalAlerts !== false) {
      NotificationDB.create({
        userId: req.user.id,
        type: 'GENERAL',
        title: 'Feedback Received',
        message: 'Thank you for your feedback. Your submission has been saved.'
      });
    }
    res.status(201).json({ feedback: created });
  } catch (err) {
    res.status(500).json({ error: 'Failed to submit feedback.' });
  }
});

// AI ASSISTANT KNOWLEDGE & CONVERSATIONAL API ENDPOINT
app.post('/api/ai/assistant', async (req, res) => {
  const { prompt, message, conversationHistory, resultContext, scanId } = req.body;
  const userQuery = message || prompt;

  if (!userQuery || !userQuery.trim()) {
    return res.status(400).json({ error: 'Message or prompt query is required.' });
  }

  let verifiedContext = (resultContext && typeof resultContext === 'object') ? resultContext : {};

  // When referencing a specific saved scan, enforce ownership & ground context in real DB record
  if (scanId) {
    const authHeader = req.headers['authorization'] || '';
    if (!authHeader.startsWith('Bearer ')) {
      return res.status(401).json({ status: 'ERROR', error: 'Authentication required to reference scan context.' });
    }
    try {
      const jwt = require('jsonwebtoken');
      const JWT_SECRET = process.env.JWT_SECRET || 'neuroclean_dev_local_secret_2026';
      const decoded = jwt.verify(authHeader.split(' ')[1], JWT_SECRET);
      const userRecord = UserDB.findById(decoded.id);
      const role = userRecord?.role || decoded.role || 'Patient';
      const ownedScan = ScanDB.findByIdAndUser(scanId, decoded.id, role);
      if (!ownedScan) {
        return res.status(404).json({ status: 'ERROR', error: 'Referenced scan record not found or access denied.' });
      }
      verifiedContext = {
        scanId: ownedScan.id,
        scanType: ownedScan.scanType,
        bodyPart: ownedScan.detectedBodyPart || ownedScan.bodyPart,
        tumourStatus: ownedScan.diseaseName || ownedScan.tumourStatus,
        confidence: ownedScan.confidence,
        severity: ownedScan.severity,
        affectedRegion: ownedScan.affectedRegion,
        denoisingStatus: ownedScan.denoisingStatus,
        psnr: ownedScan.psnr,
        ssim: ownedScan.ssim,
        processingStatus: ownedScan.processingStatus,
        notes: ownedScan.notes
      };
    } catch (e) {
      return res.status(403).json({ status: 'ERROR', error: 'Invalid session token for scan lookup.' });
    }
  }

  try {
    const http = require('http');
    const payload = JSON.stringify({
      message: userQuery,
      prompt: userQuery,
      conversationHistory: conversationHistory || [],
      resultContext: verifiedContext
    });

    const aiServiceHost = process.env.AI_SERVICE_HOST || '127.0.0.1';
    const aiServicePort = parseInt(process.env.AI_SERVICE_PORT || '8000', 10);

    const options = {
      hostname: aiServiceHost,
      port: aiServicePort,
      path: '/api/ai/assistant',
      method: 'POST',
      headers: {
        'Content-Type': 'application/json',
        'Content-Length': Buffer.byteLength(payload)
      },
      timeout: 20000
    };

    const pyReq = http.request(options, (pyRes) => {
      let pyData = '';
      pyRes.on('data', chunk => { pyData += chunk; });
      pyRes.on('end', () => {
        try {
          const parsed = JSON.parse(pyData);
          if (pyRes.statusCode === 200) {
            return res.json({
              question: userQuery,
              reply: parsed.reply || parsed.answer,
              answer: parsed.reply || parsed.answer,
              provider: parsed.provider || 'Google Gemini',
              status: parsed.status || 'SUCCESS',
              disclaimer: parsed.disclaimer || 'Clinical Disclaimer: The NeuroClean AI Assistant provides general educational information only. It does NOT replace medical evaluation, official radiological reports, or diagnosis by a licensed physician.'
            });
          }
          return res.status(pyRes.statusCode || 502).json({
            question: userQuery,
            reply: parsed.reply || parsed.answer || ('AI Service Error HTTP ' + pyRes.statusCode),
            answer: parsed.reply || parsed.answer || ('AI Service Error HTTP ' + pyRes.statusCode),
            error: parsed.reply || parsed.answer || ('AI Service Error HTTP ' + pyRes.statusCode),
            provider: parsed.provider || 'Google Gemini',
            status: parsed.status || 'ERROR',
            disclaimer: 'Clinical Disclaimer: The NeuroClean AI Assistant provides general educational information only.'
          });
        } catch (e) {}
        return res.status(502).json({
          question: userQuery,
          status: 'ERROR',
          error: 'NeuroClean AI service error. Please ensure the Python AI microservice is running and GEMINI_API_KEY is configured.',
          reply: 'NeuroClean AI service error. Please ensure the Python AI microservice is running and GEMINI_API_KEY is configured.',
          answer: 'NeuroClean AI service error. Please ensure the Python AI microservice is running and GEMINI_API_KEY is configured.',
          provider: 'Service Gateway',
          disclaimer: 'Clinical Disclaimer: The NeuroClean AI Assistant provides general educational information only.'
        });
      });
    });

    pyReq.on('error', () => {
      return res.status(503).json({
        question: userQuery,
        status: 'ERROR',
        error: 'Cannot connect to Python AI Microservice on port ' + aiServicePort + '. Please check that the AI service is started and GEMINI_API_KEY is set.',
        reply: 'Cannot connect to Python AI Microservice on port ' + aiServicePort + '. Please check that the AI service is started and GEMINI_API_KEY is set.',
        answer: 'Cannot connect to Python AI Microservice on port ' + aiServicePort + '. Please check that the AI service is started and GEMINI_API_KEY is set.',
        provider: 'Connection Gateway',
        disclaimer: 'Clinical Disclaimer: The NeuroClean AI Assistant provides general educational information only.'
      });
    });

    pyReq.on('timeout', () => {
      pyReq.destroy();
    });

    pyReq.write(payload);
    pyReq.end();
  } catch (err) {
    return res.status(500).json({
      question: userQuery,
      status: 'ERROR',
      error: 'Failed to process AI assistant request: ' + err.message,
      reply: 'Failed to process AI assistant request: ' + err.message,
      answer: 'Failed to process AI assistant request: ' + err.message,
      provider: 'Gateway Error',
      disclaimer: 'Clinical Disclaimer: The NeuroClean AI Assistant provides general educational information only.'
    });
  }
});

// Handle upload/multer and validation errors uniformly
app.use((err, req, res, next) => {
  if (err) {
    return res.status(400).json({ error: 'please upload valid image', details: err.message });
  }
  next();
});

app.listen(PORT, () => {
  console.log(`[NeuroClean Shared Backend REST API] Server running on port ${PORT}`);
});
