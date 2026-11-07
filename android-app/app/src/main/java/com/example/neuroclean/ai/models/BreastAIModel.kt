package com.example.neuroclean.ai.models

import android.net.Uri
import com.example.neuroclean.ai.bodypart.BodyPart
import com.example.neuroclean.ai.manager.AnalysisResult
import com.example.neuroclean.ai.manager.MedicalAIModel
import com.example.neuroclean.ai.scantype.ScanType
import com.google.firebase.Timestamp

class BreastAIModel : MedicalAIModel {
    override val modelName: String = "Breast Analysis Domain"
    override val supportedScanType: ScanType = ScanType.UNKNOWN
    override val supportedBodyPart: BodyPart = BodyPart.BREAST

    override suspend fun analyze(imageUri: Uri): AnalysisResult {
        return AnalysisResult(
            bodyPart = supportedBodyPart,
            scanType = supportedScanType,
            diseaseName = "Specialized disease model is not available yet.",
            confidence = 0.0f,
            severity = "N/A",
            affectedRegion = "Mammary Domain",
            recommendation = "No specialized breast disease classification TFLite model is currently registered.",
            specialistType = "Oncologist",
            modelUsed = "N/A",
            timestamp = Timestamp.now(),
            imageUrl = imageUri.toString(),
            psnr = null,
            ssim = null
        )
    }
}
