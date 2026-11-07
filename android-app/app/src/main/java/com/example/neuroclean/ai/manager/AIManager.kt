package com.example.neuroclean.ai.manager

import android.content.Context
import android.net.Uri
import android.util.Log
import com.example.neuroclean.ai.bodypart.BodyPart
import com.example.neuroclean.ai.models.*
import com.example.neuroclean.ai.scantype.ScanType
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

sealed class MedicalAnalysisExecutionResult {
    data class Success(val model: MedicalAIModel, val result: AnalysisResult) : MedicalAnalysisExecutionResult()
    data class Unsupported(val message: String = "This scan type is currently unsupported.") : MedicalAnalysisExecutionResult()
}

object AIManager {
    private val registeredModels = mutableListOf<MedicalAIModel>()

    fun initialize(context: Context) {
        registerModel(BrainAIModel(context))
        registerModel(ChestAIModel(context))
        registerModel(BoneAIModel(context))
        registerModel(LiverAIModel())
        registerModel(KidneyAIModel())
        registerModel(BreastAIModel())
        registerModel(SkinAIModel())
        registerModel(EyeAIModel())
    }

    // Requirement 10: Plug-and-play registration
    fun registerModel(model: MedicalAIModel) {
        val existingIndex = registeredModels.indexOfFirst { it.supportedBodyPart == model.supportedBodyPart }
        if (existingIndex >= 0) {
            registeredModels[existingIndex] = model
        } else {
            registeredModels.add(model)
        }
        Log.d("AIManager", "Registered model: ${model.modelName} (ScanType=${model.supportedScanType.name}, BodyPart=${model.supportedBodyPart.name})")
    }

    // Requirement 2: Find correct AI model automatically based on Scan Type & Body Part
    fun findModel(scanType: ScanType, bodyPart: BodyPart): MedicalAIModel? {
        return registeredModels.firstOrNull {
            it.supportedBodyPart == bodyPart
        } ?: registeredModels.firstOrNull {
            it.supportedBodyPart == BodyPart.UNKNOWN
        }
    }

    suspend fun analyze(context: Context, scanType: ScanType, bodyPart: BodyPart, imageUri: Uri): MedicalAnalysisExecutionResult {
        val model = when (bodyPart) {
            BodyPart.BONE -> BoneAIModel(context)
            BodyPart.CHEST -> ChestAIModel(context)
            BodyPart.BRAIN -> BrainAIModel(context)
            else -> null
        }

        Log.d("ROUTING_TRACE", "BODY_PART_RESULT = ${bodyPart.name.lowercase()}")
        
        return if (model != null) {
            val selectedModelFile = when (bodyPart) {
                BodyPart.BONE -> "bone_fracture_model.tflite"
                BodyPart.CHEST -> "chest_xray_model.tflite"
                BodyPart.BRAIN -> "brain_tumor_model.tflite"
                else -> model.modelName
            }
            Log.d("ROUTING_TRACE", "SELECTED_DOMAIN_MODEL = $selectedModelFile")
            Log.d("AIManager", "Running matched model: ${model.modelName} for ScanType=${scanType.displayName}, BodyPart=${bodyPart.displayName}")
            
            val result = model.analyze(imageUri)
            
            Log.d("ROUTING_TRACE", "FINAL_RESULT_BODY_PART = ${result.bodyPart.displayName.lowercase()}")
            Log.d("ROUTING_TRACE", "FINAL_RESULT = ${result.diseaseName}")
            
            saveResultToFirestore(result)
            MedicalAnalysisExecutionResult.Success(model, result)
        } else {
            Log.w("AIManager", "No trained model available for ScanType=${scanType.displayName}, BodyPart=${bodyPart.displayName}")
            MedicalAnalysisExecutionResult.Unsupported("No trained model available for this scan type.")
        }
    }

    suspend fun analyze(scanType: ScanType, bodyPart: BodyPart, imageUri: Uri): MedicalAnalysisExecutionResult {
        val context = com.example.neuroclean.NeuroCleanApplication.instance
        return analyze(context, scanType, bodyPart, imageUri)
    }

    // Requirement 9: Save AnalysisResult to Firestore
    private fun saveResultToFirestore(result: AnalysisResult) {
        try {
            val firestore = FirebaseFirestore.getInstance()
            val auth = FirebaseAuth.getInstance()
            val userId = auth.currentUser?.uid ?: "anonymous"
            val reportId = "report_${System.currentTimeMillis()}_$userId"

            val record = mapOf(
                "reportId" to reportId,
                "userId" to userId,
                "patientUid" to userId,
                "bodyPart" to result.bodyPart.displayName,
                "scanType" to result.scanType.displayName,
                "diseaseName" to result.diseaseName,
                "predictionResult" to result.diseaseName,
                "confidenceScore" to result.confidence.toDouble(),
                "severity" to result.severity,
                "affectedRegion" to result.affectedRegion,
                "brainRegion" to result.affectedRegion,
                "recommendations" to result.recommendation,
                "recommendedSpecialist" to result.specialistType,
                "modelUsed" to result.modelUsed,
                "mriImageUrl" to result.imageUrl,
                "psnr" to result.psnr,
                "ssim" to result.ssim,
                "timestamp" to result.timestamp,
                "createdAt" to result.timestamp
            )

            firestore.collection("mri_reports").document(reportId)
                .set(record)
                .addOnSuccessListener {
                    Log.d("AIManager", "AnalysisResult saved to Firestore mri_reports with docId: $reportId")
                }
                .addOnFailureListener { e ->
                    Log.e("AIManager", "Failed to save AnalysisResult to Firestore: ${e.message}", e)
                }
        } catch (e: Exception) {
            Log.e("AIManager", "Error saving AnalysisResult to Firestore: ${e.message}", e)
        }
    }
}
