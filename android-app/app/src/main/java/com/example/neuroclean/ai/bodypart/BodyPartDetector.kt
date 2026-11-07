package com.example.neuroclean.ai.bodypart

import android.content.Context
import android.graphics.Bitmap
import android.util.Log
import com.example.neuroclean.ai.BodyPartClassifier
import com.example.neuroclean.ai.DetailedBodyPartPrediction

data class DetailedBodyPartResult(
    val bodyPart: BodyPart,
    val confidence: Float,
    val secondBodyPart: BodyPart,
    val secondConfidence: Float,
    val isConfident: Boolean,
    val rawProbabilities: FloatArray
)

object BodyPartDetector {

    /**
     * Sensible confidence threshold (60.0%) to filter ambiguous or uncertain predictions.
     * Documented in accordance with Step 1 requirement D.
     */
    const val CONFIDENCE_THRESHOLD = 60.0f

    /**
     * Minimum margin threshold (5.0%) between top-1 and top-2 predictions to prevent ambiguity.
     */
    const val MIN_MARGIN_THRESHOLD = 5.0f

    /**
     * Performs TensorFlow Lite inference using BodyPartClassifier (bodypart_model.tflite).
     */
    fun detectWithClassifier(context: Context, bitmap: Bitmap): Pair<BodyPart, Float> {
        val detailed = detectDetailed(context, bitmap)
        return Pair(detailed.bodyPart, detailed.confidence)
    }

    fun detectDetailed(context: Context, bitmap: Bitmap): DetailedBodyPartResult {
        return try {
            val prediction: DetailedBodyPartPrediction = BodyPartClassifier(context).use { classifier ->
                classifier.classifyDetailed(bitmap)
            }

            val topBodyPart = mapStringToBodyPart(prediction.topBodyPart)
            val secondBodyPart = mapStringToBodyPart(prediction.secondBodyPart)

            val margin = prediction.topConfidence - prediction.secondConfidence
            val isConfident = prediction.topConfidence >= CONFIDENCE_THRESHOLD && margin >= MIN_MARGIN_THRESHOLD

            val finalBodyPart = if (isConfident) topBodyPart else BodyPart.UNKNOWN

            Log.d("BodyPartDetector", "TFLite inference result: top=${topBodyPart.displayName} (${prediction.topConfidence}%), second=${secondBodyPart.displayName} (${prediction.secondConfidence}%), margin=${margin}%, isConfident=$isConfident")

            DetailedBodyPartResult(
                bodyPart = finalBodyPart,
                confidence = prediction.topConfidence,
                secondBodyPart = secondBodyPart,
                secondConfidence = prediction.secondConfidence,
                isConfident = isConfident,
                rawProbabilities = prediction.rawProbabilities
            )
        } catch (e: Exception) {
            Log.e("BodyPartDetector", "Error running TFLite BodyPart classification: ${e.message}", e)
            DetailedBodyPartResult(
                bodyPart = BodyPart.UNKNOWN,
                confidence = 0.0f,
                secondBodyPart = BodyPart.UNKNOWN,
                secondConfidence = 0.0f,
                isConfident = false,
                rawProbabilities = FloatArray(5)
            )
        }
    }

    /**
     * Context-aware detect overload using TensorFlow Lite BodyPartClassifier.
     */
    fun detect(context: Context, bitmap: Bitmap): BodyPart {
        return detectDetailed(context, bitmap).bodyPart
    }

    /**
     * Overload for caller without context.
     * Aspect-ratio guessing fallback is explicitly disabled in accordance with Step 1 requirement B.
     * Returns BodyPart.UNKNOWN when context is not provided.
     */
    fun detect(bitmap: Bitmap): BodyPart {
        Log.e("BodyPartDetector", "detect(bitmap) called without Context. Context is required for TFLite BodyPartClassifier. Aspect-ratio fallback is disabled.")
        return BodyPart.UNKNOWN
    }

    private fun mapStringToBodyPart(name: String): BodyPart {
        return when (name.lowercase().trim()) {
            "bone" -> BodyPart.BONE
            "brain" -> BodyPart.BRAIN
            "breast" -> BodyPart.BREAST
            "chest" -> BodyPart.CHEST
            "skin" -> BodyPart.SKIN
            else -> BodyPart.UNKNOWN
        }
    }
}
