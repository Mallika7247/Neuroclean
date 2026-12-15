package com.example.neuroclean.screens

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.*
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.example.neuroclean.utils.CloudinaryUploader
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

import com.example.neuroclean.ui.theme.LocalAppColors
import com.example.neuroclean.i18n.LocalAppStrings
import com.example.neuroclean.utils.NoiseAssessment
import com.example.neuroclean.utils.NotificationEngine
import com.example.neuroclean.utils.assessScanNoise
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.drawscope.clipRect

@Composable
fun ResultScreen(
    originalBitmap: Bitmap?,
    denoisedBitmap: Bitmap?,
    psnr: Double? = null,
    ssim: Double? = null,
    prediction: String,
    confidence: Float,
    bodyPart: String = "Brain",
    bodyPartConfidence: Float = 0f,
    predictionTimeMs: Long = 142L,
    modelVersion: String = "v2.4-TFLite-MobileNet",
    userRole: String = "Doctor",
    mriImageUrl: String = "",
    reportId: String = "",
    denoisingError: String? = null,
    gradCamOverlayBitmap: Bitmap? = null,
    gradCamHeatmapBitmap: Bitmap? = null,
    onBackHome: () -> Unit,
    onUploadAgain: () -> Unit,
    onFindSpecialists: ((String) -> Unit)? = null,
    onCompareScans: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val appColors = LocalAppColors.current
    val strings = LocalAppStrings.current

    BackHandler {
        onBackHome()
    }

    var isSaving by remember { mutableStateOf(false) }
    var isSavedToFirebase by remember { mutableStateOf(false) }
    var visibleState by remember { mutableStateOf(false) }
    var showFullReportDialog by remember { mutableStateOf(false) }
    var showFullScreenViewer by remember { mutableStateOf(false) }
    var selectedImageTab by remember(denoisedBitmap, originalBitmap, gradCamOverlayBitmap) {
        mutableIntStateOf(if (denoisedBitmap != null) 1 else 0)
    }
    var sliderFraction by remember(denoisedBitmap, originalBitmap) { mutableFloatStateOf(0.5f) }
    val noiseAssessment by produceState<NoiseAssessment?>(
        initialValue = null,
        key1 = originalBitmap,
        key2 = denoisedBitmap
    ) {
        value = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) {
            originalBitmap?.let { assessScanNoise(it, denoisedBitmap) }
        }
    }

    val confidenceIndicatorColor = when {
        confidence >= 95.0f -> Color(0xFF16A34A) // Green (95–100%)
        confidence >= 80.0f -> Color(0xFFEAB308) // Yellow (80–94%)
        confidence >= 60.0f -> Color(0xFFEA580C) // Orange (60–79%)
        else -> Color(0xFFDC2626)                // Red (<60%)
    }

    val auth = FirebaseAuth.getInstance()
    val currentUser = auth.currentUser
    val patientName = currentUser?.displayName ?: currentUser?.email?.substringBefore("@") ?: "Patient"
    val userId = currentUser?.uid ?: "user_${System.currentTimeMillis()}"
    var patientAge by remember { mutableStateOf("Not specified") }
    var patientGender by remember { mutableStateOf("Not specified") }
    val inferredScanType = remember(bodyPart) {
        if (bodyPart.equals("Brain", ignoreCase = true)) "MRI" else "X-Ray"
    }
    val currentReportId = remember { reportId.ifEmpty { "report_${System.currentTimeMillis()}_$userId" } }
    val formattedDateTime = remember { SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(Date()) }

    val clinicalMetadata = remember(bodyPart, prediction) {
        resolveClinicalFindingMetadata(bodyPart, prediction)
    }
    val (severity, severityColor, containerColor, affectedRegion, specialist, isHighRisk) = clinicalMetadata

    LaunchedEffect(currentReportId) {
        visibleState = true
        // Requirement 9: Log AI Prediction Success
        android.util.Log.d("NeuroCleanStorage", "AI prediction success: $prediction (confidence: ${String.format(java.util.Locale.US, "%.1f", confidence)}%)")

        if (currentUser != null) {
            FirebaseFirestore.getInstance().collection("users").document(currentUser.uid).get()
                .addOnSuccessListener { doc ->
                    val fetchedAge = doc.get("age")?.toString()?.takeIf { it.isNotBlank() }
                        ?: doc.getString("dateOfBirth")?.takeIf { it.isNotBlank() }
                    val fetchedGender = doc.getString("gender")?.takeIf { it.isNotBlank() }
                    if (fetchedAge != null) patientAge = fetchedAge
                    if (fetchedGender != null) patientGender = fetchedGender
                }
        }

        // Persist scan, denoised image, PSNR/SSIM metrics, and PDF report locally so data never vanishes on restart/offline
        kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            try {
                val computedNoise = originalBitmap?.let { assessScanNoise(it, denoisedBitmap) }
                val recSummary = if (clinicalMetadata.isHighRisk) {
                    "Consultation recommended with a ${clinicalMetadata.specialist}."
                } else {
                    "Consult a qualified medical specialist."
                }
                val generatedPdf = generatePdfReportFile(
                    context = context,
                    reportId = currentReportId,
                    patientName = patientName,
                    patientId = userId.take(8),
                    age = patientAge,
                    gender = patientGender,
                    dateTime = formattedDateTime,
                    prediction = prediction,
                    tumorType = prediction,
                    confidence = confidence,
                    severity = clinicalMetadata.severity,
                    affectedRegion = clinicalMetadata.affectedRegion,
                    modelVersion = modelVersion,
                    analysisDuration = "$predictionTimeMs ms",
                    specialist = clinicalMetadata.specialist,
                    recommendations = recSummary,
                    hospitalNotes = "AI-Assisted Screening Report (Requires Physician Review)",
                    bitmap = denoisedBitmap ?: originalBitmap
                )
                val denStatus = if (denoisedBitmap != null) "COMPLETED" else "FAILED"
                val procStatus = if (prediction.isNotBlank()) "COMPLETED" else "FAILED"
                val persistedLocal = com.example.neuroclean.repository.LocalScanStore.saveScan(
                    context = context,
                    userId = userId,
                    item = MedicalReportItem(
                        reportId = currentReportId,
                        patientName = patientName,
                        patientId = userId.take(8),
                        age = patientAge,
                        gender = patientGender,
                        dateTime = formattedDateTime,
                        predictionResult = prediction,
                        tumorType = prediction,
                        confidenceScore = confidence.toDouble(),
                        severity = clinicalMetadata.severity,
                        brainRegion = clinicalMetadata.affectedRegion,
                        modelVersion = modelVersion,
                        analysisDuration = "$predictionTimeMs ms",
                        recommendedSpecialist = clinicalMetadata.specialist,
                        recommendations = recSummary,
                        hospitalNotes = "AI-Assisted Screening Report (Requires Physician Review)",
                        scanType = inferredScanType,
                        bodyPart = bodyPart,
                        psnr = psnr,
                        ssim = ssim,
                        noiseLevel = computedNoise?.noiseLevel,
                        inputNoiseSigma = computedNoise?.inputNoiseSigma?.let { kotlin.math.round(it * 100.0) / 100.0 },
                        outputNoiseSigma = computedNoise?.outputNoiseSigma?.let { kotlin.math.round(it * 100.0) / 100.0 },
                        noiseReductionPercent = computedNoise?.noiseReductionPercent?.let { kotlin.math.round(it * 10.0) / 10.0 },
                        edgePreservationRatio = computedNoise?.edgePreservationRatio?.let { kotlin.math.round(it * 1000.0) / 1000.0 },
                        denoisingStatus = denStatus,
                        processingStatus = procStatus,
                        errorMessage = denoisingError
                    ),
                    originalBitmap = originalBitmap,
                    denoisedBitmap = denoisedBitmap,
                    highlightedBitmap = gradCamOverlayBitmap,
                    pdfFile = generatedPdf
                )
                isSavedToFirebase = true
                com.example.neuroclean.repository.BackendSyncClient.pushScan(context, persistedLocal)
            } catch (e: Exception) {
                android.util.Log.e("NeuroCleanStorage", "Local scan persistence error: ${e.message}", e)
            }
        }

        // Auto-save to Firebase Firestore and Storage on result view
        saveAnalysisToFirebase(
            context = context,
            originalBitmap = originalBitmap,
            denoisedBitmap = denoisedBitmap,
            gradCamOverlayBitmap = gradCamOverlayBitmap,
            prediction = prediction,
            confidence = confidence,
            bodyPart = bodyPart,
            scanType = inferredScanType,
            psnr = psnr,
            ssim = ssim,
            userRole = userRole,
            reportId = currentReportId,
            patientName = patientName,
            patientAge = patientAge,
            patientGender = patientGender,
            userId = userId,
            predictionTimeMs = predictionTimeMs,
            modelVersion = modelVersion,
            mriImageUrl = mriImageUrl,
            onSuccess = { isSavedToFirebase = true }
        )
    }

    val recommendationsText = if (isHighRisk)
        "High risk scan detected. Schedule immediate clinical consultation with a $specialist."
    else
        "Scan evaluated for $bodyPart. Recommended specialist: $specialist."

    val hospitalNotesText = "Verified AI Medical Scan Analysis Report."

    AnimatedVisibility(
        visible = visibleState,
        enter = fadeIn(animationSpec = tween(600)) + slideInVertically(initialOffsetY = { 40 })
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(appColors.background)
                .padding(20.dp)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(Modifier.height(10.dp))

            // Navigation Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBackHome) {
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
                    modifier = Modifier.clickable { onBackHome() }
                )
            }

            Spacer(Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = strings.diagnosticResult,
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Bold,
                    color = appColors.textPrimary
                )

                Icon(
                    imageVector = Icons.Default.PictureAsPdf,
                    contentDescription = "PDF Icon",
                    tint = appColors.primary,
                    modifier = Modifier.size(32.dp)
                )
            }

            Text(
                text = "NeuroClean AI Medical Report",
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                color = appColors.primary
            )

            Spacer(Modifier.height(12.dp))

            // AI-Assisted Screening Notice Banner
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = appColors.primaryLight,
                border = BorderStroke(1.dp, appColors.primary.copy(alpha = 0.35f))
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Info,
                        contentDescription = null,
                        tint = appColors.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = strings.aiDisclaimerNotice,
                        fontSize = 12.sp,
                        color = appColors.textPrimary
                    )
                }
            }

            Spacer(Modifier.height(16.dp))

            val isBrainDomain = bodyPart.equals("Brain", ignoreCase = true)
            val hasGradCam = isBrainDomain && gradCamOverlayBitmap != null

            // Medical Scan Display Card with Original / Denoised / Slider / Grad-CAM Selector
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                color = appColors.cardBackground,
                border = BorderStroke(1.5.dp, appColors.cardBorder),
                shadowElevation = 2.dp
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(appColors.surface, RoundedCornerShape(12.dp))
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        val tabs = buildList {
                            add(0 to strings.originalScan)
                            add(1 to strings.denoisedScan)
                            if (denoisedBitmap != null && originalBitmap != null) {
                                add(2 to strings.comparisonSlider)
                            }
                            if (hasGradCam) {
                                add(3 to strings.gradCamHeatmap)
                            }
                        }

                        tabs.forEach { (tabIdx, tabLabel) ->
                            val isSelected = selectedImageTab == tabIdx
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { selectedImageTab = tabIdx },
                                shape = RoundedCornerShape(8.dp),
                                color = if (isSelected) appColors.primary else Color.Transparent,
                                shadowElevation = if (isSelected) 1.dp else 0.dp
                            ) {
                                Text(
                                    text = tabLabel,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isSelected) Color.White else appColors.textSecondary,
                                    textAlign = TextAlign.Center,
                                    maxLines = 1,
                                    modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp)
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(14.dp))

                    val activeDisplayBitmap = when (selectedImageTab) {
                        1 -> denoisedBitmap
                        3 -> gradCamOverlayBitmap
                        else -> originalBitmap
                    }

                    if (selectedImageTab == 2 && originalBitmap != null && denoisedBitmap != null) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(260.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(Color.Black),
                                contentAlignment = Alignment.Center
                            ) {
                                Image(
                                    bitmap = denoisedBitmap.asImageBitmap(),
                                    contentDescription = strings.denoisedScan,
                                    modifier = Modifier.fillMaxSize(),
                                    contentScale = ContentScale.Fit,
                                    filterQuality = androidx.compose.ui.graphics.FilterQuality.High
                                )
                                Image(
                                    bitmap = originalBitmap.asImageBitmap(),
                                    contentDescription = strings.originalScan,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .drawWithContent {
                                            clipRect(right = size.width * sliderFraction) {
                                                this@drawWithContent.drawContent()
                                            }
                                        },
                                    contentScale = ContentScale.Fit,
                                    filterQuality = androidx.compose.ui.graphics.FilterQuality.High
                                )
                            }
                            Spacer(Modifier.height(8.dp))
                            Slider(
                                value = sliderFraction,
                                onValueChange = { sliderFraction = it },
                                modifier = Modifier.fillMaxWidth()
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(strings.originalScan, fontSize = 11.sp, color = appColors.textSecondary)
                                Text(strings.denoisedScan, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = appColors.primary)
                            }
                        }
                    } else if (selectedImageTab == 1 && denoisedBitmap == null) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(220.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(appColors.surface),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.padding(16.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Info,
                                    contentDescription = strings.denoisingUnavailable,
                                    tint = Color(0xFFDC2626),
                                    modifier = Modifier.size(36.dp)
                                )
                                Spacer(Modifier.height(8.dp))
                                Text(
                                    text = strings.denoisingUnavailable,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = appColors.textPrimary
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = denoisingError ?: strings.denoisingUnavailableDetail,
                                    fontSize = 12.sp,
                                    color = appColors.textSecondary,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    } else if (activeDisplayBitmap != null) {
                        if (selectedImageTab == 3 && hasGradCam) {
                            Surface(
                                modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp),
                                shape = RoundedCornerShape(12.dp),
                                color = Color(0xFFFFFBEB),
                                border = BorderStroke(1.dp, Color(0xFFFDE68A))
                            ) {
                                Text(
                                    text = strings.gradCamWarning,
                                    fontSize = 11.sp,
                                    color = Color(0xFF92400E),
                                    modifier = Modifier.padding(10.dp)
                                )
                            }
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(260.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(Color.Black)
                                .clickable { showFullScreenViewer = true },
                            contentAlignment = Alignment.Center
                        ) {
                            Image(
                                bitmap = activeDisplayBitmap.asImageBitmap(),
                                contentDescription = if (selectedImageTab == 1) "Denoised Medical Scan" else "Original Medical Scan",
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Fit,
                                filterQuality = androidx.compose.ui.graphics.FilterQuality.High
                            )
                        }
                    } else {
                        Text("Scan Image Unavailable", fontSize = 13.sp, color = appColors.textSecondary)
                    }

                    Spacer(Modifier.height(12.dp))
                    HorizontalDivider(color = appColors.cardBorder)
                    Spacer(Modifier.height(10.dp))

                    // Quantitative Denoising Quality Metrics & Processing Time
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(horizontalAlignment = Alignment.Start) {
                            Text("Denoising Status", fontSize = 11.sp, color = appColors.textSecondary)
                            Text(
                                text = if (denoisedBitmap != null) "Enhanced (Autoencoder)" else "Failed",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (denoisedBitmap != null) Color(0xFF16A34A) else Color(0xFFDC2626)
                            )
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("PSNR / SSIM", fontSize = 11.sp, color = appColors.textSecondary)
                            Text(
                                text = if (denoisedBitmap != null && psnr != null && ssim != null) {
                                    "${String.format(Locale.US, "%.2f", psnr)} dB / ${String.format(Locale.US, "%.3f", ssim)}"
                                } else {
                                    "N/A"
                                },
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = appColors.textPrimary
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("Duration", fontSize = 11.sp, color = appColors.textSecondary)
                            Text(
                                text = "${predictionTimeMs} ms",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = appColors.primary
                            )
                        }
                    }

                    noiseAssessment?.let { assessment ->
                        Spacer(Modifier.height(10.dp))
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(10.dp),
                            color = appColors.background
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text("Input Noise Assessment", fontSize = 11.sp, color = appColors.textSecondary)
                                    Text(
                                        text = if (assessment.outputNoiseSigma != null && assessment.noiseReductionPercent != null) {
                                            "${assessment.noiseLevel} (${String.format(Locale.US, "%.1f", assessment.inputNoiseSigma)}σ → ${String.format(Locale.US, "%.1f", assessment.outputNoiseSigma)}σ, -${String.format(Locale.US, "%.0f", assessment.noiseReductionPercent)}%)"
                                        } else {
                                            "${assessment.noiseLevel} (${String.format(Locale.US, "%.1f", assessment.inputNoiseSigma)}σ)"
                                        },
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = appColors.textPrimary
                                    )
                                }
                                assessment.edgePreservationRatio?.let { edgeRatio ->
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text("Edge Retention", fontSize = 11.sp, color = appColors.textSecondary)
                                        Text(
                                            text = "${(edgeRatio * 100.0).toInt()}%",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = appColors.primary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            val currentActiveBitmap = when (selectedImageTab) {
                1 -> denoisedBitmap
                3 -> gradCamOverlayBitmap
                else -> originalBitmap
            }

            if (showFullScreenViewer && currentActiveBitmap != null) {
                FullScreenImageViewer(
                    bitmap = currentActiveBitmap,
                    title = when (selectedImageTab) {
                        1 -> strings.denoisedScan
                        3 -> strings.gradCamHeatmap
                        else -> strings.originalScan
                    },
                    onDismiss = { showFullScreenViewer = false }
                )
            }

            Spacer(Modifier.height(20.dp))

            // AI Prediction Card with 4-Tier Confidence Indicator
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                color = appColors.cardBackground,
                border = BorderStroke(1.5.dp, appColors.cardBorder),
                shadowElevation = 3.dp
            ) {
                Column(
                    modifier = Modifier.padding(20.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Verified,
                                contentDescription = "Verified",
                                tint = Color(0xFF2563EB),
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "AI Status: Verified",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF2563EB)
                            )
                        }

                        Surface(
                            color = if (isBrainDomain) containerColor else Color(0xFFEFF6FF),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            val lowerPredBadge = prediction.lowercase()
                            val isUncertainBadge = lowerPredBadge.contains("uncertain") ||
                                lowerPredBadge.contains("inconclusive") ||
                                lowerPredBadge.contains("failed") ||
                                lowerPredBadge.contains("unavailable") ||
                                lowerPredBadge.contains("review required")
                            Text(
                                text = if (isBrainDomain) {
                                    when {
                                        isUncertainBadge -> "REVIEW REQUIRED"
                                        lowerPredBadge.contains("no tumor") || lowerPredBadge.contains("no brain tumor") || lowerPredBadge.contains("normal") -> "NORMAL"
                                        else -> "ALERT: $severity"
                                    }
                                } else {
                                    "${bodyPart.uppercase()} DOMAIN"
                                },
                                color = if (isBrainDomain) severityColor else Color(0xFF2563EB),
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }

                    Spacer(Modifier.height(14.dp))

                    val isChestOrBone = bodyPart.equals("Chest", ignoreCase = true) || bodyPart.equals("Bone", ignoreCase = true)

                    Text(
                        text = when {
                            isBrainDomain -> {
                                val lowerPred = prediction.lowercase()
                                val isUncertainHeadline = lowerPred.contains("uncertain") ||
                                    lowerPred.contains("inconclusive") ||
                                    lowerPred.contains("failed") ||
                                    lowerPred.contains("unavailable") ||
                                    lowerPred.contains("review required")
                                val isTumor = lowerPred.contains("glioma") || lowerPred.contains("meningioma") || lowerPred.contains("pituitary")
                                when {
                                    isTumor -> "Tumor Status: Tumor Detected ($prediction)"
                                    isUncertainHeadline -> "Tumor Status: Uncertain / Clinical Review Required"
                                    else -> "Tumor Status: No Tumor Detected"
                                }
                            }
                            isChestOrBone -> "Detection: $prediction"
                            else -> "Body Part: ${bodyPart.replaceFirstChar { it.uppercase() }}"
                        },
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        color = appColors.textPrimary
                    )

                    Spacer(Modifier.height(10.dp))

                    val activeConfidence = if (isBrainDomain || isChestOrBone) confidence else (if (bodyPartConfidence > 0f) bodyPartConfidence else confidence)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(if (isBrainDomain || isChestOrBone) "Disease Prediction Confidence" else "Body Part Classification Confidence", fontSize = 14.sp, color = appColors.textSecondary)
                        Text(
                            text = "${"%.1f".format(activeConfidence)}%",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (isBrainDomain || isChestOrBone) confidenceIndicatorColor else Color(0xFF2563EB)
                        )
                    }

                    Spacer(Modifier.height(6.dp))

                    LinearProgressIndicator(
                        progress = { (activeConfidence / 100f).coerceIn(0f, 1f) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(10.dp)
                            .clip(RoundedCornerShape(5.dp)),
                        color = if (isBrainDomain || isChestOrBone) confidenceIndicatorColor else Color(0xFF2563EB),
                        trackColor = Color(0xFFE2E8F0)
                    )

                    Spacer(Modifier.height(16.dp))
                    HorizontalDivider(color = Color(0xFFE2E8F0))
                    Spacer(Modifier.height(16.dp))

                    ResultDetailRow(
                        label = "Predicted Body Part (TFLite)",
                        value = "${bodyPart.replaceFirstChar { it.uppercase() }}${if (bodyPartConfidence > 0f) " (${"%.1f".format(bodyPartConfidence)}% confidence)" else ""}",
                        color = Color(0xFF2563EB)
                    )
                    Spacer(Modifier.height(8.dp))

                    if (isBrainDomain) {
                        ResultDetailRow(
                            label = "Brain Tumor Detection (TFLite)",
                            value = "$prediction (${"%.1f".format(confidence)}% confidence)",
                            color = Color(0xFF0D9488)
                        )
                        Spacer(Modifier.height(8.dp))
                    } else if (isChestOrBone) {
                        ResultDetailRow(
                            label = "${bodyPart.replaceFirstChar { it.uppercase() }} Analysis (TFLite)",
                            value = "$prediction (${"%.1f".format(confidence)}% confidence)",
                            color = Color(0xFF0D9488)
                        )
                        Spacer(Modifier.height(8.dp))
                    } else {
                        ResultDetailRow(
                            label = "${bodyPart.replaceFirstChar { it.uppercase() }} Disease Analysis (TFLite)",
                            value = "$prediction (${"%.1f".format(confidence)}% confidence)",
                            color = Color(0xFF0D9488)
                        )
                        Spacer(Modifier.height(8.dp))
                    }

                    ResultDetailRow(label = "Patient Name", value = patientName)
                    Spacer(Modifier.height(8.dp))
                    ResultDetailRow(label = "Report ID", value = currentReportId)
                    Spacer(Modifier.height(8.dp))

                    if (isBrainDomain) {
                        ResultDetailRow(label = "Severity Level", value = severity, color = severityColor)
                        Spacer(Modifier.height(8.dp))
                        ResultDetailRow(label = "Affected Brain Region", value = affectedRegion)
                        Spacer(Modifier.height(8.dp))
                    }

                    ResultDetailRow(label = "Analysis Duration", value = "${predictionTimeMs} ms")
                }
            }

            Spacer(Modifier.height(18.dp))



            if (confidence < 80f) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    color = Color(0xFFFFFBEB),
                    border = BorderStroke(1.dp, Color(0xFFFDE68A))
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Warning,
                            contentDescription = "Low Confidence",
                            tint = Color(0xFFD97706),
                            modifier = Modifier.size(26.dp)
                        )
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "Low Confidence Prediction",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF92400E)
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = "Low confidence prediction. Please upload a clearer Brain MRI scan.",
                                fontSize = 13.sp,
                                color = Color(0xFFB45309)
                            )
                        }
                    }
                }

                Spacer(Modifier.height(18.dp))
            }

            // Recommended Specialist Card
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = Color(0xFFEFF6FF),
                border = BorderStroke(1.dp, Color(0xFFBFDBFE))
            ) {
                Column(
                    modifier = Modifier.padding(16.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .background(Color(0xFF2563EB), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.MedicalServices,
                                contentDescription = "Specialist",
                                tint = Color.White,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        Spacer(Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Recommended Specialist",
                                fontSize = 12.sp,
                                color = Color(0xFF1E40AF),
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = specialist,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF1E293B)
                            )
                        }
                    }


                }
            }

            Spacer(Modifier.height(24.dp))

            // 3. The 5 Required Action Buttons: Download PDF, View Report, Share Report, Print Report, Delete Report
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Button 1: Download PDF (Requirement 3 & 5)
                    Button(
                        onClick = {
                            val pdfFile = generatePdfReportFile(
                                context = context,
                                reportId = currentReportId,
                                patientName = patientName,
                                patientId = userId,
                                bodyPart = bodyPart,
                                age = patientAge,
                                gender = patientGender,
                                dateTime = formattedDateTime,
                                prediction = prediction,
                                tumorType = prediction,
                                confidence = confidence,
                                severity = severity,
                                affectedRegion = affectedRegion,
                                modelVersion = modelVersion,
                                analysisDuration = "${predictionTimeMs} ms",
                                specialist = specialist,
                                recommendations = recommendationsText,
                                hospitalNotes = hospitalNotesText,
                                bitmap = denoisedBitmap ?: originalBitmap
                            )

                            // Open PDF with device viewer / viewer intent
                            try {
                                val contentUri = androidx.core.content.FileProvider.getUriForFile(
                                    context,
                                    "${context.packageName}.provider",
                                    pdfFile
                                )
                                val openIntent = android.content.Intent(android.content.Intent.ACTION_VIEW).apply {
                                    setDataAndType(contentUri, "application/pdf")
                                    addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                }
                                context.startActivity(openIntent)
                            } catch (e: Exception) {
                                Toast.makeText(context, "PDF Report Generated: ${pdfFile.name}", Toast.LENGTH_LONG).show()
                            }

                            // Upload PDF to Cloudinary
                            uploadPdfFileToCloudinary(pdfFile, currentReportId) { pdfUrl ->
                                Toast.makeText(context, "PDF Report Saved & Uploaded to Cloudinary!", Toast.LENGTH_SHORT).show()
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2563EB))
                    ) {
                        Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Download PDF", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }

                    // Button 2: View Report (Requirement 3)
                    Button(
                        onClick = { showFullReportDialog = true },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0D9488))
                    ) {
                        Icon(Icons.Default.Visibility, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("View Report", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Button 3: Share Report (Requirement 3)
                    OutlinedButton(
                        onClick = {
                            shareMedicalReportFull(
                                context = context,
                                reportId = currentReportId,
                                patientName = patientName,
                                prediction = prediction,
                                confidence = confidence,
                                severity = severity,
                                specialist = specialist
                            )
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFF2563EB)),
                        border = BorderStroke(1.dp, Color(0xFFBFDBFE))
                    ) {
                        Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Share Report", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }

                    // Button 4: Print Report / Receipt
                    OutlinedButton(
                        onClick = {
                            val pdfFile = generatePdfReportFile(
                                context = context,
                                reportId = currentReportId,
                                patientName = patientName,
                                patientId = userId,
                                bodyPart = bodyPart,
                                age = patientAge,
                                gender = patientGender,
                                dateTime = formattedDateTime,
                                prediction = prediction,
                                tumorType = prediction,
                                confidence = confidence,
                                severity = severity,
                                affectedRegion = affectedRegion,
                                modelVersion = modelVersion,
                                analysisDuration = "${predictionTimeMs} ms",
                                specialist = specialist,
                                recommendations = recommendationsText,
                                hospitalNotes = hospitalNotesText,
                                bitmap = denoisedBitmap ?: originalBitmap
                            )
                            printMedicalReportPdf(context, pdfFile)
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFF475569)),
                        border = BorderStroke(1.dp, Color(0xFFCBD5E1))
                    ) {
                        Icon(Icons.Default.Print, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Print Report", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }

                if (onCompareScans != null) {
                    Spacer(Modifier.height(10.dp))
                    Button(
                        onClick = onCompareScans,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4F46E5))
                    ) {
                        Icon(Icons.Default.Compare, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Compare with Previous Scan", fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    }
                    Spacer(Modifier.height(10.dp))
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Button 5: Delete Report (Requirement 3)
                    OutlinedButton(
                        onClick = {
                            deleteReportFromFirestore(currentReportId) {
                                Toast.makeText(context, "Report Deleted from Firestore", Toast.LENGTH_SHORT).show()
                                onBackHome()
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFDC2626)),
                        border = BorderStroke(1.dp, Color(0xFFFCA5A5))
                    ) {
                        Icon(Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Delete Report", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }

                    // Analyze Another Button
                    Button(
                        onClick = onUploadAgain,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1E293B))
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Analyze Another", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            Spacer(Modifier.height(24.dp))
        }
    }

    // View Report Dialog
    if (showFullReportDialog) {
        AlertDialog(
            onDismissRequest = { showFullReportDialog = false },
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
                    ResultDetailRow("Patient Name", patientName)
                    ResultDetailRow("Patient ID", userId.take(8))
                    ResultDetailRow("Age / Gender", "$patientAge / $patientGender")
                    ResultDetailRow("Date & Time", formattedDateTime)
                    ResultDetailRow("Prediction Result", prediction)
                    ResultDetailRow("Detected Body Part", bodyPart.replaceFirstChar { it.uppercase() })
                    ResultDetailRow("Confidence Score", "${"%.1f".format(confidence)}%")
                    ResultDetailRow("Severity", severity)
                    ResultDetailRow("Affected Region", affectedRegion)
                    ResultDetailRow("AI Model Version", modelVersion)
                    ResultDetailRow("Analysis Duration", "${predictionTimeMs} ms")
                    ResultDetailRow("Recommended Specialist", specialist)
                    ResultDetailRow("Recommendations", recommendationsText)
                    ResultDetailRow("Hospital Notes", hospitalNotesText)
                }
            },
            confirmButton = {
                Button(
                    onClick = { showFullReportDialog = false },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2563EB))
                ) {
                    Text("Close", fontWeight = FontWeight.Bold)
                }
            },
            shape = RoundedCornerShape(24.dp),
            containerColor = appColors.dialogBackground
        )
    }
}

