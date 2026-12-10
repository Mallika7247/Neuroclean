package com.example.neuroclean.screens

import android.widget.Toast
import androidx.compose.animation.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.neuroclean.model.Appointment
import com.example.neuroclean.viewmodel.AppointmentViewModel
import com.google.firebase.auth.FirebaseAuth
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppointmentHistoryScreen(
    onBack: () -> Unit,
    onSelectAppointment: (String) -> Unit = {},
    viewModel: AppointmentViewModel = viewModel()
) {
    val context = LocalContext.current
    val appColors = com.example.neuroclean.ui.theme.LocalAppColors.current
    val strings = com.example.neuroclean.i18n.LocalAppStrings.current
    val auth = FirebaseAuth.getInstance()
    val currentUser = auth.currentUser
    val userId = currentUser?.uid ?: "user_demo"

    val appointments by viewModel.patientAppointments.collectAsState()
    val isLoading by viewModel.isHistoryLoading.collectAsState()

    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Upcoming, 1 = Past / Cancelled
    var appointmentToCancel by remember { mutableStateOf<Appointment?>(null) }
    var appointmentToReschedule by remember { mutableStateOf<Appointment?>(null) }

    LaunchedEffect(userId) {
        viewModel.loadPatientAppointments(userId)
    }

    val upcomingAppointments = remember(appointments) {
        appointments.filter { it.appointmentStatus in listOf("Pending", "Accepted", "Rescheduled") }
    }

    val pastAppointments = remember(appointments) {
        appointments.filter { it.appointmentStatus in listOf("Completed", "Cancelled", "Rejected") }
    }

    val currentList = if (selectedTab == 0) upcomingAppointments else pastAppointments

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = strings.myAppointmentsTitle,
                        fontSize = 20.sp,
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
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp)
        ) {
            // Tab Header (Upcoming vs Past)
            PrimaryTabRow(
                selectedTabIndex = selectedTab,
                containerColor = appColors.surface,
                contentColor = appColors.primary
            ) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = {
                        Text(
                            text = "Upcoming (${upcomingAppointments.size})",
                            fontWeight = if (selectedTab == 0) FontWeight.Bold else FontWeight.Medium
                        )
                    }
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = {
                        Text(
                            text = "Past & Cancelled (${pastAppointments.size})",
                            fontWeight = if (selectedTab == 1) FontWeight.Bold else FontWeight.Medium
                        )
                    }
                )
            }

            Spacer(Modifier.height(14.dp))

            if (isLoading) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = Color(0xFF2563EB))
                }
            } else if (currentList.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Default.EventBusy,
                            contentDescription = null,
                            tint = Color(0xFF94A3B8),
                            modifier = Modifier.size(54.dp)
                        )
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = if (selectedTab == 0) "No upcoming appointments found." else "No past or cancelled appointments.",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color(0xFF64748B)
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    contentPadding = PaddingValues(bottom = 24.dp)
                ) {
                    items(currentList, key = { it.appointmentId }) { appointment ->
                        AppointmentCard(
                            appointment = appointment,
                            onCancel = { appointmentToCancel = appointment },
                            onReschedule = { appointmentToReschedule = appointment },
                            onClick = { onSelectAppointment(appointment.appointmentId) }
                        )
                    }
                }
            }
        }
    }

    // Cancel Appointment Confirmation Dialog
    if (appointmentToCancel != null) {
        val appt = appointmentToCancel!!
        AlertDialog(
            onDismissRequest = { appointmentToCancel = null },
            icon = {
                Icon(
                    imageVector = Icons.Default.Cancel,
                    contentDescription = null,
                    tint = Color(0xFFDC2626),
                    modifier = Modifier.size(36.dp)
                )
            },
            title = {
                Text("Cancel Appointment", fontWeight = FontWeight.Bold)
            },
            text = {
                Text(
                    text = "Are you sure you want to cancel your appointment with ${appt.doctorName} on ${appt.appointmentDate} at ${appt.appointmentTime}?",
                    fontSize = 14.sp,
                    color = Color(0xFF334155)
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.cancelAppointment(appt.appointmentId, userId) { success, error ->
                            if (success) {
                                Toast.makeText(context, "Appointment cancelled.", Toast.LENGTH_SHORT).show()
                            } else {
                                Toast.makeText(context, error ?: "Failed to cancel.", Toast.LENGTH_LONG).show()
                            }
                            appointmentToCancel = null
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFDC2626)),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text("Confirm Cancel", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                OutlinedButton(
                    onClick = { appointmentToCancel = null },
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text("Keep Appointment")
                }
            },
            containerColor = Color.White,
            shape = RoundedCornerShape(20.dp)
        )
    }

    // Reschedule Appointment Dialog
    if (appointmentToReschedule != null) {
        RescheduleDialog(
            appointment = appointmentToReschedule!!,
            onDismiss = { appointmentToReschedule = null },
            onConfirmReschedule = { newDate, newTime ->
                val appt = appointmentToReschedule!!
                viewModel.rescheduleAppointment(
                    appointmentId = appt.appointmentId,
                    patientId = userId,
                    doctorId = appt.doctorId,
                    newDate = newDate,
                    newTime = newTime
                ) { success, error ->
                    if (success) {
                        Toast.makeText(context, "Appointment rescheduled to $newDate at $newTime!", Toast.LENGTH_LONG).show()
                        appointmentToReschedule = null
                    } else {
                        Toast.makeText(context, error ?: "Could not reschedule.", Toast.LENGTH_LONG).show()
                    }
                }
            }
        )
    }
}

