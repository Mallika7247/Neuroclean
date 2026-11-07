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

class ChestAIModel(private val context: Context? = null) : MedicalAIModel {
    override val modelName: String = "Chest X-Ray AI Model v1.2"
    override val supportedScanType: ScanType = ScanType.X_RAY
    override val supportedBodyPart: BodyPart = BodyPart.CHEST

    override suspend fun analyze(imageUri: Uri): AnalysisResult {
        val ctx = context
        if (ctx != null) {
            try {
                val bitmap = loadBitmapFromUri(ctx, imageUri)
                if (bitmap != null) {
                    val (disease, conf) = runChestInference(ctx, bitmap)
                    return AnalysisResult(
                        bodyPart = supportedBodyPart,
                        scanType = supportedScanType,
                        diseaseName = disease,
                        confidence = conf,
                        severity = if (disease.contains("Pneumonia", ignoreCase = true)) "Moderate to High" else "Low",
                        affectedRegion = "Thoracic Cavity & Pulmonary Parenchyma",
                        recommendation = if (disease.contains("Pneumonia", ignoreCase = true)) "Schedule pulmonary consultation for antibiotic evaluation." else "Normal pulmonary structures. Continue routine care.",
                        specialistType = "Pulmonologist",
                        modelUsed = modelName,
                        timestamp = Timestamp.now(),
                        imageUrl = imageUri.toString(),
                        psnr = null,
                        ssim = null
                    )
                }
            } catch (e: Exception) {
                Log.e("ChestAIModel", "Error executing chest TFLite inference: ${e.message}", e)
            }
        }

        return AnalysisResult(
            bodyPart = supportedBodyPart,
            scanType = supportedScanType,
            diseaseName = "Specialized chest analysis model not available",
            confidence = 0.0f,
            severity = "N/A",
            affectedRegion = "Thoracic Domain",
            recommendation = "No specialized chest disease classification TFLite model is currently registered.",
            specialistType = "Pulmonologist",
            modelUsed = "N/A",
            timestamp = Timestamp.now(),
            imageUrl = imageUri.toString(),
            psnr = null,
            ssim = null
        )
    }

    private fun runChestInference(ctx: Context, inputBitmap: Bitmap): Pair<String, Float> {
        val fileDescriptor = ctx.assets.openFd("chest_xray_model.tflite")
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

        // Pass raw float pixel RGB values [0.0f, 255.0f] as expected by chest_xray_model.tflite internal Rescaling layer
        for (pixel in pixels) {
            val r = ((pixel shr 16) and 0xFF).toFloat()
            val g = ((pixel shr 8) and 0xFF).toFloat()
            val b = (pixel and 0xFF).toFloat()

            inputBuffer.putFloat(r)
            inputBuffer.putFloat(g)
            inputBuffer.putFloat(b)
        }

        inputBuffer.rewind()
        val outputArray = Array(1) { FloatArray(1) }
        interpreter.run(inputBuffer, outputArray)
        interpreter.close()

        val prob = outputArray[0][0]
        Log.d("CHEST_MODEL_TRACE", "Chest Model Raw Output Probability: $prob")

        val isPneumonia = prob >= 0.5f
        val disease = if (isPneumonia) "Pneumonia Detected" else "Normal Chest X-Ray"
        val confidence = if (isPneumonia) prob * 100.0f else (1.0f - prob) * 100.0f

        return Pair(disease, confidence)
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
