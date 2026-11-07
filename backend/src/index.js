const express = require('express');
const cors = require('cors');
const path = require('path');
const fs = require('fs');

const authRoutes = require('./routes/authRoutes');
const scanRoutes = require('./routes/scanRoutes');
const dashboardRoutes = require('./routes/dashboardRoutes');

const app = express();
const PORT = process.env.PORT || 5000;

// Enable CORS for web app and mobile client
app.use(cors({
  origin: '*',
  methods: ['GET', 'POST', 'PUT', 'DELETE', 'OPTIONS'],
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

// AI ASSISTANT KNOWLEDGE & CONVERSATIONAL API ENDPOINT (STEP 5)
app.post('/api/ai/assistant', async (req, res) => {
  const { prompt, message, conversationHistory, resultContext } = req.body;
  const userQuery = message || prompt;

  if (!userQuery || !userQuery.trim()) {
    return res.status(400).json({ error: 'Message or prompt query is required.' });
  }

  // Forward request to Python AI Microservice on http://127.0.0.1:5000/api/ai/assistant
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
      timeout: 10000
    };

    const pyReq = http.request(options, (pyRes) => {
      let pyData = '';
      pyRes.on('data', chunk => pyData += chunk);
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
          } else {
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
          }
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

function fallbackLocalAssistantResponse(req, res, userQuery, conversationHistory, resultContext) {
  const queryLower = userQuery.toLowerCase().trim();

  // Safety Guard 1: Medication / Dosage / Stopping drugs
  if (queryLower.includes('dosage') || queryLower.includes('prescribe') || queryLower.includes('dose') ||
      queryLower.includes('mg') || queryLower.includes('pill') || queryLower.includes('stop medication') || queryLower.includes('start medication')) {
    return res.json({
      question: userQuery,
      reply: 'As an AI support assistant, I cannot prescribe medication, recommend specific drug dosages, or advise stopping or starting any medical treatment. Medication decisions must be made in direct consultation with a licensed physician or specialist.',
      answer: 'As an AI support assistant, I cannot prescribe medication, recommend specific drug dosages, or advise stopping or starting any medical treatment. Medication decisions must be made in direct consultation with a licensed physician or specialist.',
      provider: 'NeuroClean-Local-AI',
      disclaimer: 'Clinical Disclaimer: The NeuroClean AI Assistant provides general educational information only. It does NOT replace medical evaluation, official radiological reports, or diagnosis by a licensed physician.'
    });
  }

  // Safety Guard 2: Diagnosis Certainty
  if (queryLower.includes('definitely have') || queryLower.includes('do i have') || queryLower.includes('diagnose me') || queryLower.includes('confirm my illness')) {
    let text = 'NeuroClean provides automated AI classification predictions, not clinical diagnoses. I cannot provide a medical diagnosis. Please consult a qualified doctor or neurologist for scan interpretation.';
    if (resultContext && (resultContext.diseaseName || resultContext.prediction)) {
      const pred = resultContext.diseaseName || resultContext.prediction;
      text = "NeuroClean's AI model predicted " + pred + " with " + (resultContext.confidence || 0) + "% confidence. Please note that this is an AI classification prediction and NOT a confirmed clinical diagnosis. Only a qualified neurologist or doctor can diagnose a medical condition.";
    }
    return res.json({
      question: userQuery,
      reply: text,
      answer: text,
      provider: 'NeuroClean-Local-AI',
      disclaimer: 'Clinical Disclaimer: The NeuroClean AI Assistant provides general educational information only. It does NOT replace medical evaluation, official radiological reports, or diagnosis by a licensed physician.'
    });
  }

  // Result Context query
  if ((queryLower.includes('result') || queryLower.includes('scan') || queryLower.includes('mean')) && resultContext && (resultContext.diseaseName || resultContext.prediction)) {
    const pred = resultContext.diseaseName || resultContext.prediction;
    const text = "For your " + (resultContext.bodyPart || 'Brain') + " scan, NeuroClean's AI model predicted " + pred + " with " + (resultContext.confidence || 0) + "% confidence (Severity: " + (resultContext.severity || 'Moderate') + ", Localization: " + (resultContext.localizationStatus || 'GRAD_CAM') + "). Important: This is an AI classification prediction generated by deep learning models. It is NOT a confirmed medical diagnosis.";
    return res.json({
      question: userQuery,
      reply: text,
      answer: text,
      provider: 'NeuroClean-Local-AI',
      disclaimer: 'Clinical Disclaimer: The NeuroClean AI Assistant provides general educational information only. It does NOT replace medical evaluation, official radiological reports, or diagnosis by a licensed physician.'
    });
  }

  let answer = "NeuroClean AI Assistant provides educational guidance on medical imaging (MRI, X-ray), AI denoising, brain tumour classification (Glioma, Meningioma, Pituitary), and Grad-CAM attention heatmaps.";
  if (queryLower.includes('mri')) {
    answer = 'Magnetic Resonance Imaging (MRI) is a non-invasive medical imaging modality that uses strong magnetic fields and radiofrequency waves to produce detailed 2D/3D cross-sectional anatomical images of soft tissue structures.';
  } else if (queryLower.includes('grad-cam') || queryLower.includes('heatmap') || queryLower.includes('overlay')) {
    answer = 'Grad-CAM (Gradient-weighted Class Activation Mapping) is an explanatory AI technique used in NeuroClean. It highlights spatial regions in your scan that had the highest feature activation influence on the prediction. Crucial: The Grad-CAM heatmap shows AI attention and is NOT a pixel-perfect tumour boundary or ground-truth segmentation mask.';
  }

  return res.json({
    question: userQuery,
    reply: answer,
    answer,
    provider: 'NeuroClean-Local-AI',
    disclaimer: 'Clinical Disclaimer: The NeuroClean AI Assistant provides general educational information only. It does NOT replace medical evaluation, official radiological reports, or diagnosis by a licensed physician.'
  });
}

app.listen(PORT, () => {
  console.log(`[NeuroClean Shared Backend REST API] Server running on port ${PORT}`);
});
