package com.example.neuroclean.ai.engine

import com.example.neuroclean.ai.bodypart.BodyPart
import com.example.neuroclean.ai.scantype.ScanType
import com.google.firebase.Timestamp

data class MedicalAnalysis(
    val scanType: ScanType,
    val bodyPart: BodyPart,
    val diseaseDetected: Boolean,
    val diseaseName: String = "No Significant Abnormality Detected",
    val diseaseCategory: String = "Normal",
    val confidenceScore: Float = 95.0f,
    val severityLevel: String = "Low",
    val affectedRegion: String = "Normal Healthy Tissue",
    val riskLevel: String = "Low",
    val recommendation: String = "Routine annual health check-up.",
    val specialistType: String = "General Physician / Radiologist",
    val modelName: String = "Universal AI Engine v1.0",
    val analyzedAt: Timestamp = Timestamp.now(),
    val imageUrl: String = "",
    val psnr: Double? = null,
    val ssim: Double? = null
)
