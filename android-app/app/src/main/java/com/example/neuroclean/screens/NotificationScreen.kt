package com.example.neuroclean.screens

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Notes
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.rememberAsyncImagePainter
import com.example.neuroclean.model.ChatMessageModel
import com.example.neuroclean.ui.theme.LocalAppColors
import com.example.neuroclean.model.NotificationModel
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotificationScreen(
    onBack: () -> Unit
) {
    val appColors = LocalAppColors.current
    val strings = com.example.neuroclean.i18n.LocalAppStrings.current
    val context = LocalContext.current
    val firestore = FirebaseFirestore.getInstance()
    val auth = FirebaseAuth.getInstance()
    val currentUser = auth.currentUser
    val userId = currentUser?.uid ?: "user_demo"
    val userName = currentUser?.displayName ?: currentUser?.email?.substringBefore("@") ?: "Patient"

    // Detect user role (Patient or Doctor)
    val userRole = if (currentUser?.email?.contains("doctor", ignoreCase = true) == true || userName.contains("Dr.", ignoreCase = true)) "Doctor" else "Patient"

    var selectedTab by remember { mutableIntStateOf(0) } // 0: Notifications, 1: Secure Chat, 2: Emergency

    // Real-Time Notifications State
    var notifications by remember { mutableStateOf<List<NotificationModel>>(emptyList()) }
    var isLoadingNotifications by remember { mutableStateOf(true) }

    // Real-Time Firestore Snapshot Listener + Local persistent fallback
    DisposableEffect(userId) {
        val localNotifs = com.example.neuroclean.repository.LocalScanStore.getNotificationsForUser(context, userId)
        notifications = localNotifs
        if (currentUser == null) {
            isLoadingNotifications = false
            return@DisposableEffect onDispose {}
        }
        val listener = firestore.collection("notifications")
            .whereEqualTo("userId", userId)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    notifications = com.example.neuroclean.repository.LocalScanStore.getNotificationsForUser(context, userId)
                    isLoadingNotifications = false
                    return@addSnapshotListener
                }
                if (snapshot != null) {
                    val list = snapshot.documents.mapNotNull { doc ->
                        try {
                            val data = doc.data ?: return@mapNotNull null
                            val ts = doc.getTimestamp("timestamp") ?: Timestamp.now()
                            NotificationModel(
                                id = doc.id,
                                userId = data["userId"] as? String ?: "",
                                senderId = data["senderId"] as? String ?: "",
                                title = data["title"] as? String ?: "Notification",
                                message = data["message"] as? String ?: "",
                                type = data["type"] as? String ?: "MRI Upload Successful",
                                timestamp = ts,
                                isRead = data["isRead"] as? Boolean ?: false
                            )
                        } catch (e: Exception) {
                            null
                        }
                    }
                    val mergedById = LinkedHashMap<String, NotificationModel>()
                    com.example.neuroclean.repository.LocalScanStore.getNotificationsForUser(context, userId).forEach { mergedById[it.id] = it }
                    list.forEach { mergedById[it.id] = it }
                    notifications = mergedById.values.sortedByDescending { it.timestamp.seconds }
                    isLoadingNotifications = false
                }
            }

        onDispose { listener.remove() }
    }

    val unreadCount = remember(notifications) { notifications.count { !it.isRead } }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(appColors.background)
            .padding(horizontal = 18.dp, vertical = 14.dp)
    ) {
        Spacer(Modifier.height(8.dp))

        // Navigation Bar Header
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

        Spacer(Modifier.height(10.dp))

        // Screen Title with Unread Notification Badge Counter (Requirement Part 1: #4)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = strings.notificationsTitle,
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Bold,
                    color = appColors.textPrimary
                )
                if (unreadCount > 0) {
                    Spacer(Modifier.width(10.dp))
                    Surface(
                        color = Color(0xFFDC2626),
                        shape = CircleShape
                    ) {
                        Text(
                            text = "$unreadCount NEW",
                            color = Color.White,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
            }

            Icon(
                imageVector = Icons.Default.MedicalServices,
                contentDescription = null,
                tint = Color(0xFF2563EB),
                modifier = Modifier.size(28.dp)
            )
        }

        Spacer(Modifier.height(14.dp))

        // Navigation Tabs (Notifications, Secure Chat, Emergency)
        PrimaryTabRow(
            selectedTabIndex = selectedTab,
            containerColor = appColors.cardBackground,
            contentColor = appColors.primary
        ) {
            Tab(
                selected = selectedTab == 0,
                onClick = { selectedTab = 0 },
                text = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Notifications", fontWeight = FontWeight.Bold)
                        if (unreadCount > 0) {
                            Spacer(Modifier.width(4.dp))
                            Text("($unreadCount)", fontSize = 11.sp, color = Color(0xFFDC2626), fontWeight = FontWeight.Bold)
                        }
                    }
                }
            )

            Tab(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                text = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Chat, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Secure Chat", fontWeight = FontWeight.Bold)
                    }
                }
            )

            Tab(
                selected = selectedTab == 2,
                onClick = { selectedTab = 2 },
                text = { Text("Emergency", fontWeight = FontWeight.Bold, color = Color(0xFFDC2626)) }
            )
        }

        Spacer(Modifier.height(14.dp))

        when (selectedTab) {
            0 -> NotificationCenterTab(
                notifications = notifications,
                isLoading = isLoadingNotifications,
                onMarkAllRead = {
                    notifications.filter { !it.isRead }.forEach { notif ->
                        com.example.neuroclean.repository.LocalScanStore.markNotificationRead(context, userId, notif.id)
                        firestore.collection("notifications").document(notif.id).update("isRead", true)
                    }
                    notifications = notifications.map { it.copy(isRead = true) }
                    Toast.makeText(context, "All notifications marked as read.", Toast.LENGTH_SHORT).show()
                },
                onItemClick = { notif ->
                    if (!notif.isRead) {
                        com.example.neuroclean.repository.LocalScanStore.markNotificationRead(context, userId, notif.id)
                        firestore.collection("notifications").document(notif.id).update("isRead", true)
                        notifications = notifications.map { if (it.id == notif.id) it.copy(isRead = true) else it }
                    }
                },
                onDeleteNotification = { notif ->
                    firestore.collection("notifications").document(notif.id).delete()
                    Toast.makeText(context, "Notification deleted.", Toast.LENGTH_SHORT).show()
                }
            )

            1 -> SecureChatTab(
                userId = userId,
                userName = userName,
                userRole = userRole
            )

            2 -> EmergencyTab(
                onEmergencyCall = { phoneNumber ->
                    val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$phoneNumber"))
                    context.startActivity(intent)
                }
            )
        }
    }
}