@Composable
fun AppointmentCard(
    appointment: Appointment,
    onCancel: () -> Unit,
    onReschedule: () -> Unit,
    onClick: () -> Unit = {}
) {
    val (statusBg, statusFg) = when (appointment.appointmentStatus.lowercase()) {
        "accepted" -> Color(0xFFDCFCE7) to Color(0xFF15803D)
        "pending" -> Color(0xFFFEF3C7) to Color(0xFFB45309)
        "rescheduled" -> Color(0xFFFEF3C7) to Color(0xFFD97706)
        "completed" -> Color(0xFFEFF6FF) to Color(0xFF1D4ED8)
        "cancelled", "rejected" -> Color(0xFFFEE2E2) to Color(0xFFB91C1C)
        else -> Color(0xFFF1F5F9) to Color(0xFF475569)
    }

    val appColors = com.example.neuroclean.ui.theme.LocalAppColors.current
    Surface(
        modifier = Modifier.fillMaxWidth().clickable { onClick() },
        shape = RoundedCornerShape(20.dp),
        color = appColors.cardBackground,
        border = BorderStroke(1.dp, appColors.cardBorder),
        shadowElevation = 2.dp
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        shape = CircleShape,
                        color = appColors.primaryLight,
                        modifier = Modifier.size(44.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.MedicalServices,
                                contentDescription = null,
                                tint = appColors.primary,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(
                            text = appointment.doctorName,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = appColors.textPrimary
                        )
                        Text(
                            text = appointment.specialization,
                            fontSize = 12.sp,
                            color = appColors.primary,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = statusBg
                ) {
                    Text(
                        text = appointment.appointmentStatus.uppercase(),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = statusFg,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            Spacer(Modifier.height(14.dp))
            HorizontalDivider(color = appColors.cardBorder)
            Spacer(Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.CalendarToday, contentDescription = null, tint = appColors.textMuted, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(appointment.appointmentDate, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = appColors.textPrimary)
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Schedule, contentDescription = null, tint = appColors.textMuted, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(appointment.appointmentTime, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = appColors.textPrimary)
                }
            }

            Spacer(Modifier.height(8.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = if (appointment.consultationType.contains("Clinic")) Icons.Default.Business else Icons.Default.Videocam,
                    contentDescription = null,
                    tint = Color(0xFF64748B),
                    modifier = Modifier.size(14.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = "${appointment.consultationType} • Fee: $${appointment.consultationFee.toInt()}",
                    fontSize = 12.sp,
                    color = Color(0xFF475569)
                )
            }

            if (appointment.reason.isNotEmpty()) {
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Reason: ${appointment.reason}",
                    fontSize = 12.sp,
                    color = Color(0xFF64748B)
                )
            }

            // Action Buttons for Upcoming Active Appointments
            if (appointment.appointmentStatus in listOf("Pending", "Accepted")) {
                Spacer(Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onReschedule,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, Color(0xFF2563EB))
                    ) {
                        Icon(Icons.Default.EditCalendar, contentDescription = null, tint = Color(0xFF2563EB), modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Reschedule", fontSize = 12.sp, color = Color(0xFF2563EB), fontWeight = FontWeight.Bold)
                    }

                    Button(
                        onClick = onCancel,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFEE2E2))
                    ) {
                        Icon(Icons.Default.Close, contentDescription = null, tint = Color(0xFFDC2626), modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Cancel", fontSize = 12.sp, color = Color(0xFFDC2626), fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
fun RescheduleDialog(
    appointment: Appointment,
    onDismiss: () -> Unit,
    onConfirmReschedule: (newDate: String, newTime: String) -> Unit
) {
    val upcomingDates = remember {
        val list = mutableListOf<Pair<String, String>>()
        val calendar = Calendar.getInstance()
        val dayFormat = SimpleDateFormat("EEE dd MMM", Locale.getDefault())
        val isoFormat = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
        for (i in 0 until 10) {
            list.add(Pair(dayFormat.format(calendar.time), isoFormat.format(calendar.time)))
            calendar.add(Calendar.DAY_OF_YEAR, 1)
        }
        list
    }

    val availableTimes = listOf(
        "09:00 AM", "09:30 AM", "10:00 AM", "10:30 AM",
        "11:00 AM", "02:00 PM", "02:30 PM", "03:00 PM", "04:00 PM"
    )

    var selectedDate by remember { mutableStateOf(upcomingDates[0].second) }
    var selectedTime by remember { mutableStateOf(availableTimes[0]) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text("Reschedule Appointment", fontWeight = FontWeight.Bold, fontSize = 18.sp)
        },
        text = {
            Column {
                Text("Select new date and time slot for Dr. ${appointment.doctorName}:", fontSize = 13.sp, color = Color(0xFF475569))
                Spacer(Modifier.height(12.dp))

                Text("New Date", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(6.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(upcomingDates) { (label, iso) ->
                        val selected = selectedDate == iso
                        FilterChip(
                            selected = selected,
                            onClick = { selectedDate = iso },
                            label = { Text(label, fontSize = 11.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = Color(0xFF2563EB),
                                selectedLabelColor = Color.White
                            )
                        )
                    }
                }

                Spacer(Modifier.height(12.dp))

                Text("New Time Slot", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(6.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(availableTimes) { time ->
                        val selected = selectedTime == time
                        FilterChip(
                            selected = selected,
                            onClick = { selectedTime = time },
                            label = { Text(time, fontSize = 11.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = Color(0xFF2563EB),
                                selectedLabelColor = Color.White
                            )
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirmReschedule(selectedDate, selectedTime) },
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2563EB)),
                shape = RoundedCornerShape(10.dp)
            ) {
                Text("Confirm Reschedule", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss, shape = RoundedCornerShape(10.dp)) {
                Text("Close")
            }
        },
        containerColor = Color.White,
        shape = RoundedCornerShape(24.dp)
    )
}
