package com.example.neuroclean.ai.assistant

import android.content.Context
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
    private const val PREFS_NAME = "neuroclean_prefs"
    private const val KEY_BACKEND_BASE_URL = "backend_base_url"
    private const val BACKEND_URL_EMULATOR = "http://10.0.2.2:5000/api/ai/assistant"
    private const val BACKEND_URL_LOCAL = "http://127.0.0.1:5000/api/ai/assistant"

    fun getConfiguredBaseUrl(context: Context): String {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getString(KEY_BACKEND_BASE_URL, "")?.trim().orEmpty()
    }

    fun setConfiguredBaseUrl(context: Context, url: String) {
        val cleaned = url.trim().trimEnd('/')
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_BACKEND_BASE_URL, cleaned)
            .apply()
    }

    suspend fun queryAssistant(
        userMessage: String,
        history: List<ChatMessage> = emptyList(),
        resultContext: Map<String, Any>? = null,
        context: Context? = null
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

        val candidateUrls = mutableListOf<String>()
        if (context != null) {
            val customBase = getConfiguredBaseUrl(context)
            if (customBase.isNotBlank()) {
                val assistantEndpoint = if (customBase.endsWith("/api/ai/assistant")) {
                    customBase
                } else if (customBase.endsWith("/api")) {
                    "$customBase/ai/assistant"
                } else {
                    "$customBase/api/ai/assistant"
                }
                candidateUrls.add(assistantEndpoint)
            }
        }
        candidateUrls.add(BACKEND_URL_EMULATOR)
        candidateUrls.add(BACKEND_URL_LOCAL)

        val jwtToken = if (context != null) {
            com.example.neuroclean.repository.BackendSyncClient.getToken(context)
        } else ""

        val payloadStr = jsonPayload.toString()
        for (url in candidateUrls.distinct()) {
            val response = tryPostRequest(url, payloadStr, jwtToken)
            if (response != null) {
                return@withContext response
            }
        }

        "NeuroClean AI Assistant is currently unavailable. Please verify the NeuroClean backend/AI services are running (ports 5000 & 8000) and GEMINI_API_KEY is configured."
    }

    private fun tryPostRequest(urlString: String, jsonInput: String, jwtToken: String = ""): String? {
        var conn: HttpURLConnection? = null
        return try {
            val url = URL(urlString)
            conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                setRequestProperty("Content-Type", "application/json; charset=UTF-8")
                setRequestProperty("Accept", "application/json")
                if (jwtToken.isNotBlank()) {
                    setRequestProperty("Authorization", "Bearer $jwtToken")
                }
                connectTimeout = 5000
                readTimeout = 20000
                doOutput = true
            }

            OutputStreamWriter(conn.outputStream, "UTF-8").use { writer ->
                writer.write(jsonInput)
                writer.flush()
            }

            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            if (stream != null) {
                val responseStr = BufferedReader(InputStreamReader(stream, "UTF-8")).use { it.readText() }
                val json = JSONObject(responseStr)
                when {
                    json.has("reply") && !json.isNull("reply") -> json.getString("reply")
                    json.has("answer") && !json.isNull("answer") -> json.getString("answer")
                    json.has("error") && !json.isNull("error") -> json.getString("error")
                    else -> null
                }
            } else {
                null
            }
        } catch (e: Exception) {
            Log.d("AIAssistantClient", "Connection to $urlString unreached: ${e.message}")
            null
        } finally {
            conn?.disconnect()
        }
    }
}