/**
 * PART 1 - Notification Center Tab
 * Features: 7 Notification types, Unread Badge, Mark as Read, Swipe/Dismiss to delete, sorted by latest first.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotificationCenterTab(
    notifications: List<NotificationModel>,
    isLoading: Boolean,
    onMarkAllRead: () -> Unit,
    onItemClick: (NotificationModel) -> Unit,
    onDeleteNotification: (NotificationModel) -> Unit
) {
    val unreadCount = notifications.count { !it.isRead }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Recent Notifications (${notifications.size})",
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF475569)
            )

            if (unreadCount > 0) {
                TextButton(onClick = onMarkAllRead) {
                    Text("Mark all as read", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color(0xFF2563EB))
                }
            }
        }

        Spacer(Modifier.height(8.dp))

        if (isLoading) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = Color(0xFF2563EB))
            }
        } else if (notifications.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Default.NotificationsNone, contentDescription = null, tint = Color(0xFF94A3B8), modifier = Modifier.size(54.dp))
                    Spacer(Modifier.height(10.dp))
                    Text("No notifications available.", color = Color(0xFF64748B), fontSize = 15.sp, fontWeight = FontWeight.Medium)
                }
            }
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 24.dp)
            ) {
                items(notifications, key = { it.id }) { notif ->
                    val dismissState = rememberSwipeToDismissBoxState(
                        confirmValueChange = { value ->
                            if (value == SwipeToDismissBoxValue.EndToStart || value == SwipeToDismissBoxValue.StartToEnd) {
                                onDeleteNotification(notif)
                                true
                            } else false
                        }
                    )

                    SwipeToDismissBox(
                        state = dismissState,
                        backgroundContent = {
                            val color = Color(0xFFDC2626)
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(color)
                                    .padding(horizontal = 20.dp),
                                contentAlignment = Alignment.CenterEnd
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text("Delete", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                    Spacer(Modifier.width(6.dp))
                                    Icon(Icons.Default.Delete, contentDescription = "Delete", tint = Color.White)
                                }
                            }
                        },
                        content = {
                            NotificationItemCard(
                                notif = notif,
                                onClick = { onItemClick(notif) },
                                onDelete = { onDeleteNotification(notif) }
                            )
                        }
                    )
                }
            }
        }
    }
}

/**
 * Custom Notification Card supporting all 7 required Notification Types
 */
