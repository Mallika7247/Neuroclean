package com.example.neuroclean.screens

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.animation.*
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.firebase.firestore.FirebaseFirestore
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class MedicalReportItem(
    val reportId: String = "",
    val patientName: String = "Patient",
    val patientId: String = "",
    val age: String = "Not specified",
    val gender: String = "Not specified",
    val dateTime: String = "",
    val predictionResult: String = "Pending Review",
    val tumorType: String = "Unspecified",
    val confidenceScore: Double = 0.0,
    val severity: String = "Informational",
    val brainRegion: String = "Anatomical Region",
    val modelVersion: String = "NeuroClean TFLite",
    val analysisDuration: String = "N/A",
    val recommendedSpecialist: String = "Medical Specialist",
    val recommendations: String = "Consult a qualified healthcare professional",
    val hospitalNotes: String = "AI-Assisted Screening Report",
    val mriImageUrl: String = "",
    val pdfUrl: String = "",
    val isReviewed: Boolean = false,
    val diagnosis: String = "",
    val doctorNotes: String = "",
    val followUpRequired: Boolean = false,
    val reviewDate: String = "",
    val doctorName: String = "",
    val scanType: String = "MRI",
    val bodyPart: String = "Brain"
)

@Composable
fun HistoryScreen(
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val appColors = com.example.neuroclean.ui.theme.LocalAppColors.current
    val strings = com.example.neuroclean.i18n.LocalAppStrings.current
    var reports by remember { mutableStateOf<List<MedicalReportItem>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var searchQuery by remember { mutableStateOf("") }

    var selectedReportForView by remember { mutableStateOf<MedicalReportItem?>(null) }
    var showReportDialog by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        val auth = com.google.firebase.auth.FirebaseAuth.getInstance()
        val currentUid = auth.currentUser?.uid.orEmpty()
        if (currentUid.isEmpty()) {
            reports = emptyList()
            isLoading = false
            return@LaunchedEffect
        }
        val firestore = FirebaseFirestore.getInstance()
        val query = firestore.collection("mri_reports").whereEqualTo("userId", currentUid)

        query.get()
            .addOnSuccessListener { snapshot ->
                val list = snapshot.documents.mapNotNull { doc ->
                    val data = doc.data ?: return@mapNotNull null
                    MedicalReportItem(
                        reportId = data["reportId"] as? String ?: doc.id,
                        patientName = data["patientName"] as? String ?: "Patient",
                        patientId = data["patientId"] as? String ?: doc.id.takeLast(8),
                        age = data["age"] as? String ?: "Not specified",
                        gender = data["gender"] as? String ?: "Not specified",
                        dateTime = data["dateTime"] as? String ?: (data["uploadDateTime"]?.toString() ?: ""),
                        predictionResult = data["predictionResult"] as? String ?: "Unavailable",
                        tumorType = data["tumorType"] as? String ?: "Unspecified",
                        confidenceScore = (data["confidenceScore"] as? Number)?.toDouble() ?: 0.0,
                        severity = data["severity"] as? String ?: "Informational",
                        brainRegion = data["brainRegion"] as? String ?: "Anatomical Region",
                        modelVersion = data["modelVersion"] as? String ?: "NeuroClean TFLite",
                        analysisDuration = data["analysisDuration"] as? String ?: "N/A",
                        recommendedSpecialist = data["recommendedSpecialist"] as? String ?: "Medical Specialist",
                        recommendations = data["recommendations"] as? String ?: "Consult a qualified healthcare professional",
                        hospitalNotes = data["hospitalNotes"] as? String ?: "AI-Assisted Screening Report",
                        mriImageUrl = data["mriImageUrl"] as? String ?: "",
                        pdfUrl = data["pdfUrl"] as? String ?: "",
                        scanType = data["scanType"] as? String ?: "MRI",
                        bodyPart = data["bodyPart"] as? String ?: "Brain"
                    )
                }
                reports = list
                isLoading = false
            }
            .addOnFailureListener {
                isLoading = false
            }
    }

    // Filter reports by Patient Name, Date, or Report ID (Requirement 7)
    val filteredReports = remember(searchQuery, reports) {
        if (searchQuery.isBlank()) {
            reports
        } else {
            val query = searchQuery.trim().lowercase()
            reports.filter { item ->
                item.patientName.lowercase().contains(query) ||
                item.dateTime.lowercase().contains(query) ||
                item.reportId.lowercase().contains(query)
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(appColors.background)
            .padding(20.dp)
    ) {
        Spacer(Modifier.height(10.dp))

        // Top Header Navigation
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back",
                    tint = appColors.textPrimary
                )
            }
            Spacer(Modifier.width(6.dp))
            Text(
                text = strings.backToDashboard,
                fontSize = 15.sp,
                color = appColors.primary,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.clickable { onBack() }
            )
        }

        Spacer(Modifier.height(14.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = strings.reportHistoryTitle,
                fontSize = 28.sp,
                fontWeight = FontWeight.Bold,
                color = appColors.textPrimary
            )

            Icon(
                imageVector = Icons.Default.PictureAsPdf,
                contentDescription = "PDF Icon",
                tint = appColors.primary,
                modifier = Modifier.size(30.dp)
            )
        }

        Text(
            text = strings.reportHistorySubtitle,
            fontSize = 14.sp,
            color = appColors.textSecondary
        )

        Spacer(Modifier.height(18.dp))

        // Search Bar (Requirement 7: Search by Patient Name, Date, or Report ID)
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = { Text(strings.searchReportsHint, fontSize = 13.sp, color = appColors.textMuted) },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Search", tint = appColors.primary) },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(onClick = { searchQuery = "" }) {
                        Icon(Icons.Default.Clear, contentDescription = "Clear", tint = appColors.textSecondary)
                    }
                }
            },
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = appColors.inputBackground,
                unfocusedContainerColor = appColors.inputBackground,
                focusedTextColor = appColors.textPrimary,
                unfocusedTextColor = appColors.textPrimary,
                focusedBorderColor = appColors.primary,
                unfocusedBorderColor = appColors.inputBorder
            )
        )

        Spacer(Modifier.height(16.dp))

        if (isLoading) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = appColors.primary)
            }
        } else if (filteredReports.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Default.FolderOpen,
                        contentDescription = "Empty",
                        tint = appColors.textMuted,
                        modifier = Modifier.size(60.dp)
                    )
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = if (searchQuery.isEmpty()) strings.noReportsYet else "No matching reports found",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = appColors.textSecondary
                    )
                }
            }
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(filteredReports, key = { it.reportId }) { report ->
                    MedicalReportCard(
                        report = report,
                        onView = {
                            selectedReportForView = report
                            showReportDialog = true
                        },
                        onShare = {
                            shareReportText(context, report)
                        },
                        onDelete = {
                            deleteReportFromFirestore(report.reportId) {
                                reports = reports.filter { it.reportId != report.reportId }
                                Toast.makeText(context, "Report Deleted", Toast.LENGTH_SHORT).show()
                            }
                        }
                    )
                }
            }
        }
    }

    // View Report Dialog
    if (showReportDialog && selectedReportForView != null) {
        ViewMedicalReportDialog(
            report = selectedReportForView!!,
            onDismiss = { showReportDialog = false }
        )
    }
}

