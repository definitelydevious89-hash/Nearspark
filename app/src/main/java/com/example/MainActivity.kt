package com.example

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.ChatBubble
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.LiveTv
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp

import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.credentials.CredentialManager
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.example.auth.authStateFlow
import com.example.auth.signOutUser
import com.example.core.configureAppCheck
import com.example.data.ai.ModerationAiRepository
import com.example.data.model.AccountStatus
import com.example.data.model.ADMIN_BOOTSTRAP_EMAIL
import com.example.data.model.ChatRoom
import com.example.data.model.LiveStream
import com.example.data.model.SupportMessage
import com.example.data.model.SupportThread
import com.example.data.model.SupportThreadStatus
import com.example.data.model.UserMatch
import com.example.data.model.VideoCallStatus
import com.example.data.repository.NearSparkRepository
import com.example.ui.components.BeautyFilterPreset
import com.example.ui.components.ChallengesAndRewardsSheet
import com.example.ui.components.ContactAdminSheet
import com.example.ui.components.EmptyStateCard
import com.example.ui.screens.AdminConsoleScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.ChatsScreen
import com.example.ui.screens.DiscoverScreen
import com.example.ui.screens.GuestShell
import com.example.ui.screens.LiveStreamsScreen
import com.example.ui.screens.PendingApprovalGateScreen
import com.example.ui.screens.ProfileTabScreen
import com.example.ui.screens.RegistrationFormScreen
import com.example.ui.theme.CoralSpark
import com.example.ui.theme.NearSparkTheme
import com.example.ui.viewmodel.NearSparkViewModel
import com.example.ui.viewmodel.UiState
import com.example.util.canPostLiveNotifications
import com.example.util.notifyFavoriteCreatorLive
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

private enum class AppTab(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String,
) {
    DISCOVER("Discover", Icons.Filled.Explore, Icons.Outlined.Explore, "nav_discover"),
    CHATS("Chats", Icons.Filled.ChatBubble, Icons.Outlined.ChatBubbleOutline, "nav_chats"),
    LIVE("Live", Icons.Filled.LiveTv, Icons.Outlined.LiveTv, "nav_live"),
    PROFILE("Profile", Icons.Filled.Person, Icons.Outlined.Person, "nav_profile"),
    ADMIN("Admin", Icons.Filled.AdminPanelSettings, Icons.Outlined.AdminPanelSettings, "nav_admin"),
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Step 1: Configure App Check with launch intent before setContent, ViewModels, or Firebase ops
        configureAppCheck(this, intent)

        enableEdgeToEdge()
        setContent {
            NearSparkTheme {
                NearSparkRoot()
            }
        }
    }
}

@Composable
fun NearSparkRoot(auth: FirebaseAuth = Firebase.auth) {
    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)
    val user = currentUser
    var isGuestMode by rememberSaveable { mutableStateOf(false) }

    if (user == null) {
        if (isGuestMode) {
            var showGuestSupport by rememberSaveable { mutableStateOf(false) }
            var guestSupportThread by remember { mutableStateOf<SupportThread?>(null) }
            var guestSupportMessages by remember { mutableStateOf<List<SupportMessage>>(emptyList()) }

            if (showGuestSupport) {
                ContactAdminSheet(
                    supportThreadState = UiState.Success(guestSupportThread),
                    supportMessagesState = UiState.Success(guestSupportMessages),
                    defaultUserName = "Guest Explorer",
                    onSendMessage = { _, userName, subject, text ->
                        val threadId = guestSupportThread?.id ?: "guest_support_thread"
                        val nowCount = guestSupportMessages.size + 1
                        val userMsg = SupportMessage(
                            id = "guest_msg_$nowCount",
                            threadId = threadId,
                            senderId = "guest_temp_user",
                            senderName = userName,
                            fromAdmin = false,
                            text = "[$subject] $text",
                        )
                        val ackMsg = SupportMessage(
                            id = "guest_ack_$nowCount",
                            threadId = threadId,
                            senderId = "admin_bootstrap",
                            senderName = "NearSpark Admin",
                            fromAdmin = true,
                            text = "Thanks for reaching out to NearSpark Admin ($ADMIN_BOOTSTRAP_EMAIL)! Create or sign into your account to sync this ticket live and receive direct replies.",
                        )
                        guestSupportThread = SupportThread(
                            id = threadId,
                            userId = "guest_temp_user",
                            userName = userName,
                            userEmail = "guest@nearspark.app",
                            subject = subject,
                            lastMessage = text,
                            status = SupportThreadStatus.OPEN.wireValue,
                        )
                        guestSupportMessages = guestSupportMessages + userMsg + ackMsg
                    },
                    onDismiss = { showGuestSupport = false },
                )
            }

            GuestShell(
                onExitGuest = { isGuestMode = false },
                onRequestRegister = { isGuestMode = false },
                onOpenSupport = { showGuestSupport = true },
            )
        } else {
            AuthScreen(
                onAuthSuccess = {},
                onExploreAsGuest = { isGuestMode = true },
            )
        }
    } else {
        key(user.uid) {
            val viewModel: NearSparkViewModel = viewModel(
                key = user.uid,
                factory = viewModelFactory {
                    initializer {
                        val app = checkNotNull(this[APPLICATION_KEY]) {
                            "APPLICATION_KEY missing from CreationExtras"
                        }
                        val databaseId = app.getString(R.string.firestore_database_id)
                        val db = FirebaseFirestore.getInstance(databaseId)
                        NearSparkViewModel(
                            repository = NearSparkRepository(db, auth),
                            aiRepository = ModerationAiRepository(),
                            currentUserId = user.uid,
                            currentUserEmail = user.email,
                            isEmailVerified = user.isEmailVerified,
                        )
                    }
                }
            )
            NearSparkAuthenticatedShell(viewModel = viewModel)
        }
    }
}

