package com.example.neuroclean.ai.engine

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await

data class HealthMetricsResult(
    val healthScore: Int, // 0 to 100
    val recoveryStatus: String, // "Improving", "Stable", "Needs Attention", "Critical"
    val latestDisease: String,
    val totalScans: Int,
    val nextFollowUpDate: String
)

object HealthScoreEngine {
    suspend fun calculateHealthMetrics(userId: String): HealthMetricsResult {
        val firestore = FirebaseFirestore.getInstance()
        var score = 85
        var status = "Stable"
        var latestDisease = "Healthy / Normal"
        var scanCount = 0
        var followUpDate = "No pending follow-up"

        try {
            val uid = userId.ifEmpty { FirebaseAuth.getInstance().currentUser?.uid ?: "" }
            if (uid.isNotEmpty()) {
                val snapshot = firestore.collection("medicalReports")
                    .whereEqualTo("userId", uid)
                    .get()
                    .await()

                scanCount = snapshot.size()
                if (scanCount > 0) {
                    val reports = snapshot.documents.sortedByDescending {
                        (it.data?.get("uploadDateTime") as? com.google.firebase.Timestamp)?.seconds ?: 0L
                    }
                    val latest = reports.first().data
                    val diseaseName = latest?.get("predictionResult") as? String ?: (latest?.get("diseaseName") as? String ?: "Healthy")
                    val severity = latest?.get("severity") as? String ?: "Low"
                    latestDisease = diseaseName

                    when (severity.lowercase()) {
                        "high", "critical" -> {
                            score -= 30
                            status = "Critical"
                        }
                        "moderate" -> {
                            score -= 15
                            status = "Needs Attention"
                        }
                        else -> {
                            score += 10
                            status = if (scanCount >= 2) "Improving" else "Stable"
                        }
                    }

                    val isReviewed = latest?.get("isReviewed") as? Boolean ?: false
                    if (isReviewed) {
                        score += 5
                    }
                }
            }
        } catch (e: Exception) {
            android.util.Log.e("HealthScoreEngine", "Error calculating health score: ${e.message}")
        }

        val clampedScore = score.coerceIn(0, 100)
        return HealthMetricsResult(
            healthScore = clampedScore,
            recoveryStatus = status,
            latestDisease = latestDisease,
            totalScans = scanCount,
            nextFollowUpDate = followUpDate
        )
    }
}
