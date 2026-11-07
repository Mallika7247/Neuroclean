package com.example.neuroclean.model

import com.google.firebase.Timestamp
import java.util.UUID

data class NotificationModel(
    val id: String = UUID.randomUUID().toString(),
    val userId: String = "",
    val senderId: String = "",
    val title: String = "",
    val message: String = "",
    val type: String = "MRI Upload Successful", // MRI Upload Successful, AI Analysis Completed, Appointment Booked, Appointment Accepted, Appointment Rejected, Doctor Added Notes, New Report Available
    val timestamp: Timestamp = Timestamp.now(),
    val isRead: Boolean = false
)

data class ChatMessageModel(
    val messageId: String = UUID.randomUUID().toString(),
    val chatId: String = "",
    val senderId: String = "",
    val senderName: String = "",
    val senderRole: String = "Patient", // Patient or Doctor
    val receiverId: String = "",
    val messageText: String = "",
    val messageType: String = "TEXT", // TEXT, IMAGE, PDF
    val mediaUrl: String = "",
    val mediaName: String = "",
    val timestamp: Timestamp = Timestamp.now(),
    val isRead: Boolean = false
)

data class ChatTypingStatus(
    val userId: String = "",
    val isTyping: Boolean = false,
    val timestamp: Timestamp = Timestamp.now()
)