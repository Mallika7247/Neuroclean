import { ScanRecord, User, UserPreferences, NotificationItem, ScanStats, FeedbackItem } from '../types';

const API_BASE = (import.meta as any).env?.VITE_API_URL || 'http://localhost:5000/api';

export function getAuthToken(): string | null {
  return localStorage.getItem('neuroclean_token');
}

export function setAuthToken(token: string): void {
  localStorage.setItem('neuroclean_token', token);
}

export function clearAuthToken(): void {
  localStorage.removeItem('neuroclean_token');
}

function getAuthHeaders(): HeadersInit {
  const token = getAuthToken();
  return token ? { Authorization: `Bearer ${token}` } : {};
}

export async function loginUser(email: string, password: string): Promise<{ token: string; user: User }> {
  const res = await fetch(`${API_BASE}/auth/login`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ email, password })
  });

  const data = await res.json();
  if (!res.ok) {
    throw new Error(data.error || 'Login failed. Please check your credentials.');
  }

  setAuthToken(data.token);
  return data;
}

export async function registerUser(
  name: string,
  email: string,
  password: string,
  role: 'Doctor' | 'Patient' = 'Patient'
): Promise<{ token: string; user: User }> {
  const res = await fetch(`${API_BASE}/auth/register`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ name, email, password, role })
  });

  const data = await res.json();
  if (!res.ok) {
    throw new Error(data.error || 'Registration failed. Please check your details.');
  }

  setAuthToken(data.token);
  return data;
}

export async function forgotPassword(email: string): Promise<string> {
  try {
    const res = await fetch(`${API_BASE}/auth/forgot-password`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ email })
    });
    const data = await res.json();
    return data.message || 'Password reset request processed.';
  } catch (err) {
    return `Instructions sent to ${email} if registered.`;
  }
}

export async function fetchCurrentUser(): Promise<User | null> {
  const token = getAuthToken();
  if (!token) return null;

  try {
    const res = await fetch(`${API_BASE}/auth/me`, {
      headers: getAuthHeaders()
    });

    if (!res.ok) {
      clearAuthToken();
      return null;
    }

    const data = await res.json();
    return data.user;
  } catch (err) {
    return null;
  }
}

export async function updateUserProfile(
  name: string,
  phone: string,
  specialization?: string
): Promise<User> {
  const res = await fetch(`${API_BASE}/auth/profile`, {
    method: 'PUT',
    headers: { 'Content-Type': 'application/json', ...getAuthHeaders() },
    body: JSON.stringify({ name, phone, specialization })
  });
  const data = await res.json();
  if (!res.ok) throw new Error(data.error || 'Failed to update profile.');
  return data.user;
}

export async function changeUserPassword(currentPassword: string, newPassword: string): Promise<string> {
  const res = await fetch(`${API_BASE}/auth/change-password`, {
    method: 'PUT',
    headers: { 'Content-Type': 'application/json', ...getAuthHeaders() },
    body: JSON.stringify({ currentPassword, newPassword })
  });
  const data = await res.json();
  if (!res.ok) throw new Error(data.error || 'Failed to update password.');
  return data.message;
}

export async function updateUserPreferences(prefs: Partial<UserPreferences>): Promise<UserPreferences> {
  const res = await fetch(`${API_BASE}/auth/preferences`, {
    method: 'PUT',
    headers: { 'Content-Type': 'application/json', ...getAuthHeaders() },
    body: JSON.stringify(prefs)
  });
  const data = await res.json();
  if (!res.ok) throw new Error(data.error || 'Failed to save preferences.');
  return data.preferences;
}

export async function exportAccountData(): Promise<any> {
  const res = await fetch(`${API_BASE}/auth/export`, {
    headers: getAuthHeaders()
  });
  const data = await res.json();
  if (!res.ok) throw new Error(data.error || 'Failed to export data.');
  return data;
}

export async function clearAllScans(): Promise<number> {
  const res = await fetch(`${API_BASE}/auth/scans`, {
    method: 'DELETE',
    headers: getAuthHeaders()
  });
  const data = await res.json();
  if (!res.ok) throw new Error(data.error || 'Failed to clear scans.');
  return data.deletedCount || 0;
}

export async function deleteAccountPermanently(): Promise<void> {
  const res = await fetch(`${API_BASE}/auth/account`, {
    method: 'DELETE',
    headers: getAuthHeaders()
  });
  const data = await res.json();
  if (!res.ok) throw new Error(data.error || 'Failed to delete account.');
  clearAuthToken();
}

export async function logoutUser(): Promise<void> {
  try {
    await fetch(`${API_BASE}/auth/logout`, {
      method: 'POST',
      headers: getAuthHeaders()
    });
  } catch (e) {}
  clearAuthToken();
}

export async function fetchNotifications(): Promise<{ notifications: NotificationItem[]; unreadCount: number }> {
  const res = await fetch(`${API_BASE}/notifications`, {
    headers: getAuthHeaders()
  });
  if (!res.ok) return { notifications: [], unreadCount: 0 };
  return await res.json();
}

