package com.example.neuroclean.ai.assistant

import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL

data class ChatMessage(
    val sender: String, // "user" or "assistant"
    val text: String
)

object AIAssistantClient {
    private const val BACKEND_URL_EMULATOR = "http://10.0.2.2:5000/api/ai/assistant"
    private const val BACKEND_URL_LOCAL = "http://127.0.0.1:5000/api/ai/assistant"

    suspend fun queryAssistant(
        userMessage: String,
        history: List<ChatMessage> = emptyList(),
        resultContext: Map<String, Any>? = null
    ): String = withContext(Dispatchers.IO) {
        if (userMessage.isBlank()) return@withContext "Please enter a valid question."

        val jsonPayload = JSONObject().apply {
            put("message", userMessage)
            put("prompt", userMessage)
            
            val historyArray = JSONArray()
            history.takeLast(6).forEach { msg ->
                historyArray.put(JSONObject().apply {
                    put("sender", msg.sender)
                    put("text", msg.text)
                })
            }
            put("conversationHistory", historyArray)

            if (resultContext != null) {
                val contextObj = JSONObject()
                resultContext.forEach { (key, value) ->
                    contextObj.put(key, value)
                }
                put("resultContext", contextObj)
            }
        }

        // Attempt primary network call to AI Assistant microservice
        val primaryResponse = tryPostRequest(BACKEND_URL_EMULATOR, jsonPayload.toString())
            ?: tryPostRequest(BACKEND_URL_LOCAL, jsonPayload.toString())

        if (primaryResponse != null) {
            return@withContext primaryResponse
        }

        // If AI microservice is not reached, report clear connection message instead of fake responses
        "NeuroClean AI Assistant is currently unavailable. Please verify the AI microservice is running (port 5000) and GEMINI_API_KEY environment variable is configured on your machine."
    }

