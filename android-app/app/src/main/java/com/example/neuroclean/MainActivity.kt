package com.example.neuroclean

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import coil.compose.rememberAsyncImagePainter
import kotlinx.coroutines.delay
import java.io.FileInputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.channels.FileChannel
import java.nio.MappedByteBuffer
import com.example.neuroclean.ui.theme.NeuroCleanTheme
import com.example.neuroclean.ui.theme.LocalAppColors
import android.content.Context
import com.example.neuroclean.screens.ProfileScreen
import com.example.neuroclean.screens.WelcomeScreen
import com.example.neuroclean.screens.NotificationScreen
import com.example.neuroclean.screens.FeedbackScreen
import com.example.neuroclean.screens.HelpCenterScreen
import com.example.neuroclean.screens.SettingsScreen
import com.example.neuroclean.screens.LoginScreen
import com.example.neuroclean.screens.RegisterScreen
import com.example.neuroclean.screens.UploadScreen
import com.example.neuroclean.screens.ScanVerificationScreen
import com.example.neuroclean.screens.AnalysisScreen
import com.example.neuroclean.screens.ResultScreen
import com.example.neuroclean.screens.ScanComparisonScreen
import com.example.neuroclean.screens.MedicalTimelineScreen
import com.example.neuroclean.screens.MedicineTrackerScreen
import com.example.neuroclean.screens.RecoveryTrackingScreen
import com.example.neuroclean.model.Doctor
import com.example.neuroclean.screens.NearbySpecialistsScreen
import com.example.neuroclean.screens.BookAppointmentScreen
import com.example.neuroclean.screens.AppointmentHistoryScreen
import com.example.neuroclean.screens.HistoryScreen
import com.example.neuroclean.screens.MedicalReportScreen
import com.example.neuroclean.screens.DoctorDashboardScreen
import com.example.neuroclean.screens.DoctorAppointmentsScreen
import com.example.neuroclean.screens.PatientDashboardScreen
import com.example.neuroclean.screens.AdminDashboardScreen
import com.example.neuroclean.screens.MriVerificationResult
import com.example.neuroclean.screens.verifyBrainMriScanDetailed
import com.example.neuroclean.screens.RoleSelectionScreen
import com.example.neuroclean.screens.DoctorRegistrationFormScreen
import com.example.neuroclean.screens.PatientProfileFormScreen
import com.example.neuroclean.screens.AppointmentDetailsScreen
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.auth.FirebaseAuth
import android.widget.Toast


import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.core.content.ContextCompat
import com.example.neuroclean.i18n.AppLanguage
import com.example.neuroclean.i18n.AppThemeMode
import com.example.neuroclean.i18n.LocalAppStrings
import com.example.neuroclean.i18n.stringsForLanguage
import com.example.neuroclean.utils.NotificationEngine

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        NotificationEngine.ensureChannels(this)
        val initialTarget = intent?.getStringExtra("extra_target_screen")
        setContent { NeuroCleanApp(initialNotificationTarget = initialTarget) }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
    }
}

fun routeAfterLogin(uid: String, roleHint: String = "Patient", onTargetScreen: (String) -> Unit) {
    try {
        val firestore = FirebaseFirestore.getInstance()
        firestore.collection("users").document(uid)
            .get()
            .addOnSuccessListener { doc ->
                if (doc.exists()) {
                    val role = doc.getString("role") ?: roleHint
                    val roleLocked = doc.getBoolean("roleLocked") ?: false
                    val profileCompleted = doc.getBoolean("profileCompleted") ?: false
                    if (role.equals("Doctor", ignoreCase = true)) {
                        if (roleLocked && profileCompleted) {
                            onTargetScreen("doctorDashboard")
                        } else {
                            onTargetScreen("doctorRegistrationForm")
                        }
                    } else if (role.equals("Patient", ignoreCase = true)) {
                        if (roleLocked && profileCompleted) {
                            onTargetScreen("patientDashboard")
                        } else {
                            onTargetScreen("patientProfileForm")
                        }
                    } else {
                        onTargetScreen(if (roleHint.equals("Doctor", ignoreCase = true)) "doctorDashboard" else "patientDashboard")
                    }
                } else {
                    onTargetScreen(if (roleHint.equals("Doctor", ignoreCase = true)) "doctorDashboard" else "patientDashboard")
                }
            }
            .addOnFailureListener {
                onTargetScreen(if (roleHint.equals("Doctor", ignoreCase = true)) "doctorDashboard" else "patientDashboard")
            }
    } catch (e: Exception) {
        onTargetScreen(if (roleHint.equals("Doctor", ignoreCase = true)) "doctorDashboard" else "patientDashboard")
    }
}

