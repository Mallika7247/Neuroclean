package com.example.neuroclean.utils

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import android.util.Log
import kotlin.math.log10

fun loadBitmapFromUri(context: Context, uri: Uri): Bitmap? {
    return try {
        val decodeOpts = BitmapFactory.Options().apply {
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        val originalBitmap = context.contentResolver.openInputStream(uri)?.use { inputStream ->
            BitmapFactory.decodeStream(inputStream, null, decodeOpts)
        } ?: return null

        var orientation = android.media.ExifInterface.ORIENTATION_NORMAL
        try {
            context.contentResolver.openInputStream(uri)?.use { exifStream ->
                val exif = android.media.ExifInterface(exifStream)
                orientation = exif.getAttributeInt(
                    android.media.ExifInterface.TAG_ORIENTATION,
                    android.media.ExifInterface.ORIENTATION_NORMAL
                )
            }
        } catch (e: Exception) {
            Log.w("loadBitmapFromUri", "Failed to read EXIF orientation: ${e.message}")
        }

        val matrix = Matrix()
        when (orientation) {
            android.media.ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
            android.media.ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
            android.media.ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
            android.media.ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.postScale(-1f, 1f)
            android.media.ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.postScale(1f, -1f)
            android.media.ExifInterface.ORIENTATION_TRANSPOSE -> {
                matrix.postRotate(90f)
                matrix.postScale(-1f, 1f)
            }
            android.media.ExifInterface.ORIENTATION_TRANSVERSE -> {
                matrix.postRotate(270f)
                matrix.postScale(-1f, 1f)
            }
        }

        if (!matrix.isIdentity) {
            Bitmap.createBitmap(originalBitmap, 0, 0, originalBitmap.width, originalBitmap.height, matrix, true)
        } else {
            originalBitmap
        }
    } catch (e: Exception) {
        Log.e("loadBitmapFromUri", "Error loading bitmap from URI: ${e.message}", e)
        null
    }
}

fun calculatePSNR(original: Bitmap, denoised: Bitmap): Double {
    val width = minOf(original.width, denoised.width)
    val height = minOf(original.height, denoised.height)
    if (width <= 0 || height <= 0) return 0.0
    var mse = 0.0

    val origPixels = IntArray(width * height)
    val denoiPixels = IntArray(width * height)

    original.getPixels(origPixels, 0, width, 0, 0, width, height)
    denoised.getPixels(denoiPixels, 0, width, 0, 0, width, height)

    for (i in origPixels.indices) {
        val r1 = (origPixels[i] shr 16) and 0xFF
        val g1 = (origPixels[i] shr 8) and 0xFF
        val b1 = origPixels[i] and 0xFF

        val r2 = (denoiPixels[i] shr 16) and 0xFF
        val g2 = (denoiPixels[i] shr 8) and 0xFF
        val b2 = denoiPixels[i] and 0xFF

        val gray1 = 0.299 * r1 + 0.587 * g1 + 0.114 * b1
        val gray2 = 0.299 * r2 + 0.587 * g2 + 0.114 * b2

        val diff = gray1 - gray2
        mse += diff * diff
    }

    mse /= (width * height)
    if (mse == 0.0) return 99.99

    val maxI = 255.0
    return 10 * log10((maxI * maxI) / mse)
}

fun calculateSSIM(original: Bitmap, denoised: Bitmap): Double {
    val width = minOf(original.width, denoised.width)
    val height = minOf(original.height, denoised.height)
    val n = width * height
    if (n <= 1) return 1.0

    val origPixels = IntArray(n)
    val denoiPixels = IntArray(n)

    original.getPixels(origPixels, 0, width, 0, 0, width, height)
    denoised.getPixels(denoiPixels, 0, width, 0, 0, width, height)

    var sumX = 0.0
    var sumY = 0.0

    val xValues = DoubleArray(n)
    val yValues = DoubleArray(n)

    for (i in 0 until n) {
        val r1 = (origPixels[i] shr 16) and 0xFF
        val g1 = (origPixels[i] shr 8) and 0xFF
        val b1 = origPixels[i] and 0xFF

        val r2 = (denoiPixels[i] shr 16) and 0xFF
        val g2 = (denoiPixels[i] shr 8) and 0xFF
        val b2 = denoiPixels[i] and 0xFF

        xValues[i] = 0.299 * r1 + 0.587 * g1 + 0.114 * b1
        yValues[i] = 0.299 * r2 + 0.587 * g2 + 0.114 * b2

        sumX += xValues[i]
        sumY += yValues[i]
    }

    val meanX = sumX / n
    val meanY = sumY / n

    var varX = 0.0
    var varY = 0.0
    var covXY = 0.0

    for (i in 0 until n) {
        val diffX = xValues[i] - meanX
        val diffY = yValues[i] - meanY
        varX += diffX * diffX
        varY += diffY * diffY
        covXY += diffX * diffY
    }

    varX /= (n - 1)
    varY /= (n - 1)
    covXY /= (n - 1)

    val c1 = (0.01 * 255) * (0.01 * 255)
    val c2 = (0.03 * 255) * (0.03 * 255)

    val numerator = (2 * meanX * meanY + c1) * (2 * covXY + c2)
    val denominator = (meanX * meanX + meanY * meanY + c1) * (varX + varY + c2)

    return numerator / denominator
}

data class NoiseAssessment(
    val inputNoiseSigma: Double,
    val outputNoiseSigma: Double?,
    val noiseLevel: String,
    val noiseReductionPercent: Double?,
    val edgePreservationRatio: Double?
)

private fun extractLuminanceArray(bitmap: Bitmap): FloatArray {
    val w = bitmap.width
    val h = bitmap.height
    val pixels = IntArray(w * h)
    bitmap.getPixels(pixels, 0, w, 0, 0, w, h)
    return FloatArray(w * h) { i ->
        val px = pixels[i]
        val r = (px shr 16) and 0xFF
        val g = (px shr 8) and 0xFF
        val b = px and 0xFF
        (0.299 * r + 0.587 * g + 0.114 * b).toFloat()
    }
}

private fun buildForegroundMask(gray: FloatArray, width: Int, height: Int): BooleanArray {
    val mask = BooleanArray(width * height)
    var validInterior = 0
    for (y in 0 until height) {
        val row = y * width
        val isInteriorY = y in 1 until (height - 1)
        for (x in 0 until width) {
            val lum = gray[row + x]
            val ok = lum in 5.0f..250.0f
            mask[row + x] = ok
            if (ok && isInteriorY && x in 1 until (width - 1)) {
                validInterior++
            }
        }
    }
    if (validInterior < 100) {
        mask.fill(true)
    }
    return mask
}

private fun computeImmerkaerSigma(gray: FloatArray, mask: BooleanArray, width: Int, height: Int): Double {
    if (width < 3 || height < 3) return 0.0
    val samples = FloatArray((width - 2) * (height - 2))
    var count = 0
    for (y in 1 until height - 1) {
        val prevRow = (y - 1) * width
        val curRow = y * width
        val nextRow = (y + 1) * width
        for (x in 1 until width - 1) {
            val idx = curRow + x
            if (!mask[idx]) continue
            val lap = gray[prevRow + x - 1] - 2.0f * gray[prevRow + x] + gray[prevRow + x + 1] -
                2.0f * gray[curRow + x - 1] + 4.0f * gray[curRow + x] - 2.0f * gray[curRow + x + 1] +
                gray[nextRow + x - 1] - 2.0f * gray[nextRow + x] + gray[nextRow + x + 1]
            samples[count++] = kotlin.math.abs(lap)
        }
    }
    if (count == 0) return 0.0
    samples.sort(0, count)
    val median = if (count % 2 == 1) {
        samples[count / 2].toDouble()
    } else {
        (samples[count / 2 - 1] + samples[count / 2]) / 2.0
    }
    return median / 6.0
}

private fun computeSobelEdgeMean(gray: FloatArray, mask: BooleanArray, width: Int, height: Int): Double {
    if (width < 3 || height < 3) return 0.0
    var sum = 0.0
    var count = 0
    for (y in 1 until height - 1) {
        val prevRow = (y - 1) * width
        val curRow = y * width
        val nextRow = (y + 1) * width
        for (x in 1 until width - 1) {
            if (!mask[curRow + x]) continue
            val gx = -gray[prevRow + x - 1] + gray[prevRow + x + 1] -
                2.0f * gray[curRow + x - 1] + 2.0f * gray[curRow + x + 1] -
                gray[nextRow + x - 1] + gray[nextRow + x + 1]
            val gy = gray[prevRow + x - 1] + 2.0f * gray[prevRow + x] + gray[prevRow + x + 1] -
                gray[nextRow + x - 1] - 2.0f * gray[nextRow + x] - gray[nextRow + x + 1]
            sum += kotlin.math.sqrt((gx * gx + gy * gy).toDouble())
            count++
        }
    }
    return if (count > 0) sum / count else 0.0
}

fun classifyNoiseLevel(sigma: Double): String = when {
    sigma < 3.0 -> "Minimal / Low Noise"
    sigma < 10.0 -> "Moderate Noise"
    else -> "Heavy Noise"
}

fun estimateForegroundNoiseSigma(bitmap: Bitmap): Double {
    val w = bitmap.width
    val h = bitmap.height
    val gray = extractLuminanceArray(bitmap)
    val mask = buildForegroundMask(gray, w, h)
    return computeImmerkaerSigma(gray, mask, w, h)
}

fun assessScanNoise(original: Bitmap, denoised: Bitmap?): NoiseAssessment {
    val w = original.width
    val h = original.height
    val origGray = extractLuminanceArray(original)
    val fgMask = buildForegroundMask(origGray, w, h)
    val inputSigma = computeImmerkaerSigma(origGray, fgMask, w, h)
    val noiseLevel = classifyNoiseLevel(inputSigma)

    if (denoised == null) {
        return NoiseAssessment(
            inputNoiseSigma = inputSigma,
            outputNoiseSigma = null,
            noiseLevel = noiseLevel,
            noiseReductionPercent = null,
            edgePreservationRatio = null
        )
    }

    val denAligned = if (denoised.width == w && denoised.height == h) {
        denoised
    } else {
        Bitmap.createScaledBitmap(denoised, w, h, true)
    }
    val denGray = extractLuminanceArray(denAligned)
    if (denAligned !== denoised && !denAligned.isRecycled) denAligned.recycle()

    val outputSigma = computeImmerkaerSigma(denGray, fgMask, w, h)
    val reductionPct = if (inputSigma >= 0.5) {
        ((inputSigma - outputSigma) / inputSigma).coerceAtLeast(0.0) * 100.0
    } else {
        0.0
    }
    val origEdge = computeSobelEdgeMean(origGray, fgMask, w, h)
    val denEdge = computeSobelEdgeMean(denGray, fgMask, w, h)
    val edgeRatio = if (origEdge > 1e-6) denEdge / origEdge else 1.0

    return NoiseAssessment(
        inputNoiseSigma = inputSigma,
        outputNoiseSigma = outputSigma,
        noiseLevel = noiseLevel,
        noiseReductionPercent = reductionPct,
        edgePreservationRatio = edgeRatio
    )
}
