package com.example.neuroclean.ai.validator

import android.content.Context
import android.graphics.Bitmap
import android.util.Log
import com.example.neuroclean.ai.bodypart.BodyPart
import com.example.neuroclean.ai.bodypart.BodyPartDetector

data class ScanValidationResult(
    val isValidMedicalScan: Boolean,
    val detectedBodyPart: BodyPart,
    val confidence: Float,
    val message: String
)

object MedicalScanValidator {
    private const val TAG = "MedicalScanValidator"
    const val REJECTION_MESSAGE = "Please upload a valid MRI or X-Ray image."

    /**
     * Validates whether the given bitmap is a genuine medical scan image (Brain MRI, Chest X-Ray, Bone X-Ray, Breast, or Skin)
     * using multi-signal checks: resolution, document/screenshot detection, border vignette, color variance, and model confidence.
     */
    fun validate(context: Context, bitmap: Bitmap?): ScanValidationResult {
        if (bitmap == null) {
            return ScanValidationResult(false, BodyPart.UNKNOWN, 0f, REJECTION_MESSAGE)
        }

        try {
            val width = bitmap.width
            val height = bitmap.height

            // 1. Resolution Check: Reject tiny or invalid bitmaps (< 100x100)
            if (width < 100 || height < 100) {
                Log.w(TAG, "Rejection: Image resolution too small (${width}x${height})")
                return ScanValidationResult(false, BodyPart.UNKNOWN, 0f, REJECTION_MESSAGE)
            }

            // 2. Sample pixel statistics across grid
            val stepX = (width / 30).coerceAtLeast(1)
            val stepY = (height / 30).coerceAtLeast(1)

            var totalPixels = 0
            var grayscalePixels = 0
            var highColorPixels = 0
            var pureWhitePixels = 0
            var totalLuminance = 0.0
            var borderLuminanceSum = 0.0
            var borderPixelCount = 0

            val borderXMin = width * 0.05
            val borderXMax = width * 0.95
            val borderYMin = height * 0.05
            val borderYMax = height * 0.95

            for (x in 0 until width step stepX) {
                for (y in 0 until height step stepY) {
                    val pixel = bitmap.getPixel(x, y)
                    val r = (pixel shr 16) and 0xFF
                    val g = (pixel shr 8) and 0xFF
                    val b = pixel and 0xFF

                    val lum = (0.299 * r + 0.587 * g + 0.114 * b)
                    totalLuminance += lum
                    totalPixels++

                    if (Math.abs(r - g) < 20 && Math.abs(g - b) < 20 && Math.abs(r - b) < 20) {
                        grayscalePixels++
                    }
                    if (Math.abs(r - g) > 30 || Math.abs(g - b) > 30 || Math.abs(r - b) > 30) {
                        highColorPixels++
                    }
                    if (r > 225 && g > 225 && b > 225) {
                        pureWhitePixels++
                    }

                    // Check outer border luminance (for dark background vignette detection)
                    if (x < borderXMin || x > borderXMax || y < borderYMin || y > borderYMax) {
                        borderLuminanceSum += lum
                        borderPixelCount++
                    }
                }
            }

            if (totalPixels == 0) {
                return ScanValidationResult(false, BodyPart.UNKNOWN, 0f, REJECTION_MESSAGE)
            }

            val grayscaleRatio = grayscalePixels.toFloat() / totalPixels
            val highColorRatio = highColorPixels.toFloat() / totalPixels
            val pureWhiteRatio = pureWhitePixels.toFloat() / totalPixels
            val meanLuminance = totalLuminance / totalPixels
            val borderMeanLuminance = if (borderPixelCount > 0) borderLuminanceSum / borderPixelCount else meanLuminance

            Log.d(TAG, "Validation Metrics: size=${width}x${height}, meanLum=$meanLuminance, borderLum=$borderMeanLuminance, grayRatio=$grayscaleRatio, colorRatio=$highColorRatio, whiteRatio=$pureWhiteRatio")

            // 3. Document / Screenshot / Text Page Detector:
            // Text documents, screenshots, diagrams have bright white backgrounds (meanLum > 200 or pureWhiteRatio > 0.40)
            if (meanLuminance > 200.0 || pureWhiteRatio > 0.40f) {
                Log.w(TAG, "Rejection: Document/Screenshot detected (meanLum=$meanLuminance, whiteRatio=$pureWhiteRatio)")
                return ScanValidationResult(false, BodyPart.UNKNOWN, 0f, REJECTION_MESSAGE)
            }

            // 4. Run TFLite Body-Part Model Inference
            val detailedResult = BodyPartDetector.detectDetailed(context, bitmap)
            val bodyPart = detailedResult.bodyPart
            val confidence = detailedResult.confidence

            Log.d(TAG, "BodyPart Model Inference: predicted=${bodyPart.displayName}, conf=$confidence%, isConfident=${detailedResult.isConfident}")

            // 5. Reject if BodyPart model is uncertain (< 60% confidence or ambiguous)
            if (!detailedResult.isConfident || bodyPart == BodyPart.UNKNOWN) {
                Log.w(TAG, "Rejection: Low model confidence or UNKNOWN body part ($confidence%)")
                return ScanValidationResult(false, BodyPart.UNKNOWN, confidence, REJECTION_MESSAGE)
            }

            // 6. Domain-specific validation for Radiological Scans (MRI / X-Ray) vs Dermoscopy
            val isRadiological = bodyPart == BodyPart.BRAIN || bodyPart == BodyPart.CHEST || bodyPart == BodyPart.BONE || bodyPart == BodyPart.BREAST

            if (isRadiological) {
                // Radiological scans (MRI, X-Ray) must be monochromatic/grayscale.
                // Reject colorful non-medical photos (cars, pets, landscapes, selfies) where highColorRatio > 0.18
                if (highColorRatio > 0.18f) {
                    Log.w(TAG, "Rejection: Radiological scan contains non-grayscale color (highColorRatio=$highColorRatio)")
                    return ScanValidationResult(false, BodyPart.UNKNOWN, confidence, REJECTION_MESSAGE)
                }

                // MRI and X-Rays have dark outer borders (borderMeanLuminance < 180.0)
                // Reject images with light/gray outer borders (e.g. document scans, diagrams, or B&W photos of buildings/objects)
                if (borderMeanLuminance > 180.0) {
                    Log.w(TAG, "Rejection: Light border on radiological scan (borderLum=$borderMeanLuminance)")
                    return ScanValidationResult(false, BodyPart.UNKNOWN, confidence, REJECTION_MESSAGE)
                }
            } else if (bodyPart == BodyPart.SKIN) {
                // Dermoscopy images are skin-tone focused; reject random outdoor objects or high-color non-skin photos
                if (highColorRatio > 0.40f && confidence < 75.0f) {
                    Log.w(TAG, "Rejection: Non-skin natural photo (highColorRatio=$highColorRatio, conf=$confidence%)")
                    return ScanValidationResult(false, BodyPart.UNKNOWN, confidence, REJECTION_MESSAGE)
                }
            }

            // Valid Medical Scan
            return ScanValidationResult(
                isValidMedicalScan = true,
                detectedBodyPart = bodyPart,
                confidence = confidence,
                message = "Scan Verified (${bodyPart.displayName})"
            )
        } catch (e: Exception) {
            Log.e(TAG, "Error validating scan: ${e.message}", e)
            return ScanValidationResult(false, BodyPart.UNKNOWN, 0f, REJECTION_MESSAGE)
        }
    }
}
