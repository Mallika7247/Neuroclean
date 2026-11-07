package com.example.neuroclean.ai.models

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Log
import com.example.neuroclean.ai.bodypart.BodyPart
import com.example.neuroclean.ai.manager.AnalysisResult
import com.example.neuroclean.ai.manager.MedicalAIModel
import com.example.neuroclean.ai.scantype.ScanType
import com.google.firebase.Timestamp
import org.tensorflow.lite.Interpreter
import java.io.FileInputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.channels.FileChannel

class BrainAIModel(private val context: Context? = null) : MedicalAIModel {
    override val modelName: String = "Brain Tumor AI Model v2.4"
    override val supportedScanType: ScanType = ScanType.MRI
    override val supportedBodyPart: BodyPart = BodyPart.BRAIN

    override suspend fun analyze(imageUri: Uri): AnalysisResult {
        val ctx = context
        if (ctx != null) {
            try {
                val bitmap = loadBitmapFromUri(ctx, imageUri)
                if (bitmap != null) {
                    val (disease, conf, probMap) = runBrainInference(ctx, bitmap)
                    return AnalysisResult(
                        bodyPart = supportedBodyPart,
                        scanType = supportedScanType,
                        diseaseName = disease,
                        confidence = conf,
                        severity = if (disease.contains("Glioma", ignoreCase = true)) "High" else (if (disease.contains("Normal", ignoreCase = true) || disease.contains("No Tumor", ignoreCase = true)) "Low" else "Moderate"),
                        affectedRegion = "Cerebral Parenchyma & Glial Tissue",
                        recommendation = if (disease.contains("Normal", ignoreCase = true) || disease.contains("No Tumor", ignoreCase = true)) "Normal brain MRI scan structure. Continue routine care." else "Abnormal cerebral finding detected. Schedule immediate consultation with a Neurologist / Neurosurgeon.",
                        specialistType = "Neurologist",
                        modelUsed = modelName,
                        timestamp = Timestamp.now(),
                        imageUrl = imageUri.toString(),
                        psnr = null,
                        ssim = null,
                        allClassProbabilities = probMap,
                        inferenceStatus = "SUCCESS"
                    )
                }
            } catch (e: Exception) {
                Log.e("BrainAIModel", "Error executing brain TFLite inference: ${e.message}", e)
            }
        }

        return AnalysisResult(
            bodyPart = supportedBodyPart,
            scanType = supportedScanType,
            diseaseName = "Brain MRI scan analysis failed",
            confidence = 0.0f,
            severity = "N/A",
            affectedRegion = "Cerebral Domain",
            recommendation = "Brain MRI scan analysis could not be completed.",
            specialistType = "Neurologist",
            modelUsed = modelName,
            timestamp = Timestamp.now(),
            imageUrl = imageUri.toString(),
            psnr = null,
            ssim = null,
            allClassProbabilities = null,
            inferenceStatus = "FAILURE"
        )
    }

    private fun runBrainInference(ctx: Context, inputBitmap: Bitmap): Triple<String, Float, Map<String, Float>> {
        val modelFileName = "brain_tumor_model.tflite"

        val fileDescriptor = ctx.assets.openFd(modelFileName)
        val inputStream = FileInputStream(fileDescriptor.fileDescriptor)
        val fileChannel = inputStream.channel
        val tfliteBuffer = fileChannel.map(FileChannel.MapMode.READ_ONLY, fileDescriptor.startOffset, fileDescriptor.declaredLength)

        val interpreter = Interpreter(tfliteBuffer)
        val resized = createPaddedSquareBitmap(inputBitmap, 224)

        val inputBuffer = ByteBuffer.allocateDirect(1 * 224 * 224 * 3 * 4).apply {
            order(ByteOrder.nativeOrder())
        }

        val pixels = IntArray(224 * 224)
        resized.getPixels(pixels, 0, 224, 0, 0, 224, 224)

        // Pass raw float pixel RGB values [0.0f, 255.0f] as expected by brain_tumor_model.tflite internal Rescaling layer
        for (pixel in pixels) {
            val r = ((pixel shr 16) and 0xFF).toFloat()
            val g = ((pixel shr 8) and 0xFF).toFloat()
            val b = (pixel and 0xFF).toFloat()

            inputBuffer.putFloat(r)
            inputBuffer.putFloat(g)
            inputBuffer.putFloat(b)
        }

        inputBuffer.rewind()
        val outputArray = Array(1) { FloatArray(4) }
        interpreter.run(inputBuffer, outputArray)
        interpreter.close()

        val probs = outputArray[0]
        val labels = listOf("Glioma", "Meningioma", "No Tumor", "Pituitary")

        Log.d("BRAIN_MODEL_TRACE", "Brain Model Raw Probabilities: Glioma=${probs[0]}, Meningioma=${probs[1]}, No Tumor=${probs[2]}, Pituitary=${probs[3]}")

        var maxIdx = 0
        var maxProb = probs[0]
        val probMap = mutableMapOf<String, Float>()
        for (i in probs.indices) {
            probMap[labels[i]] = probs[i]
            if (probs[i] > maxProb) {
                maxProb = probs[i]
                maxIdx = i
            }
        }

        val rawPrediction = labels[maxIdx]
        val displayDisease = if (rawPrediction == "No Tumor") "No Brain Tumor Detected" else rawPrediction

        return Triple(displayDisease, maxProb * 100.0f, probMap)
    }

    private fun createPaddedSquareBitmap(source: Bitmap, targetSize: Int): Bitmap {
        val srcWidth = source.width
        val srcHeight = source.height
        if (srcWidth == targetSize && srcHeight == targetSize) return source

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

        if (scaledBitmap != source) scaledBitmap.recycle()
        return paddedBitmap
    }

    private fun loadBitmapFromUri(ctx: Context, uri: Uri): Bitmap? {
        return try {
            val inputStream = ctx.contentResolver.openInputStream(uri)
            BitmapFactory.decodeStream(inputStream)
        } catch (e: Exception) {
            null
        }
    }
}
