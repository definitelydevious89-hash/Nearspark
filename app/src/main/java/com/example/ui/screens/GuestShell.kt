package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.HourglassBottom
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.HowToReg
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.LiveTv
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.model.AccountStatus
import com.example.data.model.ADMIN_BOOTSTRAP_EMAIL
import com.example.data.model.ChatRoom
import com.example.data.model.ChatRoomMessage
import com.example.data.model.LiveComment
import com.example.data.model.LiveStream
import com.example.data.model.StageBackground
import com.example.data.model.UserMatch
import com.example.data.model.UserProfile
import com.example.data.model.UserProgress
import com.example.ui.components.BeautyFilterPreset
import com.example.ui.components.ProfilePhotoAvatar
import com.example.ui.theme.AlertCrimson
import com.example.ui.theme.AmberPending
import com.example.ui.theme.CoralSpark
import com.example.ui.theme.SafeEmerald
import com.example.ui.viewmodel.UiState
import kotlinx.coroutines.delay

private const val GUEST_DURATION_SECONDS = 1800 // 30-minute limited duration

private enum class GuestTab {
    DISCOVER,
    LIVE,
    CHATS,
    PROFILE,
}

@Composable
fun GuestShell(
    onExitGuest: () -> Unit,
    onRequestRegister: () -> Unit,
    onOpenSupport: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var remainingSeconds by rememberSaveable { mutableIntStateOf(GUEST_DURATION_SECONDS) }
    var isExpired by rememberSaveable { mutableStateOf(false) }
    var currentTab by rememberSaveable { mutableStateOf(GuestTab.DISCOVER) }
    var promptActionTitle by remember { mutableStateOf<String?>(null) }
    var promptActionMessage by remember { mutableStateOf<String?>(null) }

    var passedUserIds by remember { mutableStateOf<List<String>>(emptyList()) }
    var matchedBannerProfile by remember { mutableStateOf<UserProfile?>(null) }
    var selectedStreamId by remember { mutableStateOf<String?>(null) }
    var selectedGuestRoomId by remember { mutableStateOf<String?>(null) }

    // Live countdown timer
    LaunchedEffect(isExpired) {
        if (!isExpired) {
            while (remainingSeconds > 0) {
                delay(1000L)
                remainingSeconds--
            }
            isExpired = true
        }
    }

    val guestProfile = remember {
        UserProfile(
            userId = "guest_temp_user",
            displayName = "Guest Explorer",
            age = 24,
            city = "Nearby Neighborhood",
            bio = "Exploring NearSpark in Guest Mode! Ready to meet real locals.",
            interests = listOf("Coffee", "Live Music", "Hiking", "Photography"),
            photoData = "drawable:img_hero_welcome",
            aiPhotoVerdict = "Safe - PG-13 Guest Profile",
            status = "approved",
            latitude = 37.77,
            longitude = -122.42,
        )
    }

    val sampleLocals = remember {
        listOf(
            UserProfile(
                userId = "guest_local_1",
                displayName = "Maya Lin",
                age = 24,
                city = "San Francisco, Mission",
                bio = "Barista by morning, indie music lover by night! Looking for coffee walk buddies.",
                interests = listOf("Coffee", "Live Music", "Indie Films"),
                photoData = "drawable:maya",
                aiPhotoVerdict = "Verified PG-13 Portrait",
                status = "approved",
                latitude = 37.76,
                longitude = -122.41,
            ),
            UserProfile(
                userId = "guest_local_2",
                displayName = "Liam Chen",
                age = 26,
                city = "Berkeley, Downtown",
                bio = "Golden retriever dad and weekend rock climber. Let's explore local trails!",
                interests = listOf("Bouldering", "Dogs", "Photography", "Hiking"),
                photoData = "drawable:leo",
                aiPhotoVerdict = "Verified PG-13 Portrait",
                status = "approved",
                latitude = 37.87,
                longitude = -122.27,
            ),
            UserProfile(
                userId = "guest_local_3",
                displayName = "Sofia Rossi",
                age = 23,
                city = "Oakland, Grand Lake",
                bio = "Ceramicist making messy pottery and hunting for the best sourdough in town.",
                interests = listOf("Art", "Vinyl", "Cooking", "Coffee"),
                photoData = "drawable:elena",
                aiPhotoVerdict = "Verified PG-13 Portrait",
                status = "approved",
                latitude = 37.81,
                longitude = -122.25,
            ),
            UserProfile(
                userId = "guest_local_4",
                displayName = "Marcus Vance",
                age = 27,
                city = "San Jose, Willow Glen",
                bio = "Tech enthusiast, sunset runner, and board game night strategist.",
                interests = listOf("Hiking", "Tech", "Board Games", "Live Music"),
                photoData = "drawable:img_hero_welcome",
                aiPhotoVerdict = "Verified PG-13 Portrait",
                status = "approved",
                latitude = 37.33,
                longitude = -121.89,
            ),
        )
    }

    val sampleStreams = remember {
        listOf(
            LiveStream(
                id = "stream_guest_demo_1",
                hostId = "host_demo_elena",
                hostName = "Elena & Guitar",
                hostPhoto = "drawable:elena",
                title = "Acoustic Cafe & Live Q&A",
                city = "San Francisco",
                latitude = 37.77,
                longitude = -122.42,
                interests = listOf("Live Music", "Coffee"),
                status = "live",
                viewerCount = 48,
                botStatus = "Safe",
                spotlightItem = "Acoustic Guitar",
                stageBackground = "CLEAN",
                battleActive = false,
            ),
            LiveStream(
                id = "stream_guest_demo_2",
                hostId = "host_demo_jordan",
                hostName = "Jordan Walk",
                hostPhoto = "drawable:leo",
                title = "Sunset City Stroll & Chat",
                city = "Oakland",
                latitude = 37.81,
                longitude = -122.25,
                interests = listOf("Photography", "Hiking"),
                status = "live",
                viewerCount = 29,
                botStatus = "Safe",
                stageBackground = "NEON",
                battleActive = false,
            ),
        )
    }

    val sampleComments = remember {
        listOf(
            LiveComment(
                id = "comm_1",
                streamId = "stream_guest_demo_1",
                authorId = "user_fan1",
                authorName = "Sam",
                text = "Love this acoustic set! Sounds amazing.",
                botMessage = false,
                flagged = false,
            ),
            LiveComment(
                id = "comm_2",
                streamId = "stream_guest_demo_1",
                authorId = "system_bot",
                authorName = "NearSpark Safety Bot",
                text = "Welcome to NearSpark Live! All streams are PG-13 and actively guarded.",
                botMessage = true,
                flagged = false,
            ),
            LiveComment(
                id = "comm_3",
                streamId = "stream_guest_demo_1",
                authorId = "user_fan2",
                authorName = "Chloe",
                text = "Can you play a coffee shop classic next? ☕",
                botMessage = false,
                flagged = false,
            ),
        )
    }

    val guestProgress = remember {
        UserProgress(
            userId = "guest_temp_user",
            viewerXp = 40L,
            streamerXp = 0L,
            sparkCoins = 100L,
            swipesToday = 2L,
        )
    }

    val sampleGlobalRooms = remember {
        listOf(
            ChatRoom(
                id = "guest_room_world",
                title = "Global Welcome Lounge",
                topic = "Worldwide Lounge",
                description = "Say hello from any city or country on Earth!",
                creatorId = "guest_local_1",
                creatorName = "Maya Lin",
                lastMessage = "Liam (Toronto): Good morning everyone from Canada!",
                messageCount = 14L,
                status = "open",
            ),
            ChatRoom(
                id = "guest_room_coffee",
                title = "World Coffee & Music Club",
                topic = "Coffee & Music",
                description = "Share playlists, matcha, or espresso spots from anywhere.",
                creatorId = "guest_local_3",
                creatorName = "Sofia Rossi",
                lastMessage = "Elena (Tokyo): Listening to lo-fi jazz over pour-over.",
                messageCount = 9L,
                status = "open",
            ),
            ChatRoom(
                id = "guest_room_travel",
                title = "Travelers & Culture Exchange",
                topic = "Travel & Culture",
                description = "Swap favorite cities, food tips, and hidden gems worldwide.",
                creatorId = "guest_local_2",
                creatorName = "Liam Chen",
                lastMessage = "Maya (San Francisco): Visiting Lisbon next month — tips?",
                messageCount = 6L,
                status = "open",
            ),
        )
    }

    val sampleGlobalRoomMessages = remember {
        listOf(
            ChatRoomMessage(
                id = "gmsg_0",
                roomId = "guest_room_world",
                senderId = "system_bot",
                senderName = "NearSpark Safety Bot",
                senderCity = "Worldwide",
                senderPhoto = "drawable:admin",
                text = "Welcome to Global Welcome Lounge! Chat with anyone around the world in PG-13 safety.",
                botMessage = true,
                flagged = false,
            ),
            ChatRoomMessage(
                id = "gmsg_1",
                roomId = "guest_room_world",
                senderId = "guest_local_1",
                senderName = "Maya Lin",
                senderCity = "San Francisco",
                senderPhoto = "drawable:maya",
                text = "Hey everyone! Anyone awake in Europe or Asia right now?",
                botMessage = false,
                flagged = false,
            ),
            ChatRoomMessage(
                id = "gmsg_2",
                roomId = "guest_room_world",
                senderId = "guest_local_2",
                senderName = "Liam Chen",
                senderCity = "Toronto",
                senderPhoto = "drawable:leo",
                text = "Checking in from Toronto! Grabbing coffee before a hike.",
                botMessage = false,
                flagged = false,
            ),
            ChatRoomMessage(
                id = "gmsg_3",
                roomId = "guest_room_coffee",
                senderId = "guest_local_3",
                senderName = "Elena",
                senderCity = "Tokyo",
                senderPhoto = "drawable:elena",
                text = "Late evening lo-fi & pour-over from Tokyo ☕🎶",
                botMessage = false,
                flagged = false,
            ),
            ChatRoomMessage(
                id = "gmsg_4",
                roomId = "guest_room_travel",
                senderId = "guest_local_1",
                senderName = "Maya Lin",
                senderCity = "San Francisco",
                senderPhoto = "drawable:maya",
                text = "Heading to Lisbon soon — any favorite neighborhood cafes?",
                botMessage = false,
                flagged = false,
            ),
        )
    }

    // Pass Expired Modal
    if (isExpired) {
        AlertDialog(
            onDismissRequest = {},
            icon = {
                Icon(
                    imageVector = Icons.Default.HourglassBottom,
                    contentDescription = null,
                    tint = CoralSpark,
                    modifier = Modifier.size(36.dp),
                )
            },
            title = {
                Text(
                    text = "Guest Preview Pass Expired",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                )
            },
            text = {
                Text(
                    text = "Your 30-minute guest preview has ended! Register your free NearSpark account to continue swiping nearby locals, joining live rooms, and starting 1-on-1 chats.",
                    style = MaterialTheme.typography.bodyMedium,
                    textAlign = TextAlign.Center,
                )
            },
            confirmButton = {
                Button(
                    onClick = onRequestRegister,
                    colors = ButtonDefaults.buttonColors(containerColor = CoralSpark),
                    modifier = Modifier.fillMaxWidth().testTag("guest_expired_register_button"),
                ) {
                    Text("Register & Create Account")
                }
            },
            dismissButton = {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    TextButton(onClick = {
                        remainingSeconds = 300
                        isExpired = false
                    }) {
                        Text("+5 Min Bonus")
                    }
                    TextButton(onClick = onExitGuest) {
                        Text("Exit to Welcome")
                    }
                }
            },
        )
    }

    // Action registration prompt modal
    if (promptActionTitle != null) {
        AlertDialog(
            onDismissRequest = {
                promptActionTitle = null
                promptActionMessage = null
            },
            icon = {
                Icon(
                    imageVector = Icons.Default.Lock,
                    contentDescription = null,
                    tint = CoralSpark,
                    modifier = Modifier.size(32.dp),
                )
            },
            title = {
                Text(
                    text = promptActionTitle ?: "Account Required",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
            },
            text = {
                Text(
                    text = promptActionMessage ?: "Register your account to unlock this feature.",
                    style = MaterialTheme.typography.bodyMedium,
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        promptActionTitle = null
                        promptActionMessage = null
                        onRequestRegister()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CoralSpark),
                ) {
                    Text("Register Now")
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    promptActionTitle = null
                    promptActionMessage = null
                }) {
                    Text("Continue Exploring")
                }
            },
        )
    }

    val inFullScreenLive = currentTab == GuestTab.LIVE && selectedStreamId != null
    val inChatRoomDetail = currentTab == GuestTab.CHATS && selectedGuestRoomId != null

    Scaffold(
        contentWindowInsets = if (inFullScreenLive) WindowInsets(0, 0, 0, 0) else androidx.compose.material3.ScaffoldDefaults.contentWindowInsets,
        topBar = {
            if (!inFullScreenLive) {
                GuestTopBanner(
                    remainingSeconds = remainingSeconds,
                    onRegister = onRequestRegister,
                    onExit = onExitGuest,
                )
            }
        },
        bottomBar = {
            if (!inFullScreenLive && !inChatRoomDetail) {
                NavigationBar {
                    NavigationBarItem(
                        selected = currentTab == GuestTab.DISCOVER,
                        onClick = { currentTab = GuestTab.DISCOVER },
                        icon = { Icon(Icons.Default.Explore, contentDescription = "Discover") },
                        label = { Text("Discover") },
                        modifier = Modifier.testTag("tab_discover"),
                    )
                    NavigationBarItem(
                        selected = currentTab == GuestTab.LIVE,
                        onClick = { currentTab = GuestTab.LIVE },
                        icon = { Icon(Icons.Outlined.LiveTv, contentDescription = "Live") },
                        label = { Text("Live") },
                        modifier = Modifier.testTag("tab_live"),
                    )
                    NavigationBarItem(
                        selected = currentTab == GuestTab.CHATS,
                        onClick = { currentTab = GuestTab.CHATS },
                        icon = { Icon(Icons.Outlined.ChatBubbleOutline, contentDescription = "Chats") },
                        label = { Text("Chats") },
                        modifier = Modifier.testTag("tab_chats"),
                    )
                    NavigationBarItem(
                        selected = currentTab == GuestTab.PROFILE,
                        onClick = { currentTab = GuestTab.PROFILE },
                        icon = { Icon(Icons.Default.Person, contentDescription = "Profile") },
                        label = { Text("Guest") },
                        modifier = Modifier.testTag("tab_profile"),
                    )
                }
            }
        },
        modifier = modifier.fillMaxSize(),
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            when (currentTab) {
                GuestTab.DISCOVER -> {
                    DiscoverScreen(
                        myProfile = guestProfile,
                        localsState = UiState.Success(sampleLocals),
                        myMatchesState = UiState.Success<List<UserMatch>>(emptyList()),
                        passedUserIds = passedUserIds,
                        userProgress = guestProgress,
                        favoriteLiveStream = sampleStreams.firstOrNull(),
                        matchedBannerProfile = matchedBannerProfile,
                        onConnectUser = { local ->
                            matchedBannerProfile = local
                            promptActionTitle = "Spark Sent to ${local.displayName}!"
                            promptActionMessage = "In Guest Mode, sparks are for preview only. Create your account to start real conversations and video calls with ${local.displayName}!"
                        },
                        onOpenMatchChat = {
                            promptActionTitle = "Register to Chat"
                            promptActionMessage = "Sign up with your account to start 1-on-1 direct messaging and video calls."
                        },
                        onPassUser = { uid ->
                            passedUserIds = (passedUserIds + uid).distinct()
                        },
                        onRewindPass = {
                            if (passedUserIds.isNotEmpty()) {
                                passedUserIds = passedUserIds.dropLast(1)
                            }
                        },
                        onToggleFavorite = { _, _ -> },
                        onOpenFavoriteLive = { stream ->
                            selectedStreamId = stream.id
                            currentTab = GuestTab.LIVE
                        },
                        onOpenChallenges = {
                            promptActionTitle = "Challenges & XP"
                            promptActionMessage = "Register an account to complete daily challenges and earn Spark Coins."
                        },
                        onDismissMatchBanner = { matchedBannerProfile = null },
                        onGoToChats = { currentTab = GuestTab.CHATS },
                        onOpenSupport = onOpenSupport,
                    )
                }

                GuestTab.LIVE -> {
                    val activeStream = sampleStreams.firstOrNull { it.id == selectedStreamId }
                    LiveStreamsScreen(
                        myProfile = guestProfile,
                        liveStreamsState = UiState.Success(sampleStreams),
                        selectedStream = activeStream,
                        commentsState = UiState.Success(sampleComments),
                        userProgress = guestProgress,
                        favoriteLiveStream = sampleStreams.firstOrNull(),
                        isModeratingLive = false,
                        beautyFilterPreset = BeautyFilterPreset.OFF,
                        beautyFilterIntensity = 0.5f,
                        onSelectBeautyFilter = {},
                        onBeautyIntensityChange = {},
                        onSelectStream = { stream -> selectedStreamId = stream?.id },
                        onStartLiveStream = { _, _, _ ->
                            promptActionTitle = "Go Live as Creator"
                            promptActionMessage = "Broadcasting requires a verified account. Register now to go live with beauty filters, stage themes, and 3-minute battles!"
                        },
                        onEndLiveStream = { selectedStreamId = null },
                        onSendComment = { _, _ ->
                            promptActionTitle = "Comment in Live Rooms"
                            promptActionMessage = "Create an account to chat live with streamers and viewers."
                        },
                        onScanCameraFrame = { _, _ -> },
                        onReportStream = { _, _ -> },
                        onToggleFavorite = { _, _ -> },
                        onOpenChallenges = {
                            promptActionTitle = "Challenges & XP"
                            promptActionMessage = "Register to earn Spark Coins and level up Viewer ranks."
                        },
                        onUpdateStageEffects = { _, _, _, _ -> },
                        onTriggerGesture = { _, _ ->
                            promptActionTitle = "Stage Gestures"
                            promptActionMessage = "Register to send interactive floating hearts, claps, and fire reactions on stage."
                        },
                        onRequestJoinCoHost = {
                            promptActionTitle = "Join as Co-Streamer"
                            promptActionMessage = "Co-hosting requires an account with verified camera access. Register to join the split-screen stage!"
                        },
                        onAcceptGuest = { _, _, _ -> },
                        onRemoveGuest = { _, _ -> },
                        onStartBattle = { _, _ ->
                            promptActionTitle = "Live Battles"
                            promptActionMessage = "Register an account to challenge other streamers to 3-minute battles."
                        },
                        onCheerBattle = { _, _ ->
                            promptActionTitle = "Battle Cheering"
                            promptActionMessage = "Register to tap and cheer for streamers during live battles."
                        },
                        onEndBattle = {},
                        onSendGift = { _, _ ->
                            promptActionTitle = "Virtual Gifts"
                            promptActionMessage = "Register an account to gift Spark Roses, Super Sparks, and stage spotlights!"
                        },
                        onOpenSupport = onOpenSupport,
                    )
                }

                GuestTab.CHATS -> {
                    val activeGuestRoom = sampleGlobalRooms.firstOrNull { it.id == selectedGuestRoomId }
                    val activeGuestRoomMessages = if (selectedGuestRoomId == null) {
                        emptyList()
                    } else {
                        sampleGlobalRoomMessages.filter { it.roomId == selectedGuestRoomId }
                    }
                    ChatsScreen(
                        myProfile = guestProfile,
                        matchesState = UiState.Success(emptyList()),
                        selectedMatch = null,
                        messagesState = UiState.Success(emptyList()),
                        chatRoomsState = UiState.Success(sampleGlobalRooms),
                        selectedChatRoom = activeGuestRoom,
                        chatRoomMessagesState = UiState.Success(activeGuestRoomMessages),
                        isModeratingRoomMessage = false,
                        isAdmin = false,
                        videoCallsState = UiState.Success(emptyList()),
                        activeVideoCallMatch = null,
                        beautyFilterPreset = BeautyFilterPreset.OFF,
                        beautyFilterIntensity = 0.5f,
                        onSelectMatch = {},
                        onSendMessage = { _, _ -> },
                        onSelectChatRoom = { room -> selectedGuestRoomId = room?.id },
                        onCreateChatRoom = { _, _, _ ->
                            promptActionTitle = "Create Global Chat Rooms"
                            promptActionMessage = "Create a free account to open your own worldwide chat room and invite anyone!"
                        },
                        onSendChatRoomMessage = { room, _ ->
                            promptActionTitle = "Chat in ${room.title}"
                            promptActionMessage = "Register your NearSpark account to post messages in global rooms and connect worldwide!"
                        },
                        onCloseChatRoom = {},
                        onStartVideoCall = {},
                        onAnswerVideoCall = { _, _ -> },
                        onDeclineVideoCall = {},
                        onToggleVideoCallMedia = { _, _, _, _ -> },
                        onCycleBeautyFilter = {},
                        onEndVideoCall = { _, _ -> },
                        onOpenSupport = onOpenSupport,
                    )
                }

                GuestTab.PROFILE -> {
                    GuestProfileScreen(
                        guestProfile = guestProfile,
                        remainingSeconds = remainingSeconds,
                        onRequestRegister = onRequestRegister,
                        onOpenSupport = onOpenSupport,
                        onExitGuest = onExitGuest,
                    )
                }
            }
        }
    }
}