@Composable
fun NotificationItemCard(
    notif: NotificationModel,
    onClick: () -> Unit,
    onDelete: () -> Unit
) {
    val (typeColor, icon) = when (notif.type) {
        "MRI Upload Successful" -> Pair(Color(0xFF2563EB), Icons.Default.CloudDone)
        "AI Analysis Completed" -> Pair(Color(0xFF16A34A), Icons.Default.AutoAwesome)
        "Appointment Booked" -> Pair(Color(0xFFEA580C), Icons.Default.Event)
        "Appointment Accepted" -> Pair(Color(0xFF16A34A), Icons.Default.CheckCircle)
        "Appointment Rejected" -> Pair(Color(0xFFDC2626), Icons.Default.Cancel)
        "Doctor Added Notes" -> Pair(Color(0xFF7C3AED), Icons.AutoMirrored.Filled.Notes)
        "New Report Available" -> Pair(Color(0xFF0D9488), Icons.Default.Description)
        else -> Pair(Color(0xFF2563EB), Icons.Default.Notifications)
    }

    val timeFormatted = remember(notif.timestamp) {
        val sdf = SimpleDateFormat("MMM dd, hh:mm a", Locale.getDefault())
        sdf.format(Date(notif.timestamp.seconds * 1000))
    }

    val appColors = LocalAppColors.current
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() },
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = if (notif.isRead) appColors.cardBackground else appColors.primaryLight),
        border = BorderStroke(1.dp, if (notif.isRead) appColors.cardBorder else appColors.primary.copy(alpha = 0.5f)),
        elevation = CardDefaults.cardElevation(if (notif.isRead) 1.dp else 3.dp)
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(typeColor.copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = typeColor, modifier = Modifier.size(22.dp))
            }

            Spacer(Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = notif.title,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = appColors.textPrimary
                        )
                        if (!notif.isRead) {
                            Spacer(Modifier.width(6.dp))
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFF2563EB))
                            )
                        }
                    }
                    Text(
                        text = timeFormatted,
                        fontSize = 10.sp,
                        color = Color(0xFF94A3B8)
                    )
                }

                Spacer(Modifier.height(4.dp))

                Text(
                    text = notif.message,
                    fontSize = 12.sp,
                    color = appColors.textSecondary,
                    maxLines = 2
                )
            }

            IconButton(onClick = onDelete) {
                Icon(Icons.Default.DeleteOutline, contentDescription = "Delete", tint = Color(0xFF94A3B8), modifier = Modifier.size(18.dp))
            }
        }
    }
}

