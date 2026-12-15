package com.example.neuroclean.ai.models

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import android.util.Log
import com.example.neuroclean.ai.bodypart.BodyPart
import com.example.neuroclean.ai.manager.AnalysisResult
import com.example.neuroclean.ai.manager.MedicalAIModel
import com.example.neuroclean.ai.scantype.ScanType
import com.example.neuroclean.utils.loadBitmapFromUri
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
                    val isUncertain = disease.contains("Uncertain", ignoreCase = true) ||
                        disease.contains("Inconclusive", ignoreCase = true)
                    val isNoTumor = !isUncertain && (
                        disease.contains("Normal", ignoreCase = true) ||
                            disease.contains("No Tumor", ignoreCase = true)
                        )
                    return AnalysisResult(
                        bodyPart = supportedBodyPart,
                        scanType = supportedScanType,
                        diseaseName = disease,
                        confidence = conf,
                        severity = when {
                            disease.contains("Glioma", ignoreCase = true) -> "High"
                            isNoTumor -> "Low"
                            else -> "Moderate"
                        },
                        affectedRegion = if (isUncertain) "Indeterminate Cerebral Region" else "Cerebral Parenchyma & Glial Tissue",
                        recommendation = when {
                            isUncertain -> "Classifier confidence or margin between classes is too low to exclude a lesion reliably. Clinical radiology review is required."
                            isNoTumor -> "Normal brain MRI scan structure. Continue routine care."
                            else -> "Abnormal cerebral finding detected. Schedule immediate consultation with a Neurologist / Neurosurgeon."
                        },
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
        var resized: Bitmap? = null
        try {
            FileInputStream(fileDescriptor.fileDescriptor).use { inputStream ->
                val fileChannel = inputStream.channel
                val tfliteBuffer = fileChannel.map(FileChannel.MapMode.READ_ONLY, fileDescriptor.startOffset, fileDescriptor.declaredLength)

                // Match 02_Brain_Tumor_Model.ipynb training preprocessing: direct resize to 224x224 RGB [0..255]
                resized = if (inputBitmap.width == 224 && inputBitmap.height == 224) {
                    inputBitmap
                } else {
                    Bitmap.createScaledBitmap(inputBitmap, 224, 224, true)
                }

                val inputBuffer = ByteBuffer.allocateDirect(1 * 224 * 224 * 3 * 4).apply {
                    order(ByteOrder.nativeOrder())
                }

                val pixels = IntArray(224 * 224)
                resized!!.getPixels(pixels, 0, 224, 0, 0, 224, 224)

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
                Interpreter(tfliteBuffer).use { interpreter ->
                    interpreter.run(inputBuffer, outputArray)
                }

                val probs = outputArray[0]
                val labels = listOf("Glioma", "Meningioma", "No Tumor", "Pituitary")

                Log.d("BRAIN_MODEL_TRACE", "Brain Model Raw Probabilities: Glioma=${probs[0]}, Meningioma=${probs[1]}, No Tumor=${probs[2]}, Pituitary=${probs[3]}")

                var maxIdx = 0
                var maxProb = probs[0]
                var secondProb = 0f
                val probMap = mutableMapOf<String, Float>()
                for (i in probs.indices) {
                    probMap[labels[i]] = probs[i]
                    if (probs[i] > maxProb) {
                        secondProb = maxProb
                        maxProb = probs[i]
                        maxIdx = i
                    } else if (i != maxIdx && probs[i] > secondProb) {
                        secondProb = probs[i]
                    }
                }
                val margin = maxProb - secondProb
                val rawPrediction = labels[maxIdx]
                val isUncertain = (maxProb < 0.60f || margin < 0.10f) ||
                    (rawPrediction == "No Tumor" && (maxProb < 0.65f || margin < 0.15f))

                val displayDisease = when {
                    isUncertain -> "Uncertain Brain MRI Finding (Clinical Review Required)"
                    rawPrediction == "No Tumor" -> "No Brain Tumor Detected"
                    else -> rawPrediction
                }

                return Triple(displayDisease, maxProb * 100.0f, probMap)
            }
        } finally {
            fileDescriptor.close()
            resized?.let { if (it != inputBitmap && !it.isRecycled) it.recycle() }
        }
    }
}
