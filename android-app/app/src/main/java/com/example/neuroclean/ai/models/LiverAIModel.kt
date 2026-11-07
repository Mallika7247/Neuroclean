package com.example.neuroclean.ai.models

import android.net.Uri
import com.example.neuroclean.ai.bodypart.BodyPart
import com.example.neuroclean.ai.manager.AnalysisResult
import com.example.neuroclean.ai.manager.MedicalAIModel
import com.example.neuroclean.ai.scantype.ScanType
import com.google.firebase.Timestamp

class LiverAIModel : MedicalAIModel {
    override val modelName: String = "Liver AI Model v2.1"
    override val supportedScanType: ScanType = ScanType.CT
    override val supportedBodyPart: BodyPart = BodyPart.LIVER

    override suspend fun analyze(imageUri: Uri): AnalysisResult {
        return AnalysisResult(
            bodyPart = supportedBodyPart,
            scanType = supportedScanType,
            diseaseName = "Hepatic Tissue Evaluation",
            confidence = 93.9f,
            severity = "Moderate",
            affectedRegion = "Right Hepatic Lobe",
            recommendation = "Hepatology consultation and liver function blood work.",
            specialistType = "Hepatologist",
            modelUsed = modelName,
            timestamp = Timestamp.now(),
            imageUrl = imageUri.toString(),
            psnr = 33.4,
            ssim = 0.928
        )
    }
}