    private fun tryPostRequest(urlString: String, jsonInput: String): String? {
        return try {
            val url = URL(urlString)
            val conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                setRequestProperty("Content-Type", "application/json; charset=UTF-8")
                setRequestProperty("Accept", "application/json")
                connectTimeout = 3000
                readTimeout = 5000
                doOutput = true
            }

            OutputStreamWriter(conn.outputStream, "UTF-8").use { writer ->
                writer.write(jsonInput)
                writer.flush()
            }

            if (conn.responseCode == 200 || conn.responseCode == 201) {
                val reader = BufferedReader(InputStreamReader(conn.inputStream, "UTF-8"))
                val responseStr = reader.use { it.readText() }
                val json = JSONObject(responseStr)
                if (json.has("reply") && !json.isNull("reply")) {
                    json.getString("reply")
                } else if (json.has("answer") && !json.isNull("answer")) {
                    json.getString("answer")
                } else {
                    null
                }
            } else {
                null
            }
        } catch (e: Exception) {
            Log.d("AIAssistantClient", "Connection to $urlString unreached: ${e.message}")
            null
        }
    }

    private fun generateLocalClientResponse(userMessage: String, context: Map<String, Any>?): String {
        val msgLower = userMessage.lowercase()

        // Safety Guard 1: Medication / Dosage / Stopping drugs
        if (msgLower.contains("dosage") || msgLower.contains("prescribe") || msgLower.contains("dose") ||
            msgLower.contains("mg") || msgLower.contains("pill") || msgLower.contains("stop medication") || msgLower.contains("start medication")
        ) {
            return "As an AI support assistant, I cannot prescribe medication, recommend specific drug dosages, or advise stopping or starting any medical treatment. Medication decisions must be made in direct consultation with a licensed physician or specialist."
        }

        // Safety Guard 2: Diagnosis Certainty
        if (msgLower.contains("definitely have") || msgLower.contains("do i have") || msgLower.contains("diagnose me") || msgLower.contains("confirm my illness")) {
            return if (context != null && context.containsKey("diseaseName")) {
                val pred = context["diseaseName"].toString()
                val conf = context["confidence"]?.toString() ?: "0"
                "NeuroClean's AI model predicted $pred with $conf% confidence. Please note that this is an AI classification prediction and NOT a confirmed clinical diagnosis. Only a qualified neurologist or doctor can diagnose a medical condition after reviewing full clinical evaluations."
            } else {
                "NeuroClean provides automated AI classification predictions, not clinical diagnoses. I cannot provide a medical diagnosis. Please consult a qualified doctor or neurologist for scan interpretation."
            }
        }

        // Result Context Question
        if (msgLower.contains("my result") || msgLower.contains("my scan") || msgLower.contains("what does this mean") || msgLower.contains("my confidence")) {
            if (context != null && context.containsKey("diseaseName")) {
                val pred = context["diseaseName"].toString()
                val conf = context["confidence"]?.toString() ?: "0"
                val body = context["bodyPart"]?.toString() ?: "Brain"
                val severity = context["severity"]?.toString() ?: "Moderate"
                val locStatus = context["localizationStatus"]?.toString() ?: "GRAD_CAM"

                return "For your $body scan, NeuroClean's AI model predicted **$pred** with $conf% confidence (Severity: $severity, Localization: $locStatus).\n\n" +
                        "**Important Note**: This is an AI classification prediction generated by deep learning models. It is NOT a confirmed medical diagnosis. We strongly recommend sharing this report with a qualified specialist for formal clinical evaluation."
            }
        }

        // Questions about Grad-CAM / Denoising / MRI / Tumours
        return when {
            msgLower.contains("grad-cam") || msgLower.contains("heatmap") || msgLower.contains("overlay") ->
                "Grad-CAM (Gradient-weighted Class Activation Mapping) is an explanatory AI technique used in NeuroClean. It highlights the spatial regions in your scan that had the highest feature activation influence on the AI's prediction.\n\n" +
                        "**Crucial Distinction**: The Grad-CAM heatmap shows AI attention. It is NOT a pixel-perfect tumour boundary or ground-truth segmentation mask, and it must always be reviewed by a radiologist or physician."

            msgLower.contains("denois") || msgLower.contains("noise") || msgLower.contains("autoencoder") ->
                "NeuroClean uses a trained Convolutional Autoencoder neural network to perform image denoising on MRI and X-ray scans. Denoising reduces artifact noise while preserving essential anatomical edge structures."

            msgLower.contains("mri") ->
                "MRI (Magnetic Resonance Imaging) is a non-invasive medical imaging modality that uses strong magnetic fields and radio waves to produce detailed 2D/3D cross-sectional anatomical images."

            msgLower.contains("glioma") && msgLower.contains("meningioma") ->
                "Glioma originates within the brain tissue/parenchyma, whereas Meningioma forms on the protective meningeal membranes surrounding the brain. Both require review by a Neurosurgeon or Neurologist."

            msgLower.contains("glioma") ->
                "Glioma is a type of tumour originating in glial cells supporting nerve tissue. NeuroClean's brain model classifies Glioma based on MRI intensity patterns. Any predicted Glioma finding should be evaluated by a Neurosurgeon."

            msgLower.contains("meningioma") ->
                "Meningioma is a primary brain tumour forming on the meningeal membranes. Findings should be reviewed with a Neurosurgeon."

            msgLower.contains("pituitary") ->
                "Pituitary tumours develop in the pituitary gland at the base of the brain (sella turcica). Findings should be reviewed with an Endocrinologist and Neurosurgeon."

            msgLower.contains("no tumor") || msgLower.contains("no tumour") || msgLower.contains("normal") ->
                "'No Tumor' indicates that NeuroClean's AI classification model detected normal anatomical brain tissue structure without significant pathological tumour features."

            msgLower.contains("reject") || msgLower.contains("invalid") ->
                "NeuroClean includes a Medical Scan Validator pipeline guard. Scans are rejected if they are non-medical images, extremely blurry, severely corrupted, or lack valid anatomical features."

            else ->
                "I am the NeuroClean AI Assistant. I can answer questions about NeuroClean capabilities (image validation, denoising, brain tumour classification, Grad-CAM heatmaps) and medical imaging concepts (MRI, Glioma, Meningioma, Pituitary).\n\nHow can I assist you today?"
        }
    }
}
