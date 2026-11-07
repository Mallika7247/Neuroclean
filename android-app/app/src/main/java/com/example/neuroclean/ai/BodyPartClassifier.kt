package com.example.neuroclean.ai

import android.content.Context
import android.graphics.Bitmap
import android.util.Log
import org.tensorflow.lite.Interpreter
import java.io.FileInputStream
import java.io.IOException
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.channels.FileChannel
import kotlin.math.exp

/**
 * Result of body part classification.
 *
 * @property bodyPart The predicted body part label ("bone", "brain", "breast", "chest", "skin", or "Unknown").
 * @property confidence The confidence percentage of the prediction (0.0 to 100.0).
 */
data class BodyPartPrediction(
    val bodyPart: String,
    val confidence: Float
)

/**
 * Detailed Body Part prediction returning top-1, top-2, and raw probability array.
 */
data class DetailedBodyPartPrediction(
    val topBodyPart: String,
    val topConfidence: Float,
    val secondBodyPart: String,
    val secondConfidence: Float,
    val rawProbabilities: FloatArray
)

/**
 * TensorFlow Lite Body Part Classifier.
 *
 * Loads bodypart_model.tflite from the assets folder and performs inference
 * on input Bitmaps (resized to 224x224 RGB with normalized float inputs).
 *
 * Output classes (in exact order):
 * 1. bone
 * 2. brain
 * 3. breast
 * 4. chest
 * 5. skin
 *
 * Implements AutoCloseable to ensure proper disposal of the TFLite Interpreter.
 */
class BodyPartClassifier(private val context: Context) : AutoCloseable {

    private var interpreter: Interpreter? = null

    init {
        try {
            val modelBuffer = loadModelFile(context, MODEL_FILE_NAME)
            val options = Interpreter.Options().apply {
                setNumThreads(4)
            }
            interpreter = Interpreter(modelBuffer, options)
            val inputTensor = interpreter!!.getInputTensor(0)
            val outputTensor = interpreter!!.getOutputTensor(0)

            Log.d("MODEL_INFO", "INPUT shape=${inputTensor.shape().contentToString()}")
            Log.d("MODEL_INFO", "INPUT type=${inputTensor.dataType()}")
            Log.d("MODEL_INFO", "OUTPUT shape=${outputTensor.shape().contentToString()}")
            Log.d("MODEL_INFO", "OUTPUT type=${outputTensor.dataType()}")
            Log.d(TAG, "BodyPartClassifier initialized successfully with model: $MODEL_FILE_NAME")
        } catch (e: Exception) {
            Log.e(TAG, "Failed to initialize BodyPartClassifier: ${e.message}", e)
        }
    }

    /**
     * Loads a TFLite model file from the assets folder as a memory-mapped ByteBuffer.
     */
    @Throws(IOException::class)
    private fun loadModelFile(context: Context, modelFileName: String): ByteBuffer {
        val fileDescriptor = context.assets.openFd(modelFileName)
        val inputStream = FileInputStream(fileDescriptor.fileDescriptor)
        val fileChannel = inputStream.channel
        val startOffset = fileDescriptor.startOffset
        val declaredLength = fileDescriptor.declaredLength
        return fileChannel.map(FileChannel.MapMode.READ_ONLY, startOffset, declaredLength)
    }