/**
 * PART 2 - Secure Patient-Doctor One-to-One Chat Component
 * Real-time Firestore sync, Text, Image, PDF sharing, Typing indicators, Read receipts.
 */
@Composable
fun SecureChatTab(
    userId: String,
    userName: String,
    userRole: String
) {
    val context = LocalContext.current
    val firestore = FirebaseFirestore.getInstance()
    val coroutineScope = rememberCoroutineScope()

    // Determine partner details
    val partnerRole = if (userRole == "Doctor") "Patient" else "Doctor"
    val partnerId = if (userRole == "Doctor") "patient_demo" else "doc_jenkins"
    val partnerName = if (userRole == "Doctor") "John Smith (Patient)" else "Dr. Sarah Jenkins"
    val chatId = if (userRole == "Doctor") "patient_demo_doc_jenkins" else "${userId}_doc_jenkins"

    var messageText by remember { mutableStateOf("") }
    var messages by remember { mutableStateOf<List<ChatMessageModel>>(emptyList()) }
    var isPartnerTyping by remember { mutableStateOf(false) }
    var showAttachmentOptions by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()

    // Image Picker Launcher (Requirement Part 2: #3 - Image Sharing)
    val imageLauncher = rememberLauncherForActivityResult(contract = ActivityResultContracts.GetContent()) { uri: Uri? ->
        if (uri != null) {
            val msgId = java.util.UUID.randomUUID().toString()
            val chatMsg = ChatMessageModel(
                messageId = msgId,
                chatId = chatId,
                senderId = userId,
                senderName = userName,
                senderRole = userRole,
                receiverId = partnerId,
                messageText = "📷 Shared MRI Image Attachment",
                messageType = "IMAGE",
                mediaUrl = uri.toString(),
                mediaName = "mri_scan_${System.currentTimeMillis()}.jpg",
                timestamp = Timestamp.now(),
                isRead = false
            )
            firestore.collection("chats").document(chatId).collection("messages").document(msgId).set(chatMsg)
            Toast.makeText(context, "Image shared in chat!", Toast.LENGTH_SHORT).show()
        }
    }

    // PDF Document Picker Launcher (Requirement Part 2: #3 - PDF Report Sharing)
    val pdfLauncher = rememberLauncherForActivityResult(contract = ActivityResultContracts.GetContent()) { uri: Uri? ->
        if (uri != null) {
            val msgId = java.util.UUID.randomUUID().toString()
            val chatMsg = ChatMessageModel(
                messageId = msgId,
                chatId = chatId,
                senderId = userId,
                senderName = userName,
                senderRole = userRole,
                receiverId = partnerId,
                messageText = "📄 Shared Medical Analysis PDF Report",
                messageType = "PDF",
                mediaUrl = uri.toString(),
                mediaName = "NeuroClean_Medical_Report.pdf",
                timestamp = Timestamp.now(),
                isRead = false
            )
            firestore.collection("chats").document(chatId).collection("messages").document(msgId).set(chatMsg)
            Toast.makeText(context, "PDF Report shared in chat!", Toast.LENGTH_SHORT).show()
        }
    }

    // Real-Time Chat Message Listener (Requirement Part 2: #5, #6)
    DisposableEffect(chatId) {
        val listener = firestore.collection("chats").document(chatId).collection("messages")
            .orderBy("timestamp", Query.Direction.ASCENDING)
            .addSnapshotListener { snapshot, error ->
                if (error != null) return@addSnapshotListener
                if (snapshot != null) {
                    val list = snapshot.documents.mapNotNull { doc ->
                        try {
                            val d = doc.data ?: return@mapNotNull null
                            val ts = doc.getTimestamp("timestamp") ?: Timestamp.now()
                            ChatMessageModel(
                                messageId = doc.id,
                                chatId = d["chatId"] as? String ?: chatId,
                                senderId = d["senderId"] as? String ?: "",
                                senderName = d["senderName"] as? String ?: "",
                                senderRole = d["senderRole"] as? String ?: "Patient",
                                receiverId = d["receiverId"] as? String ?: "",
                                messageText = d["messageText"] as? String ?: "",
                                messageType = d["messageType"] as? String ?: "TEXT",
                                mediaUrl = d["mediaUrl"] as? String ?: "",
                                mediaName = d["mediaName"] as? String ?: "",
                                timestamp = ts,
                                isRead = d["isRead"] as? Boolean ?: false
                            )
                        } catch (e: Exception) {
                            null
                        }
                    }
                    messages = list

                    // Update Read Receipts for unread partner messages (Requirement Part 2: #4)
                    snapshot.documents.forEach { doc ->
                        if (doc.getString("receiverId") == userId && doc.getBoolean("isRead") == false) {
                            firestore.collection("chats").document(chatId).collection("messages").document(doc.id).update("isRead", true)
                        }
                    }

                    coroutineScope.launch {
                        if (list.isNotEmpty()) {
                            listState.animateScrollToItem(list.size - 1)
                        }
                    }
                }
            }

        onDispose { listener.remove() }
    }

    // Real-Time Typing Indicator Listener (Requirement Part 2: #4)
    DisposableEffect(chatId, partnerId) {
        val listener = firestore.collection("chats").document(chatId).collection("typing").document(partnerId)
            .addSnapshotListener { snapshot, _ ->
                if (snapshot != null && snapshot.exists()) {
                    isPartnerTyping = snapshot.getBoolean("isTyping") ?: false
                } else {
                    isPartnerTyping = false
                }
            }

        onDispose { listener.remove() }
    }

    // Handle typing state update when user types in text input
    fun updateTypingStatus(typing: Boolean) {
        firestore.collection("chats").document(chatId).collection("typing").document(userId)
            .set(mapOf("isTyping" to typing, "timestamp" to Timestamp.now()))
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFFAFAFC))
    ) {
        // Chat Header
        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = Color.White,
            border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
            shadowElevation = 2.dp
        ) {
            Row(
                modifier = Modifier.padding(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(Color(0xFFDBEAFE)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (userRole == "Doctor") Icons.Default.Person else Icons.Default.MedicalServices,
                        contentDescription = null,
                        tint = Color(0xFF2563EB),
                        modifier = Modifier.size(24.dp)
                    )
                }
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = partnerName,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF0F172A)
                    )
                    AnimatedVisibility(visible = isPartnerTyping) {
                        Text(
                            text = "$partnerName is typing...",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF16A34A)
                        )
                    }
                    if (!isPartnerTyping) {
                        Text(
                            text = "256-Bit Encrypted Secure Channel",
                            fontSize = 11.sp,
                            color = Color(0xFF64748B)
                        )
                    }
                }
                Surface(
                    color = Color(0xFFDCFCE7),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = "ONLINE",
                        color = Color(0xFF16A34A),
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }
        }

        // Messages History List
        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(messages, key = { it.messageId }) { msg ->
                val isMe = msg.senderId == userId
                ChatMessageBubble(msg = msg, isMe = isMe)
            }
        }

        // Attachment selection bar / options sheet
        AnimatedVisibility(visible = showAttachmentOptions) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = Color.White,
                border = BorderStroke(1.dp, Color(0xFFE2E8F0))
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceAround
                ) {
                    OutlinedButton(
                        onClick = {
                            showAttachmentOptions = false
                            imageLauncher.launch("image/*")
                        },
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Default.Image, contentDescription = null, tint = Color(0xFF2563EB))
                        Spacer(Modifier.width(6.dp))
                        Text("Share MRI Image")
                    }

                    OutlinedButton(
                        onClick = {
                            showAttachmentOptions = false
                            pdfLauncher.launch("application/pdf")
                        },
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Default.PictureAsPdf, contentDescription = null, tint = Color(0xFFDC2626))
                        Spacer(Modifier.width(6.dp))
                        Text("Share PDF Report")
                    }
                }
            }
        }

        // Text Message Input Bar
        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = Color.White,
            border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
            shadowElevation = 4.dp
        ) {
            Row(
                modifier = Modifier.padding(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = { showAttachmentOptions = !showAttachmentOptions }) {
                    Icon(
                        imageVector = Icons.Default.AttachFile,
                        contentDescription = "Attach Media",
                        tint = Color(0xFF2563EB)
                    )
                }

                OutlinedTextField(
                    value = messageText,
                    onValueChange = { input ->
                        messageText = input
                        updateTypingStatus(input.isNotBlank())
                    },
                    placeholder = { Text("Type secure message...", fontSize = 13.sp) },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(20.dp),
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = Color(0xFFF8FAFC),
                        unfocusedContainerColor = Color(0xFFF8FAFC)
                    )
                )

                Spacer(Modifier.width(8.dp))

                FloatingActionButton(
                    onClick = {
                        if (messageText.isNotBlank()) {
                            val text = messageText.trim()
                            messageText = ""
                            updateTypingStatus(false)

                            val msgId = java.util.UUID.randomUUID().toString()
                            val chatMsg = ChatMessageModel(
                                messageId = msgId,
                                chatId = chatId,
                                senderId = userId,
                                senderName = userName,
                                senderRole = userRole,
                                receiverId = partnerId,
                                messageText = text,
                                messageType = "TEXT",
                                timestamp = Timestamp.now(),
                                isRead = false
                            )
                            firestore.collection("chats").document(chatId).collection("messages").document(msgId).set(chatMsg)
                        }
                    },
                    containerColor = Color(0xFF2563EB),
                    contentColor = Color.White,
                    modifier = Modifier.size(46.dp),
                    shape = CircleShape
                ) {
                    Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send", modifier = Modifier.size(18.dp))
                }
            }
        }
    }
}

