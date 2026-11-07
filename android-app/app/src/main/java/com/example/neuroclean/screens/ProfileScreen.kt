package com.example.neuroclean.screens

import android.content.Context
import android.widget.Toast
import androidx.activity.compose.BackHandler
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
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.neuroclean.ui.theme.LocalAppColors
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import java.text.SimpleDateFormat
import java.util.*

data class PatientProfileData(
    val uid: String = "",
    val fullName: String = "",
    val email: String = "",
    val phoneNumber: String = "",
    val dateOfBirth: String = "",
    val gender: String = "",
    val bloodGroup: String = "",
    val address: String = "",
    val emergencyContact: String = "",
    val profilePhotoUrl: String = "",
    val createdAt: String = "",
    val updatedAt: String = ""
)

data class DoctorProfileData(
    val uid: String = "",
    val fullName: String = "",
    val email: String = "",
    val phoneNumber: String = "",
    val registrationNumber: String = "",
    val specialization: String = "",
    val experienceYears: String = "",
    val clinicName: String = "",
    val verificationStatus: String = "Verified",
    val createdAt: String = "",
    val updatedAt: String = ""
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(
    role: String = "Patient",
    isDarkTheme: Boolean = false,
    onToggleTheme: ((Boolean) -> Unit)? = null,
    onNavigateToNotifications: (() -> Unit)? = null,
    onBack: () -> Unit,
    onLogout: () -> Unit = {}
) {
    val appColors = LocalAppColors.current
    val context = LocalContext.current
    val auth = FirebaseAuth.getInstance()
    val firestore = FirebaseFirestore.getInstance()
    val currentUser = auth.currentUser
    val uid = currentUser?.uid ?: "user_anonymous"
    val currentEmail = currentUser?.email ?: ""
    val defaultName = currentUser?.displayName?.takeIf { it.isNotBlank() }
        ?: currentEmail.substringBefore("@").replace(".", " ").split(" ")
            .joinToString(" ") { word -> word.replaceFirstChar { if (it.isLowerCase()) it.titlecase(Locale.getDefault()) else it.toString() } }
            .ifBlank { if (role.equals("Doctor", ignoreCase = true)) "Doctor" else "Patient" }

    BackHandler {
        onBack()
    }

    var patientProfile by remember {
        mutableStateOf(
            PatientProfileData(
                uid = uid,
                fullName = defaultName,
                email = currentEmail,
                phoneNumber = currentUser?.phoneNumber ?: ""
            )
        )
    }

    var doctorProfile by remember {
        mutableStateOf(
            DoctorProfileData(
                uid = uid,
                fullName = if (defaultName.startsWith("Dr.", ignoreCase = true)) defaultName else "Dr. $defaultName",
                email = currentEmail,
                phoneNumber = currentUser?.phoneNumber ?: "",
                specialization = "Neuro-Radiologist"
            )
        )
    }

    var detectedRole by remember { mutableStateOf(role) }
    var isLoading by remember { mutableStateOf(true) }
    var isSaving by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var showEditDialog by remember { mutableStateOf(false) }

    fun loadProfile() {
        isLoading = true
        errorMessage = null
        val dateFormat = SimpleDateFormat("MMM dd, yyyy", Locale.getDefault())

        firestore.collection("users").document(uid)
            .get()
            .addOnSuccessListener { userDoc ->
                val userRole = userDoc.getString("role") ?: role
                detectedRole = userRole

                if (userRole.equals("Doctor", ignoreCase = true)) {
                    firestore.collection("doctors").document(uid)
                        .get()
                        .addOnSuccessListener { doc ->
                            val data = doc.data ?: userDoc.data
                            if (data != null) {
                                val createdTs = data["createdAt"] as? Timestamp
                                val updatedTs = data["updatedAt"] as? Timestamp

                                doctorProfile = DoctorProfileData(
                                    uid = uid,
                                    fullName = (data["displayName"] as? String) ?: (data["fullName"] as? String) ?: (data["doctorName"] as? String) ?: doctorProfile.fullName,
                                    email = (data["email"] as? String) ?: doctorProfile.email,
                                    phoneNumber = (data["phoneNumber"] as? String) ?: (data["phone"] as? String) ?: doctorProfile.phoneNumber,
                                    registrationNumber = (data["registrationNumber"] as? String) ?: "",
                                    specialization = (data["specialization"] as? String) ?: (data["specialty"] as? String) ?: doctorProfile.specialization,
                                    experienceYears = data["experienceYears"]?.let { "$it Years" } ?: "",
                                    clinicName = (data["clinicName"] as? String) ?: "",
                                    verificationStatus = (data["verificationStatus"] as? String) ?: "Verified",
                                    createdAt = if (createdTs != null) dateFormat.format(createdTs.toDate()) else "N/A",
                                    updatedAt = if (updatedTs != null) dateFormat.format(updatedTs.toDate()) else "N/A"
                                )
                            }
                            isLoading = false
                        }
                        .addOnFailureListener {
                            isLoading = false
                        }
                } else {
                    firestore.collection("patients").document(uid)
                        .get()
                        .addOnSuccessListener { doc ->
                            val data = doc.data ?: userDoc.data
                            if (data != null) {
                                val createdTs = data["createdAt"] as? Timestamp
                                val updatedTs = data["updatedAt"] as? Timestamp

                                patientProfile = PatientProfileData(
                                    uid = uid,
                                    fullName = (data["fullName"] as? String) ?: (data["displayName"] as? String) ?: (data["name"] as? String) ?: patientProfile.fullName,
                                    email = (data["email"] as? String) ?: patientProfile.email,
                                    phoneNumber = (data["phoneNumber"] as? String) ?: (data["phone"] as? String) ?: patientProfile.phoneNumber,
                                    dateOfBirth = (data["dateOfBirth"] as? String) ?: "",
                                    gender = (data["gender"] as? String) ?: "",
                                    bloodGroup = (data["bloodGroup"] as? String) ?: "",
                                    address = (data["address"] as? String) ?: "",
                                    emergencyContact = (data["emergencyContact"] as? String) ?: "",
                                    createdAt = if (createdTs != null) dateFormat.format(createdTs.toDate()) else "N/A",
                                    updatedAt = if (updatedTs != null) dateFormat.format(updatedTs.toDate()) else "N/A"
                                )
                            }
                            isLoading = false
                        }
                        .addOnFailureListener {
                            isLoading = false
                        }
                }
            }
            .addOnFailureListener { e ->
                isLoading = false
                errorMessage = "Failed to load profile: ${e.message}"
            }
    }

    LaunchedEffect(uid) {
        loadProfile()
    }

    fun savePatientProfile(updated: PatientProfileData) {
        isSaving = true
        val now = Timestamp.now()
        val updateMap = mapOf(
            "uid" to uid,
            "fullName" to updated.fullName,
            "displayName" to updated.fullName,
            "email" to updated.email,
            "phoneNumber" to updated.phoneNumber,
            "dateOfBirth" to updated.dateOfBirth,
            "gender" to updated.gender,
            "bloodGroup" to updated.bloodGroup,
            "address" to updated.address,
            "emergencyContact" to updated.emergencyContact,
            "updatedAt" to now
        )

        firestore.collection("patients").document(uid)
            .set(updateMap, com.google.firebase.firestore.SetOptions.merge())
            .addOnSuccessListener {
                firestore.collection("users").document(uid).set(updateMap, com.google.firebase.firestore.SetOptions.merge())
                isSaving = false
                patientProfile = updated.copy(updatedAt = "Just Now")
                Toast.makeText(context, "Patient Profile Saved Successfully!", Toast.LENGTH_SHORT).show()
            }
            .addOnFailureListener { e ->
                isSaving = false
                Toast.makeText(context, "Error saving profile: ${e.message}", Toast.LENGTH_LONG).show()
            }
    }

    fun saveDoctorProfile(updated: DoctorProfileData) {
        isSaving = true
        val now = Timestamp.now()
        val updateMap = mapOf(
            "uid" to uid,
            "fullName" to updated.fullName,
            "displayName" to updated.fullName,
            "email" to updated.email,
            "phoneNumber" to updated.phoneNumber,
            "registrationNumber" to updated.registrationNumber,
            "specialization" to updated.specialization,
            "clinicName" to updated.clinicName,
            "updatedAt" to now
        )

        firestore.collection("doctors").document(uid)
            .set(updateMap, com.google.firebase.firestore.SetOptions.merge())
            .addOnSuccessListener {
                firestore.collection("users").document(uid).set(updateMap, com.google.firebase.firestore.SetOptions.merge())
                isSaving = false
                doctorProfile = updated.copy(updatedAt = "Just Now")
                Toast.makeText(context, "Doctor Profile Saved Successfully!", Toast.LENGTH_SHORT).show()
            }
            .addOnFailureListener { e ->
                isSaving = false
                Toast.makeText(context, "Error saving profile: ${e.message}", Toast.LENGTH_LONG).show()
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

        // Header Title
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (detectedRole.equals("Doctor", ignoreCase = true)) "Doctor Profile" else "Patient Profile",
                fontSize = 28.sp,
                fontWeight = FontWeight.Bold,
                color = appColors.textPrimary
            )

            Button(
                onClick = { showEditDialog = true },
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2563EB))
            ) {
                Icon(Icons.Default.Edit, contentDescription = "Edit", modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Edit Profile", fontWeight = FontWeight.Bold)
            }
        }

        Spacer(Modifier.height(18.dp))

        if (isLoading) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(200.dp),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = Color(0xFF2563EB))
            }
        } else if (errorMessage != null) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = Color(0xFFFEF2F2),
                border = BorderStroke(1.dp, Color(0xFFFCA5A5))
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(Icons.Default.Error, contentDescription = null, tint = Color(0xFFDC2626), modifier = Modifier.size(32.dp))
                    Spacer(Modifier.height(8.dp))
                    Text(errorMessage!!, color = Color(0xFF991B1B), fontSize = 13.sp)
                    Spacer(Modifier.height(12.dp))
                    Button(onClick = { loadProfile() }, colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFDC2626))) {
                        Text("Retry Loading Profile")
                    }
                }
            }
        } else {
            val isDoc = detectedRole.equals("Doctor", ignoreCase = true)
            val name = if (isDoc) doctorProfile.fullName else patientProfile.fullName
            val email = if (isDoc) doctorProfile.email else patientProfile.email

            // Profile Header Avatar Card
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                color = appColors.cardBackground,
                border = BorderStroke(1.5.dp, appColors.cardBorder),
                shadowElevation = 2.dp
            ) {
                Row(
                    modifier = Modifier.padding(20.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(70.dp)
                            .background(if (isDoc) Color(0xFF0D9488) else Color(0xFF2563EB), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = name.take(1).uppercase(),
                            fontSize = 30.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }

                    Spacer(Modifier.width(16.dp))

                    Column {
                        Text(
                            text = name,
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Bold,
                            color = appColors.textPrimary
                        )
                        Text(
                            text = email,
                            fontSize = 13.sp,
                            color = appColors.textSecondary
                        )
                        Spacer(Modifier.height(4.dp))
                        Surface(
                            color = if (isDoc) Color(0xFFCCFBF1) else Color(0xFFEFF6FF),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = "${if (isDoc) "Doctor" else "Patient"} UID: ${uid.take(12)}...",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isDoc) Color(0xFF0D9488) else Color(0xFF2563EB),
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(20.dp))

            Text("Medical & Account Details", fontSize = 17.sp, fontWeight = FontWeight.Bold, color = appColors.textPrimary)
            Spacer(Modifier.height(12.dp))

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = appColors.cardBackground,
                border = BorderStroke(1.dp, appColors.cardBorder)
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    if (isDoc) {
                        ProfileFieldRow(icon = Icons.Default.Badge, label = "Full Name", value = doctorProfile.fullName)
                        ProfileFieldRow(icon = Icons.Default.Email, label = "Email", value = doctorProfile.email)
                        ProfileFieldRow(icon = Icons.Default.Phone, label = "Phone Number", value = doctorProfile.phoneNumber)
                        ProfileFieldRow(icon = Icons.Default.Verified, label = "Registration No.", value = doctorProfile.registrationNumber)
                        ProfileFieldRow(icon = Icons.Default.MedicalServices, label = "Specialization", value = doctorProfile.specialization)
                        ProfileFieldRow(icon = Icons.Default.WorkHistory, label = "Experience", value = doctorProfile.experienceYears)
                        ProfileFieldRow(icon = Icons.Default.LocalHospital, label = "Clinic / Hospital", value = doctorProfile.clinicName)
                        ProfileFieldRow(icon = Icons.Default.CalendarToday, label = "Member Since", value = doctorProfile.createdAt)
                        ProfileFieldRow(icon = Icons.Default.Update, label = "Last Updated", value = doctorProfile.updatedAt)
                    } else {
                        ProfileFieldRow(icon = Icons.Default.Badge, label = "Full Name", value = patientProfile.fullName)
                        ProfileFieldRow(icon = Icons.Default.Email, label = "Email", value = patientProfile.email)
                        ProfileFieldRow(icon = Icons.Default.Phone, label = "Phone Number", value = patientProfile.phoneNumber.ifBlank { "Not provided" })
                        ProfileFieldRow(icon = Icons.Default.Cake, label = "Date of Birth", value = patientProfile.dateOfBirth)
                        ProfileFieldRow(icon = Icons.Default.Wc, label = "Gender", value = patientProfile.gender)
                        ProfileFieldRow(icon = Icons.Default.Bloodtype, label = "Blood Group", value = patientProfile.bloodGroup)
                        ProfileFieldRow(icon = Icons.Default.Home, label = "Address", value = patientProfile.address)
                        ProfileFieldRow(icon = Icons.Default.ContactPhone, label = "Emergency Contact", value = patientProfile.emergencyContact)
                        ProfileFieldRow(icon = Icons.Default.CalendarToday, label = "Created At", value = patientProfile.createdAt)
                        ProfileFieldRow(icon = Icons.Default.Update, label = "Updated At", value = patientProfile.updatedAt)
                    }
                }
            }

            Spacer(Modifier.height(20.dp))

            Text("App Preferences & Settings", fontSize = 17.sp, fontWeight = FontWeight.Bold, color = appColors.textPrimary)
            Spacer(Modifier.height(12.dp))

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = appColors.cardBackground,
                border = BorderStroke(1.dp, appColors.cardBorder)
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    // Dark Theme Toggle Row
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = if (isDarkTheme) Icons.Default.DarkMode else Icons.Default.LightMode,
                                contentDescription = null,
                                tint = appColors.primary,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(Modifier.width(12.dp))
                            Column {
                                Text("Dark Theme", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = appColors.textPrimary)
                                Text(
                                    if (isDarkTheme) "Dark mode enabled" else "Light mode active",
                                    fontSize = 12.sp,
                                    color = appColors.textSecondary
                                )
                            }
                        }
                        Switch(
                            checked = isDarkTheme,
                            onCheckedChange = { onToggleTheme?.invoke(it) },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = appColors.primary
                            )
                        )
                    }

                    HorizontalDivider(color = appColors.cardBorder, modifier = Modifier.padding(vertical = 8.dp))

                    // Notifications Navigation Row
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onNavigateToNotifications?.invoke() }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Notifications,
                                contentDescription = null,
                                tint = appColors.primary,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(Modifier.width(12.dp))
                            Column {
                                Text("Notifications", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = appColors.textPrimary)
                                Text("View scan alerts and medical updates", fontSize = 12.sp, color = appColors.textSecondary)
                            }
                        }
                        Icon(
                            imageVector = Icons.Default.ChevronRight,
                            contentDescription = "Open Notifications",
                            tint = appColors.textSecondary
                        )
                    }
                }
            }

            Spacer(Modifier.height(24.dp))

            // Logout Account Action
            OutlinedButton(
                onClick = {
                    auth.signOut()
                    onLogout()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFDC2626)),
                border = BorderStroke(1.dp, Color(0xFFFCA5A5))
            ) {
                Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Logout Account", fontSize = 15.sp, fontWeight = FontWeight.Bold)
            }
        }

        Spacer(Modifier.height(28.dp))
    }

    // Role-Aware Edit Profile Dialog
    if (showEditDialog) {
        val isDoc = detectedRole.equals("Doctor", ignoreCase = true)

        var tempName by remember { mutableStateOf(if (isDoc) doctorProfile.fullName else patientProfile.fullName) }
        var tempPhone by remember { mutableStateOf(if (isDoc) doctorProfile.phoneNumber else patientProfile.phoneNumber) }
        var tempSpec by remember { mutableStateOf(doctorProfile.specialization) }
        var tempReg by remember { mutableStateOf(doctorProfile.registrationNumber) }
        var tempClinic by remember { mutableStateOf(doctorProfile.clinicName) }

        var tempDob by remember { mutableStateOf(patientProfile.dateOfBirth) }
        var tempGender by remember { mutableStateOf(patientProfile.gender) }
        var tempBlood by remember { mutableStateOf(patientProfile.bloodGroup) }
        var tempAddress by remember { mutableStateOf(patientProfile.address) }
        var tempEmergency by remember { mutableStateOf(patientProfile.emergencyContact) }

        AlertDialog(
            onDismissRequest = { showEditDialog = false },
            title = { Text(if (isDoc) "Edit Doctor Profile" else "Edit Patient Profile", fontWeight = FontWeight.Bold, fontSize = 18.sp) },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                ) {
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
                    Spacer(Modifier.height(8.dp))

                    if (isDoc) {
                        OutlinedTextField(
                            value = tempReg,
                            onValueChange = { tempReg = it },
                            label = { Text("Medical Registration Number") },
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(8.dp))
                        OutlinedTextField(
                            value = tempSpec,
                            onValueChange = { tempSpec = it },
                            label = { Text("Specialization") },
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(8.dp))
                        OutlinedTextField(
                            value = tempClinic,
                            onValueChange = { tempClinic = it },
                            label = { Text("Clinic / Hospital Name") },
                            modifier = Modifier.fillMaxWidth()
                        )
                    } else {
                        OutlinedTextField(
                            value = tempDob,
                            onValueChange = { tempDob = it },
                            label = { Text("Date of Birth (YYYY-MM-DD)") },
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(8.dp))
                        OutlinedTextField(
                            value = tempGender,
                            onValueChange = { tempGender = it },
                            label = { Text("Gender") },
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(8.dp))
                        OutlinedTextField(
                            value = tempBlood,
                            onValueChange = { tempBlood = it },
                            label = { Text("Blood Group") },
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(8.dp))
                        OutlinedTextField(
                            value = tempAddress,
                            onValueChange = { tempAddress = it },
                            label = { Text("Address") },
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(8.dp))
                        OutlinedTextField(
                            value = tempEmergency,
                            onValueChange = { tempEmergency = it },
                            label = { Text("Emergency Contact") },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            },
            confirmButton = {
                if (isSaving) {
                    CircularProgressIndicator(modifier = Modifier.size(24.dp))
                } else {
                    Button(
                        onClick = {
                            showEditDialog = false
                            if (isDoc) {
                                val updated = doctorProfile.copy(
                                    fullName = tempName,
                                    phoneNumber = tempPhone,
                                    registrationNumber = tempReg,
                                    specialization = tempSpec,
                                    clinicName = tempClinic
                                )
                                saveDoctorProfile(updated)
                            } else {
                                val updated = patientProfile.copy(
                                    fullName = tempName,
                                    phoneNumber = tempPhone,
                                    dateOfBirth = tempDob,
                                    gender = tempGender,
                                    bloodGroup = tempBlood,
                                    address = tempAddress,
                                    emergencyContact = tempEmergency
                                )
                                savePatientProfile(updated)
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2563EB))
                    ) {
                        Text("Save Changes", fontWeight = FontWeight.Bold)
                    }
                }
            },
            dismissButton = {
                OutlinedButton(onClick = { showEditDialog = false }) {
                    Text("Cancel")
                }
            },
            shape = RoundedCornerShape(24.dp),
            containerColor = appColors.surface
        )
    }
}

@Composable
private fun ProfileFieldRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    value: String
) {
    val appColors = LocalAppColors.current
    val displayVal = if (value.isBlank()) "Not provided" else value
    Column {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(icon, contentDescription = null, tint = appColors.primary, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(10.dp))
                Text(label, fontSize = 13.sp, color = appColors.textSecondary)
            }
            Text(
                text = displayVal,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = if (value.isBlank()) appColors.textMuted else appColors.textPrimary
            )
        }
        HorizontalDivider(color = appColors.cardBorder)
    }
}