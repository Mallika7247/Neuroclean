package com.example.neuroclean.ai.classifier

import android.content.Context
import android.graphics.Bitmap
import android.util.Log
import com.example.neuroclean.ai.bodypart.BodyPart
import com.example.neuroclean.ai.bodypart.BodyPartDetector
import com.example.neuroclean.ai.scantype.ScanType
import com.example.neuroclean.ai.scantype.ScanTypeDetector
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

data class ClassificationVerificationResult(
    val scanType: ScanType,
    val bodyPart: BodyPart,
    val confidence: Float,
    val isValid: Boolean,
    val message: String = ""
)

object UniversalScanClassifier {
    fun classify(context: Context, bitmap: Bitmap): ClassificationVerificationResult {
        try {
            val validation = com.example.neuroclean.ai.validator.MedicalScanValidator.validate(context, bitmap)
            val detectedScanType = if (validation.isValidMedicalScan) ScanTypeDetector.detect(bitmap) else ScanType.UNKNOWN

            Log.d("UniversalClassifier", "Classification Result: ScanType=${detectedScanType.displayName}, BodyPart=${validation.detectedBodyPart.displayName}, Confidence=${validation.confidence}%, IsValid=${validation.isValidMedicalScan}")

            return ClassificationVerificationResult(
                scanType = detectedScanType,
                bodyPart = validation.detectedBodyPart,
                confidence = validation.confidence,
                isValid = validation.isValidMedicalScan,
                message = if (validation.isValidMedicalScan) validation.message else com.example.neuroclean.ai.validator.MedicalScanValidator.REJECTION_MESSAGE
            )
        } catch (e: Exception) {
            Log.e("UniversalClassifier", "Error during classification: ${e.message}", e)
            return ClassificationVerificationResult(
                scanType = ScanType.UNKNOWN,
                bodyPart = BodyPart.UNKNOWN,
                confidence = 0.0f,
                isValid = false,
                message = com.example.neuroclean.ai.validator.MedicalScanValidator.REJECTION_MESSAGE
            )
        }
    }

    fun classify(bitmap: Bitmap): ClassificationVerificationResult {
        Log.w("UniversalClassifier", "classify(bitmap) called without Context. Context is required for TFLite bodypart classifier.")
        return ClassificationVerificationResult(
            scanType = ScanType.UNKNOWN,
            bodyPart = BodyPart.UNKNOWN,
            confidence = 0.0f,
            isValid = false,
            message = com.example.neuroclean.ai.validator.MedicalScanValidator.REJECTION_MESSAGE
        )
    }

    // Requirement 5: Save scan metadata to Firestore
    fun saveScanMetadataToFirestore(
        result: ClassificationVerificationResult,
        imageUrl: String = "",
        onComplete: () -> Unit = {}
    ) {
        try {
            val auth = FirebaseAuth.getInstance()
            val firestore = FirebaseFirestore.getInstance()
            val patientId = auth.currentUser?.uid ?: "anonymous"
            val timestamp = Timestamp.now()
            val docId = "scan_${System.currentTimeMillis()}_$patientId"

            val metadata = mapOf(
                "scanId" to docId,
                "patientId" to patientId,
                "uid" to patientId,
                "scanType" to result.scanType.displayName,
                "bodyPart" to result.bodyPart.displayName,
                "confidence" to result.confidence.toDouble(),
                "confidenceString" to "${String.format(java.util.Locale.US, "%.1f", result.confidence)}%",
                "uploadedAt" to timestamp,
                "createdAt" to timestamp,
                "imageUrl" to imageUrl,
                "mriImageUrl" to imageUrl,
                "status" to if (result.isValid) "Verified" else "Verification Failed"
            )

            firestore.collection("mri_scans").document(docId)
                .set(metadata)
                .addOnSuccessListener {
                    Log.d("UniversalClassifier", "Scan metadata saved to Firestore mri_scans: docId=$docId")
                    onComplete()
                }
                .addOnFailureListener { e ->
                    Log.e("UniversalClassifier", "Failed to save scan metadata to Firestore: ${e.message}")
                    onComplete()
                }
        } catch (e: Exception) {
            Log.e("UniversalClassifier", "Error saving metadata to Firestore: ${e.message}")
            onComplete()
        }
    }
}
