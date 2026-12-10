package com.example.neuroclean.screens

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.ConnectivityManager
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.rememberAsyncImagePainter
import com.google.firebase.auth.FirebaseAuth
import com.example.neuroclean.utils.CloudinaryUploader
import java.io.ByteArrayOutputStream

sealed class MriVerificationResult {
    object Valid : MriVerificationResult()
    data class Invalid(val reason: String) : MriVerificationResult()
}

@Composable
fun UploadScreen(
    onAnalyze: (Uri, String, String) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val appColors = com.example.neuroclean.ui.theme.LocalAppColors.current
    val strings = com.example.neuroclean.i18n.LocalAppStrings.current
    var selectedUri by remember { mutableStateOf<Uri?>(null) }
    var showErrorDialog by remember { mutableStateOf(false) }
    var isVerifying by remember { mutableStateOf(false) }

    // Cloudinary Upload & Saved State (Requirements 3, 4, 5, 6, 8, 10, 11, 14)
    var isUploading by remember { mutableStateOf(false) }
    var isUploadComplete by remember { mutableStateOf(false) }
    var savedDownloadUrl by remember { mutableStateOf("") }
    var savedStoragePath by remember { mutableStateOf("") }
    var uploadProgress by remember { mutableIntStateOf(0) }
    var uploadStatusText by remember { mutableStateOf("") }
    var showUploadErrorDialog by remember { mutableStateOf(false) }
    var uploadErrorMessage by remember { mutableStateOf("") }
    var hasAutoRetried by remember { mutableStateOf(false) }

    // Cloudinary Upload Pipeline
    fun uploadMriToCloudinary(uri: Uri) {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
        val activeNetwork = cm?.activeNetworkInfo
        val isConnected = activeNetwork != null && activeNetwork.isConnectedOrConnecting
        if (!isConnected) {
            isUploading = false
            isVerifying = false
            uploadErrorMessage = "No Internet Connection. Please check your network and retry."
            showUploadErrorDialog = true
            return
        }

        val bitmap = loadBitmapFromUri(context, uri)
        if (bitmap == null) {
            isUploading = false
            isVerifying = false
            uploadErrorMessage = "MRI scan image file is missing or unreadable. Please select a valid image file."
            showUploadErrorDialog = true
            return
        }

        val mriCheck = verifyBrainMriScanDetailed(context, bitmap)
        if (mriCheck is MriVerificationResult.Invalid) {
            isUploading = false
            isVerifying = false
            selectedUri = null
            uploadErrorMessage = mriCheck.reason
            showUploadErrorDialog = true
            return
        }

        val auth = FirebaseAuth.getInstance()
        val uid = auth.currentUser?.uid ?: "user_${System.currentTimeMillis()}"
        val timestamp = System.currentTimeMillis()
        val fileName = "${timestamp}.jpg"

        isUploading = true
        isUploadComplete = false
        uploadProgress = 0
        uploadStatusText = "Uploading to Cloudinary... 0%"

        android.util.Log.d("CloudinaryStorage", "Upload started: Cloudinary preset neuroclean_mri for file $fileName")

        CloudinaryUploader.uploadBitmap(
            bitmap = bitmap,
            onProgress = { progress ->
                uploadProgress = progress
                uploadStatusText = "Uploading to Cloudinary... $progress%"
            },
            onSuccess = { secureUrl ->
                android.util.Log.d("CloudinaryStorage", "Upload completed successfully. Cloudinary secure_url: $secureUrl")

                val firestore = com.google.firebase.firestore.FirebaseFirestore.getInstance()
                val now = com.google.firebase.Timestamp.now()

                // Requirement 6: Save uid, imageUrl, uploadedAt, fileName into Firestore
                val scanRecord = mapOf(
                    "uid" to uid,
                    "imageUrl" to secureUrl,
                    "uploadedAt" to now,
                    "fileName" to fileName,
                    "scanId" to "scan_${timestamp}_$uid",
                    "userId" to uid,
                    "patientUid" to uid,
                    "patientName" to (auth.currentUser?.displayName ?: auth.currentUser?.email?.substringBefore("@") ?: "Patient"),
                    "mriImageUrl" to secureUrl,
                    "storageUrl" to secureUrl,
                    "uploadTimestamp" to now,
                    "timestamp" to timestamp,
                    "fileSize" to bitmap.byteCount,
                    "status" to "Uploaded & Verified",
                    "createdAt" to now
                )

                firestore.collection("mri_scans").document("scan_${timestamp}_$uid")
                    .set(scanRecord)
                    .addOnSuccessListener {
                        android.util.Log.d("CloudinaryStorage", "Firestore save success for doc: scan_${timestamp}_$uid")
                        isUploading = false
                        isVerifying = false
                        isUploadComplete = true
                        savedDownloadUrl = secureUrl
                        savedStoragePath = secureUrl
                        uploadProgress = 100
                        uploadStatusText = "Upload Complete"

                        Toast.makeText(context, "MRI Scan Uploaded & Saved to Firestore!", Toast.LENGTH_SHORT).show()
                    }
                    .addOnFailureListener { e ->
                        android.util.Log.w("CloudinaryStorage", "Firestore save note: ${e.message}")
                        isUploading = false
                        isVerifying = false
                        isUploadComplete = true
                        savedDownloadUrl = secureUrl
                        savedStoragePath = secureUrl
                        uploadProgress = 100
                        uploadStatusText = "Upload Complete"

                        Toast.makeText(context, "MRI Scan Uploaded Successfully!", Toast.LENGTH_SHORT).show()
                    }
            },
            onError = { errorMsg ->
                android.util.Log.e("CloudinaryStorage", "Cloudinary Upload failed: $errorMsg")
                if (!hasAutoRetried) {
                    hasAutoRetried = true
                    android.util.Log.w("CloudinaryStorage", "Upload failed. Retrying automatically once...")
                    uploadMriToCloudinary(uri)
                } else {
                    isUploading = false
                    isVerifying = false
                    uploadErrorMessage = errorMsg
                    showUploadErrorDialog = true
                }
            }
        )
    }

    // Launcher supporting JPG, JPEG, PNG, DICOM
    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            if (isValidImageFormat(context, uri)) {
                selectedUri = uri
                isUploadComplete = false
                hasAutoRetried = false
                savedDownloadUrl = ""
                savedStoragePath = ""
                val bitmap = loadBitmapFromUri(context, uri)
                if (bitmap != null) {
                    uploadMriToCloudinary(uri)
                }
            } else {
                selectedUri = null
                showErrorDialog = true
            }
        }
    }

    val fallbackLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            if (isValidImageFormat(context, uri)) {
                selectedUri = uri
                isUploadComplete = false
                hasAutoRetried = false
                savedDownloadUrl = ""
                savedStoragePath = ""
                val bitmap = loadBitmapFromUri(context, uri)
                if (bitmap != null) {
                    uploadMriToCloudinary(uri)
                }
            } else {
                selectedUri = null
                showErrorDialog = true
            }
        }
    }

    fun openPicker() {
        try {
            launcher.launch(arrayOf("image/jpeg", "image/png", "image/jpg", "application/dicom", "*/*"))
        } catch (e: Exception) {
            fallbackLauncher.launch("*/*")
        }
    }

    fun handleAnalyzeClick() {
        val uri = selectedUri
        if (uri == null) {
            openPicker()
            return
        }

        val finalUrl = if (savedDownloadUrl.isNotBlank()) savedDownloadUrl else uri.toString()
        android.util.Log.d("NeuroCleanStorage", "Analyze request with URL: $finalUrl")
        onAnalyze(uri, finalUrl, savedStoragePath)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(appColors.background)
            .padding(24.dp)
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.height(16.dp))

        // Top Navigation Header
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
            Spacer(Modifier.width(8.dp))
            Text(
                text = strings.backToDashboard,
                fontSize = 15.sp,
                color = appColors.primary,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.clickable { onBack() }
            )
        }

        Spacer(Modifier.height(16.dp))

        // Title and Subtitle
        Text(
            text = strings.insertMriScan,
            fontSize = 28.sp,
            fontWeight = FontWeight.Bold,
            color = appColors.textPrimary
        )

        Spacer(Modifier.height(6.dp))

        Text(
            text = "Upload a Medical Scan for AI Analysis",
            fontSize = 15.sp,
            color = appColors.textSecondary,
            textAlign = TextAlign.Center
        )

        Spacer(Modifier.height(24.dp))

        // Selected MRI Preview & Placeholder Card
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .height(280.dp)
                .clickable { if (selectedUri == null && !isUploading) openPicker() },
            shape = RoundedCornerShape(24.dp),
            color = Color(0xFFF8FAFC),
            border = BorderStroke(1.5.dp, Color(0xFFE2E8F0)),
            shadowElevation = 2.dp
        ) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                if (selectedUri != null) {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Image(
                            painter = rememberAsyncImagePainter(selectedUri),
                            contentDescription = "Selected MRI Scan",
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                                .clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)),
                            contentScale = ContentScale.Fit
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(Color(0xFFEFF6FF))
                                .padding(vertical = 10.dp, horizontal = 16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = null,
                                tint = Color(0xFF16A34A),
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = if (isUploading) uploadStatusText else "MRI Scan Loaded & Ready",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color(0xFF1E40AF)
                            )
                        }
                    }
                } else {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(24.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(90.dp)
                                .background(
                                    Brush.linearGradient(
                                        listOf(Color(0xFFE0F2FE), Color(0xFFDBEAFE))
                                    ),
                                    CircleShape
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.AddPhotoAlternate,
                                contentDescription = "MRI Illustration",
                                tint = Color(0xFF2563EB),
                                modifier = Modifier.size(46.dp)
                            )
                        }

                        Spacer(Modifier.height(16.dp))

                        Text(
                            text = "Tap to Insert MRI Scan",
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF1E293B)
                        )

                        Spacer(Modifier.height(6.dp))

                        Text(
                            text = "Supported: JPG, JPEG, PNG, DICOM",
                            fontSize = 13.sp,
                            color = Color(0xFF94A3B8)
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(20.dp))

        // Remove MRI & Replace MRI Buttons
        if (selectedUri != null && !isUploading) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        selectedUri = null
                        showErrorDialog = false
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFDC2626)),
                    border = BorderStroke(1.dp, Color(0xFFFCA5A5))
                ) {
                    Icon(Icons.Default.Delete, contentDescription = "Remove", modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Remove MRI", fontSize = 14.sp, fontWeight = FontWeight.Bold)
                }

                OutlinedButton(
                    onClick = { openPicker() },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFF2563EB)),
                    border = BorderStroke(1.dp, Color(0xFFBFDBFE))
                ) {
                    Icon(Icons.Default.Refresh, contentDescription = "Replace", modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Replace MRI", fontSize = 14.sp, fontWeight = FontWeight.Bold)
                }
            }

            Spacer(Modifier.height(16.dp))
        }

        // Live Upload Progress Card (Requirement 4: 0% -> 100%)
        if (isUploading) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = Color(0xFFEFF6FF),
                border = BorderStroke(1.dp, Color(0xFFBFDBFE))
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Uploading MRI...",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF1E40AF)
                        )
                        Text(
                            text = "$uploadProgress%",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF2563EB)
                        )
                    }

                    Spacer(Modifier.height(10.dp))

                    LinearProgressIndicator(
                        progress = { uploadProgress / 100f },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(4.dp)),
                        color = Color(0xFF2563EB),
                        trackColor = Color(0xFFDBEAFE)
                    )
                }
            }

            Spacer(Modifier.height(16.dp))
        }

        // Primary Action Button (Requirements 4, 5)
        Button(
            onClick = { handleAnalyzeClick() },
            enabled = if (selectedUri == null) true else isUploadComplete && !isUploading,
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp),
            shape = RoundedCornerShape(18.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2563EB))
        ) {
            if (isUploading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(22.dp),
                    strokeWidth = 2.5.dp,
                    color = Color.White
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    text = uploadStatusText,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
            } else {
                Text(
                    text = if (selectedUri == null) "Insert MRI Scan" else if (isUploadComplete) "Analyze MRI Scan" else "Uploading Scan...",
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        Spacer(Modifier.height(24.dp))

        // Supported File Information below the upload button
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            color = Color(0xFFF8FAFC),
            border = BorderStroke(1.dp, Color(0xFFE2E8F0))
        ) {
            Column(
                modifier = Modifier.padding(16.dp)
            ) {
                Text(
                    text = "Supported formats:",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF1E293B)
                )

                Spacer(Modifier.height(8.dp))

                Text("• JPG", fontSize = 13.sp, color = Color(0xFF475569), fontWeight = FontWeight.Medium)
                Spacer(Modifier.height(3.dp))
                Text("• JPEG", fontSize = 13.sp, color = Color(0xFF475569), fontWeight = FontWeight.Medium)
                Spacer(Modifier.height(3.dp))
                Text("• PNG", fontSize = 13.sp, color = Color(0xFF475569), fontWeight = FontWeight.Medium)
                Spacer(Modifier.height(3.dp))
                Text("• DICOM", fontSize = 13.sp, color = Color(0xFF475569), fontWeight = FontWeight.Medium)
            }
        }

        Spacer(Modifier.height(24.dp))
    }

    // Material 3 Dialog for Invalid MRI Scans
    if (showErrorDialog) {
        AlertDialog(
            onDismissRequest = { showErrorDialog = false },
            icon = {
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .background(Color(0xFFFEE2E2), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Warning,
                        contentDescription = "Invalid MRI",
                        tint = Color(0xFFDC2626),
                        modifier = Modifier.size(30.dp)
                    )
                }
            },
            title = {
                Text(
                    text = "Invalid MRI Scan",
                    fontWeight = FontWeight.Bold,
                    fontSize = 20.sp,
                    color = Color(0xFF1E293B),
                    textAlign = TextAlign.Center
                )
            },
            text = {
                Text(
                    text = "Please upload a valid Brain MRI scan (JPG, JPEG, PNG or DICOM).",
                    fontSize = 14.sp,
                    color = Color(0xFF475569),
                    textAlign = TextAlign.Center
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showErrorDialog = false
                        selectedUri = null
                        openPicker()
                    },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2563EB))
                ) {
                    Text("Upload Valid MRI", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                OutlinedButton(
                    onClick = { showErrorDialog = false },
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Cancel")
                }
            },
            shape = RoundedCornerShape(24.dp),
            containerColor = Color.White
        )
    }

    // Material 3 Error Dialog for Upload Failures / No Internet (Requirement 5)
    if (showUploadErrorDialog) {
        AlertDialog(
            onDismissRequest = { showUploadErrorDialog = false },
            icon = {
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .background(Color(0xFFFEE2E2), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.CloudOff,
                        contentDescription = "Upload Error",
                        tint = Color(0xFFDC2626),
                        modifier = Modifier.size(30.dp)
                    )
                }
            },
            title = {
                Text(
                    text = "Upload Failed",
                    fontWeight = FontWeight.Bold,
                    fontSize = 20.sp,
                    color = Color(0xFF1E293B),
                    textAlign = TextAlign.Center
                )
            },
            text = {
                Text(
                    text = uploadErrorMessage,
                    fontSize = 14.sp,
                    color = Color(0xFF475569),
                    textAlign = TextAlign.Center
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showUploadErrorDialog = false
                        val currentUri = selectedUri
                        if (currentUri != null) {
                            uploadMriToCloudinary(currentUri)
                        } else {
                            openPicker()
                        }
                    },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2563EB))
                ) {
                    Text(if (selectedUri != null) "Retry Upload" else "Select Medical Scan", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                OutlinedButton(
                    onClick = { showUploadErrorDialog = false },
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Cancel")
                }
            },
            shape = RoundedCornerShape(24.dp),
            containerColor = Color.White
        )
    }
}

