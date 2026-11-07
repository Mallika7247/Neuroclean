package com.example.neuroclean.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Compare
import androidx.compose.material.icons.filled.TrendingDown
import androidx.compose.material.icons.filled.TrendingFlat
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

data class ScanComparisonData(
    val reportId: String,
    val scanType: String,
    val bodyPart: String,
    val diseaseName: String,
    val confidence: Double,
    val severity: String,
    val date: String,
    val imageUrl: String
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScanComparisonScreen(
    currentPrediction: String,
    currentConfidence: Float,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    var previousScans by remember { mutableStateOf<List<ScanComparisonData>>(emptyList()) }
    var selectedPreviousScan by remember { mutableStateOf<ScanComparisonData?>(null) }
    var isLoading by remember { mutableStateOf(true) }

    LaunchedEffect(Unit) {
        val auth = FirebaseAuth.getInstance()
        val userId = auth.currentUser?.uid ?: ""
        val firestore = FirebaseFirestore.getInstance()

        firestore.collection("mri_reports")
            .whereEqualTo("userId", userId)
            .get()
            .addOnSuccessListener { snapshot ->
                val list = snapshot.documents.mapNotNull { doc ->
                    val data = doc.data ?: return@mapNotNull null
                    ScanComparisonData(
                        reportId = doc.id,
                        scanType = data["scanType"] as? String ?: "MRI",
                        bodyPart = data["bodyPart"] as? String ?: "Brain",
                        diseaseName = data["predictionResult"] as? String ?: (data["diseaseName"] as? String ?: "Healthy"),
                        confidence = (data["confidenceScore"] as? Number)?.toDouble() ?: 95.0,
                        severity = data["severity"] as? String ?: (data["severityLevel"] as? String ?: "Low"),
                        date = data["dateTime"] as? String ?: "Previous Scan",
                        imageUrl = data["mriImageUrl"] as? String ?: ""
                    )
                }
                previousScans = list.take(10)
                if (list.isNotEmpty()) {
                    selectedPreviousScan = list.first()
                }
                isLoading = false
            }
            .addOnFailureListener {
                isLoading = false
            }
    }

    val selected = selectedPreviousScan
    val currentSevWeight = when (currentPrediction.lowercase()) {
        "high", "critical", "glioma" -> 3
        "moderate", "meningioma", "pituitary" -> 2
        else -> 1
    }
    val prevSevWeight = when (selected?.severity?.lowercase()) {
        "high", "critical", "glioma" -> 3
        "moderate", "meningioma", "pituitary" -> 2
        else -> 1
    }

    val trend = when {
        selected == null -> "Stable"
        currentSevWeight < prevSevWeight -> "Improved"
        currentSevWeight > prevSevWeight -> "Worsened"
        else -> "Stable"
    }

    val trendColor = when (trend) {
        "Improved" -> Color(0xFF16A34A)
        "Worsened" -> Color(0xFFDC2626)
        else -> Color(0xFF2563EB)
    }

    val trendIcon = when (trend) {
        "Improved" -> Icons.Default.TrendingDown
        "Worsened" -> Icons.Default.TrendingUp
        else -> Icons.Default.TrendingFlat
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text("Scan Comparison & Trend", fontWeight = FontWeight.Bold, fontSize = 18.sp, color = Color(0xFF0F172A))
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color(0xFF0F172A))
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.White)
            )
        },
        containerColor = Color(0xFFF8FAFC)
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(20.dp)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Header Card: Trend Analysis
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .background(trendColor.copy(alpha = 0.15f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(trendIcon, contentDescription = null, tint = trendColor, modifier = Modifier.size(32.dp))
                    }
                    Spacer(Modifier.width(16.dp))
                    Column {
                        Text("Patient Health Trend", fontSize = 13.sp, color = Color(0xFF64748B), fontWeight = FontWeight.Medium)
                        Text(
                            text = "Condition: $trend",
                            fontSize = 20.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = trendColor
                        )
                    }
                }
            }

            Spacer(Modifier.height(20.dp))

            // Side by Side Comparison Cards
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Current Scan Card
                Card(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    border = BorderStroke(1.5.dp, Color(0xFF2563EB))
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text("Current Scan", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color(0xFF2563EB))
                        Spacer(Modifier.height(8.dp))
                        Text(currentPrediction, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Color(0xFF0F172A))
                        Spacer(Modifier.height(4.dp))
                        Text("Confidence: ${String.format(java.util.Locale.US, "%.1f", currentConfidence)}%", fontSize = 12.sp, color = Color(0xFF64748B))
                    }
                }

                // Previous Scan Card
                Card(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    border = BorderStroke(1.dp, Color(0xFFE2E8F0))
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text("Previous Scan", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color(0xFF64748B))
                        Spacer(Modifier.height(8.dp))
                        Text(selected?.diseaseName ?: "No Prior Scan", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Color(0xFF0F172A))
                        Spacer(Modifier.height(4.dp))
                        Text(if (selected != null) "Severity: ${selected.severity}" else "N/A", fontSize = 12.sp, color = Color(0xFF64748B))
                    }
                }
            }

            Spacer(Modifier.height(24.dp))

            // Select Previous Scan Dropdown / List Section
            Text(
                text = "Select Previous Scan to Compare:",
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF0F172A),
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(Modifier.height(12.dp))

            if (isLoading) {
                CircularProgressIndicator(color = Color(0xFF2563EB))
            } else if (previousScans.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color(0xFFF1F5F9),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "No previous scan reports found in patient history for comparison.",
                        fontSize = 13.sp,
                        color = Color(0xFF64748B),
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    previousScans.forEach { item ->
                        val isSelected = selected?.reportId == item.reportId
                        Card(
                            onClick = { selectedPreviousScan = item },
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = if (isSelected) Color(0xFFEFF6FF) else Color.White
                            ),
                            border = BorderStroke(if (isSelected) 1.5.dp else 1.dp, if (isSelected) Color(0xFF2563EB) else Color(0xFFE2E8F0)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(item.diseaseName, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Color(0xFF0F172A))
                                    Text("Date: ${item.date} • ${item.scanType} (${item.bodyPart})", fontSize = 12.sp, color = Color(0xFF64748B))
                                }
                                RadioButton(selected = isSelected, onClick = { selectedPreviousScan = item })
                            }
                        }
                    }
                }
            }
        }
    }
}
