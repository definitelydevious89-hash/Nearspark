package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CallEnd
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.ChatMessage
import com.example.data.model.ChatRoom
import com.example.data.model.ChatRoomMessage
import com.example.data.model.UserMatch
import com.example.data.model.UserProfile
import com.example.data.model.VideoCallSession
import com.example.data.model.VideoCallStatus
import com.example.ui.components.BeautyFilterPreset
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.InterestPill
import com.example.ui.components.ProfilePhotoAvatar
import com.example.ui.theme.AlertCrimson
import com.example.ui.theme.CoralSpark
import com.example.ui.theme.SafeEmerald
import com.example.ui.viewmodel.UiState

@Composable
fun ChatsScreen(
    myProfile: UserProfile,
    matchesState: UiState<List<UserMatch>>,
    selectedMatch: UserMatch?,
    messagesState: UiState<List<ChatMessage>>,
    chatRoomsState: UiState<List<ChatRoom>>,
    selectedChatRoom: ChatRoom?,
    chatRoomMessagesState: UiState<List<ChatRoomMessage>>,
    isModeratingRoomMessage: Boolean,
    isAdmin: Boolean = false,
    videoCallsState: UiState<List<VideoCallSession>>,
    activeVideoCallMatch: UserMatch?,
    beautyFilterPreset: BeautyFilterPreset,
    beautyFilterIntensity: Float,
    onSelectMatch: (UserMatch?) -> Unit,
    onSendMessage: (UserMatch, String) -> Unit,
    onSelectChatRoom: (ChatRoom?) -> Unit,
    onCreateChatRoom: (title: String, topic: String, description: String) -> Unit,
    onSendChatRoomMessage: (ChatRoom, String) -> Unit,
    onCloseChatRoom: (String) -> Unit,
    onStartVideoCall: (UserMatch) -> Unit,
    onAnswerVideoCall: (UserMatch, VideoCallSession) -> Unit,
    onDeclineVideoCall: (VideoCallSession) -> Unit,
    onToggleVideoCallMedia: (matchId: String, isCaller: Boolean, cameraOn: Boolean?, micMuted: Boolean?) -> Unit,
    onCycleBeautyFilter: () -> Unit,
    onEndVideoCall: (matchId: String, isCaller: Boolean) -> Unit,
    onOpenSupport: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val activeCalls = (videoCallsState as? UiState.Success)?.data.orEmpty()
    val matchesList = (matchesState as? UiState.Success)?.data.orEmpty()
    val roomsList = (chatRoomsState as? UiState.Success)?.data.orEmpty()

    var chatSection by rememberSaveable { mutableIntStateOf(0) }
    var selectedTopic by rememberSaveable { mutableStateOf("All") }
    var showCreateRoomDialog by remember { mutableStateOf(false) }

    if (activeVideoCallMatch != null) {
        val currentSession = activeCalls.firstOrNull { it.matchId == activeVideoCallMatch.id }
        VideoCallScreen(
            myProfile = myProfile,
            match = activeVideoCallMatch,
            session = currentSession,
            beautyFilterPreset = beautyFilterPreset,
            beautyFilterIntensity = beautyFilterIntensity,
            onToggleMedia = { isCaller, cam, mic ->
                onToggleVideoCallMedia(activeVideoCallMatch.id, isCaller, cam, mic)
            },
            onCycleBeautyFilter = onCycleBeautyFilter,
            onEndCall = { isCaller ->
                onEndVideoCall(activeVideoCallMatch.id, isCaller)
            },
            modifier = modifier,
        )
        return
    }

    if (selectedMatch != null) {
        BackHandler { onSelectMatch(null) }
        val matchCall = activeCalls.firstOrNull {
            it.matchId == selectedMatch.id && it.callStatus != VideoCallStatus.ENDED
        }
        MatchChatDetailScreen(
            myProfile = myProfile,
            match = selectedMatch,
            messagesState = messagesState,
            activeCallSession = matchCall,
            onBack = { onSelectMatch(null) },
            onSend = { text -> onSendMessage(selectedMatch, text) },
            onStartVideoCall = { onStartVideoCall(selectedMatch) },
            onAnswerVideoCall = { session -> onAnswerVideoCall(selectedMatch, session) },
            onDeclineVideoCall = onDeclineVideoCall,
            modifier = modifier,
        )
        return
    }

    if (selectedChatRoom != null) {
        ChatRoomDetailScreen(
            myProfile = myProfile,
            room = selectedChatRoom,
            messagesState = chatRoomMessagesState,
            isModeratingMessage = isModeratingRoomMessage,
            canCloseRoom = isAdmin || selectedChatRoom.creatorId == myProfile.userId,
            onBack = { onSelectChatRoom(null) },
            onSendMessage = { text -> onSendChatRoomMessage(selectedChatRoom, text) },
            onCloseRoom = { onCloseChatRoom(selectedChatRoom.id) },
            modifier = modifier,
        )
        return
    }

    if (showCreateRoomDialog) {
        CreateChatRoomDialog(
            onCreate = { title, topic, description ->
                showCreateRoomDialog = false
                onCreateChatRoom(title, topic, description)
            },
            onDismiss = { showCreateRoomDialog = false },
        )
    }

    val incomingRingingCall = activeCalls.firstOrNull {
        it.callStatus == VideoCallStatus.RINGING && it.callerId != myProfile.userId
    }
    val incomingCallMatch = incomingRingingCall?.let { call ->
        matchesList.firstOrNull { it.id == call.matchId }
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 640.dp)
                .fillMaxSize(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Chats & Global Rooms",
                        style = MaterialTheme.typography.headlineMedium,
                    )
                    Text(
                        text = "Join worldwide chat rooms or message 1-on-1 matches",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                IconButton(
                    onClick = onOpenSupport,
                    modifier = Modifier.testTag("chats_support_button"),
                ) {
                    Icon(
                        imageVector = Icons.Default.SupportAgent,
                        contentDescription = "Get app support from Admin",
                        tint = CoralSpark,
                    )
                }
            }

            if (incomingRingingCall != null && incomingCallMatch != null) {
                IncomingVideoCallBanner(
                    callerName = incomingRingingCall.callerName,
                    onAnswer = { onAnswerVideoCall(incomingCallMatch, incomingRingingCall) },
                    onDecline = { onDeclineVideoCall(incomingRingingCall) },
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp),
                )
            }

            TabRow(selectedTabIndex = chatSection) {
                Tab(
                    selected = chatSection == 0,
                    onClick = { chatSection = 0 },
                    text = {
                        Text(
                            if (roomsList.isNotEmpty()) "Global Rooms (${roomsList.size})" else "Global Rooms"
                        )
                    },
                    modifier = Modifier.testTag("chats_tab_global_rooms"),
                )
                Tab(
                    selected = chatSection == 1,
                    onClick = { chatSection = 1 },
                    text = {
                        Text(
                            if (matchesList.isNotEmpty()) "1-on-1 Matches (${matchesList.size})" else "1-on-1 Matches"
                        )
                    },
                    modifier = Modifier.testTag("chats_tab_direct_matches"),
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            if (chatSection == 0) {
                GlobalChatRoomsPane(
                    roomsState = chatRoomsState,
                    selectedTopic = selectedTopic,
                    onSelectTopic = { selectedTopic = it },
                    onOpenRoom = { onSelectChatRoom(it) },
                    onOpenCreateRoom = { showCreateRoomDialog = true },
                    modifier = Modifier.weight(1f),
                )
            } else {
                when (matchesState) {
                    UiState.Loading -> {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(color = CoralSpark)
                        }
                    }
                    is UiState.Error -> {
                        Box(modifier = Modifier.padding(20.dp)) {
                            EmptyStateCard(
                                icon = Icons.Default.ChatBubbleOutline,
                                title = "Could not load matches",
                                subtitle = matchesState.message,
                            )
                        }
                    }
                    is UiState.Success -> {
                        if (matchesState.data.isEmpty()) {
                            Column(
                                modifier = Modifier.padding(20.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                EmptyStateCard(
                                    icon = Icons.Default.ChatBubbleOutline,
                                    title = "No 1-on-1 matches yet",
                                    subtitle = "Head to Discover to match with locals, or switch to Global Rooms to chat with everyone worldwide right now!",
                                )
                                Button(
                                    onClick = { chatSection = 0 },
                                    colors = ButtonDefaults.buttonColors(containerColor = CoralSpark),
                                    shape = RoundedCornerShape(16.dp),
                                ) {
                                    Text("Browse Global Rooms")
                                }
                            }
                        } else {
                        LazyColumn(
                            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            items(matchesState.data, key = { it.id }) { match ->
                                val partnerName = match.partnerName(myProfile.userId)
                                val partnerPhoto = match.partnerPhoto(myProfile.userId)
                                Card(
                                    shape = RoundedCornerShape(20.dp),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { onSelectMatch(match) }
                                        .testTag("match_chat_item_${match.id}"),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(14.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        ProfilePhotoAvatar(
                                            photoData = partnerPhoto,
                                            contentDescription = partnerName,
                                            size = 62.dp,
                                            cornerRadius = 18.dp,
                                        )
                                        Spacer(modifier = Modifier.width(14.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = partnerName,
                                                style = MaterialTheme.typography.titleMedium,
                                            )
                                            Spacer(modifier = Modifier.height(2.dp))
                                            Text(
                                                text = match.lastMessage,
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                            if (match.sharedInterests.isNotEmpty()) {
                                                Spacer(modifier = Modifier.height(6.dp))
                                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                    match.sharedInterests.take(2).forEach {
                                                        InterestPill(label = it, highlighted = true)
                                                    }
                                                }
                                            }
                                        }
                                        IconButton(
                                            onClick = { onStartVideoCall(match) },
                                            modifier = Modifier.testTag("list_video_call_${match.id}"),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Videocam,
                                                contentDescription = "Start video chat with $partnerName",
                                                tint = CoralSpark,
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
private fun IncomingVideoCallBanner(
    callerName: String,
    onAnswer: () -> Unit,
    onDecline: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = SafeEmerald,
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Default.Videocam, contentDescription = null, tint = Color.White)
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Incoming Video Chat",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.85f),
                )
                Text(
                    text = callerName,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                )
            }
            OutlinedButton(
                onClick = onDecline,
                colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
            ) {
                Icon(Icons.Default.CallEnd, contentDescription = null, modifier = Modifier.size(16.dp))
            }
            Spacer(modifier = Modifier.width(6.dp))
            Button(
                onClick = onAnswer,
                colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = SafeEmerald),
                modifier = Modifier.testTag("answer_video_call_button"),
            ) {
                Icon(Icons.Default.Call, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Join")
            }
        }
    }
}

@Composable
private fun MatchChatDetailScreen(
    myProfile: UserProfile,
    match: UserMatch,
    messagesState: UiState<List<ChatMessage>>,
    activeCallSession: VideoCallSession?,
    onBack: () -> Unit,
    onSend: (String) -> Unit,
    onStartVideoCall: () -> Unit,
    onAnswerVideoCall: (VideoCallSession) -> Unit,
    onDeclineVideoCall: (VideoCallSession) -> Unit,
    modifier: Modifier = Modifier,
) {
    var draft by remember { mutableStateOf("") }
    val partnerName = match.partnerName(myProfile.userId)
    val partnerPhoto = match.partnerPhoto(myProfile.userId)

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 640.dp)
                .fillMaxSize(),
        ) {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 2.dp,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("chat_back_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back to matches",
                        )
                    }
                    ProfilePhotoAvatar(
                        photoData = partnerPhoto,
                        contentDescription = partnerName,
                        size = 42.dp,
                        cornerRadius = 12.dp,
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(text = partnerName, style = MaterialTheme.typography.titleMedium)
                        if (match.sharedInterests.isNotEmpty()) {
                            Text(
                                text = "Shared: ${match.sharedInterests.joinToString(", ")}",
                                style = MaterialTheme.typography.labelSmall,
                                color = CoralSpark,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    Button(
                        onClick = onStartVideoCall,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = CoralSpark),
                        modifier = Modifier.testTag("start_video_chat_button"),
                    ) {
                        Icon(Icons.Default.Videocam, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Video")
                    }
                }
            }

            if (activeCallSession != null && activeCallSession.callerId != myProfile.userId) {
                IncomingVideoCallBanner(
                    callerName = activeCallSession.callerName,
                    onAnswer = { onAnswerVideoCall(activeCallSession) },
                    onDecline = { onDeclineVideoCall(activeCallSession) },
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                )
            } else if (activeCallSession != null && activeCallSession.callStatus == VideoCallStatus.ACTIVE) {
                Surface(
                    onClick = onStartVideoCall,
                    color = SafeEmerald,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = "1:1 Video Chat Active • Tap to return to call",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    )
                }
            }

            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                when (messagesState) {
                    UiState.Loading -> {
                        CircularProgressIndicator(
                            color = CoralSpark,
                            modifier = Modifier.align(Alignment.Center),
                        )
                    }
                    is UiState.Error -> {
                        Text(
                            text = messagesState.message,
                            color = MaterialTheme.colorScheme.error,
                            modifier = Modifier.align(Alignment.Center).padding(20.dp),
                        )
                    }
                    is UiState.Success -> {
                        if (messagesState.data.isEmpty()) {
                            Column(
                                modifier = Modifier
                                    .align(Alignment.Center)
                                    .padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Text(
                                    text = "Say hello to $partnerName!",
                                    style = MaterialTheme.typography.titleMedium,
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "Tap an icebreaker below based on your shared interests.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        } else {
                            LazyColumn(
                                contentPadding = PaddingValues(16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxSize(),
                            ) {
                                items(messagesState.data, key = { it.id }) { msg ->
                                    val isMe = msg.senderId == myProfile.userId
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = if (isMe) Arrangement.End else Arrangement.Start,
                                    ) {
                                        Surface(
                                            shape = RoundedCornerShape(
                                                topStart = 18.dp,
                                                topEnd = 18.dp,
                                                bottomStart = if (isMe) 18.dp else 4.dp,
                                                bottomEnd = if (isMe) 4.dp else 18.dp,
                                            ),
                                            color = if (isMe) CoralSpark else MaterialTheme.colorScheme.surfaceVariant,
                                            modifier = Modifier.widthIn(max = 280.dp),
                                        ) {
                                            Text(
                                                text = msg.text,
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = if (isMe) Color.White else MaterialTheme.colorScheme.onSurface,
                                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (match.sharedInterests.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    match.sharedInterests.take(3).forEach { topic ->
                        AssistChip(
                            onClick = { draft = "Hey! Want to meet up for $topic nearby?" },
                            label = { Text("Ask about $topic") },
                        )
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OutlinedTextField(
                    value = draft,
                    onValueChange = { draft = it.take(500) },
                    placeholder = { Text("Message $partnerName...") },
                    singleLine = true,
                    shape = RoundedCornerShape(24.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("chat_message_input"),
                )
                Spacer(modifier = Modifier.width(8.dp))
                IconButton(
                    onClick = {
                        val toSend = draft.trim()
                        if (toSend.isNotEmpty()) {
                            onSend(toSend)
                            draft = ""
                        }
                    },
                    colors = IconButtonDefaults.iconButtonColors(
                        containerColor = CoralSpark,
                        contentColor = Color.White,
                    ),
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("send_chat_message_button"),
                ) {
                    Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send message")
                }
            }
        }
    }
}
