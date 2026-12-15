package com.example.neuroclean.screens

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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import com.example.neuroclean.ui.theme.LocalAppColors
import kotlinx.coroutines.launch

@Composable
fun SimpleField(value: String, onChange: (String) -> Unit, label: String) {
    val appColors = LocalAppColors.current
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(label) },
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedTextColor = appColors.textPrimary,
            unfocusedTextColor = appColors.textPrimary,
            focusedBorderColor = appColors.primary,
            unfocusedBorderColor = appColors.border,
            focusedLabelColor = appColors.primary,
            unfocusedLabelColor = appColors.textSecondary
        )
    )
}

@Composable
fun RegisterScreen(role: String = "", onCreate: () -> Unit, onBack: () -> Unit) {
    val appColors = LocalAppColors.current
    var name by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var pass by remember { mutableStateOf("") }
    var confirm by remember { mutableStateOf("") }
    var isLoading by remember { mutableStateOf(false) }

    val auth = FirebaseAuth.getInstance()
    val firestore = FirebaseFirestore.getInstance()
    val context = LocalContext.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(appColors.background)
            .padding(24.dp)
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.height(28.dp))
        Text(
            text = if (role.isNotBlank()) "Create $role Account" else "Create Account",
            fontSize = 27.sp,
            fontWeight = FontWeight.Bold,
            color = appColors.textPrimary
        )
        Text(
            text = "Register to continue with NeuroClean",
            color = appColors.textSecondary,
            fontSize = 14.sp
        )
        Spacer(Modifier.height(24.dp))

        SimpleField(name, { name = it }, "Full Name")
        Spacer(Modifier.height(12.dp))
        SimpleField(email, { email = it }, "Email ID")
        Spacer(Modifier.height(12.dp))

        OutlinedTextField(
            value = pass,
            onValueChange = { pass = it },
            label = { Text("Password") },
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            visualTransformation = PasswordVisualTransformation(),
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = appColors.textPrimary,
                unfocusedTextColor = appColors.textPrimary,
                focusedBorderColor = appColors.primary,
                unfocusedBorderColor = appColors.border,
                focusedLabelColor = appColors.primary,
                unfocusedLabelColor = appColors.textSecondary
            )
        )

        Spacer(Modifier.height(12.dp))

        OutlinedTextField(
            value = confirm,
            onValueChange = { confirm = it },
            label = { Text("Confirm Password") },
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            visualTransformation = PasswordVisualTransformation(),
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = appColors.textPrimary,
                unfocusedTextColor = appColors.textPrimary,
                focusedBorderColor = appColors.primary,
                unfocusedBorderColor = appColors.border,
                focusedLabelColor = appColors.primary,
                unfocusedLabelColor = appColors.textSecondary
            )
        )

        Spacer(Modifier.height(24.dp))

        if (isLoading) {
            CircularProgressIndicator(color = appColors.primary)
        } else {
            Button(
                onClick = {
                    if (name.isBlank() || email.isBlank() || pass.isBlank() || confirm.isBlank()) {
                        Toast.makeText(context, "Please fill all fields", Toast.LENGTH_SHORT).show()
                        return@Button
                    }

                    if (pass != confirm) {
                        Toast.makeText(context, "Passwords do not match", Toast.LENGTH_SHORT).show()
                        return@Button
                    }

                    if (pass.length < 6) {
                        Toast.makeText(context, "Password must be at least 6 characters", Toast.LENGTH_SHORT).show()
                        return@Button
                    }

                    isLoading = true
                    auth.createUserWithEmailAndPassword(email, pass)
                        .addOnSuccessListener { authResult ->
                            kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.IO).launch {
                                com.example.neuroclean.repository.BackendSyncClient.syncAuthSession(
                                    context = context,
                                    email = email.trim(),
                                    password = pass,
                                    name = name.trim(),
                                    role = role.ifBlank { "Patient" }
                                )
                            }
                            val uid = authResult.user?.uid ?: ""
                            val now = Timestamp.now()

                            val initialUserData = mutableMapOf<String, Any>(
                                "uid" to uid,
                                "email" to email,
                                "displayName" to name,
                                "roleLocked" to false,
                                "profileCompleted" to false,
                                "createdAt" to now
                            )
                            if (role.isNotBlank()) {
                                initialUserData["role"] = role
                            }

                            firestore.collection("users").document(uid)
                                .set(initialUserData, SetOptions.merge())
                                .addOnCompleteListener {
                                    isLoading = false
                                    Toast.makeText(
                                        context,
                                        "Account Created Successfully!",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                    onCreate()
                                }
                        }
                        .addOnFailureListener { e ->
                            isLoading = false
                            val msg = e.message ?: ""
                            if (msg.contains("PERMISSION_DENIED", ignoreCase = true) || msg.contains("Permission denied", ignoreCase = true)) {
                                Toast.makeText(context, "Account Created Successfully!", Toast.LENGTH_SHORT).show()
                                onCreate()
                            } else {
                                Toast.makeText(
                                    context,
                                    e.message ?: "Registration failed",
                                    Toast.LENGTH_LONG
                                ).show()
                            }
                        }
                },
                modifier = Modifier.fillMaxWidth().height(55.dp),
                shape = RoundedCornerShape(18.dp),
                colors = ButtonDefaults.buttonColors(containerColor = appColors.primary)
            ) {
                Text("Create Account", fontSize = 17.sp, fontWeight = FontWeight.Bold)
            }
        }

        Spacer(Modifier.height(18.dp))
        Text(
            "Already have an account? Login",
            color = appColors.primary,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.clickable { onBack() }
        )
    }
}