@Composable
fun NeuroCleanApp(initialNotificationTarget: String? = null) {
    val context = LocalContext.current
    val navStack = remember { mutableStateListOf("splash") }
    val currentScreen = navStack.lastOrNull() ?: "login"
    var selectedImageUri by remember { mutableStateOf<Uri?>(null) }
    var uploadedMriUrl by remember { mutableStateOf("") }
    var uploadedMriStoragePath by remember { mutableStateOf("") }
    var originalBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var denoisedBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var psnrValue by remember { mutableStateOf<Double?>(null) }
    var ssimValue by remember { mutableStateOf<Double?>(null) }
    var denoisingErrorValue by remember { mutableStateOf<String?>(null) }
    var gradCamOverlayBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var gradCamHeatmapBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var analysisDurationMs by remember { mutableStateOf(142L) }
    var predictionValue by remember { mutableStateOf("Not analyzed") }
    var confidenceValue by remember { mutableFloatStateOf(0f) }
    var detectedBodyPartValue by remember { mutableStateOf("Unknown") }
    var detectedBodyPartConfidenceValue by remember { mutableFloatStateOf(0f) }
    var selectedDoctorForBooking by remember { mutableStateOf<Doctor?>(null) }
    var selectedAppointmentIdForDetails by remember { mutableStateOf("") }
    var currentRole by remember { mutableStateOf("Patient") }
    var showExitDialog by remember { mutableStateOf(false) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { }

    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    val prefs = remember { context.getSharedPreferences(NotificationEngine.PREFS_NAME, Context.MODE_PRIVATE) }
    var themeMode by remember {
        mutableStateOf(
            AppThemeMode.fromCode(
                prefs.getString("theme_mode", if (prefs.getBoolean("dark_theme", false)) "dark" else "light")
            )
        )
    }
    var appLanguage by remember {
        mutableStateOf(AppLanguage.fromCode(prefs.getString("app_language", "en")))
    }

    val isDarkTheme = when (themeMode) {
        AppThemeMode.DARK -> true
        AppThemeMode.LIGHT -> false
        AppThemeMode.SYSTEM -> isSystemInDarkTheme()
    }

    fun updateThemeMode(mode: AppThemeMode) {
        themeMode = mode
        prefs.edit()
            .putString("theme_mode", mode.code)
            .putBoolean("dark_theme", mode == AppThemeMode.DARK)
            .apply()
        val user = FirebaseAuth.getInstance().currentUser
        if (user != null) {
            FirebaseFirestore.getInstance().collection("users").document(user.uid)
                .set(
                    mapOf("themeMode" to mode.code, "isDarkTheme" to (mode == AppThemeMode.DARK)),
                    com.google.firebase.firestore.SetOptions.merge()
                )
        }
    }

    fun toggleTheme(enabled: Boolean) {
        updateThemeMode(if (enabled) AppThemeMode.DARK else AppThemeMode.LIGHT)
    }

    fun updateLanguage(lang: AppLanguage) {
        appLanguage = lang
        prefs.edit().putString("app_language", lang.code).apply()
        val user = FirebaseAuth.getInstance().currentUser
        if (user != null) {
            FirebaseFirestore.getInstance().collection("users").document(user.uid)
                .set(mapOf("language" to lang.code), com.google.firebase.firestore.SetOptions.merge())
        }
    }

    LaunchedEffect(FirebaseAuth.getInstance().currentUser?.uid) {
        val uid = FirebaseAuth.getInstance().currentUser?.uid
        if (uid != null) {
            FirebaseFirestore.getInstance().collection("users").document(uid).get()
                .addOnSuccessListener { doc ->
                    if (doc != null) {
                        if (doc.contains("themeMode")) {
                            val loadedMode = AppThemeMode.fromCode(doc.getString("themeMode"))
                            themeMode = loadedMode
                            prefs.edit().putString("theme_mode", loadedMode.code).apply()
                        } else if (doc.contains("isDarkTheme")) {
                            val serverTheme = doc.getBoolean("isDarkTheme") ?: false
                            val loadedMode = if (serverTheme) AppThemeMode.DARK else AppThemeMode.LIGHT
                            themeMode = loadedMode
                            prefs.edit().putString("theme_mode", loadedMode.code).putBoolean("dark_theme", serverTheme).apply()
                        }
                        if (doc.contains("language")) {
                            val loadedLang = AppLanguage.fromCode(doc.getString("language"))
                            appLanguage = loadedLang
                            prefs.edit().putString("app_language", loadedLang.code).apply()
                        }
                    }
                }
        }
    }

    fun navigate(target: String) {
        if (navStack.lastOrNull() != target) {
            navStack.add(target)
        }
    }

    fun popBackStack() {
        if (navStack.size > 1) {
            navStack.removeAt(navStack.size - 1)
        } else {
            showExitDialog = true
        }
    }

    fun resetToDashboard(dashboardTarget: String) {
        navStack.clear()
        navStack.add(dashboardTarget)
    }

    LaunchedEffect(Unit) {
        delay(1500)
        if (currentScreen == "splash") {
            try {
                val currentUser = FirebaseAuth.getInstance().currentUser
                if (currentUser != null) {
                    routeAfterLogin(currentUser.uid, roleHint = currentRole) { target ->
                        resetToDashboard(target)
                        if (!initialNotificationTarget.isNullOrBlank()) {
                            navigate(initialNotificationTarget)
                        }
                    }
                } else {
                    navStack.clear()
                    navStack.add("welcome")
                }
            } catch (e: Exception) {
                navStack.clear()
                navStack.add("welcome")
            }
        }
    }

    // Hardware Back Handler logic
    BackHandler {
        if (currentScreen in setOf("doctorDashboard", "patientDashboard", "welcome") && navStack.size <= 1) {
            showExitDialog = true
        } else if (currentScreen in setOf("upload", "profile")) {
            val targetDashboard = if (currentRole.equals("Doctor", ignoreCase = true)) "doctorDashboard" else "patientDashboard"
            if (navStack.size > 1 && navStack[navStack.size - 2] in setOf("doctorDashboard", "patientDashboard")) {
                popBackStack()
            } else {
                resetToDashboard(targetDashboard)
            }
        } else {
            popBackStack()
        }
    }

    val showBottomBar = currentScreen in setOf("doctorDashboard", "patientDashboard", "upload", "history", "settings", "notifications", "profile", "dashboard")

    NeuroCleanTheme(darkTheme = isDarkTheme) {
        CompositionLocalProvider(LocalAppStrings provides stringsForLanguage(appLanguage)) {
        val appColors = LocalAppColors.current
        Box(modifier = Modifier.fillMaxSize().background(appColors.background)) {
        when (currentScreen) {
            "splash" -> SplashScreen()

            "welcome" -> WelcomeScreen { navigate("portal") }

            "portal" -> PortalScreen(
                doctorClick = {
                    currentRole = "Doctor"
                    navigate("login")
                },
                patientClick = {
                    currentRole = "Patient"
                    navigate("login")
                },
                onBack = {
                    if (navStack.size > 1 && navStack[navStack.size - 2] == "welcome") {
                        popBackStack()
                    } else {
                        navStack.clear()
                        navStack.add("welcome")
                    }
                }
            )

            "roleSelection" -> RoleSelectionScreen(
                onRoleSelected = { role ->
                    if (role == "Doctor") {
                        navigate("doctorRegistrationForm")
                    } else {
                        navigate("patientProfileForm")
                    }
                }
            )

            "doctorRegistrationForm" -> DoctorRegistrationFormScreen(
                onComplete = { resetToDashboard("doctorDashboard") },
                onBack = { popBackStack() }
            )

            "patientProfileForm" -> PatientProfileFormScreen(
                onComplete = { resetToDashboard("patientDashboard") },
                onBack = { popBackStack() }
            )

            "login" -> LoginScreen(
                role = currentRole,
                onLogin = {
                    val user = FirebaseAuth.getInstance().currentUser
                    if (user != null) {
                        routeAfterLogin(user.uid, roleHint = currentRole) { target -> resetToDashboard(target) }
                    } else {
                        navigate("roleSelection")
                    }
                },
                onRegister = { navigate("register") },
                onForgot = { navigate("forgot") },
                onBack = {
                    if (navStack.size > 1 && navStack[navStack.size - 2] == "portal") {
                        popBackStack()
                    } else {
                        navStack.clear()
                        navStack.add("portal")
                    }
                }
            )

            "register" -> RegisterScreen(
                role = currentRole,
                onCreate = {
                    val user = FirebaseAuth.getInstance().currentUser
                    if (user != null) {
                        routeAfterLogin(user.uid, roleHint = currentRole) { target -> resetToDashboard(target) }
                    } else {
                        navigate("roleSelection")
                    }
                },
                onBack = { popBackStack() }
            )

            "forgot" -> ForgotPasswordScreen { popBackStack() }

            "doctorDashboard" -> DoctorDashboardScreen(
                onUpload = { navigate("upload") },
                onHistory = { navigate("history") },
                onProfile = { navigate("profile") },
                onNotification = { navigate("notifications") },
                onFeedback = { navigate("feedback") },
                onHelp = { navigate("help") },
                onSettings = { navigate("settings") },
                onLogout = {
                    com.example.neuroclean.repository.BackendSyncClient.clearSession(context)
                    FirebaseAuth.getInstance().signOut()
                    navStack.clear()
                    navStack.add("welcome")
                },
                onAppointments = { navigate("doctorAppointments") }
            )

            "patientDashboard" -> PatientDashboardScreen(
                onUpload = { navigate("upload") },
                onHistory = { navigate("history") },
                onProfile = { navigate("profile") },
                onNotification = { navigate("notifications") },
                onFeedback = { navigate("feedback") },
                onHelp = { navigate("help") },
                onSettings = { navigate("settings") },
                onLogout = {
                    com.example.neuroclean.repository.BackendSyncClient.clearSession(context)
                    FirebaseAuth.getInstance().signOut()
                    navStack.clear()
                    navStack.add("welcome")
                },
                onAppointments = { navigate("appointmentHistory") }
            )

            "dashboard" -> DashboardScreen(
                role = currentRole,
                onUpload = { navigate("upload") },
                onHistory = { navigate("history") },
                onNotification = { navigate("notifications") },
                onFeedback = { navigate("feedback") },
                onHelp = { navigate("help") },
                onSettings = { navigate("settings") },
                onProfile = { navigate("profile") },
                onLogout = {
                    FirebaseAuth.getInstance().signOut()
                    navStack.clear()
                    navStack.add("welcome")
                }
            )

            "adminDashboard" -> AdminDashboardScreen(
                onBack = { popBackStack() },
                onLogout = {
                    navStack.clear()
                    navStack.add("welcome")
                }
            )

            "upload" -> UploadScreen(
                onAnalyze = { uri, url, path ->
                    // Priority 7: Clear all previous analysis state
                    originalBitmap = null
                    denoisedBitmap = null
                    psnrValue = null
                    ssimValue = null
                    denoisingErrorValue = null
                    gradCamOverlayBitmap = null
                    gradCamHeatmapBitmap = null
                    analysisDurationMs = 142L
                    predictionValue = ""
                    confidenceValue = 0.0f
                    detectedBodyPartValue = ""
                    detectedBodyPartConfidenceValue = 0.0f
                    selectedImageUri = uri
                    uploadedMriUrl = url
                    uploadedMriStoragePath = path
                    navigate("scanVerification")
                },
                onBack = {
                    val targetDashboard = if (currentRole.equals("Doctor", ignoreCase = true)) "doctorDashboard" else "patientDashboard"
                    if (navStack.size > 1 && navStack[navStack.size - 2] in setOf("doctorDashboard", "patientDashboard")) {
                        popBackStack()
                    } else {
                        resetToDashboard(targetDashboard)
                    }
                }
            )

            "scanVerification" -> ScanVerificationScreen(
                imageUri = selectedImageUri,
                imageUrl = uploadedMriUrl,
                onContinue = { navigate("analysis") },
                onBack = { popBackStack() }
            )

            "analysis" -> AnalysisScreen(
                selectedImageUri = selectedImageUri,
                mriImageUrl = uploadedMriUrl,
                storagePath = uploadedMriStoragePath,
                onExtrasReady = { err, overlay, heatmap, durationMs ->
                    denoisingErrorValue = err
                    gradCamOverlayBitmap = overlay
                    gradCamHeatmapBitmap = heatmap
                    analysisDurationMs = durationMs
                },
                onFinished = { original, denoised, psnr, ssim, prediction, confidence, bodyPartName, bodyPartConf ->
                    originalBitmap = original
                    denoisedBitmap = denoised
                    psnrValue = psnr
                    ssimValue = ssim
                    predictionValue = prediction
                    confidenceValue = confidence
                    detectedBodyPartValue = bodyPartName
                    detectedBodyPartConfidenceValue = bodyPartConf
                    if (navStack.contains("analysis")) {
                        navStack.removeAll { it == "analysis" || it == "scanVerification" }
                    }
                    navigate("result")
                },
                onVerificationFailed = { popBackStack() }
            )

            "result" -> ResultScreen(
                originalBitmap = originalBitmap,
                denoisedBitmap = denoisedBitmap,
                psnr = psnrValue,
                ssim = ssimValue,
                prediction = predictionValue,
                confidence = confidenceValue,
                bodyPart = detectedBodyPartValue,
                bodyPartConfidence = detectedBodyPartConfidenceValue,
                predictionTimeMs = analysisDurationMs,
                mriImageUrl = uploadedMriUrl,
                denoisingError = denoisingErrorValue,
                gradCamOverlayBitmap = gradCamOverlayBitmap,
                gradCamHeatmapBitmap = gradCamHeatmapBitmap,
                onBackHome = { resetToDashboard(if (currentRole == "Doctor") "doctorDashboard" else "patientDashboard") },
                onUploadAgain = {
                    selectedImageUri = null
                    uploadedMriUrl = ""
                    uploadedMriStoragePath = ""
                    originalBitmap = null
                    denoisedBitmap = null
                    psnrValue = null
                    ssimValue = null
                    denoisingErrorValue = null
                    gradCamOverlayBitmap = null
                    gradCamHeatmapBitmap = null
                    predictionValue = ""
                    confidenceValue = 0.0f
                    detectedBodyPartValue = ""
                    detectedBodyPartConfidenceValue = 0.0f
                    navigate("upload")
                },
                onCompareScans = { navigate("scanComparison") }
            )

            "scanComparison" -> ScanComparisonScreen(
                currentPrediction = predictionValue,
                currentConfidence = confidenceValue,
                onBack = { popBackStack() }
            )

            "medicalTimeline" -> MedicalTimelineScreen(
                onBack = { popBackStack() }
            )

            "medicineTracker" -> MedicineTrackerScreen(
                onBack = { popBackStack() }
            )

            "recoveryTracking" -> RecoveryTrackingScreen(
                onBack = { popBackStack() }
            )



            "bookAppointment" -> {
                selectedDoctorForBooking?.let { doctor ->
                    BookAppointmentScreen(
                        doctor = doctor,
                        onBack = { popBackStack() },
                        onNavigateToHistory = { navigate("appointmentHistory") },
                        onNavigateHome = { popBackStack() }
                    )
                } ?: run {
                    popBackStack()
                }
            }

            "appointmentHistory" -> AppointmentHistoryScreen(
                onBack = { popBackStack() },
                onSelectAppointment = { id ->
                    selectedAppointmentIdForDetails = id
                    navigate("appointmentDetails")
                }
            )

            "doctorAppointments" -> DoctorAppointmentsScreen(
                onBack = { popBackStack() },
                onSelectAppointment = { id ->
                    selectedAppointmentIdForDetails = id
                    navigate("appointmentDetails")
                }
            )

            "appointmentDetails" -> AppointmentDetailsScreen(
                appointmentId = selectedAppointmentIdForDetails,
                onBack = { popBackStack() }
            )

            "medicalReport" -> MedicalReportScreen(
                onBack = { popBackStack() }
            )

            "history" -> HistoryScreen { popBackStack() }

            "notifications" -> NotificationScreen(
                onBack = { popBackStack() }
            )

            "feedback" -> FeedbackScreen(
                onBack = { popBackStack() }
            )

            "help" -> {
                val helpCtx = if (predictionValue.isNotBlank() && detectedBodyPartValue.isNotBlank()) {
                    mapOf(
                        "bodyPart" to detectedBodyPartValue,
                        "scanType" to if (detectedBodyPartValue.equals("Brain", true)) "MRI" else "X-Ray",
                        "diseaseName" to predictionValue,
                        "confidence" to confidenceValue,
                        "denoisingStatus" to if (denoisedBitmap != null) "COMPLETED" else "FAILED",
                        "psnr" to (psnrValue ?: "N/A"),
                        "ssim" to (ssimValue ?: "N/A")
                    )
                } else null
                HelpCenterScreen(
                    resultContext = helpCtx,
                    onBack = { popBackStack() }
                )
            }

            "settings" -> SettingsScreen(
                isDarkTheme = isDarkTheme,
                onToggleTheme = { toggleTheme(it) },
                themeMode = themeMode,
                onThemeModeChange = { updateThemeMode(it) },
                currentLanguage = appLanguage,
                onLanguageChange = { updateLanguage(it) },
                onOpenHelp = { navigate("help") },
                onBack = { popBackStack() },
                onLogout = {
                    com.example.neuroclean.repository.BackendSyncClient.clearSession(context)
                    FirebaseAuth.getInstance().signOut()
                    navStack.clear()
                    navStack.add("welcome")
                },
                onSwitchPortal = {
                    navigate("portal")
                }
            )

            "profile" -> ProfileScreen(
                role = currentRole,
                isDarkTheme = isDarkTheme,
                onToggleTheme = { toggleTheme(it) },
                onNavigateToNotifications = { navigate("notifications") },
                onBack = {
                    val targetDashboard = if (currentRole.equals("Doctor", ignoreCase = true)) "doctorDashboard" else "patientDashboard"
                    if (navStack.size > 1 && navStack[navStack.size - 2] in setOf("doctorDashboard", "patientDashboard")) {
                        popBackStack()
                    } else {
                        resetToDashboard(targetDashboard)
                    }
                },
                onLogout = {
                    FirebaseAuth.getInstance().signOut()
                    navStack.clear()
                    navStack.add("welcome")
                }
            )
        }

        if (showBottomBar) {
            PlayStoreBottomNavigationBar(
                currentScreen = currentScreen,
                currentRole = currentRole,
                onNavigate = { target -> navigate(target) },
                modifier = Modifier.align(Alignment.BottomCenter)
            )
        }
    }

    // Requirements 3, 4, 5: Exit Confirmation Dialog on Dashboard
    if (showExitDialog) {
        AlertDialog(
            onDismissRequest = { showExitDialog = false },
            icon = {
                Box(
                    modifier = Modifier
                        .size(50.dp)
                        .background(Color(0xFFEFF6FF), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.ExitToApp,
                        contentDescription = null,
                        tint = Color(0xFF2563EB),
                        modifier = Modifier.size(26.dp)
                    )
                }
            },
            title = {
                Text(
                    text = "Exit NeuroClean?",
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    color = appColors.textPrimary,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                )
            },
            text = {
                Text(
                    text = "Are you sure you want to exit the application?",
                    fontSize = 14.sp,
                    color = appColors.textSecondary,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showExitDialog = false
                        (context as? Activity)?.finish()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFDC2626)),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Exit", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                OutlinedButton(
                    onClick = { showExitDialog = false },
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Cancel", fontWeight = FontWeight.Bold)
                }
            },
            shape = RoundedCornerShape(24.dp),
            containerColor = appColors.surface
        )
    }
    } // End CompositionLocalProvider
    } // End NeuroCleanTheme
}