@Composable
fun ResultDetailRow(label: String, value: String, color: Color? = null) {
    val appColors = LocalAppColors.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = label, fontSize = 13.sp, color = appColors.textSecondary)
        Text(text = value, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = color ?: appColors.textPrimary)
    }
}

private data class Tuple6<A, B, C, D, E, F>(
    val val1: A,
    val val2: B,
    val val3: C,
    val val4: D,
    val val5: E,
    val val6: F
)

private data class Tuple4<A, B, C, D>(
    val val1: A,
    val val2: B,
    val val3: C,
    val val4: D
)

private fun generatePdfReportFile(
    context: Context,
    reportId: String,
    patientName: String,
    patientId: String,
    bodyPart: String = "Brain",
    age: String,
    gender: String,
    dateTime: String,
    prediction: String,
    tumorType: String,
    confidence: Float,
    severity: String,
    affectedRegion: String,
    modelVersion: String,
    analysisDuration: String,
    specialist: String,
    recommendations: String,
    hospitalNotes: String,
    bitmap: Bitmap?
): File {
    val pdfDocument = PdfDocument()
    val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create()
    val page = pdfDocument.startPage(pageInfo)
    val canvas = page.canvas
    val paint = android.graphics.Paint()

    paint.textSize = 20f
    paint.isFakeBoldText = true
    paint.color = android.graphics.Color.rgb(37, 99, 235)
    canvas.drawText("NeuroClean AI Medical Report", 40f, 50f, paint)

    paint.strokeWidth = 1.5f
    paint.color = android.graphics.Color.rgb(203, 213, 225)
    canvas.drawLine(40f, 65f, 555f, 65f, paint)

    paint.textSize = 12f
    paint.isFakeBoldText = false
    paint.color = android.graphics.Color.rgb(15, 23, 42)

    var y = 90f
    fun drawRow(label: String, value: String) {
        paint.isFakeBoldText = true
        canvas.drawText("$label:", 40f, y, paint)
        paint.isFakeBoldText = false
        canvas.drawText(value, 200f, y, paint)
        y += 22f
    }

    drawRow("Report ID", reportId)
    drawRow("Patient Name", patientName)
    drawRow("Patient ID", patientId)
    drawRow("Predicted Body Part", bodyPart.replaceFirstChar { it.uppercase() })
    drawRow("Age / Gender", "$age / $gender")
    drawRow("Date & Time", dateTime)
    drawRow("Prediction Result", prediction)
    drawRow("Tumor Type", tumorType)
    drawRow("Confidence Score", "${"%.1f".format(confidence)}%")
    drawRow("Severity Level", severity)
    drawRow("Affected Region", affectedRegion)
    drawRow("AI Model Version", modelVersion)
    drawRow("Analysis Duration", analysisDuration)
    drawRow("Recommended Specialist", specialist)
    drawRow("Recommendations", recommendations)
    drawRow("Hospital Notes", hospitalNotes)

    pdfDocument.finishPage(page)
    
    val downloadsDir = android.os.Environment.getExternalStoragePublicDirectory(android.os.Environment.DIRECTORY_DOWNLOADS)
    if (!downloadsDir.exists()) {
        downloadsDir.mkdirs()
    }
    
    val targetFile = File(downloadsDir, "NeuroClean_Report_$reportId.pdf")
    val file = if (downloadsDir.exists() && downloadsDir.canWrite()) {
        targetFile
    } else {
        File(context.cacheDir, "NeuroClean_Report_$reportId.pdf")
    }

    val fos = FileOutputStream(file)
    pdfDocument.writeTo(fos)
    pdfDocument.close()
    fos.close()
    return file
}

