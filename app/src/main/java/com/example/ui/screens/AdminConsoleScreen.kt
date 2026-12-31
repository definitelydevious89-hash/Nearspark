package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Circle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.StopCircle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.AccountStatus
import com.example.data.model.ChatMessage
import com.example.data.model.ChatRoom
import com.example.data.model.ChatRoomMessage
import com.example.data.model.LiveComment
import com.example.data.model.LiveStream
import com.example.data.model.ModerationAlert
import com.example.data.model.SupportMessage
import com.example.data.model.SupportThread
import com.example.data.model.SupportThreadStatus
import com.example.data.model.UserMatch
import com.example.data.model.UserProfile
import com.example.ui.components.AccountStatusBadge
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
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Locale

@Composable
fun AdminConsoleScreen(
    allUsersState: UiState<List<UserProfile>>,
    alertsState: UiState<List<ModerationAlert>>,
    allStreamsState: UiState<List<LiveStream>>,
    allMatchesState: UiState<List<UserMatch>>,
    supportThreadsState: UiState<List<SupportThread>>,
    selectedStream: LiveStream?,
    selectedStreamCommentsState: UiState<List<LiveComment>>,
    selectedMatch: UserMatch?,
    selectedMatchMessagesState: UiState<List<ChatMessage>>,
    selectedSupportThread: SupportThread?,
    selectedSupportMessagesState: UiState<List<SupportMessage>>,
    onSelectStream: (LiveStream?) -> Unit,
    onSelectMatch: (UserMatch?) -> Unit,
    onSelectSupportThread: (SupportThread?) -> Unit,
    onApproveUser: (String) -> Unit,
    onRejectUser: (String, String) -> Unit,
    onEndStream: (String) -> Unit,
    onResolveAlert: (String) -> Unit,
    onReplySupportThread: (SupportThread, String) -> Unit,
    onUpdateSupportThreadStatus: (String, SupportThreadStatus) -> Unit,
    allChatRoomsState: UiState<List<ChatRoom>> = UiState.Success(emptyList()),
    selectedChatRoom: ChatRoom? = null,
    selectedChatRoomMessagesState: UiState<List<ChatRoomMessage>> = UiState.Success(emptyList()),
    onSelectChatRoom: (ChatRoom?) -> Unit = {},
    onCreateChatRoom: (title: String, topic: String, description: String) -> Unit = { _, _, _ -> },
    onCloseChatRoom: (String) -> Unit = {},
    onReopenChatRoom: (String) -> Unit = {},
    onDeleteChatRoomMessage: (roomId: String, messageId: String) -> Unit = { _, _ -> },
    onSendChatRoomMessage: (ChatRoom, String) -> Unit = { _, _ -> },
    onExitConsole: (() -> Unit)? = null,
    onSignOut: (() -> Unit)? = null,
    adminPhotoData: String = "drawable:admin",
    modifier: Modifier = Modifier,
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    var rejectingUser by remember { mutableStateOf<Pair<String, String>?>(null) }
    var rejectReason by remember { mutableStateOf("Photo, chat, or stream content violates PG-13 community rules.") }
    var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }

    LaunchedEffect(Unit) {
        while (true) {
            delay(30_000L)
            nowMs = System.currentTimeMillis()
        }
    }

    if (rejectingUser != null) {
        val (targetUid, targetName) = rejectingUser!!
        AlertDialog(
            onDismissRequest = { rejectingUser = null },
            title = { Text("Reject / Suspend $targetName") },
            text = {
                OutlinedTextField(
                    value = rejectReason,
                    onValueChange = { rejectReason = it.take(240) },
                    label = { Text("Reason shown to user") },
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onRejectUser(targetUid, rejectReason)
                        rejectingUser = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AlertCrimson),
                ) {
                    Text("Confirm")
                }
            },
            dismissButton = {
                TextButton(onClick = { rejectingUser = null }) { Text("Cancel") }
            },
        )
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 680.dp)
                .fillMaxSize(),
        ) {
            when {
                selectedStream != null -> {
                    AdminStreamDetailView(
                        stream = selectedStream,
                        commentsState = selectedStreamCommentsState,
                        onBack = { onSelectStream(null) },
                        onEndStream = { onEndStream(selectedStream.id) },
                        onSuspendHost = {
                            rejectingUser = selectedStream.hostId to selectedStream.hostName
                        },
                    )
                }
                selectedMatch != null -> {
                    AdminMatchDetailView(
                        match = selectedMatch,
                        messagesState = selectedMatchMessagesState,
                        onBack = { onSelectMatch(null) },
                        onSuspendUser = { uid, name ->
                            rejectingUser = uid to name
                        },
                    )
                }
                selectedChatRoom != null -> {
                    AdminChatRoomDetailView(
                        room = selectedChatRoom,
                        messagesState = selectedChatRoomMessagesState,
                        onBack = { onSelectChatRoom(null) },
                        onCloseRoom = { onCloseChatRoom(selectedChatRoom.id) },
                        onReopenRoom = { onReopenChatRoom(selectedChatRoom.id) },
                        onDeleteMessage = { msgId -> onDeleteChatRoomMessage(selectedChatRoom.id, msgId) },
                        onSuspendUser = { uid, name -> rejectingUser = uid to name },
                        onSendAdminMessage = { text -> onSendChatRoomMessage(selectedChatRoom, text) },
                    )
                }
                selectedSupportThread != null -> {
                    AdminSupportDetailView(
                        thread = selectedSupportThread,
                        messagesState = selectedSupportMessagesState,
                        onBack = { onSelectSupportThread(null) },
                        onReply = { text -> onReplySupportThread(selectedSupportThread, text) },
                        onToggleStatus = { status ->
                            onUpdateSupportThreadStatus(
                                selectedSupportThread.userId.ifBlank { selectedSupportThread.id },
                                status,
                            )
                        },
                    )
                }
                else -> {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            ProfilePhotoAvatar(
                                photoData = adminPhotoData.ifBlank { "drawable:admin" },
                                contentDescription = "Admin avatar photo",
                                size = 48.dp,
                                cornerRadius = 24.dp,
                                modifier = Modifier
                                    .border(2.dp, CoralSpark, CircleShape)
                                    .testTag("admin_console_photo"),
                            )
                            Column {
                                Text(
                                    text = "Admin Control Console",
                                    style = MaterialTheme.typography.headlineMedium,
                                )
                                Text(
                                    text = "Manage accounts, live streams, chats, and user support",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (onExitConsole != null) {
                                TextButton(
                                    onClick = onExitConsole,
                                    modifier = Modifier.testTag("admin_exit_console_button"),
                                ) {
                                    Text("Profile")
                                }
                            }
                            if (onSignOut != null) {
                                TextButton(
                                    onClick = onSignOut,
                                    modifier = Modifier.testTag("admin_sign_out_button"),
                                ) {
                                    Text("Sign Out")
                                }
                            }
                        }
                    }

                    val loadedUsers = (allUsersState as? UiState.Success)?.data.orEmpty()
                    val pendingUsersCount = loadedUsers.count { it.accountStatus == AccountStatus.PENDING }
                    val onlineUsersCount = loadedUsers.count { it.isEffectivelyOnline(nowMs) }
                    val streamsCount = (allStreamsState as? UiState.Success)?.data?.size ?: 0
                    val chatRoomsCount = (allChatRoomsState as? UiState.Success)?.data?.size ?: 0
                    val chatsCount = (allMatchesState as? UiState.Success)?.data?.size ?: 0
                    val openSupportCount = (supportThreadsState as? UiState.Success)?.data
                        ?.count { it.threadStatus == SupportThreadStatus.OPEN } ?: 0
                    val openAlertsCount = (alertsState as? UiState.Success)?.data
                        ?.count { !it.resolved } ?: 0

                    ScrollableTabRow(
                        selectedTabIndex = selectedTab,
                        edgePadding = 12.dp,
                    ) {
                        Tab(
                            selected = selectedTab == 0,
                            onClick = { selectedTab = 0 },
                            text = { Text(if (pendingUsersCount > 0) "Accounts ($pendingUsersCount)" else "Accounts") },
                            modifier = Modifier.testTag("admin_accounts_tab"),
                        )
                        Tab(
                            selected = selectedTab == 1,
                            onClick = { selectedTab = 1 },
                            text = { Text("Online ($onlineUsersCount)") },
                            modifier = Modifier.testTag("admin_online_tab"),
                        )
                        Tab(
                            selected = selectedTab == 2,
                            onClick = { selectedTab = 2 },
                            text = { Text("Live Streams ($streamsCount)") },
                            modifier = Modifier.testTag("admin_live_streams_tab"),
                        )
                        Tab(
                            selected = selectedTab == 3,
                            onClick = { selectedTab = 3 },
                            text = { Text("Chat Rooms ($chatRoomsCount)") },
                            modifier = Modifier.testTag("admin_chat_rooms_tab"),
                        )
                        Tab(
                            selected = selectedTab == 4,
                            onClick = { selectedTab = 4 },
                            text = { Text("1:1 Chats ($chatsCount)") },
                            modifier = Modifier.testTag("admin_chats_tab"),
                        )
                        Tab(
                            selected = selectedTab == 5,
                            onClick = { selectedTab = 5 },
                            text = { Text(if (openSupportCount > 0) "Support ($openSupportCount)" else "Support") },
                            modifier = Modifier.testTag("admin_support_tab"),
                        )
                        Tab(
                            selected = selectedTab == 6,
                            onClick = { selectedTab = 6 },
                            text = { Text(if (openAlertsCount > 0) "Violations ($openAlertsCount)" else "Violations") },
                            modifier = Modifier.testTag("admin_violations_tab"),
                        )
                    }

                    when (selectedTab) {
                        0 -> {
                            when (allUsersState) {
                                UiState.Loading -> {
                                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                        CircularProgressIndicator(color = CoralSpark)
                                    }
                                }
                                is UiState.Error -> {
                                    Box(modifier = Modifier.padding(20.dp)) {
                                        EmptyStateCard(
                                            icon = Icons.Default.AdminPanelSettings,
                                            title = "Failed to load accounts",
                                            subtitle = allUsersState.message,
                                        )
                                    }
                                }
                                is UiState.Success -> {
                                    val sortedUsers = allUsersState.data.sortedWith(
                                        compareBy<UserProfile> {
                                            when (it.accountStatus) {
                                                AccountStatus.PENDING -> 0
                                                AccountStatus.REJECTED -> 1
                                                AccountStatus.APPROVED -> 2
                                            }
                                        }.thenByDescending { it.isEffectivelyOnline(nowMs) }
                                            .thenByDescending { it.lastActiveAt?.seconds ?: it.updatedAt?.seconds ?: 0L }
                                    )
                                    if (sortedUsers.isEmpty()) {
                                        Box(modifier = Modifier.padding(20.dp)) {
                                            EmptyStateCard(
                                                icon = Icons.Default.AdminPanelSettings,
                                                title = "No registered accounts yet",
                                                subtitle = "New registrations awaiting your approval will appear here.",
                                            )
                                        }
                                    } else {
                                        LazyColumn(
                                            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
                                            verticalArrangement = Arrangement.spacedBy(12.dp),
                                        ) {
                                            items(sortedUsers, key = { it.userId }) { user ->
                                                AdminAccountCard(
                                                    user = user,
                                                    isOnline = user.isEffectivelyOnline(nowMs),
                                                    onApprove = { onApproveUser(user.userId) },
                                                    onReject = { rejectingUser = user.userId to user.displayName },
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        1 -> {
                            AdminOnlineUsersTab(
                                allUsersState = allUsersState,
                                nowMs = nowMs,
                                onApproveUser = onApproveUser,
                                onRejectUser = { uid, name -> rejectingUser = uid to name },
                            )
                        }
                        2 -> AdminLiveStreamsTab(
                            streamsState = allStreamsState,
                            onInspectStream = { onSelectStream(it) },
                            onEndStream = onEndStream,
                        )
                        3 -> AdminChatRoomsTab(
                            chatRoomsState = allChatRoomsState,
                            onInspectRoom = { onSelectChatRoom(it) },
                            onCreateRoom = onCreateChatRoom,
                            onCloseRoom = onCloseChatRoom,
                            onReopenRoom = onReopenChatRoom,
                        )
                        4 -> AdminChatsTab(
                            matchesState = allMatchesState,
                            onInspectMatch = { onSelectMatch(it) },
                        )
                        5 -> AdminSupportTab(
                            threadsState = supportThreadsState,
                            onInspectThread = { onSelectSupportThread(it) },
                        )
                        else -> {
                            when (alertsState) {
                                UiState.Loading -> {
                                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                        CircularProgressIndicator(color = CoralSpark)
                                    }
                                }
                                is UiState.Error -> {
                                    Box(modifier = Modifier.padding(20.dp)) {
                                        EmptyStateCard(
                                            icon = Icons.Default.Shield,
                                            title = "Failed to load alerts",
                                            subtitle = alertsState.message,
                                        )
                                    }
                                }
                                is UiState.Success -> {
                                    val alerts = alertsState.data.sortedBy { it.resolved }
                                    if (alerts.isEmpty()) {
                                        Box(modifier = Modifier.padding(20.dp)) {
                                            EmptyStateCard(
                                                icon = Icons.Default.Shield,
                                                title = "No bot violations detected",
                                                subtitle = "Live safety bot alerts and user reports will appear here for Admin action.",
                                            )
                                        }
                                    } else {
                                        LazyColumn(
                                            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
                                            verticalArrangement = Arrangement.spacedBy(12.dp),
                                        ) {
                                            items(alerts, key = { it.id }) { alert ->
                                                AdminAlertCard(
                                                    alert = alert,
                                                    onEndStream = {
                                                        alert.streamId?.let { onEndStream(it) }
                                                    },
                                                    onSuspendUser = {
                                                        onRejectUser(
                                                            alert.targetUserId,
                                                            "Suspended due to live safety violation: ${alert.reason}"
                                                        )
                                                    },
                                                    onResolve = { onResolveAlert(alert.id) },
                                                )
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
    }
}

@Composable
private fun AdminOnlineUsersTab(
    allUsersState: UiState<List<UserProfile>>,
    nowMs: Long,
    onApproveUser: (String) -> Unit,
    onRejectUser: (userId: String, displayName: String) -> Unit,
) {
    when (allUsersState) {
        UiState.Loading -> {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = CoralSpark)
            }
        }
        is UiState.Error -> {
            Box(modifier = Modifier.padding(20.dp)) {
                EmptyStateCard(
                    icon = Icons.Default.Group,
                    title = "Failed to load online users",
                    subtitle = allUsersState.message,
                )
            }
        }
        is UiState.Success -> {
            val onlineUsers = allUsersState.data
                .filter { it.isEffectivelyOnline(nowMs) }
                .sortedByDescending { it.lastActiveAt?.seconds ?: it.updatedAt?.seconds ?: 0L }
            val approvedOnlineCount = onlineUsers.count { it.accountStatus == AccountStatus.APPROVED }
            val pendingOnlineCount = onlineUsers.count { it.accountStatus == AccountStatus.PENDING }

            Column(modifier = Modifier.fillMaxSize()) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = SafeEmeraldContainer.copy(alpha = 0.75f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 12.dp)
                        .testTag("admin_online_summary_banner"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Default.Circle,
                            contentDescription = null,
                            tint = SafeEmerald,
                            modifier = Modifier.size(12.dp),
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${onlineUsers.size} ${if (onlineUsers.size == 1) "user" else "users"} online right now",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = SafeEmerald,
                            )
                            Text(
                                text = "$approvedOnlineCount approved • $pendingOnlineCount pending approval",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }

                if (onlineUsers.isEmpty()) {
                    Box(modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)) {
                        EmptyStateCard(
                            icon = Icons.Default.Group,
                            title = "No users currently online",
                            subtitle = "Active members and newly registered users using NearSpark right now will appear here in real time.",
                        )
                    }
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        items(onlineUsers, key = { it.userId }) { user ->
                            AdminAccountCard(
                                user = user,
                                isOnline = true,
                                onApprove = { onApproveUser(user.userId) },
                                onReject = { onRejectUser(user.userId, user.displayName) },
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun formatUserLastSeen(timestamp: Timestamp?): String {
    if (timestamp == null) return "Recently active"
    val formatter = SimpleDateFormat("MMM d, h:mm a", Locale.getDefault())
    return "Last seen ${formatter.format(timestamp.toDate())}"
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AdminAccountCard(
    user: UserProfile,
    isOnline: Boolean,
    onApprove: () -> Unit,
    onReject: () -> Unit,
) {
    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("admin_account_card_${user.userId}"),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box {
                    ProfilePhotoAvatar(
                        photoData = user.photoData,
                        contentDescription = user.displayName,
                        size = 76.dp,
                        cornerRadius = 18.dp,
                    )
                    if (isOnline) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .size(16.dp)
                                .background(SafeEmerald, CircleShape)
                                .border(2.dp, Color.White, CircleShape)
                                .testTag("admin_online_dot_${user.userId}"),
                        )
                    }
                }
                Spacer(modifier = Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        AccountStatusBadge(status = user.accountStatus)
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (isOnline) SafeEmeraldContainer else MaterialTheme.colorScheme.surfaceVariant,
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Circle,
                                    contentDescription = null,
                                    tint = if (isOnline) SafeEmerald else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(8.dp),
                                )
                                Text(
                                    text = if (isOnline) "Online" else "Offline",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isOnline) SafeEmerald else MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "${user.displayName}, ${user.age}",
                        style = MaterialTheme.typography.titleLarge,
                    )
                    Text(
                        text = "${user.city} • ${if (isOnline) "Active now" else formatUserLastSeen(user.lastActiveAt ?: user.updatedAt)}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            if (user.bio.isNotBlank()) {
                Text(
                    text = user.bio,
                    style = MaterialTheme.typography.bodyMedium,
                )
                Spacer(modifier = Modifier.height(8.dp))
            }

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = "AI Photo Check: ${user.aiPhotoVerdict}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(10.dp),
                )
            }

            if (user.interests.isNotEmpty()) {
                Spacer(modifier = Modifier.height(8.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    user.interests.forEach { InterestPill(it) }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (user.accountStatus != AccountStatus.REJECTED) {
                    OutlinedButton(
                        onClick = onReject,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("admin_reject_${user.userId}"),
                    ) {
                        Icon(Icons.Default.Close, contentDescription = null, tint = AlertCrimson, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Reject", color = AlertCrimson)
                    }
                }
                if (user.accountStatus != AccountStatus.APPROVED) {
                    Button(
                        onClick = onApprove,
                        colors = ButtonDefaults.buttonColors(containerColor = SafeEmerald),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("admin_approve_${user.userId}"),
                    ) {
                        Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Approve")
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminAlertCard(
    alert: ModerationAlert,
    onEndStream: () -> Unit,
    onSuspendUser: () -> Unit,
    onResolve: () -> Unit,
) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (alert.resolved) MaterialTheme.colorScheme.surfaceVariant else AlertCrimsonContainer.copy(alpha = 0.45f)
        ),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "${alert.source.uppercase()} • ${alert.severity.uppercase()}",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = if (alert.resolved) MaterialTheme.colorScheme.onSurfaceVariant else AlertCrimson,
                )
                Text(
                    text = if (alert.resolved) "Resolved" else "Open",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (alert.resolved) SafeEmerald else AlertCrimson,
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "User: ${alert.targetUserName} — ${alert.reason}",
                style = MaterialTheme.typography.titleMedium,
            )
            if (alert.excerpt.isNotBlank()) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "\"${alert.excerpt}\"",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            if (!alert.resolved) {
                Spacer(modifier = Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (!alert.streamId.isNullOrBlank()) {
                        OutlinedButton(onClick = onEndStream) {
                            Icon(Icons.Default.StopCircle, contentDescription = null, tint = AlertCrimson, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("End Stream", color = AlertCrimson)
                        }
                    }
                    OutlinedButton(onClick = onSuspendUser) {
                        Text("Suspend User", color = AlertCrimson)
                    }
                    Button(
                        onClick = onResolve,
                        colors = ButtonDefaults.buttonColors(containerColor = SafeEmerald),
                    ) {
                        Text("Resolve")
                    }
                }
            }
        }
    }
}