@Composable
fun LogoBox(size: Int = 90) {
    Box(
        modifier = Modifier
            .size(size.dp)
            .background(
                Brush.linearGradient(listOf(Color(0xFF0EA5E9), Color(0xFF2563EB))),
                RoundedCornerShape(24.dp)
            ),
        contentAlignment = Alignment.Center
    ) {
        val vectorResId = com.example.neuroclean.R.drawable.ic_launcher_foreground
        androidx.compose.foundation.Image(
            painter = androidx.compose.ui.res.painterResource(id = vectorResId),
            contentDescription = "NeuroClean Medical AI Logo",
            modifier = Modifier
                .size((size * 0.8f).dp)
                .clip(RoundedCornerShape(16.dp))
        )
    }
}

@Composable
fun SplashScreen() {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF020617), Color(0xFF0F172A), Color(0xFF082F49))
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            LogoBox(95)
            Spacer(Modifier.height(18.dp))
            Text("NeuroClean", color = Color.White, fontSize = 34.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(8.dp))
            Text("MRI Denoising & AI Detection", color = Color(0xFFB6EFFF), fontSize = 15.sp)
        }
    }
}

@Composable
fun PortalScreen(
    doctorClick: () -> Unit,
    patientClick: () -> Unit,
    onBack: () -> Unit = {}
) {
    val appColors = LocalAppColors.current
    androidx.activity.compose.BackHandler {
        onBack()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(appColors.background)
            .padding(22.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.height(16.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    imageVector = Icons.Default.ArrowBack,
                    contentDescription = "Back",
                    tint = appColors.textPrimary
                )
            }
            Spacer(Modifier.width(4.dp))
            Text(
                text = "Back to Welcome",
                fontSize = 14.sp,
                color = appColors.primary,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.clickable { onBack() }
            )
        }
        Spacer(Modifier.height(24.dp))
        LogoBox(70)
        Spacer(Modifier.height(18.dp))
        Text("Choose Your Portal", fontSize = 28.sp, fontWeight = FontWeight.Bold, color = appColors.textPrimary)
        Spacer(Modifier.height(6.dp))
        Text("Select your role to access dedicated medical tools", fontSize = 14.sp, color = appColors.textSecondary)
        Spacer(Modifier.height(26.dp))
        PortalCard("DR", "Doctor Portal", "Analyze MRI scans and clinical reports", doctorClick)
        Spacer(Modifier.height(18.dp))
        PortalCard("PT", "Patient Portal", "Upload scans and view diagnostic reports", patientClick)
    }
}

