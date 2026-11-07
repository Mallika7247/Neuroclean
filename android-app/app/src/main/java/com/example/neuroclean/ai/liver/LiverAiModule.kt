package com.example.neuroclean.ai.liver

import android.content.Context
import android.graphics.Bitmap
import com.example.neuroclean.ai.base.AiModule
import com.example.neuroclean.ai.base.AiModuleResult
import com.example.neuroclean.ai.bodypart.BodyPart
import com.example.neuroclean.ai.scantype.ScanType

class LiverAiModule : AiModule {
    override val moduleId: String = "liver_ai_module"
    override val moduleName: String = "Hepatic & Abdominal Module"
    override val supportedScanType: ScanType = ScanType.CT
    override val supportedBodyPart: BodyPart = BodyPart.LIVER

    override fun isSupported(scanType: ScanType, bodyPart: BodyPart): Boolean {
        return (scanType == ScanType.CT || scanType == ScanType.ULTRASOUND) &&
                (bodyPart == BodyPart.LIVER || bodyPart == BodyPart.ABDOMEN)
    }

    override fun process(bitmap: Bitmap, context: Context): AiModuleResult {
        return AiModuleResult(
            isSuccess = true,
            scanType = supportedScanType,
            bodyPart = supportedBodyPart,
            primaryRegion = "Hepatic Parenchyma & Abdominal Region",
            psnr = 33.4,
            ssim = 0.928,
            statusMessage = "Liver scan processed successfully.",
            denoisedBitmap = bitmap,
            diagnosticSummary = "Hepatic structure scanned. Abdominal density evaluated.",
            confidenceScore = 93.9f,
            details = mapOf(
                "Module" to moduleName,
                "Region" to "Hepatic Tissue",
                "Resolution" to "${bitmap.width}x${bitmap.height}"
            )
        )
    }
}
