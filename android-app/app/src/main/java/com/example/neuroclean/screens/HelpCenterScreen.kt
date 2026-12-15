package com.example.neuroclean.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.neuroclean.ai.assistant.AIAssistantClient
import com.example.neuroclean.ai.assistant.ChatMessage
import com.example.neuroclean.ui.theme.LocalAppColors
import kotlinx.coroutines.launch

@Composable
fun HelpCenterScreen(
    resultContext: Map<String, Any>? = null,
    onBack: () -> Unit
) {
    val appColors = LocalAppColors.current
    val strings = com.example.neuroclean.i18n.LocalAppStrings.current
    val context = androidx.compose.ui.platform.LocalContext.current
    var message by remember { mutableStateOf("") }
    var aiResponse by remember(resultContext) {
        mutableStateOf(
            if (resultContext != null) {
                "Recent scan loaded: ${resultContext["bodyPart"] ?: "Medical"} ${resultContext["scanType"] ?: "Scan"} — ${resultContext["diseaseName"] ?: "Completed"} (${resultContext["confidence"] ?: "N/A"}%). Ask me about your scan report, denoising quality, or Grad-CAM."
            } else {
                "Welcome to NeuroClean AI Assistant. Ask anything about scan validation, denoising, brain tumours, confidence scores, or Grad-CAM heatmaps."
            }
        )
    }
    var isQuerying by remember { mutableStateOf(false) }
    val chatHistory = remember { mutableStateListOf<ChatMessage>() }
    val coroutineScope = rememberCoroutineScope()
    val scrollState = rememberScrollState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(appColors.background)
            .padding(20.dp)
            .verticalScroll(scrollState)
    ) {
        Spacer(modifier = Modifier.height(10.dp))

        // Navigation Header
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

        Spacer(modifier = Modifier.height(14.dp))

        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = Icons.Default.AutoAwesome,
                contentDescription = null,
                tint = appColors.primary,
                modifier = Modifier.size(30.dp)
            )
            Spacer(Modifier.width(10.dp))
            Text(
                text = strings.aiAssistantTitle,
                fontSize = 26.sp,
                fontWeight = FontWeight.Bold,
                color = appColors.textPrimary
            )
        }

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = "Powered by Google Gemini AI with Clinical Safety Guards",
            fontSize = 13.sp,
            color = appColors.textSecondary
        )

        Spacer(modifier = Modifier.height(20.dp))

        OutlinedTextField(
            value = message,
            onValueChange = { message = it },
            modifier = Modifier.fillMaxWidth(),
            label = { Text(strings.askQuestionHint) },
            placeholder = { Text("e.g. Explain how MRI denoising works") },
            enabled = !isQuerying,
            shape = RoundedCornerShape(16.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = appColors.inputBackground,
                unfocusedContainerColor = appColors.inputBackground,
                focusedTextColor = appColors.textPrimary,
                unfocusedTextColor = appColors.textPrimary,
                focusedBorderColor = appColors.primary,
                unfocusedBorderColor = appColors.inputBorder,
                focusedLabelColor = appColors.primary,
                unfocusedLabelColor = appColors.textSecondary
            )
        )

        Spacer(modifier = Modifier.height(16.dp))

        Button(
            enabled = !isQuerying && message.isNotBlank(),
            onClick = {
                val userMsg = message.trim()
                if (userMsg.isNotBlank()) {
                    isQuerying = true
                    chatHistory.add(ChatMessage("user", userMsg))
                    message = ""

                    coroutineScope.launch {
                        val reply = AIAssistantClient.queryAssistant(
                            userMessage = userMsg,
                            history = chatHistory.toList(),
                            resultContext = resultContext,
                            context = context
                        )
                        chatHistory.add(ChatMessage("assistant", reply))
                        aiResponse = reply
                        isQuerying = false
                    }
                }
            },
            modifier = Modifier.fillMaxWidth().height(50.dp),
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(containerColor = appColors.primary)
        ) {
            if (isQuerying) {
                CircularProgressIndicator(
                    modifier = Modifier.size(20.dp),
                    color = Color.White,
                    strokeWidth = 2.dp
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("Analyzing with Gemini...", fontWeight = FontWeight.Bold)
            } else {
                Text(strings.askAiButton, fontWeight = FontWeight.Bold)
            }
        }

        Spacer(modifier = Modifier.height(22.dp))

        Text(
            text = strings.aiResponseTitle,
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            color = appColors.textPrimary
        )

        Spacer(modifier = Modifier.height(8.dp))

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = appColors.cardBackground),
            border = BorderStroke(1.dp, appColors.cardBorder),
            elevation = CardDefaults.cardElevation(2.dp)
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Text(
                    text = aiResponse,
                    color = appColors.textPrimary,
                    fontSize = 14.sp,
                    lineHeight = 20.sp
                )
                if (chatHistory.isNotEmpty()) {
                    Spacer(Modifier.height(14.dp))
                    HorizontalDivider(color = appColors.cardBorder)
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = "Conversation Log",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = appColors.textSecondary
                    )
                    Spacer(Modifier.height(8.dp))
                    chatHistory.forEach { entry ->
                        val isUser = entry.sender == "user"
                        Text(
                            text = if (isUser) "You: ${entry.text}" else "Assistant: ${entry.text}",
                            fontSize = 13.sp,
                            fontWeight = if (isUser) FontWeight.SemiBold else FontWeight.Normal,
                            color = if (isUser) appColors.primary else appColors.textPrimary,
                            modifier = Modifier.padding(bottom = 6.dp)
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(30.dp))
    }
}