    /**
     * Performs detailed body part classification returning top-1, top-2, and raw probability distribution.
     */
    fun classifyDetailed(bitmap: Bitmap): DetailedBodyPartPrediction {
        val currentInterpreter = interpreter
        if (currentInterpreter == null) {
            Log.e(TAG, "Interpreter is not initialized.")
            return DetailedBodyPartPrediction("Unknown", 0.0f, "Unknown", 0.0f, FloatArray(OUTPUT_CLASSES.size))
        }

        return try {
            // Aspect-ratio preserving resize with letterbox padding to 224x224
            val resizedBitmap = createPaddedSquareBitmap(bitmap, MODEL_INPUT_SIZE)

            // Prepare 224x224x3 float input buffer
            val inputBuffer = ByteBuffer.allocateDirect(1 * MODEL_INPUT_SIZE * MODEL_INPUT_SIZE * 3 * 4).apply {
                order(ByteOrder.nativeOrder())
            }

            val pixels = IntArray(MODEL_INPUT_SIZE * MODEL_INPUT_SIZE)
            resizedBitmap.getPixels(pixels, 0, MODEL_INPUT_SIZE, 0, 0, MODEL_INPUT_SIZE, MODEL_INPUT_SIZE)

            var minPx = 255.0f
            var maxPx = 0.0f
            var sumPx = 0.0

            for (pixel in pixels) {
                val r = ((pixel shr 16) and 0xFF).toFloat()
                val g = ((pixel shr 8) and 0xFF).toFloat()
                val b = (pixel and 0xFF).toFloat()

                minPx = minOf(minPx, r, g, b)
                maxPx = maxOf(maxPx, r, g, b)
                sumPx += (r + g + b) / 3.0

                inputBuffer.putFloat(r)
                inputBuffer.putFloat(g)
                inputBuffer.putFloat(b)
            }

            val meanPx = (sumPx / (MODEL_INPUT_SIZE * MODEL_INPUT_SIZE)).toFloat()

            // CRITICAL FIX: Rewind input ByteBuffer position to 0 so TFLite reads all populated floats
            inputBuffer.rewind()

            // Prepare output array for 5 classes
            val outputArray = Array(1) { FloatArray(OUTPUT_CLASSES.size) }

            // Run TFLite inference
            currentInterpreter.run(inputBuffer, outputArray)

            val rawOutputs = outputArray[0]
            val probabilities = processProbabilities(rawOutputs)

            // Find top-1 class
            var maxIndex = 0
            var maxProb = probabilities[0]
            for (i in 1 until probabilities.size) {
                if (probabilities[i] > maxProb) {
                    maxProb = probabilities[i]
                    maxIndex = i
                }
            }

            // Find top-2 class
            var secondIndex = -1
            var secondProb = -1.0f
            for (i in probabilities.indices) {
                if (i != maxIndex && probabilities[i] > secondProb) {
                    secondProb = probabilities[i]
                    secondIndex = i
                }
            }

            val topClass = OUTPUT_CLASSES.getOrElse(maxIndex) { "Unknown" }
            val topConf = (maxProb * 100.0f).coerceIn(0.0f, 100.0f)

            val secondClass = if (secondIndex >= 0) OUTPUT_CLASSES.getOrElse(secondIndex) { "Unknown" } else "Unknown"
            val secondConf = if (secondIndex >= 0) (secondProb * 100.0f).coerceIn(0.0f, 100.0f) else 0.0f

            Log.d("BODY_PART_TRACE", "Detailed Inference: Top=$topClass (${String.format(java.util.Locale.US, "%.2f", topConf)}%), Second=$secondClass (${String.format(java.util.Locale.US, "%.2f", secondConf)}%)")

            DetailedBodyPartPrediction(
                topBodyPart = topClass,
                topConfidence = topConf,
                secondBodyPart = secondClass,
                secondConfidence = secondConf,
                rawProbabilities = probabilities
            )
        } catch (e: Exception) {
            Log.e(TAG, "Error during bodypart classification inference: ${e.message}", e)
            DetailedBodyPartPrediction("Unknown", 0.0f, "Unknown", 0.0f, FloatArray(OUTPUT_CLASSES.size))
        }
    }

    /**
     * Classifies the given bitmap and returns the predicted body part and confidence percentage.
     */
    fun classify(bitmap: Bitmap): BodyPartPrediction {
        val detailed = classifyDetailed(bitmap)
        return BodyPartPrediction(
            bodyPart = detailed.topBodyPart,
            confidence = detailed.topConfidence
        )
    }

    private fun createPaddedSquareBitmap(source: Bitmap, targetSize: Int): Bitmap {
        val srcWidth = source.width
        val srcHeight = source.height

        if (srcWidth == targetSize && srcHeight == targetSize) {
            return source
        }

        val scale = targetSize.toFloat() / Math.max(srcWidth, srcHeight)
        val scaledWidth = Math.round(srcWidth * scale)
        val scaledHeight = Math.round(srcHeight * scale)

        val scaledBitmap = Bitmap.createScaledBitmap(source, scaledWidth, scaledHeight, true)
        val paddedBitmap = Bitmap.createBitmap(targetSize, targetSize, Bitmap.Config.ARGB_8888)
        val canvas = android.graphics.Canvas(paddedBitmap)
        canvas.drawColor(android.graphics.Color.BLACK)

        val left = (targetSize - scaledWidth) / 2f
        val top = (targetSize - scaledHeight) / 2f
        canvas.drawBitmap(scaledBitmap, left, top, null)

        if (scaledBitmap != source) {
            scaledBitmap.recycle()
        }
        return paddedBitmap
    }

    /**
     * Ensures probabilities sum to 1.0 (applies Softmax if raw logits are returned).
     */
    private fun processProbabilities(rawOutputs: FloatArray): FloatArray {
        val sum = rawOutputs.sum()
        if (sum in 0.9f..1.1f && rawOutputs.all { it in 0.0f..1.0f }) {
            return rawOutputs
        }

        val maxLogit = rawOutputs.maxOrNull() ?: 0.0f
        val expArray = rawOutputs.map { exp((it - maxLogit).toDouble()).toFloat() }
        val expSum = expArray.sum()

        return if (expSum > 0.0f) {
            expArray.map { it / expSum }.toFloatArray()
        } else {
            rawOutputs
        }
    }

    /**
     * Closes the TFLite interpreter and releases native resources.
     */
    override fun close() {
        try {
            interpreter?.close()
            interpreter = null
            Log.d(TAG, "BodyPartClassifier interpreter closed successfully.")
        } catch (e: Exception) {
            Log.e(TAG, "Error closing interpreter: ${e.message}", e)
        }
    }

    companion object {
        private const val TAG = "BodyPartClassifier"
        const val MODEL_FILE_NAME = "bodypart_model.tflite"
        const val MODEL_INPUT_SIZE = 224

        val OUTPUT_CLASSES = listOf(
            "bone",
            "brain",
            "breast",
            "chest",
            "skin"
        )

        fun classifyImage(context: Context, bitmap: Bitmap): BodyPartPrediction {
            return BodyPartClassifier(context).use { classifier ->
                classifier.classify(bitmap)
            }
        }
    }
}
