package com.example.neuroclean.screens

import android.widget.Toast
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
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
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.neuroclean.model.Appointment
import com.example.neuroclean.model.Doctor
import com.example.neuroclean.viewmodel.AppointmentViewModel
import com.example.neuroclean.viewmodel.BookingUiState
import com.google.firebase.auth.FirebaseAuth
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BookAppointmentScreen(
    doctor: Doctor,
    onBack: () -> Unit,
    onNavigateToHistory: () -> Unit,
    onNavigateHome: () -> Unit,
    viewModel: AppointmentViewModel = viewModel()
) {
    val context = LocalContext.current
    val auth = FirebaseAuth.getInstance()
    val currentUser = auth.currentUser
    val userId = currentUser?.uid ?: "user_demo"
    val patientName = currentUser?.displayName ?: currentUser?.email?.substringBefore("@") ?: "Patient"

    val selectedDate by viewModel.selectedDate.collectAsState()
    val selectedTimeSlot by viewModel.selectedTimeSlot.collectAsState()
    val consultationType by viewModel.consultationType.collectAsState()
    val reason by viewModel.reason.collectAsState()
    val bookedSlots by viewModel.bookedSlots.collectAsState()
    val bookingState by viewModel.bookingState.collectAsState()

    // Generate upcoming dates for next 14 days
    val upcomingDates = remember {
        val list = mutableListOf<Pair<String, String>>() // Pair(displayLabel, isoDateString)
        val calendar = Calendar.getInstance()
        val dayFormat = SimpleDateFormat("EEE\ndd MMM", Locale.getDefault())
        val isoFormat = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
        for (i in 0 until 14) {
            val dateStr = dayFormat.format(calendar.time)
            val isoStr = isoFormat.format(calendar.time)
            list.add(Pair(dateStr, isoStr))
            calendar.add(Calendar.DAY_OF_YEAR, 1)
        }
        list
    }

    val availableTimeSlots = remember {
        listOf(
            "09:00 AM", "09:30 AM", "10:00 AM", "10:30 AM",
            "11:00 AM", "11:30 AM", "02:00 PM", "02:30 PM",
            "03:00 PM", "03:30 PM", "04:00 PM", "04:30 PM"
        )
    }

    LaunchedEffect(doctor) {
        viewModel.setDoctor(doctor)
        if (upcomingDates.isNotEmpty()) {
            viewModel.selectDate(upcomingDates[0].second)
        }
    }

    var successAppointment by remember { mutableStateOf<Appointment?>(null) }

    LaunchedEffect(bookingState) {
        when (val state = bookingState) {
            is BookingUiState.Success -> {
                successAppointment = state.appointment
            }
            is BookingUiState.Error -> {
                Toast.makeText(context, state.errorMessage, Toast.LENGTH_LONG).show()
            }
            else -> {}
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Book Appointment",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF0F172A)
                    )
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
        containerColor = Color(0xFFFAFAFC)
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            if (successAppointment != null) {
                // Booking Success Animated Screen Overlay
                BookingSuccessOverlay(
                    appointment = successAppointment!!,
                    onViewHistory = {
                        viewModel.resetBookingState()
                        onNavigateToHistory()
                    },
                    onHome = {
                        viewModel.resetBookingState()
                        onNavigateHome()
                    }
                )
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp)
                        .verticalScroll(rememberScrollState())
                ) {
                    Spacer(Modifier.height(8.dp))

                    // 1. Doctor Details Card (All 7 required attributes displayed)
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = Color(0xFFDBEAFE),
                                    modifier = Modifier.size(54.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Default.Person,
                                            contentDescription = null,
                                            tint = Color(0xFF1D4ED8),
                                            modifier = Modifier.size(32.dp)
                                        )
                                    }
                                }
                                Spacer(Modifier.width(14.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = doctor.name,
                                        fontSize = 18.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF0F172A)
                                    )
                                    Spacer(Modifier.height(2.dp))
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = Color(0xFFEFF6FF)
                                        ) {
                                            Text(
                                                text = doctor.specialization,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = Color(0xFF2563EB),
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                        Spacer(Modifier.width(8.dp))
                                        Text(
                                            text = "${doctor.experienceYears} Years Experience",
                                            fontSize = 12.sp,
                                            color = Color(0xFF64748B)
                                        )
                                    }
                                }
                            }

                            Spacer(Modifier.height(14.dp))
                            HorizontalDivider(color = Color(0xFFF1F5F9))
                            Spacer(Modifier.height(14.dp))

                            // Grid of Details: Rating, Fee, Distance, Address
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column {
                                    Text("Rating", fontSize = 11.sp, color = Color(0xFF64748B))
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Default.Star, contentDescription = null, tint = Color(0xFFF59E0B), modifier = Modifier.size(14.dp))
                                        Spacer(Modifier.width(2.dp))
                                        Text("${doctor.rating} (${doctor.reviewCount})", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color(0xFF0F172A))
                                    }
                                }

                                Column {
                                    Text("Consultation Fee", fontSize = 11.sp, color = Color(0xFF64748B))
                                    Text("$${doctor.consultationFee.toInt()}", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Color(0xFF059669))
                                }

                                Column {
                                    Text("Distance", fontSize = 11.sp, color = Color(0xFF64748B))
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Default.LocationOn, contentDescription = null, tint = Color(0xFF2563EB), modifier = Modifier.size(14.dp))
                                        Spacer(Modifier.width(2.dp))
                                        Text("${doctor.distanceKm} km", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color(0xFF0F172A))
                                    }
                                }
                            }

                            Spacer(Modifier.height(10.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Business, contentDescription = null, tint = Color(0xFF64748B), modifier = Modifier.size(14.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = doctor.clinicAddress,
                                    fontSize = 12.sp,
                                    color = Color(0xFF475569),
                                    maxLines = 1
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(20.dp))

                    // 2. Consultation Type Selection
                    Text(
                        text = "Consultation Type",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF0F172A)
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        listOf("In-Person Clinic Visit", "Online Video Consultation").forEach { type ->
                            val selected = consultationType == type
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { viewModel.setConsultationType(type) },
                                shape = RoundedCornerShape(14.dp),
                                color = if (selected) Color(0xFFEFF6FF) else Color.White,
                                border = BorderStroke(1.5.dp, if (selected) Color(0xFF2563EB) else Color(0xFFE2E8F0))
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = if (type.contains("Clinic")) Icons.Default.MedicalServices else Icons.Default.Videocam,
                                        contentDescription = null,
                                        tint = if (selected) Color(0xFF2563EB) else Color(0xFF64748B),
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = type,
                                        fontSize = 12.sp,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (selected) Color(0xFF1E3A8A) else Color(0xFF475569)
                                    )
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(20.dp))

                    // 3. Date Selection
                    Text(
                        text = "Select Date",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF0F172A)
                    )
                    Spacer(Modifier.height(8.dp))
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(upcomingDates) { (label, isoDate) ->
                            val selected = selectedDate == isoDate
                            Surface(
                                modifier = Modifier
                                    .width(72.dp)
                                    .clickable { viewModel.selectDate(isoDate) },
                                shape = RoundedCornerShape(16.dp),
                                color = if (selected) Color(0xFF2563EB) else Color.White,
                                border = BorderStroke(1.dp, if (selected) Color(0xFF2563EB) else Color(0xFFE2E8F0)),
                                shadowElevation = if (selected) 4.dp else 1.dp
                            ) {
                                Column(
                                    modifier = Modifier.padding(vertical = 12.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = label.substringBefore("\n"),
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = if (selected) Color.White.copy(alpha = 0.8f) else Color(0xFF64748B)
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = label.substringAfter("\n"),
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (selected) Color.White else Color(0xFF0F172A)
                                    )
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(20.dp))

                    // 4. Time Slot Selection (Grid)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Select Time Slot",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF0F172A)
                        )
                        Text(
                            text = "${availableTimeSlots.size - bookedSlots.size} slots open",
                            fontSize = 12.sp,
                            color = Color(0xFF16A34A),
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    Spacer(Modifier.height(10.dp))

                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        availableTimeSlots.chunked(3).forEach { rowSlots ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                rowSlots.forEach { slot ->
                                    val isBooked = bookedSlots.contains(slot)
                                    val selected = selectedTimeSlot == slot

                                    Surface(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clickable(enabled = !isBooked) { viewModel.selectTimeSlot(slot) },
                                        shape = RoundedCornerShape(12.dp),
                                        color = when {
                                            isBooked -> Color(0xFFF1F5F9)
                                            selected -> Color(0xFF2563EB)
                                            else -> Color.White
                                        },
                                        border = BorderStroke(
                                            1.dp,
                                            when {
                                                isBooked -> Color(0xFFE2E8F0)
                                                selected -> Color(0xFF2563EB)
                                                else -> Color(0xFFCBD5E1)
                                            }
                                        )
                                    ) {
                                        Box(
                                            modifier = Modifier.padding(vertical = 12.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = if (isBooked) "$slot (Booked)" else slot,
                                                fontSize = 12.sp,
                                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                                color = when {
                                                    isBooked -> Color(0xFF94A3B8)
                                                    selected -> Color.White
                                                    else -> Color(0xFF1E293B)
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(20.dp))

                    // 5. Consultation Reason
                    Text(
                        text = "Reason for Consultation",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF0F172A)
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = reason,
                        onValueChange = { viewModel.updateReason(it) },
                        placeholder = { Text("e.g. Brain MRI scan evaluation, headaches, follow-up...") },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Color(0xFF2563EB),
                            unfocusedBorderColor = Color(0xFFCBD5E1),
                            focusedContainerColor = Color.White,
                            unfocusedContainerColor = Color.White
                        ),
                        maxLines = 3
                    )

                    Spacer(Modifier.height(10.dp))

                    // Quick Suggestion Chips for Reason
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(listOf("MRI Scan Review", "Second Opinion", "Surgical Consultation", "Headache Follow-up")) { tag ->
                            SuggestionChip(
                                onClick = { viewModel.updateReason(tag) },
                                label = { Text(tag, fontSize = 11.sp) },
                                shape = RoundedCornerShape(8.dp)
                            )
                        }
                    }

                    Spacer(Modifier.height(24.dp))

                    // Summary & Confirm Button
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        color = Color(0xFFF8FAFC),
                        border = BorderStroke(1.dp, Color(0xFFE2E8F0))
                    ) {
                        Row(
                            modifier = Modifier
                                .padding(16.dp)
                                .fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text("Total Amount", fontSize = 12.sp, color = Color(0xFF64748B))
                                Text(
                                    text = "$${doctor.consultationFee.toInt()}",
                                    fontSize = 20.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF059669)
                                )
                            }

                            Button(
                                onClick = {
                                    viewModel.confirmBooking(
                                        patientId = userId,
                                        patientName = patientName,
                                        onSuccess = { created ->
                                            successAppointment = created
                                        }
                                    )
                                },
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2563EB)),
                                enabled = bookingState !is BookingUiState.Loading && selectedDate.isNotEmpty() && selectedTimeSlot.isNotEmpty()
                            ) {
                                if (bookingState is BookingUiState.Loading) {
                                    CircularProgressIndicator(color = Color.White, modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                                } else {
                                    Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Confirm Booking", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(30.dp))
                }
            }
        }
    }
}