@Composable
fun PortalCard(icon: String, title: String, subtitle: String, onClick: () -> Unit) {
    val appColors = LocalAppColors.current
    Card(
        modifier = Modifier.fillMaxWidth().height(150.dp).clickable { onClick() },
        shape = RoundedCornerShape(24.dp),
        elevation = CardDefaults.cardElevation(4.dp),
        colors = CardDefaults.cardColors(containerColor = appColors.cardBackground),
        border = BorderStroke(1.dp, appColors.cardBorder)
    ) {
        Row(Modifier.fillMaxSize().padding(20.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier.size(58.dp).background(appColors.primaryLight, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text(icon, color = appColors.primary, fontWeight = FontWeight.Bold, fontSize = 18.sp)
            }
            Spacer(Modifier.width(18.dp))
            Column {
                Text(title, fontSize = 22.sp, fontWeight = FontWeight.Bold, color = appColors.textPrimary)
                Spacer(Modifier.height(6.dp))
                Text(subtitle, fontSize = 14.sp, color = appColors.textSecondary)
            }
        }
    }
}



@Composable
fun ForgotPasswordScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    var email by remember { mutableStateOf("") }
    var isSending by remember { mutableStateOf(false) }
    var statusMessage by remember { mutableStateOf<String?>(null) }
    var isError by remember { mutableStateOf(false) }
    val appColors = LocalAppColors.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(appColors.background)
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        LogoBox(75)
        Spacer(Modifier.height(20.dp))
        Text("Forgot Password", fontSize = 28.sp, fontWeight = FontWeight.Bold, color = appColors.textPrimary)
        Spacer(Modifier.height(4.dp))
        Text("Enter email to receive password reset link", color = appColors.textSecondary, fontSize = 14.sp)
        Spacer(Modifier.height(25.dp))

        OutlinedTextField(
            value = email,
            onValueChange = { email = it; statusMessage = null },
            label = { Text("Email ID") },
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = appColors.inputBackground,
                unfocusedContainerColor = appColors.inputBackground,
                focusedTextColor = appColors.textPrimary,
                unfocusedTextColor = appColors.textPrimary,
                focusedBorderColor = appColors.primary,
                unfocusedBorderColor = appColors.inputBorder,
                focusedLabelColor = appColors.primary,
                unfocusedLabelColor = appColors.textSecondary
            ),
            singleLine = true
        )
        Spacer(Modifier.height(14.dp))

        if (statusMessage != null) {
            Text(
                text = statusMessage!!,
                color = if (isError) Color(0xFFEF4444) else Color(0xFF10B981),
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.padding(bottom = 12.dp)
            )
        }

        Button(
            onClick = {
                val trimmed = email.trim()
                if (trimmed.isBlank() || !trimmed.contains("@")) {
                    statusMessage = "Please enter a valid email address."
                    isError = true
                    return@Button
                }
                isSending = true
                statusMessage = null
                FirebaseAuth.getInstance().sendPasswordResetEmail(trimmed)
                    .addOnSuccessListener {
                        isSending = false
                        isError = false
                        statusMessage = "Password reset link sent to $trimmed"
                        Toast.makeText(context, "Reset link sent!", Toast.LENGTH_SHORT).show()
                    }
                    .addOnFailureListener { e ->
                        isSending = false
                        isError = true
                        statusMessage = e.localizedMessage ?: "Failed to send reset email."
                    }
            },
            enabled = !isSending,
            modifier = Modifier.fillMaxWidth().height(55.dp),
            shape = RoundedCornerShape(18.dp),
            colors = ButtonDefaults.buttonColors(containerColor = appColors.primary)
        ) {
            if (isSending) {
                CircularProgressIndicator(modifier = Modifier.size(22.dp), color = Color.White)
            } else {
                Text("Send Reset Link", fontWeight = FontWeight.Bold)
            }
        }

        Spacer(Modifier.height(16.dp))
        Text(
            "Back to Login",
            color = appColors.primary,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.clickable { onBack() }
        )
    }
}