export async function markNotificationRead(id: string): Promise<void> {
  await fetch(`${API_BASE}/notifications/${id}/read`, {
    method: 'PATCH',
    headers: getAuthHeaders()
  });
}

export async function markAllNotificationsRead(): Promise<void> {
  await fetch(`${API_BASE}/notifications/read-all`, {
    method: 'PATCH',
    headers: getAuthHeaders()
  });
}

export async function deleteNotification(id: string): Promise<void> {
  await fetch(`${API_BASE}/notifications/${id}`, {
    method: 'DELETE',
    headers: getAuthHeaders()
  });
}

export async function fetchScanStats(): Promise<ScanStats> {
  const res = await fetch(`${API_BASE}/scans/stats`, {
    headers: getAuthHeaders()
  });

  if (!res.ok) {
    return {
      totalScans: 0,
      totalReports: 0,
      completedScans: 0,
      failedScans: 0,
      mriScans: 0,
      xrayScans: 0,
      tumourCounts: { glioma: 0, meningioma: 0, pituitary: 0, noTumor: 0 }
    };
  }

  return await res.json();
}

export async function fetchScanHistory(): Promise<ScanRecord[]> {
  const res = await fetch(`${API_BASE}/scans/history`, {
    headers: getAuthHeaders()
  });

  if (!res.ok) {
    const data = await res.json();
    throw new Error(data.error || 'Failed to load scan history.');
  }

  const rawScans = await res.json();
  return rawScans.map(normalizeScanRecord);
}

export async function fetchScanById(scanId: string): Promise<ScanRecord> {
  const res = await fetch(`${API_BASE}/scans/${scanId}`, {
    headers: getAuthHeaders()
  });

  if (!res.ok) {
    const data = await res.json();
    throw new Error(data.error || 'Scan record not found.');
  }

  const rawScan = await res.json();
  return normalizeScanRecord(rawScan);
}

export async function uploadScanFile(
  file: File,
  scanType: string,
  bodyPart: string,
  clientRequestId?: string
): Promise<ScanRecord> {
  const requestKey = clientRequestId || `req_${Date.now()}_${Math.random().toString(36).slice(2, 8)}`;
  const formData = new FormData();
  formData.append('image', file);
  formData.append('scanType', scanType);
  formData.append('bodyPart', bodyPart);
  formData.append('clientRequestId', requestKey);

  const token = getAuthToken();
  const res = await fetch(`${API_BASE}/scans/upload`, {
    method: 'POST',
    headers: {
      'Idempotency-Key': requestKey,
      ...(token ? { Authorization: `Bearer ${token}` } : {})
    },
    body: formData
  });

  const data = await res.json();
  if (!res.ok) {
    const err = new Error(data.error || 'please upload valid image') as Error & { persistedFailedScan?: ScanRecord };
    if (data.scan) {
      err.persistedFailedScan = normalizeScanRecord(data.scan);
    }
    throw err;
  }

  return normalizeScanRecord(data);
}

export async function deleteScanRecord(scanId: string): Promise<void> {
  const res = await fetch(`${API_BASE}/scans/${scanId}`, {
    method: 'DELETE',
    headers: getAuthHeaders()
  });

  if (!res.ok) {
    const data = await res.json();
    throw new Error(data.error || 'Failed to delete scan record.');
  }
}

export function getFileUrl(scanId: string, fileType: 'original' | 'denoised' | 'highlighted' | 'heatmap' | 'report'): string {
  const token = getAuthToken();
  return `${API_BASE}/scans/${scanId}/file/${fileType}?token=${token || ''}`;
}