@Composable
fun BookingSuccessOverlay(
    appointment: Appointment,
    onViewHistory: () -> Unit,
    onHome: () -> Unit
) {
    var scaleState by remember { mutableStateOf(0f) }
    val animatedScale by animateFloatAsState(
        targetValue = scaleState,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessLow
        )
    )

    LaunchedEffect(Unit) {
        scaleState = 1f
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.White)
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        // Animated Check Circle Graphic
        Box(
            modifier = Modifier
                .scale(animatedScale)
                .size(100.dp)
                .background(Color(0xFFDCFCE7), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.CheckCircle,
                contentDescription = "Success",
                tint = Color(0xFF16A34A),
                modifier = Modifier.size(64.dp)
            )
        }

        Spacer(Modifier.height(24.dp))

        Text(
            text = "Appointment Confirmed!",
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold,
            color = Color(0xFF0F172A)
        )

        Spacer(Modifier.height(8.dp))

        Text(
            text = "Your consultation request has been successfully registered and saved to Firestore.",
            fontSize = 14.sp,
            color = Color(0xFF64748B),
            modifier = Modifier.padding(horizontal = 16.dp),
            lineHeight = 20.sp
        )

        Spacer(Modifier.height(24.dp))

        // Appointment Summary Card
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0xFFF8FAFC)),
            border = BorderStroke(1.dp, Color(0xFFE2E8F0))
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Doctor", fontSize = 13.sp, color = Color(0xFF64748B))
                    Text(appointment.doctorName, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Color(0xFF0F172A))
                }
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Specialization", fontSize = 13.sp, color = Color(0xFF64748B))
                    Text(appointment.specialization, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFF2563EB))
                }
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Date & Time", fontSize = 13.sp, color = Color(0xFF64748B))
                    Text("${appointment.appointmentDate} at ${appointment.appointmentTime}", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color(0xFF0F172A))
                }
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Consultation Type", fontSize = 13.sp, color = Color(0xFF64748B))
                    Text(appointment.consultationType, fontSize = 13.sp, color = Color(0xFF334155))
                }
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Booking Reference", fontSize = 13.sp, color = Color(0xFF64748B))
                    Text(appointment.appointmentId.take(12), fontSize = 12.sp, fontWeight = FontWeight.Medium, color = Color(0xFF64748B))
                }
            }
        }

        Spacer(Modifier.height(32.dp))

        Button(
            onClick = onViewHistory,
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp),
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2563EB))
        ) {
            Icon(Icons.Default.CalendarMonth, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("View My Appointments", fontSize = 15.sp, fontWeight = FontWeight.Bold)
        }

        Spacer(Modifier.height(12.dp))

        OutlinedButton(
            onClick = onHome,
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp),
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, Color(0xFFCBD5E1))
        ) {
            Text("Return to Dashboard", fontSize = 15.sp, color = Color(0xFF334155))
        }
    }
}
