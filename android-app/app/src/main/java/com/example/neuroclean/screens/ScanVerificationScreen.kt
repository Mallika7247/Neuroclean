package com.example.neuroclean.screens

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.neuroclean.ai.classifier.ClassificationVerificationResult
import com.example.neuroclean.ai.classifier.UniversalScanClassifier
import com.example.neuroclean.loadBitmapFromUri

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScanVerificationScreen(
    imageUri: Uri?,
    imageUrl: String = "",
    onContinue: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    var verificationResult by remember { mutableStateOf<ClassificationVerificationResult?>(null) }
    var isProcessing by remember { mutableStateOf(true) }

    LaunchedEffect(imageUri) {
        if (imageUri != null) {
            val bitmap = loadBitmapFromUri(context, imageUri)
            if (bitmap != null) {
                val result = UniversalScanClassifier.classify(context, bitmap)
                verificationResult = result
                UniversalScanClassifier.saveScanMetadataToFirestore(result, imageUrl)
            }
        }
        isProcessing = false
    }

    val result = verificationResult
    val isVerified = result?.isValid == true

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Scan Verification",
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        color = Color(0xFF0F172A)
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = Color(0xFF0F172A)
                        )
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
                .padding(24.dp)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            if (isProcessing) {
                CircularProgressIndicator(color = Color(0xFF2563EB))
                Spacer(Modifier.height(16.dp))
                Text("Verifying scan type & body part...", fontSize = 16.sp, color = Color(0xFF64748B))
            } else if (result != null) {
                // Card Container
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        // Icon Badge
                        Box(
                            modifier = Modifier
                                .size(72.dp)
                                .background(
                                    if (isVerified) Color(0xFFDCFCE7) else Color(0xFFFEE2E2),
                                    CircleShape
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (isVerified) Icons.Default.CheckCircle else Icons.Default.Warning,
                                contentDescription = null,
                                tint = if (isVerified) Color(0xFF16A34A) else Color(0xFFDC2626),
                                modifier = Modifier.size(40.dp)
                            )
                        }

                        Spacer(Modifier.height(16.dp))

                        // Title
                        Text(
                            text = if (isVerified) "Scan Verified" else "Verification Warning",
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isVerified) Color(0xFF0F172A) else Color(0xFFDC2626)
                        )

                        Spacer(Modifier.height(24.dp))

                        HorizontalDivider(color = Color(0xFFF1F5F9))

                        Spacer(Modifier.height(20.dp))

                        // Scan Type
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.Start
                        ) {
                            Text(
                                text = "Scan Type:",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color(0xFF64748B)
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = result.scanType.displayName,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF1E293B)
                            )
                        }

                        Spacer(Modifier.height(16.dp))

                        // Body Part
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.Start
                        ) {
                            Text(
                                text = "Body Part:",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color(0xFF64748B)
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = result.bodyPart.displayName,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF1E293B)
                            )
                        }

                        Spacer(Modifier.height(16.dp))

                        // Confidence
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.Start
                        ) {
                            Text(
                                text = "Confidence:",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color(0xFF64748B)
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "${String.format(java.util.Locale.US, "%.1f", result.confidence)}%",
                                fontSize = 20.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = if (isVerified) Color(0xFF16A34A) else Color(0xFFDC2626)
                            )
                        }

                        Spacer(Modifier.height(24.dp))

                        if (!isVerified) {
                            // Error Message Box for Confidence < 80% (Requirement 4)
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = Color(0xFFFEF2F2),
                                border = BorderStroke(1.dp, Color(0xFFFCA5A5)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "Unsupported or unclear medical image",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = Color(0xFF991B1B),
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(16.dp)
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(32.dp))

                // Continue Button (Only Enabled if isVerified == true)
                Button(
                    onClick = onContinue,
                    enabled = isVerified,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp),
                    shape = RoundedCornerShape(18.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2563EB))
                ) {
                    Text(
                        text = "Continue Analysis",
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                if (!isVerified) {
                    Spacer(Modifier.height(12.dp))
                    OutlinedButton(
                        onClick = onBack,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Text("Upload Different Scan", fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}
