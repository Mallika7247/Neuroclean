package com.example.neuroclean.utils

import android.util.Log
import com.google.firebase.Timestamp
import com.google.firebase.firestore.FirebaseFirestore

object NotificationEngine {
    private val firestore = FirebaseFirestore.getInstance()

    fun notifyAnalysisCompleted(patientId: String, reportId: String, diseaseName: String) {
        val notif = mapOf(
            "id" to "notif_${System.currentTimeMillis()}_$patientId",
            "userId" to patientId,
            "patientId" to patientId,
            "title" to "Analysis Completed",
            "message" to "Your AI medical scan analysis for $diseaseName is complete.",
            "type" to "Analysis Completed",
            "reportId" to reportId,
            "timestamp" to Timestamp.now(),
            "createdAt" to Timestamp.now(),
            "isRead" to false
        )
        sendNotification(notif)
    }

    fun notifyDoctorReviewed(patientId: String, reportId: String, doctorName: String) {
        val notif = mapOf(
            "id" to "notif_${System.currentTimeMillis()}_$patientId",
            "userId" to patientId,
            "patientId" to patientId,
            "title" to "Doctor Reviewed Report",
            "message" to "Dr. $doctorName has reviewed your medical scan report.",
            "type" to "Doctor Reviewed Report",
            "reportId" to reportId,
            "timestamp" to Timestamp.now(),
            "createdAt" to Timestamp.now(),
            "isRead" to false
        )
        sendNotification(notif)
    }

    fun notifyPrescriptionUploaded(patientId: String, prescriptionId: String, doctorName: String) {
        val notif = mapOf(
            "id" to "notif_${System.currentTimeMillis()}_$patientId",
            "userId" to patientId,
            "patientId" to patientId,
            "title" to "New Prescription Uploaded",
            "message" to "Dr. $doctorName has uploaded a new prescription for your scan.",
            "type" to "New Prescription Uploaded",
            "prescriptionId" to prescriptionId,
            "timestamp" to Timestamp.now(),
            "createdAt" to Timestamp.now(),
            "isRead" to false
        )
        sendNotification(notif)
    }

    fun notifyFollowUpReminder(patientId: String, doctorName: String, notes: String) {
        val notif = mapOf(
            "id" to "notif_${System.currentTimeMillis()}_$patientId",
            "userId" to patientId,
            "patientId" to patientId,
            "title" to "Follow-up Reminder",
            "message" to "Dr. $doctorName recommends a follow-up check-up: $notes",
            "type" to "Follow-up Reminder",
            "timestamp" to Timestamp.now(),
            "createdAt" to Timestamp.now(),
            "isRead" to false
        )
        sendNotification(notif)
    }

    private fun sendNotification(notifData: Map<String, Any>) {
        val id = notifData["id"] as String
        firestore.collection("notifications").document(id)
            .set(notifData)
            .addOnSuccessListener {
                Log.d("NotificationEngine", "Notification created: $id for user ${notifData["userId"]}")
            }
            .addOnFailureListener { e ->
                Log.e("NotificationEngine", "Failed to create notification: ${e.message}")
            }
    }
}
