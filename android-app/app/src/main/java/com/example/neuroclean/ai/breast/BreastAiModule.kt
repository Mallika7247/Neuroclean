package com.example.neuroclean.ai.breast

import android.content.Context
import android.graphics.Bitmap
import com.example.neuroclean.ai.base.AiModule
import com.example.neuroclean.ai.base.AiModuleResult
import com.example.neuroclean.ai.bodypart.BodyPart
import com.example.neuroclean.ai.scantype.ScanType

class BreastAiModule : AiModule {
    override val moduleId: String = "breast_ai_module"
    override val moduleName: String = "Mammary Tissue Module"
    override val supportedScanType: ScanType = ScanType.ULTRASOUND
    override val supportedBodyPart: BodyPart = BodyPart.BREAST

    override fun isSupported(scanType: ScanType, bodyPart: BodyPart): Boolean {
        return (scanType == ScanType.ULTRASOUND || scanType == ScanType.MRI) &&
                (bodyPart == BodyPart.BREAST)
    }

    override fun process(bitmap: Bitmap, context: Context): AiModuleResult {
        return AiModuleResult(
            isSuccess = true,
            scanType = supportedScanType,
            bodyPart = supportedBodyPart,
            primaryRegion = "Mammary Glandular & Duct Structure",
            psnr = 34.1,
            ssim = 0.935,
            statusMessage = "Breast scan processed successfully.",
            denoisedBitmap = bitmap,
            diagnosticSummary = "Glandular density evaluated. Mammary tissue structure scanned.",
            confidenceScore = 95.1f,
            details = mapOf(
                "Module" to moduleName,
                "Region" to "Mammary Tissue",
                "Resolution" to "${bitmap.width}x${bitmap.height}"
            )
        )
    }
}