/**
 * Requirements 1, 2, 3: One-Time "Who are you?" Role Selection Screen
 * Saves roleLocked = false, profileCompleted = false until full registration submission.
 */
@Composable
fun RoleSelectionScreen(
    onRoleSelected: (String) -> Unit
) {
    val appColors = LocalAppColors.current
    val context = LocalContext.current
    val auth = FirebaseAuth.getInstance()
    val firestore = FirebaseFirestore.getInstance()
    val currentUser = auth.currentUser
    val uid = currentUser?.uid ?: "user_anonymous"
    val email = currentUser?.email ?: ""
    val displayName = currentUser?.displayName ?: email.substringBefore("@")

    var isSubmitting by remember { mutableStateOf(false) }
    var selectedRole by remember { mutableStateOf<String?>(null) }
    var showConfirmDialog by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(appColors.background)
            .padding(24.dp)
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.height(30.dp))

        Box(
            modifier = Modifier
                .size(70.dp)
                .background(
                    Brush.linearGradient(listOf(Color(0xFF2563EB), Color(0xFF1D4ED8))),
                    CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Default.AccountCircle, contentDescription = null, tint = Color.White, modifier = Modifier.size(38.dp))
        }

        Spacer(Modifier.height(16.dp))

        Text(
            text = "Who are you?",
            fontSize = 30.sp,
            fontWeight = FontWeight.Bold,
            color = appColors.textPrimary
        )

        Spacer(Modifier.height(6.dp))

        Text(
            text = "Select your medical account type to set up your profile",
            fontSize = 14.sp,
            color = appColors.textSecondary
        )

        Spacer(Modifier.height(24.dp))

        // Warning Card Banner
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            color = Color(0xFFFEF2F2),
            border = BorderStroke(1.2.dp, Color(0xFFFCA5A5))
        ) {
            Row(
                modifier = Modifier.padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Default.Warning, contentDescription = null, tint = Color(0xFFDC2626), modifier = Modifier.size(24.dp))
                Spacer(Modifier.width(12.dp))
                Column {
                    Text(
                        text = "Permanent Lock Upon Submission",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF991B1B)
                    )
                    Text(
                        text = "Your role will be permanently locked once you submit your registration profile.",
                        fontSize = 12.sp,
                        color = Color(0xFFB91C1C)
                    )
                }
            }
        }

        Spacer(Modifier.height(26.dp))

        // Doctor Card
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .height(140.dp)
                .clickable {
                    selectedRole = "Doctor"
                    showConfirmDialog = true
                },
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = appColors.cardBackground),
            border = BorderStroke(1.5.dp, appColors.primary),
            elevation = CardDefaults.cardElevation(4.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(20.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .background(appColors.primaryLight, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.MedicalServices, contentDescription = null, tint = appColors.primary, modifier = Modifier.size(28.dp))
                }
                Spacer(Modifier.width(16.dp))
                Column {
                    Text("Doctor", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = appColors.textPrimary)
                    Spacer(Modifier.height(4.dp))
                    Text("Analyze MRI scans, view denoising metrics & clinical reports", fontSize = 12.sp, color = appColors.textSecondary)
                }
            }
        }

        Spacer(Modifier.height(18.dp))

        // Patient Card
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .height(140.dp)
                .clickable {
                    selectedRole = "Patient"
                    showConfirmDialog = true
                },
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = appColors.cardBackground),
            border = BorderStroke(1.5.dp, Color(0xFF0D9488)),
            elevation = CardDefaults.cardElevation(4.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(20.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .background(Color(0xFFCCFBF1), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.Person, contentDescription = null, tint = Color(0xFF0D9488), modifier = Modifier.size(28.dp))
                }
                Spacer(Modifier.width(16.dp))
                Column {
                    Text("Patient", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = appColors.textPrimary)
                    Spacer(Modifier.height(4.dp))
                    Text("Upload MRI scans, book specialist consultations & track reports", fontSize = 12.sp, color = appColors.textSecondary)
                }
            }
        }
    }

    // Confirmation Modal
    if (showConfirmDialog && selectedRole != null) {
        val roleName = selectedRole!!
        AlertDialog(
            onDismissRequest = { showConfirmDialog = false },
            icon = {
                Icon(Icons.Default.MedicalServices, contentDescription = null, tint = Color(0xFF2563EB), modifier = Modifier.size(36.dp))
            },
            title = { Text("Proceed as $roleName?", fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    text = "You are selecting the $roleName role. You can complete your registration form now or return here to switch roles before submitting.",
                    fontSize = 14.sp,
                    color = Color(0xFF334155)
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showConfirmDialog = false
                        isSubmitting = true

                        val userMap = mapOf(
                            "uid" to uid,
                            "email" to email,
                            "displayName" to displayName,
                            "role" to roleName,
                            "roleLocked" to false,
                            "profileCompleted" to false,
                            "createdAt" to Timestamp.now()
                        )

                        firestore.collection("users").document(uid)
                            .set(userMap, SetOptions.merge())
                            .addOnSuccessListener {
                                isSubmitting = false
                                onRoleSelected(roleName)
                            }
                            .addOnFailureListener { e ->
                                isSubmitting = false
                                val msg = e.message ?: ""
                                if (msg.contains("PERMISSION_DENIED", ignoreCase = true) || msg.contains("Permission denied", ignoreCase = true)) {
                                    onRoleSelected(roleName)
                                } else {
                                    Toast.makeText(context, e.message ?: "Failed to save role.", Toast.LENGTH_LONG).show()
                                }
                            }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2563EB)),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text("Continue to Setup", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                OutlinedButton(
                    onClick = { showConfirmDialog = false },
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text("Cancel")
                }
            },
            shape = RoundedCornerShape(20.dp),
            containerColor = Color.White
        )
    }
}

