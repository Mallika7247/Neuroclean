package com.example.neuroclean

import com.example.neuroclean.repository.BackendSyncClient
import com.example.neuroclean.repository.LocalScanStore
import com.example.neuroclean.screens.MedicalReportItem
import com.example.neuroclean.screens.resolveClinicalFindingMetadata
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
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

    @Test
    fun resolveClinicalFindingMetadataMatchesSeverityAcrossFindings() {
        assertEquals("High", resolveClinicalFindingMetadata("Brain", "Glioma").severity)
        assertEquals("Moderate", resolveClinicalFindingMetadata("Brain", "Meningioma").severity)
        assertEquals("Moderate", resolveClinicalFindingMetadata("Brain", "Pituitary").severity)
        assertEquals("Low", resolveClinicalFindingMetadata("Brain", "No Brain Tumor Detected").severity)
        assertEquals("Review Required", resolveClinicalFindingMetadata("Brain", "Uncertain Brain MRI Finding (Clinical Review Required)").severity)
    }

    @Test
    fun buildSyncFieldsIncludesCalculatedNoiseMetricsAndHandlesLegacyNulls() {
        val withNoise = MedicalReportItem(
            reportId = "rep_noise_1",
            scanType = "MRI",
            bodyPart = "Brain",
            predictionResult = "Glioma",
            severity = "High",
            psnr = 28.4,
            ssim = 0.89,
            noiseLevel = "Heavy Noise",
            inputNoiseSigma = 18.2,
            outputNoiseSigma = 1.9,
            noiseReductionPercent = 89.6,
            edgePreservationRatio = 0.72
        )
        val fullFields = BackendSyncClient.buildSyncFields(withNoise)
        assertEquals("Heavy Noise", fullFields["noiseLevel"])
        assertEquals("18.2", fullFields["inputNoiseSigma"])
        assertEquals("1.9", fullFields["outputNoiseSigma"])
        assertEquals("89.6", fullFields["noiseReductionPercent"])
        assertEquals("0.72", fullFields["edgePreservationRatio"])

        val legacyScan = MedicalReportItem(
            reportId = "rep_legacy_1",
            scanType = "MRI",
            bodyPart = "Brain",
            predictionResult = "No Brain Tumor Detected",
            severity = "Low"
        )
        val legacyFields = BackendSyncClient.buildSyncFields(legacyScan)
        assertFalse(legacyFields.containsKey("noiseLevel"))
        assertFalse(legacyFields.containsKey("inputNoiseSigma"))
        assertFalse(legacyFields.containsKey("outputNoiseSigma"))
        assertFalse(legacyFields.containsKey("noiseReductionPercent"))
        assertFalse(legacyFields.containsKey("edgePreservationRatio"))
        assertTrue(legacyFields.containsKey("reportId"))
    }
}
