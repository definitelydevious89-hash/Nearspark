package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.GroupAdd
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.LiveGesture
import com.example.data.model.LiveStream
import com.example.data.model.LiveStreamStatus
import com.example.data.model.SPOTLIGHT_PRESETS
import com.example.data.model.StageBackground
import com.example.data.model.UserProfile
import com.example.data.model.VirtualGift
import com.example.ui.theme.AlertCrimson
import com.example.ui.theme.AmberPending
import com.example.ui.theme.AmberPendingContainer
import com.example.ui.theme.CoralSpark
import com.example.ui.theme.SafeEmerald
import com.example.ui.theme.SafeEmeraldContainer
import kotlinx.coroutines.delay

@Composable
fun StageBackgroundOverlay(
    bg: StageBackground,
    modifier: Modifier = Modifier,
) {
    if (bg == StageBackground.CLEAN) return

    val borderColors = when (bg) {
        StageBackground.CLEAN -> listOf(Color.Transparent, Color.Transparent)
        StageBackground.NEON_DUSK -> listOf(Color(0xFFEC4899), Color(0xFF8B5CF6))
        StageBackground.SUNSET_AURA -> listOf(Color(0xFFF97316), Color(0xFFF43F5E))
        StageBackground.COZY_GLOW -> listOf(Color(0xFFF59E0B), Color(0xFFB45309))
        StageBackground.STARLIGHT -> listOf(Color(0xFF38BDF8), Color(0xFF6366F1))
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .border(
                width = 4.dp,
                brush = Brush.linearGradient(colors = borderColors),
                shape = RoundedCornerShape(24.dp),
            )
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        borderColors.first().copy(alpha = 0.14f),
                        Color.Transparent,
                        borderColors.last().copy(alpha = 0.22f),
                    )
                )
            )
    )
}