/**
 * Message Bubble Composable supporting Text, Image sharing, PDF sharing, and Read Receipts.
 */
@Composable
fun ChatMessageBubble(
    msg: ChatMessageModel,
    isMe: Boolean
) {
    val context = LocalContext.current
    val timeFormatted = remember(msg.timestamp) {
        val sdf = SimpleDateFormat("hh:mm a", Locale.getDefault())
        sdf.format(Date(msg.timestamp.seconds * 1000))
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = if (isMe) Alignment.End else Alignment.Start
    ) {
        Surface(
            shape = RoundedCornerShape(
                topStart = 16.dp,
                topEnd = 16.dp,
                bottomStart = if (isMe) 16.dp else 4.dp,
                bottomEnd = if (isMe) 4.dp else 16.dp
            ),
            color = if (isMe) Color(0xFF2563EB) else Color(0xFFF1F5F9),
            contentColor = if (isMe) Color.White else Color(0xFF0F172A),
            shadowElevation = 1.dp
        ) {
            Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                when (msg.messageType) {
                    "IMAGE" -> {
                        Column {
                            Text(
                                text = msg.messageText,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Spacer(Modifier.height(6.dp))
                            if (msg.mediaUrl.isNotBlank()) {
                                Image(
                                    painter = rememberAsyncImagePainter(msg.mediaUrl),
                                    contentDescription = "MRI Image Scan",
                                    modifier = Modifier
                                        .size(180.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(Color.Black),
                                    contentScale = ContentScale.Crop
                                )
                            }
                        }
                    }

                    "PDF" -> {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.clickable {
                                Toast.makeText(context, "Opening PDF Report: ${msg.mediaName}", Toast.LENGTH_SHORT).show()
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Default.PictureAsPdf,
                                contentDescription = null,
                                tint = if (isMe) Color.White else Color(0xFFDC2626),
                                modifier = Modifier.size(28.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Column {
                                Text(
                                    text = msg.mediaName.ifBlank { "Medical_Report.pdf" },
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Tap to View PDF Report",
                                    fontSize = 10.sp,
                                    color = if (isMe) Color(0xFFDBEAFE) else Color(0xFF64748B)
                                )
                            }
                        }
                    }

                    else -> {
                        Text(
                            text = msg.messageText,
                            fontSize = 14.sp
                        )
                    }
                }

                Spacer(Modifier.height(4.dp))

                // Timestamp & Read Receipts (Requirement Part 2: #4)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.align(Alignment.End)
                ) {
                    Text(
                        text = timeFormatted,
                        fontSize = 9.sp,
                        color = if (isMe) Color(0xFFDBEAFE) else Color(0xFF94A3B8)
                    )
                    if (isMe) {
                        Spacer(Modifier.width(4.dp))
                        Icon(
                            imageVector = if (msg.isRead) Icons.Default.DoneAll else Icons.Default.Done,
                            contentDescription = if (msg.isRead) "Read" else "Sent",
                            tint = if (msg.isRead) Color(0xFF93C5FD) else Color(0xFFBFDBFE),
                            modifier = Modifier.size(12.dp)
                        )
                    }
                }
            }
        }
    }
}

/**
 * Emergency Section Component
 */
@Composable
fun EmergencyTab(
    onEmergencyCall: (String) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.height(10.dp))

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            color = Color(0xFFFEF2F2),
            border = BorderStroke(1.5.dp, Color(0xFFFCA5A5))
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(Icons.Default.Emergency, contentDescription = null, tint = Color(0xFFDC2626), modifier = Modifier.size(36.dp))
                Spacer(Modifier.height(8.dp))
                Text("Emergency Neuro Response", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Color(0xFF991B1B))
                Spacer(Modifier.height(4.dp))
                Text(
                    "Direct 24/7 access to neurological emergency services, ambulance dispatch, and hospital hotlines.",
                    fontSize = 12.sp,
                    color = Color(0xFFB91C1C),
                    textAlign = TextAlign.Center
                )
            }
        }

        Spacer(Modifier.height(20.dp))

        EmergencyContactCard(
            title = "Hospital Emergency Hotline",
            subtitle = "St. Jude Neurological Hospital",
            phone = "+1-800-555-4677",
            icon = Icons.Default.LocalHospital,
            onCall = { onEmergencyCall("+18005554677") }
        )

        Spacer(Modifier.height(12.dp))

        EmergencyContactCard(
            title = "Ambulance Dispatch",
            subtitle = "24/7 Critical Neuro Transport",
            phone = "911",
            icon = Icons.Default.MedicalServices,
            onCall = { onEmergencyCall("911") }
        )

        Spacer(Modifier.height(12.dp))

        EmergencyContactCard(
            title = "On-Call Neuro Specialist",
            subtitle = "Dr. Sarah Jenkins (Direct Line)",
            phone = "+1-800-555-3627",
            icon = Icons.Default.Call,
            onCall = { onEmergencyCall("+18005553627") }
        )

        Spacer(Modifier.height(24.dp))
    }
}

@Composable
fun EmergencyContactCard(
    title: String,
    subtitle: String,
    phone: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onCall: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = Color(0xFFF8FAFC),
        border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
        shadowElevation = 2.dp
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .background(Color(0xFFFEE2E2), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(icon, contentDescription = null, tint = Color(0xFFDC2626), modifier = Modifier.size(22.dp))
                }

                Spacer(Modifier.width(12.dp))

                Column {
                    Text(title, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Color(0xFF0F172A))
                    Text(subtitle, fontSize = 12.sp, color = Color(0xFF64748B))
                    Text(phone, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color(0xFFDC2626))
                }
            }

            Button(
                onClick = onCall,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFDC2626))
            ) {
                Icon(Icons.Default.Phone, contentDescription = "Call", modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("CALL", fontWeight = FontWeight.Bold, fontSize = 12.sp)
            }
        }
    }
}