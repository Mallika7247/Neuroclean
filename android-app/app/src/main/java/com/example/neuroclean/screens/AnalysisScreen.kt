package com.example.neuroclean.screens

import android.graphics.Bitmap
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.neuroclean.utils.loadBitmapFromUri
import com.example.neuroclean.utils.calculatePSNR
import com.example.neuroclean.utils.calculateSSIM
import kotlinx.coroutines.delay

enum class StepState { PENDING, IN_PROGRESS, COMPLETED }

@Composable
fun AnalysisScreen(
    selectedImageUri: Uri?,
    mriImageUrl: String = "",
    storagePath: String = "",
    onFinished: (Bitmap?, Bitmap?, Double?, Double?, String, Float, String, Float) -> Unit,
    onVerificationFailed: () -> Unit = {}
) {
    val context = LocalContext.current
    var isAnalyzing by remember { mutableStateOf(true) }
    var currentProgress by remember { mutableFloatStateOf(0f) }
    var statusMessage by remember { mutableStateOf("Preparing AI Model...") }

    var step1State by remember { mutableStateOf(StepState.IN_PROGRESS) }
    var step2State by remember { mutableStateOf(StepState.PENDING) }
    var step3State by remember { mutableStateOf(StepState.PENDING) }
    var step4State by remember { mutableStateOf(StepState.PENDING) }
    var step5State by remember { mutableStateOf(StepState.PENDING) }

    var step2Title by remember { mutableStateOf("Body Part Classification") }
    var step3Title by remember { mutableStateOf("Disease Analysis") }

    // Intercept back button to prevent users from leaving while analysis is running (Requirement 6)
    BackHandler(enabled = isAnalyzing) {
        Toast.makeText(context, "AI Analysis in progress. Please wait...", Toast.LENGTH_SHORT).show()
    }

    // Pulse / Rotate animation for medical scanner
    val infiniteTransition = rememberInfiniteTransition(label = "pulse")
    val rotationAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(2000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "rotation"
    )

    LaunchedEffect(selectedImageUri) {
        android.util.Log.d("NeuroCleanStorage", "Analysis request for path: $storagePath | Download URL: $mriImageUrl")

        if (selectedImageUri == null) {
            Toast.makeText(context, "MRI scan image file is missing or unreadable. Please select an MRI scan image.", Toast.LENGTH_SHORT).show()
            onVerificationFailed()
            return@LaunchedEffect
        }

        val original = loadBitmapFromUri(context, selectedImageUri)
        if (original == null) {
            Toast.makeText(context, "Failed to load MRI image", Toast.LENGTH_SHORT).show()
            onVerificationFailed()
            return@LaunchedEffect
        }

        // Step 1: Detect Scan Type (0% -> 20%)
        statusMessage = "Detecting Scan Type..."
        currentProgress = 0.10f
        delay(400)

        val scanType = com.example.neuroclean.ai.scantype.ScanTypeDetector.detect(original)
        currentProgress = 0.20f
        step1State = StepState.COMPLETED
        step2State = StepState.IN_PROGRESS

        // Step 2: Detect Body Part & Validate Medical Scan
        statusMessage = "Running TFLite Body Part Classification & Validation..."
        delay(400)

        val validation = com.example.neuroclean.ai.validator.MedicalScanValidator.validate(context, original)
        val bodyPart = validation.detectedBodyPart
        val bodyPartConfidence = validation.confidence
        
        // Requirement C: Image Validation - reject if invalid medical scan
        if (!validation.isValidMedicalScan) {
            Toast.makeText(context, "Unsupported or unclear medical image", Toast.LENGTH_LONG).show()
            onVerificationFailed()
            return@LaunchedEffect
        }

        statusMessage = "TFLite Body Part Detected: ${bodyPart.displayName} (${String.format(java.util.Locale.US, "%.1f", bodyPartConfidence)}%)"
        step2Title = "${bodyPart.displayName} Classification"
        step3Title = "${bodyPart.displayName} Disease Analysis"
        delay(500)
        currentProgress = 0.45f
        step2State = StepState.COMPLETED
        step3State = StepState.IN_PROGRESS

        // Step 3: AIManager.findModel() & Execution (45% -> 70%)
        statusMessage = "Routing to AI Model for ${bodyPart.displayName} (${scanType.displayName})..."
        delay(600)

        val executionResult = com.example.neuroclean.ai.manager.AIManager.analyze(context, scanType, bodyPart, selectedImageUri)

        if (executionResult is com.example.neuroclean.ai.manager.MedicalAnalysisExecutionResult.Unsupported) {
            Toast.makeText(context, "This scan type is currently unsupported.", Toast.LENGTH_LONG).show()
            onVerificationFailed()
            return@LaunchedEffect
        }

        val successResult = executionResult as com.example.neuroclean.ai.manager.MedicalAnalysisExecutionResult.Success
        val analysisResult = successResult.result

        // Requirement C: Execute autoencoder.tflite for denoising across all valid medical scans asynchronously
        val (denoised, calculatedPsnr, calculatedSsim) = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) {
            val denoiser = com.example.neuroclean.ai.denoising.TFliteMriDenoiser()
            val denoisedResult: Bitmap? = denoiser.denoise(context, original)
            val psnrVal = if (denoisedResult != null) calculatePSNR(original, denoisedResult) else null
            val ssimVal = if (denoisedResult != null) calculateSSIM(original, denoisedResult) else null
            Triple(denoisedResult, psnrVal, ssimVal)
        }

        currentProgress = 0.70f
        step3State = StepState.COMPLETED
        step4State = StepState.IN_PROGRESS

        // Step 4: Confidence Score Calculation (70% -> 88%)
        statusMessage = "Calculating Confidence (${analysisResult.modelUsed})..."
        delay(500)
        currentProgress = 0.88f
        step4State = StepState.COMPLETED
        step5State = StepState.IN_PROGRESS

        // Step 5: Medical Report Generation (88% -> 100%)
        statusMessage = "Generating Medical Report..."
        delay(600)
        currentProgress = 1.00f
        step5State = StepState.COMPLETED

        delay(400)
        isAnalyzing = false
        onFinished(
            original,
            denoised,
            calculatedPsnr,
            calculatedSsim,
            analysisResult.diseaseName,
            analysisResult.confidence,
            bodyPart.displayName,
            bodyPartConfidence
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.White)
            .padding(24.dp)
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.height(24.dp))

        // Header Title
        Text(
            text = "AI MRI Analysis",
            fontSize = 28.sp,
            fontWeight = FontWeight.Bold,
            color = Color(0xFF0F172A)
        )

        Spacer(Modifier.height(4.dp))

        Text(
            text = "Deep Neural Network Tumor Diagnostics",
            fontSize = 14.sp,
            color = Color(0xFF64748B)
        )

        Spacer(Modifier.height(30.dp))

        // Medical Loading Scanner Component (Requirement 2)
        Box(
            modifier = Modifier.size(160.dp),
            contentAlignment = Alignment.Center
        ) {
            // Rotating Outer Gradient Ring
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .rotate(rotationAngle)
                    .background(
                        Brush.sweepGradient(
                            listOf(
                                Color(0xFF2563EB),
                                Color(0xFF22D3EE),
                                Color(0xFF38BDF8),
                                Color(0xFF2563EB)
                            )
                        ),
                        CircleShape
                    )
            )

            // Inner White Card
            Surface(
                modifier = Modifier.size(144.dp),
                shape = CircleShape,
                color = Color.White,
                shadowElevation = 4.dp
            ) {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Psychology,
                        contentDescription = "AI Scanner",
                        tint = Color(0xFF2563EB),
                        modifier = Modifier.size(38.dp)
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "${(currentProgress * 100).toInt()}%",
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF0F172A)
                    )
                }
            }
        }

        Spacer(Modifier.height(24.dp))

        // Status Message Display (Requirement 5)
        Text(
            text = statusMessage,
            fontSize = 17.sp,
            fontWeight = FontWeight.Bold,
            color = Color(0xFF2563EB),
            textAlign = TextAlign.Center
        )

        Spacer(Modifier.height(14.dp))

        // Live Progress Indicator Bar (Requirement 4)
        LinearProgressIndicator(
            progress = { currentProgress },
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp),
            color = Color(0xFF2563EB),
            trackColor = Color(0xFFE2E8F0)
        )

        Spacer(Modifier.height(30.dp))

        // Analysis Steps Card (Requirement 3)
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            color = Color(0xFFF8FAFC),
            border = BorderStroke(1.dp, Color(0xFFE2E8F0))
        ) {
            Column(
                modifier = Modifier.padding(20.dp)
            ) {
                Text(
                    text = "Diagnostic Pipeline",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF1E293B)
                )

                Spacer(Modifier.height(14.dp))

                AnalysisStepRow(title = "Medical Scan Validation", state = step1State)
                Spacer(Modifier.height(10.dp))
                AnalysisStepRow(title = step2Title, state = step2State)
                Spacer(Modifier.height(10.dp))
                AnalysisStepRow(title = step3Title, state = step3State)
                Spacer(Modifier.height(10.dp))
                AnalysisStepRow(title = "Confidence Score Calculation", state = step4State)
                Spacer(Modifier.height(10.dp))
                AnalysisStepRow(title = "Report Generation", state = step5State)
            }
        }

        Spacer(Modifier.height(24.dp))

        // Lock notice (Requirement 6)
        Row(
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.Lock,
                contentDescription = null,
                tint = Color(0xFF64748B),
                modifier = Modifier.size(16.dp)
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = "Analysis locked until completion",
                fontSize = 12.sp,
                color = Color(0xFF64748B)
            )
        }

        Spacer(Modifier.height(20.dp))
    }
}

@Composable
fun AnalysisStepRow(title: String, state: StepState) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        when (state) {
            StepState.COMPLETED -> {
                Icon(
                    imageVector = Icons.Default.CheckCircle,
                    contentDescription = "Completed",
                    tint = Color(0xFF16A34A),
                    modifier = Modifier.size(22.dp)
                )
                Spacer(Modifier.width(12.dp))
                Text(
                    text = title,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF1E293B)
                )
            }
            StepState.IN_PROGRESS -> {
                CircularProgressIndicator(
                    modifier = Modifier.size(20.dp),
                    strokeWidth = 2.5.dp,
                    color = Color(0xFF2563EB)
                )
                Spacer(Modifier.width(12.dp))
                Text(
                    text = title,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF2563EB)
                )
            }
            StepState.PENDING -> {
                Box(
                    modifier = Modifier
                        .size(20.dp)
                        .background(Color(0xFFCBD5E1), CircleShape)
                )
                Spacer(Modifier.width(12.dp))
                Text(
                    text = title,
                    fontSize = 14.sp,
                    color = Color(0xFF94A3B8)
                )
            }
        }
    }
}
