package com.example.neuroclean.repository

import android.content.Context
import android.graphics.Bitmap
import android.util.Log
import com.example.neuroclean.model.NotificationModel
import com.example.neuroclean.screens.MedicalReportItem
import com.google.firebase.Timestamp
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream

data class LocalScanStats(
    val totalScans: Int = 0,
    val completedScans: Int = 0,
    val failedScans: Int = 0,
    val totalReports: Int = 0,
    val gliomaCount: Int = 0,
    val meningiomaCount: Int = 0,
    val pituitaryCount: Int = 0,
    val noTumorCount: Int = 0
)

data class FeedbackEntry(
    val id: String,
    val userId: String,
    val category: String,
    val rating: Int,
    val message: String,
    val dateTime: String
)

object LocalScanStore {
    private const val TAG = "LocalScanStore"
    private const val ROOT_DIR = "neuroclean_local"

    private fun safeUid(uid: String): String {
        val cleaned = uid.replace(Regex("[^a-zA-Z0-9._-]"), "_")
        return cleaned.ifBlank { "anonymous" }
    }

    private fun userDir(context: Context, uid: String): File {
        val dir = File(context.filesDir, "$ROOT_DIR/${safeUid(uid)}")
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    private fun scanAssetDir(context: Context, uid: String, reportId: String): File {
        val safeReport = reportId.replace(Regex("[^a-zA-Z0-9._-]"), "_").ifBlank { "scan_${System.currentTimeMillis()}" }
        val dir = File(userDir(context, uid), "scans/$safeReport")
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    private fun savePng(file: File, bitmap: Bitmap?): String {
        if (bitmap == null || bitmap.isRecycled) return ""
        return try {
            FileOutputStream(file).use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
            }
            file.absolutePath
        } catch (e: Exception) {
            Log.e(TAG, "Failed saving bitmap ${file.name}: ${e.message}")
            ""
        }
    }

    private fun writeAtomic(file: File, content: String) {
        val tmp = File(file.parentFile, "${file.name}.tmp")
        tmp.writeText(content, Charsets.UTF_8)
        if (!tmp.renameTo(file)) {
            file.writeText(content, Charsets.UTF_8)
            tmp.delete()
        }
    }

    @Synchronized
    fun saveScan(
        context: Context,
        userId: String,
        item: MedicalReportItem,
        originalBitmap: Bitmap? = null,
        denoisedBitmap: Bitmap? = null,
        highlightedBitmap: Bitmap? = null,
        pdfFile: File? = null
    ): MedicalReportItem {
        val assetDir = scanAssetDir(context, userId, item.reportId)
        val origPath = if (originalBitmap != null) savePng(File(assetDir, "original.png"), originalBitmap) else item.originalPath
        val denPath = if (denoisedBitmap != null) savePng(File(assetDir, "denoised.png"), denoisedBitmap) else item.denoisedPath
        val hiPath = if (highlightedBitmap != null) savePng(File(assetDir, "highlighted.png"), highlightedBitmap) else ""
        val persistedPdfPath = pdfFile?.takeIf { it.exists() }?.let { src ->
            val target = File(assetDir, "report.pdf")
            try {
                if (src.absolutePath != target.absolutePath) {
                    src.copyTo(target, overwrite = true)
                }
                target.absolutePath
            } catch (e: Exception) {
                src.absolutePath
            }
        } ?: item.pdfPath

        val persisted = item.copy(
            originalPath = origPath,
            denoisedPath = denPath,
            mriImageUrl = denPath.ifBlank { origPath.ifBlank { item.mriImageUrl } },
            pdfPath = persistedPdfPath
        )

        val scansFile = File(userDir(context, userId), "scans.json")
        val existing = readScanJson(scansFile).filter { it.reportId != persisted.reportId }.toMutableList()
        existing.add(0, persisted)
        writeScanJson(scansFile, existing)
        return persisted
    }

    @Synchronized
    fun getScansForUser(context: Context, userId: String): List<MedicalReportItem> {
        if (userId.isBlank()) return emptyList()
        val scansFile = File(userDir(context, userId), "scans.json")
        return readScanJson(scansFile).sortedByDescending { it.dateTime }
    }

    @Synchronized
    fun deleteScan(context: Context, userId: String, reportId: String) {
        if (userId.isBlank() || reportId.isBlank()) return
        val scansFile = File(userDir(context, userId), "scans.json")
        val remaining = readScanJson(scansFile).filter { it.reportId != reportId }
        writeScanJson(scansFile, remaining)
        val safeReport = reportId.replace(Regex("[^a-zA-Z0-9._-]"), "_")
        File(userDir(context, userId), "scans/$safeReport").deleteRecursively()
    }

    fun mergeReports(remote: List<MedicalReportItem>, local: List<MedicalReportItem>): List<MedicalReportItem> {
        val byId = LinkedHashMap<String, MedicalReportItem>()
        for (l in local) {
            byId[l.reportId] = l
        }
        for (r in remote) {
            val existing = byId[r.reportId]
            if (existing == null) {
                byId[r.reportId] = r
            } else {
                // Keep richer local file paths + PSNR/SSIM while preserving remote review state
                byId[r.reportId] = r.copy(
                    originalPath = existing.originalPath.ifBlank { r.originalPath },
                    denoisedPath = existing.denoisedPath.ifBlank { r.denoisedPath },
                    pdfPath = existing.pdfPath.ifBlank { r.pdfPath },
                    psnr = r.psnr ?: existing.psnr,
                    ssim = r.ssim ?: existing.ssim,
                    noiseLevel = r.noiseLevel ?: existing.noiseLevel,
                    inputNoiseSigma = r.inputNoiseSigma ?: existing.inputNoiseSigma,
                    outputNoiseSigma = r.outputNoiseSigma ?: existing.outputNoiseSigma,
                    noiseReductionPercent = r.noiseReductionPercent ?: existing.noiseReductionPercent,
                    edgePreservationRatio = r.edgePreservationRatio ?: existing.edgePreservationRatio,
                    denoisingStatus = if (existing.denoisedPath.isNotBlank()) existing.denoisingStatus else r.denoisingStatus,
                    processingStatus = existing.processingStatus.ifBlank { r.processingStatus }
                )
            }
        }
        return byId.values.sortedByDescending { it.dateTime }
    }

    fun computeStats(scans: List<MedicalReportItem>): LocalScanStats {
        val completed = scans.filter { !it.processingStatus.equals("FAILED", ignoreCase = true) }
        val failed = scans.count { it.processingStatus.equals("FAILED", ignoreCase = true) }
        val reportsCount = completed.count { it.reportId.isNotBlank() }
        var glioma = 0
        var meningioma = 0
        var pituitary = 0
        var noTumor = 0
        for (s in completed) {
            if (!s.bodyPart.equals("Brain", ignoreCase = true)) continue
            val label = "${s.tumorType} ${s.predictionResult}".lowercase()
            when {
                label.contains("glioma") -> glioma++
                label.contains("meningioma") -> meningioma++
                label.contains("pituitary") -> pituitary++
                label.contains("no tumor") || label.contains("no brain tumor") || label.contains("normal") -> noTumor++
            }
        }
        return LocalScanStats(
            totalScans = scans.size,
            completedScans = completed.size,
            failedScans = failed,
            totalReports = reportsCount,
            gliomaCount = glioma,
            meningiomaCount = meningioma,
            pituitaryCount = pituitary,
            noTumorCount = noTumor
        )
    }

    private fun readScanJson(file: File): List<MedicalReportItem> {
        if (!file.exists()) return emptyList()
        return try {
            val arr = JSONArray(file.readText(Charsets.UTF_8))
            val out = mutableListOf<MedicalReportItem>()
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                out.add(
                    MedicalReportItem(
                        reportId = o.optString("reportId"),
                        patientName = o.optString("patientName", "Patient"),
                        patientId = o.optString("patientId"),
                        age = o.optString("age", "Not specified"),
                        gender = o.optString("gender", "Not specified"),
                        dateTime = o.optString("dateTime"),
                        predictionResult = o.optString("predictionResult", "Analysis Complete"),
                        tumorType = o.optString("tumorType", "Unspecified"),
                        confidenceScore = o.optDouble("confidenceScore", 0.0),
                        severity = o.optString("severity", "Informational"),
                        brainRegion = o.optString("brainRegion", "Anatomical Region"),
                        modelVersion = o.optString("modelVersion", "NeuroClean TFLite"),
                        analysisDuration = o.optString("analysisDuration", "N/A"),
                        recommendedSpecialist = o.optString("recommendedSpecialist", "Medical Specialist"),
                        recommendations = o.optString("recommendations", "Consult a qualified healthcare professional"),
                        hospitalNotes = o.optString("hospitalNotes", "AI-Assisted Screening Report"),
                        mriImageUrl = o.optString("mriImageUrl"),
                        pdfUrl = o.optString("pdfUrl"),
                        isReviewed = o.optBoolean("isReviewed", false),
                        diagnosis = o.optString("diagnosis"),
                        doctorNotes = o.optString("doctorNotes"),
                        followUpRequired = o.optBoolean("followUpRequired", false),
                        reviewDate = o.optString("reviewDate"),
                        doctorName = o.optString("doctorName"),
                        scanType = o.optString("scanType", "MRI"),
                        bodyPart = o.optString("bodyPart", "Brain"),
                        psnr = if (o.has("psnr") && !o.isNull("psnr")) o.getDouble("psnr") else null,
                        ssim = if (o.has("ssim") && !o.isNull("ssim")) o.getDouble("ssim") else null,
                        noiseLevel = o.optString("noiseLevel").takeIf { it.isNotBlank() && it != "null" },
                        inputNoiseSigma = if (o.has("inputNoiseSigma") && !o.isNull("inputNoiseSigma")) o.getDouble("inputNoiseSigma") else null,
                        outputNoiseSigma = if (o.has("outputNoiseSigma") && !o.isNull("outputNoiseSigma")) o.getDouble("outputNoiseSigma") else null,
                        noiseReductionPercent = if (o.has("noiseReductionPercent") && !o.isNull("noiseReductionPercent")) o.getDouble("noiseReductionPercent") else null,
                        edgePreservationRatio = if (o.has("edgePreservationRatio") && !o.isNull("edgePreservationRatio")) o.getDouble("edgePreservationRatio") else null,
                        denoisingStatus = o.optString("denoisingStatus", "COMPLETED"),
                        processingStatus = o.optString("processingStatus", "COMPLETED"),
                        errorMessage = o.optString("errorMessage").takeIf { it.isNotBlank() },
                        originalPath = o.optString("originalPath"),
                        denoisedPath = o.optString("denoisedPath"),
                        pdfPath = o.optString("pdfPath")
                    )
                )
            }
            out
        } catch (e: Exception) {
            Log.e(TAG, "Error reading scans.json: ${e.message}")
            emptyList()
        }
    }

