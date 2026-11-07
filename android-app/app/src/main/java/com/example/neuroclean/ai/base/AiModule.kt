package com.example.neuroclean.ai.base

import android.content.Context
import android.graphics.Bitmap
import com.example.neuroclean.ai.bodypart.BodyPart
import com.example.neuroclean.ai.scantype.ScanType

data class AiModuleResult(
    val isSuccess: Boolean,
    val scanType: ScanType,
    val bodyPart: BodyPart,
    val primaryRegion: String,
    val psnr: Double,
    val ssim: Double,
    val statusMessage: String,
    val denoisedBitmap: Bitmap? = null,
    val diagnosticSummary: String = "",
    val confidenceScore: Float = 95.0f,
    val details: Map<String, String> = emptyMap()
)

interface AiModule {
    val moduleId: String
    val moduleName: String
    val supportedScanType: ScanType
    val supportedBodyPart: BodyPart

    fun isSupported(scanType: ScanType, bodyPart: BodyPart): Boolean {
        return (supportedScanType == scanType || supportedScanType == ScanType.UNKNOWN) &&
                (supportedBodyPart == bodyPart || supportedBodyPart == BodyPart.UNKNOWN)
    }

    fun process(bitmap: Bitmap, context: Context): AiModuleResult
}
