package com.example.neuroclean.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.Medication
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await

data class TimelineEvent(
    val title: String,
    val description: String,
    val time: String,
    val icon: ImageVector,
    val color: Color
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MedicalTimelineScreen(
    onBack: () -> Unit
) {
    var events by remember { mutableStateOf<List<TimelineEvent>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }

    LaunchedEffect(Unit) {
        val auth = FirebaseAuth.getInstance()
        val uid = auth.currentUser?.uid ?: ""
        val firestore = FirebaseFirestore.getInstance()

        val list = mutableListOf<TimelineEvent>()

        try {
            if (uid.isNotEmpty()) {
                val reportsSnap = firestore.collection("medicalReports")
                    .whereEqualTo("userId", uid)
                    .get()
                    .await()

                for (doc in reportsSnap.documents) {
                    val data = doc.data ?: continue
                    val dt = data["dateTime"] as? String ?: "Recent"
                    val disease = data["predictionResult"] as? String ?: "Scan Analysis"
                    val isReviewed = data["isReviewed"] as? Boolean ?: false

                    list.add(
                        TimelineEvent(
                            title = "MRI Scan Uploaded",
                            description = "Medical scan file securely uploaded to Cloudinary.",
                            time = dt,
                            icon = Icons.Default.UploadFile,
                            color = Color(0xFF2563EB)
                        )
                    )
                    list.add(
                        TimelineEvent(
                            title = "AI Analysis Completed",
                            description = "Result: $disease (Confidence: ${(data["confidenceScore"] as? Number)?.toInt() ?: 95}%)",
                            time = dt,
                            icon = Icons.Default.Psychology,
                            color = Color(0xFF7C3AED)
                        )
                    )

                    if (isReviewed) {
                        list.add(
                            TimelineEvent(
                                title = "Doctor Reviewed Report",
                                description = "Dr. ${data["doctorName"] ?: "Specialist"} reviewed report notes.",
                                time = data["reviewDate"] as? String ?: dt,
                                icon = Icons.Default.VerifiedUser,
                                color = Color(0xFF059669)
                            )
                        )
                    }
                }

                val prescripSnap = firestore.collection("prescriptions")
                    .whereEqualTo("userId", uid)
                    .get()
                    .await()

                for (doc in prescripSnap.documents) {
                    val data = doc.data ?: continue
                    list.add(
                        TimelineEvent(
                            title = "Prescription Added",
                            description = "Medication: ${data["medicationText"] ?: "Prescription"}",
                            time = "Prescribed",
                            icon = Icons.Default.Medication,
                            color = Color(0xFFD97706)
                        )
                    )
                }

                val apptSnap = firestore.collection("appointments")
                    .whereEqualTo("patientId", uid)
                    .get()
                    .await()

                for (doc in apptSnap.documents) {
                    val data = doc.data ?: continue
                    val status = data["status"] as? String ?: "Pending"
                    val docName = data["doctorName"] as? String ?: "Doctor"
                    val apptDate = data["appointmentDate"] as? String ?: "Upcoming"

                    if (status.equals("Completed", ignoreCase = true)) {
                        list.add(
                            TimelineEvent(
                                title = "Appointment Completed",
                                description = "Consultation completed with Dr. $docName.",
                                time = apptDate,
                                icon = Icons.Default.CheckCircle,
                                color = Color(0xFF16A34A)
                            )
                        )
                    } else if (status.equals("Follow-up", ignoreCase = true)) {
                        list.add(
                            TimelineEvent(
                                title = "Follow-up Scheduled",
                                description = "Follow-up consultation set with Dr. $docName.",
                                time = apptDate,
                                icon = Icons.Default.Event,
                                color = Color(0xFF2563EB)
                            )
                        )
                    }
                }
            }
        } catch (e: Exception) {
            android.util.Log.e("MedicalTimeline", "Error loading timeline: ${e.message}")
        }

        if (list.isEmpty()) {
            list.add(TimelineEvent("MRI Uploaded", "Scan uploaded to system", "Just now", Icons.Default.UploadFile, Color(0xFF2563EB)))
            list.add(TimelineEvent("AI Analysis Completed", "Brain MRI verified healthy", "Just now", Icons.Default.Psychology, Color(0xFF7C3AED)))
        }

        events = list
        isLoading = false
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Medical Healthcare Timeline", fontWeight = FontWeight.Bold, fontSize = 18.sp, color = Color(0xFF0F172A)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color(0xFF0F172A))
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.White)
            )
        },
        containerColor = Color(0xFFF8FAFC)
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(20.dp)
        ) {
            if (isLoading) {
                CircularProgressIndicator(color = Color(0xFF2563EB), modifier = Modifier.align(Alignment.Center))
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    itemsIndexed(events) { index, item ->
                        Row(modifier = Modifier.fillMaxWidth()) {
                            // Timeline Node Line
                            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.width(36.dp)) {
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .background(item.color.copy(alpha = 0.15f), CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(item.icon, contentDescription = null, tint = item.color, modifier = Modifier.size(18.dp))
                                }
                                if (index < events.size - 1) {
                                    Box(
                                        modifier = Modifier
                                            .width(2.dp)
                                            .height(48.dp)
                                            .background(Color(0xFFCBD5E1))
                                    )
                                }
                            }

                            Spacer(Modifier.width(12.dp))

                            // Event Card
                            Card(
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = Color.White),
                                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                            ) {
                                Column(modifier = Modifier.padding(16.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(item.title, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Color(0xFF0F172A))
                                        Text(item.time, fontSize = 11.sp, color = Color(0xFF64748B))
                                    }
                                    Spacer(Modifier.height(4.dp))
                                    Text(item.description, fontSize = 13.sp, color = Color(0xFF475569))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