    private fun writeScanJson(file: File, items: List<MedicalReportItem>) {
        val arr = JSONArray()
        for (item in items) {
            val o = JSONObject().apply {
                put("reportId", item.reportId)
                put("patientName", item.patientName)
                put("patientId", item.patientId)
                put("age", item.age)
                put("gender", item.gender)
                put("dateTime", item.dateTime)
                put("predictionResult", item.predictionResult)
                put("tumorType", item.tumorType)
                put("confidenceScore", item.confidenceScore)
                put("severity", item.severity)
                put("brainRegion", item.brainRegion)
                put("modelVersion", item.modelVersion)
                put("analysisDuration", item.analysisDuration)
                put("recommendedSpecialist", item.recommendedSpecialist)
                put("recommendations", item.recommendations)
                put("hospitalNotes", item.hospitalNotes)
                put("mriImageUrl", item.mriImageUrl)
                put("pdfUrl", item.pdfUrl)
                put("isReviewed", item.isReviewed)
                put("diagnosis", item.diagnosis)
                put("doctorNotes", item.doctorNotes)
                put("followUpRequired", item.followUpRequired)
                put("reviewDate", item.reviewDate)
                put("doctorName", item.doctorName)
                put("scanType", item.scanType)
                put("bodyPart", item.bodyPart)
                if (item.psnr != null) put("psnr", item.psnr)
                if (item.ssim != null) put("ssim", item.ssim)
                if (!item.noiseLevel.isNullOrBlank()) put("noiseLevel", item.noiseLevel)
                if (item.inputNoiseSigma != null) put("inputNoiseSigma", item.inputNoiseSigma)
                if (item.outputNoiseSigma != null) put("outputNoiseSigma", item.outputNoiseSigma)
                if (item.noiseReductionPercent != null) put("noiseReductionPercent", item.noiseReductionPercent)
                if (item.edgePreservationRatio != null) put("edgePreservationRatio", item.edgePreservationRatio)
                put("denoisingStatus", item.denoisingStatus)
                put("processingStatus", item.processingStatus)
                put("errorMessage", item.errorMessage ?: "")
                put("originalPath", item.originalPath)
                put("denoisedPath", item.denoisedPath)
                put("pdfPath", item.pdfPath)
            }
            arr.put(o)
        }
        writeAtomic(file, arr.toString(2))
    }

