package com.example.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChatBubble
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material.icons.filled.Style
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.outlined.Info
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
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.LiveStream
import com.example.data.model.UserMatch
import com.example.data.model.UserProfile
import com.example.data.model.UserProgress
import com.example.data.model.distanceKmBetween
import com.example.data.model.matchCompatibilityPercent
import com.example.data.model.sharedInterestsBetween
import com.example.ui.components.AboutAppSheet
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.FavoriteCreatorLiveBanner
import com.example.ui.components.InterestPill
import com.example.ui.components.ProfilePhotoAvatar
import com.example.ui.components.UserProgressBadgeStrip
import com.example.ui.theme.AmberPending
import com.example.ui.theme.CoralSpark
import com.example.ui.theme.SafeEmerald
import com.example.ui.theme.SafeEmeraldContainer
import com.example.ui.viewmodel.UiState
import kotlinx.coroutines.launch
import kotlin.math.abs

private enum class DiscoverViewMode {
    QUICK_PICK,
    LIST_FEED,
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DiscoverScreen(
    myProfile: UserProfile,
    localsState: UiState<List<UserProfile>>,
    myMatchesState: UiState<List<UserMatch>>,
    passedUserIds: List<String>,
    userProgress: UserProgress?,
    favoriteLiveStream: LiveStream?,
    matchedBannerProfile: UserProfile?,
    onConnectUser: (UserProfile) -> Unit,
    onOpenMatchChat: (UserMatch) -> Unit,
    onPassUser: (String) -> Unit,
    onRewindPass: () -> Unit,
    onToggleFavorite: (hostId: String, hostName: String) -> Unit,
    onOpenFavoriteLive: (LiveStream) -> Unit,
    onOpenChallenges: () -> Unit,
    onDismissMatchBanner: () -> Unit,
    onGoToChats: () -> Unit,
    onOpenSupport: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var selectedInterestFilter by remember { mutableStateOf<String?>(null) }
    var viewMode by remember { mutableStateOf(DiscoverViewMode.QUICK_PICK) }
    var showAboutSheet by remember { mutableStateOf(false) }

    if (showAboutSheet) {
        AboutAppSheet(onDismiss = { showAboutSheet = false })
    }

    val connectedMatchesByPartnerId: Map<String, UserMatch> = when (myMatchesState) {
        is UiState.Success -> myMatchesState.data.associateBy { it.partnerId(myProfile.userId) }
        else -> emptyMap()
    }
    val favoriteIds = userProgress?.favoriteHostIds?.toSet().orEmpty()

    if (matchedBannerProfile != null) {
        AlertDialog(
            onDismissRequest = onDismissMatchBanner,
            title = { Text("You're Connected!") },
            text = {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    ProfilePhotoAvatar(
                        photoData = matchedBannerProfile.photoData,
                        contentDescription = matchedBannerProfile.displayName,
                        size = 88.dp,
                        cornerRadius = 22.dp,
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "You connected with ${matchedBannerProfile.displayName}. Start a text or 1-on-1 video chat now!",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDismissMatchBanner()
                        val existing = connectedMatchesByPartnerId[matchedBannerProfile.userId]
                        if (existing != null) onOpenMatchChat(existing) else onGoToChats()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CoralSpark),
                ) {
                    Text("Open Chat")
                }
            },
            dismissButton = {
                TextButton(onClick = onDismissMatchBanner) {
                    Text("Keep Browsing")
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
            Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (viewMode == DiscoverViewMode.QUICK_PICK) "QuickPick Locals" else "Nearby Locals",
                            style = MaterialTheme.typography.headlineMedium,
                        )
                        Text(
                            text = "Swipe photos or browse by shared interests",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = onOpenSupport,
                            modifier = Modifier.testTag("discover_support_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Default.SupportAgent,
                                contentDescription = "Get app support from Admin",
                                tint = CoralSpark,
                            )
                        }
                        IconButton(
                            onClick = { showAboutSheet = true },
                            modifier = Modifier.testTag("discover_about_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Info,
                                contentDescription = "About NearSpark",
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                UserProgressBadgeStrip(
                    progress = userProgress,
                    onOpenChallenges = onOpenChallenges,
                )

                if (favoriteLiveStream != null) {
                    Spacer(modifier = Modifier.height(8.dp))
                    FavoriteCreatorLiveBanner(
                        hostName = favoriteLiveStream.hostName,
                        streamTitle = favoriteLiveStream.title,
                        onWatchLive = { onOpenFavoriteLive(favoriteLiveStream) },
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Mode Switch + Interest filter row
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    FilterChip(
                        selected = viewMode == DiscoverViewMode.QUICK_PICK,
                        onClick = { viewMode = DiscoverViewMode.QUICK_PICK },
                        leadingIcon = { Icon(Icons.Default.Style, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        label = { Text("QuickPick") },
                        modifier = Modifier.testTag("discover_mode_quickpick"),
                    )
                    FilterChip(
                        selected = viewMode == DiscoverViewMode.LIST_FEED,
                        onClick = { viewMode = DiscoverViewMode.LIST_FEED },
                        leadingIcon = { Icon(Icons.Default.GridView, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        label = { Text("Browse List") },
                        modifier = Modifier.testTag("discover_mode_feed"),
                    )
                    FilterChip(
                        selected = selectedInterestFilter == null,
                        onClick = { selectedInterestFilter = null },
                        label = { Text("All") },
                    )
                    myProfile.interests.forEach { interest ->
                        FilterChip(
                            selected = selectedInterestFilter == interest,
                            onClick = {
                                selectedInterestFilter = if (selectedInterestFilter == interest) null else interest
                            },
                            label = { Text(interest) },
                        )
                    }
                }
            }

            when (localsState) {
                UiState.Loading -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = CoralSpark)
                    }
                }
                is UiState.Error -> {
                    Box(modifier = Modifier.padding(20.dp)) {
                        EmptyStateCard(
                            icon = Icons.Default.Explore,
                            title = "Could not load locals",
                            subtitle = localsState.message,
                        )
                    }
                }
                is UiState.Success -> {
                    val passedSet = passedUserIds.toSet()
                    val candidates = localsState.data
                        .filter { it.userId != myProfile.userId }
                        .filter { it.userId !in passedSet }
                        .filter { candidate ->
                            selectedInterestFilter == null ||
                                candidate.interests.any { it.equals(selectedInterestFilter, ignoreCase = true) }
                        }
                        .sortedWith(
                            compareByDescending<UserProfile> {
                                sharedInterestsBetween(myProfile.interests, it.interests).size
                            }.thenBy {
                                distanceKmBetween(
                                    myProfile.latitude,
                                    myProfile.longitude,
                                    it.latitude,
                                    it.longitude,
                                )
                            }
                        )

                    if (candidates.isEmpty()) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                        ) {
                            EmptyStateCard(
                                icon = Icons.Default.Explore,
                                title = "You're caught up nearby",
                                subtitle = "As more locals are approved by Admin or if you rewind passed profiles, they'll appear here.",
                            )
                            if (passedUserIds.isNotEmpty()) {
                                Spacer(modifier = Modifier.height(12.dp))
                                OutlinedButton(
                                    onClick = onRewindPass,
                                    modifier = Modifier.testTag("discover_empty_rewind_button"),
                                ) {
                                    Icon(Icons.Default.Replay, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Rewind Last Passed Profile")
                                }
                            }
                        }
                    } else if (viewMode == DiscoverViewMode.QUICK_PICK) {
                        val quickPickDeck = candidates
                            .filter { it.userId !in connectedMatchesByPartnerId.keys }
                            .ifEmpty { candidates }
                        QuickPickDeckView(
                            myProfile = myProfile,
                            deck = quickPickDeck,
                            connectedMatchesByPartnerId = connectedMatchesByPartnerId,
                            favoriteIds = favoriteIds,
                            canRewind = passedUserIds.isNotEmpty(),
                            onRewind = onRewindPass,
                            onPass = { onPassUser(it.userId) },
                            onConnect = { target ->
                                val existing = connectedMatchesByPartnerId[target.userId]
                                if (existing != null) onOpenMatchChat(existing) else onConnectUser(target)
                            },
                            onToggleFavorite = onToggleFavorite,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                        )
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(16.dp),
                        ) {
                            items(candidates, key = { it.userId }) { candidate ->
                                val shared = sharedInterestsBetween(myProfile.interests, candidate.interests)
                                val matchPercent = matchCompatibilityPercent(myProfile.interests, candidate.interests)
                                val kmAway = distanceKmBetween(
                                    myProfile.latitude,
                                    myProfile.longitude,
                                    candidate.latitude,
                                    candidate.longitude,
                                )
                                val existingMatch = connectedMatchesByPartnerId[candidate.userId]
                                val isFavorite = candidate.userId in favoriteIds

                                LocalMatchCard(
                                    candidate = candidate,
                                    sharedInterests = shared,
                                    matchPercent = matchPercent,
                                    distanceKm = kmAway,
                                    isConnected = existingMatch != null,
                                    isFavorite = isFavorite,
                                    onPass = { onPassUser(candidate.userId) },
                                    onConnectOrMessage = {
                                        if (existingMatch != null) {
                                            onOpenMatchChat(existingMatch)
                                        } else {
                                            onConnectUser(candidate)
                                        }
                                    },
                                    onToggleFavorite = { onToggleFavorite(candidate.userId, candidate.displayName) },
                                )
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
private fun QuickPickDeckView(
    myProfile: UserProfile,
    deck: List<UserProfile>,
    connectedMatchesByPartnerId: Map<String, UserMatch>,
    favoriteIds: Set<String>,
    canRewind: Boolean,
    onRewind: () -> Unit,
    onPass: (UserProfile) -> Unit,
    onConnect: (UserProfile) -> Unit,
    onToggleFavorite: (hostId: String, hostName: String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val topProfile = deck.first()
    val nextProfile = deck.getOrNull(1)
    val offsetX = remember(topProfile.userId) { Animatable(0f) }
    var isActionInFlight by remember(topProfile.userId) { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(topProfile.userId) {
        isActionInFlight = false
        offsetX.snapTo(0f)
    }

    val shared = sharedInterestsBetween(myProfile.interests, topProfile.interests)
    val matchPercent = matchCompatibilityPercent(myProfile.interests, topProfile.interests)
    val kmAway = distanceKmBetween(
        myProfile.latitude,
        myProfile.longitude,
        topProfile.latitude,
        topProfile.longitude,
    )
    val isConnected = topProfile.userId in connectedMatchesByPartnerId
    val isFavorite = topProfile.userId in favoriteIds

    Column(
        modifier = modifier
            .padding(horizontal = 20.dp)
            .padding(bottom = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentAlignment = Alignment.Center,
        ) {
            if (nextProfile != null) {
                Card(
                    shape = RoundedCornerShape(28.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(top = 12.dp, start = 10.dp, end = 10.dp)
                        .graphicsLayer {
                            scaleX = 0.96f
                            scaleY = 0.96f
                        }
                        .alpha(0.65f),
                ) {
                    ProfilePhotoAvatar(
                        photoData = nextProfile.photoData,
                        contentDescription = nextProfile.displayName,
                        cornerRadius = 28.dp,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }

            val swipeProgress = (offsetX.value / 260f).coerceIn(-1f, 1f)
            Card(
                shape = RoundedCornerShape(28.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 6.dp),
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        translationX = offsetX.value
                        rotationZ = (offsetX.value / 26f).coerceIn(-14f, 14f)
                    }
                    .pointerInput(topProfile.userId) {
                        detectHorizontalDragGestures(
                            onDragEnd = {
                                scope.launch {
                                    when {
                                        offsetX.value > 180f -> {
                                            offsetX.animateTo(900f, spring())
                                            onConnect(topProfile)
                                        }
                                        offsetX.value < -180f -> {
                                            offsetX.animateTo(-900f, spring())
                                            onPass(topProfile)
                                        }
                                        else -> {
                                            offsetX.animateTo(0f, spring())
                                        }
                                    }
                                }
                            },
                            onDragCancel = {
                                scope.launch { offsetX.animateTo(0f, spring()) }
                            },
                            onHorizontalDrag = { _, dragAmount ->
                                scope.launch {
                                    offsetX.snapTo(offsetX.value + dragAmount)
                                }
                            },
                        )
                    }
                    .testTag("quickpick_card_${topProfile.userId}"),
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    ProfilePhotoAvatar(
                        photoData = topProfile.photoData,
                        contentDescription = "${topProfile.displayName} photo",
                        cornerRadius = 28.dp,
                        modifier = Modifier.fillMaxSize(),
                    )

                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        Color.Black.copy(alpha = 0.25f),
                                        Color.Transparent,
                                        Color.Black.copy(alpha = 0.85f),
                                    )
                                )
                            )
                    )

                    // Top badges
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp)
                            .align(Alignment.TopCenter),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Surface(shape = RoundedCornerShape(50), color = SafeEmeraldContainer) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(Icons.Default.VerifiedUser, contentDescription = null, tint = SafeEmerald, modifier = Modifier.size(14.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "Verified • ${deck.size} nearby",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = SafeEmerald,
                                )
                            }
                        }

                        Surface(shape = RoundedCornerShape(50), color = CoralSpark) {
                            Text(
                                text = "$matchPercent% Match",
                                style = MaterialTheme.typography.labelLarge,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                            )
                        }
                    }

                    // Swipe Direction Stamps
                    if (abs(swipeProgress) > 0.15f) {
                        val isRight = swipeProgress > 0f
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = (if (isRight) SafeEmerald else Color(0xFFDC2626)).copy(alpha = abs(swipeProgress).coerceIn(0.2f, 0.9f)),
                            modifier = Modifier
                                .align(if (isRight) Alignment.TopStart else Alignment.TopEnd)
                                .padding(top = 64.dp, start = 22.dp, end = 22.dp)
                                .border(2.dp, Color.White, RoundedCornerShape(12.dp)),
                        ) {
                            Text(
                                text = if (isRight) (if (isConnected) "CHAT" else "CONNECT") else "PASS",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                            )
                        }
                    }

                    // Bottom profile details
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .fillMaxWidth()
                            .padding(16.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "${topProfile.displayName}, ${topProfile.age}",
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                            )
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.LocationOn, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(3.dp))
                                Text(
                                    text = "${topProfile.city} • ${kmAway}km",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = Color.White,
                                )
                            }
                        }
                        if (topProfile.bio.isNotBlank()) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = topProfile.bio,
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.White.copy(alpha = 0.9f),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            topProfile.interests.take(5).forEach { interest ->
                                val isShared = shared.any { it.equals(interest, ignoreCase = true) }
                                InterestPill(label = interest, highlighted = isShared)
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // QuickPick Control Bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(
                onClick = onRewind,
                enabled = canRewind,
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier
                    .size(50.dp)
                    .testTag("quickpick_rewind_button"),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Default.Replay,
                        contentDescription = "Rewind last pass",
                        tint = if (canRewind) AmberPending else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                    )
                }
            }

            Surface(
                onClick = {
                    if (isActionInFlight) return@Surface
                    isActionInFlight = true
                    scope.launch {
                        try {
                            offsetX.animateTo(-700f, spring())
                            onPass(topProfile)
                        } finally {
                            isActionInFlight = false
                        }
                    }
                },
                enabled = !isActionInFlight,
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier
                    .size(60.dp)
                    .testTag("quickpick_pass_button"),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Pass profile",
                        tint = Color(0xFFDC2626),
                        modifier = Modifier.size(28.dp),
                    )
                }
            }

            Surface(
                onClick = { onToggleFavorite(topProfile.userId, topProfile.displayName) },
                shape = CircleShape,
                color = if (isFavorite) AmberPending.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier
                    .size(50.dp)
                    .testTag("quickpick_favorite_button"),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = if (isFavorite) Icons.Default.Star else Icons.Default.StarBorder,
                        contentDescription = if (isFavorite) "Remove favorite creator" else "Favorite creator for live alerts",
                        tint = AmberPending,
                    )
                }
            }

