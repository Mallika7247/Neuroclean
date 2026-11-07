const http = require('http');
const fs = require('fs');
const path = require('path');

function makeRequest(options, bodyData = null, isMultipart = false) {
  return new Promise((resolve, reject) => {
    const req = http.request(options, (res) => {
      let data = '';
      res.on('data', chunk => data += chunk);
      res.on('end', () => {
        try {
          resolve({ statusCode: res.statusCode, headers: res.headers, body: JSON.parse(data) });
        } catch (e) {
          resolve({ statusCode: res.statusCode, headers: res.headers, body: data });
        }
      });
    });

    req.on('error', reject);

    if (bodyData) {
      req.write(bodyData);
    }
    req.end();
  });
}

async function runTests() {
  console.log('--- STARTING NEUROCLEAN BACKEND SUITE VERIFICATION ---');

  const testEmail = `doctor_${Date.now()}@hospital.org`;
  const testPassword = 'securePassword123!';
  const testName = 'Dr. Test Radiologist';

  // 1. REGISTER TEST USER
  console.log('1. Registering test user account...');
  const regPayload = JSON.stringify({ name: testName, email: testEmail, password: testPassword });
  const regRes = await makeRequest({
    hostname: 'localhost',
    port: 5000,
    path: '/api/auth/register',
    method: 'POST',
    headers: {
      'Content-Type': 'application/json',
      'Content-Length': Buffer.byteLength(regPayload)
    }
  }, regPayload);

  console.log('   Register Result Status:', regRes.statusCode);
  if (regRes.statusCode !== 201) throw new Error('Registration failed: ' + JSON.stringify(regRes.body));
  const token = regRes.body.token;
  console.log('   User Token Received:', token.substring(0, 20) + '...');

  // 2. CHECK INITIAL SCAN STATS (Should be 0)
  console.log('2. Checking initial scan stats...');
  const initialStatsRes = await makeRequest({
    hostname: 'localhost',
    port: 5000,
    path: '/api/scans/stats',
    method: 'GET',
    headers: { 'Authorization': `Bearer ${token}` }
  });
  console.log('   Initial Stats:', initialStatsRes.body);

  // 3. UPLOAD SAMPLE SCAN IMAGE (MULTIPART)
  console.log('3. Uploading sample medical scan image...');
  const boundary = '----WebKitFormBoundary' + Math.random().toString(36).substring(2);
  const sampleImagePath = path.join(__dirname, 'sample_scan.png');

  // Create a minimal dummy PNG file if not exists
  if (!fs.existsSync(sampleImagePath)) {
    const pngHeader = Buffer.from('89504e470d0a1a0a0000000d49484452000000010000000108060000001f15c4890000000a49444154789c63000100000500010d0a2d4b0000000049454e44ae426082', 'hex');
    fs.writeFileSync(sampleImagePath, pngHeader);
  }

  const fileData = fs.readFileSync(sampleImagePath);
  let multipartBody = [];
  
  // Field: scanType
  multipartBody.push(Buffer.from(`--${boundary}\r\nContent-Disposition: form-data; name="scanType"\r\n\r\nMRI\r\n`));
  // Field: bodyPart
  multipartBody.push(Buffer.from(`--${boundary}\r\nContent-Disposition: form-data; name="bodyPart"\r\n\r\nBrain\r\n`));
  // Field: image file
  multipartBody.push(Buffer.from(`--${boundary}\r\nContent-Disposition: form-data; name="image"; filename="brain_scan.png"\r\nContent-Type: image/png\r\n\r\n`));
  multipartBody.push(fileData);
  multipartBody.push(Buffer.from(`\r\n--${boundary}--\r\n`));

  const totalBody = Buffer.concat(multipartBody);

  const uploadRes = await makeRequest({
    hostname: 'localhost',
    port: 5000,
    path: '/api/scans/upload',
    method: 'POST',
    headers: {
      'Authorization': `Bearer ${token}`,
      'Content-Type': `multipart/form-data; boundary=${boundary}`,
      'Content-Length': totalBody.length
    }
  }, totalBody);

  console.log('   Upload Status:', uploadRes.statusCode);
  console.log('   Scan Record Created:', uploadRes.body);
  const scanId = uploadRes.body.id;

  // 4. VERIFY RECALCULATED SCAN STATS
  console.log('4. Verifying recalculated scan stats...');
  const updatedStatsRes = await makeRequest({
    hostname: 'localhost',
    port: 5000,
    path: '/api/scans/stats',
    method: 'GET',
    headers: { 'Authorization': `Bearer ${token}` }
  });
  console.log('   Updated Stats:', updatedStatsRes.body);
  if (updatedStatsRes.body.totalScans !== 1 || updatedStatsRes.body.mriScans !== 1) {
    throw new Error('Stats counter calculation failed!');
  }

  // 5. FETCH HISTORY
  console.log('5. Fetching scan history archive...');
  const historyRes = await makeRequest({
    hostname: 'localhost',
    port: 5000,
    path: '/api/scans/history',
    method: 'GET',
    headers: { 'Authorization': `Bearer ${token}` }
  });
  console.log('   History Items Count:', historyRes.body.length);
  if (historyRes.body.length !== 1 || historyRes.body[0].id !== scanId) {
    throw new Error('History archive retrieval failed!');
  }

  // 6. FETCH SINGLE SCAN DETAILS & REPORT FILE
  console.log('6. Fetching scan result and medical report...');
  const reportRes = await makeRequest({
    hostname: 'localhost',
    port: 5000,
    path: `/api/scans/${scanId}/file/report`,
    method: 'GET',
    headers: { 'Authorization': `Bearer ${token}` }
  });
  console.log('   Report Content Retrieved. Status:', reportRes.statusCode);
  if (reportRes.statusCode !== 200 || !reportRes.body.includes('NEUROCLEAN')) {
    throw new Error('Report generation or retrieval failed!');
  }

  // 7. LOGIN AGAIN & VERIFY PERSISTENT SESSION & DATA
  console.log('7. Testing re-login and session persistence...');
  const loginPayload = JSON.stringify({ email: testEmail, password: testPassword });
  const loginRes = await makeRequest({
    hostname: 'localhost',
    port: 5000,
    path: '/api/auth/login',
    method: 'POST',
    headers: {
      'Content-Type': 'application/json',
      'Content-Length': Buffer.byteLength(loginPayload)
    }
  }, loginPayload);

  console.log('   Re-login Status:', loginRes.statusCode);
  const newTok = loginRes.body.token;

  const persistedHistoryRes = await makeRequest({
    hostname: 'localhost',
    port: 5000,
    path: '/api/scans/history',
    method: 'GET',
    headers: { 'Authorization': `Bearer ${newTok}` }
  });

  console.log('   Persisted History Items Count:', persistedHistoryRes.body.length);
  if (persistedHistoryRes.body.length !== 1) {
    throw new Error('Scan data persistence failed across sessions!');
  }

  console.log('--- ALL BACKEND TEST STEPS PASSED SUCCESSFULLY! ---');
}

runTests().catch(err => {
  console.error('TEST FAILURE:', err);
  process.exit(1);
});
