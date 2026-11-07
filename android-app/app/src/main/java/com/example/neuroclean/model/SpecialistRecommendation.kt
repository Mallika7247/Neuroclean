package com.example.neuroclean.model

import com.example.neuroclean.ai.bodypart.BodyPart
import com.example.neuroclean.ai.engine.SpecialistRecommendationEngine

data class SpecialistRecommendation(
    val specialistType: String,
    val title: String,
    val description: String,
    val urgencyLevel: String = "Normal"
) {
    companion object {
        fun getRecommendedSpecialists(prediction: String): List<SpecialistRecommendation> {
            val predLower = prediction.lowercase()
            return when {
                predLower.contains("glioma") -> listOf(
                    SpecialistRecommendation("Neurosurgeon", "Neurosurgery Consultation", "Specialized in surgical intervention for brain lesions.", "High"),
                    SpecialistRecommendation("Neurologist", "Neuro-Oncology Review", "Specialized in non-surgical neurological tumor management.", "High")
                )
                predLower.contains("meningioma") -> listOf(
                    SpecialistRecommendation("Neurologist", "Neurological Evaluation", "Comprehensive evaluation of brain tissue and membranes.", "Moderate"),
                    SpecialistRecommendation("Neurosurgeon", "Surgical Assessment", "Specialist evaluation for meningeal lesion monitoring.", "Moderate")
                )
                predLower.contains("pituitary") -> listOf(
                    SpecialistRecommendation("Endocrinologist", "Endocrine System Evaluation", "Hormonal and pituitary gland balance assessment.", "Moderate"),
                    SpecialistRecommendation("Neurologist", "Neurological Follow-up", "Visual fields and optic chiasm pressure evaluation.", "Moderate")
                )
                else -> listOf(
                    SpecialistRecommendation("Neurologist", "General Neurological Review", "Standard neurological screening and routine check-up.", "Low"),
                    SpecialistRecommendation("Radiologist", "Imaging Verification", "Diagnostic radiology verification.", "Low")
                )
            }
        }

        fun getRecommendationTitle(prediction: String): String {
            return if (prediction.contains("No Tumor", true) || prediction.contains("Healthy", true) || prediction.contains("Normal", true)) {
                "Healthy Scan - Routine Check-up Recommended"
            } else {
                "Recommended Specialists for $prediction"
            }
        }

        fun getRecommendationReason(prediction: String): String {
            return if (prediction.contains("No Tumor", true) || prediction.contains("Healthy", true) || prediction.contains("Normal", true)) {
                "No abnormal focal lesion was identified. Annual routine check-up with a General Physician or Neurologist is recommended."
            } else {
                "Based on the detected signal anomaly ($prediction), consultation with the following medical specialists is recommended."
            }
        }
    }
}