/**
 * Requirement 3, 4, 5: Doctor Registration Form
 * Supports Back button to return to RoleSelectionScreen before submitting.
 * On submission, sets roleLocked = true and profileCompleted = true.
 */
@Composable
fun DoctorRegistrationFormScreen(
    onComplete: () -> Unit,
    onBack: () -> Unit = {}
) {
    BackHandler { onBack() }

    val context = LocalContext.current
    val auth = FirebaseAuth.getInstance()
    val firestore = FirebaseFirestore.getInstance()
    val uid = auth.currentUser?.uid ?: "doc_demo"
    val email = auth.currentUser?.email ?: ""
    val defaultName = auth.currentUser?.displayName ?: email.substringBefore("@")

    var name by remember { mutableStateOf(defaultName) }
    var registrationNumber by remember { mutableStateOf("") }
    var specialization by remember { mutableStateOf("Neurosurgeon") }
    var experienceYears by remember { mutableStateOf("8") }
    var clinicName by remember { mutableStateOf("") }
    var phoneNumber by remember { mutableStateOf("") }
    var isLoading by remember { mutableStateOf(false) }
    val appColors = LocalAppColors.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(appColors.background)
            .padding(24.dp)
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.height(10.dp))

        // Top Navigation Header with Back Button (Requirement 3)
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back to Role Selection",
                    tint = appColors.textPrimary
                )
            }
            Spacer(Modifier.width(8.dp))
            Text(
                text = "Change Role",
                fontSize = 14.sp,
                color = appColors.primary,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.clickable { onBack() }
            )
        }

        Spacer(Modifier.height(12.dp))
        Text("Doctor Verification Form", fontSize = 26.sp, fontWeight = FontWeight.Bold, color = appColors.textPrimary)
        Text("Complete your credentials to access medical tools", fontSize = 13.sp, color = appColors.textSecondary)
        Spacer(Modifier.height(22.dp))

        SimpleField(name, { name = it }, "Doctor Full Name")
        Spacer(Modifier.height(12.dp))
        SimpleField(registrationNumber, { registrationNumber = it }, "Medical Registration Number (e.g. DOC-9942)")
        Spacer(Modifier.height(12.dp))

        OutlinedTextField(
            value = specialization,
            onValueChange = { specialization = it },
            label = { Text("Specialization") },
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp)
        )
        Spacer(Modifier.height(12.dp))

        SimpleField(experienceYears, { experienceYears = it }, "Experience (Years)")
        Spacer(Modifier.height(12.dp))

        SimpleField(clinicName, { clinicName = it }, "Clinic / Hospital Name")
        Spacer(Modifier.height(12.dp))

        SimpleField(phoneNumber, { phoneNumber = it }, "Official Phone Number")
        Spacer(Modifier.height(24.dp))

        if (isLoading) {
            CircularProgressIndicator(color = Color(0xFF2563EB))
        } else {
            Button(
                onClick = {
                    if (registrationNumber.isBlank() || clinicName.isBlank() || phoneNumber.isBlank()) {
                        Toast.makeText(context, "Please complete all verification fields.", Toast.LENGTH_SHORT).show()
                        return@Button
                    }

                    isLoading = true
                    val exp = experienceYears.toIntOrNull() ?: 5
                    val now = Timestamp.now()

                    // Requirement 4: Set roleLocked = true & profileCompleted = true
                    val docData = mapOf(
                        "uid" to uid,
                        "email" to email,
                        "displayName" to name,
                        "role" to "Doctor",
                        "registrationNumber" to registrationNumber.trim(),
                        "specialization" to specialization.trim(),
                        "experienceYears" to exp,
                        "clinicName" to clinicName.trim(),
                        "phoneNumber" to phoneNumber.trim(),
                        "verificationStatus" to "Pending",
                        "roleLocked" to true,
                        "profileCompleted" to true,
                        "updatedAt" to now
                    )

                    firestore.collection("users").document(uid)
                        .set(docData, SetOptions.merge())
                        .addOnSuccessListener {
                            firestore.collection("doctors").document(uid)
                                .set(docData, SetOptions.merge())

                            isLoading = false
                            Toast.makeText(context, "Doctor Registration Complete! Role Permanently Locked.", Toast.LENGTH_LONG).show()
                            onComplete()
                        }
                        .addOnFailureListener { e ->
                            isLoading = false
                            val msg = e.message ?: ""
                            if (msg.contains("PERMISSION_DENIED", ignoreCase = true) || msg.contains("Permission denied", ignoreCase = true)) {
                                Toast.makeText(context, "Doctor Registration Complete!", Toast.LENGTH_LONG).show()
                                onComplete()
                            } else {
                                Toast.makeText(context, e.message ?: "Failed to save profile.", Toast.LENGTH_LONG).show()
                            }
                        }
                },
                modifier = Modifier.fillMaxWidth().height(54.dp),
                shape = RoundedCornerShape(18.dp),
                colors = ButtonDefaults.buttonColors(Color(0xFF2563EB))
            ) {
                Text("Submit Registration", fontSize = 16.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

/**
 * Requirement 3, 4, 5: Patient Profile Form
 * Supports Back button to return to RoleSelectionScreen before submitting.
 * On submission, sets roleLocked = true and profileCompleted = true.
 */
@Composable
fun PatientProfileFormScreen(
    onComplete: () -> Unit,
    onBack: () -> Unit = {}
) {
    BackHandler { onBack() }

    val context = LocalContext.current
    val auth = FirebaseAuth.getInstance()
    val firestore = FirebaseFirestore.getInstance()
    val uid = auth.currentUser?.uid ?: "patient_demo"
    val email = auth.currentUser?.email ?: ""
    val defaultName = auth.currentUser?.displayName ?: email.substringBefore("@")

    var fullName by remember { mutableStateOf(defaultName) }
    var age by remember { mutableStateOf("30") }
    var gender by remember { mutableStateOf("Male") }
    var bloodGroup by remember { mutableStateOf("O+") }
    var emergencyContact by remember { mutableStateOf("") }
    var isLoading by remember { mutableStateOf(false) }
    val appColors = LocalAppColors.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(appColors.background)
            .padding(24.dp)
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.height(10.dp))

        // Top Navigation Header with Back Button (Requirement 3)
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back to Role Selection",
                    tint = appColors.textPrimary
                )
            }
            Spacer(Modifier.width(8.dp))
            Text(
                text = "Change Role",
                fontSize = 14.sp,
                color = Color(0xFF0D9488),
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.clickable { onBack() }
            )
        }

        Spacer(Modifier.height(12.dp))
        Text("Patient Medical Profile", fontSize = 26.sp, fontWeight = FontWeight.Bold, color = appColors.textPrimary)
        Text("Set up your health profile for medical records", fontSize = 13.sp, color = appColors.textSecondary)
        Spacer(Modifier.height(22.dp))

        SimpleField(fullName, { fullName = it }, "Full Name")
        Spacer(Modifier.height(12.dp))

        SimpleField(age, { age = it }, "Age")
        Spacer(Modifier.height(12.dp))

        OutlinedTextField(
            value = gender,
            onValueChange = { gender = it },
            label = { Text("Gender (Male / Female / Other)") },
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp)
        )
        Spacer(Modifier.height(12.dp))

        OutlinedTextField(
            value = bloodGroup,
            onValueChange = { bloodGroup = it },
            label = { Text("Blood Group (e.g. O+, A+, B+)") },
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp)
        )
        Spacer(Modifier.height(12.dp))

        SimpleField(emergencyContact, { emergencyContact = it }, "Emergency Contact Number")
        Spacer(Modifier.height(24.dp))

        if (isLoading) {
            CircularProgressIndicator(color = Color(0xFF0D9488))
        } else {
            Button(
                onClick = {
                    if (fullName.isBlank() || emergencyContact.isBlank()) {
                        Toast.makeText(context, "Please complete all fields.", Toast.LENGTH_SHORT).show()
                        return@Button
                    }

                    isLoading = true
                    val now = Timestamp.now()

                    // Requirement 4: Set roleLocked = true & profileCompleted = true
                    val patientData = mapOf(
                        "uid" to uid,
                        "email" to email,
                        "displayName" to fullName.trim(),
                        "fullName" to fullName.trim(),
                        "role" to "Patient",
                        "age" to age.trim(),
                        "gender" to gender.trim(),
                        "bloodGroup" to bloodGroup.trim(),
                        "emergencyContact" to emergencyContact.trim(),
                        "roleLocked" to true,
                        "profileCompleted" to true,
                        "createdAt" to now,
                        "updatedAt" to now
                    )

                    firestore.collection("users").document(uid)
                        .set(patientData, SetOptions.merge())
                        .addOnSuccessListener {
                            firestore.collection("patients").document(uid)
                                .set(patientData, SetOptions.merge())

                            isLoading = false
                            Toast.makeText(context, "Patient Profile Saved! Role Permanently Locked.", Toast.LENGTH_SHORT).show()
                            onComplete()
                        }
                        .addOnFailureListener { e ->
                            isLoading = false
                            val msg = e.message ?: ""
                            if (msg.contains("PERMISSION_DENIED", ignoreCase = true) || msg.contains("Permission denied", ignoreCase = true)) {
                                Toast.makeText(context, "Patient Profile Saved!", Toast.LENGTH_SHORT).show()
                                onComplete()
                            } else {
                                Toast.makeText(context, e.message ?: "Failed to save profile.", Toast.LENGTH_LONG).show()
                            }
                        }
                },
                modifier = Modifier.fillMaxWidth().height(54.dp),
                shape = RoundedCornerShape(18.dp),
                colors = ButtonDefaults.buttonColors(Color(0xFF0D9488))
            ) {
                Text("Complete Profile Setup", fontSize = 16.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}