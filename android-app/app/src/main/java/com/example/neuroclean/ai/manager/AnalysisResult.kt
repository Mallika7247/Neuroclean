package com.example.neuroclean.ai.manager

import com.example.neuroclean.ai.bodypart.BodyPart
import com.example.neuroclean.ai.scantype.ScanType
import com.google.firebase.Timestamp

data class AnalysisResult(
    val bodyPart: BodyPart,
    val scanType: ScanType,
    val diseaseName: String,
    val confidence: Float,
    val severity: String,
    val affectedRegion: String,
    val recommendation: String,
    val specialistType: String,
    val modelUsed: String,
    val timestamp: Timestamp = Timestamp.now(),
    val imageUrl: String = "",
    val psnr: Double? = null,
    val ssim: Double? = null,
    val allClassProbabilities: Map<String, Float>? = null,
    val inferenceStatus: String = "SUCCESS",
    val localizationStatus: String = "NOT_APPLICABLE",
    val localizationMethod: String = "NONE"
)