function normalizeScanRecord(raw: any): ScanRecord {
  const token = getAuthToken() || '';
  const scanType = (raw.scanType || 'MRI').toUpperCase() === 'XRAY' ? 'X-Ray' : raw.scanType;
  const bodyPart = raw.detectedBodyPart || raw.bodyPart || 'Unspecified';

  return {
    id: raw.id,
    userId: raw.userId,
    patientName: raw.patientName || null,
    scanType: scanType as any,
    bodyPart: bodyPart as any,
    detectedBodyPart: bodyPart,
    bodyPartConfidence: raw.bodyPartConfidence ?? undefined,
    tumourStatus: raw.diseaseName || raw.tumourStatus || 'Analysis Complete',
    diseaseName: raw.diseaseName || raw.tumourStatus || 'Analysis Complete',
    confidence: raw.confidence ?? raw.tumourConfidence ?? 0,
    tumourConfidence: raw.tumourConfidence ?? raw.confidence ?? 0,
    classProbabilities: raw.classProbabilities || null,
    severity: raw.severity || 'Low',
    affectedRegion: raw.affectedRegion || 'N/A',
    localizationAvailable: Boolean(raw.localizationAvailable),
    localizationStatus: raw.localizationStatus || 'NOT_APPLICABLE',
    localizationMethod: raw.localizationMethod || 'NONE',
    localizationWarning: raw.localizationWarning || null,
    psnr: raw.psnr !== undefined ? raw.psnr : null,
    ssim: raw.ssim !== undefined ? raw.ssim : null,
    noiseLevel: raw.noiseLevel || null,
    inputNoiseSigma: raw.inputNoiseSigma !== undefined ? raw.inputNoiseSigma : null,
    outputNoiseSigma: raw.outputNoiseSigma !== undefined ? raw.outputNoiseSigma : null,
    noiseReductionPercent: raw.noiseReductionPercent !== undefined ? raw.noiseReductionPercent : null,
    edgePreservationRatio: raw.edgePreservationRatio !== undefined ? raw.edgePreservationRatio : null,
    denoisingStatus: raw.denoisingStatus || (raw.denoisedImageUrl ? 'COMPLETED' : 'FAILED'),
    denoisingError: raw.denoisingError || null,
    denoisingTimeMs: raw.denoisingTimeMs ?? null,
    processingTimeMs: raw.processingTimeMs ?? null,
    date: raw.createdAt || new Date().toISOString(),
    createdAt: raw.createdAt,
    originalImageUrl: `${API_BASE}/scans/${raw.id}/file/original?token=${token}`,
    denoisedImageUrl: raw.denoisedImageUrl ? `${API_BASE}/scans/${raw.id}/file/denoised?token=${token}` : null,
    hasTumourHighlight: Boolean(raw.highlightedImageUrl),
    highlightedImageUrl: raw.highlightedImageUrl ? `${API_BASE}/scans/${raw.id}/file/highlighted?token=${token}` : null,
    heatmapImageUrl: raw.heatmapImageUrl ? `${API_BASE}/scans/${raw.id}/file/heatmap?token=${token}` : null,
    reportUrl: raw.reportUrl ? `${API_BASE}/scans/${raw.id}/file/report?token=${token}` : undefined,
    processingStatus: raw.processingStatus || 'COMPLETED',
    errorMessage: raw.errorMessage || null,
    notes: raw.notes || ''
  };
}

export async function downloadScanFileWithAuth(
  scanId: string,
  fileType: 'original' | 'denoised' | 'highlighted' | 'heatmap' | 'report',
  filename: string
): Promise<void> {
  const query = fileType === 'report' ? '?download=1' : '';
  const res = await fetch(`${API_BASE}/scans/${scanId}/file/${fileType}${query}`, {
    headers: getAuthHeaders()
  });
  if (!res.ok) {
    let errText = 'Failed to download requested file.';
    try {
      const errJson = await res.json();
      if (errJson.error) errText = errJson.error;
    } catch (_) {}
    throw new Error(errText);
  }
  const blob = await res.blob();
  const objUrl = URL.createObjectURL(blob);
  const link = document.createElement('a');
  link.href = objUrl;
  link.download = filename;
  document.body.appendChild(link);
  link.click();
  document.body.removeChild(link);
  setTimeout(() => URL.revokeObjectURL(objUrl), 2500);
}

export async function fetchFeedback(): Promise<FeedbackItem[]> {
  const res = await fetch(`${API_BASE}/feedback`, {
    headers: getAuthHeaders()
  });
  if (!res.ok) {
    const data = await res.json().catch(() => ({}));
    throw new Error(data.error || 'Failed to load feedback history.');
  }
  const data = await res.json();
  return Array.isArray(data.feedback) ? data.feedback : [];
}

export async function submitFeedback(category: string, rating: number, message: string): Promise<FeedbackItem> {
  const res = await fetch(`${API_BASE}/feedback`, {
    method: 'POST',
    headers: {
      'Content-Type': 'application/json',
      ...getAuthHeaders()
    },
    body: JSON.stringify({ category, rating, message })
  });
  const data = await res.json().catch(() => ({}));
  if (!res.ok) {
    throw new Error(data.error || 'Failed to submit feedback.');
  }
  return data.feedback;
}

export async function queryAIAssistant(
  prompt: string,
  history: { sender: string; text: string }[] = [],
  resultContext?: Record<string, any>,
  scanId?: string
): Promise<{ category: string; answer: string; reply: string }> {
  const res = await fetch(`${API_BASE}/ai/assistant`, {
    method: 'POST',
    headers: {
      'Content-Type': 'application/json',
      ...getAuthHeaders()
    },
    body: JSON.stringify({
      message: prompt,
      prompt: prompt,
      conversationHistory: history,
      resultContext: resultContext || {},
      ...(scanId ? { scanId } : {})
    })
  });

  const data = await res.json().catch(() => ({}));
  if (!res.ok || data.status === 'ERROR') {
    const rawErr = String(data.reply || data.error || '');
    const cleanErr = /gemini/i.test(rawErr)
      ? 'NeuroClean AI Assistant is currently unavailable. Please try again later.'
      : (rawErr || `NeuroClean AI Assistant unavailable (HTTP ${res.status}).`);
    throw new Error(cleanErr);
  }

  return {
    category: 'NeuroClean AI',
    answer: data.reply || data.answer || '',
    reply: data.reply || data.answer || ''
  };
}
