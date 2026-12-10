package com.example.neuroclean.ai.denoising

import android.content.Context
import android.graphics.Bitmap
import android.util.Log
import org.tensorflow.lite.Interpreter
import java.io.FileInputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.channels.FileChannel
import kotlin.math.roundToInt

interface MriDenoiser : java.io.Closeable, AutoCloseable {
    val lastFailureReason: String?
    fun initialize(context: Context)
    fun denoise(context: Context, inputBitmap: Bitmap): Bitmap?
}

class TFliteMriDenoiser : MriDenoiser {
    private var interpreter: Interpreter? = null
    private var modelLoaded = false
    override var lastFailureReason: String? = null
        private set

    override fun initialize(context: Context) {
        if (modelLoaded && interpreter != null) return

        try {
            val modelBuffer = loadModelFile(context, MODEL_FILE_NAME)
            val options = Interpreter.Options().apply {
                setNumThreads(4)
            }
            interpreter = Interpreter(modelBuffer, options)
            modelLoaded = true
            lastFailureReason = null
            Log.d(TAG, "autoencoder.tflite loaded successfully.")
        } catch (e: Exception) {
            val reason = "Failed to load $MODEL_FILE_NAME (${e.javaClass.simpleName}): ${e.message}"
            Log.e(TAG, reason, e)
            lastFailureReason = reason
            modelLoaded = false
        }
    }

    private fun loadModelFile(context: Context, fileName: String): ByteBuffer {
        val fileDescriptor = context.assets.openFd(fileName)
        val inputStream = FileInputStream(fileDescriptor.fileDescriptor)
        val fileChannel = inputStream.channel
        val startOffset = fileDescriptor.startOffset
        val declaredLength = fileDescriptor.declaredLength
        return fileChannel.map(FileChannel.MapMode.READ_ONLY, startOffset, declaredLength)
    }