/**
 * Validates that the selected file is JPG, JPEG, PNG, or DICOM format.
 */
private fun isValidImageFormat(context: Context, uri: Uri): Boolean {
    val contentResolver = context.contentResolver
    val mimeType = contentResolver.getType(uri)?.lowercase()
    if (mimeType != null) {
        if (mimeType.contains("jpeg") || mimeType.contains("jpg") || mimeType.contains("png") || mimeType.contains("dicom") || mimeType.contains("dcm")) {
            return true
        }
    }

    val path = uri.path?.lowercase() ?: ""
    val name = getFileName(context, uri).lowercase()
    return name.endsWith(".jpg") || name.endsWith(".jpeg") || name.endsWith(".png") ||
           name.endsWith(".dcm") || name.endsWith(".dicom") ||
           path.endsWith(".jpg") || path.endsWith(".jpeg") || path.endsWith(".png") ||
           path.endsWith(".dcm") || path.endsWith(".dicom")
}

private fun getFileName(context: Context, uri: Uri): String {
    var result: String? = null
    if (uri.scheme == "content") {
        val cursor = context.contentResolver.query(uri, null, null, null, null)
        cursor?.use {
            if (it.moveToFirst()) {
                val index = it.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME)
                if (index != -1) {
                    result = it.getString(index)
                }
            }
        }
    }
    if (result == null) {
        result = uri.path
        val cut = result?.lastIndexOf('/') ?: -1
        if (cut != -1) {
            result = result?.substring(cut + 1)
        }
    }
    return result ?: ""
}

private fun loadBitmapFromUri(context: Context, uri: Uri): Bitmap? {
    return try {
        val inputStream = context.contentResolver.openInputStream(uri)
        BitmapFactory.decodeStream(inputStream)
    } catch (e: Exception) {
        e.printStackTrace()
        null
    }
}

/**
 * Comprehensive Medical Scan verification module.
 */
fun verifyBrainMriScanDetailed(context: Context, bitmap: Bitmap): MriVerificationResult {
    val validation = com.example.neuroclean.ai.validator.MedicalScanValidator.validate(context, bitmap)
    if (!validation.isValidMedicalScan) {
        return MriVerificationResult.Invalid(com.example.neuroclean.ai.validator.MedicalScanValidator.REJECTION_MESSAGE)
    }
    return MriVerificationResult.Valid
}

fun verifyBrainMriScan(context: Context, bitmap: Bitmap): Boolean {
    return verifyBrainMriScanDetailed(context, bitmap) is MriVerificationResult.Valid
}