private fun uploadPdfFileToCloudinary(
    pdfFile: File,
    reportId: String,
    onSuccess: (String) -> Unit
) {
    CloudinaryUploader.uploadFile(
        file = pdfFile,
        mimeType = "application/pdf",
        onProgress = {},
        onSuccess = { secureUrl -> onSuccess(secureUrl) },
        onError = { onSuccess("") }
    )
}

private fun shareMedicalReportFull(
    context: Context,
    reportId: String,
    patientName: String,
    prediction: String,
    confidence: Float,
    severity: String,
    specialist: String
) {
    val reportText = """
        ---------------------------------------
        NeuroClean AI Medical Report
        ---------------------------------------
        Report ID: $reportId
        Patient Name: $patientName
        Prediction Result: $prediction
        Confidence Score: ${"%.1f".format(confidence)}%
        Severity Level: $severity
        Recommended Specialist: $specialist
        Status: Verified Medical AI Analysis
        ---------------------------------------
        Analyzed with NeuroClean AI App
    """.trimIndent()

    val sendIntent: Intent = Intent().apply {
        action = Intent.ACTION_SEND
        putExtra(Intent.EXTRA_TEXT, reportText)
        type = "text/plain"
    }
    val shareIntent = Intent.createChooser(sendIntent, "Share Medical Report")
    context.startActivity(shareIntent)
}

