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
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DoctorAppointmentsScreen(
    onBack: () -> Unit,
    onSelectAppointment: (String) -> Unit = {},
    viewModel: AppointmentViewModel = viewModel()
) {
    val context = LocalContext.current
    val auth = FirebaseAuth.getInstance()
    val doctorUid = auth.currentUser?.uid ?: "doc_default"

    val doctorAppointments by viewModel.doctorAppointments.collectAsState()
    val isLoading by viewModel.isDoctorLoading.collectAsState()

    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Today, 1 = Upcoming, 2 = Completed, 3 = Cancelled/Rejected, 4 = All
    var appointmentToReschedule by remember { mutableStateOf<Appointment?>(null) }
    var appointmentToReject by remember { mutableStateOf<Appointment?>(null) }
    var appointmentToComplete by remember { mutableStateOf<Appointment?>(null) }

    val todayDateStr = remember {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
        sdf.format(Date())
    }

    LaunchedEffect(doctorUid) {
        viewModel.loadDoctorAppointments(doctorUid)
    }

    // Dynamic Statistics Calculation
    val todayAppointmentsCount = remember(doctorAppointments, todayDateStr) {
        doctorAppointments.count { it.appointmentDate == todayDateStr && it.appointmentStatus != "Cancelled" && it.appointmentStatus != "Rejected" }
    }

    val upcomingAppointmentsCount = remember(doctorAppointments, todayDateStr) {
        doctorAppointments.count {
            (it.appointmentStatus == "Pending" || it.appointmentStatus == "Accepted" || it.appointmentStatus == "Rescheduled") &&
                    it.appointmentDate >= todayDateStr
        }
    }

    val completedAppointmentsCount = remember(doctorAppointments) {
        doctorAppointments.count { it.appointmentStatus == "Completed" }
    }

    val cancelledAppointmentsCount = remember(doctorAppointments) {
        doctorAppointments.count { it.appointmentStatus == "Cancelled" || it.appointmentStatus == "Rejected" }
    }

    val filteredList = remember(doctorAppointments, selectedTab, todayDateStr) {
        when (selectedTab) {
            0 -> doctorAppointments.filter { it.appointmentDate == todayDateStr }
            1 -> doctorAppointments.filter {
                (it.appointmentStatus == "Pending" || it.appointmentStatus == "Accepted" || it.appointmentStatus == "Rescheduled") &&
                        it.appointmentDate >= todayDateStr
            }
            2 -> doctorAppointments.filter { it.appointmentStatus == "Completed" }
            3 -> doctorAppointments.filter { it.appointmentStatus == "Cancelled" || it.appointmentStatus == "Rejected" }
            else -> doctorAppointments
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "Doctor Appointment Desk",
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF0F172A)
                        )
                        Text(
                            text = "Manage schedule, reviews & real-time updates",
                            fontSize = 12.sp,
                            color = Color(0xFF64748B)
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = Color(0xFF0F172A)
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.White)
            )
        },
        containerColor = Color(0xFFF8FAFC)
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp)
        ) {
            Spacer(Modifier.height(8.dp))

            // Statistics Grid Dashboard
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                DoctorStatCard(
                    title = "Today's",
                    value = todayAppointmentsCount.toString(),
                    icon = Icons.Default.Today,
                    bgColor = Color(0xFFEFF6FF),
                    contentColor = Color(0xFF2563EB),
                    modifier = Modifier.weight(1f),
                    onClick = { selectedTab = 0 }
                )
                DoctorStatCard(
                    title = "Upcoming",
                    value = upcomingAppointmentsCount.toString(),
                    icon = Icons.Default.Event,
                    bgColor = Color(0xFFF0FDF4),
                    contentColor = Color(0xFF16A34A),
                    modifier = Modifier.weight(1f),
                    onClick = { selectedTab = 1 }
                )
                DoctorStatCard(
                    title = "Completed",
                    value = completedAppointmentsCount.toString(),
                    icon = Icons.Default.CheckCircle,
                    bgColor = Color(0xFFF5F3FF),
                    contentColor = Color(0xFF7C3AED),
                    modifier = Modifier.weight(1f),
                    onClick = { selectedTab = 2 }
                )
                DoctorStatCard(
                    title = "Cancelled",
                    value = cancelledAppointmentsCount.toString(),
                    icon = Icons.Default.Cancel,
                    bgColor = Color(0xFFFEF2F2),
                    contentColor = Color(0xFFDC2626),
                    modifier = Modifier.weight(1f),
                    onClick = { selectedTab = 3 }
                )
            }

            Spacer(Modifier.height(14.dp))

            // Filter Tabs Bar
            ScrollableTabRow(
                selectedTabIndex = selectedTab,
                containerColor = Color.White,
                contentColor = Color(0xFF2563EB),
                edgePadding = 4.dp
            ) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = { Text("Today ($todayAppointmentsCount)", fontWeight = if (selectedTab == 0) FontWeight.Bold else FontWeight.Normal) }
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = { Text("Upcoming ($upcomingAppointmentsCount)", fontWeight = if (selectedTab == 1) FontWeight.Bold else FontWeight.Normal) }
                )
                Tab(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    text = { Text("Completed ($completedAppointmentsCount)", fontWeight = if (selectedTab == 2) FontWeight.Bold else FontWeight.Normal) }
                )
                Tab(
                    selected = selectedTab == 3,
                    onClick = { selectedTab = 3 },
                    text = { Text("Cancelled ($cancelledAppointmentsCount)", fontWeight = if (selectedTab == 3) FontWeight.Bold else FontWeight.Normal) }
                )
                Tab(
                    selected = selectedTab == 4,
                    onClick = { selectedTab = 4 },
                    text = { Text("All (${doctorAppointments.size})", fontWeight = if (selectedTab == 4) FontWeight.Bold else FontWeight.Normal) }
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
            } else if (filteredList.isEmpty()) {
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
                            text = when (selectedTab) {
                                0 -> "No appointments scheduled for today."
                                1 -> "No upcoming appointments."
                                2 -> "No completed appointments yet."
                                3 -> "No cancelled or rejected appointments."
                                else -> "No appointments found."
                            },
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
                    items(filteredList, key = { it.appointmentId }) { appointment ->
                        DoctorAppointmentCard(
                            appointment = appointment,
                            isToday = (appointment.appointmentDate == todayDateStr),
                            onAccept = {
                                viewModel.acceptAppointment(appointment.appointmentId, appointment.patientId, doctorUid) { success, err ->
                                    if (success) {
                                        Toast.makeText(context, "Appointment Accepted! Patient notified.", Toast.LENGTH_SHORT).show()
                                    } else {
                                        Toast.makeText(context, err ?: "Failed to accept.", Toast.LENGTH_LONG).show()
                                    }
                                }
                            },
                            onReject = { appointmentToReject = appointment },
                            onReschedule = { appointmentToReschedule = appointment },
                            onMarkCompleted = { appointmentToComplete = appointment }
                        )
                    }
                }
            }
        }
    }

    // Confirmation Modal for Rejecting Appointment
    if (appointmentToReject != null) {
        val appt = appointmentToReject!!
        AlertDialog(
            onDismissRequest = { appointmentToReject = null },
            icon = {
                Icon(
                    imageVector = Icons.Default.Cancel,
                    contentDescription = null,
                    tint = Color(0xFFDC2626),
                    modifier = Modifier.size(36.dp)
                )
            },
            title = {
                Text("Reject Appointment", fontWeight = FontWeight.Bold)
            },
            text = {
                Text(
                    text = "Are you sure you want to reject the appointment request from ${appt.patientName} on ${appt.appointmentDate} at ${appt.appointmentTime}?",
                    fontSize = 14.sp,
                    color = Color(0xFF334155)
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.rejectAppointment(appt.appointmentId, appt.patientId, doctorUid) { success, err ->
                            if (success) {
                                Toast.makeText(context, "Appointment Rejected. Patient notified.", Toast.LENGTH_SHORT).show()
                            } else {
                                Toast.makeText(context, err ?: "Failed to reject.", Toast.LENGTH_LONG).show()
                            }
                            appointmentToReject = null
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFDC2626)),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text("Confirm Reject", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                OutlinedButton(
                    onClick = { appointmentToReject = null },
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text("Keep Request")
                }
            },
            containerColor = Color.White,
            shape = RoundedCornerShape(20.dp)
        )
    }

    // Confirmation Modal for Completing Appointment
    if (appointmentToComplete != null) {
        val appt = appointmentToComplete!!
        AlertDialog(
            onDismissRequest = { appointmentToComplete = null },
            icon = {
                Icon(
                    imageVector = Icons.Default.CheckCircle,
                    contentDescription = null,
                    tint = Color(0xFF16A34A),
                    modifier = Modifier.size(36.dp)
                )
            },
            title = {
                Text("Mark as Completed", fontWeight = FontWeight.Bold)
            },
            text = {
                Text(
                    text = "Mark consultation for ${appt.patientName} as completed?",
                    fontSize = 14.sp,
                    color = Color(0xFF334155)
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.markAppointmentCompleted(appt.appointmentId, appt.patientId, doctorUid) { success, err ->
                            if (success) {
                                Toast.makeText(context, "Appointment marked as completed!", Toast.LENGTH_SHORT).show()
                            } else {
                                Toast.makeText(context, err ?: "Failed to complete.", Toast.LENGTH_LONG).show()
                            }
                            appointmentToComplete = null
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF16A34A)),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text("Mark Completed", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                OutlinedButton(
                    onClick = { appointmentToComplete = null },
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text("Cancel")
                }
            },
            containerColor = Color.White,
            shape = RoundedCornerShape(20.dp)
        )
    }

    // Reschedule Appointment Dialog for Doctor
    if (appointmentToReschedule != null) {
        DoctorRescheduleDialog(
            appointment = appointmentToReschedule!!,
            onDismiss = { appointmentToReschedule = null },
            onConfirmReschedule = { newDate, newTime ->
                val appt = appointmentToReschedule!!
                viewModel.doctorRescheduleAppointment(
                    appointmentId = appt.appointmentId,
                    patientId = appt.patientId,
                    doctorId = doctorUid,
                    newDate = newDate,
                    newTime = newTime
                ) { success, error ->
                    if (success) {
                        Toast.makeText(context, "Appointment rescheduled to $newDate at $newTime. Patient automatically notified!", Toast.LENGTH_LONG).show()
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
fun DoctorStatCard(
    title: String,
    value: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    bgColor: Color,
    contentColor: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Card(
        modifier = modifier.clickable { onClick() },
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = bgColor),
        elevation = CardDefaults.cardElevation(2.dp)
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(imageVector = icon, contentDescription = title, tint = contentColor, modifier = Modifier.size(20.dp))
            Spacer(Modifier.height(4.dp))
            Text(text = value, fontSize = 18.sp, fontWeight = FontWeight.Bold, color = contentColor)
            Text(text = title, fontSize = 10.sp, fontWeight = FontWeight.Medium, color = Color(0xFF475569))
        }
    }
}

@Composable
fun DoctorAppointmentCard(
    appointment: Appointment,
    isToday: Boolean,
    onAccept: () -> Unit,
    onReject: () -> Unit,
    onReschedule: () -> Unit,
    onMarkCompleted: () -> Unit
) {
    val statusColor = when (appointment.appointmentStatus) {
        "Accepted" -> Color(0xFF16A34A)
        "Completed" -> Color(0xFF2563EB)
        "Rescheduled" -> Color(0xFFD97706)
        "Rejected", "Cancelled" -> Color(0xFFDC2626)
        else -> Color(0xFFEAB308) // Pending
    }

    val statusBg = when (appointment.appointmentStatus) {
        "Accepted" -> Color(0xFFDCFCE7)
        "Completed" -> Color(0xFFDBEAFE)
        "Rescheduled" -> Color(0xFFFEF3C7)
        "Rejected", "Cancelled" -> Color(0xFFFEE2E2)
        else -> Color(0xFFFEF9C3) // Pending
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(3.dp),
        border = BorderStroke(1.dp, if (isToday) Color(0xFF3B82F6) else Color(0xFFE2E8F0))
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(CircleShape)
                            .background(Color(0xFFEFF6FF)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Person,
                            contentDescription = null,
                            tint = Color(0xFF2563EB),
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = appointment.patientName.ifBlank { "Patient" },
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF0F172A)
                            )
                            if (isToday) {
                                Spacer(Modifier.width(6.dp))
                                Surface(
                                    color = Color(0xFF2563EB),
                                    shape = RoundedCornerShape(6.dp)
                                ) {
                                    Text(
                                        text = "TODAY",
                                        color = Color.White,
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }
                        Text(
                            text = appointment.consultationType,
                            fontSize = 12.sp,
                            color = Color(0xFF64748B)
                        )
                    }
                }

                Surface(
                    color = statusBg,
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(
                        text = appointment.appointmentStatus,
                        color = statusColor,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }

            HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp), color = Color(0xFFF1F5F9))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(imageVector = Icons.Default.CalendarToday, contentDescription = null, tint = Color(0xFF64748B), modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(text = appointment.appointmentDate, fontSize = 13.sp, fontWeight = FontWeight.Medium, color = Color(0xFF334155))
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(imageVector = Icons.Default.AccessTime, contentDescription = null, tint = Color(0xFF64748B), modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(text = appointment.appointmentTime, fontSize = 13.sp, fontWeight = FontWeight.Medium, color = Color(0xFF334155))
                }
            }

            if (appointment.reason.isNotBlank()) {
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(imageVector = Icons.Default.Notes, contentDescription = null, tint = Color(0xFF64748B), modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "Reason: ${appointment.reason}",
                        fontSize = 12.sp,
                        color = Color(0xFF475569),
                        maxLines = 2
                    )
                }
            }

            // Doctor Action Controls
            if (appointment.appointmentStatus != "Completed" &&
                appointment.appointmentStatus != "Cancelled" &&
                appointment.appointmentStatus != "Rejected") {

                Spacer(Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (appointment.appointmentStatus == "Pending" || appointment.appointmentStatus == "Rescheduled") {
                        Button(
                            onClick = onAccept,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF16A34A)),
                            contentPadding = PaddingValues(vertical = 6.dp)
                        ) {
                            Icon(imageVector = Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Accept", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }

                    if (appointment.appointmentStatus == "Accepted") {
                        Button(
                            onClick = onMarkCompleted,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2563EB)),
                            contentPadding = PaddingValues(vertical = 6.dp)
                        ) {
                            Icon(imageVector = Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Complete", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }

                    OutlinedButton(
                        onClick = onReschedule,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(vertical = 6.dp)
                    ) {
                        Icon(imageVector = Icons.Default.EditCalendar, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Reschedule", fontSize = 12.sp, fontWeight = FontWeight.Medium)
                    }

                    OutlinedButton(
                        onClick = onReject,
                        modifier = Modifier.weight(0.9f),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFDC2626)),
                        border = BorderStroke(1.dp, Color(0xFFFCA5A5)),
                        contentPadding = PaddingValues(vertical = 6.dp)
                    ) {
                        Icon(imageVector = Icons.Default.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Reject", fontSize = 12.sp, fontWeight = FontWeight.Medium)
                    }
                }
            }
        }
    }
}

@Composable
fun DoctorRescheduleDialog(
    appointment: Appointment,
    onDismiss: () -> Unit,
    onConfirmReschedule: (String, String) -> Unit
) {
    var selectedDateStr by remember { mutableStateOf(appointment.appointmentDate) }
    var selectedTimeSlot by remember { mutableStateOf(appointment.appointmentTime) }

    val dateOptions = remember {
        val list = mutableListOf<String>()
        val calendar = Calendar.getInstance()
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
        for (i in 0..14) {
            list.add(sdf.format(calendar.time))
            calendar.add(Calendar.DAY_OF_YEAR, 1)
        }
        list
    }

    val timeSlots = listOf(
        "09:00 AM", "09:30 AM", "10:00 AM", "10:30 AM",
        "11:00 AM", "11:30 AM", "02:00 PM", "02:30 PM",
        "03:00 PM", "03:30 PM", "04:00 PM", "04:30 PM"
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Reschedule Appointment",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF0F172A)
            )
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "Patient: ${appointment.patientName}",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color(0xFF475569)
                )
                Spacer(Modifier.height(10.dp))

                Text("Select New Date:", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color(0xFF334155))
                Spacer(Modifier.height(6.dp))

                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(dateOptions) { date ->
                        val isSelected = (date == selectedDateStr)
                        Surface(
                            modifier = Modifier.clickable { selectedDateStr = date },
                            shape = RoundedCornerShape(8.dp),
                            color = if (isSelected) Color(0xFF2563EB) else Color(0xFFF1F5F9),
                            border = if (isSelected) null else BorderStroke(1.dp, Color(0xFFCBD5E1))
                        ) {
                            Text(
                                text = date,
                                color = if (isSelected) Color.White else Color(0xFF334155),
                                fontSize = 12.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                }

                Spacer(Modifier.height(14.dp))
                Text("Select New Time Slot:", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color(0xFF334155))
                Spacer(Modifier.height(6.dp))

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    timeSlots.chunked(3).forEach { chunk ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            chunk.forEach { time ->
                                val isSelected = (time == selectedTimeSlot)
                                Surface(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable { selectedTimeSlot = time },
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (isSelected) Color(0xFF2563EB) else Color(0xFFF8FAFC),
                                    border = BorderStroke(1.dp, if (isSelected) Color(0xFF2563EB) else Color(0xFFCBD5E1))
                                ) {
                                    Text(
                                        text = time,
                                        color = if (isSelected) Color.White else Color(0xFF334155),
                                        fontSize = 11.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                        modifier = Modifier.padding(vertical = 8.dp),
                                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirmReschedule(selectedDateStr, selectedTimeSlot) },
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2563EB)),
                shape = RoundedCornerShape(10.dp)
            ) {
                Text("Save Reschedule", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            OutlinedButton(
                onClick = onDismiss,
                shape = RoundedCornerShape(10.dp)
            ) {
                Text("Cancel")
            }
        },
        containerColor = Color.White,
        shape = RoundedCornerShape(20.dp)
    )
}
