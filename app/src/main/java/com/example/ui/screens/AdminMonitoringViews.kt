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
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.StopCircle
import androidx.compose.material.icons.filled.SupportAgent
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
import com.example.data.model.ChatMessage
import com.example.data.model.LiveComment
import com.example.data.model.LiveStream
import com.example.data.model.LiveStreamStatus
import com.example.data.model.SupportMessage
import com.example.data.model.SupportThread
import com.example.data.model.SupportThreadStatus
import com.example.data.model.UserMatch
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.InterestPill
import com.example.ui.components.LiveBotStatusBanner
import com.example.ui.components.ProfilePhotoAvatar
import com.example.ui.theme.AlertCrimson
import com.example.ui.theme.AlertCrimsonContainer
import com.example.ui.theme.AmberPending
import com.example.ui.theme.AmberPendingContainer
import com.example.ui.theme.CoralSpark
import com.example.ui.theme.SafeEmerald
import com.example.ui.theme.SafeEmeraldContainer
import com.example.ui.viewmodel.UiState
import com.google.firebase.Timestamp
import java.text.SimpleDateFormat
import java.util.Locale

private fun formatTimestamp(timestamp: Timestamp?): String {
    if (timestamp == null) return "Just now"
    val formatter = SimpleDateFormat("MMM d, h:mm a", Locale.getDefault())
    return formatter.format(timestamp.toDate())
}

