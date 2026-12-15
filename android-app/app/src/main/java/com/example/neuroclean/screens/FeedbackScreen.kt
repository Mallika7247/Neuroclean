package com.example.neuroclean.screens

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.neuroclean.repository.FeedbackEntry
import com.example.neuroclean.repository.LocalScanStore
import com.example.neuroclean.ui.theme.LocalAppColors
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun FeedbackScreen(
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val appColors = LocalAppColors.current
    val strings = com.example.neuroclean.i18n.LocalAppStrings.current
    val currentUser = FirebaseAuth.getInstance().currentUser
    val uid = currentUser?.uid ?: "guest_user"

    BackHandler { onBack() }

    val categories = listOf("Denoising Quality", "AI Classification", "Dashboard & History", "General")
    var selectedCategory by remember { mutableStateOf(categories.first()) }
    var rating by remember { mutableIntStateOf(5) }
    var feedbackText by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var isSubmitting by remember { mutableStateOf(false) }
    var savedItems by remember(uid) { mutableStateOf(LocalScanStore.getFeedbackForUser(context, uid)) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(appColors.background)
            .padding(20.dp)
            .verticalScroll(rememberScrollState())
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
                text = strings.backToDashboard,
                fontSize = 15.sp,
                color = appColors.primary,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.clickable { onBack() }
            )
        }

        Spacer(Modifier.height(14.dp))

        Text(
            text = "Feedback & Clinical Reviews",
            fontSize = 26.sp,
            fontWeight = FontWeight.Bold,
            color = appColors.textPrimary
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = "Rate NeuroClean denoising output quality and share suggestions.",
            fontSize = 13.sp,
            color = appColors.textSecondary
        )

        Spacer(Modifier.height(18.dp))

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            color = appColors.cardBackground,
            border = BorderStroke(1.dp, appColors.cardBorder)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "Category",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = appColors.textPrimary
                )
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    categories.take(2).forEach { cat ->
                        FilterChip(
                            selected = selectedCategory == cat,
                            onClick = { selectedCategory = cat },
                            label = { Text(cat, fontSize = 11.sp) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    categories.drop(2).forEach { cat ->
                        FilterChip(
                            selected = selectedCategory == cat,
                            onClick = { selectedCategory = cat },
                            label = { Text(cat, fontSize = 11.sp) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                Spacer(Modifier.height(12.dp))

                Text(
                    text = "Experience Rating ($rating/5)",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = appColors.textPrimary
                )
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    for (star in 1..5) {
                        IconButton(onClick = { rating = star }) {
                            Icon(
                                imageVector = if (star <= rating) Icons.Filled.Star else Icons.Outlined.StarOutline,
                                contentDescription = "Rate $star",
                                tint = if (star <= rating) Color(0xFFF59E0B) else appColors.textMuted,
                                modifier = Modifier.size(30.dp)
                            )
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))

                OutlinedTextField(
                    value = feedbackText,
                    onValueChange = {
                        feedbackText = it
                        errorMsg = null
                    },
                    label = { Text("Write your feedback") },
                    placeholder = { Text("Describe scan clarity, performance, or suggestions...") },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 110.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = appColors.inputBackground,
                        unfocusedContainerColor = appColors.inputBackground,
                        focusedTextColor = appColors.textPrimary,
                        unfocusedTextColor = appColors.textPrimary,
                        focusedBorderColor = appColors.primary,
                        unfocusedBorderColor = appColors.inputBorder
                    )
                )

                if (errorMsg != null) {
                    Spacer(Modifier.height(8.dp))
                    Text(text = errorMsg!!, fontSize = 12.sp, color = Color(0xFFDC2626))
                }

                Spacer(Modifier.height(14.dp))

                Button(
                    enabled = !isSubmitting,
                    onClick = {
                        val trimmed = feedbackText.trim()
                        if (trimmed.isEmpty()) {
                            errorMsg = "Please enter feedback before submitting."
                            return@Button
                        }
                        isSubmitting = true
                        val nowStr = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(Date())
                        val entry = FeedbackEntry(
                            id = "fbk_${System.currentTimeMillis()}",
                            userId = uid,
                            category = selectedCategory,
                            rating = rating,
                            message = trimmed,
                            dateTime = nowStr
                        )
                        LocalScanStore.saveFeedback(context, entry)
                        savedItems = LocalScanStore.getFeedbackForUser(context, uid)
                        feedbackText = ""
                        rating = 5
                        isSubmitting = false

                        val fsPayload = mapOf(
                            "id" to entry.id,
                            "userId" to entry.userId,
                            "category" to entry.category,
                            "rating" to entry.rating,
                            "message" to entry.message,
                            "dateTime" to entry.dateTime,
                            "createdAt" to Timestamp.now()
                        )
                        FirebaseFirestore.getInstance().collection("feedback")
                            .document(entry.id)
                            .set(fsPayload)

                        Toast.makeText(context, "Feedback saved successfully", Toast.LENGTH_SHORT).show()
                    },
                    modifier = Modifier.fillMaxWidth().height(50.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = appColors.primary)
                ) {
                    Icon(Icons.Default.Send, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Submit Feedback", fontWeight = FontWeight.Bold)
                }
            }
        }

        Spacer(Modifier.height(20.dp))

        Text(
            text = "Saved Feedback History (${savedItems.size})",
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            color = appColors.textPrimary
        )
        Spacer(Modifier.height(10.dp))

        if (savedItems.isEmpty()) {
            Text(
                text = "No feedback submitted yet.",
                fontSize = 13.sp,
                color = appColors.textSecondary
            )
        } else {
            savedItems.forEach { item ->
                Surface(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp),
                    shape = RoundedCornerShape(14.dp),
                    color = appColors.cardBackground,
                    border = BorderStroke(1.dp, appColors.cardBorder)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = item.category,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = appColors.primary
                            )
                            Text(
                                text = "★ ${item.rating}/5 • ${item.dateTime}",
                                fontSize = 11.sp,
                                color = appColors.textMuted
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = item.message,
                            fontSize = 13.sp,
                            color = appColors.textPrimary
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(24.dp))
    }
}
