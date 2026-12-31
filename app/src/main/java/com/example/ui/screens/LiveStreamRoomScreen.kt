package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.EmojiEmotions
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material.icons.filled.StopCircle
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.ZoomOutMap
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.data.model.LiveComment
import com.example.data.model.LiveGesture
import com.example.data.model.LiveStream
import com.example.data.model.LiveStreamStatus
import com.example.data.model.StageBackground
import com.example.data.model.UserProfile
import com.example.data.model.VirtualGift
import com.example.ui.components.BeautyFilterControlsBar
import com.example.ui.components.BeautyFilterPreset
import com.example.ui.components.BeautyStageGlowOverlay
import com.example.ui.components.CoHostStripAndRequests
import com.example.ui.components.LiveBattleArenaCard
import com.example.ui.components.LiveGestureFloatingOverlay
import com.example.ui.components.ProfilePhotoAvatar
import com.example.ui.components.SpotlightBanner
import com.example.ui.components.StageBackgroundOverlay
import com.example.ui.components.StageEffectsControlsBar
import com.example.ui.components.VirtualGiftTraySheet
import com.example.ui.components.applyBeautyFilterToPreviewView
import com.example.ui.theme.AlertCrimson
import com.example.ui.theme.AmberPending
import com.example.ui.theme.AmberPendingContainer
import com.example.ui.theme.CoralSpark
import com.example.ui.theme.SafeEmerald
import com.example.ui.viewmodel.UiState
import com.example.util.scaleDownBitmap
import kotlinx.coroutines.delay