@Composable
fun SimpleField(value: String, onChange: (String) -> Unit, label: String) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(label) },
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp)
    )
}

@Composable
fun DashboardScreen(
    role: String,
    onUpload: () -> Unit,
    onHistory: () -> Unit,
    onNotification: () -> Unit,
    onFeedback: () -> Unit,
    onHelp: () -> Unit,
    onSettings: () -> Unit,
    onProfile: () -> Unit,
    onLogout: () -> Unit
) {
    val cards = listOf(
        "Insert MRI Scan",
        "History",
        "Notifications",
        "Feedback",
        "Help Centre",
        "Profile",
        "Settings"
    )

    Column(
        modifier = Modifier.fillMaxSize().background(Color(0xFFF8FAFC)).padding(20.dp)
    ) {
        Spacer(Modifier.height(28.dp))

        Row(verticalAlignment = Alignment.CenterVertically) {
            LogoBox(55)
            Spacer(Modifier.width(14.dp))
            Column {
                Text("$role Dashboard", fontSize = 27.sp, fontWeight = FontWeight.Bold)
                Text("NeuroClean MRI analysis panel", color = Color.Gray, fontSize = 14.sp)
            }
        }

        Spacer(Modifier.height(24.dp))

        cards.forEach { item ->
            DashboardCard(
                title = item,
                onClick = {
                    when (item) {
                        "Insert MRI Scan" -> onUpload()
                        "History" -> onHistory()
                        "Notifications" -> onNotification()
                        "Feedback" -> onFeedback()
                        "Help Centre" -> onHelp()
                        "Profile" -> onProfile()
                        "Settings" -> onSettings()
                    }
                }
            )
            Spacer(Modifier.height(13.dp))
        }

        Spacer(Modifier.weight(1f))

        OutlinedButton(
            onClick = onLogout,
            modifier = Modifier.fillMaxWidth().height(52.dp),
            shape = RoundedCornerShape(18.dp)
        ) {
            Text("Logout")
        }
    }
}