    override fun denoise(context: Context, inputBitmap: Bitmap): Bitmap? {
        if (inputBitmap.isRecycled) {
            val reason = "Denoising aborted: Input bitmap is already recycled."
            Log.e(TAG, reason)
            lastFailureReason = reason
            return null
        }
        if (inputBitmap.width <= 0 || inputBitmap.height <= 0) {
            val reason = "Denoising aborted: Invalid input bitmap dimensions (${inputBitmap.width}x${inputBitmap.height})."
            Log.e(TAG, reason)
            lastFailureReason = reason
            return null
        }

        if (!modelLoaded || interpreter == null) {
            initialize(context)
        }

        val currentInterpreter = interpreter ?: run {
            val reason = "Denoising aborted: $MODEL_FILE_NAME interpreter is null. ${lastFailureReason ?: ""}".trim()
            Log.e(TAG, reason)
            lastFailureReason = reason
            return null
        }

        return try {
            val origW = inputBitmap.width
            val origH = inputBitmap.height
            val inputSize = MODEL_INPUT_SIZE // 224

            // 1. Calculate scale & letterbox dimensions preserving aspect ratio
            val scale = inputSize.toFloat() / maxOf(origW, origH)
            val scaledW = (origW * scale).roundToInt().coerceIn(1, inputSize)
            val scaledH = (origH * scale).roundToInt().coerceIn(1, inputSize)

            val offsetX = (inputSize - scaledW) / 2
            val offsetY = (inputSize - scaledH) / 2

            // 2. Resize input image into scaled dimensions preserving aspect ratio
            val scaledBitmap = Bitmap.createScaledBitmap(inputBitmap, scaledW, scaledH, true)

            // 3. Draw scaled bitmap onto a 224x224 black letterboxed canvas
            val canvasBitmap = Bitmap.createBitmap(inputSize, inputSize, Bitmap.Config.ARGB_8888)
            val canvas = android.graphics.Canvas(canvasBitmap)
            canvas.drawColor(android.graphics.Color.BLACK)
            canvas.drawBitmap(scaledBitmap, offsetX.toFloat(), offsetY.toFloat(), null)

            // Recycle intermediate scaled bitmap
            if (scaledBitmap != inputBitmap && scaledBitmap != canvasBitmap) {
                scaledBitmap.recycle()
            }

            val inputBuffer = ByteBuffer.allocateDirect(1 * inputSize * inputSize * 3 * 4).apply {
                order(ByteOrder.nativeOrder())
            }

            val pixels = IntArray(inputSize * inputSize)
            canvasBitmap.getPixels(pixels, 0, inputSize, 0, 0, inputSize, inputSize)
            canvasBitmap.recycle()

            var inputMin = Float.MAX_VALUE
            var inputMax = -Float.MAX_VALUE
            var inputSum = 0.0

            for (pixel in pixels) {
                val r = ((pixel shr 16) and 0xFF) / 255.0f
                val g = ((pixel shr 8) and 0xFF) / 255.0f
                val b = (pixel and 0xFF) / 255.0f

                inputMin = minOf(inputMin, r, g, b)
                inputMax = maxOf(inputMax, r, g, b)
                inputSum += (r + g + b) / 3.0

                inputBuffer.putFloat(r)
                inputBuffer.putFloat(g)
                inputBuffer.putFloat(b)
            }

            val inputMean = inputSum / (inputSize * inputSize)

            val outputBuffer = ByteBuffer.allocateDirect(1 * inputSize * inputSize * 3 * 4).apply {
                order(ByteOrder.nativeOrder())
            }

            // Rewind input buffer position to 0 so TFLite autoencoder reads input pixels
            inputBuffer.rewind()

            // Run TFLite Autoencoder inference
            currentInterpreter.run(inputBuffer, outputBuffer)
            outputBuffer.rewind()

            var outputMin = Float.MAX_VALUE
            var outputMax = -Float.MAX_VALUE
            var outputSum = 0.0

            val outPixels = IntArray(inputSize * inputSize)
            for (i in 0 until inputSize * inputSize) {
                val rVal = outputBuffer.float
                val gVal = outputBuffer.float
                val bVal = outputBuffer.float

                outputMin = minOf(outputMin, rVal, gVal, bVal)
                outputMax = maxOf(outputMax, rVal, gVal, bVal)
                outputSum += (rVal + gVal + bVal) / 3.0

                val r = (rVal * 255.0f).coerceIn(0.0f, 255.0f).toInt()
                val g = (gVal * 255.0f).coerceIn(0.0f, 255.0f).toInt()
                val b = (bVal * 255.0f).coerceIn(0.0f, 255.0f).toInt()

                outPixels[i] = (0xFF shl 24) or (r shl 16) or (g shl 8) or b
            }

            val outputMean = outputSum / (inputSize * inputSize)

            Log.d(TAG, "AUTOENCODER_LOG: Input dimensions [1, $inputSize, $inputSize, 3], min=${String.format(java.util.Locale.US, "%.4f", inputMin)}, max=${String.format(java.util.Locale.US, "%.4f", inputMax)}, mean=${String.format(java.util.Locale.US, "%.4f", inputMean)}")
            Log.d(TAG, "AUTOENCODER_LOG: Output dimensions [1, $inputSize, $inputSize, 3], min=${String.format(java.util.Locale.US, "%.4f", outputMin)}, max=${String.format(java.util.Locale.US, "%.4f", outputMax)}, mean=${String.format(java.util.Locale.US, "%.4f", outputMean)}")

            val fullOutput224 = Bitmap.createBitmap(inputSize, inputSize, Bitmap.Config.ARGB_8888)
            fullOutput224.setPixels(outPixels, 0, inputSize, 0, 0, inputSize, inputSize)

            // Remove artificial padding by cropping only the valid scaled model region
            val unpaddedSubBitmap = Bitmap.createBitmap(fullOutput224, offsetX, offsetY, scaledW, scaledH)
            if (fullOutput224 != unpaddedSubBitmap) {
                fullOutput224.recycle()
            }

            // Resample valid unpadded model output back to original dimensions using high-quality bilinear interpolation
            val rawDenoised = Bitmap.createScaledBitmap(unpaddedSubBitmap, origW, origH, true)
            if (unpaddedSubBitmap != rawDenoised) {
                unpaddedSubBitmap.recycle()
            }

            Log.d(TAG, "TFLite aspect-ratio preserving letterbox autoencoder denoising completed successfully. Output: ${rawDenoised.width}x${rawDenoised.height}")
            lastFailureReason = null
            rawDenoised
        } catch (e: OutOfMemoryError) {
            val reason = "OutOfMemoryError during TFLite denoising: ${e.message}"
            Log.e(TAG, reason, e)
            lastFailureReason = reason
            null
        } catch (e: Exception) {
            val reason = "Error executing TFLite denoising model (${e.javaClass.simpleName}): ${e.message}"
            Log.e(TAG, reason, e)
            lastFailureReason = reason
            null
        }
    }

    override fun close() {
        try {
            interpreter?.close()
            interpreter = null
            modelLoaded = false
            Log.d(TAG, "TFliteMriDenoiser interpreter closed.")
        } catch (e: Exception) {
            Log.e(TAG, "Error closing denoiser interpreter: ${e.message}", e)
        }
    }

    companion object {
        private const val TAG = "TFliteMriDenoiser"
        private const val MODEL_FILE_NAME = "autoencoder.tflite"
        private const val MODEL_INPUT_SIZE = 224
    }
}