@Composable
fun LiveStreamRoomScreen(
    myProfile: UserProfile,
    stream: LiveStream,
    commentsState: UiState<List<LiveComment>>,
    sparkCoins: Long,
    isFavoriteHost: Boolean,
    isModeratingLive: Boolean,
    beautyFilterPreset: BeautyFilterPreset,
    beautyFilterIntensity: Float,
    onSelectBeautyFilter: (BeautyFilterPreset) -> Unit,
    onBeautyIntensityChange: (Float) -> Unit,
    onBack: () -> Unit,
    onEndStream: () -> Unit,
    onSendComment: (String) -> Unit,
    onScanCameraFrame: (Bitmap) -> Unit,
    onReportStream: (String) -> Unit,
    onToggleFavorite: () -> Unit,
    onSelectStageBackground: (StageBackground) -> Unit,
    onUpdateSpotlight: (String) -> Unit,
    onTriggerGesture: (LiveGesture) -> Unit,
    onRequestJoinCoHost: () -> Unit,
    onAcceptGuest: (guestId: String, guestName: String) -> Unit,
    onRemoveGuest: (guestId: String) -> Unit,
    onStartBattle: (opponentName: String) -> Unit,
    onCheerBattle: (cheerHost: Boolean) -> Unit,
    onEndBattle: () -> Unit,
    onSendGift: (VirtualGift) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val isHost = stream.hostId == myProfile.userId
    val isCoHost = myProfile.userId in stream.coHostIds
    val canBroadcastCamera = isHost || isCoHost

    var commentDraft by remember { mutableStateOf("") }
    var previewViewRef by remember { mutableStateOf<PreviewView?>(null) }
    var showBeautyControls by remember { mutableStateOf(false) }
    var showStageEffects by remember { mutableStateOf(false) }
    var showCleanMode by remember { mutableStateOf(false) }
    var showWideUpperBodyFraming by remember { mutableStateOf(true) }
    var showGiftTray by remember { mutableStateOf(false) }
    var showSpotlightEditor by remember { mutableStateOf(false) }
    var spotlightEditDraft by remember(stream.spotlightItem) { mutableStateOf(stream.spotlightItem) }
    var showReportDialog by remember { mutableStateOf(false) }
    var reportReason by remember { mutableStateOf("Inappropriate behavior or nudity") }

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        )
    }

    val coHostPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions(),
        onResult = { grants ->
            hasCameraPermission = grants[Manifest.permission.CAMERA] == true
            if (hasCameraPermission) {
                onRequestJoinCoHost()
            }
        }
    )

    // Periodic live bot video scan every 12 seconds when hosting with active camera preview
    LaunchedEffect(isHost, stream.id, stream.status, previewViewRef) {
        if (isHost && stream.streamStatus == LiveStreamStatus.LIVE) {
            while (true) {
                delay(12_000L)
                val bmp = previewViewRef?.bitmap
                if (bmp != null) {
                    onScanCameraFrame(scaleDownBitmap(bmp, 480))
                }
            }
        }
    }

    if (showGiftTray) {
        VirtualGiftTraySheet(
            sparkCoins = sparkCoins,
            hostName = stream.hostName,
            onSendGift = onSendGift,
            onDismiss = { showGiftTray = false },
        )
    }

    if (showSpotlightEditor) {
        AlertDialog(
            onDismissRequest = { showSpotlightEditor = false },
            title = { Text("Pin Spotlight Item or Topic") },
            text = {
                OutlinedTextField(
                    value = spotlightEditDraft,
                    onValueChange = { spotlightEditDraft = it.take(120) },
                    label = { Text("Spotlight item") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onUpdateSpotlight(spotlightEditDraft.trim())
                        showSpotlightEditor = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CoralSpark),
                ) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { showSpotlightEditor = false }) { Text("Cancel") }
            },
        )
    }

    if (showReportDialog) {
        AlertDialog(
            onDismissRequest = { showReportDialog = false },
            title = { Text("Report Violation to Admin") },
            text = {
                OutlinedTextField(
                    value = reportReason,
                    onValueChange = { reportReason = it.take(240) },
                    label = { Text("Reason") },
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onReportStream(reportReason)
                        showReportDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AlertCrimson),
                ) {
                    Text("Submit Report")
                }
            },
            dismissButton = {
                TextButton(onClick = { showReportDialog = false }) { Text("Cancel") }
            },
        )
    }

    // Edge-to-edge full-screen live video canvas
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black)
            .testTag("live_room_fullscreen_stage"),
    ) {
        // 1. Full-screen video stage background
        if (canBroadcastCamera && hasCameraPermission) {
            CameraXLivePreview(
                lifecycleOwner = lifecycleOwner,
                beautyFilterPreset = beautyFilterPreset,
                beautyFilterIntensity = beautyFilterIntensity,
                wideUpperBodyFraming = showWideUpperBodyFraming,
                onPreviewViewReady = { previewViewRef = it },
                modifier = Modifier.fillMaxSize(),
            )
            BeautyStageGlowOverlay(
                preset = beautyFilterPreset,
                intensity = beautyFilterIntensity,
            )
        } else {
            ProfilePhotoAvatar(
                photoData = stream.hostPhoto,
                contentDescription = stream.hostName,
                cornerRadius = 0.dp,
                modifier = Modifier.fillMaxSize(),
            )
            if (canBroadcastCamera) {
                BeautyStageGlowOverlay(
                    preset = beautyFilterPreset,
                    intensity = beautyFilterIntensity,
                )
            }
        }

        StageBackgroundOverlay(bg = stream.stageBg)

        // Subtle top & bottom gradient scrims for legible HUD overlays over video
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(170.dp)
                .align(Alignment.TopCenter)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(Color.Black.copy(alpha = 0.68f), Color.Transparent)
                    )
                ),
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(340.dp)
                .align(Alignment.BottomCenter)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.82f))
                    )
                ),
        )

        // Floating gesture / virtual gift burst centered on full-screen stage
        LiveGestureFloatingOverlay(
            activeGesture = stream.activeGesture,
            gestureSender = stream.gestureSender,
            modifier = Modifier
                .align(Alignment.Center)
                .padding(horizontal = 20.dp),
        )

        // 2. Top Full-Screen Floating Header & Status Pills
        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Surface(
                    shape = CircleShape,
                    color = Color.Black.copy(alpha = 0.55f),
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("live_room_back_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Leave stream",
                            tint = Color.White,
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = Color.Black.copy(alpha = 0.52f),
                    modifier = Modifier.weight(1f),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        ProfilePhotoAvatar(
                            photoData = stream.hostPhoto,
                            contentDescription = stream.hostName,
                            size = 34.dp,
                            cornerRadius = 17.dp,
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stream.title,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = "${stream.hostName} • ${stream.city} • ${stream.totalGiftSparks} Sparks",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.8f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }

                if (!isHost) {
                    Surface(shape = CircleShape, color = Color.Black.copy(alpha = 0.55f)) {
                        IconButton(
                            onClick = onToggleFavorite,
                            modifier = Modifier.testTag("room_favorite_host_button"),
                        ) {
                            Icon(
                                imageVector = if (isFavoriteHost) Icons.Default.Star else Icons.Default.StarBorder,
                                contentDescription = if (isFavoriteHost) "Unfavorite host" else "Favorite host",
                                tint = AmberPending,
                            )
                        }
                    }
                    Surface(shape = CircleShape, color = Color.Black.copy(alpha = 0.55f)) {
                        IconButton(
                            onClick = { showReportDialog = true },
                            modifier = Modifier.testTag("report_stream_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Default.Flag,
                                contentDescription = "Report stream",
                                tint = Color(0xFFFF6B6B),
                            )
                        }
                    }
                } else {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = AlertCrimson,
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .clickable(onClick = onEndStream)
                            .testTag("end_stream_button"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.Default.StopCircle,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "End",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                            )
                        }
                    }
                }
            }

            // Status & Quick Overlay Controls Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Surface(shape = RoundedCornerShape(50), color = CoralSpark) {
                        Row(
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(Color.White),
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = stream.status.uppercase(),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                            )
                        }
                    }
                    Surface(shape = RoundedCornerShape(50), color = Color.Black.copy(alpha = 0.6f)) {
                        Row(
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.Default.Shield,
                                contentDescription = null,
                                tint = Color(0xFF4ADE80),
                                modifier = Modifier.size(13.dp),
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = if (stream.violationCount > 0) "Bot (${stream.violationCount} flag)" else "Safety Bot",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                                maxLines = 1,
                            )
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = if (showStageEffects) CoralSpark else Color.Black.copy(alpha = 0.6f),
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .clickable { showStageEffects = !showStageEffects }
                            .testTag("live_stage_effects_toggle"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.Default.EmojiEmotions,
                                contentDescription = "Toggle gestures and stage effects",
                                tint = Color.White,
                                modifier = Modifier.size(14.dp),
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "Effects",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                            )
                        }
                    }

                    if (canBroadcastCamera) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (showWideUpperBodyFraming) CoralSpark else Color.Black.copy(alpha = 0.6f),
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .clickable { showWideUpperBodyFraming = !showWideUpperBodyFraming }
                                .testTag("live_framing_toggle"),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    imageVector = Icons.Default.ZoomOutMap,
                                    contentDescription = if (showWideUpperBodyFraming) {
                                        "Wide upper-body framing active"
                                    } else {
                                        "Switch to wide upper-body framing"
                                    },
                                    tint = Color.White,
                                    modifier = Modifier.size(14.dp),
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = if (showWideUpperBodyFraming) "Upper Body" else "Fill",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                )
                            }
                        }

                        val isFilterOn = beautyFilterPreset != BeautyFilterPreset.OFF
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (isFilterOn) CoralSpark else Color.Black.copy(alpha = 0.6f),
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .clickable { showBeautyControls = !showBeautyControls }
                                .testTag("live_beauty_filter_toggle"),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    imageVector = Icons.Default.AutoAwesome,
                                    contentDescription = "Toggle beauty filter",
                                    tint = Color.White,
                                    modifier = Modifier.size(14.dp),
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = if (isFilterOn) beautyFilterPreset.label else "Beauty",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                )
                            }
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(50),
                        color = if (showCleanMode) CoralSpark else Color.Black.copy(alpha = 0.6f),
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .clickable { showCleanMode = !showCleanMode }
                            .testTag("live_hud_visibility_toggle"),
                    ) {
                        Icon(
                            imageVector = if (showCleanMode) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                            contentDescription = if (showCleanMode) "Show live chat overlay" else "Hide live chat overlay",
                            tint = Color.White,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp).size(15.dp),
                        )
                    }
                }
            }

            if (canBroadcastCamera && !hasCameraPermission) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color.Black.copy(alpha = 0.65f),
                ) {
                    Text(
                        text = "Camera permission needed for live video",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    )
                }
            }
        }

        // 3. Bottom Translucent Overlay HUD (Stage Tools + Live Chat + Composer)
        AnimatedVisibility(
            visible = !showCleanMode,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .imePadding(),
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 640.dp)
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (canBroadcastCamera) {
                    AnimatedVisibility(visible = showBeautyControls) {
                        BeautyFilterControlsBar(
                            selectedPreset = beautyFilterPreset,
                            intensity = beautyFilterIntensity,
                            onSelectPreset = onSelectBeautyFilter,
                            onIntensityChange = onBeautyIntensityChange,
                        )
                    }
                }

                AnimatedVisibility(visible = showStageEffects) {
                    StageEffectsControlsBar(
                        stream = stream,
                        isHost = isHost,
                        onSelectBackground = onSelectStageBackground,
                        onTriggerGesture = onTriggerGesture,
                        onUpdateSpotlight = onUpdateSpotlight,
                    )
                }

                SpotlightBanner(
                    spotlightItem = stream.spotlightItem,
                    isHost = isHost,
                    onEditSpotlight = { showSpotlightEditor = true },
                )

                CoHostStripAndRequests(
                    stream = stream,
                    myProfile = myProfile,
                    isHost = isHost,
                    onRequestJoin = {
                        if (hasCameraPermission) {
                            onRequestJoinCoHost()
                        } else {
                            coHostPermissionLauncher.launch(
                                arrayOf(Manifest.permission.CAMERA, Manifest.permission.RECORD_AUDIO)
                            )
                        }
                    },
                    onAcceptGuest = onAcceptGuest,
                    onRemoveGuest = onRemoveGuest,
                )

                LiveBattleArenaCard(
                    stream = stream,
                    isHost = isHost,
                    onStartBattle = onStartBattle,
                    onCheerHost = { onCheerBattle(true) },
                    onCheerOpponent = { onCheerBattle(false) },
                    onEndBattle = onEndBattle,
                )

                // Translucent Live Chat Feed floating over full-screen stage
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 90.dp, max = 190.dp),
                ) {
                    when (commentsState) {
                        UiState.Loading -> {
                            CircularProgressIndicator(
                                color = CoralSpark,
                                modifier = Modifier.align(Alignment.Center).size(26.dp),
                            )
                        }
                        is UiState.Error -> {
                            Text(
                                text = commentsState.message,
                                color = Color(0xFFFF8A8A),
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.align(Alignment.BottomStart),
                            )
                        }
                        is UiState.Success -> {
                            LazyColumn(
                                contentPadding = PaddingValues(vertical = 4.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.fillMaxSize(),
                            ) {
                                items(commentsState.data, key = { it.id }) { comment ->
                                    LiveCommentRow(comment = comment)
                                }
                            }
                        }
                    }
                }

                // Bottom frosted composer bar
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(
                        onClick = { showGiftTray = true },
                        enabled = stream.streamStatus == LiveStreamStatus.LIVE,
                        colors = IconButtonDefaults.iconButtonColors(
                            containerColor = AmberPendingContainer,
                            contentColor = AmberPending,
                        ),
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("open_virtual_gift_tray_button"),
                    ) {
                        Icon(Icons.Default.CardGiftcard, contentDescription = "Send virtual gift")
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    OutlinedTextField(
                        value = commentDraft,
                        onValueChange = { commentDraft = it.take(300) },
                        placeholder = {
                            Text(
                                text = "Say something (bot-monitored)...",
                                color = Color.White.copy(alpha = 0.72f),
                            )
                        },
                        singleLine = true,
                        enabled = stream.streamStatus == LiveStreamStatus.LIVE && !isModeratingLive,
                        shape = RoundedCornerShape(24.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            focusedContainerColor = Color.Black.copy(alpha = 0.55f),
                            unfocusedContainerColor = Color.Black.copy(alpha = 0.45f),
                            focusedBorderColor = CoralSpark,
                            unfocusedBorderColor = Color.White.copy(alpha = 0.35f),
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("live_chat_input"),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    IconButton(
                        onClick = {
                            val toSend = commentDraft.trim()
                            if (toSend.isNotEmpty()) {
                                onSendComment(toSend)
                                commentDraft = ""
                            }
                        },
                        enabled = stream.streamStatus == LiveStreamStatus.LIVE && !isModeratingLive,
                        colors = IconButtonDefaults.iconButtonColors(
                            containerColor = CoralSpark,
                            contentColor = Color.White,
                        ),
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("send_live_chat_button"),
                    ) {
                        if (isModeratingLive) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), color = Color.White, strokeWidth = 2.dp)
                        } else {
                            Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send live comment")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LiveCommentRow(comment: LiveComment) {
    val bgColor = when {
        comment.botMessage && comment.flagged -> AlertCrimson.copy(alpha = 0.78f)
        comment.botMessage -> SafeEmerald.copy(alpha = 0.75f)
        comment.flagged -> AlertCrimson.copy(alpha = 0.55f)
        else -> Color.Black.copy(alpha = 0.54f)
    }
    val authorColor = when {
        comment.botMessage && comment.flagged -> Color(0xFFFFD6D6)
        comment.botMessage -> Color(0xFFD1FAE5)
        else -> Color(0xFFFFB4A2)
    }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = bgColor,
        modifier = Modifier.widthIn(max = 420.dp),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.Top,
        ) {
            if (comment.botMessage) {
                Icon(
                    imageVector = Icons.Default.Shield,
                    contentDescription = null,
                    tint = authorColor,
                    modifier = Modifier.padding(top = 2.dp).size(13.dp),
                )
                Spacer(modifier = Modifier.width(5.dp))
            }
            Text(
                text = "${comment.authorName}: ${comment.text}",
                style = MaterialTheme.typography.bodySmall,
                color = Color.White,
            )
        }
    }
}

