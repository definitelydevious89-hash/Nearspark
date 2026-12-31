package com.example.ui.screens

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.ReportProblem
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.AVAILABLE_INTERESTS
import com.example.data.model.AccountStatus
import com.example.data.model.UserProfile
import com.example.ui.components.AboutAppSheet
import com.example.ui.components.AccountStatusBadge
import com.example.ui.components.InterestPill
import com.example.ui.components.ProfilePhotoAvatar
import com.example.ui.theme.AlertCrimson
import com.example.ui.theme.AlertCrimsonContainer
import com.example.ui.theme.AmberPending
import com.example.ui.theme.AmberPendingContainer
import com.example.ui.theme.CoralSpark
import com.example.ui.theme.SafeEmerald
import com.example.ui.theme.SafeEmeraldContainer
import com.example.ui.viewmodel.PhotoCheckState
import com.example.util.processSelectedPhoto
import com.example.util.readCoarseLocation

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RegistrationFormScreen(
    existingProfile: UserProfile?,
    photoCheckState: PhotoCheckState,
    isSaving: Boolean,
    isAdmin: Boolean,
    onOpenSupport: () -> Unit,
    onPhotoSelected: (android.graphics.Bitmap, String) -> Unit,
    onSubmit: (
        displayName: String,
        ageText: String,
        city: String,
        bio: String,
        interests: List<String>,
        photoData: String,
        aiPhotoVerdict: String,
        latitude: Double,
        longitude: Double,
    ) -> Unit,
    onOpenAdminConsole: () -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current

    var displayName by remember(existingProfile?.userId) {
        mutableStateOf(existingProfile?.displayName ?: "")
    }
    var ageText by remember(existingProfile?.userId) {
        mutableStateOf(existingProfile?.age?.toString() ?: "24")
    }
    var city by remember(existingProfile?.userId) {
        mutableStateOf(existingProfile?.city ?: "")
    }
    var bio by remember(existingProfile?.userId) {
        mutableStateOf(existingProfile?.bio ?: "")
    }
    var selectedInterests by remember(existingProfile?.userId) {
        mutableStateOf(existingProfile?.interests ?: listOf("Coffee", "Live Music"))
    }
    var latitude by remember(existingProfile?.userId) {
        mutableDoubleStateOf(existingProfile?.latitude ?: 37.77)
    }
    var longitude by remember(existingProfile?.userId) {
        mutableDoubleStateOf(existingProfile?.longitude ?: -122.42)
    }
    var locationNotice by remember { mutableStateOf<String?>(null) }
    var showAboutSheet by remember { mutableStateOf(false) }

    if (showAboutSheet) {
        AboutAppSheet(onDismiss = { showAboutSheet = false })
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
        onResult = { uri ->
            if (uri != null) {
                val processed = processSelectedPhoto(context, uri)
                if (processed != null) {
                    onPhotoSelected(processed.aiBitmap, processed.firestoreDataUri)
                }
            }
        }
    )

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
        onResult = { granted ->
            if (granted) {
                val coords = readCoarseLocation(context)
                if (coords != null) {
                    latitude = coords.first
                    longitude = coords.second
                    locationNotice = "Coarse neighborhood coordinates updated (${coords.first}, ${coords.second})."
                } else {
                    locationNotice = "Location enabled; using default neighborhood grid."
                }
            } else {
                locationNotice = "Location permission denied; enter your city manually."
            }
        }
    )

    val verifiedPhotoData = when (photoCheckState) {
        is PhotoCheckState.Safe -> photoCheckState.dataUri
        else -> existingProfile?.photoData.orEmpty()
    }
    val verifiedVerdict = when (photoCheckState) {
        is PhotoCheckState.Safe -> photoCheckState.result.summary
        else -> existingProfile?.aiPhotoVerdict.orEmpty()
    }
    val photoReady = when (photoCheckState) {
        is PhotoCheckState.Safe -> true
        is PhotoCheckState.Checking, is PhotoCheckState.Rejected, is PhotoCheckState.Error -> false
        PhotoCheckState.Idle -> existingProfile != null && existingProfile.photoData.isNotBlank()
    }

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
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (existingProfile == null) "Register & Create Account" else "Update Profile",
                        style = MaterialTheme.typography.headlineMedium,
                    )
                    Text(
                        text = if (existingProfile == null)
                            "Complete your registration details and photo screening for Admin approval."
                        else
                            "Upload a clear portrait (no nudity) for Admin approval.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = { showAboutSheet = true },
                        modifier = Modifier.testTag("registration_about_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Info,
                            contentDescription = "About NearSpark",
                        )
                    }
                    OutlinedButton(
                        onClick = onSignOut,
                        modifier = Modifier.testTag("sign_out_button"),
                    ) {
                        Text("Sign Out")
                    }
                }
            }

            if (isAdmin) {
                Spacer(modifier = Modifier.height(12.dp))
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onOpenAdminConsole)
                        .testTag("admin_shortcut_banner"),
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Default.AdminPanelSettings,
                            contentDescription = null,
                            tint = CoralSpark,
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "Admin Account Recognized — Tap to open Admin Approval Console",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Photo Upload + Gemini Nudity Check Card
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        ProfilePhotoAvatar(
                            photoData = verifiedPhotoData,
                            contentDescription = "Selected profile photo",
                            size = 86.dp,
                            cornerRadius = 18.dp,
                        )
                        Spacer(modifier = Modifier.width(16.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Profile Photo (18+, No Nudity)",
                                style = MaterialTheme.typography.titleMedium,
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Gemini AI screens every upload before Admin review.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Button(
                                onClick = {
                                    photoPickerLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = CoralSpark),
                                modifier = Modifier.testTag("pick_photo_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Default.AddAPhoto,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Choose Photo")
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    when (photoCheckState) {
                        PhotoCheckState.Idle -> {
                            if (existingProfile != null && existingProfile.aiPhotoVerdict.isNotBlank()) {
                                PhotoCheckFeedbackBanner(
                                    containerColor = SafeEmeraldContainer,
                                    contentColor = SafeEmerald,
                                    icon = Icons.Default.CheckCircle,
                                    message = existingProfile.aiPhotoVerdict,
                                )
                            } else {
                                PhotoCheckFeedbackBanner(
                                    containerColor = MaterialTheme.colorScheme.surface,
                                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    icon = Icons.Default.Shield,
                                    message = "Select a portrait photo to run automatic no-nudity screening.",
                                )
                            }
                        }
                        PhotoCheckState.Checking -> {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.padding(4.dp),
                            ) {
                                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                                Text(
                                    text = "AI safety check scanning photo for nudity...",
                                    style = MaterialTheme.typography.bodyMedium,
                                )
                            }
                        }
                        is PhotoCheckState.Safe -> {
                            PhotoCheckFeedbackBanner(
                                containerColor = SafeEmeraldContainer,
                                contentColor = SafeEmerald,
                                icon = Icons.Default.CheckCircle,
                                message = "Photo Approved: ${photoCheckState.result.summary}",
                            )
                        }
                        is PhotoCheckState.Rejected -> {
                            PhotoCheckFeedbackBanner(
                                containerColor = AlertCrimsonContainer,
                                contentColor = AlertCrimson,
                                icon = Icons.Default.ReportProblem,
                                message = "Photo Blocked (No Nudity Allowed): ${photoCheckState.reason}",
                            )
                        }
                        is PhotoCheckState.Error -> {
                            PhotoCheckFeedbackBanner(
                                containerColor = AlertCrimsonContainer,
                                contentColor = AlertCrimson,
                                icon = Icons.Default.ReportProblem,
                                message = photoCheckState.message,
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            OutlinedTextField(
                value = displayName,
                onValueChange = { displayName = it.take(40) },
                label = { Text("Display Name") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("display_name_input"),
            )

            Spacer(modifier = Modifier.height(12.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = ageText,
                    onValueChange = { ageText = it.filter { ch -> ch.isDigit() }.take(3) },
                    label = { Text("Age (18+)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier
                        .width(110.dp)
                        .testTag("age_input"),
                )
                OutlinedTextField(
                    value = city,
                    onValueChange = { city = it.take(60) },
                    label = { Text("City / Neighborhood") },
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("city_input"),
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            OutlinedButton(
                onClick = {
                    locationPermissionLauncher.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
                },
                modifier = Modifier.testTag("detect_location_button"),
            ) {
                Icon(Icons.Default.LocationOn, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Use My Approximate Location")
            }
            if (!locationNotice.isNullOrBlank()) {
                Text(
                    text = locationNotice!!,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 4.dp),
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            OutlinedTextField(
                value = bio,
                onValueChange = { bio = it.take(300) },
                label = { Text("Short Bio") },
                minLines = 2,
                maxLines = 4,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("bio_input"),
            )

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = "Shared Interests (${selectedInterests.size}/8)",
                style = MaterialTheme.typography.titleMedium,
            )
            Spacer(modifier = Modifier.height(8.dp))

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                AVAILABLE_INTERESTS.forEach { interest ->
                    val selected = interest in selectedInterests
                    FilterChip(
                        selected = selected,
                        onClick = {
                            selectedInterests = if (selected) {
                                if (selectedInterests.size > 1) selectedInterests - interest else selectedInterests
                            } else {
                                if (selectedInterests.size < 8) selectedInterests + interest else selectedInterests
                            }
                        },
                        label = { Text(interest) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        ),
                    )
                }
            }

            Spacer(modifier = Modifier.height(22.dp))

            Button(
                onClick = {
                    onSubmit(
                        displayName,
                        ageText,
                        city,
                        bio,
                        selectedInterests,
                        verifiedPhotoData,
                        verifiedVerdict.ifBlank { "PG-13 verified portrait" },
                        latitude,
                        longitude,
                    )
                },
                enabled = !isSaving && photoReady && displayName.trim().length >= 2 && city.trim().length >= 2,
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = CoralSpark),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("submit_registration_button"),
            ) {
                if (isSaving) {
                    CircularProgressIndicator(modifier = Modifier.size(22.dp), color = Color.White, strokeWidth = 2.dp)
                } else {
                    Text(
                        text = if (existingProfile == null) "Submit for Admin Approval" else "Save Profile Changes",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            OutlinedButton(
                onClick = onOpenSupport,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("registration_contact_admin_button"),
            ) {
                Icon(Icons.Default.SupportAgent, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("App Support (Contact Admin)")
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
fun PendingApprovalGateScreen(
    profile: UserProfile,
    isAdmin: Boolean,
    onOpenSupport: () -> Unit,
    onEditProfile: () -> Unit,
    onOpenAdminConsole: () -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isRejected = profile.accountStatus == AccountStatus.REJECTED
    var showAboutSheet by remember { mutableStateOf(false) }

    if (showAboutSheet) {
        AboutAppSheet(onDismiss = { showAboutSheet = false })
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.Center,
    ) {
        Card(
            shape = RoundedCornerShape(28.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
            modifier = Modifier
                .widthIn(max = 520.dp)
                .padding(24.dp),
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                ProfilePhotoAvatar(
                    photoData = profile.photoData,
                    contentDescription = profile.displayName,
                    size = 96.dp,
                    cornerRadius = 24.dp,
                )
                Spacer(modifier = Modifier.height(14.dp))
                AccountStatusBadge(status = profile.accountStatus)
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = if (isRejected) "Account Update Requested" else "Waiting for Admin Approval",
                    style = MaterialTheme.typography.headlineMedium,
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = if (isRejected) {
                        profile.rejectionReason ?: "Please update your profile photo or details to meet PG-13 guidelines."
                    } else {
                        "Hi ${profile.displayName}! Your photo passed AI screening. Our Admin reviews every new account before unlocking nearby matches, chat, and live streams."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                Spacer(modifier = Modifier.height(14.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    profile.interests.take(3).forEach { InterestPill(it, highlighted = true) }
                }

                Spacer(modifier = Modifier.height(20.dp))

                if (isAdmin) {
                    Button(
                        onClick = onOpenAdminConsole,
                        colors = ButtonDefaults.buttonColors(containerColor = CoralSpark),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("pending_open_admin_button"),
                    ) {
                        Icon(Icons.Default.AdminPanelSettings, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Open Admin Console & Approve")
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    OutlinedButton(
                        onClick = onEditProfile,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("edit_pending_profile_button"),
                    ) {
                        Text("Edit Profile")
                    }
                    OutlinedButton(
                        onClick = onSignOut,
                        modifier = Modifier.weight(1f),
                    ) {
                        Text("Sign Out")
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                ) {
                    TextButton(
                        onClick = onOpenSupport,
                        modifier = Modifier.testTag("pending_contact_admin_button"),
                    ) {
                        Icon(Icons.Default.SupportAgent, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("App Support")
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    TextButton(
                        onClick = { showAboutSheet = true },
                        modifier = Modifier.testTag("pending_about_button"),
                    ) {
                        Icon(Icons.Outlined.Info, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("How NearSpark Works")
                    }
                }
            }
        }
    }
}

@Composable
private fun PhotoCheckFeedbackBanner(
    containerColor: Color,
    contentColor: Color,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    message: String,
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = containerColor,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(icon, contentDescription = null, tint = contentColor, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = contentColor,
            )
        }
    }
}
