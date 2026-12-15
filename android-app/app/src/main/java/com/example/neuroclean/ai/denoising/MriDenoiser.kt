package com.example.neuroclean.ai.denoising

import android.content.Context
import android.graphics.Bitmap
import android.os.SystemClock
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
            // Float32 TFLITE_BUILTINS Residual U-Net (Conv2D + ResizeBilinear + Add):
            // runs cleanly with XNNPACK disabled or enabled; start with XNNPACK enabled for tile speed
            // and fall back safely to single-thread CPU if delegate init fails on an exotic device.
            interpreter = try {
                val fastOptions = Interpreter.Options().apply {
                    setUseXNNPACK(true)
                    setNumThreads(2)
                }
                Interpreter(modelBuffer, fastOptions).also {
                    Log.d(TAG, "$MODEL_FILE_NAME loaded successfully (XNNPACK 2-thread path).")
                }
            } catch (delegateErr: Throwable) {
                Log.w(TAG, "XNNPACK init failed (${delegateErr.message}); falling back to CPU 1-thread.")
                modelBuffer.rewind()
                val cpuOptions = Interpreter.Options().apply {
                    setUseXNNPACK(false)
                    setNumThreads(1)
                }
                Interpreter(modelBuffer, cpuOptions).also {
                    Log.d(TAG, "$MODEL_FILE_NAME loaded successfully (CPU fallback path).")
                }
            }
            modelLoaded = true
            lastFailureReason = null
        } catch (e: Throwable) {
            val reason = "Failed to load $MODEL_FILE_NAME (${e.javaClass.simpleName}): ${e.message}"
            Log.e(TAG, reason, e)
            lastFailureReason = reason
            modelLoaded = false
        }
    }

    private fun loadModelFile(context: Context, fileName: String): ByteBuffer {
        return try {
            context.assets.openFd(fileName).use { fd ->
                FileInputStream(fd.fileDescriptor).use { input ->
                    input.channel.map(FileChannel.MapMode.READ_ONLY, fd.startOffset, fd.declaredLength)
                }
            }
        } catch (e: Exception) {
            Log.w(TAG, "openFd failed for $fileName, falling back to AssetManager stream: ${e.message}")
            val bytes = context.assets.open(fileName).use { it.readBytes() }
            ByteBuffer.allocateDirect(bytes.size).apply {
                order(ByteOrder.nativeOrder())
                put(bytes)
                rewind()
            }
        }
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

        var softInput: Bitmap? = null
        var workingBitmap: Bitmap? = null
        return try {
            val sourceBitmap = if (inputBitmap.config != Bitmap.Config.ARGB_8888) {
                softInput = inputBitmap.copy(Bitmap.Config.ARGB_8888, false)
                    ?: throw IllegalStateException("Unable to convert bitmap config ${inputBitmap.config} to ARGB_8888")
                softInput!!
            } else {
                inputBitmap
            }

            val origW = sourceBitmap.width
            val origH = sourceBitmap.height

            // Bound only extreme ultra-high-res camera uploads (>1920px) to stay within mobile RAM/latency;
            // all standard MRI and digital X-ray scans (<= 1920px) run at exact 1:1 native pixel resolution.
            val maxDim = maxOf(origW, origH)
            val workW: Int
            val workH: Int
            val targetBitmap: Bitmap
            if (maxDim > MAX_NATIVE_EDGE) {
                val scale = MAX_NATIVE_EDGE.toFloat() / maxDim
                workW = (origW * scale).roundToInt().coerceAtLeast(1)
                workH = (origH * scale).roundToInt().coerceAtLeast(1)
                workingBitmap = Bitmap.createScaledBitmap(sourceBitmap, workW, workH, true)
                targetBitmap = workingBitmap!!
            } else {
                workW = origW
                workH = origH
                targetBitmap = sourceBitmap
            }

            val startMs = SystemClock.elapsedRealtime()
            val denoisedWorking = runTiledNativeInference(currentInterpreter, targetBitmap, workW, workH)
                ?: return null

            val finalOutput = if (workW != origW || workH != origH) {
                val upscaled = Bitmap.createScaledBitmap(denoisedWorking, origW, origH, true)
                if (upscaled != denoisedWorking) denoisedWorking.recycle()
                upscaled
            } else {
                denoisedWorking
            }

            val totalMs = SystemClock.elapsedRealtime() - startMs
            Log.d(
                TAG,
                "Residual U-Net native-resolution denoising completed in ${totalMs}ms. Input=${origW}x${origH}, Working=${workW}x${workH}, Output=${finalOutput.width}x${finalOutput.height}"
            )
            lastFailureReason = null
            finalOutput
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
        } finally {
            softInput?.let { if (it != inputBitmap && !it.isRecycled) it.recycle() }
            workingBitmap?.let { if (it != inputBitmap && !it.isRecycled) it.recycle() }
        }
    }

    /**
     * Runs overlapping 224x224 native-resolution inference with smooth linear tent feathering across
     * the scan, avoiding global downsampling blur and preventing tile-boundary seams.
     */
    private fun runTiledNativeInference(
        currentInterpreter: Interpreter,
        bitmap: Bitmap,
        width: Int,
        height: Int
    ): Bitmap? {
        val tile = MODEL_INPUT_SIZE // 224
        val padW = maxOf(tile, width)
        val padH = maxOf(tile, height)

        val rawPixels = IntArray(width * height)
        bitmap.getPixels(rawPixels, 0, width, 0, 0, width, height)

        // Build edge-replicated float RGB buffers cleanly without artificial black-border edge halos
        val srcR = FloatArray(padW * padH)
        val srcG = FloatArray(padW * padH)
        val srcB = FloatArray(padW * padH)
        for (y in 0 until padH) {
            val sy = minOf(y, height - 1)
            val srcRow = sy * width
            val dstRow = y * padW
            for (x in 0 until padW) {
                val sx = minOf(x, width - 1)
                val px = rawPixels[srcRow + sx]
                srcR[dstRow + x] = ((px ushr 16) and 0xFF) / 255.0f
                srcG[dstRow + x] = ((px ushr 8) and 0xFF) / 255.0f
                srcB[dstRow + x] = (px and 0xFF) / 255.0f
            }
        }

        val accR = FloatArray(padW * padH)
        val accG = FloatArray(padW * padH)
        val accB = FloatArray(padW * padH)
        val wSum = FloatArray(padW * padH)

        // Precompute smooth 2D tent feather mask (overlap taper = 24px on internal seams)
        val ramp1D = FloatArray(tile) { i ->
            val d = minOf(i + 1, tile - i)
            (d / FEATHER_MARGIN).coerceIn(0.05f, 1.0f)
        }
        val weight2D = FloatArray(tile * tile)
        for (ty in 0 until tile) {
            val ry = ramp1D[ty]
            val rowOff = ty * tile
            for (tx in 0 until tile) {
                weight2D[rowOff + tx] = ry * ramp1D[tx]
            }
        }

        val xs = computeTileOffsets(padW, tile, TILE_STRIDE)
        val ys = computeTileOffsets(padH, tile, TILE_STRIDE)

        val byteCount = 1 * tile * tile * 3 * 4
        val inputBuffer = ByteBuffer.allocateDirect(byteCount).apply { order(ByteOrder.nativeOrder()) }
        val outputBuffer = ByteBuffer.allocateDirect(byteCount).apply { order(ByteOrder.nativeOrder()) }

        var nonFinitePixels = 0L
        var totalTilePixels = 0L
        var tileCount = 0

        for (y0 in ys) {
            for (x0 in xs) {
                inputBuffer.clear()
                for (ty in 0 until tile) {
                    val rowOff = (y0 + ty) * padW + x0
                    for (tx in 0 until tile) {
                        val idx = rowOff + tx
                        inputBuffer.putFloat(srcR[idx])
                        inputBuffer.putFloat(srcG[idx])
                        inputBuffer.putFloat(srcB[idx])
                    }
                }
                inputBuffer.rewind()
                outputBuffer.clear()

                currentInterpreter.run(inputBuffer, outputBuffer)
                outputBuffer.rewind()
                tileCount++

                for (ty in 0 until tile) {
                    val dstRow = (y0 + ty) * padW + x0
                    val wRow = ty * tile
                    for (tx in 0 until tile) {
                        val rRaw = outputBuffer.float
                        val gRaw = outputBuffer.float
                        val bRaw = outputBuffer.float

                        val dstIdx = dstRow + tx
                        val rVal: Float
                        val gVal: Float
                        val bVal: Float
                        if (!rRaw.isFinite() || !gRaw.isFinite() || !bRaw.isFinite()) {
                            nonFinitePixels++
                            rVal = srcR[dstIdx]
                            gVal = srcG[dstIdx]
                            bVal = srcB[dstIdx]
                        } else {
                            rVal = rRaw.coerceIn(0.0f, 1.0f)
                            gVal = gRaw.coerceIn(0.0f, 1.0f)
                            bVal = bRaw.coerceIn(0.0f, 1.0f)
                        }
                        totalTilePixels++

                        val w = weight2D[wRow + tx]
                        accR[dstIdx] += rVal * w
                        accG[dstIdx] += gVal * w
                        accB[dstIdx] += bVal * w
                        wSum[dstIdx] += w
                    }
                }
            }
        }

        if (nonFinitePixels == totalTilePixels && totalTilePixels > 0) {
            val reason = "Autoencoder output tensor contained only NaN/Inf values."
            Log.e(TAG, reason)
            lastFailureReason = reason
            return null
        }
        if (nonFinitePixels > 0) {
            Log.w(TAG, "Autoencoder output contained $nonFinitePixels non-finite pixels; preserved local input fallback for affected pixels.")
        }

        // Preserve sharp anatomical details on already clean scans (< 2.5 sigma); keep 100% pure autoencoder output on noisy scans.
        val inputSigma = com.example.neuroclean.utils.estimateForegroundNoiseSigma(bitmap)
        val blendCleanInput = inputSigma < 2.5

        val outPixels = IntArray(width * height)
        for (y in 0 until height) {
            val padRow = y * padW
            val outRow = y * width
            for (x in 0 until width) {
                val pIdx = padRow + x
                val w = wSum[pIdx].coerceAtLeast(1e-6f)
                val aeR = (accR[pIdx] / w).coerceIn(0.0f, 1.0f)
                val aeG = (accG[pIdx] / w).coerceIn(0.0f, 1.0f)
                val aeB = (accB[pIdx] / w).coerceIn(0.0f, 1.0f)
                val outR = if (blendCleanInput) 0.65f * aeR + 0.35f * srcR[pIdx] else aeR
                val outG = if (blendCleanInput) 0.65f * aeG + 0.35f * srcG[pIdx] else aeG
                val outB = if (blendCleanInput) 0.65f * aeB + 0.35f * srcB[pIdx] else aeB
                val r = (outR * 255.0f).roundToInt().coerceIn(0, 255)
                val g = (outG * 255.0f).roundToInt().coerceIn(0, 255)
                val b = (outB * 255.0f).roundToInt().coerceIn(0, 255)
                outPixels[outRow + x] = (0xFF shl 24) or (r shl 16) or (g shl 8) or b
            }
        }

        Log.d(
            TAG,
            "AUTOENCODER_LOG: Tiled native inference complete (${xs.size}x${ys.size}=$tileCount tiles at ${tile}x${tile}) for ${width}x${height} scan."
        )
        return Bitmap.createBitmap(outPixels, width, height, Bitmap.Config.ARGB_8888)
    }

    private fun computeTileOffsets(totalSize: Int, tileSize: Int, stride: Int): IntArray {
        val maxStart = (totalSize - tileSize).coerceAtLeast(0)
        if (maxStart == 0) return intArrayOf(0)
        val offsets = mutableListOf<Int>()
        var pos = 0
        while (pos < maxStart) {
            offsets.add(pos)
            pos += stride
        }
        if (offsets.last() != maxStart) {
            offsets.add(maxStart)
        }
        return offsets.toIntArray()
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
        private const val TILE_STRIDE = 176
        private const val FEATHER_MARGIN = 24.0f
        private const val MAX_NATIVE_EDGE = 1920
    }
}