@Composable
fun MedicalReportCard(
    report: MedicalReportItem,
    onView: () -> Unit,
    onShare: () -> Unit,
    onDelete: () -> Unit
) {
    val appColors = com.example.neuroclean.ui.theme.LocalAppColors.current
    val strings = com.example.neuroclean.i18n.LocalAppStrings.current
    val severityColor = when (report.severity.lowercase()) {
        "high", "critical" -> Color(0xFFDC2626)
        "moderate" -> Color(0xFFEA580C)
        else -> Color(0xFF16A34A)
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = appColors.cardBackground,
        border = BorderStroke(1.5.dp, appColors.cardBorder),
        shadowElevation = 2.dp
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Description,
                        contentDescription = null,
                        tint = appColors.primary,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = report.reportId,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = appColors.primary
                    )
                }

                Surface(
                    color = severityColor.copy(alpha = 0.15f),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text(
                        text = report.predictionResult,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = severityColor,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            Spacer(Modifier.height(10.dp))

            Text(
                text = "Patient: ${report.patientName}",
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                color = appColors.textPrimary
            )

            Spacer(Modifier.height(4.dp))

            Text(
                text = "Scan: ${report.scanType} • Part: ${report.bodyPart} • Confidence: ${String.format(java.util.Locale.US, "%.1f", report.confidenceScore)}%",
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                color = appColors.primary
            )

            Spacer(Modifier.height(14.dp))
            HorizontalDivider(color = appColors.cardBorder)
            Spacer(Modifier.height(10.dp))

            // Action Buttons: View, Share, Delete
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                TextButton(onClick = onView) {
                    Icon(Icons.Default.Visibility, contentDescription = strings.viewLabel, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(strings.viewLabel, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }

                TextButton(onClick = onShare) {
                    Icon(Icons.Default.Share, contentDescription = strings.shareLabel, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(strings.shareLabel, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }

                TextButton(
                    onClick = onDelete,
                    colors = ButtonDefaults.textButtonColors(contentColor = Color(0xFFDC2626))
                ) {
                    Icon(Icons.Default.Delete, contentDescription = strings.deleteLabel, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(strings.deleteLabel, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
fun ViewMedicalReportDialog(
    report: MedicalReportItem,
    onDismiss: () -> Unit
) {
    val appColors = com.example.neuroclean.ui.theme.LocalAppColors.current
    val strings = com.example.neuroclean.i18n.LocalAppStrings.current
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.PictureAsPdf, contentDescription = null, tint = appColors.primary)
                Spacer(Modifier.width(8.dp))
                Text("NeuroClean AI Medical Report", fontWeight = FontWeight.Bold, fontSize = 18.sp, color = appColors.textPrimary)
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth()
            ) {
                ReportDetailRow("Report ID", report.reportId)
                ReportDetailRow("Patient Name", report.patientName)
                ReportDetailRow("Patient ID", report.patientId)
                ReportDetailRow("Age / Gender", "${report.age} / ${report.gender}")
                ReportDetailRow("Prediction Result", report.predictionResult)
                ReportDetailRow("Tumor Type", report.tumorType)
                ReportDetailRow("Confidence Score", "${"%.1f".format(report.confidenceScore)}%")
                ReportDetailRow("Severity", report.severity)
                ReportDetailRow("Affected Region", report.brainRegion)
                ReportDetailRow("AI Model Version", report.modelVersion)
                ReportDetailRow("Analysis Duration", report.analysisDuration)
                ReportDetailRow("Recommended Specialist", report.recommendedSpecialist)
                ReportDetailRow("Recommendations", report.recommendations)
                ReportDetailRow("Hospital Notes", report.hospitalNotes)
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = appColors.primary)
            ) {
                Text(strings.closeLabel, fontWeight = FontWeight.Bold)
            }
        },
        shape = RoundedCornerShape(24.dp),
        containerColor = appColors.dialogBackground
    )
}

@Composable
private fun ReportDetailRow(label: String, value: String) {
    val appColors = com.example.neuroclean.ui.theme.LocalAppColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text = label, fontSize = 12.sp, color = appColors.textSecondary)
        Text(text = value, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = appColors.textPrimary)
    }
}

private fun shareReportText(context: Context, report: MedicalReportItem) {
    val text = """
        ---------------------------------------
        NeuroClean AI Medical Report
        ---------------------------------------
        Report ID: ${report.reportId}
        Patient Name: ${report.patientName}
        Patient ID: ${report.patientId}
        Age: ${report.age}
        Gender: ${report.gender}
        Prediction Result: ${report.predictionResult}
        Tumor Type: ${report.tumorType}
        Confidence Score: ${"%.1f".format(report.confidenceScore)}%
        Severity: ${report.severity}
        Affected Brain Region: ${report.brainRegion}
        AI Model Version: ${report.modelVersion}
        Analysis Duration: ${report.analysisDuration}
        Recommended Specialist: ${report.recommendedSpecialist}
        Recommendations: ${report.recommendations}
        Hospital Notes: ${report.hospitalNotes}
        ---------------------------------------
    """.trimIndent()

    val intent = Intent().apply {
        action = Intent.ACTION_SEND
        putExtra(Intent.EXTRA_TEXT, text)
        type = "text/plain"
    }
    context.startActivity(Intent.createChooser(intent, "Share Medical Report"))
}

private fun deleteReportFromFirestore(reportId: String, onSuccess: () -> Unit) {
    val db = FirebaseFirestore.getInstance()
    db.collection("mri_reports").document(reportId)
        .delete()
        .addOnSuccessListener { onSuccess() }
}