@Composable
fun DashboardCard(title: String, onClick: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth().height(70.dp).clickable { onClick() },
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(Color.White),
        elevation = CardDefaults.cardElevation(4.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxSize().padding(horizontal = 20.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(title, fontSize = 17.sp, fontWeight = FontWeight.Medium)
        }
    }
}



fun loadBitmapFromUri(context: android.content.Context, uri: Uri): Bitmap? {
    return try {
        val inputStream = context.contentResolver.openInputStream(uri) ?: return null
        val originalBitmap = BitmapFactory.decodeStream(inputStream) ?: return null
        
        var orientation = android.media.ExifInterface.ORIENTATION_NORMAL
        try {
            context.contentResolver.openInputStream(uri)?.use { exifStream ->
                val exif = android.media.ExifInterface(exifStream)
                orientation = exif.getAttributeInt(
                    android.media.ExifInterface.TAG_ORIENTATION,
                    android.media.ExifInterface.ORIENTATION_NORMAL
                )
            }
        } catch (e: Exception) {
            android.util.Log.w("loadBitmapFromUri", "Failed to read EXIF orientation: ${e.message}")
        }

        val matrix = android.graphics.Matrix()
        when (orientation) {
            android.media.ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
            android.media.ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
            android.media.ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
            android.media.ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.postScale(-1f, 1f)
            android.media.ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.postScale(1f, -1f)
            android.media.ExifInterface.ORIENTATION_TRANSPOSE -> {
                matrix.postRotate(90f)
                matrix.postScale(-1f, 1f)
            }
            android.media.ExifInterface.ORIENTATION_TRANSVERSE -> {
                matrix.postRotate(270f)
                matrix.postScale(-1f, 1f)
            }
        }

        if (!matrix.isIdentity) {
            Bitmap.createBitmap(originalBitmap, 0, 0, originalBitmap.width, originalBitmap.height, matrix, true)
        } else {
            originalBitmap
        }
    } catch (e: Exception) {
        e.printStackTrace()
        null
    }
}

