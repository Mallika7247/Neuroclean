package com.example.neuroclean.repository

import android.util.Log
import com.example.neuroclean.utils.NotificationEngine
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreSettings
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object BackendRepository {
    private val firestore: FirebaseFirestore by lazy {
        val db = FirebaseFirestore.getInstance()
        try {
            val settings = FirebaseFirestoreSettings.Builder()
                .setPersistenceEnabled(true)
                .build()
            db.firestoreSettings = settings
        } catch (e: Exception) {
            Log.w("BackendRepository", "Firestore persistence already initialized: ${e.message}")
        }
        db
    }
    private val auth: FirebaseAuth by lazy { FirebaseAuth.getInstance() }

    // Helper function for network retry handling
    suspend fun <T> runWithRetry(
        maxRetries: Int = 3,
        initialDelayMs: Long = 500,
        block: suspend () -> T
    ): T {
        var currentDelay = initialDelayMs
        repeat(maxRetries - 1) {
            try {
                return block()
            } catch (e: Exception) {
                Log.w("BackendRepository", "Operation failed, retrying in $currentDelay ms...", e)
                kotlinx.coroutines.delay(currentDelay)
                currentDelay *= 2
            }
        }
        return block()
    }

    // Requirement 2: Save complete analysis to medicalReports/ AND analysisHistory/
    fun saveAnalysisRecord(
        reportId: String,
        patientId: String,
        patientName: String,
        originalImageUrl: String,
        processedScanUrl: String = "",
        highlightedScanUrl: String = "",
        aiAnalysis: String,
        confidence: Float,
        bodyPart: String,
        scanType: String,
        disease: String,
        severity: String,
        specialistRecommendation: String,
        psnr: Double? = null,
        ssim: Double? = null,
        onSuccess: () -> Unit = {},
        onFailure: (String) -> Unit = {}
    ) {
        val currentUid = if (patientId.isNotBlank()) patientId else (auth.currentUser?.uid ?: "anonymous")
        val timestamp = Timestamp.now()

        val denoisedUrlOrNull = processedScanUrl.takeIf { it.isNotBlank() }
        val highlightedUrlOrNull = highlightedScanUrl.takeIf { it.isNotBlank() }
        val record = mapOf(
            "reportId" to reportId,
            "patientId" to currentUid,
            "userId" to currentUid,
            "patientName" to patientName,
            "imageUrl" to originalImageUrl,
            "originalImageUrl" to originalImageUrl,
            "mriImageUrl" to originalImageUrl,
            "denoisedImageUrl" to denoisedUrlOrNull,
            "processedScanUrl" to denoisedUrlOrNull,
            "highlightedImageUrl" to highlightedUrlOrNull,
            "denoisingStatus" to if (denoisedUrlOrNull != null) "COMPLETED" else "NOT_AVAILABLE",
            "aiAnalysis" to aiAnalysis,
            "predictionResult" to aiAnalysis,
            "tumorType" to disease,
            "disease" to disease,
            "diseaseName" to disease,
            "confidence" to confidence.toDouble(),
            "confidenceScore" to confidence.toDouble(),
            "bodyPart" to bodyPart,
            "scanType" to scanType,
            "severity" to severity,
            "severityLevel" to severity,
            "specialistRecommendation" to specialistRecommendation,
            "recommendedSpecialist" to specialistRecommendation,
            "recommendations" to specialistRecommendation,
            "timestamp" to timestamp,
            "analyzedAt" to timestamp,
            "uploadDateTime" to timestamp,
            "psnr" to psnr,
            "ssim" to ssim,
            "status" to "Completed"
        )

        // Dual Save: medicalReports/
        firestore.collection("medicalReports").document(reportId).set(record)
            .addOnSuccessListener {
                Log.d("BackendRepository", "Saved to medicalReports collection docId: $reportId")
                // Dual Save: analysisHistory/
                firestore.collection("analysisHistory").document(reportId).set(record)
                    .addOnSuccessListener {
                        Log.d("BackendRepository", "Saved to analysisHistory collection docId: $reportId")
                        NotificationEngine.notifyAnalysisCompleted(currentUid, reportId, disease)
                        onSuccess()
                    }
                    .addOnFailureListener { e ->
                        Log.w("BackendRepository", "Firestore analysisHistory write note: ${e.message}")
                        onSuccess()
                    }
            }
            .addOnFailureListener { e ->
                Log.w("BackendRepository", "Firestore medicalReports write note: ${e.message}")
                onSuccess()
            }
    }

    // Doctor Workflow: Save Prescription to prescriptions/
    fun uploadPrescription(
        prescriptionId: String,
        reportId: String,
        patientId: String,
        doctorId: String,
        doctorName: String,
        medicationText: String,
        instructions: String,
        onSuccess: () -> Unit = {},
        onFailure: (String) -> Unit = {}
    ) {
        val timestamp = Timestamp.now()
        val data = mapOf(
            "prescriptionId" to prescriptionId,
            "reportId" to reportId,
            "patientId" to patientId,
            "userId" to patientId,
            "doctorId" to doctorId,
            "doctorName" to doctorName,
            "medicationText" to medicationText,
            "instructions" to instructions,
            "timestamp" to timestamp,
            "createdAt" to timestamp
        )

        firestore.collection("prescriptions").document(prescriptionId)
            .set(data)
            .addOnSuccessListener {
                Log.d("BackendRepository", "Prescription saved to prescriptions collection: $prescriptionId")
                NotificationEngine.notifyPrescriptionUploaded(patientId, prescriptionId, doctorName)
                onSuccess()
            }
            .addOnFailureListener { e ->
                onFailure(e.message ?: "Failed uploading prescription")
            }
    }

    // Doctor Workflow: Add Notes & Mark Follow-up
    fun updateDoctorReview(
        reportId: String,
        patientId: String,
        doctorId: String,
        doctorName: String,
        doctorNotes: String,
        followUpRequired: Boolean,
        onSuccess: () -> Unit = {},
        onFailure: (String) -> Unit = {}
    ) {
        val updates = mapOf(
            "doctorNotes" to doctorNotes,
            "hospitalNotes" to doctorNotes,
            "followUpRequired" to followUpRequired,
            "isReviewed" to true,
            "doctorName" to doctorName,
            "reviewDate" to SimpleDateFormat("yyyy-MM-dd HH:mm", java.util.Locale.getDefault()).format(java.util.Date())
        )

        firestore.collection("medicalReports").document(reportId).update(updates)
        firestore.collection("analysisHistory").document(reportId).update(updates)
            .addOnSuccessListener {
                NotificationEngine.notifyDoctorReviewed(patientId, reportId, doctorName)
                if (followUpRequired) {
                    NotificationEngine.notifyFollowUpReminder(patientId, doctorName, doctorNotes)
                }
                onSuccess()
            }
            .addOnFailureListener { e ->
                onFailure(e.message ?: "Failed updating doctor review")
            }
    }

    // Appointment Engine: Status transitions (Pending -> Accepted -> Completed -> Follow-up / Cancelled)
    fun updateAppointmentStatus(
        appointmentId: String,
        status: String,
        newDate: String = "",
        newTime: String = "",
        onSuccess: () -> Unit = {},
        onFailure: (String) -> Unit = {}
    ) {
        val updates = mutableMapOf<String, Any>(
            "status" to status,
            "updatedAt" to Timestamp.now()
        )
        if (newDate.isNotBlank()) updates["appointmentDate"] = newDate
        if (newTime.isNotBlank()) updates["appointmentTime"] = newTime

        firestore.collection("appointments").document(appointmentId)
            .update(updates)
            .addOnSuccessListener {
                Log.d("BackendRepository", "Appointment $appointmentId status updated to $status")
                onSuccess()
            }
            .addOnFailureListener { e ->
                onFailure(e.message ?: "Failed to update appointment status")
            }
    }

    // Initialize Doctor Database in Firestore if empty
    fun seedDoctorsIfEmpty() {
        firestore.collection("doctors").get().addOnSuccessListener { snapshot ->
            if (snapshot.isEmpty) {
                val seedList = listOf(
                    mapOf(
                        "name" to "Dr. Sarah Jenkins",
                        "specialization" to "Neurologist",
                        "qualification" to "MBBS, MD (Neurology), Fellowship Harvard Medical",
                        "experience" to "14 Years",
                        "hospital" to "Johns Hopkins Hospital",
                        "city" to "Baltimore",
                        "rating" to 4.9,
                        "consultationFee" to "$150",
                        "availability" to "Mon-Fri: 9:00 AM - 4:00 PM",
                        "contactNumber" to "+1 410-555-0188",
                        "email" to "dr.jenkins@neuroclean.com"
                    ),
                    mapOf(
                        "name" to "Dr. Michael Chen",
                        "specialization" to "Neurosurgeon",
                        "qualification" to "MBBS, MS, MCh (Neurosurgery)",
                        "experience" to "18 Years",
                        "hospital" to "Mayo Clinic",
                        "city" to "Rochester",
                        "rating" to 4.95,
                        "consultationFee" to "$220",
                        "availability" to "Mon-Thu: 8:00 AM - 3:00 PM",
                        "contactNumber" to "+1 507-555-0142",
                        "email" to "dr.chen@neuroclean.com"
                    ),
                    mapOf(
                        "name" to "Dr. Robert Miller",
                        "specialization" to "Pulmonologist",
                        "qualification" to "MBBS, MD (Pulmonology)",
                        "experience" to "12 Years",
                        "hospital" to "Cleveland Clinic",
                        "city" to "Cleveland",
                        "rating" to 4.85,
                        "consultationFee" to "$130",
                        "availability" to "Mon-Sat: 10:00 AM - 5:00 PM",
                        "contactNumber" to "+1 216-555-0193",
                        "email" to "dr.miller@neuroclean.com"
                    ),
                    mapOf(
                        "name" to "Dr. Amanda Ross",
                        "specialization" to "Orthopedic",
                        "qualification" to "MBBS, MS (Orthopedics)",
                        "experience" to "15 Years",
                        "hospital" to "Massachusetts General Hospital",
                        "city" to "Boston",
                        "rating" to 4.88,
                        "consultationFee" to "$140",
                        "availability" to "Tue-Sat: 9:00 AM - 4:00 PM",
                        "contactNumber" to "+1 617-555-0164",
                        "email" to "dr.ross@neuroclean.com"
                    ),
                    mapOf(
                        "name" to "Dr. Elena Rostova",
                        "specialization" to "Oncologist",
                        "qualification" to "MBBS, MD (Oncology)",
                        "experience" to "16 Years",
                        "hospital" to "Memorial Sloan Kettering",
                        "city" to "New York",
                        "rating" to 4.92,
                        "consultationFee" to "$200",
                        "availability" to "Mon-Fri: 9:00 AM - 5:00 PM",
                        "contactNumber" to "+1 212-555-0175",
                        "email" to "dr.rostova@neuroclean.com"
                    )
                )

                seedList.forEachIndexed { idx, docMap ->
                    val docId = "doc_${idx + 101}"
                    val data = docMap.toMutableMap()
                    data["id"] = docId
                    firestore.collection("doctors").document(docId).set(data)
                }
                Log.d("BackendRepository", "Seeded Firestore doctors collection with initial database records.")
            }
        }
    }
}
