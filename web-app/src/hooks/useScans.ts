import { useState, useEffect } from 'react';
import { ScanRecord } from '../models';
import { scanService } from '../services/scanService';

export function useScans(isAuthenticated: boolean) {
  const [scans, setScans] = useState<ScanRecord[]>([]);
  const [loading, setLoading] = useState(false);

  const loadScans = async () => {
    if (!isAuthenticated) return;
    setLoading(true);
    try {
      const data = await scanService.getHistory();
      setScans(data);
    } catch (err) {
      console.warn('Failed to load scan history', err);
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadScans();
  }, [isAuthenticated]);

  return { scans, setScans, loading, refreshScans: loadScans };
}
