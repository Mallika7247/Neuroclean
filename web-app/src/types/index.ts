export type ScanType = 'MRI' | 'X-Ray';
export type BodyPart = 'Brain' | 'Chest' | 'Bone' | 'Breast' | 'Skin' | 'Spine' | 'Knee' | 'Abdomen' | 'Unspecified';
export type TumourStatus = string;
export type ProcessingStatus = 'QUEUED' | 'PROCESSING' | 'COMPLETED' | 'FAILED' | 'REJECTED' | 'AI_NOT_IMPLEMENTED';

export interface TumourRegion {
  x: number;
  y: number;
  width: number;
  height: number;
}

export interface ScanRecord {
  id: string;
  userId: string;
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
  localizationStatus?: string;
  localizationMethod?: string;
  psnr?: number;
  ssim?: number;
  date: string;
  createdAt?: string;
  originalImageUrl: string;
  denoisedImageUrl: string | null;
  hasTumourHighlight: boolean;
  highlightedImageUrl?: string | null;
  tumourRegion?: TumourRegion | null;
  reportUrl?: string;
  processingStatus?: ProcessingStatus | string;
  aiModelVersion?: string;
  notes?: string;
}

export interface User {
  id: string;
  name: string;
  email: string;
  role?: string;
  createdAt?: string;
  stats?: {
    totalScans: number;
    mriScans: number;
    xrayScans: number;
  };
}

export interface AssistantMessage {
  id: string;
  sender: 'user' | 'assistant';
  text: string;
  timestamp: string;
  category?: string;
  provider?: string;
  disclaimer?: string;
}
