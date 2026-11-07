package com.example.neuroclean.ai.engine

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import android.util.Log
import com.example.neuroclean.ai.bodypart.BodyPartDetector
import com.example.neuroclean.ai.manager.AIManager
import com.example.neuroclean.ai.manager.MedicalAnalysisExecutionResult
import com.example.neuroclean.ai.scantype.ScanTypeDetector
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

object DiseaseDetectionEngine {
    suspend fun analyze(
        context: Context,
        bitmap: Bitmap,
        imageUri: Uri,
        imageUrl: String = ""
    ): MedicalAnalysis {
        // Step 0: Validate Medical Image FIRST (Pipeline Guard)
        val validation = com.example.neuroclean.ai.validator.MedicalScanValidator.validate(context, bitmap)
        if (!validation.isValidMedicalScan) {
            Log.w("DiseaseEngine", "Rejection: Invalid non-medical image passed to DiseaseEngine. Halting disease inference.")
            return MedicalAnalysis(
                scanType = com.example.neuroclean.ai.scantype.ScanType.UNKNOWN,
                bodyPart = com.example.neuroclean.ai.bodypart.BodyPart.UNKNOWN,
                diseaseDetected = false,
                diseaseName = "Invalid Medical Image",
                diseaseCategory = "Rejected",
                confidenceScore = 0.0f,
                severityLevel = "N/A",
                affectedRegion = "N/A",
                riskLevel = "N/A",
                recommendation = com.example.neuroclean.ai.validator.MedicalScanValidator.REJECTION_MESSAGE,
                specialistType = "Radiologist / Physician",
                modelName = "N/A",
                analyzedAt = Timestamp.now(),
                imageUrl = imageUrl
            )
        }

        // Step 1: Detect Scan Type
        val scanType = ScanTypeDetector.detect(bitmap)

        // Step 2: Detect Body Part using TFLite bodypart_model.tflite
        val (bodyPart, bodyPartConfidence) = BodyPartDetector.detectWithClassifier(context, bitmap)

        Log.d("DiseaseEngine", "Step 1 & 2 Complete: ScanType=${scanType.displayName}, BodyPart=${bodyPart.displayName} (${bodyPartConfidence}%)")

        // Step 3: Select & Run AI Model via AIManager
        val executionResult = AIManager.analyze(context, scanType, bodyPart, imageUri)

        val analysis = when (executionResult) {
            is MedicalAnalysisExecutionResult.Success -> {
                val res = executionResult.result
                val isDisease = !res.diseaseName.contains("No Tumor", true) &&
                        !res.diseaseName.contains("Healthy", true) &&
                        !res.diseaseName.contains("Normal", true) &&
                        !res.diseaseName.contains("Evaluation", true) &&
                        !res.diseaseName.contains("Assessment", true)

                val displayDiseaseName = if (isDisease) {
                    res.diseaseName
                } else {
                    "Healthy / No Significant Abnormality Detected"
                }

                val recommendationText = if (!isDisease && res.confidence < 85.0f) {
                    "No significant abnormality detected. However, due to moderate confidence (${String.format(java.util.Locale.US, "%.1f", res.confidence)}%), a follow-up screening is recommended."
                } else {
                    res.recommendation
                }

                MedicalAnalysis(
                    scanType = scanType,
                    bodyPart = bodyPart,
                    diseaseDetected = isDisease,
                    diseaseName = displayDiseaseName,
                    diseaseCategory = if (isDisease) "Pathological Abnormality" else "Healthy",
                    confidenceScore = res.confidence,
                    severityLevel = if (isDisease) res.severity else "Low",
                    affectedRegion = res.affectedRegion,
                    riskLevel = if (isDisease) (if (res.severity == "High") "High" else "Moderate") else "Low",
                    recommendation = recommendationText,
                    specialistType = res.specialistType,
                    modelName = res.modelUsed,
                    analyzedAt = Timestamp.now(),
                    imageUrl = if (imageUrl.isNotBlank()) imageUrl else res.imageUrl,
                    psnr = res.psnr,
                    ssim = res.ssim
                )
            }
            is MedicalAnalysisExecutionResult.Unsupported -> {
                MedicalAnalysis(
                    scanType = scanType,
                    bodyPart = bodyPart,
                    diseaseDetected = false,
                    diseaseName = "Disease analysis unavailable for ${bodyPart.displayName}",
                    diseaseCategory = "Unsupported",
                    confidenceScore = 0.0f,
                    severityLevel = "N/A",
                    affectedRegion = "N/A",
                    riskLevel = "N/A",
                    recommendation = "Disease analysis is currently unavailable for ${bodyPart.displayName} scans. Please consult a qualified radiologist or physician for clinical evaluation.",
                    specialistType = "Radiologist / General Physician",
                    modelName = "N/A",
                    analyzedAt = Timestamp.now(),
                    imageUrl = imageUrl
                )
            }
        }

        // Save analysis to Firestore
        saveAnalysisToFirestore(analysis)
        return analysis
    }

    // Requirement 6: Save every analysis to Firestore
    private fun saveAnalysisToFirestore(analysis: MedicalAnalysis) {
        try {
            val firestore = FirebaseFirestore.getInstance()
            val auth = FirebaseAuth.getInstance()
            val userId = auth.currentUser?.uid ?: "anonymous"
            val docId = "analysis_${System.currentTimeMillis()}_$userId"

            val data = mapOf(
                "reportId" to docId,
                "userId" to userId,
                "patientUid" to userId,
                "patientName" to (auth.currentUser?.displayName ?: auth.currentUser?.email?.substringBefore("@") ?: "Patient"),
                "scanType" to analysis.scanType.displayName,
                "bodyPart" to analysis.bodyPart.displayName,
                "diseaseDetected" to analysis.diseaseDetected,
                "diseaseName" to analysis.diseaseName,
                "predictionResult" to analysis.diseaseName,
                "diseaseCategory" to analysis.diseaseCategory,
                "confidenceScore" to analysis.confidenceScore.toDouble(),
                "severity" to analysis.severityLevel,
                "severityLevel" to analysis.severityLevel,
                "affectedRegion" to analysis.affectedRegion,
                "brainRegion" to analysis.affectedRegion,
                "riskLevel" to analysis.riskLevel,
                "recommendations" to analysis.recommendation,
                "recommendedSpecialist" to analysis.specialistType,
                "modelName" to analysis.modelName,
                "modelVersion" to analysis.modelName,
                "analyzedAt" to analysis.analyzedAt,
                "timestamp" to analysis.analyzedAt,
                "uploadDateTime" to analysis.analyzedAt,
                "mriImageUrl" to analysis.imageUrl,
                "imageUrl" to analysis.imageUrl,
                "psnr" to analysis.psnr,
                "ssim" to analysis.ssim
            )

            firestore.collection("mri_reports").document(docId)
                .set(data)
                .addOnSuccessListener {
                    Log.d("DiseaseEngine", "Successfully saved MedicalAnalysis to Firestore: $docId")
                }
                .addOnFailureListener { e ->
                    Log.e("DiseaseEngine", "Failed to save MedicalAnalysis to Firestore: ${e.message}")
                }
        } catch (e: Exception) {
            Log.e("DiseaseEngine", "Error saving analysis record: ${e.message}")
        }
    }
}
