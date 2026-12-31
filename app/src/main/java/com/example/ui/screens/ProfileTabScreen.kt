package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.InputChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.UserProfile
import com.example.data.model.UserProgress
import com.example.data.model.evaluateChallenges
import com.example.data.model.levelFromXp
import com.example.data.model.streamerRankTitle
import com.example.data.model.viewerRankTitle
import com.example.data.model.xpProgressFraction
import com.example.data.model.xpRemainderInLevel
import com.example.ui.components.AboutAppSheet
import com.example.ui.components.AccountStatusBadge
import com.example.ui.components.InterestPill
import com.example.ui.components.ProfilePhotoAvatar
import com.example.ui.theme.AmberPending
import com.example.ui.theme.AmberPendingContainer
import com.example.ui.theme.CoralSpark
import com.example.ui.theme.SafeEmerald

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProfileTabScreen(
    profile: UserProfile,
    email: String?,
    isAdmin: Boolean,
    userProgress: UserProgress?,
    approvedLocals: List<UserProfile>,
    onToggleFavorite: (hostId: String, hostName: String) -> Unit,
    onOpenChallenges: () -> Unit,
    onOpenSupport: () -> Unit,
    onEditProfile: () -> Unit,
    onSignOut: () -> Unit,
    onOpenAdminConsole: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    var showAboutSheet by remember { mutableStateOf(false) }

    if (showAboutSheet) {
        AboutAppSheet(onDismiss = { showAboutSheet = false })
    }

    val viewerXp = userProgress?.viewerXp ?: 0L
    val streamerXp = userProgress?.streamerXp ?: 0L
    val viewerLv = levelFromXp(viewerXp)
    val streamerLv = levelFromXp(streamerXp)
    val sparkCoins = userProgress?.sparkCoins ?: 250L
    val favoriteIds = userProgress?.favoriteHostIds.orEmpty()
    val favoriteProfiles = approvedLocals.filter { it.userId in favoriteIds }
    val claimableCount = evaluateChallenges(userProgress).count { it.completed && !it.claimed }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 600.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
        ) {
            Text(
                text = "Your Profile",
                style = MaterialTheme.typography.headlineMedium,
            )
            Spacer(modifier = Modifier.height(14.dp))

            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    ProfilePhotoAvatar(
                        photoData = profile.photoData,
                        contentDescription = profile.displayName,
                        size = 112.dp,
                        cornerRadius = 28.dp,
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    AccountStatusBadge(status = profile.accountStatus)
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "${profile.displayName}, ${profile.age}",
                        style = MaterialTheme.typography.headlineSmall,
                    )
                    Text(
                        text = profile.city,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (isAdmin) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = CoralSpark.copy(alpha = 0.15f),
                            border = BorderStroke(1.dp, CoralSpark),
                            modifier = Modifier.testTag("admin_badge_indicator"),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Default.AdminPanelSettings,
                                    contentDescription = null,
                                    tint = CoralSpark,
                                    modifier = Modifier.size(18.dp),
                                )
                                Text(
                                    text = "VERIFIED COMMUNITY ADMIN",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = CoralSpark,
                                )
                            }
                        }
                    }
                    if (!email.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = if (isAdmin) "$email (Admin)" else email,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }

                    if (profile.bio.isNotBlank()) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = profile.bio,
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        profile.interests.forEach { InterestPill(it, highlighted = true) }
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = "Photo Screening: ${profile.aiPhotoVerdict}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(12.dp),
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Levels, Spark Coins & Challenges Summary Card
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.EmojiEvents, contentDescription = null, tint = CoralSpark)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Creator & Viewer Levels",
                                style = MaterialTheme.typography.titleMedium,
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = AmberPendingContainer,
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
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

                    Spacer(modifier = Modifier.height(12.dp))

                    Text(
                        text = "Viewer Lv.$viewerLv • ${viewerRankTitle(level = viewerLv)} (${xpRemainderInLevel(viewerXp)}/100 XP)",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = CoralSpark,
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    LinearProgressIndicator(
                        progress = { xpProgressFraction(viewerXp) },
                        color = CoralSpark,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(7.dp)
                            .clip(RoundedCornerShape(4.dp)),
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    Text(
                        text = "Streamer Lv.$streamerLv • ${streamerRankTitle(level = streamerLv)} (${xpRemainderInLevel(streamerXp)}/100 XP)",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = SafeEmerald,
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    LinearProgressIndicator(
                        progress = { xpProgressFraction(streamerXp) },
                        color = SafeEmerald,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(7.dp)
                            .clip(RoundedCornerShape(4.dp)),
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    Text(
                        text = "Gifts Sent: ${userProgress?.totalGiftsSent ?: 0} • Gifts Received: ${userProgress?.totalGiftsReceived ?: 0} • Favorites: ${favoriteIds.size}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )

                    if (favoriteIds.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "Favorite Creators (Live Alerts On)",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            favoriteIds.forEach { favId ->
                                val matchedProfile = favoriteProfiles.firstOrNull { it.userId == favId }
                                val name = matchedProfile?.displayName ?: "Creator"
                                InputChip(
                                    selected = true,
                                    onClick = { onToggleFavorite(favId, name) },
                                    leadingIcon = {
                                        Icon(Icons.Default.Star, contentDescription = null, tint = AmberPending, modifier = Modifier.size(16.dp))
                                    },
                                    trailingIcon = {
                                        Icon(Icons.Default.Close, contentDescription = "Remove $name", modifier = Modifier.size(14.dp))
                                    },
                                    label = { Text(name) },
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Button(
                        onClick = onOpenChallenges,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (claimableCount > 0) SafeEmerald else CoralSpark,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("profile_open_challenges_button"),
                    ) {
                        Icon(Icons.Default.EmojiEvents, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            if (claimableCount > 0) {
                                "Daily & Weekly Challenges ($claimableCount Ready)"
                            } else {
                                "Daily & Weekly Challenges"
                            }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            if (isAdmin && onOpenAdminConsole != null) {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                    ),
                    modifier = Modifier.fillMaxWidth().testTag("profile_admin_console_card"),
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Default.AdminPanelSettings,
                                contentDescription = null,
                                tint = CoralSpark,
                            )
                            Text(
                                text = "Administrator Controls",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                        Text(
                            text = "You are recognized as the primary NearSpark community administrator ($email). Review new user registrations, moderate live streams, inspect chat matches, and manage support tickets.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                        Button(
                            onClick = onOpenAdminConsole,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = CoralSpark),
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("open_admin_console_button"),
                        ) {
                            Icon(Icons.Default.AdminPanelSettings, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Open Admin Approval Console")
                        }
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
            }

            Button(
                onClick = onEditProfile,
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = CoralSpark),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("edit_profile_button"),
            ) {
                Text("Edit Profile & Photo")
            }

            Spacer(modifier = Modifier.height(10.dp))

            OutlinedButton(
                onClick = onOpenSupport,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("profile_contact_admin_button"),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.SupportAgent, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("App Support (Contact Admin)")
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            OutlinedButton(
                onClick = { showAboutSheet = true },
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("profile_about_button"),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.Info, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("About NearSpark & Rules")
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            OutlinedButton(
                onClick = onSignOut,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("profile_sign_out_button"),
            ) {
                Text("Sign Out")
            }
        }
    }
}
