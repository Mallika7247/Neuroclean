package com.example.neuroclean.utils

import android.graphics.Bitmap
import android.util.Log
import org.json.JSONObject
import java.io.BufferedReader
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.io.PrintWriter
import java.net.HttpURLConnection
import java.net.URL
import kotlin.math.min

object CloudinaryUploader {
    private const val CLOUD_NAME = "yeey4tc5"
    private const val UPLOAD_PRESET = "neuroclean_mri"
    private const val UPLOAD_URL = "https://api.cloudinary.com/v1_1/$CLOUD_NAME/image/upload"
    private const val RAW_UPLOAD_URL = "https://api.cloudinary.com/v1_1/$CLOUD_NAME/raw/upload"

    fun uploadBitmap(
        bitmap: Bitmap,
        onProgress: (Int) -> Unit,
        onSuccess: (String) -> Unit,
        onError: (String) -> Unit
    ) {
        val baos = ByteArrayOutputStream()
        bitmap.compress(Bitmap.CompressFormat.JPEG, 90, baos)
        val imageBytes = baos.toByteArray()
        uploadBytes(imageBytes, "mri_scan.jpg", "image/jpeg", UPLOAD_URL, onProgress, onSuccess, onError)
    }

    fun uploadFile(
        file: File,
        mimeType: String = "application/pdf",
        onProgress: (Int) -> Unit,
        onSuccess: (String) -> Unit,
        onError: (String) -> Unit
    ) {
        try {
            val fileBytes = FileInputStream(file).use { it.readBytes() }
            val endpoint = if (mimeType.contains("pdf")) RAW_UPLOAD_URL else UPLOAD_URL
            uploadBytes(fileBytes, file.name, mimeType, endpoint, onProgress, onSuccess, onError)
        } catch (e: Exception) {
            onError("File read error: ${e.message}")
        }
    }

    private fun uploadBytes(
        bytes: ByteArray,
        filename: String,
        mimeType: String,
        endpoint: String,
        onProgress: (Int) -> Unit,
        onSuccess: (String) -> Unit,
        onError: (String) -> Unit
    ) {
        Thread {
            try {
                Log.d("CloudinaryStorage", "Starting Cloudinary upload: $filename to $endpoint")
                val boundary = "---CloudinaryBoundary" + System.currentTimeMillis()
                val LINE_FEED = "\r\n"
                val url = URL(endpoint)
                val conn = url.openConnection() as HttpURLConnection
                conn.useCaches = false
                conn.doOutput = true
                conn.doInput = true
                conn.requestMethod = "POST"
                conn.setRequestProperty("Content-Type", "multipart/form-data; boundary=$boundary")

                val outputStream = conn.outputStream
                val writer = PrintWriter(OutputStreamWriter(outputStream, "UTF-8"), true)

                // Add upload_preset
                writer.append("--").append(boundary).append(LINE_FEED)
                writer.append("Content-Disposition: form-data; name=\"upload_preset\"").append(LINE_FEED)
                writer.append("Content-Type: text/plain; charset=UTF-8").append(LINE_FEED)
                writer.append(LINE_FEED)
                writer.append(UPLOAD_PRESET).append(LINE_FEED)
                writer.flush()

                // Add file parameter
                writer.append("--").append(boundary).append(LINE_FEED)
                writer.append("Content-Disposition: form-data; name=\"file\"; filename=\"$filename\"").append(LINE_FEED)
                writer.append("Content-Type: $mimeType").append(LINE_FEED)
                writer.append(LINE_FEED)
                writer.flush()

                // Stream bytes with progress reporting
                val totalBytes = bytes.size
                val chunkSize = 8192
                var offset = 0

                while (offset < totalBytes) {
                    val count = min(chunkSize, totalBytes - offset)
                    outputStream.write(bytes, offset, count)
                    outputStream.flush()
                    offset += count
                    val progress = ((offset.toDouble() / totalBytes) * 100).toInt().coerceIn(0, 99)
                    onProgress(progress)
                }

                writer.append(LINE_FEED).flush()
                writer.append("--").append(boundary).append("--").append(LINE_FEED)
                writer.close()

                val responseCode = conn.responseCode
                Log.d("CloudinaryStorage", "Cloudinary response code: $responseCode")

                if (responseCode == HttpURLConnection.HTTP_OK) {
                    val reader = BufferedReader(InputStreamReader(conn.inputStream))
                    val response = StringBuilder()
                    var line: String?
                    while (reader.readLine().also { line = it } != null) {
                        response.append(line)
                    }
                    reader.close()

                    val json = JSONObject(response.toString())
                    val secureUrl = json.optString("secure_url", "")
                    if (secureUrl.isNotBlank()) {
                        Log.d("CloudinaryStorage", "Cloudinary upload success. secure_url: $secureUrl")
                        onProgress(100)
                        onSuccess(secureUrl)
                    } else {
                        val fallbackUrl = json.optString("url", "")
                        if (fallbackUrl.isNotBlank()) {
                            onProgress(100)
                            onSuccess(fallbackUrl)
                        } else {
                            onError("Cloudinary response missing secure_url")
                        }
                    }
                } else {
                    val errorStream = conn.errorStream
                    val errorMsg = if (errorStream != null) {
                        BufferedReader(InputStreamReader(errorStream)).use { it.readText() }
                    } else {
                        "HTTP $responseCode"
                    }
                    Log.e("CloudinaryStorage", "Cloudinary upload failed: $errorMsg")
                    onError("Cloudinary upload failed: $errorMsg")
                }
            } catch (e: Exception) {
                Log.e("CloudinaryStorage", "Cloudinary exception: ${e.message}", e)
                onError("Upload Exception: ${e.message}")
            }
        }.start()
    }
}