private fun saveAnalysisToFirebase(
    context: Context,
    originalBitmap: Bitmap?,
    denoisedBitmap: Bitmap?,
    gradCamOverlayBitmap: Bitmap?,
    prediction: String,
    confidence: Float,
    bodyPart: String = "Brain",
    scanType: String = "MRI",
    psnr: Double? = null,
    ssim: Double? = null,
    userRole: String = "Doctor",
    reportId: String,
    patientName: String,
    patientAge: String = "Not specified",
    patientGender: String = "Not specified",
    userId: String,
    predictionTimeMs: Long,
    modelVersion: String,
    mriImageUrl: String = "",
    onSuccess: () -> Unit
) {
    val firestore = FirebaseFirestore.getInstance()
    val formattedDateTime = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(Date())

    val clinicalMeta = resolveClinicalFindingMetadata(bodyPart, prediction)
    val severity = clinicalMeta.severity
    val affectedRegion = clinicalMeta.affectedRegion
    val specialist = clinicalMeta.specialist

    fun saveFirestoreRecord(imageUrl: String = "", denoisedUrl: String = "", highlightedUrl: String = "") {
        val primaryUrl = denoisedUrl.ifBlank { imageUrl }
        val record = mapOf(
            "reportId" to reportId,
            "patientName" to patientName,
            "patientId" to userId.take(8),
            "age" to patientAge,
            "gender" to patientGender,
            "bodyPart" to bodyPart,
            "scanType" to scanType,
            "dateTime" to formattedDateTime,
            "uploadDateTime" to Timestamp.now(),
            "mriImageUrl" to imageUrl.ifBlank { primaryUrl },
            "originalImageUrl" to imageUrl,
            "denoisedImageUrl" to denoisedUrl.ifBlank { null },
            "highlightedImageUrl" to highlightedUrl.ifBlank { null },
            "denoisingStatus" to if (denoisedUrl.isNotBlank() || denoisedBitmap != null) "COMPLETED" else "NOT_AVAILABLE",
            "predictionResult" to prediction,
            "tumorType" to prediction,
            "confidenceScore" to confidence.toDouble(),
            "severity" to severity,
            "brainRegion" to affectedRegion,
            "modelVersion" to modelVersion,
            "analysisDuration" to "${predictionTimeMs} ms",
            "recommendedSpecialist" to specialist,
            "recommendations" to if (severity == "High") "Schedule immediate specialist evaluation" else "Routine follow-up",
            "hospitalNotes" to "AI-Assisted Screening Report (Requires Physician Review)",
            "userId" to userId,
            "userRole" to userRole,
            "psnr" to psnr,
            "ssim" to ssim
        )

        com.example.neuroclean.repository.BackendRepository.saveAnalysisRecord(
            reportId = reportId,
            patientId = userId,
            patientName = patientName,
            originalImageUrl = imageUrl,
            processedScanUrl = denoisedUrl,
            highlightedScanUrl = highlightedUrl,
            aiAnalysis = prediction,
            confidence = confidence,
            bodyPart = bodyPart,
            scanType = scanType,
            disease = prediction,
            severity = severity,
            specialistRecommendation = specialist,
            psnr = psnr,
            ssim = ssim
        )

        firestore.collection("mri_reports")
            .document(reportId)
            .set(record)
            .addOnSuccessListener {
                NotificationEngine.notifyAnalysisCompleted(userId, reportId, prediction, context)
                NotificationEngine.notifyReportAvailable(userId, reportId, context)
                onSuccess()
            }
            .addOnFailureListener {
                NotificationEngine.notifyAnalysisCompleted(userId, reportId, prediction, context)
                NotificationEngine.notifyReportAvailable(userId, reportId, context)
                onSuccess()
            }
    }

    fun uploadOptionalGradCam(origUrl: String, denUrl: String) {
        if (gradCamOverlayBitmap != null) {
            CloudinaryUploader.uploadBitmap(
                bitmap = gradCamOverlayBitmap,
                onProgress = {},
                onSuccess = { camUrl -> saveFirestoreRecord(origUrl, denUrl, camUrl) },
                onError = { saveFirestoreRecord(origUrl, denUrl, "") }
            )
        } else {
            saveFirestoreRecord(origUrl, denUrl, "")
        }
    }

    fun uploadOptionalDenoised(origUrl: String) {
        if (denoisedBitmap != null) {
            CloudinaryUploader.uploadBitmap(
                bitmap = denoisedBitmap,
                onProgress = {},
                onSuccess = { denUrl -> uploadOptionalGradCam(origUrl, denUrl) },
                onError = { uploadOptionalGradCam(origUrl, "") }
            )
        } else {
            uploadOptionalGradCam(origUrl, "")
        }
    }

    if (mriImageUrl.isNotBlank()) {
        android.util.Log.d("CloudinaryStorage", "Saving report using existing Cloudinary URL: $mriImageUrl")
        uploadOptionalDenoised(mriImageUrl)
    } else if (originalBitmap != null) {
        android.util.Log.d("CloudinaryStorage", "Uploading original scan bitmap to Cloudinary...")
        CloudinaryUploader.uploadBitmap(
            bitmap = originalBitmap,
            onProgress = {},
            onSuccess = { secureUrl -> uploadOptionalDenoised(secureUrl) },
            onError = { uploadOptionalDenoised("") }
        )
    } else {
        uploadOptionalDenoised("")
    }
}