@Composable
fun LiveGestureFloatingOverlay(
    activeGesture: String,
    gestureSender: String,
    modifier: Modifier = Modifier,
) {
    val parsedGesture = LiveGesture.fromLabel(activeGesture)
    val visible = activeGesture.isNotBlank()

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn() + scaleIn(),
        exit = fadeOut() + scaleOut(),
        modifier = modifier,
    ) {
        Surface(
            shape = RoundedCornerShape(50),
            color = Color.Black.copy(alpha = 0.78f),
            modifier = Modifier
                .border(1.5.dp, AmberPending, RoundedCornerShape(50))
                .testTag("live_gesture_overlay"),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = parsedGesture?.emoji ?: "\u2728",
                    style = MaterialTheme.typography.titleMedium,
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (gestureSender.isNotBlank()) "$gestureSender: $activeGesture" else activeGesture,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
fun SpotlightBanner(
    spotlightItem: String,
    isHost: Boolean,
    onEditSpotlight: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (spotlightItem.isBlank() && !isHost) return

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = AmberPendingContainer,
        modifier = modifier
            .fillMaxWidth()
            .clickable(enabled = isHost) { onEditSpotlight() }
            .testTag("live_spotlight_banner"),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Default.Star,
                contentDescription = null,
                tint = AmberPending,
                modifier = Modifier.size(16.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = if (spotlightItem.isNotBlank()) "Spotlight: $spotlightItem" else "Pin a Spotlight topic or item...",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = Color(0xFF78350F),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            if (isHost) {
                Icon(
                    imageVector = Icons.Default.Edit,
                    contentDescription = "Edit spotlight",
                    tint = Color(0xFF78350F),
                    modifier = Modifier.size(16.dp),
                )
            }
        }
    }
}

@Composable
fun LiveBattleArenaCard(
    stream: LiveStream,
    isHost: Boolean,
    onStartBattle: (opponentName: String) -> Unit,
    onCheerHost: () -> Unit,
    onCheerOpponent: () -> Unit,
    onEndBattle: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var showStartDialog by remember { mutableStateOf(false) }
    var opponentDraft by remember {
        mutableStateOf(
            stream.coHostNames.firstOrNull()?.takeIf { it.isNotBlank() } ?: "City Challenger"
        )
    }
    var remainingSeconds by remember(stream.battleActive, stream.battleEndsAtMs) {
        mutableLongStateOf(((stream.battleEndsAtMs - System.currentTimeMillis()) / 1000L).coerceAtLeast(0L))
    }

    LaunchedEffect(stream.battleActive, stream.battleEndsAtMs) {
        if (stream.battleActive) {
            while (true) {
                val left = ((stream.battleEndsAtMs - System.currentTimeMillis()) / 1000L).coerceAtLeast(0L)
                remainingSeconds = left
                if (left <= 0L) break
                delay(1000L)
            }
        }
    }

    if (showStartDialog) {
        AlertDialog(
            onDismissRequest = { showStartDialog = false },
            title = { Text("Start 3-Minute Live Battle") },
            text = {
                Column {
                    Text(
                        text = "Compete side-by-side! Viewers cheer and send gifts to boost either side's Battle Sparks.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(
                        value = opponentDraft,
                        onValueChange = { opponentDraft = it.take(40) },
                        label = { Text("Opponent / Co-Host Name") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("battle_opponent_input"),
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onStartBattle(opponentDraft.trim().ifBlank { "City Challenger" })
                        showStartDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CoralSpark),
                    modifier = Modifier.testTag("confirm_start_battle_button"),
                ) {
                    Text("Start Battle")
                }
            },
            dismissButton = {
                TextButton(onClick = { showStartDialog = false }) { Text("Cancel") }
            },
        )
    }

    if (!stream.battleActive) {
        if (!isHost || stream.streamStatus != LiveStreamStatus.LIVE) return
        Surface(
            onClick = { showStartDialog = true },
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.secondaryContainer,
            modifier = modifier
                .fillMaxWidth()
                .testTag("start_live_battle_button"),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.LocalFireDepartment,
                        contentDescription = null,
                        tint = CoralSpark,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Launch a 3-min Live Battle Arena",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                    )
                }
                Text(
                    text = "Start",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = CoralSpark,
                )
            }
        }
        return
    }

    val total = (stream.battleHostScore + stream.battleOpponentScore).coerceAtLeast(1L)
    val hostFraction = if (stream.battleHostScore == 0L && stream.battleOpponentScore == 0L) {
        0.5f
    } else {
        (stream.battleHostScore.toFloat() / total.toFloat()).coerceIn(0.08f, 0.92f)
    }
    val mins = remainingSeconds / 60L
    val secs = remainingSeconds % 60L

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF1F1624)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("live_battle_arena_card"),
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Bolt, contentDescription = null, tint = AmberPending, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "LIVE BATTLE • %02d:%02d".format(mins, secs),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                    )
                }
                if (isHost) {
                    TextButton(
                        onClick = onEndBattle,
                        modifier = Modifier.testTag("end_live_battle_button"),
                    ) {
                        Text("End Battle", color = CoralSpark, style = MaterialTheme.typography.labelSmall)
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = "${stream.hostName}: ${stream.battleHostScore}",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = CoralSpark,
                )
                Text(
                    text = "${stream.battleOpponentName}: ${stream.battleOpponentScore}",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF38BDF8),
                )
            }

            Spacer(modifier = Modifier.height(6.dp))
            LinearProgressIndicator(
                progress = { hostFraction },
                color = CoralSpark,
                trackColor = Color(0xFF38BDF8),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(10.dp)
                    .clip(RoundedCornerShape(5.dp)),
            )

            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Button(
                    onClick = onCheerHost,
                    enabled = stream.streamStatus == LiveStreamStatus.LIVE,
                    colors = ButtonDefaults.buttonColors(containerColor = CoralSpark),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("cheer_host_battle_button"),
                ) {
                    Text("Cheer Host +10", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Button(
                    onClick = onCheerOpponent,
                    enabled = stream.streamStatus == LiveStreamStatus.LIVE,
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0284C7)),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("cheer_opponent_battle_button"),
                ) {
                    Text("Cheer Rival +10", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}

@Composable
fun CoHostStripAndRequests(
    stream: LiveStream,
    myProfile: UserProfile,
    isHost: Boolean,
    onRequestJoin: () -> Unit,
    onAcceptGuest: (guestId: String, guestName: String) -> Unit,
    onRemoveGuest: (guestId: String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val isCoHost = myProfile.userId in stream.coHostIds
    val isPending = myProfile.userId in stream.pendingGuestIds

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (!isHost && stream.streamStatus == LiveStreamStatus.LIVE) {
                when {
                    isCoHost -> {
                        Surface(
                            onClick = { onRemoveGuest(myProfile.userId) },
                            shape = RoundedCornerShape(50),
                            color = SafeEmeraldContainer,
                            modifier = Modifier.testTag("leave_cohost_button"),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = "On Stage (Tap to Leave)",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = SafeEmerald,
                                )
                            }
                        }
                    }
                    isPending -> {
                        Surface(
                            onClick = { onRemoveGuest(myProfile.userId) },
                            shape = RoundedCornerShape(50),
                            color = AmberPendingContainer,
                            modifier = Modifier.testTag("pending_cohost_chip"),
                        ) {
                            Text(
                                text = "Guest Request Sent (Tap to Cancel)",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF78350F),
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            )
                        }
                    }
                    else -> {
                        OutlinedButton(
                            onClick = onRequestJoin,
                            shape = RoundedCornerShape(50),
                            modifier = Modifier.testTag("request_join_cohost_button"),
                        ) {
                            Icon(Icons.Default.GroupAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(5.dp))
                            Text("Join as Guest", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }

            stream.coHostIds.forEachIndexed { idx, guestId ->
                val guestName = stream.coHostNames.getOrNull(idx).orEmpty().ifBlank { "Co-Streamer" }
                Surface(
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.secondaryContainer,
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(SafeEmerald),
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = "Guest: $guestName",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                        )
                        if (isHost) {
                            Spacer(modifier = Modifier.width(6.dp))
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Remove $guestName",
                                tint = AlertCrimson,
                                modifier = Modifier
                                    .size(15.dp)
                                    .clickable { onRemoveGuest(guestId) },
                            )
                        }
                    }
                }
            }
        }

        if (isHost && stream.pendingGuestIds.isNotEmpty()) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(10.dp)) {
                    Text(
                        text = "Guest Join Requests (${stream.pendingGuestIds.size})",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    stream.pendingGuestIds.forEachIndexed { idx, guestId ->
                        val guestName = stream.pendingGuestNames.getOrNull(idx).orEmpty().ifBlank { "Viewer" }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.PersonAdd, contentDescription = null, tint = CoralSpark, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(text = guestName, style = MaterialTheme.typography.bodyMedium)
                            }
                            Row {
                                IconButton(
                                    onClick = { onAcceptGuest(guestId, guestName) },
                                    modifier = Modifier.testTag("accept_guest_$guestId"),
                                ) {
                                    Icon(Icons.Default.Check, contentDescription = "Accept $guestName", tint = SafeEmerald)
                                }
                                IconButton(
                                    onClick = { onRemoveGuest(guestId) },
                                    modifier = Modifier.testTag("decline_guest_$guestId"),
                                ) {
                                    Icon(Icons.Default.Close, contentDescription = "Decline $guestName", tint = AlertCrimson)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StageEffectsControlsBar(
    stream: LiveStream,
    isHost: Boolean,
    onSelectBackground: (StageBackground) -> Unit,
    onTriggerGesture: (LiveGesture) -> Unit,
    onUpdateSpotlight: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var spotlightDraft by remember(stream.spotlightItem) { mutableStateOf(stream.spotlightItem) }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        modifier = modifier
            .fillMaxWidth()
            .testTag("stage_effects_controls_bar"),
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(
                text = "Live Gestures",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
            )
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                LiveGesture.entries.forEach { gesture ->
                    Surface(
                        onClick = { onTriggerGesture(gesture) },
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.testTag("gesture_chip_${gesture.name.lowercase()}"),
                    ) {
                        Text(
                            text = "${gesture.emoji} ${gesture.label}",
                            style = MaterialTheme.typography.labelMedium,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        )
                    }
                }
            }

            if (isHost) {
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "Stage Background Frame",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    StageBackground.entries.forEach { bg ->
                        FilterChip(
                            selected = stream.stageBg == bg,
                            onClick = { onSelectBackground(bg) },
                            label = { Text(bg.label) },
                            modifier = Modifier.testTag("stage_bg_${bg.wireValue}"),
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "Spotlight Item / Topic",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                )
                Spacer(modifier = Modifier.height(6.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    SPOTLIGHT_PRESETS.forEach { preset ->
                        FilterChip(
                            selected = stream.spotlightItem == preset,
                            onClick = {
                                spotlightDraft = preset
                                onUpdateSpotlight(preset)
                            },
                            label = { Text(preset) },
                        )
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedTextField(
                        value = spotlightDraft,
                        onValueChange = { spotlightDraft = it.take(120) },
                        placeholder = { Text("Custom spotlight item...") },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                    Button(
                        onClick = { onUpdateSpotlight(spotlightDraft.trim()) },
                        colors = ButtonDefaults.buttonColors(containerColor = CoralSpark),
                    ) {
                        Text("Pin")
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun VirtualGiftTraySheet(
    sparkCoins: Long,
    hostName: String,
    onSendGift: (VirtualGift) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.CardGiftcard, contentDescription = null, tint = CoralSpark)
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            text = "Send Virtual Gift to $hostName",
                            style = MaterialTheme.typography.titleMedium,
                        )
                        Text(
                            text = "Boosts Viewer & Streamer XP + Battle Score",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(50),
                    color = AmberPendingContainer,
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = AmberPending, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "$sparkCoins Coins",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF78350F),
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                VirtualGift.entries.forEach { gift ->
                    val canAfford = sparkCoins >= gift.costCoins
                    Card(
                        onClick = {
                            if (canAfford) {
                                onSendGift(gift)
                                onDismiss()
                            }
                        },
                        enabled = canAfford,
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (canAfford) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                        ),
                        modifier = Modifier
                            .width(104.dp)
                            .testTag("virtual_gift_${gift.id}"),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Text(text = gift.emoji, style = MaterialTheme.typography.headlineSmall)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = gift.displayName,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "${gift.costCoins} Coins",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (canAfford) CoralSpark else MaterialTheme.colorScheme.onSurfaceVariant,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = "+${gift.viewerXpGain} XP",
                                style = MaterialTheme.typography.labelSmall,
                                color = SafeEmerald,
                            )
                        }
                    }
                }
            }
        }
    }
}
