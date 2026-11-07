package com.example.neuroclean.ai.manager

import android.net.Uri
import com.example.neuroclean.ai.bodypart.BodyPart
import com.example.neuroclean.ai.scantype.ScanType

interface MedicalAIModel {
    val modelName: String
    val supportedScanType: ScanType
    val supportedBodyPart: BodyPart

    suspend fun analyze(imageUri: Uri): AnalysisResult
}
