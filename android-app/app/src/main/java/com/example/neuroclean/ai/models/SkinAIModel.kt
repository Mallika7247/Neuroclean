package com.example.neuroclean.ai.models

import android.net.Uri
import com.example.neuroclean.ai.bodypart.BodyPart
import com.example.neuroclean.ai.manager.AnalysisResult
import com.example.neuroclean.ai.manager.MedicalAIModel
import com.example.neuroclean.ai.scantype.ScanType
import com.google.firebase.Timestamp

class SkinAIModel : MedicalAIModel {
    override val modelName: String = "Skin Analysis Domain"
    override val supportedScanType: ScanType = ScanType.UNKNOWN
    override val supportedBodyPart: BodyPart = BodyPart.SKIN

    override suspend fun analyze(imageUri: Uri): AnalysisResult {
        return AnalysisResult(
            bodyPart = supportedBodyPart,
            scanType = supportedScanType,
            diseaseName = "Specialized disease model is not available yet.",
            confidence = 0.0f,
            severity = "N/A",
            affectedRegion = "Dermatological Domain",
            recommendation = "No specialized skin disease classification TFLite model is currently registered.",
            specialistType = "Dermatologist",
            modelUsed = "N/A",
            timestamp = Timestamp.now(),
            imageUrl = imageUri.toString(),
            psnr = null,
            ssim = null
        )
    }
}
