package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CallEnd
import androidx.compose.material.icons.filled.Cameraswitch
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.VideocamOff
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.data.model.UserMatch
import com.example.data.model.UserProfile
import com.example.data.model.VideoCallSession
import com.example.data.model.VideoCallStatus
import com.example.ui.components.BeautyFilterPreset
import com.example.ui.components.BeautyStageGlowOverlay
import com.example.ui.components.ProfilePhotoAvatar
import com.example.ui.components.applyBeautyFilterToPreviewView
import com.example.ui.theme.AlertCrimson
import com.example.ui.theme.CoralSpark
import com.example.ui.theme.SafeEmerald
import kotlinx.coroutines.delay

@Composable
fun VideoCallScreen(
    myProfile: UserProfile,
    match: UserMatch,
    session: VideoCallSession?,
    beautyFilterPreset: BeautyFilterPreset,
    beautyFilterIntensity: Float,
    onToggleMedia: (isCaller: Boolean, cameraOn: Boolean?, micMuted: Boolean?) -> Unit,
    onCycleBeautyFilter: () -> Unit,
    onEndCall: (isCaller: Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val partnerName = match.partnerName(myProfile.userId)
    val partnerPhoto = match.partnerPhoto(myProfile.userId)
    val isCaller = session?.callerId == myProfile.userId || session == null

    var useFrontCamera by remember { mutableStateOf(true) }
    var localCameraOn by remember { mutableStateOf(true) }
    var localMicMuted by remember { mutableStateOf(false) }
    var elapsedSeconds by remember { mutableLongStateOf(0L) }

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        )
    }

    val mediaPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions(),
        onResult = { grants ->
            hasCameraPermission = grants[Manifest.permission.CAMERA] == true
        }
    )

    LaunchedEffect(Unit) {
        if (!hasCameraPermission) {
            mediaPermissionLauncher.launch(
                arrayOf(Manifest.permission.CAMERA, Manifest.permission.RECORD_AUDIO)
            )
        }
    }

    val callStatus = session?.callStatus ?: VideoCallStatus.RINGING
    LaunchedEffect(callStatus) {
        if (callStatus == VideoCallStatus.ACTIVE || callStatus == VideoCallStatus.RINGING) {
            while (true) {
                delay(1000L)
                elapsedSeconds += 1L
            }
        }
    }

    BackHandler {
        onEndCall(isCaller)
    }

    val partnerCameraOn = if (isCaller) (session?.calleeCameraOn ?: true) else (session?.callerCameraOn ?: true)
    val partnerMicMuted = if (isCaller) (session?.calleeMicMuted ?: false) else (session?.callerMicMuted ?: false)
    val mins = elapsedSeconds / 60L
    val secs = elapsedSeconds % 60L
    val timerText = "%02d:%02d".format(mins, secs)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF141016)),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .widthIn(max = 640.dp)
                .fillMaxSize(),
        ) {
            // Remote Partner Stage
            ProfilePhotoAvatar(
                photoData = partnerPhoto,
                contentDescription = "$partnerName video stage",
                cornerRadius = 0.dp,
                modifier = Modifier.fillMaxSize(),
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.Black.copy(alpha = 0.65f),
                                Color.Black.copy(alpha = 0.2f),
                                Color.Black.copy(alpha = 0.85f),
                            )
                        )
                    )
            )

            // Top Call Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 18.dp)
                    .align(Alignment.TopCenter),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text(
                        text = partnerName,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (callStatus == VideoCallStatus.ACTIVE) SafeEmerald else CoralSpark,
                        ) {
                            Text(
                                text = when (callStatus) {
                                    VideoCallStatus.ACTIVE -> "1:1 LIVE • $timerText"
                                    VideoCallStatus.RINGING -> "CALLING • $timerText"
                                    VideoCallStatus.ENDED -> "ENDED"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            )
                        }
                        if (partnerMicMuted) {
                            Spacer(modifier = Modifier.width(8.dp))
                            Icon(
                                imageVector = Icons.Default.MicOff,
                                contentDescription = "$partnerName muted",
                                tint = Color.White,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }
                }

                Surface(
                    shape = RoundedCornerShape(50),
                    color = Color.Black.copy(alpha = 0.55f),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Default.Shield,
                            contentDescription = null,
                            tint = Color(0xFF4ADE80),
                            modifier = Modifier.size(15.dp),
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = "PG-13 Safe",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                        )
                    }
                }
            }

            // Partner camera-off indicator if toggled off
            if (!partnerCameraOn) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Color.Black.copy(alpha = 0.65f),
                    modifier = Modifier.align(Alignment.Center),
                ) {
                    Text(
                        text = "$partnerName's camera is paused",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                    )
                }
            }

            // Floating Self CameraX Picture-in-Picture Window
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 18.dp, bottom = 128.dp)
                    .size(width = 118.dp, height = 164.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(Color(0xFF211A24))
                    .border(2.dp, Color.White.copy(alpha = 0.55f), RoundedCornerShape(20.dp)),
                contentAlignment = Alignment.Center,
            ) {
                if (localCameraOn && hasCameraPermission) {
                    VideoCallLocalCameraPreview(
                        lifecycleOwner = lifecycleOwner,
                        useFrontCamera = useFrontCamera,
                        beautyFilterPreset = beautyFilterPreset,
                        beautyFilterIntensity = beautyFilterIntensity,
                        modifier = Modifier.fillMaxSize(),
                    )
                    BeautyStageGlowOverlay(
                        preset = beautyFilterPreset,
                        intensity = beautyFilterIntensity,
                    )
                } else {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Default.VideocamOff,
                            contentDescription = "Your camera off",
                            tint = Color.White.copy(alpha = 0.7f),
                            modifier = Modifier.size(28.dp),
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = if (hasCameraPermission) "Camera Off" else "No Cam Perm",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.75f),
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(50),
                    color = Color.Black.copy(alpha = 0.6f),
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(6.dp),
                ) {
                    Text(
                        text = "You",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                    )
                }
            }

            // Bottom Control Bar
            Surface(
                shape = RoundedCornerShape(28.dp),
                color = Color.Black.copy(alpha = 0.72f),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(horizontal = 16.dp, vertical = 24.dp)
                    .fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    VideoCallControlButton(
                        icon = if (localMicMuted) Icons.Default.MicOff else Icons.Default.Mic,
                        label = if (localMicMuted) "Unmute" else "Mute",
                        active = localMicMuted,
                        activeColor = AlertCrimson,
                        testTag = "video_call_mic_button",
                        onClick = {
                            localMicMuted = !localMicMuted
                            onToggleMedia(isCaller, null, localMicMuted)
                        },
                    )
                    VideoCallControlButton(
                        icon = if (localCameraOn) Icons.Default.Videocam else Icons.Default.VideocamOff,
                        label = if (localCameraOn) "Cam On" else "Cam Off",
                        active = !localCameraOn,
                        activeColor = AlertCrimson,
                        testTag = "video_call_camera_button",
                        onClick = {
                            localCameraOn = !localCameraOn
                            onToggleMedia(isCaller, localCameraOn, null)
                        },
                    )
                    VideoCallControlButton(
                        icon = Icons.Default.Cameraswitch,
                        label = "Flip",
                        active = false,
                        activeColor = CoralSpark,
                        testTag = "video_call_flip_button",
                        onClick = { useFrontCamera = !useFrontCamera },
                    )
                    VideoCallControlButton(
                        icon = Icons.Default.AutoAwesome,
                        label = if (beautyFilterPreset == BeautyFilterPreset.OFF) "Beauty" else beautyFilterPreset.label.split(" ").first(),
                        active = beautyFilterPreset != BeautyFilterPreset.OFF,
                        activeColor = CoralSpark,
                        testTag = "video_call_beauty_button",
                        onClick = onCycleBeautyFilter,
                    )
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Surface(
                            onClick = { onEndCall(isCaller) },
                            shape = CircleShape,
                            color = AlertCrimson,
                            modifier = Modifier
                                .size(54.dp)
                                .testTag("video_call_end_button"),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.CallEnd,
                                    contentDescription = "End video call",
                                    tint = Color.White,
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "End",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun VideoCallControlButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    active: Boolean,
    activeColor: Color,
    testTag: String,
    onClick: () -> Unit,
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Surface(
            onClick = onClick,
            shape = CircleShape,
            color = if (active) activeColor else Color.White.copy(alpha = 0.16f),
            modifier = Modifier
                .size(48.dp)
                .testTag(testTag),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(imageVector = icon, contentDescription = label, tint = Color.White)
            }
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = Color.White.copy(alpha = 0.9f),
        )
    }
}