            Surface(
                onClick = {
                    if (isActionInFlight) return@Surface
                    isActionInFlight = true
                    scope.launch {
                        try {
                            offsetX.animateTo(700f, spring())
                            onConnect(topProfile)
                        } finally {
                            isActionInFlight = false
                        }
                    }
                },
                enabled = !isActionInFlight,
                shape = CircleShape,
                color = if (isConnected) SafeEmerald else CoralSpark,
                modifier = Modifier
                    .size(64.dp)
                    .testTag("quickpick_connect_button"),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = if (isConnected) Icons.Default.ChatBubble else Icons.Default.Favorite,
                        contentDescription = if (isConnected) "Open chat" else "Connect & Chat",
                        tint = Color.White,
                        modifier = Modifier.size(28.dp),
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LocalMatchCard(
    candidate: UserProfile,
    sharedInterests: List<String>,
    matchPercent: Int,
    distanceKm: Int,
    isConnected: Boolean,
    isFavorite: Boolean,
    onPass: () -> Unit,
    onConnectOrMessage: () -> Unit,
    onToggleFavorite: () -> Unit,
) {
    Card(
        shape = RoundedCornerShape(26.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Box(modifier = Modifier.fillMaxWidth()) {
                ProfilePhotoAvatar(
                    photoData = candidate.photoData,
                    contentDescription = "${candidate.displayName} profile photo",
                    cornerRadius = 20.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(250.dp),
                )

                Row(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(
                        onClick = onToggleFavorite,
                        shape = CircleShape,
                        color = Color.Black.copy(alpha = 0.6f),
                        modifier = Modifier.size(36.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (isFavorite) Icons.Default.Star else Icons.Default.StarBorder,
                                contentDescription = "Favorite creator",
                                tint = AmberPending,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = CoralSpark,
                    ) {
                        Text(
                            text = "$matchPercent% Match",
                            style = MaterialTheme.typography.labelLarge,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(50),
                    color = SafeEmeraldContainer,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(12.dp),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Default.VerifiedUser,
                            contentDescription = null,
                            tint = SafeEmerald,
                            modifier = Modifier.size(14.dp),
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Admin Verified",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = SafeEmerald,
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "${candidate.displayName}, ${candidate.age}",
                    style = MaterialTheme.typography.titleLarge,
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.LocationOn,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(2.dp))
                    Text(
                        text = "${candidate.city} • ${distanceKm}km",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            if (candidate.bio.isNotBlank()) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = candidate.bio,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = if (sharedInterests.isNotEmpty()) {
                    "${sharedInterests.size} shared interest${if (sharedInterests.size == 1) "" else "s"}"
                } else {
                    "Interests"
                },
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
            )

            Spacer(modifier = Modifier.height(6.dp))

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                candidate.interests.forEach { interest ->
                    val isShared = sharedInterests.any { it.equals(interest, ignoreCase = true) }
                    InterestPill(label = interest, highlighted = isShared)
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                OutlinedButton(
                    onClick = onPass,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("pass_user_${candidate.userId}"),
                ) {
                    Icon(Icons.Default.Close, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Pass")
                }
                Button(
                    onClick = onConnectOrMessage,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isConnected) SafeEmerald else CoralSpark,
                    ),
                    modifier = Modifier
                        .weight(1.4f)
                        .height(48.dp)
                        .testTag("connect_user_${candidate.userId}"),
                ) {
                    Icon(
                        imageVector = if (isConnected) Icons.Default.ChatBubble else Icons.Default.Favorite,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (isConnected) "Message" else "Connect")
                }
            }
        }
    }
}