fun loadModelFile(context: android.content.Context, modelName: String): MappedByteBuffer {
    val fileDescriptor = context.assets.openFd(modelName)
    val inputStream = FileInputStream(fileDescriptor.fileDescriptor)
    val fileChannel = inputStream.channel
    val startOffset = fileDescriptor.startOffset
    val declaredLength = fileDescriptor.declaredLength
    return fileChannel.map(FileChannel.MapMode.READ_ONLY, startOffset, declaredLength)
}



data class PlayStoreNavItem(
    val label: String,
    val route: String,
    val icon: androidx.compose.ui.graphics.vector.ImageVector
)

@Composable
fun PlayStoreBottomNavigationBar(
    currentScreen: String,
    currentRole: String,
    onNavigate: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val homeRoute = if (currentRole == "Doctor") "doctorDashboard" else "patientDashboard"
    val items = listOf(
        PlayStoreNavItem(strings.navHome, homeRoute, Icons.Default.Home),
        PlayStoreNavItem(strings.navUpload, "upload", Icons.Default.AddPhotoAlternate),
        PlayStoreNavItem(strings.navHistory, "history", Icons.Default.History),
        PlayStoreNavItem(strings.navNotifications, "notifications", Icons.Default.Notifications),
        PlayStoreNavItem(strings.navProfile, "profile", Icons.Default.Person),
        PlayStoreNavItem(strings.navSettings, "settings", Icons.Default.Settings)
    )

    val appColors = LocalAppColors.current
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        shape = RoundedCornerShape(28.dp),
        color = appColors.surface.copy(alpha = 0.95f),
        border = BorderStroke(1.2.dp, appColors.cardBorder),
        shadowElevation = 8.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp, horizontal = 8.dp),
            horizontalArrangement = Arrangement.SpaceAround,
            verticalAlignment = Alignment.CenterVertically
        ) {
            items.forEach { item ->
                val isSelected = currentScreen == item.route ||
                        (item.route.contains("Dashboard") && currentScreen.contains("Dashboard"))

                val backgroundColor by animateColorAsState(
                    targetValue = if (isSelected) appColors.primaryLight else Color.Transparent,
                    animationSpec = tween(300),
                    label = "navBg"
                )

                val contentColor by animateColorAsState(
                    targetValue = if (isSelected) appColors.primary else appColors.textSecondary,
                    animationSpec = tween(300),
                    label = "navColor"
                )

                Surface(
                    modifier = Modifier.clickable { onNavigate(item.route) },
                    shape = RoundedCornerShape(18.dp),
                    color = backgroundColor
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(item.icon, contentDescription = item.label, tint = contentColor, modifier = Modifier.size(20.dp))
                        if (isSelected) {
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = item.label,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = contentColor
                            )
                        }
                    }
                }
            }
        }
    }
}