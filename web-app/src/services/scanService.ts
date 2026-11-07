import {
  fetchScanHistory,
  fetchScanById,
  uploadScanFile,
  fetchScanStats,
  deleteScanRecord,
  getFileUrl,
  queryAIAssistant
} from './api';

export const scanService = {
  getHistory: fetchScanHistory,
  getScanById: fetchScanById,
  uploadScan: uploadScanFile,
  getStats: fetchScanStats,
  deleteScan: deleteScanRecord,
  getFileUrl: getFileUrl,
  queryAI: queryAIAssistant
};
