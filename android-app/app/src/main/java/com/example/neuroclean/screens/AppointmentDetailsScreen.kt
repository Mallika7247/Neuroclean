package com.example.neuroclean.screens

import android.widget.Toast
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.neuroclean.model.Appointment
import com.example.neuroclean.viewmodel.AppointmentViewModel
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import java.text.SimpleDateFormat
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppointmentDetailsScreen(
    appointmentId: String,
    onBack: () -> Unit,
    viewModel: AppointmentViewModel = androidx.lifecycle.viewmodel.compose.viewModel()
) {
    val context = LocalContext.current
    val appColors = com.example.neuroclean.ui.theme.LocalAppColors.current
    val strings = com.example.neuroclean.i18n.LocalAppStrings.current
    val auth = FirebaseAuth.getInstance()
    val currentUserId = auth.currentUser?.uid ?: ""

    var appointment by remember { mutableStateOf<Appointment?>(null) }
    var isLoading by remember { mutableStateOf(true) }

    // Modals & Action States
    var showCancelDialog by remember { mutableStateOf(false) }
    var showRescheduleDialog by remember { mutableStateOf(false) }

    var newDate by remember { mutableStateOf("") }
    var newTime by remember { mutableStateOf("") }
    var isActionInProgress by remember { mutableStateOf(false) }

    // Requirement 4: Real-time Firestore Snapshot Listener on appointments/{appointmentId}
    DisposableEffect(appointmentId) {
        val firestore = FirebaseFirestore.getInstance()
        val listener = firestore.collection("appointments")
            .document(appointmentId)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    isLoading = false
                    return@addSnapshotListener
                }

                if (snapshot != null && snapshot.exists()) {
                    val data = snapshot.data
                    if (data != null) {
                        appointment = Appointment(
                            appointmentId = snapshot.id,
                            patientId = data["patientId"] as? String ?: "",
                            doctorId = data["doctorId"] as? String ?: "",
                            patientName = data["patientName"] as? String ?: "Patient",
                            doctorName = data["doctorName"] as? String ?: "Doctor",
                            specialization = data["specialization"] as? String ?: "Specialist",
                            appointmentDate = data["appointmentDate"] as? String ?: "",
                            appointmentTime = data["appointmentTime"] as? String ?: "",
                            consultationType = data["consultationType"] as? String ?: "In-Person Clinic Visit",
                            appointmentStatus = data["appointmentStatus"] as? String ?: (data["status"] as? String ?: "Pending"),
                            status = data["status"] as? String ?: (data["appointmentStatus"] as? String ?: "Pending"),
                            createdAt = data["createdAt"] as? Timestamp ?: Timestamp.now(),
                            updatedAt = data["updatedAt"] as? Timestamp ?: Timestamp.now(),
                            reason = data["reason"] as? String ?: "",
                            consultationFee = (data["consultationFee"] as? Number)?.toDouble() ?: 0.0,
                            clinicAddress = data["clinicAddress"] as? String ?: "",
                            doctorExperience = (data["doctorExperience"] as? Number)?.toInt() ?: 0,
                            doctorRating = (data["doctorRating"] as? Number)?.toDouble() ?: 5.0
                        )
                    }
                }
                isLoading = false
            }

        onDispose { listener.remove() }
    }

    val isDoctorView = remember(appointment, currentUserId) {
        appointment?.doctorId == currentUserId
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Appointment Details",
                        fontSize = 19.sp,
                        fontWeight = FontWeight.Bold,
                        color = appColors.textPrimary
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = appColors.textPrimary
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = appColors.surface)
            )
        },
        containerColor = appColors.background
    ) { innerPadding ->
        if (isLoading) {
            Box(Modifier.fillMaxSize().padding(innerPadding), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = appColors.primary)
            }
        } else if (appointment == null) {
            Box(Modifier.fillMaxSize().padding(innerPadding), contentAlignment = Alignment.Center) {
                Text("Appointment not found.", color = appColors.textSecondary, fontSize = 15.sp)
            }
        } else {
            val appt = appointment!!
            val statusColor = when (appt.appointmentStatus) {
                "Accepted" -> Color(0xFF16A34A)
                "Rejected" -> Color(0xFFDC2626)
                "Cancelled" -> Color(0xFF64748B)
                "Completed" -> Color(0xFF2563EB)
                "Rescheduled" -> Color(0xFF7C3AED)
                else -> Color(0xFFD97706) // Pending
            }

            val statusBg = statusColor.copy(alpha = 0.12f)

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(18.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                // Status Header Card
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    color = appColors.cardBackground,
                    border = BorderStroke(1.dp, appColors.cardBorder),
                    shadowElevation = 2.dp
                ) {
                    Row(
                        modifier = Modifier.padding(18.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text("Current Status", fontSize = 12.sp, color = appColors.textSecondary, fontWeight = FontWeight.Medium)
                            Spacer(Modifier.height(4.dp))
                            Surface(
                                color = statusBg,
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text(
                                    text = appt.appointmentStatus,
                                    color = statusColor,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                        }

                        Column(horizontalAlignment = Alignment.End) {
                            Text("ID: #${appt.appointmentId.takeLast(6).uppercase()}", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color(0xFF475569))
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = appt.consultationType,
                                fontSize = 11.sp,
                                color = Color(0xFF2563EB),
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }

                Spacer(Modifier.height(16.dp))

                // Schedule Card
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    color = appColors.cardBackground,
                    border = BorderStroke(1.dp, appColors.cardBorder),
                    shadowElevation = 2.dp
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.CalendarToday, contentDescription = null, tint = appColors.primary, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(10.dp))
                            Text(strings.scheduledSlot, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = appColors.textPrimary)
                        }
                        Spacer(Modifier.height(14.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text("Date", fontSize = 12.sp, color = appColors.textSecondary)
                                Text(appt.appointmentDate, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = appColors.textPrimary)
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text("Time", fontSize = 12.sp, color = appColors.textSecondary)
                                Text(appt.appointmentTime, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = appColors.primary)
                            }
                        }
                    }
                }

                Spacer(Modifier.height(16.dp))

                // Doctor & Patient Info Card
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    color = appColors.cardBackground,
                    border = BorderStroke(1.dp, appColors.cardBorder),
                    shadowElevation = 2.dp
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier.size(46.dp).background(appColors.primaryLight, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Default.MedicalServices, contentDescription = null, tint = appColors.primary, modifier = Modifier.size(24.dp))
                            }
                            Spacer(Modifier.width(12.dp))
                            Column {
                                Text(appt.doctorName, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = appColors.textPrimary)
                                Text(appt.specialization, fontSize = 12.sp, color = appColors.textSecondary)
                            }
                        }

                        HorizontalDivider(modifier = Modifier.padding(vertical = 14.dp), color = appColors.cardBorder)

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier.size(46.dp).background(Color(0xFFCCFBF1), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Default.Person, contentDescription = null, tint = Color(0xFF0D9488), modifier = Modifier.size(24.dp))
                            }
                            Spacer(Modifier.width(12.dp))
                            Column {
                                Text(appt.patientName, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = appColors.textPrimary)
                                Text("Patient", fontSize = 12.sp, color = appColors.textSecondary)
                            }
                        }

                        if (appt.reason.isNotBlank()) {
                            Spacer(Modifier.height(14.dp))
                            Surface(color = appColors.surface, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text("Reason for Consultation:", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = appColors.textSecondary)
                                    Text(appt.reason, fontSize = 13.sp, color = appColors.textPrimary)
                                }
                            }
                        }
                    }
                }

                Spacer(Modifier.height(24.dp))

                // Role-Based Action Controls
                if (isDoctorView) {
                    // DOCTOR ACTIONS
                    Text("Doctor Actions", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = appColors.textPrimary)
                    Spacer(Modifier.height(10.dp))

                    if (appt.appointmentStatus == "Pending" || appt.appointmentStatus == "Rescheduled") {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                                onClick = {
                                    isActionInProgress = true
                                    viewModel.acceptAppointment(appt.appointmentId, appt.patientId, appt.doctorId) { success, err ->
                                        isActionInProgress = false
                                        if (success) Toast.makeText(context, "Appointment Accepted", Toast.LENGTH_SHORT).show()
                                        else Toast.makeText(context, err ?: "Error accepting", Toast.LENGTH_SHORT).show()
                                    }
                                },
                                modifier = Modifier.weight(1f).height(48.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF16A34A)),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Text("Accept", fontWeight = FontWeight.Bold)
                            }

                            Button(
                                onClick = {
                                    isActionInProgress = true
                                    viewModel.rejectAppointment(appt.appointmentId, appt.patientId, appt.doctorId) { success, err ->
                                        isActionInProgress = false
                                        if (success) Toast.makeText(context, "Appointment Declined", Toast.LENGTH_SHORT).show()
                                        else Toast.makeText(context, err ?: "Error declining", Toast.LENGTH_SHORT).show()
                                    }
                                },
                                modifier = Modifier.weight(1f).height(48.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFDC2626)),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Text("Reject", fontWeight = FontWeight.Bold)
                            }
                        }

                        Spacer(Modifier.height(10.dp))

                        OutlinedButton(
                            onClick = {
                                newDate = appt.appointmentDate
                                newTime = appt.appointmentTime
                                showRescheduleDialog = true
                            },
                            modifier = Modifier.fillMaxWidth().height(48.dp),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(Icons.Default.EditCalendar, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Suggest New Time", fontWeight = FontWeight.Bold)
                        }
                    } else if (appt.appointmentStatus == "Accepted") {
                        Button(
                            onClick = {
                                isActionInProgress = true
                                viewModel.markAppointmentCompleted(appt.appointmentId, appt.patientId, appt.doctorId) { success, err ->
                                    isActionInProgress = false
                                    if (success) Toast.makeText(context, "Marked Completed", Toast.LENGTH_SHORT).show()
                                }
                            },
                            modifier = Modifier.fillMaxWidth().height(48.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2563EB)),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Text("Mark Completed", fontWeight = FontWeight.Bold)
                        }
                    }
                } else {
                    // PATIENT ACTIONS
                    if (appt.appointmentStatus in listOf("Pending", "Accepted", "Rescheduled")) {
                        Text("Manage Appointment", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Color(0xFF0F172A))
                        Spacer(Modifier.height(10.dp))

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedButton(
                                onClick = {
                                    newDate = appt.appointmentDate
                                    newTime = appt.appointmentTime
                                    showRescheduleDialog = true
                                },
                                modifier = Modifier.weight(1f).height(48.dp),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Icon(Icons.Default.EditCalendar, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Reschedule")
                            }

                            Button(
                                onClick = { showCancelDialog = true },
                                modifier = Modifier.weight(1f).height(48.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFDC2626)),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Text("Cancel", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }

    // Cancel Confirmation Modal
    if (showCancelDialog && appointment != null) {
        val appt = appointment!!
        AlertDialog(
            onDismissRequest = { showCancelDialog = false },
            icon = { Icon(Icons.Default.Warning, contentDescription = null, tint = Color(0xFFDC2626), modifier = Modifier.size(32.dp)) },
            title = { Text("Cancel Appointment?", fontWeight = FontWeight.Bold) },
            text = { Text("Are you sure you want to cancel your appointment with ${appt.doctorName} on ${appt.appointmentDate}?") },
            confirmButton = {
                Button(
                    onClick = {
                        showCancelDialog = false
                        viewModel.cancelAppointment(appt.appointmentId, appt.patientId) { success, msg ->
                            if (success) Toast.makeText(context, "Appointment Cancelled", Toast.LENGTH_SHORT).show()
                            else Toast.makeText(context, msg ?: "Error cancelling", Toast.LENGTH_SHORT).show()
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFDC2626))
                ) {
                    Text("Confirm Cancel", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                OutlinedButton(onClick = { showCancelDialog = false }) { Text("Keep Appointment") }
            },
            shape = RoundedCornerShape(20.dp),
            containerColor = Color.White
        )
    }

    // Reschedule Modal
    if (showRescheduleDialog && appointment != null) {
        val appt = appointment!!
        AlertDialog(
            onDismissRequest = { showRescheduleDialog = false },
            title = { Text("Select New Date & Time", fontWeight = FontWeight.Bold) },
            text = {
                Column {
                    OutlinedTextField(
                        value = newDate,
                        onValueChange = { newDate = it },
                        label = { Text("Date (YYYY-MM-DD)") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = newTime,
                        onValueChange = { newTime = it },
                        label = { Text("Time (e.g. 10:30 AM)") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (newDate.isBlank() || newTime.isBlank()) {
                            Toast.makeText(context, "Please enter valid date and time", Toast.LENGTH_SHORT).show()
                            return@Button
                        }
                        showRescheduleDialog = false
                        if (isDoctorView) {
                            viewModel.doctorRescheduleAppointment(appt.appointmentId, appt.patientId, appt.doctorId, newDate, newTime) { success, msg ->
                                if (success) Toast.makeText(context, "New time suggested to patient", Toast.LENGTH_SHORT).show()
                                else Toast.makeText(context, msg ?: "Error rescheduling", Toast.LENGTH_SHORT).show()
                            }
                        } else {
                            viewModel.rescheduleAppointment(appt.appointmentId, appt.patientId, appt.doctorId, newDate, newTime) { success, msg ->
                                if (success) Toast.makeText(context, "Reschedule Request Submitted", Toast.LENGTH_SHORT).show()
                                else Toast.makeText(context, msg ?: "Error rescheduling", Toast.LENGTH_SHORT).show()
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2563EB))
                ) {
                    Text("Submit Reschedule")
                }
            },
            dismissButton = {
                OutlinedButton(onClick = { showRescheduleDialog = false }) { Text("Cancel") }
            },
            shape = RoundedCornerShape(20.dp),
            containerColor = Color.White
        )
    }
}
