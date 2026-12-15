package com.example.neuroclean.repository

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Log
import com.example.neuroclean.ai.assistant.AIAssistantClient
import com.example.neuroclean.screens.MedicalReportItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.ByteArrayOutputStream
import java.io.DataOutputStream
import java.io.File
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL

object BackendSyncClient {
    private const val TAG = "BackendSyncClient"
    private const val PREFS_NAME = "neuroclean_prefs"
    private const val KEY_TOKEN = "backend_jwt_token"
    private const val KEY_EMAIL = "backend_user_email"

    private fun candidateApiRoots(context: Context): List<String> {
        val list = mutableListOf<String>()
        val configured = AIAssistantClient.getConfiguredBaseUrl(context)
        if (configured.isNotBlank()) {
            val cleaned = configured.trimEnd('/')
            val root = when {
                cleaned.endsWith("/api/ai/assistant") -> cleaned.removeSuffix("/ai/assistant")
                cleaned.endsWith("/api") -> cleaned
                else -> "$cleaned/api"
            }
            list.add(root)
        }
        list.add("http://10.0.2.2:5000/api")
        list.add("http://127.0.0.1:5000/api")
        return list.distinct()
    }

    fun getToken(context: Context): String {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_TOKEN, "")?.trim().orEmpty()
    }

    fun clearSession(context: Context) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .remove(KEY_TOKEN)
            .remove(KEY_EMAIL)
            .apply()
    }

    private fun saveToken(context: Context, token: String, email: String) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_TOKEN, token)
            .putString(KEY_EMAIL, email)
            .apply()
    }

    suspend fun syncAuthSession(
        context: Context,
        email: String,
        password: String,
        name: String = "",
        role: String = "Patient"
    ): Boolean = withContext(Dispatchers.IO) {
        val cleanEmail = email.trim()
        if (cleanEmail.isBlank() || password.length < 6) return@withContext false

        for (apiRoot in candidateApiRoots(context)) {
            val loginPayload = JSONObject().apply {
                put("email", cleanEmail)
                put("password", password)
            }.toString()

            val loginRes = requestJson("$apiRoot/auth/login", "POST", loginPayload, null)
            if (loginRes != null && loginRes.first in 200..299) {
                val json = JSONObject(loginRes.second)
                val token = json.optString("token")
                if (token.isNotBlank()) {
                    saveToken(context, token, cleanEmail)
                    return@withContext true
                }
            }

            if (loginRes != null && loginRes.first == 401) {
                val regPayload = JSONObject().apply {
                    put("name", name.ifBlank { cleanEmail.substringBefore("@") })
                    put("email", cleanEmail)
                    put("password", password)
                    put("role", if (role.equals("Doctor", ignoreCase = true)) "Doctor" else "Patient")
                }.toString()
                val regRes = requestJson("$apiRoot/auth/register", "POST", regPayload, null)
                if (regRes != null && regRes.first in 200..299) {
                    val json = JSONObject(regRes.second)
                    val token = json.optString("token")
                    if (token.isNotBlank()) {
                        saveToken(context, token, cleanEmail)
                        return@withContext true
                    }
                }
            }
        }
        false
    }

    internal fun buildSyncFields(item: MedicalReportItem): LinkedHashMap<String, String> {
        val fields = linkedMapOf(
            "reportId" to item.reportId,
            "clientRequestId" to item.reportId,
            "scanType" to item.scanType,
            "bodyPart" to item.bodyPart,
            "predictionResult" to item.predictionResult,
            "confidence" to item.confidenceScore.toString(),
            "severity" to item.severity,
            "brainRegion" to item.brainRegion,
            "denoisingStatus" to item.denoisingStatus,
            "processingStatus" to item.processingStatus,
            "notes" to item.hospitalNotes
        )
        item.psnr?.let { fields["psnr"] = it.toString() }
        item.ssim?.let { fields["ssim"] = it.toString() }
        item.noiseLevel?.takeIf { it.isNotBlank() }?.let { fields["noiseLevel"] = it }
        item.inputNoiseSigma?.let { fields["inputNoiseSigma"] = it.toString() }
        item.outputNoiseSigma?.let { fields["outputNoiseSigma"] = it.toString() }
        item.noiseReductionPercent?.let { fields["noiseReductionPercent"] = it.toString() }
        item.edgePreservationRatio?.let { fields["edgePreservationRatio"] = it.toString() }
        item.errorMessage?.let { fields["errorMessage"] = it }
        return fields
    }

    suspend fun pushScan(
        context: Context,
        item: MedicalReportItem
    ): Boolean = withContext(Dispatchers.IO) {
        val token = getToken(context)
        if (token.isBlank()) return@withContext false

        val fields = buildSyncFields(item)

        val files = mutableMapOf<String, File>()
        File(item.originalPath).takeIf { item.originalPath.isNotBlank() && it.exists() }?.let { files["original"] = it }
        File(item.denoisedPath).takeIf { item.denoisedPath.isNotBlank() && it.exists() }?.let { files["denoised"] = it }

        for (apiRoot in candidateApiRoots(context)) {
            val code = postMultipart("$apiRoot/scans/sync", token, item.reportId, fields, files)
            if (code in 200..299) {
                Log.d(TAG, "Synchronized scan ${item.reportId} to backend ($apiRoot)")
                return@withContext true
            }
        }
        false
    }

    suspend fun pullAndSyncScans(
        context: Context,
        userId: String
    ): List<MedicalReportItem> = withContext(Dispatchers.IO) {
        val localList = LocalScanStore.getScansForUser(context, userId)
        val token = getToken(context)
        if (token.isBlank()) return@withContext localList

        var workingRoot: String? = null
        var remoteRaw: String? = null
        for (apiRoot in candidateApiRoots(context)) {
            val res = requestJson("$apiRoot/scans/history", "GET", null, token)
            if (res != null && res.first in 200..299) {
                workingRoot = apiRoot
                remoteRaw = res.second
                break
            }
        }

        if (remoteRaw == null || workingRoot == null) {
            return@withContext localList
        }

        val remoteItems = parseRemoteScans(remoteRaw, workingRoot)
        val remoteIds = remoteItems.map { it.reportId }.toSet()

        var pushedAny = false
        for (localItem in localList) {
            if (!remoteIds.contains(localItem.reportId)) {
                if (pushScan(context, localItem)) {
                    pushedAny = true
                }
            }
        }

        val finalRemote = if (pushedAny) {
            val refreshed = requestJson("$workingRoot/scans/history", "GET", null, token)
            if (refreshed != null && refreshed.first in 200..299) parseRemoteScans(refreshed.second, workingRoot) else remoteItems
        } else {
            remoteItems
        }

        val merged = LocalScanStore.mergeReports(finalRemote, localList)
        for (m in merged) {
            LocalScanStore.saveScan(context, userId, m)
        }
        LocalScanStore.getScansForUser(context, userId)
    }

    suspend fun deleteRemoteScan(context: Context, reportId: String) = withContext(Dispatchers.IO) {
        val token = getToken(context)
        if (token.isBlank()) return@withContext
        for (apiRoot in candidateApiRoots(context)) {
            val res = requestJson("$apiRoot/scans/$reportId", "DELETE", null, token)
            if (res != null && res.first in 200..299) break
        }
    }

    suspend fun fetchProtectedBitmap(context: Context, urlString: String): Bitmap? = withContext(Dispatchers.IO) {
        if (!urlString.startsWith("http", ignoreCase = true)) return@withContext null
        val token = getToken(context)
        var conn: HttpURLConnection? = null
        try {
            conn = (URL(urlString).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                if (token.isNotBlank()) setRequestProperty("Authorization", "Bearer $token")
                connectTimeout = 5000
                readTimeout = 12000
            }
            if (conn.responseCode in 200..299) {
                conn.inputStream.use { stream -> BitmapFactory.decodeStream(stream) }
            } else null
        } catch (e: Exception) {
            null
        } finally {
            conn?.disconnect()
        }
    }

    private fun parseRemoteScans(jsonArrayStr: String, apiRoot: String): List<MedicalReportItem> {
        val hostBase = apiRoot.removeSuffix("/api")
        return try {
            val arr = JSONArray(jsonArrayStr)
            val list = mutableListOf<MedicalReportItem>()
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                val id = o.optString("id")
                val bodyPart = o.optString("detectedBodyPart", o.optString("bodyPart", "Brain"))
                val origUrl = o.optString("originalImageUrl").takeIf { it.isNotBlank() }?.let { if (it.startsWith("/")) "$hostBase$it" else it } ?: ""
                val denUrl = o.optString("denoisedImageUrl").takeIf { it.isNotBlank() && it != "null" }?.let { if (it.startsWith("/")) "$hostBase$it" else it } ?: ""
                val repUrl = o.optString("reportUrl").takeIf { it.isNotBlank() && it != "null" }?.let { if (it.startsWith("/")) "$hostBase$it" else it } ?: ""

                list.add(
                    MedicalReportItem(
                        reportId = id,
                        patientName = o.optString("patientName", "Patient"),
                        patientId = o.optString("userId").take(8),
                        dateTime = o.optString("createdAt").replace("T", " ").take(19),
                        predictionResult = o.optString("diseaseName", o.optString("tumourStatus", "Analysis Complete")),
                        tumorType = o.optString("tumourStatus", "Analysis Complete"),
                        confidenceScore = o.optDouble("confidence", 0.0),
                        severity = o.optString("severity", "Low"),
                        brainRegion = o.optString("affectedRegion", "$bodyPart Anatomical Region"),
                        modelVersion = "NeuroClean Backend + TFLite",
                        analysisDuration = o.optLong("processingTimeMs", 0L).let { if (it > 0) "$it ms" else "Completed" },
                        hospitalNotes = o.optString("notes", "Synchronized Backend Record"),
                        mriImageUrl = denUrl.ifBlank { origUrl },
                        pdfUrl = repUrl,
                        scanType = o.optString("scanType", "MRI"),
                        bodyPart = bodyPart,
                        psnr = if (o.has("psnr") && !o.isNull("psnr")) o.optDouble("psnr") else null,
                        ssim = if (o.has("ssim") && !o.isNull("ssim")) o.optDouble("ssim") else null,
                        noiseLevel = o.optString("noiseLevel").takeIf { it.isNotBlank() && it != "null" },
                        inputNoiseSigma = if (o.has("inputNoiseSigma") && !o.isNull("inputNoiseSigma")) o.optDouble("inputNoiseSigma") else null,
                        outputNoiseSigma = if (o.has("outputNoiseSigma") && !o.isNull("outputNoiseSigma")) o.optDouble("outputNoiseSigma") else null,
                        noiseReductionPercent = if (o.has("noiseReductionPercent") && !o.isNull("noiseReductionPercent")) o.optDouble("noiseReductionPercent") else null,
                        edgePreservationRatio = if (o.has("edgePreservationRatio") && !o.isNull("edgePreservationRatio")) o.optDouble("edgePreservationRatio") else null,
                        denoisingStatus = o.optString("denoisingStatus", if (denUrl.isNotBlank()) "COMPLETED" else "FAILED"),
                        processingStatus = o.optString("processingStatus", "COMPLETED"),
                        errorMessage = o.optString("errorMessage").takeIf { it.isNotBlank() && it != "null" },
                        originalPath = origUrl,
                        denoisedPath = denUrl
                    )
                )
            }
            list
        } catch (e: Exception) {
            Log.e(TAG, "Failed parsing remote history: ${e.message}")
            emptyList()
        }
    }

    private fun requestJson(urlString: String, method: String, body: String?, token: String?): Pair<Int, String>? {
        var conn: HttpURLConnection? = null
        return try {
            conn = (URL(urlString).openConnection() as HttpURLConnection).apply {
                requestMethod = method
                setRequestProperty("Accept", "application/json")
                if (token != null) setRequestProperty("Authorization", "Bearer $token")
                connectTimeout = 3500
                readTimeout = 8000
                if (body != null) {
                    setRequestProperty("Content-Type", "application/json; charset=UTF-8")
                    doOutput = true
                }
            }
            if (body != null) {
                OutputStreamWriter(conn.outputStream, "UTF-8").use {
                    it.write(body)
                    it.flush()
                }
            }
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val text = if (stream != null) BufferedReader(InputStreamReader(stream, "UTF-8")).use { it.readText() } else ""
            Pair(code, text)
        } catch (e: Exception) {
            null
        } finally {
            conn?.disconnect()
        }
    }

    private fun postMultipart(
        urlString: String,
        token: String,
        idempotencyKey: String,
        fields: Map<String, String>,
        files: Map<String, File>
    ): Int {
        var conn: HttpURLConnection? = null
        val boundary = "----NeuroCleanSync${System.currentTimeMillis()}"
        return try {
            conn = (URL(urlString).openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                setRequestProperty("Authorization", "Bearer $token")
                setRequestProperty("Idempotency-Key", idempotencyKey)
                setRequestProperty("Content-Type", "multipart/form-data; boundary=$boundary")
                connectTimeout = 5000
                readTimeout = 20000
                doOutput = true
            }
            val bos = ByteArrayOutputStream()
            val dos = DataOutputStream(bos)
            for ((k, v) in fields) {
                dos.writeBytes("--$boundary\r\n")
                dos.writeBytes("Content-Disposition: form-data; name=\"$k\"\r\n\r\n")
                dos.write(v.toByteArray(Charsets.UTF_8))
                dos.writeBytes("\r\n")
            }
            for ((fieldName, file) in files) {
                dos.writeBytes("--$boundary\r\n")
                dos.writeBytes("Content-Disposition: form-data; name=\"$fieldName\"; filename=\"${file.name}\"\r\n")
                dos.writeBytes("Content-Type: image/png\r\n\r\n")
                dos.write(file.readBytes())
                dos.writeBytes("\r\n")
            }
            dos.writeBytes("--$boundary--\r\n")
            dos.flush()
            conn.outputStream.use { it.write(bos.toByteArray()) }
            conn.responseCode
        } catch (e: Exception) {
            -1
        } finally {
            conn?.disconnect()
        }
    }
}