@Composable
private fun CameraXLivePreview(
    lifecycleOwner: androidx.lifecycle.LifecycleOwner,
    beautyFilterPreset: BeautyFilterPreset,
    beautyFilterIntensity: Float,
    wideUpperBodyFraming: Boolean,
    onPreviewViewReady: (PreviewView) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val desiredScaleType = if (wideUpperBodyFraming) {
        PreviewView.ScaleType.FIT_CENTER
    } else {
        PreviewView.ScaleType.FILL_CENTER
    }
    val previewView = remember {
        PreviewView(context).apply {
            implementationMode = PreviewView.ImplementationMode.COMPATIBLE
            scaleType = desiredScaleType
        }
    }

    LaunchedEffect(previewView, beautyFilterPreset, beautyFilterIntensity, desiredScaleType) {
        previewView.scaleType = desiredScaleType
        applyBeautyFilterToPreviewView(previewView, beautyFilterPreset, beautyFilterIntensity)
    }

    DisposableEffect(lifecycleOwner, previewView) {
        val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
        val executor = ContextCompat.getMainExecutor(context)
        var provider: ProcessCameraProvider? = null

        cameraProviderFuture.addListener({
            try {
                provider = cameraProviderFuture.get()
                val preview = Preview.Builder().build().also {
                    it.surfaceProvider = previewView.surfaceProvider
                }
                val selector = if (provider?.hasCamera(CameraSelector.DEFAULT_FRONT_CAMERA) == true) {
                    CameraSelector.DEFAULT_FRONT_CAMERA
                } else {
                    CameraSelector.DEFAULT_BACK_CAMERA
                }
                provider?.unbindAll()
                provider?.bindToLifecycle(lifecycleOwner, selector, preview)
                previewView.scaleType = desiredScaleType
                applyBeautyFilterToPreviewView(previewView, beautyFilterPreset, beautyFilterIntensity)
                onPreviewViewReady(previewView)
            } catch (_: Exception) {
                // Gracefully degrade on devices/emulators without camera hardware
            }
        }, executor)

        onDispose {
            try {
                provider?.unbindAll()
            } catch (_: Exception) {
            }
        }
    }

    AndroidView(
        factory = { previewView },
        update = { view ->
            view.scaleType = desiredScaleType
            applyBeautyFilterToPreviewView(view, beautyFilterPreset, beautyFilterIntensity)
        },
        modifier = modifier,
    )
}