@Composable
private fun NearSparkAuthenticatedShell(viewModel: NearSparkViewModel) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val myProfileState by viewModel.myProfileState.collectAsStateWithLifecycle()
    val approvedLocalsState by viewModel.approvedLocalsState.collectAsStateWithLifecycle()
    val myMatchesState by viewModel.myMatchesState.collectAsStateWithLifecycle()
    val liveStreamsState by viewModel.liveStreamsState.collectAsStateWithLifecycle()
    val myProgressState by viewModel.myProgressState.collectAsStateWithLifecycle()
    val myVideoCallsState by viewModel.myVideoCallsState.collectAsStateWithLifecycle()
    val activeVideoCallMatch by viewModel.activeVideoCallMatch.collectAsStateWithLifecycle()
    val adminUsersState by viewModel.adminUsersState.collectAsStateWithLifecycle()
    val adminAlertsState by viewModel.adminAlertsState.collectAsStateWithLifecycle()
    val adminLiveStreamsState by viewModel.adminLiveStreamsState.collectAsStateWithLifecycle()
    val adminMatchesState by viewModel.adminMatchesState.collectAsStateWithLifecycle()
    val adminStreamCommentsState by viewModel.adminStreamCommentsState.collectAsStateWithLifecycle()
    val adminMatchMessagesState by viewModel.adminMatchMessagesState.collectAsStateWithLifecycle()
    val mySupportThreadState by viewModel.mySupportThreadState.collectAsStateWithLifecycle()
    val mySupportMessagesState by viewModel.mySupportMessagesState.collectAsStateWithLifecycle()
    val adminSupportThreadsState by viewModel.adminSupportThreadsState.collectAsStateWithLifecycle()
    val adminSupportMessagesState by viewModel.adminSupportMessagesState.collectAsStateWithLifecycle()
    val adminChatRoomsState by viewModel.adminChatRoomsState.collectAsStateWithLifecycle()
    val adminChatRoomMessagesState by viewModel.adminChatRoomMessagesState.collectAsStateWithLifecycle()
    val activeMessagesState by viewModel.activeMatchMessagesState.collectAsStateWithLifecycle()
    val openChatRoomsState by viewModel.openChatRoomsState.collectAsStateWithLifecycle()
    val activeChatRoomMessagesState by viewModel.activeChatRoomMessagesState.collectAsStateWithLifecycle()
    val isModeratingRoomMessage by viewModel.isModeratingRoomMessage.collectAsStateWithLifecycle()
    val activeCommentsState by viewModel.activeStreamCommentsState.collectAsStateWithLifecycle()
    val photoCheckState by viewModel.photoCheckState.collectAsStateWithLifecycle()
    val actionMessage by viewModel.actionMessage.collectAsStateWithLifecycle()
    val isSavingProfile by viewModel.isSavingProfile.collectAsStateWithLifecycle()
    val isModeratingLive by viewModel.isModeratingLive.collectAsStateWithLifecycle()
    val passedUserIds by viewModel.passedUserIds.collectAsStateWithLifecycle()
    val latestMatchBanner by viewModel.latestMatchBanner.collectAsStateWithLifecycle()
    val beautyFilterPreset by viewModel.beautyFilterPreset.collectAsStateWithLifecycle()
    val beautyFilterIntensity by viewModel.beautyFilterIntensity.collectAsStateWithLifecycle()

    var currentTab by remember { mutableStateOf(AppTab.DISCOVER) }
    var isEditingProfile by remember { mutableStateOf(false) }
    var showAdminFromGate by remember { mutableStateOf(false) }
    var hasAutoOpenedAdmin by remember { mutableStateOf(false) }
    var hasSeededGlobalRooms by remember { mutableStateOf(false) }
    var showSupportSheet by remember { mutableStateOf(false) }
    var showChallengesSheet by remember { mutableStateOf(false) }
    var selectedMatch by remember { mutableStateOf<UserMatch?>(null) }
    var selectedChatRoomId by remember { mutableStateOf<String?>(null) }
    var selectedStreamId by remember { mutableStateOf<String?>(null) }
    var adminSelectedStreamId by remember { mutableStateOf<String?>(null) }
    var adminSelectedMatchId by remember { mutableStateOf<String?>(null) }
    var adminSelectedSupportId by remember { mutableStateOf<String?>(null) }
    var adminSelectedChatRoomId by remember { mutableStateOf<String?>(null) }

    val hasRegisteredProfile = (myProfileState as? UiState.Success)?.data != null
    val lifecycleOwner = LocalLifecycleOwner.current

    DisposableEffect(lifecycleOwner, hasRegisteredProfile) {
        if (!hasRegisteredProfile) {
            onDispose {}
        } else {
            val observer = LifecycleEventObserver { _, event ->
                when (event) {
                    Lifecycle.Event.ON_START, Lifecycle.Event.ON_RESUME -> viewModel.setOnlinePresence(true)
                    Lifecycle.Event.ON_STOP -> viewModel.setOnlinePresence(false)
                    else -> Unit
                }
            }
            lifecycleOwner.lifecycle.addObserver(observer)
            if (lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) {
                viewModel.setOnlinePresence(true)
            }
            onDispose {
                lifecycleOwner.lifecycle.removeObserver(observer)
            }
        }
    }

    LaunchedEffect(hasRegisteredProfile) {
        if (!hasRegisteredProfile) return@LaunchedEffect
        while (true) {
            delay(60_000L)
            viewModel.setOnlinePresence(true)
        }
    }

    LaunchedEffect(viewModel.isAdmin, myProfileState) {
        val loaded = myProfileState as? UiState.Success
        if (viewModel.isAdmin && loaded != null && loaded.data == null && !hasAutoOpenedAdmin) {
            hasAutoOpenedAdmin = true
            showAdminFromGate = true
        }
        val profile = loaded?.data
        if (!hasSeededGlobalRooms && (viewModel.isAdmin || profile?.accountStatus == AccountStatus.APPROVED)) {
            hasSeededGlobalRooms = true
            val seedAuthor = profile?.displayName?.takeIf { it.isNotBlank() } ?: "NearSpark Community"
            viewModel.ensureGlobalChatRoomsSeeded(seedAuthor)
        }
    }

    var notificationsEnabled by remember { mutableStateOf(canPostLiveNotifications(context)) }
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
        onResult = { granted ->
            notificationsEnabled = granted || canPostLiveNotifications(context)
        }
    )

    val userProgress = (myProgressState as? UiState.Success)?.data
    val favoriteIds = remember(userProgress) { userProgress?.favoriteHostIds?.toSet().orEmpty() }
    val favoriteLiveStream = remember(liveStreamsState, favoriteIds) {
        (liveStreamsState as? UiState.Success)?.data?.firstOrNull { it.hostId in favoriteIds }
    }
    val approvedLocalsList = remember(approvedLocalsState) {
        (approvedLocalsState as? UiState.Success)?.data.orEmpty()
    }
    val notifiedStreamIds = remember { mutableSetOf<String>() }

    LaunchedEffect(liveStreamsState, favoriteIds, notificationsEnabled) {
        if (!notificationsEnabled || favoriteIds.isEmpty()) return@LaunchedEffect
        val streams = (liveStreamsState as? UiState.Success)?.data.orEmpty()
        streams.forEach { stream ->
            if (stream.hostId in favoriteIds &&
                stream.hostId != viewModel.currentUserId &&
                stream.id !in notifiedStreamIds
            ) {
                notifiedStreamIds.add(stream.id)
                notifyFavoriteCreatorLive(context, stream)
            }
        }
    }

    if (showChallengesSheet) {
        ChallengesAndRewardsSheet(
            progress = userProgress,
            notificationsEnabled = notificationsEnabled,
            onRequestNotificationPermission = {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                } else {
                    notificationsEnabled = canPostLiveNotifications(context)
                }
            },
            onClaimChallenge = { challenge -> viewModel.claimChallengeReward(challenge) },
            onDismiss = { showChallengesSheet = false },
        )
    }

    if (showSupportSheet) {
        val myLoadedProfile = (myProfileState as? UiState.Success)?.data
        val resolvedAdminPhoto = if (viewModel.isAdmin && !myLoadedProfile?.photoData.isNullOrBlank()) {
            myLoadedProfile!!.photoData
        } else {
            "drawable:admin"
        }
        val defaultName = myLoadedProfile?.displayName?.takeIf { it.isNotBlank() }
            ?: viewModel.currentUserEmail?.substringBefore("@").orEmpty().ifBlank { "NearSpark User" }
        ContactAdminSheet(
            supportThreadState = mySupportThreadState,
            supportMessagesState = mySupportMessagesState,
            defaultUserName = defaultName,
            onSendMessage = { thread, userName, subject, text ->
                viewModel.sendMessageToAdmin(thread, userName, subject, text)
            },
            onDismiss = { showSupportSheet = false },
            adminPhotoData = resolvedAdminPhoto,
        )
    }

    LaunchedEffect(actionMessage) {
        val msg = actionMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearActionMessage()
        }
    }

    val credentialManager = remember(context) { CredentialManager.create(context) }

    val performSignOut: () -> Unit = {
        viewModel.closeVideoCallOverlay()
        selectedMatch = null
        selectedChatRoomId = null
        selectedStreamId = null
        viewModel.selectMatch(null)
        viewModel.selectChatRoom(null)
        viewModel.selectStream(null)
        viewModel.selectAdminInspectStream(null)
        viewModel.selectAdminInspectMatch(null)
        viewModel.selectAdminInspectSupportThread(null)
        adminSelectedChatRoomId = null
        viewModel.selectAdminInspectChatRoom(null)
        scope.launch {
            withContext(NonCancellable) {
                viewModel.markOfflineNow()
                signOutUser(scope = scope, credentialManager = credentialManager)
            }
        }
    }

    val pendingCount = when (val s = adminUsersState) {
        is UiState.Success -> s.data.count { it.accountStatus == AccountStatus.PENDING }
        else -> 0
    } + when (val a = adminAlertsState) {
        is UiState.Success -> a.data.count { !it.resolved }
        else -> 0
    } + when (val st = adminSupportThreadsState) {
        is UiState.Success -> st.data.count { it.threadStatus == SupportThreadStatus.OPEN }
        else -> 0
    }

    val incomingVideoCallCount = when (val vc = myVideoCallsState) {
        is UiState.Success -> vc.data.count {
            it.callStatus == VideoCallStatus.RINGING && it.callerId != viewModel.currentUserId
        }
        else -> 0
    }

    val selectedChatRoom: ChatRoom? = remember(openChatRoomsState, selectedChatRoomId) {
        val id = selectedChatRoomId ?: return@remember null
        when (val r = openChatRoomsState) {
            is UiState.Success -> r.data.firstOrNull { it.id == id }
            else -> null
        }
    }

    val liveSelectedStream: LiveStream? = remember(liveStreamsState, selectedStreamId) {
        val id = selectedStreamId ?: return@remember null
        when (val s = liveStreamsState) {
            is UiState.Success -> s.data.firstOrNull { it.id == id }
            else -> null
        }
    }

    val adminSelectedStream: LiveStream? = remember(adminLiveStreamsState, adminSelectedStreamId) {
        val id = adminSelectedStreamId ?: return@remember null
        when (val s = adminLiveStreamsState) {
            is UiState.Success -> s.data.firstOrNull { it.id == id }
            else -> null
        }
    }

    val adminSelectedMatch: UserMatch? = remember(adminMatchesState, adminSelectedMatchId) {
        val id = adminSelectedMatchId ?: return@remember null
        when (val m = adminMatchesState) {
            is UiState.Success -> m.data.firstOrNull { it.id == id }
            else -> null
        }
    }

    val adminSelectedSupportThread: SupportThread? = remember(adminSupportThreadsState, adminSelectedSupportId) {
        val id = adminSelectedSupportId ?: return@remember null
        when (val t = adminSupportThreadsState) {
            is UiState.Success -> t.data.firstOrNull { it.id == id || it.userId == id }
            else -> null
        }
    }

    val adminSelectedChatRoom: ChatRoom? = remember(adminChatRoomsState, adminSelectedChatRoomId) {
        val id = adminSelectedChatRoomId ?: return@remember null
        when (val r = adminChatRoomsState) {
            is UiState.Success -> r.data.firstOrNull { it.id == id }
            else -> null
        }
    }

    val inFullScreenStage = (activeVideoCallMatch != null && currentTab == AppTab.CHATS) ||
        (liveSelectedStream != null && currentTab == AppTab.LIVE)

    Scaffold(
        contentWindowInsets = if (inFullScreenStage) WindowInsets(0, 0, 0, 0) else WindowInsets.safeDrawing,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        bottomBar = {
            val profile = (myProfileState as? UiState.Success)?.data
            if (profile != null && profile.accountStatus == AccountStatus.APPROVED && !isEditingProfile && !inFullScreenStage) {
                BoxWithConstraints {
                    if (maxWidth < 600.dp) {
                        val tabs = buildTabs(viewModel.isAdmin)
                        NavigationBar {
                            tabs.forEach { tab ->
                                val selected = currentTab == tab
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { currentTab = tab },
                                    icon = {
                                        TabIconWithBadge(
                                            tab = tab,
                                            selected = selected,
                                            badgeCount = when (tab) {
                                                AppTab.ADMIN -> pendingCount
                                                AppTab.CHATS -> incomingVideoCallCount
                                                else -> 0
                                            },
                                        )
                                    },
                                    label = { Text(tab.label) },
                                    modifier = Modifier.testTag(tab.testTag),
                                )
                            }
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            when (val profileState = myProfileState) {
                UiState.Loading -> {
                    CircularProgressIndicator(
                        color = CoralSpark,
                        modifier = Modifier.align(Alignment.Center),
                    )
                }
                is UiState.Error -> {
                    Column(
                        modifier = Modifier.padding(24.dp).align(Alignment.Center),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        EmptyStateCard(
                            icon = Icons.Default.Person,
                            title = "Could not load your account",
                            subtitle = profileState.message,
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        OutlinedButton(
                            onClick = performSignOut,
                            modifier = Modifier.fillMaxWidth().testTag("error_sign_out_button"),
                        ) {
                            Text("Sign Out & Sign In Again")
                        }
                    }
                }
                is UiState.Success -> {
                    val myProfile = profileState.data
                    when {
                        showAdminFromGate && viewModel.isAdmin -> {
                            BackHandler { showAdminFromGate = false }
                            AdminConsoleScreen(
                                allUsersState = adminUsersState,
                                alertsState = adminAlertsState,
                                allStreamsState = adminLiveStreamsState,
                                allMatchesState = adminMatchesState,
                                supportThreadsState = adminSupportThreadsState,
                                selectedStream = adminSelectedStream,
                                selectedStreamCommentsState = adminStreamCommentsState,
                                selectedMatch = adminSelectedMatch,
                                selectedMatchMessagesState = adminMatchMessagesState,
                                selectedSupportThread = adminSelectedSupportThread,
                                selectedSupportMessagesState = adminSupportMessagesState,
                                onSelectStream = { stream ->
                                    adminSelectedStreamId = stream?.id
                                    viewModel.selectAdminInspectStream(stream?.id)
                                },
                                onSelectMatch = { match ->
                                    adminSelectedMatchId = match?.id
                                    viewModel.selectAdminInspectMatch(match?.id)
                                },
                                onSelectSupportThread = { thread ->
                                    val id = thread?.userId?.ifBlank { thread.id }
                                    adminSelectedSupportId = id
                                    viewModel.selectAdminInspectSupportThread(id)
                                },
                                onApproveUser = { viewModel.adminApproveUser(it) },
                                onRejectUser = { uid, reason -> viewModel.adminRejectUser(uid, reason) },
                                onEndStream = { viewModel.endLiveStream(it) },
                                onResolveAlert = { viewModel.adminResolveAlert(it) },
                                onReplySupportThread = { thread, text ->
                                    viewModel.adminReplyToSupportThread(thread, text)
                                },
                                onUpdateSupportThreadStatus = { threadId, status ->
                                    viewModel.adminUpdateSupportThreadStatus(threadId, status)
                                },
                                allChatRoomsState = adminChatRoomsState,
                                selectedChatRoom = adminSelectedChatRoom,
                                selectedChatRoomMessagesState = adminChatRoomMessagesState,
                                onSelectChatRoom = { room ->
                                    adminSelectedChatRoomId = room?.id
                                    viewModel.selectAdminInspectChatRoom(room?.id)
                                },
                                onCreateChatRoom = { title, topic, description ->
                                    viewModel.createChatRoom(myProfile, title, topic, description) { createdId ->
                                        adminSelectedChatRoomId = createdId
                                        viewModel.selectAdminInspectChatRoom(createdId)
                                    }
                                },
                                onCloseChatRoom = { viewModel.closeChatRoom(it) },
                                onReopenChatRoom = { viewModel.adminReopenChatRoom(it) },
                                onDeleteChatRoomMessage = { roomId, msgId ->
                                    viewModel.adminDeleteChatRoomMessage(roomId, msgId)
                                },
                                onSendChatRoomMessage = { room, text ->
                                    val name = myProfile?.displayName?.ifBlank { "NearSpark Admin" } ?: "NearSpark Admin"
                                    val photo = myProfile?.photoData?.ifBlank { "drawable:admin" } ?: "drawable:admin"
                                    viewModel.adminSendChatRoomMessage(room, name, photo, text)
                                },
                                onExitConsole = { showAdminFromGate = false },
                                onSignOut = performSignOut,
                                adminPhotoData = myProfile?.photoData?.ifBlank { "drawable:admin" } ?: "drawable:admin",
                            )
                        }
                        myProfile == null || isEditingProfile -> {
                            if (isEditingProfile && myProfile != null) {
                                BackHandler {
                                    isEditingProfile = false
                                    viewModel.resetPhotoCheck()
                                }
                            }
                            RegistrationFormScreen(
                                existingProfile = myProfile,
                                photoCheckState = photoCheckState,
                                isSaving = isSavingProfile,
                                isAdmin = viewModel.isAdmin,
                                onOpenSupport = { showSupportSheet = true },
                                onPhotoSelected = { bmp, uri -> viewModel.screenPhotoForNudity(bmp, uri) },
                                onSubmit = { name, ageText, city, bio, interests, photoData, verdict, lat, lon ->
                                    viewModel.submitRegistration(
                                        existingProfile = myProfile,
                                        displayName = name,
                                        ageText = ageText,
                                        city = city,
                                        bio = bio,
                                        interests = interests,
                                        photoData = photoData,
                                        aiPhotoVerdict = verdict,
                                        latitude = lat,
                                        longitude = lon,
                                        onSubmitted = {
                                            isEditingProfile = false
                                            viewModel.resetPhotoCheck()
                                        },
                                    )
                                },
                                onOpenAdminConsole = { showAdminFromGate = true },
                                onSignOut = performSignOut,
                            )
                        }
                        myProfile.accountStatus != AccountStatus.APPROVED -> {
                            PendingApprovalGateScreen(
                                profile = myProfile,
                                isAdmin = viewModel.isAdmin,
                                onOpenSupport = { showSupportSheet = true },
                                onEditProfile = { isEditingProfile = true },
                                onOpenAdminConsole = { showAdminFromGate = true },
                                onSignOut = performSignOut,
                            )
                        }
                        else -> {
                            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                                val useRail = maxWidth >= 600.dp
                                Row(modifier = Modifier.fillMaxSize()) {
                                    if (useRail && !inFullScreenStage) {
                                        NavigationRail {
                                            buildTabs(viewModel.isAdmin).forEach { tab ->
                                                val selected = currentTab == tab
                                                NavigationRailItem(
                                                    selected = selected,
                                                    onClick = { currentTab = tab },
                                                    icon = {
                                                        TabIconWithBadge(
                                                            tab = tab,
                                                            selected = selected,
                                                            badgeCount = when (tab) {
                                                                AppTab.ADMIN -> pendingCount
                                                                AppTab.CHATS -> incomingVideoCallCount
                                                                else -> 0
                                                            },
                                                        )
                                                    },
                                                    label = { Text(tab.label) },
                                                    modifier = Modifier.testTag(tab.testTag),
                                                )
                                            }
                                        }
                                    }

                                    Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                                        when (currentTab) {
                                            AppTab.DISCOVER -> DiscoverScreen(
                                                myProfile = myProfile,
                                                localsState = approvedLocalsState,
                                                myMatchesState = myMatchesState,
                                                passedUserIds = passedUserIds,
                                                userProgress = userProgress,
                                                favoriteLiveStream = favoriteLiveStream,
                                                matchedBannerProfile = latestMatchBanner,
                                                onConnectUser = { target -> viewModel.sparkLocalUser(myProfile, target) },
                                                onOpenMatchChat = { match ->
                                                    selectedMatch = match
                                                    viewModel.selectMatch(match.id)
                                                    currentTab = AppTab.CHATS
                                                },
                                                onPassUser = { uid -> viewModel.passLocalUser(uid) },
                                                onRewindPass = { viewModel.rewindLastPass() },
                                                onToggleFavorite = { hostId, hostName ->
                                                    viewModel.toggleFavoriteCreator(hostId, hostName)
                                                },
                                                onOpenFavoriteLive = { stream ->
                                                    selectedStreamId = stream.id
                                                    viewModel.selectStream(stream.id)
                                                    currentTab = AppTab.LIVE
                                                },
                                                onOpenChallenges = { showChallengesSheet = true },
                                                onDismissMatchBanner = { viewModel.dismissMatchBanner() },
                                                onGoToChats = { currentTab = AppTab.CHATS },
                                                onOpenSupport = { showSupportSheet = true },
                                            )
                                            AppTab.CHATS -> ChatsScreen(
                                                myProfile = myProfile,
                                                matchesState = myMatchesState,
                                                selectedMatch = selectedMatch,
                                                messagesState = activeMessagesState,
                                                chatRoomsState = openChatRoomsState,
                                                selectedChatRoom = selectedChatRoom,
                                                chatRoomMessagesState = activeChatRoomMessagesState,
                                                isModeratingRoomMessage = isModeratingRoomMessage,
                                                isAdmin = viewModel.isAdmin,
                                                videoCallsState = myVideoCallsState,
                                                activeVideoCallMatch = activeVideoCallMatch,
                                                beautyFilterPreset = beautyFilterPreset,
                                                beautyFilterIntensity = beautyFilterIntensity,
                                                onSelectMatch = { match ->
                                                    selectedMatch = match
                                                    viewModel.selectMatch(match?.id)
                                                },
                                                onSendMessage = { match, text ->
                                                    viewModel.sendChatMessage(match, myProfile, text)
                                                },
                                                onSelectChatRoom = { room ->
                                                    selectedChatRoomId = room?.id
                                                    viewModel.selectChatRoom(room?.id)
                                                },
                                                onCreateChatRoom = { title, topic, description ->
                                                    viewModel.createChatRoom(myProfile, title, topic, description) { createdId ->
                                                        selectedChatRoomId = createdId
                                                    }
                                                },
                                                onSendChatRoomMessage = { room, text ->
                                                    viewModel.sendModeratedChatRoomMessage(room, myProfile, text)
                                                },
                                                onCloseChatRoom = { roomId ->
                                                    viewModel.closeChatRoom(roomId) {
                                                        selectedChatRoomId = null
                                                    }
                                                },
                                                onStartVideoCall = { match ->
                                                    viewModel.startOrJoinVideoCall(match, myProfile)
                                                },
                                                onAnswerVideoCall = { match, session ->
                                                    viewModel.answerIncomingVideoCall(match, session)
                                                },
                                                onDeclineVideoCall = { session ->
                                                    viewModel.endVideoCall(
                                                        session.matchId,
                                                        session.callerId == myProfile.userId,
                                                    )
                                                },
                                                onToggleVideoCallMedia = { matchId, isCaller, cam, mic ->
                                                    viewModel.updateVideoCallMedia(matchId, isCaller, cam, mic)
                                                },
                                                onCycleBeautyFilter = {
                                                    val all = BeautyFilterPreset.entries
                                                    val next = all[(all.indexOf(beautyFilterPreset) + 1) % all.size]
                                                    viewModel.setBeautyFilterPreset(next)
                                                },
                                                onEndVideoCall = { matchId, isCaller ->
                                                    viewModel.endVideoCall(matchId, isCaller)
                                                },
                                                onOpenSupport = { showSupportSheet = true },
                                            )
                                            AppTab.LIVE -> LiveStreamsScreen(
                                                myProfile = myProfile,
                                                liveStreamsState = liveStreamsState,
                                                selectedStream = liveSelectedStream,
                                                commentsState = activeCommentsState,
                                                userProgress = userProgress,
                                                favoriteLiveStream = favoriteLiveStream,
                                                isModeratingLive = isModeratingLive,
                                                beautyFilterPreset = beautyFilterPreset,
                                                beautyFilterIntensity = beautyFilterIntensity,
                                                onSelectBeautyFilter = { viewModel.setBeautyFilterPreset(it) },
                                                onBeautyIntensityChange = { viewModel.setBeautyFilterIntensity(it) },
                                                onSelectStream = { stream ->
                                                    selectedStreamId = stream?.id
                                                    viewModel.selectStream(stream?.id)
                                                },
                                                onStartLiveStream = { title, bg, spotlight ->
                                                    viewModel.startLiveStream(myProfile, title, bg, spotlight) { createdId ->
                                                        selectedStreamId = createdId
                                                    }
                                                },
                                                onEndLiveStream = { streamId ->
                                                    viewModel.endLiveStream(streamId) {
                                                        selectedStreamId = null
                                                    }
                                                },
                                                onSendComment = { stream, text ->
                                                    viewModel.sendModeratedLiveComment(stream, myProfile.displayName, text)
                                                },
                                                onScanCameraFrame = { stream, bmp ->
                                                    viewModel.scanLiveCameraFrame(stream, bmp)
                                                },
                                                onReportStream = { stream, reason ->
                                                    viewModel.reportLiveStream(stream, reason)
                                                },
                                                onToggleFavorite = { hostId, hostName ->
                                                    viewModel.toggleFavoriteCreator(hostId, hostName)
                                                },
                                                onOpenChallenges = { showChallengesSheet = true },
                                                onUpdateStageEffects = { streamId, spotlight, bg, beauty ->
                                                    viewModel.updateLiveStageEffects(streamId, spotlight, bg, beauty)
                                                },
                                                onTriggerGesture = { stream, gesture ->
                                                    viewModel.triggerLiveGesture(stream, gesture, myProfile.displayName)
                                                },
                                                onRequestJoinCoHost = { stream ->
                                                    viewModel.requestJoinCoHost(stream, myProfile.displayName)
                                                },
                                                onAcceptGuest = { stream, guestId, guestName ->
                                                    viewModel.acceptGuestCoHost(stream, guestId, guestName)
                                                },
                                                onRemoveGuest = { stream, guestId ->
                                                    viewModel.removeGuestOrPending(stream, guestId)
                                                },
                                                onStartBattle = { stream, opponentName ->
                                                    viewModel.startLiveBattle(stream, opponentName)
                                                },
                                                onCheerBattle = { stream, cheerHost ->
                                                    viewModel.cheerBattleSide(stream, cheerHost)
                                                },
                                                onEndBattle = { stream ->
                                                    viewModel.endLiveBattle(stream)
                                                },
                                                onSendGift = { stream, gift ->
                                                    viewModel.sendVirtualGift(stream, myProfile.displayName, gift)
                                                },
                                                onOpenSupport = { showSupportSheet = true },
                                            )
                                            AppTab.PROFILE -> ProfileTabScreen(
                                                profile = myProfile,
                                                email = viewModel.currentUserEmail,
                                                isAdmin = viewModel.isAdmin,
                                                userProgress = userProgress,
                                                approvedLocals = approvedLocalsList,
                                                onToggleFavorite = { hostId, hostName ->
                                                    viewModel.toggleFavoriteCreator(hostId, hostName)
                                                },
                                                onOpenChallenges = { showChallengesSheet = true },
                                                onOpenSupport = { showSupportSheet = true },
                                                onEditProfile = { isEditingProfile = true },
                                                onSignOut = performSignOut,
                                                onOpenAdminConsole = { currentTab = AppTab.ADMIN },
                                            )
                                            AppTab.ADMIN -> AdminConsoleScreen(
                                                allUsersState = adminUsersState,
                                                alertsState = adminAlertsState,
                                                allStreamsState = adminLiveStreamsState,
                                                allMatchesState = adminMatchesState,
                                                supportThreadsState = adminSupportThreadsState,
                                                selectedStream = adminSelectedStream,
                                                selectedStreamCommentsState = adminStreamCommentsState,
                                                selectedMatch = adminSelectedMatch,
                                                selectedMatchMessagesState = adminMatchMessagesState,
                                                selectedSupportThread = adminSelectedSupportThread,
                                                selectedSupportMessagesState = adminSupportMessagesState,
                                                onSelectStream = { stream ->
                                                    adminSelectedStreamId = stream?.id
                                                    viewModel.selectAdminInspectStream(stream?.id)
                                                },
                                                onSelectMatch = { match ->
                                                    adminSelectedMatchId = match?.id
                                                    viewModel.selectAdminInspectMatch(match?.id)
                                                },
                                                onSelectSupportThread = { thread ->
                                                    val id = thread?.userId?.ifBlank { thread.id }
                                                    adminSelectedSupportId = id
                                                    viewModel.selectAdminInspectSupportThread(id)
                                                },
                                                onApproveUser = { viewModel.adminApproveUser(it) },
                                                onRejectUser = { uid, reason -> viewModel.adminRejectUser(uid, reason) },
                                                onEndStream = { viewModel.endLiveStream(it) },
                                                onResolveAlert = { viewModel.adminResolveAlert(it) },
                                                onReplySupportThread = { thread, text ->
                                                    viewModel.adminReplyToSupportThread(thread, text)
                                                },
                                                onUpdateSupportThreadStatus = { threadId, status ->
                                                    viewModel.adminUpdateSupportThreadStatus(threadId, status)
                                                },
                                                allChatRoomsState = adminChatRoomsState,
                                                selectedChatRoom = adminSelectedChatRoom,
                                                selectedChatRoomMessagesState = adminChatRoomMessagesState,
                                                onSelectChatRoom = { room ->
                                                    adminSelectedChatRoomId = room?.id
                                                    viewModel.selectAdminInspectChatRoom(room?.id)
                                                },
                                                onCreateChatRoom = { title, topic, description ->
                                                    viewModel.createChatRoom(myProfile, title, topic, description) { createdId ->
                                                        adminSelectedChatRoomId = createdId
                                                        viewModel.selectAdminInspectChatRoom(createdId)
                                                    }
                                                },
                                                onCloseChatRoom = { viewModel.closeChatRoom(it) },
                                                onReopenChatRoom = { viewModel.adminReopenChatRoom(it) },
                                                onDeleteChatRoomMessage = { roomId, msgId ->
                                                    viewModel.adminDeleteChatRoomMessage(roomId, msgId)
                                                },
                                                onSendChatRoomMessage = { room, text ->
                                                    val name = myProfile.displayName.ifBlank { "NearSpark Admin" }
                                                    val photo = myProfile.photoData.ifBlank { "drawable:admin" }
                                                    viewModel.adminSendChatRoomMessage(room, name, photo, text)
                                                },
                                                adminPhotoData = myProfile.photoData.ifBlank { "drawable:admin" },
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

private fun buildTabs(isAdmin: Boolean): List<AppTab> = buildList {
    add(AppTab.DISCOVER)
    add(AppTab.CHATS)
    add(AppTab.LIVE)
    add(AppTab.PROFILE)
    if (isAdmin) add(AppTab.ADMIN)
}

@Composable
private fun TabIconWithBadge(tab: AppTab, selected: Boolean, badgeCount: Int) {
    val icon = if (selected) tab.selectedIcon else tab.unselectedIcon
    if (badgeCount > 0) {
        BadgedBox(badge = { Badge { Text(badgeCount.toString()) } }) {
            Icon(imageVector = icon, contentDescription = tab.label)
        }
    } else {
        Icon(imageVector = icon, contentDescription = tab.label)
    }
}
