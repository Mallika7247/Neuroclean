export type ScanType = 'MRI' | 'X-Ray';
export type BodyPart = 'Brain' | 'Chest' | 'Bone' | 'Breast' | 'Skin' | 'Spine' | 'Knee' | 'Abdomen' | 'Unspecified';
export type TumourStatus = string;
export type ProcessingStatus = 'QUEUED' | 'PROCESSING' | 'COMPLETED' | 'FAILED' | 'REJECTED' | 'AI_NOT_IMPLEMENTED';
export type ThemeMode = 'light' | 'dark' | 'system';
export type LanguageCode = 'en' | 'te' | 'hi';

export interface TumourRegion {
  x: number;
  y: number;
  width: number;
  height: number;
}

export interface UserPreferences {
  themeMode: ThemeMode;
  language: LanguageCode;
  notificationsEnabled: boolean;
  scanCompletionAlerts: boolean;
  reportAlerts: boolean;
  generalAlerts: boolean;
  shareAnalytics: boolean;
  shareWithDoctor?: boolean;
  encryptLocalCache: boolean;
}

export interface NotificationItem {
  id: string;
  userId: string;
  title: string;
  message: string;
  type: 'SCAN_COMPLETE' | 'REPORT_READY' | 'GENERAL' | string;
  scanId?: string | null;
  isRead: boolean;
  createdAt: string;
}

export interface ScanRecord {
  id: string;
  userId: string;
  patientName?: string | null;
  scanType: ScanType;
  bodyPart: BodyPart;
  detectedBodyPart?: string;
  bodyPartConfidence?: number;
  tumourStatus: TumourStatus;
  diseaseName?: string;
  confidence: number;
  tumourConfidence?: number;
  classProbabilities?: Record<string, number> | null;
  severity?: string;
  affectedRegion?: string;
  localizationAvailable?: boolean;
  localizationStatus?: string;
  localizationMethod?: string;
  localizationWarning?: string | null;
  psnr?: number | null;
  ssim?: number | null;
  noiseLevel?: string | null;
  inputNoiseSigma?: number | null;
  outputNoiseSigma?: number | null;
  noiseReductionPercent?: number | null;
  edgePreservationRatio?: number | null;
  denoisingStatus?: string;
  denoisingError?: string | null;
  denoisingTimeMs?: number | null;
  processingTimeMs?: number | null;
  date: string;
  createdAt?: string;
  originalImageUrl: string;
  denoisedImageUrl: string | null;
  hasTumourHighlight: boolean;
  highlightedImageUrl?: string | null;
  heatmapImageUrl?: string | null;
  tumourRegion?: TumourRegion | null;
  reportUrl?: string;
  processingStatus?: ProcessingStatus | string;
  errorMessage?: string | null;
  aiModelVersion?: string;
  notes?: string;
}

export interface ScanStats {
  totalScans: number;
  totalReports?: number;
  completedScans?: number;
  failedScans?: number;
  mriScans: number;
  xrayScans: number;
  tumourCounts?: {
    glioma: number;
    meningioma: number;
    pituitary: number;
    noTumor: number;
  };
}

export interface FeedbackItem {
  id: string;
  userId: string;
  userName?: string;
  userRole?: string;
  category: string;
  rating: number;
  message: string;
  createdAt: string;
}

export interface User {
  id: string;
  name: string;
  email: string;
  role?: 'Doctor' | 'Patient' | string;
  phone?: string;
  specialization?: string;
  preferences?: UserPreferences;
  createdAt?: string;
  stats?: ScanStats;
}

export interface AssistantMessage {
  id: string;
  sender: 'user' | 'assistant';
  text: string;
  timestamp: string;
  category?: string;
  disclaimer?: string;
}
