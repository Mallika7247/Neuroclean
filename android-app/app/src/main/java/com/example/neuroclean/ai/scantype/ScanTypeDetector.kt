package com.example.neuroclean.ai.scantype

import android.graphics.Bitmap
import android.graphics.Color
import android.util.Log

object ScanTypeDetector {
    fun detect(bitmap: Bitmap): ScanType {
        try {
            val width = bitmap.width
            val height = bitmap.height
            val stepX = (width / 20).coerceAtLeast(1)
            val stepY = (height / 20).coerceAtLeast(1)

            var totalLuminance = 0.0
            var maxLuminance = 0
            var minLuminance = 255
            var grayscaleCount = 0
            var sampledPixels = 0

            for (x in 0 until width step stepX) {
                for (y in 0 until height step stepY) {
                    val pixel = bitmap.getPixel(x, y)
                    val r = Color.red(pixel)
                    val g = Color.green(pixel)
                    val b = Color.blue(pixel)

                    val luminance = (0.299 * r + 0.587 * g + 0.114 * b).toInt()
                    totalLuminance += luminance
                    if (luminance > maxLuminance) maxLuminance = luminance
                    if (luminance < minLuminance) minLuminance = luminance

                    if (Math.abs(r - g) < 15 && Math.abs(g - b) < 15) {
                        grayscaleCount++
                    }
                    sampledPixels++
                }
            }

            if (sampledPixels == 0) return ScanType.UNKNOWN

            val avgLuminance = totalLuminance / sampledPixels
            val grayscaleRatio = grayscaleCount.toDouble() / sampledPixels
            val isGrayscale = grayscaleRatio > 0.80

            Log.d("ScanTypeDetector", "avgLum: $avgLuminance, maxLum: $maxLuminance, minLum: $minLuminance, grayRatio: $grayscaleRatio")

            // Product requirement is strictly MRI and X-Ray
            // Contrast, luminance distribution, and aspect ratio determine MRI vs X-Ray
            val aspectRatio = width.toFloat() / height.toFloat()

            return when {
                aspectRatio in 0.85f..1.15f && maxLuminance > 160 -> ScanType.MRI
                aspectRatio < 0.85f || aspectRatio > 1.15f -> ScanType.X_RAY
                avgLuminance in 25.0..140.0 -> ScanType.MRI
                else -> ScanType.X_RAY
            }
        } catch (e: Exception) {
            Log.e("ScanTypeDetector", "Error detecting scan type: ${e.message}", e)
            return ScanType.UNKNOWN
        }
    }
}