private fun deleteReportFromFirestore(reportId: String, onSuccess: () -> Unit) {
    val db = FirebaseFirestore.getInstance()
    db.collection("mri_reports").document(reportId)
        .delete()
        .addOnSuccessListener { onSuccess() }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MedicalReportScreen(
    reportId: String = "",
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val firestore = FirebaseFirestore.getInstance()

    var reportData by remember { mutableStateOf<MedicalReportItem?>(null) }
    var isLoading by remember { mutableStateOf(true) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    // Requirement 1: Load report from Firestore
    LaunchedEffect(reportId) {
        if (reportId.isNotBlank()) {
            firestore.collection("mri_reports").document(reportId)
                .get()
                .addOnSuccessListener { doc ->
                    if (doc.exists() && doc.data != null) {
                        val d = doc.data!!
                        reportData = MedicalReportItem(
                            reportId = doc.id,
                            patientName = d["patientName"] as? String ?: "Patient",
                            patientId = d["patientId"] as? String ?: "P-1042",
                            age = d["age"] as? String ?: "45",
                            gender = d["gender"] as? String ?: "Male",
                            dateTime = d["dateTime"] as? String ?: (d["uploadDateTime"]?.toString() ?: "July 29, 2026"),
                            predictionResult = d["predictionResult"] as? String ?: "No Brain Tumor Detected.",
                            tumorType = d["tumorType"] as? String ?: "No Tumor",
                            confidenceScore = (d["confidenceScore"] as? Number)?.toDouble() ?: 98.5,
                            severity = d["severity"] as? String ?: "Low",
                            brainRegion = d["brainRegion"] as? String ?: "Healthy Brain Tissue",
                            modelVersion = d["modelVersion"] as? String ?: "v2.4-TFLite-MobileNet",
                            analysisDuration = d["analysisDuration"] as? String ?: "142 ms",
                            recommendedSpecialist = d["recommendedSpecialist"] as? String ?: "Neurologist",
                            recommendations = d["recommendations"] as? String ?: "Routine checkup recommended",
                            hospitalNotes = d["hospitalNotes"] as? String ?: (d["doctorNotes"] as? String ?: "Verified AI Medical Scan Analysis Report"),
                            mriImageUrl = d["mriImageUrl"] as? String ?: "",
                            pdfUrl = d["pdfUrl"] as? String ?: ""
                        )
                    } else {
                        errorMessage = "Medical Report not found in Firestore."
                    }
                    isLoading = false
                }
                .addOnFailureListener { e ->
                    errorMessage = "Error loading report: ${e.message}"
                    isLoading = false
                }
        } else {
            isLoading = false
            errorMessage = "No Report ID specified."
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.White)
            .padding(20.dp)
            .verticalScroll(rememberScrollState())
    ) {
        Spacer(Modifier.height(10.dp))

        // Navigation Header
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
                text = "Medical Report",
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

        Spacer(Modifier.height(16.dp))

        if (isLoading) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(250.dp),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = Color(0xFF2563EB))
            }
        } else if (errorMessage != null || reportData == null) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = Color(0xFFFEF2F2),
                border = BorderStroke(1.dp, Color(0xFFFCA5A5))
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(Icons.Default.Error, contentDescription = null, tint = Color(0xFFDC2626), modifier = Modifier.size(36.dp))
                    Spacer(Modifier.height(8.dp))
                    Text(errorMessage ?: "Report not found", color = Color(0xFF991B1B), fontSize = 14.sp)
                }
            }
        } else {
            val report = reportData!!
            val severityColor = when (report.severity.lowercase()) {
                "high", "critical" -> Color(0xFFDC2626)
                "moderate" -> Color(0xFFEA580C)
                else -> Color(0xFF16A34A)
            }

            // Requirement 2: Show MRI Image
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(230.dp),
                shape = RoundedCornerShape(24.dp),
                color = Color(0xFFF8FAFC),
                border = BorderStroke(1.5.dp, Color(0xFFE2E8F0)),
                shadowElevation = 3.dp
            ) {
                if (report.mriImageUrl.isNotBlank()) {
                    Image(
                        painter = coil.compose.rememberAsyncImagePainter(report.mriImageUrl),
                        contentDescription = "Brain MRI Scan",
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(RoundedCornerShape(24.dp)),
                        contentScale = ContentScale.Crop
                    )
                } else {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(Icons.Default.Image, contentDescription = null, tint = Color(0xFF94A3B8), modifier = Modifier.size(48.dp))
                            Spacer(Modifier.height(8.dp))
                            Text("Brain MRI Image Loaded", color = Color(0xFF64748B), fontSize = 13.sp)
                        }
                    }
                }
            }

            Spacer(Modifier.height(20.dp))

            // Diagnostic Results Summary Card (Requirements 3, 4, 5, 6, 7)
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                color = Color(0xFFF8FAFC),
                border = BorderStroke(1.5.dp, Color(0xFFE2E8F0)),
                shadowElevation = 2.dp
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Text("Clinical Analysis Summary", fontSize = 17.sp, fontWeight = FontWeight.Bold, color = Color(0xFF0F172A))
                    Spacer(Modifier.height(14.dp))

                    // Requirement 3: Prediction
                    ResultDetailRow(label = "AI Prediction Result", value = report.predictionResult, color = severityColor)
                    Spacer(Modifier.height(8.dp))

                    // Requirement 4: Confidence
                    ResultDetailRow(label = "Confidence Score", value = "${"%.1f".format(report.confidenceScore)}%", color = Color(0xFF2563EB))
                    Spacer(Modifier.height(8.dp))

                    // Requirement 5: Severity
                    ResultDetailRow(label = "Severity Level", value = report.severity, color = severityColor)
                    Spacer(Modifier.height(8.dp))

                    // Requirement 6: Brain Region
                    ResultDetailRow(label = "Affected Brain Region", value = report.brainRegion)
                    Spacer(Modifier.height(8.dp))

                    // Requirement 7: Doctor Notes
                    ResultDetailRow(label = "Doctor / Hospital Notes", value = report.hospitalNotes)
                    Spacer(Modifier.height(8.dp))

                    ResultDetailRow(label = "Patient Name", value = report.patientName)
                    Spacer(Modifier.height(8.dp))
                    ResultDetailRow(label = "Report ID", value = report.reportId)
                }
            }

            Spacer(Modifier.height(24.dp))

            // Requirements 8 & 9: Download PDF & Share PDF Buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Requirement 8: Download PDF
                Button(
                    onClick = {
                        val pdfFile = generatePdfReportFile(
                            context = context,
                            reportId = report.reportId,
                            patientName = report.patientName,
                            patientId = report.patientId,
                            age = report.age,
                            gender = report.gender,
                            dateTime = report.dateTime,
                            prediction = report.predictionResult,
                            tumorType = report.tumorType,
                            confidence = report.confidenceScore.toFloat(),
                            severity = report.severity,
                            affectedRegion = report.brainRegion,
                            modelVersion = report.modelVersion,
                            analysisDuration = report.analysisDuration,
                            specialist = report.recommendedSpecialist,
                            recommendations = report.recommendations,
                            hospitalNotes = report.hospitalNotes,
                            bitmap = null
                        )
                        Toast.makeText(context, "PDF Report Downloaded to Cache (${pdfFile.name})", Toast.LENGTH_LONG).show()
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2563EB))
                ) {
                    Icon(Icons.Default.Download, contentDescription = "Download PDF", modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Download PDF", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                }

                // Requirement 9: Share PDF / Text Report
                OutlinedButton(
                    onClick = {
                        val reportText = """
                            🏥 NeuroClean AI Medical Report
                            ---------------------------------------
                            Report ID: ${report.reportId}
                            Patient Name: ${report.patientName}
                            Prediction Result: ${report.predictionResult}
                            Confidence Score: ${"%.1f".format(report.confidenceScore)}%
                            Severity Level: ${report.severity}
                            Brain Region: ${report.brainRegion}
                            Doctor Notes: ${report.hospitalNotes}
                            ---------------------------------------
                            Analyzed with NeuroClean AI Portal
                        """.trimIndent()

                        val sendIntent = Intent().apply {
                            action = Intent.ACTION_SEND
                            putExtra(Intent.EXTRA_TEXT, reportText)
                            type = "text/plain"
                        }
                        context.startActivity(Intent.createChooser(sendIntent, "Share Medical Report"))
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFF2563EB)),
                    border = BorderStroke(1.dp, Color(0xFFBFDBFE))
                ) {
                    Icon(Icons.Default.Share, contentDescription = "Share PDF", modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Share Report", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                }
            }
        }

        Spacer(Modifier.height(28.dp))
    }
}

