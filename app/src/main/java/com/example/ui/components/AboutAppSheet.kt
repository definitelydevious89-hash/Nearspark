package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.ChatBubble
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.CoralSpark
import com.example.ui.theme.SafeEmerald
import com.example.ui.theme.SafeEmeraldContainer
import com.example.ui.theme.WarmSunset

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AboutAppSheet(
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        modifier = modifier.testTag("about_app_sheet"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp)
                .padding(bottom = 28.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = CoralSpark,
                    modifier = Modifier.size(44.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.Favorite,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = "About ${stringResource(R.string.app_name)}",
                        style = MaterialTheme.typography.headlineMedium,
                    )
                    Text(
                        text = "Local discovery, 1:1 video chat & live creator battles",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = "NearSpark connects 18+ locals nearby through QuickPick swiping, 1-on-1 text and video chats, interactive live streams, and creator challenges.",
                style = MaterialTheme.typography.bodyLarge,
            )

            Spacer(modifier = Modifier.height(18.dp))
            HorizontalDivider()
            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = "How It Works",
                style = MaterialTheme.typography.titleLarge,
            )
            Spacer(modifier = Modifier.height(12.dp))

            AboutStepItem(
                icon = Icons.Default.Shield,
                title = "1. Account Registration & Safe Photo Check",
                description = "Register your account, pick your interests, and upload a portrait photo. Our AI safety screener checks every photo for nudity before Admin approves your 18+ profile. Or explore instantly with the 30-minute guest pass.",
            )
            Spacer(modifier = Modifier.height(12.dp))
            AboutStepItem(
                icon = Icons.Default.VerifiedUser,
                title = "2. QuickPick Swiping & Local Discovery",
                description = "Swipe QuickPick photo cards or browse approved locals by shared interests and distance. Connect with people nearby to unlock direct messaging and 1-on-1 video chats.",
            )
            Spacer(modifier = Modifier.height(12.dp))
            AboutStepItem(
                icon = Icons.Default.ChatBubble,
                title = "3. Text & 1-on-1 Video Chat",
                description = "Send direct messages or start a 1-on-1 video call with matched users, complete with camera flip, mute, and live beauty filter controls.",
            )
            Spacer(modifier = Modifier.height(12.dp))
            AboutStepItem(
                icon = Icons.Default.LiveTv,
                title = "4. Live Streams, Co-Hosts & Battles",
                description = "Go live with beauty filters, stage backgrounds, spotlight items, interactive gestures, guest co-streamers, and 3-minute battles—guarded 24/7 by Safety Bot.",
            )
            Spacer(modifier = Modifier.height(12.dp))
            AboutStepItem(
                icon = Icons.Default.AdminPanelSettings,
                title = "5. Virtual Gifts, Levels & Challenges",
                description = "Complete daily and weekly challenges to earn Spark Coins, send virtual gifts, level up Viewer and Streamer ranks, and favorite creators for live alerts.",
            )

            Spacer(modifier = Modifier.height(18.dp))

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = SafeEmeraldContainer,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = "Community & Safety Rules",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = SafeEmerald,
                    )
                    Text(
                        text = "• Adults 18+ only\n• Strictly PG-13: zero nudity or explicit content\n• Respectful conversation in chats, calls, and live rooms\n• Violations are flagged by our Live Bot and reviewed by Admin",
                        style = MaterialTheme.typography.bodyMedium,
                        color = SafeEmerald,
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            Button(
                onClick = onDismiss,
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = CoralSpark),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("close_about_sheet_button"),
            ) {
                Text("Got It", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun AboutStepItem(
    icon: ImageVector,
    title: String,
    description: String,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top,
    ) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.primaryContainer,
            modifier = Modifier.size(40.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = WarmSunset,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
