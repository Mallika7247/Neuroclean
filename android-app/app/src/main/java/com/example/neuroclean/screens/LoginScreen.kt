package com.example.neuroclean.screens

import android.app.Activity
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.auth.api.signin.GoogleSignInOptions
import com.google.android.gms.common.api.ApiException
import com.google.firebase.FirebaseException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.PhoneAuthCredential
import com.google.firebase.auth.PhoneAuthOptions
import com.google.firebase.auth.PhoneAuthProvider
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.concurrent.TimeUnit
import com.example.neuroclean.ui.theme.LocalAppColors

@Composable
fun LogoBox(size: Int = 90) {
    Box(
        modifier = Modifier
            .size(size.dp)
            .background(
                Brush.linearGradient(listOf(Color(0xFF22D3EE), Color(0xFF2563EB))),
                RoundedCornerShape(24.dp)
            ),
        contentAlignment = Alignment.Center
    ) {
        Text("N", color = Color.White, fontSize = (size / 2).sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
fun GoogleLogoIcon(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.size(22.dp)) {
        val strokeWidth = size.width * 0.2f
        val center = Offset(size.width / 2f, size.height / 2f)

        // Red arc (top)
        drawArc(
            color = Color(0xFFEA4335),
            startAngle = -45f,
            sweepAngle = -135f,
            useCenter = false,
            style = Stroke(width = strokeWidth)
        )
        // Yellow arc (left)
        drawArc(
            color = Color(0xFFFBBC05),
            startAngle = 180f,
            sweepAngle = -45f,
            useCenter = false,
            style = Stroke(width = strokeWidth)
        )
        // Green arc (bottom)
        drawArc(
            color = Color(0xFF34A853),
            startAngle = 135f,
            sweepAngle = -90f,
            useCenter = false,
            style = Stroke(width = strokeWidth)
        )
        // Blue arc
        drawArc(
            color = Color(0xFF4285F4),
            startAngle = 0f,
            sweepAngle = -45f,
            useCenter = false,
            style = Stroke(width = strokeWidth)
        )
        // Blue horizontal bar
        drawLine(
            color = Color(0xFF4285F4),
            start = Offset(center.x, center.y),
            end = Offset(size.width, center.y),
            strokeWidth = strokeWidth
        )
    }
}

@Composable
fun LoginScreen(
    role: String,
    onLogin: () -> Unit,
    onRegister: () -> Unit,
    onForgot: () -> Unit,
    onBack: () -> Unit
) {
    var showPhoneAuth by remember { mutableStateOf(false) }

    androidx.activity.compose.BackHandler {
        if (showPhoneAuth) {
            showPhoneAuth = false
        } else {
            onBack()
        }
    }

    if (showPhoneAuth) {
        PhoneLoginScreen(
            role = role,
            onLogin = onLogin,
            onBackToEmail = { showPhoneAuth = false },
            onBackToPortal = onBack
        )
    } else {
        EmailAndGoogleLoginContent(
            role = role,
            onLogin = onLogin,
            onRegister = onRegister,
            onForgot = onForgot,
            onBack = onBack,
            onOpenPhoneAuth = { showPhoneAuth = true }
        )
    }
}

@Composable
fun EmailAndGoogleLoginContent(
    role: String,
    onLogin: () -> Unit,
    onRegister: () -> Unit,
    onForgot: () -> Unit,
    onBack: () -> Unit,
    onOpenPhoneAuth: () -> Unit
) {
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var isGoogleLoading by remember { mutableStateOf(false) }
    val auth = FirebaseAuth.getInstance()
    val context = LocalContext.current

    val defaultWebClientId = remember(context) {
        try {
            val resId = context.resources.getIdentifier("default_web_client_id", "string", context.packageName)
            if (resId != 0) context.resources.getString(resId) else "30388609179-as610ab64mlnmmv1fbmgdep8isnl6ghi.apps.googleusercontent.com"
        } catch (e: Exception) {
            "30388609179-as610ab64mlnmmv1fbmgdep8isnl6ghi.apps.googleusercontent.com"
        }
    }

    val gso = remember(defaultWebClientId) {
        try {
            GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
                .requestIdToken(defaultWebClientId)
                .requestEmail()
                .build()
        } catch (e: Exception) {
            null
        }
    }

    val googleSignInClient = remember(gso) {
        try {
            if (gso != null) GoogleSignIn.getClient(context, gso) else null
        } catch (e: Exception) {
            null
        }
    }

    val googleLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val task = GoogleSignIn.getSignedInAccountFromIntent(result.data)
            try {
                val account = task.getResult(ApiException::class.java)
                val idToken = account?.idToken
                if (idToken != null) {
                    val credential = GoogleAuthProvider.getCredential(idToken, null)
                    auth.signInWithCredential(credential)
                        .addOnSuccessListener {
                            isGoogleLoading = false
                            Toast.makeText(context, "Login Successful", Toast.LENGTH_SHORT).show()
                            onLogin()
                        }
                        .addOnFailureListener { e ->
                            isGoogleLoading = false
                            Toast.makeText(context, "Authentication Failed: ${e.message}", Toast.LENGTH_LONG).show()
                        }
                } else {
                    isGoogleLoading = false
                    Toast.makeText(context, "Google Sign-In Failed: No ID token", Toast.LENGTH_SHORT).show()
                }
            } catch (e: ApiException) {
                isGoogleLoading = false
                Toast.makeText(context, "Google Sign-In Failed: ${e.message}", Toast.LENGTH_LONG).show()
            }
        } else {
            isGoogleLoading = false
        }
    }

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
            Spacer(Modifier.width(4.dp))
            Text(
                text = "Back to Portal Selection",
                fontSize = 14.sp,
                color = appColors.primary,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.clickable { onBack() }
            )
        }
        Spacer(Modifier.height(20.dp))
        LogoBox(72)
        Spacer(Modifier.height(18.dp))
        Text("NeuroClean Sign In", fontSize = 28.sp, fontWeight = FontWeight.Bold, color = appColors.textPrimary)
        Text("Sign in to your $role account", fontSize = 14.sp, color = appColors.textSecondary)
        Spacer(Modifier.height(26.dp))

        OutlinedTextField(
            value = email,
            onValueChange = { email = it },
            label = { Text("Email ID") },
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

        Spacer(Modifier.height(14.dp))

        OutlinedTextField(
            value = password,
            onValueChange = { password = it },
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

        Text(
            "Forgot Password?",
            color = appColors.primary,
            modifier = Modifier.align(Alignment.End).clickable { onForgot() }
        )

        Spacer(Modifier.height(22.dp))

        Button(
            onClick = {
                if (email.isBlank() || password.isBlank()) {
                    Toast.makeText(context, "Please enter email and password", Toast.LENGTH_SHORT).show()
                    return@Button
                }

                auth.signInWithEmailAndPassword(email, password)
                    .addOnSuccessListener { authRes ->
                        val signedUser = authRes.user
                        kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.IO).launch {
                            com.example.neuroclean.repository.BackendSyncClient.syncAuthSession(
                                context = context,
                                email = email.trim(),
                                password = password,
                                name = signedUser?.displayName.orEmpty(),
                                role = role
                            )
                        }
                        Toast.makeText(context, "Login Successful", Toast.LENGTH_SHORT).show()
                        onLogin()
                    }
                    .addOnFailureListener { exception ->
                        if (exception is com.google.firebase.auth.FirebaseAuthInvalidUserException) {
                            // Automatically attempt to register user if not found in Firebase Auth
                            auth.createUserWithEmailAndPassword(email, password)
                                .addOnSuccessListener { createdRes ->
                                    val createdUser = createdRes.user
                                    kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.IO).launch {
                                        com.example.neuroclean.repository.BackendSyncClient.syncAuthSession(
                                            context = context,
                                            email = email.trim(),
                                            password = password,
                                            name = createdUser?.displayName.orEmpty(),
                                            role = role
                                        )
                                    }
                                    Toast.makeText(context, "Login Successful", Toast.LENGTH_SHORT).show()
                                    onLogin()
                                }
                                .addOnFailureListener { createEx ->
                                    Toast.makeText(context, "Login Failed: ${createEx.message}", Toast.LENGTH_LONG).show()
                                }
                        } else {
                            Toast.makeText(
                                context,
                                "Login Failed: ${exception.message}",
                                Toast.LENGTH_LONG
                            ).show()
                        }
                    }
            },
            modifier = Modifier.fillMaxWidth().height(55.dp),
            shape = RoundedCornerShape(18.dp),
            colors = ButtonDefaults.buttonColors(containerColor = appColors.primary)
        ) {
            Text("Login as $role", fontSize = 17.sp, fontWeight = FontWeight.Bold)
        }

        Spacer(Modifier.height(18.dp))

        // Divider with "OR" text
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            HorizontalDivider(
                modifier = Modifier.weight(1f),
                color = appColors.border
            )
            Text(
                text = "  OR  ",
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = appColors.textSecondary
            )
            HorizontalDivider(
                modifier = Modifier.weight(1f),
                color = appColors.border
            )
        }

        Spacer(Modifier.height(18.dp))

        // Premium Continue with Google Button
        Surface(
            onClick = {
                if (!isGoogleLoading) {
                    if (googleSignInClient != null) {
                        isGoogleLoading = true
                        googleSignInClient.signOut().addOnCompleteListener {
                            val signInIntent = googleSignInClient.signInIntent
                            googleLauncher.launch(signInIntent)
                        }
                    } else {
                        Toast.makeText(context, "Google Sign-In is unavailable on this device.", Toast.LENGTH_SHORT).show()
                    }
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(55.dp),
            shape = RoundedCornerShape(18.dp),
            color = appColors.surface,
            border = BorderStroke(1.5.dp, appColors.border),
            shadowElevation = 2.dp
        ) {
            Row(
                modifier = Modifier.fillMaxSize(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (isGoogleLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(22.dp),
                        strokeWidth = 2.5.dp,
                        color = appColors.primary
                    )
                } else {
                    GoogleLogoIcon()
                    Spacer(Modifier.width(12.dp))
                    Text(
                        text = "Continue with Google",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = appColors.textPrimary
                    )
                }
            }
        }

        Spacer(Modifier.height(12.dp))

        // Continue with Phone Number Button (Requirement 1)
        Surface(
            onClick = onOpenPhoneAuth,
            modifier = Modifier
                .fillMaxWidth()
                .height(55.dp),
            shape = RoundedCornerShape(18.dp),
            color = appColors.surface,
            border = BorderStroke(1.5.dp, appColors.border),
            shadowElevation = 2.dp
        ) {
            Row(
                modifier = Modifier.fillMaxSize(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.Phone,
                    contentDescription = "Phone",
                    tint = appColors.primary,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(Modifier.width(12.dp))
                Text(
                    text = "Continue with Phone Number",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = appColors.textPrimary
                )
            }
        }

        Spacer(Modifier.height(18.dp))
        Text("Create Account", color = appColors.primary, fontWeight = FontWeight.SemiBold, modifier = Modifier.clickable { onRegister() })
        Spacer(Modifier.height(12.dp))
        Text("Back to Portal Selection", color = appColors.textSecondary, modifier = Modifier.clickable { onBack() })
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
fun PhoneLoginScreen(
    role: String,
    onLogin: () -> Unit,
    onBackToEmail: () -> Unit,
    onBackToPortal: () -> Unit
) {
    val auth = FirebaseAuth.getInstance()
    val context = LocalContext.current
    val activity = context as? Activity

    var phoneNumber by remember { mutableStateOf("") }
    var otpCode by remember { mutableStateOf("") }
    var isOtpSent by remember { mutableStateOf(false) }
    var isSendingOtp by remember { mutableStateOf(false) }
    var isVerifyingOtp by remember { mutableStateOf(false) }

    var storedVerificationId by remember { mutableStateOf<String?>(null) }
    var resendToken by remember { mutableStateOf<PhoneAuthProvider.ForceResendingToken?>(null) }

    var resendTimer by remember { mutableIntStateOf(0) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    // 30 Seconds Countdown Timer (Requirement 7)
    LaunchedEffect(isOtpSent, resendTimer) {
        if (isOtpSent && resendTimer > 0) {
            delay(1000L)
            resendTimer--
        }
    }

    fun signInWithPhoneAuthCredential(credential: PhoneAuthCredential) {
        auth.signInWithCredential(credential)
            .addOnCompleteListener { task ->
                isVerifyingOtp = false
                isSendingOtp = false
                if (task.isSuccessful) {
                    Toast.makeText(context, "Login Successful", Toast.LENGTH_SHORT).show()
                    onLogin()
                } else {
                    val exception = task.exception
                    val msg = if (exception is FirebaseAuthInvalidCredentialsException) {
                        "Invalid OTP code. Please check and try again."
                    } else {
                        exception?.message ?: "Authentication failed. Invalid OTP."
                    }
                    errorMessage = msg
                    Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
                }
            }
    }

    fun sendVerificationCode(isResend: Boolean = false) {
        val cleanPhone = phoneNumber.trim()
        if (cleanPhone.length < 10) {
            val msg = "Please enter a valid 10-digit mobile number"
            errorMessage = msg
            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
            return
        }

        if (activity == null) {
            val msg = "Unable to access Activity context for phone verification"
            errorMessage = msg
            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
            return
        }

        val fullPhoneNumber = "+91$cleanPhone"
        isSendingOtp = true
        errorMessage = null

        val callbacks = object : PhoneAuthProvider.OnVerificationStateChangedCallbacks() {
            override fun onVerificationCompleted(credential: PhoneAuthCredential) {
                isSendingOtp = false
                // Instant verification or auto-retrieval
                signInWithPhoneAuthCredential(credential)
            }

            override fun onVerificationFailed(e: FirebaseException) {
                isSendingOtp = false
                val msg = e.message ?: "Phone verification failed"
                errorMessage = msg
                Toast.makeText(context, "Verification Failed: $msg", Toast.LENGTH_LONG).show()
            }

            override fun onCodeSent(
                verificationId: String,
                token: PhoneAuthProvider.ForceResendingToken
            ) {
                isSendingOtp = false
                storedVerificationId = verificationId
                resendToken = token
                isOtpSent = true
                resendTimer = 30
                Toast.makeText(context, "OTP Sent to $fullPhoneNumber", Toast.LENGTH_SHORT).show()
            }
        }

        val optionsBuilder = PhoneAuthOptions.newBuilder(auth)
            .setPhoneNumber(fullPhoneNumber)
            .setTimeout(60L, TimeUnit.SECONDS)
            .setActivity(activity)
            .setCallbacks(callbacks)

        if (isResend && resendToken != null) {
            optionsBuilder.setForceResendingToken(resendToken!!)
        }

        PhoneAuthProvider.verifyPhoneNumber(optionsBuilder.build())
    }

    fun verifyOtp() {
        val cleanOtp = otpCode.trim()
        if (cleanOtp.length != 6) {
            val msg = "Please enter a 6-digit OTP code"
            errorMessage = msg
            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
            return
        }

        val vId = storedVerificationId
        if (vId.isNullOrEmpty()) {
            val msg = "Verification ID missing. Please click Resend OTP."
            errorMessage = msg
            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
            return
        }

        isVerifyingOtp = true
        errorMessage = null
        val credential = PhoneAuthProvider.getCredential(vId, cleanOtp)
        signInWithPhoneAuthCredential(credential)
    }

    val appColors = LocalAppColors.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(appColors.background)
            .padding(24.dp)
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.height(24.dp))

        // Back button row
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBackToEmail) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back",
                    tint = appColors.textPrimary
                )
            }
            Spacer(Modifier.width(8.dp))
            Text(
                text = "Back to Email Login",
                fontSize = 14.sp,
                color = appColors.primary,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.clickable { onBackToEmail() }
            )
        }

        Spacer(Modifier.height(16.dp))
        LogoBox(72)
        Spacer(Modifier.height(18.dp))
        Text("Phone Number Sign In", fontSize = 28.sp, fontWeight = FontWeight.Bold, color = appColors.textPrimary)
        Text(
            if (isOtpSent) "Enter the OTP sent to +91 $phoneNumber" else "Enter your phone number to receive an OTP",
            fontSize = 14.sp,
            color = appColors.textSecondary
        )
        Spacer(Modifier.height(26.dp))

        // Country code +91 and Phone Number TextField (Requirement 2)
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                modifier = Modifier
                    .height(56.dp)
                    .width(80.dp),
                shape = RoundedCornerShape(16.dp),
                color = appColors.surface,
                border = BorderStroke(1.dp, appColors.border)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = "🇮🇳 +91",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = appColors.textPrimary
                    )
                }
            }

            Spacer(Modifier.width(10.dp))

            OutlinedTextField(
                value = phoneNumber,
                onValueChange = { input ->
                    if (input.length <= 10 && input.all { it.isDigit() }) {
                        phoneNumber = input
                        errorMessage = null
                    }
                },
                enabled = !isOtpSent && !isSendingOtp,
                label = { Text("Phone Number") },
                placeholder = { Text("10 digit mobile number") },
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(16.dp),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                singleLine = true,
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

        // Show Send OTP button if OTP is not yet sent (Requirement 2)
        if (!isOtpSent) {
            Spacer(Modifier.height(22.dp))

            Button(
                onClick = { sendVerificationCode(isResend = false) },
                enabled = !isSendingOtp && phoneNumber.trim().length == 10,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(55.dp),
                shape = RoundedCornerShape(18.dp),
                colors = ButtonDefaults.buttonColors(containerColor = appColors.primary)
            ) {
                if (isSendingOtp) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(22.dp),
                        strokeWidth = 2.5.dp,
                        color = Color.White
                    )
                    Spacer(Modifier.width(10.dp))
                    Text("Sending OTP...", fontSize = 16.sp)
                } else {
                    Text("Send OTP", fontSize = 17.sp, fontWeight = FontWeight.Bold)
                }
            }
        } else {
            // Show OTP Input (6 digits) and Verify OTP button after Send OTP (Requirement 3)
            Spacer(Modifier.height(18.dp))

            OutlinedTextField(
                value = otpCode,
                onValueChange = { input ->
                    if (input.length <= 6 && input.all { it.isDigit() }) {
                        otpCode = input
                        errorMessage = null
                    }
                },
                enabled = !isVerifyingOtp,
                label = { Text("Enter 6-Digit OTP") },
                placeholder = { Text("123456") },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = appColors.textPrimary,
                    unfocusedTextColor = appColors.textPrimary,
                    focusedBorderColor = appColors.primary,
                    unfocusedBorderColor = appColors.border,
                    focusedLabelColor = appColors.primary,
                    unfocusedLabelColor = appColors.textSecondary
                ),
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.Lock,
                        contentDescription = "OTP",
                        tint = appColors.primary
                    )
                }
            )

            Spacer(Modifier.height(22.dp))

            // Verify OTP Button
            Button(
                onClick = { verifyOtp() },
                enabled = !isVerifyingOtp && otpCode.trim().length == 6,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(55.dp),
                shape = RoundedCornerShape(18.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF16A34A))
            ) {
                if (isVerifyingOtp) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(22.dp),
                        strokeWidth = 2.5.dp,
                        color = Color.White
                    )
                    Spacer(Modifier.width(10.dp))
                    Text("Verifying OTP...", fontSize = 16.sp)
                } else {
                    Text("Verify OTP", fontSize = 17.sp, fontWeight = FontWeight.Bold)
                }
            }

            Spacer(Modifier.height(14.dp))

            // Resend OTP & Change Number options (Requirement 7)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(
                    onClick = {
                        isOtpSent = false
                        otpCode = ""
                        errorMessage = null
                    }
                ) {
                    Text("Change Phone Number", color = appColors.primary, fontSize = 14.sp)
                }

                TextButton(
                    onClick = { sendVerificationCode(isResend = true) },
                    enabled = resendTimer == 0 && !isSendingOtp
                ) {
                    if (resendTimer > 0) {
                        Text("Resend in ${resendTimer}s", color = appColors.textMuted, fontSize = 14.sp)
                    } else {
                        Text(
                            "Resend OTP",
                            color = appColors.primary,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp
                        )
                    }
                }
            }
        }

        // Error message banner if verification/OTP fails (Requirement 6)
        if (errorMessage != null) {
            Spacer(Modifier.height(16.dp))
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = if (appColors.isDark) Color(0xFF450A0A) else Color(0xFFFEF2F2),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, if (appColors.isDark) Color(0xFF991B1B) else Color(0xFFFCA5A5))
            ) {
                Text(
                    text = errorMessage!!,
                    color = if (appColors.isDark) Color(0xFFFCA5A5) else Color(0xFFDC2626),
                    fontSize = 13.sp,
                    modifier = Modifier.padding(14.dp),
                    fontWeight = FontWeight.Medium
                )
            }
        }

        Spacer(Modifier.height(28.dp))
        Text(
            "Back to Portal Selection",
            color = appColors.textSecondary,
            modifier = Modifier.clickable { onBackToPortal() }
        )
        Spacer(Modifier.height(24.dp))
    }
}