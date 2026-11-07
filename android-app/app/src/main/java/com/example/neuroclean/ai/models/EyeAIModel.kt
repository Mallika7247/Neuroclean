package com.example.neuroclean.ai.models

import android.net.Uri
import com.example.neuroclean.ai.bodypart.BodyPart
import com.example.neuroclean.ai.manager.AnalysisResult
import com.example.neuroclean.ai.manager.MedicalAIModel
import com.example.neuroclean.ai.scantype.ScanType
import com.google.firebase.Timestamp

class EyeAIModel : MedicalAIModel {
    override val modelName: String = "Eye AI Model v1.1"
    override val supportedScanType: ScanType = ScanType.UNKNOWN
    override val supportedBodyPart: BodyPart = BodyPart.BRAIN

    override suspend fun analyze(imageUri: Uri): AnalysisResult {
        return AnalysisResult(
            bodyPart = supportedBodyPart,
            scanType = supportedScanType,
            diseaseName = "Ocular & Retinal Assessment",
            confidence = 93.8f,
            severity = "Low",
            affectedRegion = "Retinal Fundus & Macula",
            recommendation = "Ophthalmologist vision and retinal examination.",
            specialistType = "Ophthalmologist",
            modelUsed = modelName,
            timestamp = Timestamp.now(),
            imageUrl = imageUri.toString(),
            psnr = 32.1,
            ssim = 0.912
        )
    }
}
