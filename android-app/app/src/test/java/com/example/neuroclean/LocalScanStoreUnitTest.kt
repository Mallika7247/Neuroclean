package com.example.neuroclean

import com.example.neuroclean.repository.LocalScanStore
import com.example.neuroclean.screens.MedicalReportItem
import org.junit.Assert.assertEquals
import org.junit.Test

class LocalScanStoreUnitTest {

    @Test
    fun computeStatsCountsCompletedFailedAndEligibleBrainTumoursOnly() {
        val scans = listOf(
            MedicalReportItem(
                reportId = "r1",
                scanType = "MRI",
                bodyPart = "Brain",
                predictionResult = "Glioma",
                tumorType = "Glioma",
                processingStatus = "COMPLETED"
            ),
            MedicalReportItem(
                reportId = "r2",
                scanType = "X-Ray",
                bodyPart = "Chest",
                predictionResult = "Pneumonia Finding",
                tumorType = "Pneumonia Finding",
                processingStatus = "COMPLETED"
            ),
            MedicalReportItem(
                reportId = "r3",
                scanType = "MRI",
                bodyPart = "Brain",
                predictionResult = "Processing Failed",
                tumorType = "Glioma",
                processingStatus = "FAILED"
            ),
            MedicalReportItem(
                reportId = "r4",
                scanType = "MRI",
                bodyPart = "Brain",
                predictionResult = "No Tumor",
                tumorType = "No Tumor",
                processingStatus = "COMPLETED"
            )
        )

        val stats = LocalScanStore.computeStats(scans)
        assertEquals(4, stats.totalScans)
        assertEquals(3, stats.completedScans)
        assertEquals(1, stats.failedScans)
        assertEquals(3, stats.totalReports)
        assertEquals(1, stats.gliomaCount)
        assertEquals(0, stats.meningiomaCount)
        assertEquals(0, stats.pituitaryCount)
        assertEquals(1, stats.noTumorCount)
    }

    @Test
    fun mergeReportsDeduplicatesAndPreservesLocalPathsAndMetrics() {
        val local = listOf(
            MedicalReportItem(
                reportId = "rep_100",
                dateTime = "2026-12-11 10:00:00",
                originalPath = "/data/original.png",
                denoisedPath = "/data/denoised.png",
                pdfPath = "/data/report.pdf",
                psnr = 38.4,
                ssim = 0.9612,
                denoisingStatus = "COMPLETED",
                processingStatus = "COMPLETED"
            )
        )
        val remote = listOf(
            MedicalReportItem(
                reportId = "rep_100",
                dateTime = "2026-12-11 10:00:00",
                isReviewed = true,
                psnr = null,
                ssim = null
            ),
            MedicalReportItem(
                reportId = "rep_101",
                dateTime = "2026-12-11 11:00:00",
                isReviewed = false
            )
        )

        val merged = LocalScanStore.mergeReports(remote, local)
        assertEquals(2, merged.size)
        val firstRep100 = merged.first { it.reportId == "rep_100" }
        assertEquals(true, firstRep100.isReviewed)
        assertEquals("/data/denoised.png", firstRep100.denoisedPath)
        assertEquals(38.4, firstRep100.psnr ?: 0.0, 0.001)
        assertEquals(0.9612, firstRep100.ssim ?: 0.0, 0.0001)
    }
}
