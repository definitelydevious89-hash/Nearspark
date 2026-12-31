package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.data.model.LiveComment
import com.example.data.model.LiveGesture
import com.example.data.model.LiveStream
import com.example.data.model.StageBackground
import com.example.data.model.UserProfile
import com.example.data.model.UserProgress
import com.example.data.model.VirtualGift
import com.example.data.model.distanceKmBetween
import com.example.ui.components.BeautyFilterControlsBar
import com.example.ui.components.BeautyFilterPreset
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.FavoriteCreatorLiveBanner
import com.example.ui.components.InterestPill
import com.example.ui.components.LiveBotStatusBanner
import com.example.ui.components.ProfilePhotoAvatar
import com.example.ui.components.UserProgressBadgeStrip
import com.example.ui.theme.AlertCrimson
import com.example.ui.theme.AlertCrimsonContainer
import com.example.ui.theme.AmberPending
import com.example.ui.theme.AmberPendingContainer
import com.example.ui.theme.CoralSpark
import com.example.ui.viewmodel.UiState

@Composable
fun LiveStreamsScreen(
    myProfile: UserProfile,
    liveStreamsState: UiState<List<LiveStream>>,
    selectedStream: LiveStream?,
    commentsState: UiState<List<LiveComment>>,
    userProgress: UserProgress?,
    favoriteLiveStream: LiveStream?,
    isModeratingLive: Boolean,
    beautyFilterPreset: BeautyFilterPreset,
    beautyFilterIntensity: Float,
    onSelectBeautyFilter: (BeautyFilterPreset) -> Unit,
    onBeautyIntensityChange: (Float) -> Unit,
    onSelectStream: (LiveStream?) -> Unit,
    onStartLiveStream: (title: String, stageBackground: StageBackground, spotlightItem: String) -> Unit,
    onEndLiveStream: (String) -> Unit,
    onSendComment: (LiveStream, String) -> Unit,
    onScanCameraFrame: (LiveStream, Bitmap) -> Unit,
    onReportStream: (LiveStream, String) -> Unit,
    onToggleFavorite: (hostId: String, hostName: String) -> Unit,
    onOpenChallenges: () -> Unit,
    onUpdateStageEffects: (streamId: String, spotlightItem: String?, stageBackground: StageBackground?, beautyFilter: String?) -> Unit,
    onTriggerGesture: (LiveStream, LiveGesture) -> Unit,
    onRequestJoinCoHost: (LiveStream) -> Unit,
    onAcceptGuest: (LiveStream, guestId: String, guestName: String) -> Unit,
    onRemoveGuest: (LiveStream, guestId: String) -> Unit,
    onStartBattle: (LiveStream, opponentName: String) -> Unit,
    onCheerBattle: (LiveStream, cheerHost: Boolean) -> Unit,
    onEndBattle: (LiveStream) -> Unit,
    onSendGift: (LiveStream, VirtualGift) -> Unit,
    onOpenSupport: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var showGoLiveDialog by remember { mutableStateOf(false) }
    var streamTitleDraft by remember { mutableStateOf("") }
    var spotlightDraft by remember { mutableStateOf("") }
    var selectedStageBg by remember { mutableStateOf(StageBackground.CLEAN) }
    var permissionNotice by remember { mutableStateOf<String?>(null) }

    val favoriteHostIds = userProgress?.favoriteHostIds?.toSet().orEmpty()
    val sparkCoins = userProgress?.sparkCoins ?: 250L

    val mediaPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions(),
        onResult = { grants ->
            val cameraGranted = grants[Manifest.permission.CAMERA] == true
            if (cameraGranted) {
                showGoLiveDialog = true
            } else {
                permissionNotice = "Camera permission is needed to broadcast live video. You can still watch nearby streams."
            }
        }
    )

    if (selectedStream != null) {
        BackHandler { onSelectStream(null) }
        LiveStreamRoomScreen(
            myProfile = myProfile,
            stream = selectedStream,
            commentsState = commentsState,
            sparkCoins = sparkCoins,
            isFavoriteHost = selectedStream.hostId in favoriteHostIds,
            isModeratingLive = isModeratingLive,
            beautyFilterPreset = beautyFilterPreset,
            beautyFilterIntensity = beautyFilterIntensity,
            onSelectBeautyFilter = { preset ->
                onSelectBeautyFilter(preset)
                if (selectedStream.hostId == myProfile.userId) {
                    onUpdateStageEffects(selectedStream.id, null, null, preset.name)
                }
            },
            onBeautyIntensityChange = onBeautyIntensityChange,
            onBack = { onSelectStream(null) },
            onEndStream = { onEndLiveStream(selectedStream.id) },
            onSendComment = { text -> onSendComment(selectedStream, text) },
            onScanCameraFrame = { bmp -> onScanCameraFrame(selectedStream, bmp) },
            onReportStream = { reason -> onReportStream(selectedStream, reason) },
            onToggleFavorite = { onToggleFavorite(selectedStream.hostId, selectedStream.hostName) },
            onSelectStageBackground = { bg -> onUpdateStageEffects(selectedStream.id, null, bg, null) },
            onUpdateSpotlight = { item -> onUpdateStageEffects(selectedStream.id, item, null, null) },
            onTriggerGesture = { gesture -> onTriggerGesture(selectedStream, gesture) },
            onRequestJoinCoHost = { onRequestJoinCoHost(selectedStream) },
            onAcceptGuest = { guestId, guestName -> onAcceptGuest(selectedStream, guestId, guestName) },
            onRemoveGuest = { guestId -> onRemoveGuest(selectedStream, guestId) },
            onStartBattle = { opponent -> onStartBattle(selectedStream, opponent) },
            onCheerBattle = { cheerHost -> onCheerBattle(selectedStream, cheerHost) },
            onEndBattle = { onEndBattle(selectedStream) },
            onSendGift = { gift -> onSendGift(selectedStream, gift) },
            modifier = modifier,
        )
        return
    }

    if (showGoLiveDialog) {
        AlertDialog(
            onDismissRequest = { showGoLiveDialog = false },
            title = { Text("Start Nearby Live Stream") },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    Text(
                        text = "NearSpark Safety Bot monitors video and live chat in real time. No nudity or harassment is allowed.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedTextField(
                        value = streamTitleDraft,
                        onValueChange = { streamTitleDraft = it.take(80) },
                        label = { Text("Stream Title (e.g., Sunset Coffee Q&A)") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("live_stream_title_input"),
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(
                        value = spotlightDraft,
                        onValueChange = { spotlightDraft = it.take(120) },
                        label = { Text("Spotlight Topic / Item (Optional)") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("live_spotlight_input"),
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "Stage Background",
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
                                selected = selectedStageBg == bg,
                                onClick = { selectedStageBg = bg },
                                label = { Text(bg.label) },
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    BeautyFilterControlsBar(
                        selectedPreset = beautyFilterPreset,
                        intensity = beautyFilterIntensity,
                        onSelectPreset = onSelectBeautyFilter,
                        onIntensityChange = onBeautyIntensityChange,
                        showIntensitySlider = false,
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val title = streamTitleDraft.trim()
                        if (title.length >= 3) {
                            onStartLiveStream(title, selectedStageBg, spotlightDraft.trim())
                            streamTitleDraft = ""
                            spotlightDraft = ""
                            showGoLiveDialog = false
                        }
                    },
                    enabled = streamTitleDraft.trim().length >= 3,
                    colors = ButtonDefaults.buttonColors(containerColor = CoralSpark),
                    modifier = Modifier.testTag("confirm_go_live_button"),
                ) {
                    Text("Go Live Now")
                }
            },
            dismissButton = {
                TextButton(onClick = { showGoLiveDialog = false }) {
                    Text("Cancel")
                }
            },
        )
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
                        text = "Live & Battles",
                        style = MaterialTheme.typography.headlineMedium,
                    )
                    Text(
                        text = "Go live with co-hosts, gifts & 24/7 Safety Bot",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onOpenSupport,
                        modifier = Modifier.testTag("live_support_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Default.SupportAgent,
                            contentDescription = "Get app support from Admin",
                            tint = CoralSpark,
                        )
                    }
                    Button(
                        onClick = {
                            permissionNotice = null
                            val hasCam = ContextCompat.checkSelfPermission(
                                context,
                                Manifest.permission.CAMERA
                            ) == PackageManager.PERMISSION_GRANTED
                            if (hasCam) {
                                showGoLiveDialog = true
                            } else {
                                mediaPermissionLauncher.launch(
                                    arrayOf(Manifest.permission.CAMERA, Manifest.permission.RECORD_AUDIO)
                                )
                            }
                        },
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = CoralSpark),
                        modifier = Modifier.testTag("go_live_button"),
                    ) {
                        Icon(Icons.Default.Videocam, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Go Live")
                    }
                }
            }

            UserProgressBadgeStrip(
                progress = userProgress,
                onOpenChallenges = onOpenChallenges,
                modifier = Modifier.padding(horizontal = 20.dp),
            )

            if (favoriteLiveStream != null) {
                Spacer(modifier = Modifier.height(8.dp))
                FavoriteCreatorLiveBanner(
                    hostName = favoriteLiveStream.hostName,
                    streamTitle = favoriteLiveStream.title,
                    onWatchLive = { onSelectStream(favoriteLiveStream) },
                    modifier = Modifier.padding(horizontal = 20.dp),
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            if (!permissionNotice.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = AlertCrimsonContainer,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 4.dp),
                ) {
                    Text(
                        text = permissionNotice!!,
                        style = MaterialTheme.typography.bodyMedium,
                        color = AlertCrimson,
                        modifier = Modifier.padding(12.dp),
                    )
                }
            }

            when (liveStreamsState) {
                UiState.Loading -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = CoralSpark)
                    }
                }
                is UiState.Error -> {
                    Box(modifier = Modifier.padding(20.dp)) {
                        EmptyStateCard(
                            icon = Icons.Default.LiveTv,
                            title = "Could not load live streams",
                            subtitle = liveStreamsState.message,
                        )
                    }
                }
                is UiState.Success -> {
                    val nearbyStreams = liveStreamsState.data.sortedWith(
                        compareByDescending<LiveStream> { it.hostId in favoriteHostIds }
                            .thenBy {
                                distanceKmBetween(myProfile.latitude, myProfile.longitude, it.latitude, it.longitude)
                            }
                    )
                    if (nearbyStreams.isEmpty()) {
                        Box(modifier = Modifier.padding(20.dp)) {
                            EmptyStateCard(
                                icon = Icons.Default.LiveTv,
                                title = "No active live streams nearby",
                                subtitle = "Tap Go Live to broadcast with spotlight items, stage frames, live battles, and co-streamers.",
                            )
                        }
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            items(nearbyStreams, key = { it.id }) { stream ->
                                val kmAway = distanceKmBetween(
                                    myProfile.latitude,
                                    myProfile.longitude,
                                    stream.latitude,
                                    stream.longitude,
                                )
                                val isFav = stream.hostId in favoriteHostIds
                                Card(
                                    shape = RoundedCornerShape(22.dp),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { onSelectStream(stream) }
                                        .testTag("live_stream_card_${stream.id}"),
                                ) {
                                    Column(modifier = Modifier.padding(14.dp)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            ProfilePhotoAvatar(
                                                photoData = stream.hostPhoto,
                                                contentDescription = stream.hostName,
                                                size = 56.dp,
                                                cornerRadius = 16.dp,
                                            )
                                            Spacer(modifier = Modifier.width(12.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    Surface(
                                                        shape = RoundedCornerShape(6.dp),
                                                        color = CoralSpark,
                                                    ) {
                                                        Text(
                                                            text = "LIVE",
                                                            style = MaterialTheme.typography.labelSmall,
                                                            fontWeight = FontWeight.Bold,
                                                            color = Color.White,
                                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                                        )
                                                    }
                                                    if (stream.battleActive) {
                                                        Spacer(modifier = Modifier.width(6.dp))
                                                        Surface(
                                                            shape = RoundedCornerShape(6.dp),
                                                            color = Color(0xFF1F1624),
                                                        ) {
                                                            Text(
                                                                text = "BATTLE",
                                                                style = MaterialTheme.typography.labelSmall,
                                                                fontWeight = FontWeight.Bold,
                                                                color = AmberPending,
                                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                                            )
                                                        }
                                                    }
                                                    Spacer(modifier = Modifier.width(8.dp))
                                                    Text(
                                                        text = "${stream.city} • ${kmAway}km",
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
                                                    text = "Hosted by ${stream.hostName}" +
                                                        if (stream.coHostIds.isNotEmpty()) " + ${stream.coHostIds.size} guest" else "",
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                )
                                            }
                                            if (stream.hostId != myProfile.userId) {
                                                IconButton(
                                                    onClick = { onToggleFavorite(stream.hostId, stream.hostName) },
                                                    modifier = Modifier.testTag("favorite_stream_host_${stream.id}"),
                                                ) {
                                                    Icon(
                                                        imageVector = if (isFav) Icons.Default.Star else Icons.Default.StarBorder,
                                                        contentDescription = if (isFav) "Remove favorite creator" else "Favorite creator",
                                                        tint = AmberPending,
                                                    )
                                                }
                                            }
                                        }

                                        if (stream.spotlightItem.isNotBlank() || stream.totalGiftSparks > 0L) {
                                            Spacer(modifier = Modifier.height(8.dp))
                                            Row(
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                            ) {
                                                if (stream.spotlightItem.isNotBlank()) {
                                                    Surface(
                                                        shape = RoundedCornerShape(50),
                                                        color = AmberPendingContainer,
                                                    ) {
                                                        Text(
                                                            text = "Spotlight: ${stream.spotlightItem}",
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = Color(0xFF78350F),
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis,
                                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                                        )
                                                    }
                                                }
                                                if (stream.totalGiftSparks > 0L) {
                                                    Surface(
                                                        shape = RoundedCornerShape(50),
                                                        color = MaterialTheme.colorScheme.primaryContainer,
                                                    ) {
                                                        Text(
                                                            text = "${stream.totalGiftSparks} Gift Sparks",
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = CoralSpark,
                                                            fontWeight = FontWeight.Bold,
                                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                                        )
                                                    }
                                                }
                                            }
                                        }

                                        Spacer(modifier = Modifier.height(8.dp))
                                        LiveBotStatusBanner(
                                            botStatus = stream.botStatus,
                                            violationCount = stream.violationCount,
                                        )
                                        if (stream.interests.isNotEmpty()) {
                                            Spacer(modifier = Modifier.height(8.dp))
                                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                stream.interests.take(3).forEach { InterestPill(it) }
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

