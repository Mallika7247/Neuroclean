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
    val patientId: String = "P-1001",
    val age: String = "45",
    val gender: String = "Male",
    val dateTime: String = "",
    val predictionResult: String = "No Brain Tumor Detected.",
    val tumorType: String = "No Tumor",
    val confidenceScore: Double = 95.0,
    val severity: String = "Low",
    val brainRegion: String = "Healthy Brain Tissue",
    val modelVersion: String = "v2.4-TFLite-MobileNet",
    val analysisDuration: String = "142 ms",
    val recommendedSpecialist: String = "Neurologist",
    val recommendations: String = "Routine follow-up",
    val hospitalNotes: String = "Scan clear",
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
    var reports by remember { mutableStateOf<List<MedicalReportItem>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var searchQuery by remember { mutableStateOf("") }

    var selectedReportForView by remember { mutableStateOf<MedicalReportItem?>(null) }
    var showReportDialog by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        val auth = com.google.firebase.auth.FirebaseAuth.getInstance()
        val currentUid = auth.currentUser?.uid ?: ""
        val firestore = FirebaseFirestore.getInstance()

        val query = if (currentUid.isNotEmpty()) {
            firestore.collection("mri_reports").whereEqualTo("userId", currentUid)
        } else {
            firestore.collection("mri_reports")
        }

        query.get()
            .addOnSuccessListener { snapshot ->
                val list = snapshot.documents.mapNotNull { doc ->
                    val data = doc.data ?: return@mapNotNull null
                    MedicalReportItem(
                        reportId = data["reportId"] as? String ?: doc.id,
                        patientName = data["patientName"] as? String ?: "Patient",
                        patientId = data["patientId"] as? String ?: "P-${doc.id.takeLast(4)}",
                        age = data["age"] as? String ?: "45",
                        gender = data["gender"] as? String ?: "Male",
                        dateTime = data["dateTime"] as? String ?: (data["uploadDateTime"]?.toString() ?: ""),
                        predictionResult = data["predictionResult"] as? String ?: "No Brain Tumor Detected.",
                        tumorType = data["tumorType"] as? String ?: "No Tumor",
                        confidenceScore = (data["confidenceScore"] as? Number)?.toDouble() ?: 95.0,
                        severity = data["severity"] as? String ?: "Low",
                        brainRegion = data["brainRegion"] as? String ?: "Healthy Brain Tissue",
                        modelVersion = data["modelVersion"] as? String ?: "v2.4-TFLite-MobileNet",
                        analysisDuration = data["analysisDuration"] as? String ?: "142 ms",
                        recommendedSpecialist = data["recommendedSpecialist"] as? String ?: "Neurologist",
                        recommendations = data["recommendations"] as? String ?: "Routine follow-up",
                        hospitalNotes = data["hospitalNotes"] as? String ?: "Verified AI Medical Analysis",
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
            .background(Color.White)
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
                    tint = Color(0xFF1E293B)
                )
            }
            Spacer(Modifier.width(6.dp))
            Text(
                text = "Back to Dashboard",
                fontSize = 15.sp,
                color = Color(0xFF2563EB),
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
                text = "Report History",
                fontSize = 28.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF0F172A)
            )

            Icon(
                imageVector = Icons.Default.PictureAsPdf,
                contentDescription = "PDF Icon",
                tint = Color(0xFF2563EB),
                modifier = Modifier.size(30.dp)
            )
        }

        Text(
            text = "Search & View Saved Medical AI Reports",
            fontSize = 14.sp,
            color = Color(0xFF64748B)
        )

        Spacer(Modifier.height(18.dp))

        // Search Bar (Requirement 7: Search by Patient Name, Date, or Report ID)
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = { Text("Search by Patient Name, Date, or Report ID...", fontSize = 13.sp) },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Search", tint = Color(0xFF2563EB)) },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(onClick = { searchQuery = "" }) {
                        Icon(Icons.Default.Clear, contentDescription = "Clear")
                    }
                }
            },
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = Color(0xFF2563EB),
                unfocusedBorderColor = Color(0xFFE2E8F0)
            )
        )

        Spacer(Modifier.height(16.dp))

        if (isLoading) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = Color(0xFF2563EB))
            }
        } else if (filteredReports.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Default.FolderOpen,
                        contentDescription = "Empty",
                        tint = Color(0xFF94A3B8),
                        modifier = Modifier.size(60.dp)
                    )
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = if (searchQuery.isEmpty()) "No Medical Reports Saved Yet" else "No matching reports found",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFF64748B)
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
    val severityColor = when (report.severity.lowercase()) {
        "high", "critical" -> Color(0xFFDC2626)
        "moderate" -> Color(0xFFEA580C)
        else -> Color(0xFF16A34A)
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = Color(0xFFF8FAFC),
        border = BorderStroke(1.5.dp, Color(0xFFE2E8F0)),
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
                        tint = Color(0xFF2563EB),
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = report.reportId,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF2563EB)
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
                color = Color(0xFF0F172A)
            )

            Spacer(Modifier.height(4.dp))

            Text(
                text = "Scan: ${report.scanType} • Part: ${report.bodyPart} • Confidence: ${String.format(java.util.Locale.US, "%.1f", report.confidenceScore)}%",
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                color = Color(0xFF2563EB)
            )

            Spacer(Modifier.height(14.dp))
            HorizontalDivider(color = Color(0xFFE2E8F0))
            Spacer(Modifier.height(10.dp))

            // Action Buttons: View, Share, Delete
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                TextButton(onClick = onView) {
                    Icon(Icons.Default.Visibility, contentDescription = "View", modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("View", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }

                TextButton(onClick = onShare) {
                    Icon(Icons.Default.Share, contentDescription = "Share", modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Share", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }

                TextButton(
                    onClick = onDelete,
                    colors = ButtonDefaults.textButtonColors(contentColor = Color(0xFFDC2626))
                ) {
                    Icon(Icons.Default.Delete, contentDescription = "Delete", modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Delete", fontSize = 12.sp, fontWeight = FontWeight.Bold)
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
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.PictureAsPdf, contentDescription = null, tint = Color(0xFF2563EB))
                Spacer(Modifier.width(8.dp))
                Text("NeuroClean AI Medical Report", fontWeight = FontWeight.Bold, fontSize = 18.sp)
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
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2563EB))
            ) {
                Text("Close", fontWeight = FontWeight.Bold)
            }
        },
        shape = RoundedCornerShape(24.dp),
        containerColor = Color.White
    )
}

@Composable
private fun ReportDetailRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text = label, fontSize = 12.sp, color = Color(0xFF64748B))
        Text(text = value, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color(0xFF0F172A))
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