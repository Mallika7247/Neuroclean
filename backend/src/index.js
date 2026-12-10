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

const app = express();
const PORT = process.env.PORT || 5000;

// Enable CORS for web app and mobile client
app.use(cors({
  origin: '*',
  methods: ['GET', 'POST', 'PUT', 'PATCH', 'DELETE', 'OPTIONS'],
  allowedHeaders: ['Content-Type', 'Authorization']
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

// AI ASSISTANT KNOWLEDGE & CONVERSATIONAL API ENDPOINT
app.post('/api/ai/assistant', async (req, res) => {
  const { prompt, message, conversationHistory, resultContext } = req.body;
  const userQuery = message || prompt;

  if (!userQuery || !userQuery.trim()) {
    return res.status(400).json({ error: 'Message or prompt query is required.' });
  }

  try {
    const http = require('http');
    const payload = JSON.stringify({
      message: userQuery,
      prompt: userQuery,
      conversationHistory: conversationHistory || [],
      resultContext: resultContext || {}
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
      timeout: 15000
    };

    const pyReq = http.request(options, (pyRes) => {
      let pyData = '';
      pyRes.on('data', chunk => { pyData += chunk; });
      pyRes.on('end', () => {
        try {
          if (pyRes.statusCode === 200) {
            const parsed = JSON.parse(pyData);
            return res.json({
              question: userQuery,
              reply: parsed.reply || parsed.answer,
              answer: parsed.reply || parsed.answer,
              provider: parsed.provider || 'Google Gemini',
              status: parsed.status || 'SUCCESS',
              disclaimer: parsed.disclaimer || 'Clinical Disclaimer: The NeuroClean AI Assistant provides general educational information only. It does NOT replace medical evaluation, official radiological reports, or diagnosis by a licensed physician.'
            });
          }
          try {
            const errParsed = JSON.parse(pyData);
            return res.json({
              question: userQuery,
              reply: errParsed.reply || errParsed.answer || ('AI Service Error HTTP ' + pyRes.statusCode),
              answer: errParsed.reply || errParsed.answer || ('AI Service Error HTTP ' + pyRes.statusCode),
              provider: errParsed.provider || 'Google Gemini',
              status: errParsed.status || 'ERROR',
              disclaimer: 'Clinical Disclaimer: The NeuroClean AI Assistant provides general educational information only.'
            });
          } catch (_) {}
        } catch (e) {}
        return res.json({
          question: userQuery,
          status: 'ERROR',
          reply: 'NeuroClean AI service error. Please ensure the Python AI microservice is running and GEMINI_API_KEY is configured.',
          answer: 'NeuroClean AI service error. Please ensure the Python AI microservice is running and GEMINI_API_KEY is configured.',
          provider: 'Service Gateway',
          disclaimer: 'Clinical Disclaimer: The NeuroClean AI Assistant provides general educational information only.'
        });
      });
    });

    pyReq.on('error', () => {
      return res.json({
        question: userQuery,
        status: 'ERROR',
        reply: 'Cannot connect to Python AI Microservice on port ' + aiServicePort + '. Please check that the AI service is started and GEMINI_API_KEY is set.',
        answer: 'Cannot connect to Python AI Microservice on port ' + aiServicePort + '. Please check that the AI service is started and GEMINI_API_KEY is set.',
        provider: 'Connection Gateway',
        disclaimer: 'Clinical Disclaimer: The NeuroClean AI Assistant provides general educational information only.'
      });
    });

    pyReq.write(payload);
    pyReq.end();
  } catch (err) {
    return res.json({
      question: userQuery,
      status: 'ERROR',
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
