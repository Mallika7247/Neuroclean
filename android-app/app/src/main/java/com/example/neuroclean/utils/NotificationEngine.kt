package com.example.neuroclean.utils

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.neuroclean.MainActivity
import com.example.neuroclean.R
import com.google.firebase.Timestamp
import com.google.firebase.firestore.FirebaseFirestore

object NotificationEngine {
    private val firestore = FirebaseFirestore.getInstance()

    const val CHANNEL_SCANS = "neuroclean_scans"
    const val CHANNEL_REPORTS = "neuroclean_reports"
    const val CHANNEL_GENERAL = "neuroclean_general"
    const val PREFS_NAME = "neuroclean_prefs"

    fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
            val channels = listOf(
                NotificationChannel(CHANNEL_SCANS, "Scan Processing Alerts", NotificationManager.IMPORTANCE_HIGH).apply {
                    description = "Notifications when AI MRI/X-Ray denoising and analysis completes."
                },
                NotificationChannel(CHANNEL_REPORTS, "Diagnostic Reports", NotificationManager.IMPORTANCE_DEFAULT).apply {
                    description = "Notifications when diagnostic reports become available."
                },
                NotificationChannel(CHANNEL_GENERAL, "General Alerts", NotificationManager.IMPORTANCE_DEFAULT).apply {
                    description = "General NeuroClean clinical workstation alerts."
                }
            )
            channels.forEach { manager.createNotificationChannel(it) }
        }
    }

    private fun isAllowed(context: Context?, prefKey: String): Boolean {
        if (context == null) return true
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        if (!prefs.getBoolean("notifications_enabled", true)) return false
        return prefs.getBoolean(prefKey, true)
    }

    private fun showSystemNotification(
        context: Context?,
        channelId: String,
        title: String,
        message: String,
        targetScreen: String = "notifications"
    ) {
        if (context == null) return
        try {
            ensureChannels(context)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                val granted = ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED
                if (!granted) return
            }

            val intent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra("extra_target_screen", targetScreen)
            }
            val pendingIntent = PendingIntent.getActivity(
                context,
                title.hashCode(),
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val notification = NotificationCompat.Builder(context, channelId)
                .setSmallIcon(R.drawable.ic_launcher_foreground)
                .setContentTitle(title)
                .setContentText(message)
                .setStyle(NotificationCompat.BigTextStyle().bigText(message))
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setAutoCancel(true)
                .setContentIntent(pendingIntent)
                .build()

            NotificationManagerCompat.from(context).notify((System.currentTimeMillis() and 0x7FFFFFFF).toInt(), notification)
        } catch (e: Exception) {
            Log.w("NotificationEngine", "System notification skipped: ${e.message}")
        }
    }

    fun notifyAnalysisCompleted(
        patientId: String,
        reportId: String,
        diseaseName: String,
        context: Context? = null
    ) {
        if (!isAllowed(context, "scan_completion_alerts")) return
        val title = "Scan Processing Completed"
        val message = "Your AI medical scan analysis for $diseaseName is complete."
        val notif = mapOf(
            "id" to "notif_${System.currentTimeMillis()}_$patientId",
            "userId" to patientId,
            "patientId" to patientId,
            "title" to title,
            "message" to message,
            "type" to "Analysis Completed",
            "reportId" to reportId,
            "timestamp" to Timestamp.now(),
            "createdAt" to Timestamp.now(),
            "isRead" to false
        )
        sendNotification(context, notif)
        showSystemNotification(context, CHANNEL_SCANS, title, message, "notifications")
    }

    fun notifyReportAvailable(
        patientId: String,
        reportId: String,
        context: Context? = null
    ) {
        if (!isAllowed(context, "report_alerts")) return
        val title = "Diagnostic Report Available"
        val message = "Medical scan report $reportId is ready for review."
        val notif = mapOf(
            "id" to "notif_rep_${System.currentTimeMillis()}_$patientId",
            "userId" to patientId,
            "patientId" to patientId,
            "title" to title,
            "message" to message,
            "type" to "New Report Available",
            "reportId" to reportId,
            "timestamp" to Timestamp.now(),
            "createdAt" to Timestamp.now(),
            "isRead" to false
        )
        sendNotification(context, notif)
        showSystemNotification(context, CHANNEL_REPORTS, title, message, "notifications")
    }

    fun notifyDoctorReviewed(patientId: String, reportId: String, doctorName: String, context: Context? = null) {
        if (!isAllowed(context, "report_alerts")) return
        val title = "Doctor Reviewed Report"
        val message = "Dr. $doctorName has reviewed your medical scan report."
        val notif = mapOf(
            "id" to "notif_${System.currentTimeMillis()}_$patientId",
            "userId" to patientId,
            "patientId" to patientId,
            "title" to title,
            "message" to message,
            "type" to "Doctor Reviewed Report",
            "reportId" to reportId,
            "timestamp" to Timestamp.now(),
            "createdAt" to Timestamp.now(),
            "isRead" to false
        )
        sendNotification(context, notif)
        showSystemNotification(context, CHANNEL_REPORTS, title, message, "notifications")
    }

    fun notifyPrescriptionUploaded(patientId: String, prescriptionId: String, doctorName: String, context: Context? = null) {
        if (!isAllowed(context, "general_alerts")) return
        val title = "New Prescription Uploaded"
        val message = "Dr. $doctorName has uploaded a new prescription for your scan."
        val notif = mapOf(
            "id" to "notif_${System.currentTimeMillis()}_$patientId",
            "userId" to patientId,
            "patientId" to patientId,
            "title" to title,
            "message" to message,
            "type" to "New Prescription Uploaded",
            "prescriptionId" to prescriptionId,
            "timestamp" to Timestamp.now(),
            "createdAt" to Timestamp.now(),
            "isRead" to false
        )
        sendNotification(context, notif)
        showSystemNotification(context, CHANNEL_GENERAL, title, message, "notifications")
    }

    fun notifyFollowUpReminder(patientId: String, doctorName: String, notes: String, context: Context? = null) {
        if (!isAllowed(context, "general_alerts")) return
        val title = "Follow-up Reminder"
        val message = "Dr. $doctorName recommends a follow-up check-up: $notes"
        val notif = mapOf(
            "id" to "notif_${System.currentTimeMillis()}_$patientId",
            "userId" to patientId,
            "patientId" to patientId,
            "title" to title,
            "message" to message,
            "type" to "Follow-up Reminder",
            "timestamp" to Timestamp.now(),
            "createdAt" to Timestamp.now(),
            "isRead" to false
        )
        sendNotification(context, notif)
        showSystemNotification(context, CHANNEL_GENERAL, title, message, "notifications")
    }

    private fun sendNotification(context: Context?, notifData: Map<String, Any>) {
        val id = notifData["id"] as String
        val uid = (notifData["userId"] as? String).orEmpty()
        com.example.neuroclean.repository.LocalScanStore.saveNotification(
            context = context,
            userId = uid,
            model = com.example.neuroclean.model.NotificationModel(
                id = id,
                userId = uid,
                senderId = (notifData["patientId"] as? String).orEmpty(),
                title = (notifData["title"] as? String).orEmpty(),
                message = (notifData["message"] as? String).orEmpty(),
                type = (notifData["type"] as? String) ?: "GENERAL",
                timestamp = (notifData["timestamp"] as? Timestamp) ?: Timestamp.now(),
                isRead = false
            )
        )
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
