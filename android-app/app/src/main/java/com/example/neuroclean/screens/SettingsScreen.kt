package com.example.neuroclean.screens

import android.content.Context
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.neuroclean.i18n.AppLanguage
import com.example.neuroclean.i18n.AppThemeMode
import com.example.neuroclean.i18n.LocalAppStrings
import com.example.neuroclean.ui.theme.LocalAppColors
import com.example.neuroclean.utils.NotificationEngine
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    isDarkTheme: Boolean = false,
    onToggleTheme: ((Boolean) -> Unit)? = null,
    themeMode: AppThemeMode = if (isDarkTheme) AppThemeMode.DARK else AppThemeMode.LIGHT,
    onThemeModeChange: ((AppThemeMode) -> Unit)? = null,
    currentLanguage: AppLanguage = AppLanguage.EN,
    onLanguageChange: ((AppLanguage) -> Unit)? = null,
    onOpenHelp: (() -> Unit)? = null,
    onBack: () -> Unit,
    onLogout: () -> Unit = {},
    onSwitchPortal: () -> Unit = {}
) {
    val appColors = LocalAppColors.current
    val strings = LocalAppStrings.current
    val context = LocalContext.current
    val auth = FirebaseAuth.getInstance()
    val firestore = FirebaseFirestore.getInstance()
    val prefs = remember { context.getSharedPreferences(NotificationEngine.PREFS_NAME, Context.MODE_PRIVATE) }

    BackHandler {
        onBack()
    }

    val currentUser = auth.currentUser
    val userId = currentUser?.uid ?: "user_anonymous"

    // 1. Account & Profile State
    var userName by remember { mutableStateOf(currentUser?.displayName ?: currentUser?.email?.substringBefore("@") ?: "User") }
    var userEmail by remember { mutableStateOf(currentUser?.email ?: "user@neuroclean.ai") }
    var userRole by remember { mutableStateOf("Patient") }
    var userPhone by remember { mutableStateOf(currentUser?.phoneNumber ?: "") }

    // 5. Language & 6. Notification Preferences (persisted in SharedPreferences + Firestore)
    var selectedLanguage by remember(currentLanguage) { mutableStateOf(currentLanguage) }
    var notificationsEnabled by remember { mutableStateOf(prefs.getBoolean("notifications_enabled", true)) }
    var scanCompletionAlerts by remember { mutableStateOf(prefs.getBoolean("scan_completion_alerts", true)) }
    var reportAlerts by remember { mutableStateOf(prefs.getBoolean("report_alerts", true)) }
    var generalAlerts by remember { mutableStateOf(prefs.getBoolean("general_alerts", true)) }

    // 7. Privacy State
    var shareAnalytics by remember { mutableStateOf(prefs.getBoolean("share_analytics", false)) }

    // Dialog States
    var showEditProfileDialog by remember { mutableStateOf(false) }
    var showChangePasswordDialog by remember { mutableStateOf(false) }
    var showAboutDialog by remember { mutableStateOf(false) }
    var showTermsDialog by remember { mutableStateOf(false) }
    var showDeleteAccountDialog by remember { mutableStateOf(false) }
    var showLanguageMenu by remember { mutableStateOf(false) }
    var showThemeMenu by remember { mutableStateOf(false) }
    var showBackendUrlDialog by remember { mutableStateOf(false) }
    var backendUrlInput by remember { mutableStateOf(com.example.neuroclean.ai.assistant.AIAssistantClient.getConfiguredBaseUrl(context)) }

    // Sync profile & preferences from Firestore
    LaunchedEffect(userId) {
        firestore.collection("users").document(userId)
            .get()
            .addOnSuccessListener { doc ->
                if (doc.exists()) {
                    val data = doc.data ?: return@addOnSuccessListener
                    userName = data["name"] as? String ?: userName
                    userRole = data["role"] as? String ?: userRole
                    userPhone = data["phone"] as? String ?: userPhone
                    (data["notificationsEnabled"] as? Boolean)?.let {
                        notificationsEnabled = it
                        prefs.edit().putBoolean("notifications_enabled", it).apply()
                    }
                    (data["scanCompletionAlerts"] as? Boolean)?.let {
                        scanCompletionAlerts = it
                        prefs.edit().putBoolean("scan_completion_alerts", it).apply()
                    }
                    (data["reportAlerts"] as? Boolean)?.let {
                        reportAlerts = it
                        prefs.edit().putBoolean("report_alerts", it).apply()
                    }
                    (data["generalAlerts"] as? Boolean)?.let {
                        generalAlerts = it
                        prefs.edit().putBoolean("general_alerts", it).apply()
                    }
                }
            }
    }

    fun savePrefBoolean(key: String, firestoreKey: String, value: Boolean) {
        prefs.edit().putBoolean(key, value).apply()
        firestore.collection("users").document(userId)
            .set(mapOf(firestoreKey to value), SetOptions.merge())
    }

    fun saveProfileToFirestore(newName: String, newPhone: String, newRole: String) {
        if (newName.isBlank()) {
            Toast.makeText(context, "Full name cannot be empty", Toast.LENGTH_SHORT).show()
            return
        }
        val update = mapOf(
            "name" to newName.trim(),
            "phone" to newPhone.trim(),
            "role" to newRole,
            "email" to userEmail,
            "updatedAt" to com.google.firebase.Timestamp.now()
        )
        firestore.collection("users").document(userId)
            .set(update, SetOptions.merge())
            .addOnSuccessListener {
                userName = newName.trim()
                userPhone = newPhone.trim()
                Toast.makeText(context, "Profile updated!", Toast.LENGTH_SHORT).show()
            }
            .addOnFailureListener { e ->
                Toast.makeText(context, "Profile update error: ${e.message}", Toast.LENGTH_SHORT).show()
            }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(appColors.background)
            .padding(20.dp)
            .verticalScroll(rememberScrollState())
    ) {
        Spacer(Modifier.height(10.dp))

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

        Spacer(Modifier.height(14.dp))

        Text(
            text = strings.settingsTitle,
            fontSize = 28.sp,
            fontWeight = FontWeight.Bold,
            color = appColors.textPrimary
        )

        Text(
            text = strings.settingsSubtitle,
            fontSize = 14.sp,
            color = appColors.textSecondary
        )

        Spacer(Modifier.height(20.dp))

        // 1 & 2. Account Settings & Edit Profile Card
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            color = appColors.cardBackground,
            border = BorderStroke(1.5.dp, appColors.cardBorder),
            shadowElevation = 2.dp
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .background(appColors.primary, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = userName.take(1).uppercase(),
                            fontSize = 26.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }

                    Spacer(Modifier.width(14.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = userName,
                            fontSize = 19.sp,
                            fontWeight = FontWeight.Bold,
                            color = appColors.textPrimary
                        )
                        Text(
                            text = userEmail,
                            fontSize = 13.sp,
                            color = appColors.textSecondary
                        )
                        Spacer(Modifier.height(4.dp))
                        Surface(
                            color = appColors.primaryLight,
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = "Role: $userRole",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = appColors.primary,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }

                    IconButton(onClick = { showEditProfileDialog = true }) {
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = strings.editProfile,
                            tint = appColors.primary
                        )
                    }
                }

                Spacer(Modifier.height(14.dp))
                HorizontalDivider(color = appColors.cardBorder)
                Spacer(Modifier.height(10.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showEditProfileDialog = true },
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = strings.editProfile,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = appColors.primary
                    )
                    Icon(Icons.Default.ChevronRight, contentDescription = null, tint = appColors.primary)
                }
            }
        }

        Spacer(Modifier.height(18.dp))

        // 3. Account Security & Change Password
        Text(
            text = strings.accountSettings,
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            color = appColors.textPrimary
        )
        Spacer(Modifier.height(10.dp))

        SettingsClickableRow(
            icon = Icons.Default.Key,
            title = strings.changePassword,
            subtitle = "Update account password securely",
            onClick = { showChangePasswordDialog = true }
        )

        Spacer(Modifier.height(10.dp))

        SettingsClickableRow(
            icon = Icons.Default.SwapHoriz,
            title = "Switch Clinical Portal",
            subtitle = "Switch between Doctor and Patient portals",
            onClick = onSwitchPortal
        )

        Spacer(Modifier.height(22.dp))

        // 4 & 5. Theme & Language Preferences
        Text(
            text = "${strings.themePreferences} & ${strings.languagePreferences}",
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            color = appColors.textPrimary
        )
        Spacer(Modifier.height(10.dp))

        SettingsClickableRow(
            icon = when (themeMode) {
                AppThemeMode.DARK -> Icons.Default.DarkMode
                AppThemeMode.LIGHT -> Icons.Default.LightMode
                AppThemeMode.SYSTEM -> Icons.Default.BrightnessAuto
            },
            title = strings.themePreferences,
            subtitle = when (themeMode) {
                AppThemeMode.LIGHT -> strings.themeLight
                AppThemeMode.DARK -> strings.themeDark
                AppThemeMode.SYSTEM -> strings.themeSystem
            },
            onClick = { showThemeMenu = true }
        )

        Spacer(Modifier.height(10.dp))

        SettingsClickableRow(
            icon = Icons.Default.Language,
            title = strings.languagePreferences,
            subtitle = selectedLanguage.displayName,
            onClick = { showLanguageMenu = true }
        )

        Spacer(Modifier.height(22.dp))

        // 6. Notification Preferences
        Text(
            text = strings.notificationPreferences,
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            color = appColors.textPrimary
        )
        Spacer(Modifier.height(10.dp))

        SettingsSwitchRow(
            icon = Icons.Default.Notifications,
            title = strings.pushNotifications,
            subtitle = "Master notification switch",
            checked = notificationsEnabled,
            onCheckedChange = {
                notificationsEnabled = it
                savePrefBoolean("notifications_enabled", "notificationsEnabled", it)
            }
        )

        Spacer(Modifier.height(8.dp))

        SettingsSwitchRow(
            icon = Icons.Default.Analytics,
            title = strings.scanCompletionAlerts,
            subtitle = "Notify when AI denoising and analysis finishes",
            checked = scanCompletionAlerts && notificationsEnabled,
            onCheckedChange = {
                scanCompletionAlerts = it
                savePrefBoolean("scan_completion_alerts", "scanCompletionAlerts", it)
            }
        )

        Spacer(Modifier.height(8.dp))

        SettingsSwitchRow(
            icon = Icons.Default.Description,
            title = strings.reportAvailabilityAlerts,
            subtitle = "Notify when diagnostic reports are ready",
            checked = reportAlerts && notificationsEnabled,
            onCheckedChange = {
                reportAlerts = it
                savePrefBoolean("report_alerts", "reportAlerts", it)
            }
        )

        Spacer(Modifier.height(8.dp))

        SettingsSwitchRow(
            icon = Icons.Default.Campaign,
            title = strings.generalAlerts,
            subtitle = "Doctor notes and clinical updates",
            checked = generalAlerts && notificationsEnabled,
            onCheckedChange = {
                generalAlerts = it
                savePrefBoolean("general_alerts", "generalAlerts", it)
            }
        )

        Spacer(Modifier.height(22.dp))

        // 7 & 8. Privacy & Data Management
        Text(
            text = "${strings.privacySettings} & ${strings.dataManagement}",
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            color = appColors.textPrimary
        )
        Spacer(Modifier.height(10.dp))

        SettingsSwitchRow(
            icon = Icons.Default.PrivacyTip,
            title = "Anonymized Diagnostics Telemetry",
            subtitle = "Never shares personal scan images or identifiers",
            checked = shareAnalytics,
            onCheckedChange = {
                shareAnalytics = it
                savePrefBoolean("share_analytics", "shareAnalytics", it)
            }
        )

        Spacer(Modifier.height(10.dp))

        SettingsClickableRow(
            icon = Icons.Default.Lock,
            title = strings.privacySettings,
            subtitle = "Encrypted storage & medical disclaimer terms",
            onClick = { showTermsDialog = true }
        )

        Spacer(Modifier.height(10.dp))

        SettingsClickableRow(
            icon = Icons.Default.CleaningServices,
            title = strings.dataManagement,
            subtitle = "Clear temporary cached images on device",
            onClick = {
                try {
                    val freedBytes = context.cacheDir.walkTopDown().sumOf { it.length() }
                    context.cacheDir.listFiles()?.forEach { it.deleteRecursively() }
                    Toast.makeText(context, "Cleared cache (${freedBytes / 1024} KB freed)", Toast.LENGTH_SHORT).show()
                } catch (e: Exception) {
                    Toast.makeText(context, "Cache clean error: ${e.message}", Toast.LENGTH_SHORT).show()
                }
            }
        )

        Spacer(Modifier.height(22.dp))

        // 9 & 10. Help & Support + About
        SettingsClickableRow(
            icon = Icons.Default.HelpCenter,
            title = strings.helpAndSupport,
            subtitle = "Open NeuroClean AI Assistant & FAQs",
            onClick = {
                if (onOpenHelp != null) {
                    onOpenHelp()
                } else {
                    Toast.makeText(context, "Open Help Center from Dashboard", Toast.LENGTH_SHORT).show()
                }
            }
        )

        Spacer(Modifier.height(10.dp))

        SettingsClickableRow(
            icon = Icons.Default.Dns,
            title = "AI Backend Gateway URL",
            subtitle = backendUrlInput.ifBlank { "Auto (10.0.2.2:5000 / 127.0.0.1:5000)" },
            onClick = { showBackendUrlDialog = true }
        )

        Spacer(Modifier.height(10.dp))

        SettingsClickableRow(
            icon = Icons.Default.Info,
            title = strings.aboutNeuroClean,
            subtitle = "Version 2.5.0 • TFLite Autoencoder & Clinical AI",
            onClick = { showAboutDialog = true }
        )

        Spacer(Modifier.height(24.dp))

        // 11. Logout & Delete Account
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Button(
                onClick = {
                    com.example.neuroclean.repository.BackendSyncClient.clearSession(context)
                    auth.signOut()
                    Toast.makeText(context, "Logged out successfully", Toast.LENGTH_SHORT).show()
                    onLogout()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = appColors.primary)
            ) {
                Icon(Icons.Default.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(strings.logoutAccount, fontSize = 15.sp, fontWeight = FontWeight.Bold)
            }

            OutlinedButton(
                onClick = { showDeleteAccountDialog = true },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFDC2626)),
                border = BorderStroke(1.dp, Color(0xFFFCA5A5))
            ) {
                Icon(Icons.Default.DeleteForever, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(strings.deleteAccount, fontSize = 15.sp, fontWeight = FontWeight.Bold)
            }
        }

        Spacer(Modifier.height(84.dp))
    }

    // Edit Profile Dialog
    if (showEditProfileDialog) {
        var tempName by remember { mutableStateOf(userName) }
        var tempPhone by remember { mutableStateOf(userPhone) }

        AlertDialog(
            onDismissRequest = { showEditProfileDialog = false },
            title = { Text(strings.editProfile, fontWeight = FontWeight.Bold, fontSize = 18.sp, color = appColors.textPrimary) },
            text = {
                Column {
                    OutlinedTextField(
                        value = tempName,
                        onValueChange = { tempName = it },
                        label = { Text("Full Name") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = tempPhone,
                        onValueChange = { tempPhone = it },
                        label = { Text("Phone Number") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showEditProfileDialog = false
                        saveProfileToFirestore(tempName, tempPhone, userRole)
                    }
                ) { Text("Save") }
            },
            dismissButton = {
                OutlinedButton(onClick = { showEditProfileDialog = false }) { Text("Cancel") }
            },
            shape = RoundedCornerShape(24.dp),
            containerColor = appColors.dialogBackground
        )
    }

    // Change Password Dialog
    if (showChangePasswordDialog) {
        var newPass by remember { mutableStateOf("") }
        var confirmPass by remember { mutableStateOf("") }
        var errorTxt by remember { mutableStateOf<String?>(null) }

        AlertDialog(
            onDismissRequest = { showChangePasswordDialog = false },
            title = { Text(strings.changePassword, fontWeight = FontWeight.Bold, color = appColors.textPrimary) },
            text = {
                Column {
                    OutlinedTextField(
                        value = newPass,
                        onValueChange = { newPass = it; errorTxt = null },
                        label = { Text("New Password") },
                        visualTransformation = PasswordVisualTransformation(),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = confirmPass,
                        onValueChange = { confirmPass = it; errorTxt = null },
                        label = { Text("Confirm Password") },
                        visualTransformation = PasswordVisualTransformation(),
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (errorTxt != null) {
                        Spacer(Modifier.height(6.dp))
                        Text(errorTxt!!, color = Color(0xFFDC2626), fontSize = 12.sp)
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (newPass.length < 6) {
                            errorTxt = "Password must be at least 6 characters."
                            return@Button
                        }
                        if (newPass != confirmPass) {
                            errorTxt = "Passwords do not match."
                            return@Button
                        }
                        val user = auth.currentUser
                        if (user != null) {
                            user.updatePassword(newPass)
                                .addOnSuccessListener {
                                    showChangePasswordDialog = false
                                    Toast.makeText(context, "Password updated successfully!", Toast.LENGTH_SHORT).show()
                                }
                                .addOnFailureListener { e ->
                                    errorTxt = e.localizedMessage ?: "Please re-login before changing password."
                                }
                        } else {
                            errorTxt = "Sign in required to change password."
                        }
                    }
                ) { Text("Update") }
            },
            dismissButton = {
                OutlinedButton(onClick = { showChangePasswordDialog = false }) { Text("Cancel") }
            },
            shape = RoundedCornerShape(24.dp),
            containerColor = appColors.dialogBackground
        )
    }

    // Theme Mode Dialog (Light / Dark / System Default)
    if (showThemeMenu) {
        val options = listOf(
            AppThemeMode.LIGHT to strings.themeLight,
            AppThemeMode.DARK to strings.themeDark,
            AppThemeMode.SYSTEM to strings.themeSystem
        )
        AlertDialog(
            onDismissRequest = { showThemeMenu = false },
            title = { Text(strings.themePreferences, fontWeight = FontWeight.Bold, color = appColors.textPrimary) },
            text = {
                Column {
                    options.forEach { (mode, label) ->
                        Text(
                            text = label,
                            fontSize = 15.sp,
                            color = if (themeMode == mode) appColors.primary else appColors.textPrimary,
                            fontWeight = if (themeMode == mode) FontWeight.Bold else FontWeight.Normal,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    showThemeMenu = false
                                    onThemeModeChange?.invoke(mode)
                                    onToggleTheme?.invoke(mode == AppThemeMode.DARK)
                                }
                                .padding(vertical = 12.dp)
                        )
                    }
                }
            },
            confirmButton = { OutlinedButton(onClick = { showThemeMenu = false }) { Text("Close") } },
            shape = RoundedCornerShape(24.dp),
            containerColor = appColors.dialogBackground
        )
    }

    // Language Selection Dialog (English / Telugu / Hindi)
    if (showLanguageMenu) {
        val languages = listOf(AppLanguage.EN, AppLanguage.TE, AppLanguage.HI)
        AlertDialog(
            onDismissRequest = { showLanguageMenu = false },
            title = { Text(strings.languagePreferences, fontWeight = FontWeight.Bold, color = appColors.textPrimary) },
            text = {
                Column {
                    languages.forEach { lang ->
                        Text(
                            text = lang.displayName,
                            fontSize = 15.sp,
                            color = if (selectedLanguage == lang) appColors.primary else appColors.textPrimary,
                            fontWeight = if (selectedLanguage == lang) FontWeight.Bold else FontWeight.Normal,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    selectedLanguage = lang
                                    showLanguageMenu = false
                                    onLanguageChange?.invoke(lang)
                                    firestore.collection("users").document(userId)
                                        .set(mapOf("language" to lang.code), SetOptions.merge())
                                }
                                .padding(vertical = 12.dp)
                        )
                    }
                }
            },
            confirmButton = { OutlinedButton(onClick = { showLanguageMenu = false }) { Text("Close") } },
            shape = RoundedCornerShape(24.dp),
            containerColor = appColors.dialogBackground
        )
    }

    // Backend Server URL Dialog
    if (showBackendUrlDialog) {
        AlertDialog(
            onDismissRequest = { showBackendUrlDialog = false },
            title = { Text("AI Backend Server URL", fontWeight = FontWeight.Bold, color = appColors.textPrimary) },
            text = {
                Column {
                    Text(
                        "Optional: set your local backend URL (e.g. http://192.168.1.10:5000) for physical-device testing, or leave blank for Emulator / adb reverse.",
                        fontSize = 12.sp,
                        color = appColors.textSecondary
                    )
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = backendUrlInput,
                        onValueChange = { backendUrlInput = it },
                        label = { Text("Backend Base URL") },
                        placeholder = { Text("http://192.168.1.10:5000") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    com.example.neuroclean.ai.assistant.AIAssistantClient.setConfiguredBaseUrl(context, backendUrlInput)
                    showBackendUrlDialog = false
                    Toast.makeText(context, "Backend URL preference saved", Toast.LENGTH_SHORT).show()
                }) { Text("Save") }
            },
            dismissButton = { OutlinedButton(onClick = { showBackendUrlDialog = false }) { Text("Cancel") } },
            shape = RoundedCornerShape(24.dp),
            containerColor = appColors.dialogBackground
        )
    }

    // About NeuroClean Dialog
    if (showAboutDialog) {
        AlertDialog(
            onDismissRequest = { showAboutDialog = false },
            title = { Text(strings.aboutNeuroClean, fontWeight = FontWeight.Bold, color = appColors.textPrimary) },
            text = {
                Text(
                    text = "NeuroClean provides real-time TFLite autoencoder denoising, body-part classification, brain tumour classification, Grad-CAM explainability, and AI-assisted clinical reporting. All results require review by a qualified physician.",
                    fontSize = 13.sp,
                    color = appColors.textSecondary
                )
            },
            confirmButton = { Button(onClick = { showAboutDialog = false }) { Text("OK") } },
            shape = RoundedCornerShape(24.dp),
            containerColor = appColors.dialogBackground
        )
    }

    // Terms & Privacy Dialog
    if (showTermsDialog) {
        AlertDialog(
            onDismissRequest = { showTermsDialog = false },
            title = { Text("Privacy & Medical Disclaimer", fontWeight = FontWeight.Bold, color = appColors.textPrimary) },
            text = {
                Text(
                    text = strings.aiDisclaimerNotice,
                    fontSize = 13.sp,
                    color = appColors.textSecondary
                )
            },
            confirmButton = { Button(onClick = { showTermsDialog = false }) { Text("OK") } },
            shape = RoundedCornerShape(24.dp),
            containerColor = appColors.dialogBackground
        )
    }

    // Delete Account Dialog
    if (showDeleteAccountDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteAccountDialog = false },
            title = { Text("Delete Account Permanently?", fontWeight = FontWeight.Bold, color = Color(0xFFDC2626)) },
            text = {
                Text(
                    "Are you sure you want to delete your NeuroClean account? This action is permanent.",
                    fontSize = 13.sp,
                    color = appColors.textSecondary
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteAccountDialog = false
                        val uidToDelete = currentUser?.uid
                        if (uidToDelete.isNullOrBlank()) {
                            onLogout()
                            return@Button
                        }
                        val collections = listOf("notifications", "mri_reports", "medicalReports", "analysisHistory")
                        collections.forEach { col ->
                            firestore.collection(col).whereEqualTo("userId", uidToDelete).get()
                                .addOnSuccessListener { snap ->
                                    snap.documents.forEach { it.reference.delete() }
                                }
                        }
                        firestore.collection("users").document(uidToDelete).delete()
                        currentUser.delete().addOnCompleteListener { task ->
                            if (task.isSuccessful) {
                                Toast.makeText(context, "Account Deleted", Toast.LENGTH_SHORT).show()
                                onLogout()
                            } else {
                                val errMsg = task.exception?.localizedMessage ?: "Please sign in again before deleting your account."
                                Toast.makeText(context, errMsg, Toast.LENGTH_LONG).show()
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFDC2626))
                ) { Text("Delete Permanently", fontWeight = FontWeight.Bold) }
            },
            dismissButton = { OutlinedButton(onClick = { showDeleteAccountDialog = false }) { Text("Cancel") } },
            shape = RoundedCornerShape(24.dp),
            containerColor = appColors.dialogBackground
        )
    }
}

@Composable
fun SettingsSwitchRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val appColors = LocalAppColors.current
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = appColors.cardBackground,
        border = BorderStroke(1.dp, appColors.cardBorder)
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Icon(icon, contentDescription = null, tint = appColors.primary, modifier = Modifier.size(22.dp))
                Spacer(Modifier.width(12.dp))
                Column {
                    Text(title, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = appColors.textPrimary)
                    Text(subtitle, fontSize = 12.sp, color = appColors.textSecondary)
                }
            }

            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = Color.White,
                    checkedTrackColor = appColors.primary
                )
            )
        }
    }
}

@Composable
fun SettingsClickableRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    val appColors = LocalAppColors.current
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() },
        shape = RoundedCornerShape(16.dp),
        color = appColors.cardBackground,
        border = BorderStroke(1.dp, appColors.cardBorder)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Icon(icon, contentDescription = null, tint = appColors.primary, modifier = Modifier.size(22.dp))
                Spacer(Modifier.width(12.dp))
                Column {
                    Text(title, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = appColors.textPrimary)
                    Text(subtitle, fontSize = 12.sp, color = appColors.textSecondary)
                }
            }

            Icon(Icons.Default.ChevronRight, contentDescription = null, tint = appColors.textSecondary)
        }
    }
}
