package com.example.neuroclean.ai.router

import android.content.Context
import android.graphics.Bitmap
import android.util.Log
import com.example.neuroclean.ai.base.AiModule
import com.example.neuroclean.ai.base.AiModuleResult
import com.example.neuroclean.ai.bodypart.BodyPart
import com.example.neuroclean.ai.bodypart.BodyPartDetector
import com.example.neuroclean.ai.bone.BoneAiModule
import com.example.neuroclean.ai.brain.BrainAiModule
import com.example.neuroclean.ai.breast.BreastAiModule
import com.example.neuroclean.ai.chest.ChestAiModule
import com.example.neuroclean.ai.kidney.KidneyAiModule
import com.example.neuroclean.ai.liver.LiverAiModule
import com.example.neuroclean.ai.scantype.ScanType
import com.example.neuroclean.ai.scantype.ScanTypeDetector

sealed class RouteResult {
    data class Success(
        val module: AiModule,
        val scanType: ScanType,
        val bodyPart: BodyPart,
        val moduleResult: AiModuleResult
    ) : RouteResult()

    data class Unsupported(
        val scanType: ScanType,
        val bodyPart: BodyPart,
        val message: String = "This scan type is not supported yet."
    ) : RouteResult()
}

object AiRouter {
    private val registeredModules = mutableListOf<AiModule>()

    init {
        // Register core modules into universal router
        registerModule(BrainAiModule())
        registerModule(ChestAiModule())
        registerModule(BoneAiModule())
        registerModule(LiverAiModule())
        registerModule(KidneyAiModule())
        registerModule(BreastAiModule())
    }

    fun registerModule(module: AiModule) {
        if (registeredModules.none { it.moduleId == module.moduleId }) {
            registeredModules.add(module)
            Log.d("AiRouter", "Registered AI module: ${module.moduleName} (${module.moduleId})")
        }
    }

    fun route(bitmap: Bitmap, context: Context): RouteResult {
        // Step 0: Validate Medical Image FIRST (Pipeline Guard)
        val validation = com.example.neuroclean.ai.validator.MedicalScanValidator.validate(context, bitmap)
        if (!validation.isValidMedicalScan) {
            Log.w("AiRouter", "Rejection: Invalid non-medical image passed to AiRouter.")
            return RouteResult.Unsupported(
                scanType = ScanType.UNKNOWN,
                bodyPart = BodyPart.UNKNOWN,
                message = com.example.neuroclean.ai.validator.MedicalScanValidator.REJECTION_MESSAGE
            )
        }

        // Step 1: Detect Scan Type
        val detectedScanType = ScanTypeDetector.detect(bitmap)

        // Step 2: Detect Body Part using TFLite bodypart_model.tflite
        val (detectedBodyPart, bodyPartConfidence) = BodyPartDetector.detectWithClassifier(context, bitmap)

        Log.d("AiRouter", "Detected ScanType: ${detectedScanType.displayName}, BodyPart: ${detectedBodyPart.displayName} (${bodyPartConfidence}%)")

        // Step 3: Match AI Router module
        val matchedModule = registeredModules.firstOrNull { it.isSupported(detectedScanType, detectedBodyPart) }

        return if (matchedModule != null) {
            Log.d("AiRouter", "Matched AI Module: ${matchedModule.moduleName}")
            val result = matchedModule.process(bitmap, context)
            RouteResult.Success(matchedModule, detectedScanType, detectedBodyPart, result)
        } else {
            Log.w("AiRouter", "No AI module found for ScanType: ${detectedScanType.name}, BodyPart: ${detectedBodyPart.name}")
            RouteResult.Unsupported(
                scanType = detectedScanType,
                bodyPart = detectedBodyPart,
                message = "This scan type is not supported yet."
            )
        }
    }
}
