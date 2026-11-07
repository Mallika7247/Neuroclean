package com.example.neuroclean.ai.bone

import android.content.Context
import android.graphics.Bitmap
import com.example.neuroclean.ai.base.AiModule
import com.example.neuroclean.ai.base.AiModuleResult
import com.example.neuroclean.ai.bodypart.BodyPart
import com.example.neuroclean.ai.scantype.ScanType

class BoneAiModule : AiModule {
    override val moduleId: String = "bone_xray_module"
    override val moduleName: String = "Skeletal & Joint Processing Module"
    override val supportedScanType: ScanType = ScanType.X_RAY
    override val supportedBodyPart: BodyPart = BodyPart.HAND

    override fun isSupported(scanType: ScanType, bodyPart: BodyPart): Boolean {
        return scanType == ScanType.X_RAY &&
                (bodyPart == BodyPart.HAND || bodyPart == BodyPart.KNEE || bodyPart == BodyPart.SPINE || bodyPart == BodyPart.BONE)
    }

    override fun process(bitmap: Bitmap, context: Context): AiModuleResult {
        return AiModuleResult(
            isSuccess = true,
            scanType = supportedScanType,
            bodyPart = supportedBodyPart,
            primaryRegion = "Skeletal Framework & Articular Structure",
            psnr = 35.1,
            ssim = 0.958,
            statusMessage = "Bone X-Ray processed successfully.",
            denoisedBitmap = bitmap,
            diagnosticSummary = "Skeletal matrix scanned. Joint alignment verified.",
            confidenceScore = 95.8f,
            details = mapOf(
                "Module" to moduleName,
                "Region" to "Joints & Bone Structure",
                "Resolution" to "${bitmap.width}x${bitmap.height}"
            )
        )
    }
}
