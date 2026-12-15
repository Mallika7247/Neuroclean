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
