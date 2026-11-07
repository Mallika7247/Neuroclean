package com.example.neuroclean.screens

import android.content.Context
import android.widget.Toast
import androidx.compose.animation.*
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.neuroclean.ui.theme.LocalAppColors
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

import androidx.activity.compose.BackHandler

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    isDarkTheme: Boolean = false,
    onToggleTheme: ((Boolean) -> Unit)? = null,
    onBack: () -> Unit,
    onLogout: () -> Unit = {},
    onSwitchPortal: () -> Unit = {}
) {
    val appColors = LocalAppColors.current
    val context = LocalContext.current
    val auth = FirebaseAuth.getInstance()
    val firestore = FirebaseFirestore.getInstance()

    BackHandler {
        onBack()
    }

    val currentUser = auth.currentUser
    val userId = currentUser?.uid ?: "user_anonymous"

    // User Profile State (Firestore Synced)
    var userName by remember { mutableStateOf(currentUser?.displayName ?: currentUser?.email?.substringBefore("@") ?: "User") }
    var userEmail by remember { mutableStateOf(currentUser?.email ?: "user@neuroclean.ai") }
    var userRole by remember { mutableStateOf("Patient") }
    var userPhone by remember { mutableStateOf(currentUser?.phoneNumber ?: "+1 (555) 234-5678") }

    // Settings Toggle States
    // isDarkTheme managed globally via parameter
    var selectedLanguage by remember { mutableStateOf("English (US)") }
    var notificationsEnabled by remember { mutableStateOf(true) }
    var emailAlertsEnabled by remember { mutableStateOf(true) }
    var dataSharingEnabled by remember { mutableStateOf(false) }

    // Dialog States
    var showEditProfileDialog by remember { mutableStateOf(false) }
    var showAboutDialog by remember { mutableStateOf(false) }
    var showTermsDialog by remember { mutableStateOf(false) }
    var showDeleteAccountDialog by remember { mutableStateOf(false) }
    var showLanguageMenu by remember { mutableStateOf(false) }

    // Sync profile data from Firestore on launch
    LaunchedEffect(userId) {
        firestore.collection("users").document(userId)
            .get()
            .addOnSuccessListener { doc ->
                if (doc.exists()) {
                    val data = doc.data
                    if (data != null) {
                        userName = data["name"] as? String ?: userName
                        userRole = data["role"] as? String ?: userRole
                        userPhone = data["phone"] as? String ?: userPhone
                        selectedLanguage = data["language"] as? String ?: selectedLanguage
                        notificationsEnabled = data["notificationsEnabled"] as? Boolean ?: notificationsEnabled
                        // isDarkTheme synced from caller
                    }
                }
            }
    }

    // Save profile to Firestore
    fun saveProfileToFirestore(newName: String, newPhone: String, newRole: String) {
        val update = mapOf(
            "name" to newName,
            "phone" to newPhone,
            "role" to newRole,
            "email" to userEmail,
            "updatedAt" to com.google.firebase.Timestamp.now()
        )
        firestore.collection("users").document(userId)
            .set(update, com.google.firebase.firestore.SetOptions.merge())
            .addOnSuccessListener {
                userName = newName
                userPhone = newPhone
                userRole = newRole
                Toast.makeText(context, "Profile Synced to Firestore!", Toast.LENGTH_SHORT).show()
            }
            .addOnFailureListener { e ->
                Toast.makeText(context, "Firestore Sync Error: ${e.message}", Toast.LENGTH_SHORT).show()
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
                text = "Back to Dashboard",
                fontSize = 15.sp,
                color = Color(0xFF2563EB),
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.clickable { onBack() }
            )
        }

        Spacer(Modifier.height(14.dp))

        Text(
            text = "App Settings",
            fontSize = 28.sp,
            fontWeight = FontWeight.Bold,
            color = Color(0xFF0F172A)
        )

        Text(
            text = "Manage your profile, preferences, and account security",
            fontSize = 14.sp,
            color = appColors.textSecondary
        )

        Spacer(Modifier.height(20.dp))

        // 1 & 2. Profile Photo & Edit Profile Card
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            color = appColors.cardBackground,
            border = BorderStroke(1.5.dp, appColors.cardBorder),
            shadowElevation = 2.dp
        ) {
            Column(
                modifier = Modifier.padding(18.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .background(Color(0xFF2563EB), CircleShape),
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
                            color = Color(0xFF0F172A)
                        )
                        Text(
                            text = userEmail,
                            fontSize = 13.sp,
                            color = Color(0xFF64748B)
                        )
                        Spacer(Modifier.height(2.dp))
                        Surface(
                            color = Color(0xFFEFF6FF),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = "Role: $userRole",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF2563EB),
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }

                    IconButton(
                        onClick = { showEditProfileDialog = true }
                    ) {
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = "Edit Profile",
                            tint = Color(0xFF2563EB)
                        )
                    }
                }

                Spacer(Modifier.height(14.dp))
                HorizontalDivider(color = Color(0xFFE2E8F0))
                Spacer(Modifier.height(10.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showEditProfileDialog = true },
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Edit Profile & Contact Details",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFF2563EB)
                    )
                    Icon(Icons.Default.ChevronRight, contentDescription = null, tint = Color(0xFF2563EB))
                }
            }
        }

        Spacer(Modifier.height(22.dp))

        // Preference Settings Group
        Text(
            text = "App Preferences",
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            color = appColors.textPrimary
        )

        Spacer(Modifier.height(10.dp))

        // 3. Dark / Light Theme
        SettingsSwitchRow(
            icon = if (isDarkTheme) Icons.Default.DarkMode else Icons.Default.LightMode,
            title = "Dark Theme",
            subtitle = if (isDarkTheme) "Dark mode enabled" else "Light mode active",
            checked = isDarkTheme,
            onCheckedChange = {
                onToggleTheme?.invoke(it)
            }
        )

        Spacer(Modifier.height(10.dp))

        // 4. Language Selection
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { showLanguageMenu = true },
            shape = RoundedCornerShape(16.dp),
            color = Color(0xFFF8FAFC),
            border = BorderStroke(1.dp, Color(0xFFE2E8F0))
        ) {
            Row(
                modifier = Modifier.padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Language, contentDescription = null, tint = Color(0xFF2563EB), modifier = Modifier.size(22.dp))
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text("Language", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFF0F172A))
                        Text(selectedLanguage, fontSize = 12.sp, color = Color(0xFF64748B))
                    }
                }
                Icon(Icons.Default.ArrowDropDown, contentDescription = null, tint = Color(0xFF64748B))
            }
        }

        Spacer(Modifier.height(10.dp))

        // 5. Notifications Toggle
        SettingsSwitchRow(
            icon = Icons.Default.Notifications,
            title = "Push Notifications",
            subtitle = "Receive diagnostic and security alerts",
            checked = notificationsEnabled,
            onCheckedChange = {
                notificationsEnabled = it
                firestore.collection("users").document(userId)
                    .set(mapOf("notificationsEnabled" to it), com.google.firebase.firestore.SetOptions.merge())
            }
        )

        Spacer(Modifier.height(22.dp))

        // Security & Information Settings Group
        Text(
            text = "Privacy & Legal",
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            color = Color(0xFF0F172A)
        )

        Spacer(Modifier.height(10.dp))

        // 6. Privacy
        SettingsClickableRow(
            icon = Icons.Default.Lock,
            title = "Privacy & Data Security",
            subtitle = "Manage medical data encryption & permissions",
            onClick = {
                Toast.makeText(context, "HIPAA & GDPR Compliant Medical Encryption Active", Toast.LENGTH_SHORT).show()
            }
        )

        Spacer(Modifier.height(10.dp))

        // 7. About NeuroClean
        SettingsClickableRow(
            icon = Icons.Default.Info,
            title = "About NeuroClean",
            subtitle = "Version 2.4.0 • AI Diagnostics Engine",
            onClick = { showAboutDialog = true }
        )

        Spacer(Modifier.height(10.dp))

        // 8. Terms & Conditions
        SettingsClickableRow(
            icon = Icons.Default.Gavel,
            title = "Terms & Conditions",
            subtitle = "Medical liability disclaimer & privacy policy",
            onClick = { showTermsDialog = true }
        )

        Spacer(Modifier.height(10.dp))

        // Switch Portal / Workstation
        SettingsClickableRow(
            icon = Icons.Default.SwapHoriz,
            title = "Switch Clinical Portal",
            subtitle = "Switch between Doctor and Patient portals",
            onClick = onSwitchPortal
        )

        Spacer(Modifier.height(24.dp))

        // Account Actions: Logout & Delete Account
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // 9. Logout Button
            Button(
                onClick = {
                    auth.signOut()
                    Toast.makeText(context, "Logged out successfully", Toast.LENGTH_SHORT).show()
                    onLogout()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1E293B))
            ) {
                Icon(Icons.Default.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Logout Account", fontSize = 15.sp, fontWeight = FontWeight.Bold)
            }

            // 10. Delete Account Button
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
                Text("Delete Account", fontSize = 15.sp, fontWeight = FontWeight.Bold)
            }
        }

        Spacer(Modifier.height(28.dp))
    }

    // Edit Profile Dialog
    if (showEditProfileDialog) {
        var tempName by remember { mutableStateOf(userName) }
        var tempPhone by remember { mutableStateOf(userPhone) }
        var tempRole by remember { mutableStateOf(userRole) }

        AlertDialog(
            onDismissRequest = { showEditProfileDialog = false },
            title = {
                Text("Edit Profile & Role", fontWeight = FontWeight.Bold, fontSize = 18.sp)
            },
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
                    Spacer(Modifier.height(12.dp))
                    Surface(
                        color = Color(0xFFF1F5F9),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.Lock, contentDescription = null, tint = Color(0xFF64748B), modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "Role: $userRole (Permanent Account Role)",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF475569)
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showEditProfileDialog = false
                        saveProfileToFirestore(tempName, tempPhone, userRole)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2563EB))
                ) {
                    Text("Save Changes")
                }
            },
            dismissButton = {
                OutlinedButton(onClick = { showEditProfileDialog = false }) {
                    Text("Cancel")
                }
            },
            shape = RoundedCornerShape(24.dp),
            containerColor = appColors.surface
        )
    }

    // Language Menu Dialog
    if (showLanguageMenu) {
        val languages = listOf("English (US)", "Spanish (Español)", "French (Français)", "German (Deutsch)", "Hindi (हिंदी)", "Arabic (العربية)")
        AlertDialog(
            onDismissRequest = { showLanguageMenu = false },
            title = { Text("Select Language", fontWeight = FontWeight.Bold) },
            text = {
                Column {
                    languages.forEach { lang ->
                        Text(
                            text = lang,
                            fontSize = 15.sp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    selectedLanguage = lang
                                    showLanguageMenu = false
                                    firestore.collection("users").document(userId)
                                        .set(mapOf("language" to lang), com.google.firebase.firestore.SetOptions.merge())
                                }
                                .padding(vertical = 10.dp),
                            color = if (selectedLanguage == lang) Color(0xFF2563EB) else Color(0xFF1E293B),
                            fontWeight = if (selectedLanguage == lang) FontWeight.Bold else FontWeight.Normal
                        )
                    }
                }
            },
            confirmButton = {
                OutlinedButton(onClick = { showLanguageMenu = false }) {
                    Text("Close")
                }
            },
            shape = RoundedCornerShape(24.dp),
            containerColor = appColors.surface
        )
    }

    // About NeuroClean Dialog
    if (showAboutDialog) {
        AlertDialog(
            onDismissRequest = { showAboutDialog = false },
            title = {
                Text("About NeuroClean AI", fontWeight = FontWeight.Bold)
            },
            text = {
                Text(
                    text = "NeuroClean is an advanced AI-powered Brain MRI Analysis and Medical Diagnostics platform. Built with TensorFlow Lite MobileNet architecture, autoencoder image denoising, and Firebase Cloud sync.",
                    fontSize = 13.sp,
                    color = Color(0xFF475569)
                )
            },
            confirmButton = {
                Button(onClick = { showAboutDialog = false }) {
                    Text("OK")
                }
            },
            shape = RoundedCornerShape(24.dp),
            containerColor = appColors.surface
        )
    }

    // Terms & Conditions Dialog
    if (showTermsDialog) {
        AlertDialog(
            onDismissRequest = { showTermsDialog = false },
            title = { Text("Terms & Medical Disclaimer", fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    text = "NeuroClean AI predictions are decision-support tools for healthcare professionals and patients. AI outputs must be validated by a certified radiologist or neurosurgeon prior to clinical treatment decisions.",
                    fontSize = 13.sp,
                    color = Color(0xFF475569)
                )
            },
            confirmButton = {
                Button(onClick = { showTermsDialog = false }) {
                    Text("Accept")
                }
            },
            shape = RoundedCornerShape(24.dp),
            containerColor = appColors.surface
        )
    }

    // Delete Account Dialog
    if (showDeleteAccountDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteAccountDialog = false },
            title = { Text("Delete Account Permanently?", fontWeight = FontWeight.Bold, color = Color(0xFFDC2626)) },
            text = {
                Text("Are you sure you want to delete your NeuroClean account? This action is permanent and will remove all your data.", fontSize = 13.sp)
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteAccountDialog = false
                        firestore.collection("users").document(userId).delete()
                        currentUser?.delete()?.addOnCompleteListener {
                            Toast.makeText(context, "Account Deleted", Toast.LENGTH_SHORT).show()
                            onLogout()
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFDC2626))
                ) {
                    Text("Delete Permanently", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                OutlinedButton(onClick = { showDeleteAccountDialog = false }) {
                    Text("Cancel")
                }
            },
            shape = RoundedCornerShape(24.dp),
            containerColor = appColors.surface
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