@Composable
private fun GuestTopBanner(
    remainingSeconds: Int,
    onRegister: () -> Unit,
    onExit: () -> Unit,
) {
    val minutes = remainingSeconds / 60
    val seconds = remainingSeconds % 60
    val timeFormatted = String.format("%02d:%02d", minutes, seconds)
    val isUrgent = remainingSeconds <= 60

    Surface(
        color = if (isUrgent) AlertCrimson else MaterialTheme.colorScheme.primaryContainer,
        modifier = Modifier.fillMaxWidth().statusBarsPadding(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = Icons.Default.HourglassTop,
                    contentDescription = null,
                    tint = if (isUrgent) Color.White else CoralSpark,
                    modifier = Modifier.size(20.dp),
                )
                Column {
                    Text(
                        text = "Guest Preview Pass",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (isUrgent) Color.White else MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                    Text(
                        text = "$timeFormatted remaining",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (isUrgent) Color.White.copy(alpha = 0.9f) else MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f),
                    )
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Button(
                    onClick = onRegister,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isUrgent) Color.White else CoralSpark,
                        contentColor = if (isUrgent) AlertCrimson else Color.White,
                    ),
                    modifier = Modifier.height(34.dp).testTag("guest_banner_register_button"),
                ) {
                    Text(
                        text = "Register",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                    )
                }
                IconButton(onClick = onExit, modifier = Modifier.size(36.dp)) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Exit Guest Mode",
                        tint = if (isUrgent) Color.White else MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun GuestChatsPlaceholder(
    onRequestRegister: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier.fillMaxSize().padding(24.dp),
        contentAlignment = Alignment.Center,
    ) {
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Surface(
                    shape = CircleShape,
                    color = CoralSpark.copy(alpha = 0.15f),
                    modifier = Modifier.size(64.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Outlined.ChatBubbleOutline,
                            contentDescription = null,
                            tint = CoralSpark,
                            modifier = Modifier.size(32.dp),
                        )
                    }
                }
                Text(
                    text = "1-on-1 Messages & Video Calls",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                )
                Text(
                    text = "When you connect with nearby locals on NearSpark, you unlock direct messaging and HD video calls. In Guest Mode, chats are for preview only.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
                Button(
                    onClick = onRequestRegister,
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = CoralSpark),
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                ) {
                    Text("Register Account to Chat")
                }
            }
        }
    }
}