@Composable
private fun VideoCallLocalCameraPreview(
    lifecycleOwner: androidx.lifecycle.LifecycleOwner,
    useFrontCamera: Boolean,
    beautyFilterPreset: BeautyFilterPreset,
    beautyFilterIntensity: Float,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val previewView = remember {
        PreviewView(context).apply {
            implementationMode = PreviewView.ImplementationMode.COMPATIBLE
        }
    }

    LaunchedEffect(previewView, beautyFilterPreset, beautyFilterIntensity) {
        applyBeautyFilterToPreviewView(previewView, beautyFilterPreset, beautyFilterIntensity)
    }

    DisposableEffect(lifecycleOwner, previewView, useFrontCamera) {
        val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
        val executor = ContextCompat.getMainExecutor(context)
        var provider: ProcessCameraProvider? = null

        cameraProviderFuture.addListener({
            try {
                provider = cameraProviderFuture.get()
                val preview = Preview.Builder().build().also {
                    it.surfaceProvider = previewView.surfaceProvider
                }
                val wanted = if (useFrontCamera) CameraSelector.DEFAULT_FRONT_CAMERA else CameraSelector.DEFAULT_BACK_CAMERA
                val selector = if (provider?.hasCamera(wanted) == true) wanted else CameraSelector.DEFAULT_BACK_CAMERA
                provider?.unbindAll()
                provider?.bindToLifecycle(lifecycleOwner, selector, preview)
                applyBeautyFilterToPreviewView(previewView, beautyFilterPreset, beautyFilterIntensity)
            } catch (_: Exception) {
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
            applyBeautyFilterToPreviewView(view, beautyFilterPreset, beautyFilterIntensity)
        },
        modifier = modifier,
    )
}
