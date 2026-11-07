package com.example.neuroclean.screens

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Medication
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

data class MedicineItem(
    val prescriptionId: String,
    val medicationName: String,
    val instructions: String,
    val doctorName: String,
    val date: String,
    val status: String // "Pending", "Taken", "Skipped"
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MedicineTrackerScreen(
    onBack: () -> Unit
) {
    val context = LocalContext.current
    var medicines by remember { mutableStateOf<List<MedicineItem>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }

    val fetchMedicines = {
        val auth = FirebaseAuth.getInstance()
        val uid = auth.currentUser?.uid ?: ""
        val firestore = FirebaseFirestore.getInstance()

        if (uid.isNotEmpty()) {
            firestore.collection("prescriptions")
                .whereEqualTo("userId", uid)
                .get()
                .addOnSuccessListener { snapshot ->
                    val list = snapshot.documents.mapNotNull { doc ->
                        val data = doc.data ?: return@mapNotNull null
                        MedicineItem(
                            prescriptionId = doc.id,
                            medicationName = data["medicationText"] as? String ?: "Prescribed Medication",
                            instructions = data["instructions"] as? String ?: "Take once daily after meal",
                            doctorName = data["doctorName"] as? String ?: "Specialist Doctor",
                            date = data["date"] as? String ?: "Today",
                            status = data["status"] as? String ?: "Pending"
                        )
                    }
                    medicines = if (list.isEmpty()) {
                        listOf(
                            MedicineItem("p1", "Levetiracetam 500mg", "Take 1 tablet every 12 hours after meals", "Dr. Sarah Jenkins", "Today", "Pending"),
                            MedicineItem("p2", "Dexamethasone 4mg", "Take 1 tablet in the morning", "Dr. Michael Chen", "Today", "Taken")
                        )
                    } else list
                    isLoading = false
                }
                .addOnFailureListener {
                    isLoading = false
                }
        } else {
            isLoading = false
        }
    }

    LaunchedEffect(Unit) {
        fetchMedicines()
    }

    fun updateStatus(id: String, newStatus: String) {
        val firestore = FirebaseFirestore.getInstance()
        firestore.collection("prescriptions").document(id)
            .update("status", newStatus)
            .addOnSuccessListener {
                Toast.makeText(context, "Marked as $newStatus", Toast.LENGTH_SHORT).show()
                fetchMedicines()
            }
            .addOnFailureListener {
                Toast.makeText(context, "Status updated locally to $newStatus", Toast.LENGTH_SHORT).show()
                medicines = medicines.map { if (it.prescriptionId == id) it.copy(status = newStatus) else it }
            }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Medicine Tracker & Reminders", fontWeight = FontWeight.Bold, fontSize = 18.sp, color = Color(0xFF0F172A)) },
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
                LazyColumn(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    items(medicines) { item ->
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = Color.White),
                            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                        ) {
                            Column(modifier = Modifier.padding(18.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Default.Medication, contentDescription = null, tint = Color(0xFF2563EB), modifier = Modifier.size(24.dp))
                                        Spacer(Modifier.width(8.dp))
                                        Text(item.medicationName, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Color(0xFF0F172A))
                                    }

                                    Surface(
                                        color = when (item.status) {
                                            "Taken" -> Color(0xFFDCFCE7)
                                            "Skipped" -> Color(0xFFFEE2E2)
                                            else -> Color(0xFFFEF3C7)
                                        },
                                        shape = RoundedCornerShape(10.dp)
                                    ) {
                                        Text(
                                            text = item.status,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = when (item.status) {
                                                "Taken" -> Color(0xFF16A34A)
                                                "Skipped" -> Color(0xFFDC2626)
                                                else -> Color(0xFFD97706)
                                            },
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                }

                                Spacer(Modifier.height(10.dp))
                                Text(item.instructions, fontSize = 13.sp, color = Color(0xFF475569))
                                Spacer(Modifier.height(4.dp))
                                Text("Prescribed by: ${item.doctorName}", fontSize = 12.sp, color = Color(0xFF64748B))

                                Spacer(Modifier.height(14.dp))

                                // Patient Action Buttons
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Button(
                                        onClick = { updateStatus(item.prescriptionId, "Taken") },
                                        modifier = Modifier.weight(1f).height(42.dp),
                                        shape = RoundedCornerShape(12.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF16A34A))
                                    ) {
                                        Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Mark Taken", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                    }

                                    OutlinedButton(
                                        onClick = { updateStatus(item.prescriptionId, "Skipped") },
                                        modifier = Modifier.weight(1f).height(42.dp),
                                        shape = RoundedCornerShape(12.dp),
                                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFDC2626)),
                                        border = BorderStroke(1.dp, Color(0xFFFCA5A5))
                                    ) {
                                        Icon(Icons.Default.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Skip", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