@Composable
private fun GuestProfileScreen(
    guestProfile: UserProfile,
    remainingSeconds: Int,
    onRequestRegister: () -> Unit,
    onOpenSupport: () -> Unit,
    onExitGuest: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val minutes = remainingSeconds / 60
    val seconds = remainingSeconds % 60
    val timeFormatted = String.format("%02d:%02d", minutes, seconds)

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Surface(
            shape = CircleShape,
            color = CoralSpark,
            modifier = Modifier.size(76.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Default.Person,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(42.dp),
                )
            }
        }

        Text(
            text = guestProfile.displayName,
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
        )

        Surface(
            shape = RoundedCornerShape(12.dp),
            color = AmberPending.copy(alpha = 0.2f),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(
                    imageVector = Icons.Default.HourglassTop,
                    contentDescription = null,
                    tint = AmberPending,
                    modifier = Modifier.size(16.dp),
                )
                Text(
                    text = "Guest Pass: $timeFormatted Left",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = AmberPending,
                )
            }
        }

        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)),
            modifier = Modifier.fillMaxWidth().testTag("guest_admin_info_card"),
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    ProfilePhotoAvatar(
                        photoData = "drawable:admin",
                        contentDescription = "NearSpark Community Admin photo",
                        size = 56.dp,
                        cornerRadius = 28.dp,
                        modifier = Modifier
                            .border(2.dp, CoralSpark, CircleShape)
                            .testTag("guest_admin_photo"),
                    )
                    Column {
                        Text(
                            text = "NearSpark Community Admin",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = CoralSpark.copy(alpha = 0.15f),
                            border = BorderStroke(1.dp, CoralSpark),
                        ) {
                            Text(
                                text = "VERIFIED ADMIN • $ADMIN_BOOTSTRAP_EMAIL",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = CoralSpark,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                            )
                        }
                    }
                }
                Text(
                    text = "Questions about registration, profile approval, live rooms, or community safety? Reach out directly to our Admin team anytime.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                )
            }
        }

        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = "About Guest Mode",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = "Guest Mode allows you to preview NearSpark's local discovery and live stream features for 30 minutes. Swipes and interactions during guest mode will not be saved permanently until you register your account.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        Button(
            onClick = onRequestRegister,
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(containerColor = CoralSpark),
            modifier = Modifier.fillMaxWidth().height(52.dp).testTag("guest_profile_register_button"),
        ) {
            Icon(Icons.Default.HowToReg, contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
            Text("Register Account to Save Profile")
        }

        Spacer(modifier = Modifier.height(4.dp))

        OutlinedButton(
            onClick = onOpenSupport,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("guest_contact_admin_button"),
        ) {
            Icon(Icons.Default.SupportAgent, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text("Contact Admin")
        }

        OutlinedButton(
            onClick = onExitGuest,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth().height(48.dp),
        ) {
            Text("Exit Guest Mode")
        }
    }
}