@Composable
fun AdminLiveStreamsTab(
    streamsState: UiState<List<LiveStream>>,
    onInspectStream: (LiveStream) -> Unit,
    onEndStream: (String) -> Unit,
) {
    var filterStatus by remember { mutableStateOf<LiveStreamStatus?>(null) }

    when (streamsState) {
        UiState.Loading -> {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = CoralSpark)
            }
        }
        is UiState.Error -> {
            Box(modifier = Modifier.padding(20.dp)) {
                EmptyStateCard(
                    icon = Icons.Default.LiveTv,
                    title = "Failed to load live streams",
                    subtitle = streamsState.message,
                )
            }
        }
        is UiState.Success -> {
            val allStreams = streamsState.data.sortedWith(
                compareBy<LiveStream> {
                    when (it.streamStatus) {
                        LiveStreamStatus.LIVE -> 0
                        LiveStreamStatus.FLAGGED -> 1
                        LiveStreamStatus.ENDED -> 2
                    }
                }.thenByDescending { it.createdAt?.seconds ?: 0L }
            )
            val filtered = if (filterStatus == null) {
                allStreams
            } else {
                allStreams.filter { it.streamStatus == filterStatus }
            }

            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FilterChip(
                        selected = filterStatus == null,
                        onClick = { filterStatus = null },
                        label = { Text("All (${allStreams.size})") },
                    )
                    FilterChip(
                        selected = filterStatus == LiveStreamStatus.LIVE,
                        onClick = { filterStatus = LiveStreamStatus.LIVE },
                        label = { Text("Live (${allStreams.count { it.streamStatus == LiveStreamStatus.LIVE }})") },
                    )
                    FilterChip(
                        selected = filterStatus == LiveStreamStatus.FLAGGED,
                        onClick = { filterStatus = LiveStreamStatus.FLAGGED },
                        label = { Text("Flagged (${allStreams.count { it.streamStatus == LiveStreamStatus.FLAGGED }})") },
                    )
                    FilterChip(
                        selected = filterStatus == LiveStreamStatus.ENDED,
                        onClick = { filterStatus = LiveStreamStatus.ENDED },
                        label = { Text("Ended (${allStreams.count { it.streamStatus == LiveStreamStatus.ENDED }})") },
                    )
                }

                if (filtered.isEmpty()) {
                    Box(modifier = Modifier.padding(20.dp)) {
                        EmptyStateCard(
                            icon = Icons.Default.LiveTv,
                            title = "No live streams found",
                            subtitle = "All active, flagged, and ended local broadcasts will appear here for Admin inspection.",
                        )
                    }
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        items(filtered, key = { it.id }) { stream ->
                            AdminLiveStreamCard(
                                stream = stream,
                                onInspect = { onInspectStream(stream) },
                                onEndStream = { onEndStream(stream.id) },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminLiveStreamCard(
    stream: LiveStream,
    onInspect: () -> Unit,
    onEndStream: () -> Unit,
) {
    val (statusBg, statusFg) = when (stream.streamStatus) {
        LiveStreamStatus.LIVE -> CoralSpark to Color.White
        LiveStreamStatus.FLAGGED -> AlertCrimson to Color.White
        LiveStreamStatus.ENDED -> MaterialTheme.colorScheme.surfaceVariant to MaterialTheme.colorScheme.onSurfaceVariant
    }

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onInspect)
            .testTag("admin_stream_card_${stream.id}"),
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                ProfilePhotoAvatar(
                    photoData = stream.hostPhoto,
                    contentDescription = stream.hostName,
                    size = 54.dp,
                    cornerRadius = 16.dp,
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(shape = RoundedCornerShape(6.dp), color = statusBg) {
                            Text(
                                text = stream.status.uppercase(),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = statusFg,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "${stream.city} • ${formatTimestamp(stream.createdAt)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = stream.title,
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Text(
                        text = "Host: ${stream.hostName}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            LiveBotStatusBanner(
                botStatus = stream.botStatus,
                violationCount = stream.violationCount,
            )

            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Button(
                    onClick = onInspect,
                    colors = ButtonDefaults.buttonColors(containerColor = CoralSpark),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("admin_inspect_stream_${stream.id}"),
                ) {
                    Text("View Stream Chat")
                }
                if (stream.streamStatus != LiveStreamStatus.ENDED) {
                    OutlinedButton(
                        onClick = onEndStream,
                        modifier = Modifier.testTag("admin_end_stream_${stream.id}"),
                    ) {
                        Icon(
                            Icons.Default.StopCircle,
                            contentDescription = null,
                            tint = AlertCrimson,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("End", color = AlertCrimson)
                    }
                }
            }
        }
    }
}

@Composable
fun AdminStreamDetailView(
    stream: LiveStream,
    commentsState: UiState<List<LiveComment>>,
    onBack: () -> Unit,
    onEndStream: () -> Unit,
    onSuspendHost: () -> Unit,
) {
    BackHandler(onBack = onBack)

    Column(modifier = Modifier.fillMaxSize()) {
        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 2.dp,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("admin_stream_back_button"),
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back to all streams")
                    }
                    ProfilePhotoAvatar(
                        photoData = stream.hostPhoto,
                        contentDescription = stream.hostName,
                        size = 42.dp,
                        cornerRadius = 12.dp,
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(text = stream.title, style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = "Host: ${stream.hostName} • ${stream.city} • ${stream.status.uppercase()}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (stream.streamStatus != LiveStreamStatus.ENDED) {
                        OutlinedButton(
                            onClick = onEndStream,
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(Icons.Default.StopCircle, contentDescription = null, tint = AlertCrimson, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("End Stream", color = AlertCrimson)
                        }
                    }
                    OutlinedButton(
                        onClick = onSuspendHost,
                        modifier = Modifier.weight(1f),
                    ) {
                        Text("Suspend Host", color = AlertCrimson)
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))
        LiveBotStatusBanner(
            botStatus = stream.botStatus,
            violationCount = stream.violationCount,
            modifier = Modifier.padding(horizontal = 16.dp),
        )
        Spacer(modifier = Modifier.height(8.dp))

        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            when (commentsState) {
                UiState.Loading -> {
                    CircularProgressIndicator(
                        color = CoralSpark,
                        modifier = Modifier.align(Alignment.Center),
                    )
                }
                is UiState.Error -> {
                    Text(
                        text = commentsState.message,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.align(Alignment.Center).padding(20.dp),
                    )
                }
                is UiState.Success -> {
                    if (commentsState.data.isEmpty()) {
                        Box(modifier = Modifier.padding(20.dp)) {
                            EmptyStateCard(
                                icon = Icons.Default.LiveTv,
                                title = "No stream messages yet",
                                subtitle = "Live chat messages and safety bot alerts for this stream will appear here.",
                            )
                        }
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxSize(),
                        ) {
                            items(commentsState.data, key = { it.id }) { comment ->
                                val bgColor = when {
                                    comment.botMessage && comment.flagged -> AlertCrimsonContainer
                                    comment.botMessage -> SafeEmeraldContainer
                                    comment.flagged -> AlertCrimsonContainer.copy(alpha = 0.6f)
                                    else -> MaterialTheme.colorScheme.surfaceVariant
                                }
                                val authorColor = when {
                                    comment.botMessage && comment.flagged -> AlertCrimson
                                    comment.botMessage -> SafeEmerald
                                    else -> CoralSpark
                                }
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = bgColor,
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                if (comment.botMessage) {
                                                    Icon(
                                                        Icons.Default.Shield,
                                                        contentDescription = null,
                                                        tint = authorColor,
                                                        modifier = Modifier.size(14.dp),
                                                    )
                                                    Spacer(modifier = Modifier.width(4.dp))
                                                }
                                                Text(
                                                    text = comment.authorName,
                                                    style = MaterialTheme.typography.labelLarge,
                                                    fontWeight = FontWeight.Bold,
                                                    color = authorColor,
                                                )
                                            }
                                            Text(
                                                text = formatTimestamp(comment.createdAt),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                        Spacer(modifier = Modifier.height(3.dp))
                                        Text(
                                            text = comment.text,
                                            style = MaterialTheme.typography.bodyMedium,
                                        )
                                        if (!comment.botReason.isNullOrBlank()) {
                                            Spacer(modifier = Modifier.height(3.dp))
                                            Text(
                                                text = "Bot reason: ${comment.botReason}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = AlertCrimson,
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

@Composable
fun AdminChatsTab(
    matchesState: UiState<List<UserMatch>>,
    onInspectMatch: (UserMatch) -> Unit,
) {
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
                    title = "Failed to load chats",
                    subtitle = matchesState.message,
                )
            }
        }
        is UiState.Success -> {
            val matches = matchesState.data
            if (matches.isEmpty()) {
                Box(modifier = Modifier.padding(20.dp)) {
                    EmptyStateCard(
                        icon = Icons.Default.ChatBubbleOutline,
                        title = "No user conversations yet",
                        subtitle = "All local match conversations and their chat messages will appear here for Admin review.",
                    )
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    items(matches, key = { it.id }) { match ->
                        Card(
                            shape = RoundedCornerShape(20.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onInspectMatch(match) }
                                .testTag("admin_inspect_match_${match.id}"),
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    ProfilePhotoAvatar(
                                        photoData = match.userAPhoto,
                                        contentDescription = match.userAName,
                                        size = 46.dp,
                                        cornerRadius = 14.dp,
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    ProfilePhotoAvatar(
                                        photoData = match.userBPhoto,
                                        contentDescription = match.userBName,
                                        size = 46.dp,
                                        cornerRadius = 14.dp,
                                    )
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "${match.userAName} & ${match.userBName}",
                                            style = MaterialTheme.typography.titleMedium,
                                        )
                                        Text(
                                            text = formatTimestamp(match.updatedAt ?: match.createdAt),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = "Latest: ${match.lastMessage}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                if (match.sharedInterests.isNotEmpty()) {
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        match.sharedInterests.take(3).forEach {
                                            InterestPill(label = it, highlighted = true)
                                        }
                                    }
                                }
                                Spacer(modifier = Modifier.height(10.dp))
                                Button(
                                    onClick = { onInspectMatch(match) },
                                    colors = ButtonDefaults.buttonColors(containerColor = CoralSpark),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Text("Inspect Chat Messages")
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
fun AdminMatchDetailView(
    match: UserMatch,
    messagesState: UiState<List<ChatMessage>>,
    onBack: () -> Unit,
    onSuspendUser: (userId: String, displayName: String) -> Unit,
) {
    BackHandler(onBack = onBack)

    Column(modifier = Modifier.fillMaxSize()) {
        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 2.dp,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("admin_chat_back_button"),
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back to all chats")
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${match.userAName} ↔ ${match.userBName}",
                            style = MaterialTheme.typography.titleMedium,
                        )
                        if (match.sharedInterests.isNotEmpty()) {
                            Text(
                                text = "Shared: ${match.sharedInterests.joinToString(", ")}",
                                style = MaterialTheme.typography.labelSmall,
                                color = CoralSpark,
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedButton(
                        onClick = { onSuspendUser(match.userAId, match.userAName) },
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(
                            text = "Suspend ${match.userAName}",
                            color = AlertCrimson,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    OutlinedButton(
                        onClick = { onSuspendUser(match.userBId, match.userBName) },
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(
                            text = "Suspend ${match.userBName}",
                            color = AlertCrimson,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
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
                        Box(modifier = Modifier.padding(20.dp)) {
                            EmptyStateCard(
                                icon = Icons.Default.ChatBubbleOutline,
                                title = "No messages sent yet",
                                subtitle = "Direct messages exchanged between ${match.userAName} and ${match.userBName} will appear here.",
                            )
                        }
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxSize(),
                        ) {
                            items(messagesState.data, key = { it.id }) { msg ->
                                val isUserA = msg.senderId == match.userAId
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = if (isUserA) Arrangement.Start else Arrangement.End,
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(16.dp),
                                        color = if (isUserA) {
                                            MaterialTheme.colorScheme.surfaceVariant
                                        } else {
                                            MaterialTheme.colorScheme.primaryContainer
                                        },
                                        modifier = Modifier.widthIn(max = 290.dp),
                                    ) {
                                        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)) {
                                            Row(
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                            ) {
                                                Text(
                                                    text = msg.senderName,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = CoralSpark,
                                                )
                                                Text(
                                                    text = formatTimestamp(msg.createdAt),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                )
                                            }
                                            Spacer(modifier = Modifier.height(2.dp))
                                            Text(
                                                text = msg.text,
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onSurface,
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

@Composable
fun AdminSupportTab(
    threadsState: UiState<List<SupportThread>>,
    onInspectThread: (SupportThread) -> Unit,
) {
    when (threadsState) {
        UiState.Loading -> {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = CoralSpark)
            }
        }
        is UiState.Error -> {
            Box(modifier = Modifier.padding(20.dp)) {
                EmptyStateCard(
                    icon = Icons.Default.SupportAgent,
                    title = "Failed to load user messages",
                    subtitle = threadsState.message,
                )
            }
        }
        is UiState.Success -> {
            val sorted = threadsState.data.sortedWith(
                compareBy<SupportThread> { it.threadStatus == SupportThreadStatus.RESOLVED }
                    .thenByDescending { it.updatedAt?.seconds ?: it.createdAt?.seconds ?: 0L }
            )
            if (sorted.isEmpty()) {
                Box(modifier = Modifier.padding(20.dp)) {
                    EmptyStateCard(
                        icon = Icons.Default.SupportAgent,
                        title = "No messages from users yet",
                        subtitle = "When users contact Admin from registration, pending approval, or their profile, threads appear here.",
                    )
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    items(sorted, key = { it.id }) { thread ->
                        val isResolved = thread.threadStatus == SupportThreadStatus.RESOLVED
                        Card(
                            shape = RoundedCornerShape(20.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onInspectThread(thread) }
                                .testTag("admin_inspect_support_${thread.id}"),
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = thread.subject,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = CoralSpark,
                                    )
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = if (isResolved) SafeEmeraldContainer else AmberPendingContainer,
                                    ) {
                                        Text(
                                            text = if (isResolved) "Resolved" else "Open",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isResolved) SafeEmerald else AmberPending,
                                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = if (thread.userEmail.isNotBlank()) {
                                        "${thread.userName} (${thread.userEmail})"
                                    } else {
                                        thread.userName
                                    },
                                    style = MaterialTheme.typography.titleMedium,
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = thread.lastMessage,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "Updated ${formatTimestamp(thread.updatedAt ?: thread.createdAt)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AdminSupportDetailView(
    thread: SupportThread,
    messagesState: UiState<List<SupportMessage>>,
    onBack: () -> Unit,
    onReply: (String) -> Unit,
    onToggleStatus: (SupportThreadStatus) -> Unit,
) {
    BackHandler(onBack = onBack)
    var replyDraft by remember { mutableStateOf("") }
    val isResolved = thread.threadStatus == SupportThreadStatus.RESOLVED

    Column(modifier = Modifier.fillMaxSize()) {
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
                    modifier = Modifier.testTag("admin_support_back_button"),
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back to support inbox")
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${thread.userName} • ${thread.subject}",
                        style = MaterialTheme.typography.titleMedium,
                    )
                    if (thread.userEmail.isNotBlank()) {
                        Text(
                            text = thread.userEmail,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                OutlinedButton(
                    onClick = {
                        onToggleStatus(if (isResolved) SupportThreadStatus.OPEN else SupportThreadStatus.RESOLVED)
                    },
                    modifier = Modifier.testTag("admin_support_toggle_status_button"),
                ) {
                    Text(if (isResolved) "Reopen" else "Resolve")
                }
            }
        }

        HorizontalDivider()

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
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        items(messagesState.data, key = { it.id }) { msg ->
                            val fromAdmin = msg.fromAdmin
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = if (fromAdmin) Arrangement.End else Arrangement.Start,
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = if (fromAdmin) SafeEmeraldContainer else MaterialTheme.colorScheme.surfaceVariant,
                                    modifier = Modifier.widthIn(max = 290.dp),
                                ) {
                                    Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Text(
                                                text = if (fromAdmin) "Admin (You)" else msg.senderName,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = if (fromAdmin) SafeEmerald else CoralSpark,
                                            )
                                            Text(
                                                text = formatTimestamp(msg.createdAt),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = msg.text,
                                            style = MaterialTheme.typography.bodyMedium,
                                        )
                                    }
                                }
                            }
                        }
                    }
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
                value = replyDraft,
                onValueChange = { replyDraft = it.take(500) },
                placeholder = { Text("Reply to ${thread.userName}...") },
                singleLine = true,
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier
                    .weight(1f)
                    .testTag("admin_support_reply_input"),
            )
            Spacer(modifier = Modifier.width(8.dp))
            IconButton(
                onClick = {
                    val toSend = replyDraft.trim()
                    if (toSend.isNotEmpty()) {
                        onReply(toSend)
                        replyDraft = ""
                    }
                },
                enabled = replyDraft.trim().isNotEmpty(),
                colors = IconButtonDefaults.iconButtonColors(
                    containerColor = CoralSpark,
                    contentColor = Color.White,
                ),
                modifier = Modifier
                    .size(48.dp)
                    .testTag("admin_support_reply_send_button"),
            ) {
                Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send Admin reply")
            }
        }
    }
}
