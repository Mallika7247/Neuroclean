package com.example.neuroclean.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ShowChart
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.neuroclean.ai.engine.HealthScoreEngine
import com.google.firebase.auth.FirebaseAuth

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecoveryTrackingScreen(
    onBack: () -> Unit
) {
    var healthScore by remember { mutableIntStateOf(85) }
    var recoveryStatus by remember { mutableStateOf("Improving") }
    var isLoading by remember { mutableStateOf(true) }

    LaunchedEffect(Unit) {
        val uid = FirebaseAuth.getInstance().currentUser?.uid ?: ""
        val metrics = HealthScoreEngine.calculateHealthMetrics(uid)
        healthScore = metrics.healthScore
        recoveryStatus = metrics.recoveryStatus
        isLoading = false
    }

    val statusColor = when (recoveryStatus) {
        "Improving" -> Color(0xFF16A34A)
        "Stable" -> Color(0xFF2563EB)
        "Needs Attention" -> Color(0xFFEA580C)
        else -> Color(0xFFDC2626)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Recovery Tracking & Graphs", fontWeight = FontWeight.Bold, fontSize = 18.sp, color = Color(0xFF0F172A)) },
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
            // Status Header Card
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
                            .background(statusColor.copy(alpha = 0.15f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.TrendingUp, contentDescription = null, tint = statusColor, modifier = Modifier.size(32.dp))
                    }
                    Spacer(Modifier.width(16.dp))
                    Column {
                        Text("Recovery Trajectory", fontSize = 13.sp, color = Color(0xFF64748B), fontWeight = FontWeight.Medium)
                        Text(
                            text = recoveryStatus,
                            fontSize = 22.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = statusColor
                        )
                        Spacer(Modifier.height(2.dp))
                        Text("AI Health Score: $healthScore / 100", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFF0F172A))
                    }
                }
            }

            Spacer(Modifier.height(20.dp))

            // Recovery Graph Component
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Recovery Progress Graph", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Color(0xFF0F172A))
                        Icon(Icons.Default.ShowChart, contentDescription = null, tint = Color(0xFF2563EB))
                    }

                    Spacer(Modifier.height(24.dp))

                    // Custom Line Graph Canvas
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(180.dp)
                    ) {
                        val width = size.width
                        val height = size.height

                        // Draw Grid Lines
                        val gridPaintColor = Color(0xFFE2E8F0)
                        for (i in 1..4) {
                            val y = height * (i / 5f)
                            drawLine(gridPaintColor, Offset(0f, y), Offset(width, y), strokeWidth = 2f)
                        }

                        // Plot Data Points
                        val points = listOf(
                            Offset(0f, height * 0.7f),
                            Offset(width * 0.25f, height * 0.6f),
                            Offset(width * 0.5f, height * 0.45f),
                            Offset(width * 0.75f, height * 0.3f),
                            Offset(width, height * (1 - (healthScore / 100f)))
                        )

                        val path = Path().apply {
                            moveTo(points[0].x, points[0].y)
                            for (i in 1 until points.size) {
                                lineTo(points[i].x, points[i].y)
                            }
                        }

                        drawPath(
                            path = path,
                            color = statusColor,
                            style = Stroke(width = 6f)
                        )

                        // Draw Point Circles
                        points.forEach { pt ->
                            drawCircle(color = statusColor, radius = 8f, center = pt)
                            drawCircle(color = Color.White, radius = 4f, center = pt)
                        }
                    }

                    Spacer(Modifier.height(16.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Month 1", fontSize = 11.sp, color = Color(0xFF64748B))
                        Text("Month 2", fontSize = 11.sp, color = Color(0xFF64748B))
                        Text("Month 3", fontSize = 11.sp, color = Color(0xFF64748B))
                        Text("Month 4", fontSize = 11.sp, color = Color(0xFF64748B))
                        Text("Current", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = statusColor)
                    }
                }
            }

            Spacer(Modifier.height(20.dp))

            // Recovery Categories Legend
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White)
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Text("Recovery Status Categories", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Color(0xFF0F172A))
                    Spacer(Modifier.height(12.dp))
                    StatusCategoryRow("Improving", "Scan resolution & clinical progress trending positively.", Color(0xFF16A34A))
                    Spacer(Modifier.height(8.dp))
                    StatusCategoryRow("Stable", "No significant progression; tissue structure remains constant.", Color(0xFF2563EB))
                    Spacer(Modifier.height(8.dp))
                    StatusCategoryRow("Needs Attention", "Moderate signal anomaly; follow-up recommended.", Color(0xFFEA580C))
                    Spacer(Modifier.height(8.dp))
                    StatusCategoryRow("Critical", "High severity focal lesion detected; urgent specialist review required.", Color(0xFFDC2626))
                }
            }
        }
    }
}

@Composable
private fun StatusCategoryRow(label: String, desc: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(12.dp)
                .background(color, CircleShape)
        )
        Spacer(Modifier.width(10.dp))
        Column {
            Text(label, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color(0xFF0F172A))
            Text(desc, fontSize = 12.sp, color = Color(0xFF64748B))
        }
    }
}