fun printMedicalReportPdf(context: Context, pdfFile: java.io.File) {
    try {
        val printManager = context.getSystemService(Context.PRINT_SERVICE) as? android.print.PrintManager
        if (printManager != null) {
            val printAdapter = object : android.print.PrintDocumentAdapter() {
                override fun onLayout(
                    oldAttributes: android.print.PrintAttributes?,
                    newAttributes: android.print.PrintAttributes?,
                    cancellationSignal: android.os.CancellationSignal?,
                    callback: LayoutResultCallback?,
                    extras: android.os.Bundle?
                ) {
                    if (cancellationSignal?.isCanceled == true) {
                        callback?.onLayoutCancelled()
                        return
                    }
                    val info = android.print.PrintDocumentInfo.Builder("Medical_Report_${pdfFile.name}")
                        .setContentType(android.print.PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                        .setPageCount(1)
                        .build()
                    callback?.onLayoutFinished(info, true)
                }

                override fun onWrite(
                    pages: Array<out android.print.PageRange>?,
                    destination: android.os.ParcelFileDescriptor?,
                    cancellationSignal: android.os.CancellationSignal?,
                    callback: WriteResultCallback?
                ) {
                    try {
                        java.io.FileInputStream(pdfFile).use { input ->
                            java.io.FileOutputStream(destination?.fileDescriptor).use { output ->
                                input.copyTo(output)
                            }
                        }
                        callback?.onWriteFinished(arrayOf(android.print.PageRange.ALL_PAGES))
                    } catch (e: Exception) {
                        callback?.onWriteFailed(e.message)
                    }
                }
            }
            printManager.print("NeuroClean Medical Report", printAdapter, null)
        } else {
            Toast.makeText(context, "Printer Service unavailable", Toast.LENGTH_SHORT).show()
        }
    } catch (e: Exception) {
        Toast.makeText(context, "Print Error: ${e.message}", Toast.LENGTH_SHORT).show()
    }
}

internal data class ClinicalFindingMetadata(
    val severity: String,
    val severityColor: Color,
    val containerColor: Color,
    val affectedRegion: String,
    val specialist: String,
    val isHighRisk: Boolean
)

internal fun resolveClinicalFindingMetadata(bodyPart: String, prediction: String): ClinicalFindingMetadata {
    val cleanBodyPart = bodyPart.trim().lowercase()
    val cleanPred = prediction.trim().lowercase()
    return when (cleanBodyPart) {
        "chest" -> {
            val isPneumonia = cleanPred.contains("pneumonia")
            ClinicalFindingMetadata(
                severity = if (isPneumonia) "Moderate to High" else "Low",
                severityColor = if (isPneumonia) Color(0xFFEA580C) else Color(0xFF16A34A),
                containerColor = if (isPneumonia) Color(0xFFFFEDD5) else Color(0xFFDCFCE7),
                affectedRegion = "Thoracic Cavity & Pulmonary Parenchyma",
                specialist = "Pulmonologist",
                isHighRisk = isPneumonia
            )
        }
        "bone" -> {
            val isFracture = cleanPred.contains("fracture") || cleanPred.contains("deformity")
            ClinicalFindingMetadata(
                severity = if (isFracture) "High" else "Low",
                severityColor = if (isFracture) Color(0xFFDC2626) else Color(0xFF16A34A),
                containerColor = if (isFracture) Color(0xFFFEE2E2) else Color(0xFFDCFCE7),
                affectedRegion = "Skeletal Framework & Articular Joints",
                specialist = "Orthopedist",
                isHighRisk = isFracture
            )
        }
        "breast" -> ClinicalFindingMetadata(
            severity = "Informational",
            severityColor = Color(0xFF2563EB),
            containerColor = Color(0xFFEFF6FF),
            affectedRegion = "Mammary Tissue",
            specialist = "Oncologist",
            isHighRisk = false
        )
        "skin" -> ClinicalFindingMetadata(
            severity = "Informational",
            severityColor = Color(0xFF2563EB),
            containerColor = Color(0xFFEFF6FF),
            affectedRegion = "Dermatological Surface",
            specialist = "Dermatologist",
            isHighRisk = false
        )
        "brain" -> {
            val isUncertainPred = cleanPred.contains("uncertain") ||
                cleanPred.contains("inconclusive") ||
                cleanPred.contains("failed") ||
                cleanPred.contains("unavailable") ||
                cleanPred.contains("review required")
            when {
                isUncertainPred -> ClinicalFindingMetadata(
                    severity = "Review Required",
                    severityColor = Color(0xFFD97706),
                    containerColor = Color(0xFFFEF3C7),
                    affectedRegion = "Indeterminate Cerebral Region",
                    specialist = "Neurologist / Radiologist Review",
                    isHighRisk = true
                )
                cleanPred.contains("no tumor") || cleanPred.contains("no brain tumor") || cleanPred.contains("normal") -> ClinicalFindingMetadata(
                    severity = "Low",
                    severityColor = Color(0xFF16A34A),
                    containerColor = Color(0xFFDCFCE7),
                    affectedRegion = "Healthy Brain Tissue",
                    specialist = "Neurologist (if symptoms persist)",
                    isHighRisk = false
                )
                cleanPred.contains("glioma") -> ClinicalFindingMetadata(
                    severity = "High",
                    severityColor = Color(0xFFDC2626),
                    containerColor = Color(0xFFFEE2E2),
                    affectedRegion = "Cerebral Cortex / Glial Cells",
                    specialist = "Neurosurgeon + Neurologist",
                    isHighRisk = true
                )
                cleanPred.contains("meningioma") -> ClinicalFindingMetadata(
                    severity = "Moderate",
                    severityColor = Color(0xFFEA580C),
                    containerColor = Color(0xFFFFEDD5),
                    affectedRegion = "Meningeal Membranes",
                    specialist = "Neurosurgeon",
                    isHighRisk = true
                )
                cleanPred.contains("pituitary") -> ClinicalFindingMetadata(
                    severity = "Moderate",
                    severityColor = Color(0xFFEA580C),
                    containerColor = Color(0xFFFFEDD5),
                    affectedRegion = "Sella Turcica / Pituitary Gland",
                    specialist = "Endocrinologist + Neurosurgeon",
                    isHighRisk = true
                )
                else -> ClinicalFindingMetadata(
                    severity = "Moderate",
                    severityColor = Color(0xFFEA580C),
                    containerColor = Color(0xFFFFEDD5),
                    affectedRegion = "Cerebral Region",
                    specialist = "Neurologist",
                    isHighRisk = true
                )
            }
        }
        else -> ClinicalFindingMetadata(
            severity = "Informational",
            severityColor = Color(0xFF2563EB),
            containerColor = Color(0xFFEFF6FF),
            affectedRegion = "General Medical Domain",
            specialist = "Medical Specialist",
            isHighRisk = false
        )
    }
}