    @Synchronized
    fun saveFeedback(context: Context, entry: FeedbackEntry) {
        val file = File(userDir(context, entry.userId), "feedback.json")
        val list = getFeedbackForUser(context, entry.userId).filter { it.id != entry.id }.toMutableList()
        list.add(0, entry)
        val arr = JSONArray()
        for (f in list) {
            arr.put(JSONObject().apply {
                put("id", f.id)
                put("userId", f.userId)
                put("category", f.category)
                put("rating", f.rating)
                put("message", f.message)
                put("dateTime", f.dateTime)
            })
        }
        writeAtomic(file, arr.toString(2))
    }

    @Synchronized
    fun getFeedbackForUser(context: Context, userId: String): List<FeedbackEntry> {
        if (userId.isBlank()) return emptyList()
        val file = File(userDir(context, userId), "feedback.json")
        if (!file.exists()) return emptyList()
        return try {
            val arr = JSONArray(file.readText(Charsets.UTF_8))
            val out = mutableListOf<FeedbackEntry>()
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                out.add(
                    FeedbackEntry(
                        id = o.optString("id"),
                        userId = o.optString("userId"),
                        category = o.optString("category", "General"),
                        rating = o.optInt("rating", 5),
                        message = o.optString("message"),
                        dateTime = o.optString("dateTime")
                    )
                )
            }
            out
        } catch (e: Exception) {
            emptyList()
        }
    }

    @Synchronized
    fun saveNotification(context: Context?, userId: String, model: NotificationModel) {
        if (context == null || userId.isBlank()) return
        val file = File(userDir(context, userId), "notifications.json")
        val existing = getNotificationsForUser(context, userId).filter { it.id != model.id }.toMutableList()
        existing.add(0, model)
        val arr = JSONArray()
        for (n in existing.take(100)) {
            arr.put(JSONObject().apply {
                put("id", n.id)
                put("userId", n.userId)
                put("senderId", n.senderId)
                put("title", n.title)
                put("message", n.message)
                put("type", n.type)
                put("isRead", n.isRead)
                put("seconds", n.timestamp.seconds)
            })
        }
        writeAtomic(file, arr.toString(2))
    }

    @Synchronized
    fun getNotificationsForUser(context: Context, userId: String): List<NotificationModel> {
        if (userId.isBlank()) return emptyList()
        val file = File(userDir(context, userId), "notifications.json")
        if (!file.exists()) return emptyList()
        return try {
            val arr = JSONArray(file.readText(Charsets.UTF_8))
            val out = mutableListOf<NotificationModel>()
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                val sec = o.optLong("seconds", System.currentTimeMillis() / 1000L)
                out.add(
                    NotificationModel(
                        id = o.optString("id"),
                        userId = o.optString("userId"),
                        senderId = o.optString("senderId"),
                        title = o.optString("title"),
                        message = o.optString("message"),
                        type = o.optString("type", "GENERAL"),
                        timestamp = Timestamp(sec, 0),
                        isRead = o.optBoolean("isRead", false)
                    )
                )
            }
            out.sortedByDescending { it.timestamp.seconds }
        } catch (e: Exception) {
            emptyList()
        }
    }

    @Synchronized
    fun markNotificationRead(context: Context, userId: String, notifId: String) {
        val file = File(userDir(context, userId), "notifications.json")
        val list = getNotificationsForUser(context, userId).map {
            if (it.id == notifId) it.copy(isRead = true) else it
        }
        val arr = JSONArray()
        for (n in list) {
            arr.put(JSONObject().apply {
                put("id", n.id)
                put("userId", n.userId)
                put("senderId", n.senderId)
                put("title", n.title)
                put("message", n.message)
                put("type", n.type)
                put("isRead", n.isRead)
                put("seconds", n.timestamp.seconds)
            })
        }
        writeAtomic(file, arr.toString(2))
    }
}
