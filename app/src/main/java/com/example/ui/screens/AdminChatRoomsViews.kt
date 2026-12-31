package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.ChatRoom
import com.example.data.model.ChatRoomMessage
import com.example.data.model.ChatRoomStatus
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.InterestPill
import com.example.ui.components.ProfilePhotoAvatar
import com.example.ui.theme.AlertCrimson
import com.example.ui.theme.AlertCrimsonContainer
import com.example.ui.theme.CoralSpark
import com.example.ui.theme.SafeEmerald
import com.example.ui.theme.SafeEmeraldContainer
import com.example.ui.viewmodel.UiState
import com.google.firebase.Timestamp
import java.text.SimpleDateFormat
import java.util.Locale

private enum class AdminChatRoomFilter(val label: String, val tag: String) {
    ALL("All", "admin_rooms_filter_all"),
    OPEN("Open", "admin_rooms_filter_open"),
    CLOSED("Closed", "admin_rooms_filter_closed"),
}

@Composable
fun AdminChatRoomsTab(
    chatRoomsState: UiState<List<ChatRoom>>,
    onInspectRoom: (ChatRoom) -> Unit,
    onCreateRoom: (title: String, topic: String, description: String) -> Unit,
    onCloseRoom: (String) -> Unit,
    onReopenRoom: (String) -> Unit,
) {
    var filter by remember { mutableStateOf(AdminChatRoomFilter.ALL) }
    var showCreateDialog by remember { mutableStateOf(false) }

    if (showCreateDialog) {
        CreateChatRoomDialog(
            onCreate = { title, topic, description ->
                onCreateRoom(title, topic, description)
                showCreateDialog = false
            },
            onDismiss = { showCreateDialog = false },
        )
    }

    when (chatRoomsState) {
        UiState.Loading -> {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = CoralSpark)
            }
        }
        is UiState.Error -> {
            Box(modifier = Modifier.padding(20.dp)) {
                EmptyStateCard(
                    icon = Icons.Default.Public,
                    title = "Could not load chat rooms",
                    subtitle = chatRoomsState.message,
                )
            }
        }
        is UiState.Success -> {
            val allRooms = chatRoomsState.data
            val filteredRooms = remember(allRooms, filter) {
                when (filter) {
                    AdminChatRoomFilter.ALL -> allRooms
                    AdminChatRoomFilter.OPEN -> allRooms.filter { it.roomStatus == ChatRoomStatus.OPEN }
                    AdminChatRoomFilter.CLOSED -> allRooms.filter { it.roomStatus == ChatRoomStatus.CLOSED }
                }
            }
            val openCount = allRooms.count { it.roomStatus == ChatRoomStatus.OPEN }
            val closedCount = allRooms.count { it.roomStatus == ChatRoomStatus.CLOSED }

            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        AdminChatRoomFilter.entries.forEach { option ->
                            val count = when (option) {
                                AdminChatRoomFilter.ALL -> allRooms.size
                                AdminChatRoomFilter.OPEN -> openCount
                                AdminChatRoomFilter.CLOSED -> closedCount
                            }
                            FilterChip(
                                selected = filter == option,
                                onClick = { filter = option },
                                label = { Text("${option.label} ($count)") },
                                modifier = Modifier.testTag(option.tag),
                            )
                        }
                    }
                    Button(
                        onClick = { showCreateDialog = true },
                        colors = ButtonDefaults.buttonColors(containerColor = CoralSpark),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                        modifier = Modifier.testTag("admin_new_chat_room_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("New Room")
                    }
                }

                if (filteredRooms.isEmpty()) {
                    Box(modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)) {
                        EmptyStateCard(
                            icon = Icons.Default.Forum,
                            title = if (filter == AdminChatRoomFilter.CLOSED) {
                                "No closed chat rooms"
                            } else {
                                "No live chat rooms found"
                            },
                            subtitle = "Create a new global room or switch filters to inspect member conversations.",
                        )
                    }
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.testTag("admin_chat_rooms_list"),
                    ) {
                        items(filteredRooms, key = { it.id }) { room ->
                            AdminChatRoomCard(
                                room = room,
                                onInspect = { onInspectRoom(room) },
                                onToggleStatus = {
                                    if (room.roomStatus == ChatRoomStatus.OPEN) {
                                        onCloseRoom(room.id)
                                    } else {
                                        onReopenRoom(room.id)
                                    }
                                },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminChatRoomCard(
    room: ChatRoom,
    onInspect: () -> Unit,
    onToggleStatus: () -> Unit,
) {
    val isOpen = room.roomStatus == ChatRoomStatus.OPEN

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("admin_chat_room_card_${room.id}"),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = if (isOpen) SafeEmeraldContainer else AlertCrimsonContainer,
                    ) {
                        Text(
                            text = if (isOpen) "OPEN" else "CLOSED",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (isOpen) SafeEmerald else AlertCrimson,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }
                    InterestPill(label = room.topic.ifBlank { "Worldwide" })
                }
                Text(
                    text = "${room.messageCount} ${if (room.messageCount == 1L) "msg" else "msgs"}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = room.title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (room.creatorName.isNotBlank()) {
                Text(
                    text = "Created by ${room.creatorName}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (room.lastMessage.isNotBlank()) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = room.lastMessage,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Button(
                    onClick = onInspect,
                    colors = ButtonDefaults.buttonColors(containerColor = CoralSpark),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("admin_inspect_room_${room.id}"),
                ) {
                    Icon(
                        imageVector = Icons.Default.Forum,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Inspect Chats")
                }
                OutlinedButton(
                    onClick = onToggleStatus,
                    modifier = Modifier.testTag("admin_toggle_room_${room.id}"),
                ) {
                    Icon(
                        imageVector = if (isOpen) Icons.Default.Lock else Icons.Default.LockOpen,
                        contentDescription = null,
                        tint = if (isOpen) AlertCrimson else SafeEmerald,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (isOpen) "Close" else "Reopen",
                        color = if (isOpen) AlertCrimson else SafeEmerald,
                    )
                }
            }
        }
    }
}

@Composable
fun AdminChatRoomDetailView(
    room: ChatRoom,
    messagesState: UiState<List<ChatRoomMessage>>,
    onBack: () -> Unit,
    onCloseRoom: () -> Unit,
    onReopenRoom: () -> Unit,
    onDeleteMessage: (String) -> Unit,
    onSuspendUser: (userId: String, userName: String) -> Unit,
    onSendAdminMessage: (String) -> Unit,
) {
    BackHandler(onBack = onBack)

    var replyText by remember(room.id) { mutableStateOf("") }
    val isOpen = room.roomStatus == ChatRoomStatus.OPEN

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.testTag("admin_room_back_button"),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back to chat rooms",
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = room.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "${room.topic.ifBlank { "Worldwide" }} • ${if (isOpen) "OPEN" else "CLOSED"}",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isOpen) SafeEmerald else AlertCrimson,
                )
            }
            OutlinedButton(
                onClick = { if (isOpen) onCloseRoom() else onReopenRoom() },
                modifier = Modifier
                    .padding(end = 8.dp)
                    .testTag("admin_room_toggle_status_button"),
            ) {
                Text(
                    text = if (isOpen) "Close Room" else "Reopen",
                    color = if (isOpen) AlertCrimson else SafeEmerald,
                )
            }
        }

        Surface(
            color = SafeEmeraldContainer.copy(alpha = 0.7f),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = Icons.Default.Shield,
                    contentDescription = null,
                    tint = SafeEmerald,
                    modifier = Modifier.size(16.dp),
                )
                Text(
                    text = "Admin transcript view • PG-13 safety bot active on member chats",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
        }

        HorizontalDivider(modifier = Modifier.padding(top = 8.dp))

        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            when (messagesState) {
                UiState.Loading -> {
                    CircularProgressIndicator(
                        color = CoralSpark,
                        modifier = Modifier.align(Alignment.Center),
                    )
                }
                is UiState.Error -> {
                    Box(modifier = Modifier.padding(20.dp)) {
                        EmptyStateCard(
                            icon = Icons.Default.Forum,
                            title = "Could not load room messages",
                            subtitle = messagesState.message,
                        )
                    }
                }
                is UiState.Success -> {
                    val messages = messagesState.data
                    if (messages.isEmpty()) {
                        Box(modifier = Modifier.padding(20.dp)) {
                            EmptyStateCard(
                                icon = Icons.Default.Forum,
                                title = "No messages yet",
                                subtitle = "Messages posted inside this live chat room will appear here in real time.",
                            )
                        }
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier
                                .fillMaxSize()
                                .testTag("admin_room_messages_list"),
                        ) {
                            items(messages, key = { it.id }) { msg ->
                                AdminRoomMessageCard(
                                    message = msg,
                                    onDelete = { onDeleteMessage(msg.id) },
                                    onSuspendSender = {
                                        onSuspendUser(msg.senderId, msg.senderName.ifBlank { "Member" })
                                    },
                                )
                            }
                        }
                    }
                }
            }
        }

        HorizontalDivider()

        if (isOpen) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(
                    value = replyText,
                    onValueChange = { replyText = it.take(500) },
                    placeholder = { Text("Post an Admin message or notice...") },
                    singleLine = true,
                    shape = RoundedCornerShape(24.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("admin_room_reply_input"),
                )
                IconButton(
                    onClick = {
                        val text = replyText.trim()
                        if (text.isNotEmpty()) {
                            onSendAdminMessage(text)
                            replyText = ""
                        }
                    },
                    enabled = replyText.isNotBlank(),
                    colors = IconButtonDefaults.filledIconButtonColors(
                        containerColor = CoralSpark,
                        contentColor = Color.White,
                    ),
                    modifier = Modifier.testTag("admin_room_reply_send_button"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Send,
                        contentDescription = "Send Admin message",
                    )
                }
            }
        } else {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "This room is closed. Reopen it to allow new messages.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun AdminRoomMessageCard(
    message: ChatRoomMessage,
    onDelete: () -> Unit,
    onSuspendSender: () -> Unit,
) {
    val containerColor = when {
        message.flagged -> AlertCrimsonContainer.copy(alpha = 0.7f)
        message.botMessage -> SafeEmeraldContainer.copy(alpha = 0.6f)
        else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = containerColor,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("admin_room_message_${message.id}"),
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ProfilePhotoAvatar(
                    photoData = message.senderPhoto,
                    contentDescription = message.senderName,
                    size = 32.dp,
                    cornerRadius = 16.dp,
                )
                Spacer(modifier = Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = message.senderName.ifBlank { "Member" },
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (message.senderCity.isNotBlank()) {
                            Text(
                                text = "• ${message.senderCity}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                            )
                        }
                    }
                    Text(
                        text = buildString {
                            if (message.botMessage) append("Safety Bot • ")
                            if (message.flagged) append("FLAGGED • ")
                            append(formatRoomMsgTimestamp(message.createdAt))
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = if (message.flagged) AlertCrimson else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.testTag("admin_delete_room_msg_${message.id}"),
                ) {
                    Icon(
                        imageVector = Icons.Default.DeleteOutline,
                        contentDescription = "Delete message",
                        tint = AlertCrimson,
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = message.text,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )

            if (!message.botMessage && message.senderId.isNotBlank()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                ) {
                    TextButton(
                        onClick = onSuspendSender,
                        modifier = Modifier.testTag("admin_suspend_room_sender_${message.id}"),
                    ) {
                        Text("Suspend User", color = AlertCrimson)
                    }
                }
            }
        }
    }
}

private fun formatRoomMsgTimestamp(timestamp: Timestamp?): String {
    if (timestamp == null) return "Just now"
    return SimpleDateFormat("MMM d, h:mm a", Locale.getDefault()).format(timestamp.toDate())
}
