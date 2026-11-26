package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AlternateEmail
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.LocationOff
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MailOutline
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.PlayCircleOutline
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.firebase.signOutUser
import com.example.data.media.copyPickedMediaToInternal
import com.example.data.model.UiState
import com.example.ui.components.ThemeWallpaperBackdrop
import com.example.ui.components.UserAvatar
import com.example.ui.components.openExternalUrl
import com.example.ui.theme.CrimsonRed
import com.example.ui.theme.CrispWhite
import com.example.ui.theme.ElectricPurple
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceVariant
import com.example.ui.theme.SlateText
import com.example.ui.theme.SubtleBorder
import com.example.ui.viewmodel.UpReelViewModel
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

private val EmeraldSwitchGreen = Color(0xFF2ECC71)

private val AvailableLanguages = listOf(
    "English", "Spanish", "French", "Portuguese", "German", "Japanese", "Korean", "Arabic", "Hindi"
)

private val AvailableRegions = listOf(
    "United States", "United Kingdom", "Canada", "Brazil", "Japan", "South Korea", "Germany", "France", "India", "Global"
)

@Composable
fun SettingsScreen(
    viewModel: UpReelViewModel,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val darkMode by viewModel.darkMode.collectAsStateWithLifecycle()
    val themeWallpaper by viewModel.themeWallpaper.collectAsStateWithLifecycle()
    val appSettings by viewModel.appSettings.collectAsStateWithLifecycle()
    val profileState by viewModel.currentUserProfile.collectAsStateWithLifecycle()
    val privateAccount by viewModel.privateAccount.collectAsStateWithLifecycle()
    val followersList by viewModel.followersList.collectAsStateWithLifecycle()
    val followingList by viewModel.followingList.collectAsStateWithLifecycle()
    val profile = (profileState as? UiState.Success)?.data

    var showUsernameDialog by remember { mutableStateOf(false) }
    var showBlockedDialog by remember { mutableStateOf(false) }
    var showEditAccountDialog by remember { mutableStateOf(false) }
    var showLanguageDialog by remember { mutableStateOf(false) }
    var showRegionDialog by remember { mutableStateOf(false) }
    var showPushNotificationsDialog by remember { mutableStateOf(false) }
    var showBestFansDialog by remember { mutableStateOf(false) }

    val wallpaperPhotoFilesPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val asset = copyPickedMediaToInternal(context, uri, "wallpapers", "wallpaper", "image")
                if (asset != null) viewModel.setThemeWallpaper(asset.uri, "image")
            }
        }
    }

    val wallpaperPhotoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val asset = copyPickedMediaToInternal(context, uri, "wallpapers", "wallpaper", "image")
                if (asset != null) viewModel.setThemeWallpaper(asset.uri, "image")
            }
        }
    }

    val wallpaperVideoFilesPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val asset = copyPickedMediaToInternal(context, uri, "wallpapers", "wallpaper", "video")
                if (asset != null) viewModel.setThemeWallpaper(asset.uri, "video")
            }
        }
    }

    val wallpaperVideoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val asset = copyPickedMediaToInternal(context, uri, "wallpapers", "wallpaper", "video")
                if (asset != null) viewModel.setThemeWallpaper(asset.uri, "video")
            }
        }
    }

    val hasWallpaper = themeWallpaper.uri.isNotBlank()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(if (hasWallpaper) Color.Transparent else MaterialTheme.colorScheme.background)
    ) {
        // Signature Gradient Top Bar inspired by classic social video settings
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.horizontalGradient(
                        listOf(CrimsonRed, Color(0xFFFF5E3A), ElectricPurple)
                    )
                )
                .statusBarsPadding()
                .padding(horizontal = 8.dp, vertical = 10.dp)
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.align(Alignment.CenterStart)
            ) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = CrispWhite)
            }
            Text(
                text = "Settings",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = CrispWhite,
                modifier = Modifier.align(Alignment.Center)
            )
            Box(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(end = 8.dp)
                    .clip(RoundedCornerShape(50))
                    .background(ObsidianBlack.copy(alpha = 0.28f))
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Text("v2.0", style = MaterialTheme.typography.labelSmall, color = CrispWhite)
            }
        }

        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Community & Social Card
            item {
                SettingsGroupCard(hasWallpaper = hasWallpaper) {
                    SettingsBadgeActionRow(
                        badgeColor = Color(0xFF3B5998),
                        icon = Icons.Rounded.Public,
                        title = "Like Us on Facebook",
                        subtitle = "Follow @UpReel community updates",
                        onClick = { openExternalUrl(context, "https://www.facebook.com") },
                        testTag = "settings_facebook_row"
                    )
                    SettingsRowDivider()
                    SettingsBadgeActionRow(
                        badgeColor = CrimsonRed,
                        icon = Icons.Rounded.Share,
                        title = "Invite Friends to UpReel",
                        subtitle = "Share your UpReel creator profile",
                        onClick = {
                            val handle = profile?.username?.takeIf { it.isNotBlank() } ?: "upreel"
                            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(
                                    Intent.EXTRA_TEXT,
                                    "Watch Shorts & create your own songs with me on UpReel! Follow @$handle"
                                )
                            }
                            context.startActivity(Intent.createChooser(shareIntent, "Invite Friends"))
                        },
                        testTag = "settings_invite_friends_row"
                    )
                }
            }

            // Preferences, Best Fan Forever & Privacy Card
            item {
                SettingsGroupCard(title = "Preferences & Privacy", hasWallpaper = hasWallpaper) {
                    SettingsChevronRow(
                        icon = Icons.Rounded.Language,
                        title = "Language",
                        valueLabel = appSettings.language,
                        onClick = { showLanguageDialog = true },
                        testTag = "settings_language_row"
                    )
                    SettingsRowDivider()
                    SettingsChevronRow(
                        icon = Icons.Rounded.Public,
                        title = "Region",
                        valueLabel = appSettings.region,
                        onClick = { showRegionDialog = true },
                        testTag = "settings_region_row"
                    )
                    SettingsRowDivider()
                    SettingsChevronRow(
                        icon = Icons.Rounded.NotificationsActive,
                        title = "Push Notification Settings",
                        valueLabel = listOfNotNull(
                            "Likes".takeIf { appSettings.pushLikes },
                            "Comments".takeIf { appSettings.pushComments },
                            "Follows".takeIf { appSettings.pushFollows },
                            "DMs".takeIf { appSettings.pushMessages }
                        ).size.let { "$it/4 on" },
                        onClick = { showPushNotificationsDialog = true },
                        testTag = "settings_push_notifications_row"
                    )
                    SettingsRowDivider()
                    SettingsEmeraldSwitchRow(
                        icon = Icons.Rounded.PlayCircleOutline,
                        title = "Animated Thumbnails",
                        subtitle = "Subtle motion preview on Shorts grids",
                        checked = appSettings.animatedThumbnails,
                        onCheckedChange = { viewModel.setAnimatedThumbnails(it) },
                        testTag = "animated_thumbnails_switch"
                    )
                    SettingsRowDivider()
                    SettingsChevronRow(
                        icon = Icons.Rounded.Block,
                        title = "Manage Block List",
                        valueLabel = "${privateAccount?.blockedUserIds?.size ?: 0}",
                        onClick = { showBlockedDialog = true },
                        testTag = "blocked_users_row"
                    )
                    SettingsRowDivider()
                    SettingsChevronRow(
                        icon = Icons.Rounded.Favorite,
                        title = "Manage Best Fan Forever List",
                        valueLabel = "${appSettings.bestFanIds.size}",
                        onClick = { showBestFansDialog = true },
                        testTag = "best_fans_row"
                    )
                    SettingsRowDivider()
                    SettingsEmeraldSwitchRow(
                        icon = Icons.Rounded.LocationOff,
                        title = "Hide Location Info",
                        subtitle = "Omit region metadata from shared Shorts",
                        checked = appSettings.hideLocationInfo,
                        onCheckedChange = { viewModel.setHideLocationInfo(it) },
                        testTag = "hide_location_switch"
                    )
                    if (profile != null) {
                        SettingsRowDivider()
                        SettingsEmeraldSwitchRow(
                            icon = Icons.Rounded.Lock,
                            title = "Private Account",
                            subtitle = "Hide profile from Discover searches",
                            checked = profile.privateAccount,
                            onCheckedChange = { checked ->
                                viewModel.updatePrivacySettings(
                                    privateAccount = checked,
                                    allowMessages = profile.allowMessages,
                                    allowComments = profile.allowComments
                                )
                            },
                            testTag = "private_account_switch"
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "When your account is private, only people you approve can follow your channel and view private UpReel Shorts.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 6.dp)
                )
            }

            if (profile != null) {
                item {
                    SettingsGroupCard(title = "Messaging & Comments", hasWallpaper = hasWallpaper) {
                        SettingsEmeraldSwitchRow(
                            icon = Icons.Rounded.MailOutline,
                            title = "Allow Direct Messages",
                            subtitle = "Receive DMs and shared Shorts from creators",
                            checked = profile.allowMessages,
                            onCheckedChange = { checked ->
                                viewModel.updatePrivacySettings(
                                    privateAccount = profile.privateAccount,
                                    allowMessages = checked,
                                    allowComments = profile.allowComments
                                )
                            }
                        )
                        SettingsRowDivider()
                        SettingsEmeraldSwitchRow(
                            icon = Icons.Rounded.ChatBubbleOutline,
                            title = "Allow Comments",
                            subtitle = "Enable comments, GIFs & replies on your Shorts",
                            checked = profile.allowComments,
                            onCheckedChange = { checked ->
                                viewModel.updatePrivacySettings(
                                    privateAccount = profile.privateAccount,
                                    allowMessages = profile.allowMessages,
                                    allowComments = checked
                                )
                            }
                        )
                    }
                }

                item {
                    SettingsGroupCard(title = "Account & Social Links", hasWallpaper = hasWallpaper) {
                        SettingsChevronRow(
                            icon = Icons.Rounded.AlternateEmail,
                            title = "Change Username",
                            valueLabel = "@${profile.username}",
                            onClick = { showUsernameDialog = true },
                            testTag = "change_username_row"
                        )
                        SettingsRowDivider()
                        SettingsChevronRow(
                            icon = Icons.Rounded.Person,
                            title = "Account Details & Social Links",
                            valueLabel = profile.displayName,
                            onClick = { showEditAccountDialog = true },
                            testTag = "account_details_row"
                        )
                    }
                }
            }

            // Appearance & Theme Wallpaper Studio
            item {
                SettingsGroupCard(title = "Appearance & Theme Wallpaper", hasWallpaper = hasWallpaper) {
                    SettingsEmeraldSwitchRow(
                        icon = Icons.Rounded.DarkMode,
                        title = "Dark Mode",
                        subtitle = "Obsidian black studio theme",
                        checked = darkMode,
                        onCheckedChange = { viewModel.setDarkMode(it) },
                        testTag = "dark_mode_switch"
                    )
                    SettingsRowDivider()
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Wallpaper, contentDescription = null, tint = ElectricPurple)
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Theme Wallpaper", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                                Text(
                                    text = when {
                                        !hasWallpaper -> "Choose a vivid photo or looping video backdrop"
                                        themeWallpaper.mediaType == "video" -> "Live Video Wallpaper active"
                                        else -> "HD Photo Wallpaper active"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(126.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .border(1.dp, ElectricPurple.copy(alpha = 0.45f), RoundedCornerShape(16.dp))
                        ) {
                            if (hasWallpaper) {
                                ThemeWallpaperBackdrop(
                                    uri = themeWallpaper.uri,
                                    mediaType = themeWallpaper.mediaType,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                Image(
                                    painter = painterResource(id = R.drawable.upreel_studio_banner_1795219031177),
                                    contentDescription = "Default studio wallpaper preview",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.verticalGradient(
                                            listOf(
                                                ObsidianBlack.copy(alpha = (themeWallpaper.dimAlpha * 0.7f)),
                                                ObsidianBlack.copy(alpha = themeWallpaper.dimAlpha)
                                            )
                                        )
                                    )
                            )
                            Row(
                                modifier = Modifier
                                    .align(Alignment.BottomStart)
                                    .padding(10.dp)
                                    .clip(RoundedCornerShape(50))
                                    .background(ObsidianBlack.copy(alpha = 0.65f))
                                    .border(1.dp, CrispWhite.copy(alpha = 0.22f), RoundedCornerShape(50))
                                    .padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = if (themeWallpaper.mediaType == "video") Icons.Rounded.Videocam else Icons.Rounded.Wallpaper,
                                    contentDescription = null,
                                    tint = if (hasWallpaper) CrimsonRed else ElectricPurple,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = when {
                                        !hasWallpaper -> "Default Obsidian Studio"
                                        themeWallpaper.mediaType == "video" -> "Looping Video Preview"
                                        else -> "Photo Wallpaper Preview"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = CrispWhite
                                )
                            }
                        }

                        if (hasWallpaper) {
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "Backdrop Dimming",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "${(themeWallpaper.dimAlpha * 100f).roundToInt()}%",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = ElectricPurple
                                    )
                                }
                                Slider(
                                    value = themeWallpaper.dimAlpha,
                                    onValueChange = { viewModel.setThemeWallpaperDim(it) },
                                    valueRange = 0.10f..0.82f,
                                    colors = SliderDefaults.colors(
                                        thumbColor = CrimsonRed,
                                        activeTrackColor = CrimsonRed,
                                        inactiveTrackColor = SubtleBorder
                                    ),
                                    modifier = Modifier.testTag("settings_wallpaper_dim_slider")
                                )
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = {
                                    val ok = runCatching {
                                        wallpaperPhotoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                    }.isSuccess
                                    if (!ok) runCatching { wallpaperPhotoFilesPicker.launch("image/*") }
                                },
                                modifier = Modifier.weight(1f).testTag("settings_wallpaper_photo_button")
                            ) {
                                Icon(Icons.Rounded.Image, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Photo")
                            }
                            OutlinedButton(
                                onClick = {
                                    val ok = runCatching {
                                        wallpaperVideoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly))
                                    }.isSuccess
                                    if (!ok) runCatching { wallpaperVideoFilesPicker.launch("video/*") }
                                },
                                modifier = Modifier.weight(1f).testTag("settings_wallpaper_video_button")
                            ) {
                                Icon(Icons.Rounded.Videocam, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Video")
                            }
                            if (hasWallpaper) {
                                TextButton(onClick = { viewModel.clearThemeWallpaper() }) {
                                    Text("Reset", color = CrimsonRed)
                                }
                            }
                        }
                    }
                }
            }

            item {
                Spacer(Modifier.height(4.dp))
                Button(
                    onClick = { signOutUser(credentialManager, scope) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("logout_button"),
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(containerColor = CrimsonRed, contentColor = CrispWhite)
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Log Out", style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }

    if (showLanguageDialog) {
        OptionPickerDialog(
            title = "Select Language",
            options = AvailableLanguages,
            current = appSettings.language,
            onSelect = {
                viewModel.setAppLanguage(it)
                showLanguageDialog = false
            },
            onDismiss = { showLanguageDialog = false }
        )
    }

    if (showRegionDialog) {
        OptionPickerDialog(
            title = "Select Content Region",
            options = AvailableRegions,
            current = appSettings.region,
            onSelect = {
                viewModel.setAppRegion(it)
                showRegionDialog = false
            },
            onDismiss = { showRegionDialog = false }
        )
    }

    if (showPushNotificationsDialog) {
        var likes by remember(appSettings) { mutableStateOf(appSettings.pushLikes) }
        var comments by remember(appSettings) { mutableStateOf(appSettings.pushComments) }
        var follows by remember(appSettings) { mutableStateOf(appSettings.pushFollows) }
        var messages by remember(appSettings) { mutableStateOf(appSettings.pushMessages) }

        AlertDialog(
            onDismissRequest = { showPushNotificationsDialog = false },
            containerColor = ObsidianSurface,
            titleContentColor = CrispWhite,
            title = { Text("Push Notification Settings") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    NotificationPrefRow("Likes on your Shorts", likes) { likes = it }
                    NotificationPrefRow("Comments & GIF replies", comments) { comments = it }
                    NotificationPrefRow("New followers", follows) { follows = it }
                    NotificationPrefRow("Direct messages & shared Shorts", messages) { messages = it }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.updatePushNotificationPreferences(likes, comments, follows, messages)
                        showPushNotificationsDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CrimsonRed, contentColor = CrispWhite)
                ) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { showPushNotificationsDialog = false }) {
                    Text("Cancel", color = SlateText)
                }
            }
        )
    }

    if (showBestFansDialog) {
        val realConnections = remember(followersList, followingList) {
            (followersList + followingList).distinctBy {
                it.userId.takeIf { uid -> uid != viewModel.currentUserId } ?: it.targetUserId
            }.filter {
                val uid = it.userId.takeIf { id -> id != viewModel.currentUserId } ?: it.targetUserId
                uid.isNotBlank() && uid != viewModel.currentUserId
            }
        }
        AlertDialog(
            onDismissRequest = { showBestFansDialog = false },
            containerColor = ObsidianSurface,
            titleContentColor = CrispWhite,
            title = { Text("Best Fan Forever (BFF) List") },
            text = {
                if (realConnections.isEmpty()) {
                    Text(
                        text = "No followers or connections yet. Real UpReel users who follow you or whom you follow can be marked as your Best Fans Forever here.",
                        color = SlateText,
                        style = MaterialTheme.typography.bodyMedium
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier.heightIn(max = 280.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(realConnections, key = { it.id }) { edge ->
                            val uid = edge.userId.takeIf { id -> id != viewModel.currentUserId } ?: edge.targetUserId
                            val isBff = uid in appSettings.bestFanIds
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(ObsidianSurfaceVariant)
                                    .clickable { viewModel.toggleBestFan(uid) }
                                    .padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                    UserAvatar(
                                        avatarUrl = edge.avatarUrl,
                                        displayName = edge.displayName,
                                        size = 36.dp
                                    )
                                    Spacer(Modifier.width(10.dp))
                                    Column {
                                        Text(edge.displayName.ifBlank { "Creator" }, color = CrispWhite, style = MaterialTheme.typography.titleSmall)
                                        Text("@${edge.username}", color = SlateText, style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                                Icon(
                                    imageVector = if (isBff) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                                    contentDescription = if (isBff) "Remove Best Fan" else "Add Best Fan",
                                    tint = if (isBff) Color(0xFFFFD60A) else SlateText
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showBestFansDialog = false }) {
                    Text("Done", color = CrispWhite)
                }
            }
        )
    }

    if (showUsernameDialog && profile != null) {
        var newUsername by remember { mutableStateOf(profile.username) }
        AlertDialog(
            onDismissRequest = { showUsernameDialog = false },
            containerColor = ObsidianSurface,
            titleContentColor = CrispWhite,
            title = { Text("Change Username") },
            text = {
                OutlinedTextField(
                    value = newUsername,
                    onValueChange = { newUsername = it.lowercase().replace(Regex("[^a-z0-9_.]"), "").take(30) },
                    label = { Text("New @username") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.updateProfile(
                            username = newUsername,
                            displayName = profile.displayName,
                            bio = profile.bio,
                            avatarUrl = profile.avatarUrl,
                            bannerUrl = profile.bannerUrl,
                            bannerMediaType = profile.bannerMediaType,
                            websiteUrl = profile.websiteUrl,
                            youtubeHandle = profile.youtubeHandle,
                            facebookHandle = profile.facebookHandle,
                            instagramHandle = profile.instagramHandle,
                            twitterHandle = profile.twitterHandle
                        ) { ok ->
                            if (ok) showUsernameDialog = false
                        }
                    },
                    enabled = newUsername.length >= 3,
                    colors = ButtonDefaults.buttonColors(containerColor = CrimsonRed, contentColor = CrispWhite)
                ) {
                    Text("Update")
                }
            },
            dismissButton = {
                TextButton(onClick = { showUsernameDialog = false }) {
                    Text("Cancel", color = SlateText)
                }
            }
        )
    }

    if (showEditAccountDialog && profile != null) {
        EditProfileDialog(
            profile = profile,
            currentWallpaper = themeWallpaper,
            onDismiss = { showEditAccountDialog = false },
            onSelectWallpaper = { uri, type -> viewModel.setThemeWallpaper(uri, type) },
            onUpdateWallpaperDim = { dim -> viewModel.setThemeWallpaperDim(dim) },
            onClearWallpaper = { viewModel.clearThemeWallpaper() },
            onSave = { updated ->
                viewModel.updateProfile(
                    username = updated.username,
                    displayName = updated.displayName,
                    bio = updated.bio,
                    avatarUrl = updated.avatarUrl,
                    bannerUrl = updated.bannerUrl,
                    bannerMediaType = updated.bannerMediaType,
                    websiteUrl = updated.websiteUrl,
                    youtubeHandle = updated.youtubeHandle,
                    facebookHandle = updated.facebookHandle,
                    instagramHandle = updated.instagramHandle,
                    twitterHandle = updated.twitterHandle
                ) { ok ->
                    if (ok) showEditAccountDialog = false
                }
            }
        )
    }

    if (showBlockedDialog) {
        val blockedIds = privateAccount?.blockedUserIds.orEmpty()
        AlertDialog(
            onDismissRequest = { showBlockedDialog = false },
            containerColor = ObsidianSurface,
            titleContentColor = CrispWhite,
            title = { Text("Manage Block List") },
            text = {
                if (blockedIds.isEmpty()) {
                    Text("You haven't blocked any accounts.", color = SlateText)
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        blockedIds.forEach { blockedUid ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = blockedUid.take(16),
                                    color = CrispWhite,
                                    style = MaterialTheme.typography.bodyMedium
                                )
                                OutlinedButton(onClick = { viewModel.unblockUser(blockedUid) }) {
                                    Text("Unblock")
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showBlockedDialog = false }) {
                    Text("Done", color = SlateText)
                }
            }
        )
    }
}

@Composable
private fun SettingsGroupCard(
    title: String = "",
    hasWallpaper: Boolean = false,
    content: @Composable () -> Unit
) {
    Column {
        if (title.isNotBlank()) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                color = ElectricPurple,
                modifier = Modifier.padding(start = 4.dp, bottom = 6.dp)
            )
        }
        Card(
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(
                    alpha = if (hasWallpaper) 0.80f else 0.96f
                )
            )
        ) {
            Column(modifier = Modifier.padding(vertical = 4.dp)) {
                content()
            }
        }
    }
}

@Composable
private fun SettingsRowDivider() {
    HorizontalDivider(
        color = SubtleBorder.copy(alpha = 0.55f),
        thickness = 0.75.dp,
        modifier = Modifier.padding(horizontal = 16.dp)
    )
}

@Composable
private fun SettingsBadgeActionRow(
    badgeColor: Color,
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    testTag: String = ""
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .let { if (testTag.isNotEmpty()) it.testTag(testTag) else it },
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(CircleShape)
                .background(badgeColor),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = CrispWhite, modifier = Modifier.size(18.dp))
        }
        Spacer(Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
            if (subtitle.isNotBlank()) {
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun SettingsChevronRow(
    icon: ImageVector,
    title: String,
    valueLabel: String = "",
    onClick: () -> Unit,
    testTag: String = ""
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 13.dp)
            .let { if (testTag.isNotEmpty()) it.testTag(testTag) else it },
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.width(14.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f)
        )
        if (valueLabel.isNotBlank()) {
            Text(
                text = valueLabel,
                style = MaterialTheme.typography.bodySmall,
                color = SlateText,
                modifier = Modifier.padding(end = 6.dp)
            )
        }
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun SettingsEmeraldSwitchRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String = ""
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = CrispWhite,
                checkedTrackColor = EmeraldSwitchGreen,
                uncheckedThumbColor = CrispWhite,
                uncheckedTrackColor = SlateText.copy(alpha = 0.45f)
            ),
            modifier = if (testTag.isNotEmpty()) Modifier.testTag(testTag) else Modifier
        )
    }
}

@Composable
private fun OptionPickerDialog(
    title: String,
    options: List<String>,
    current: String,
    onSelect: (String) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ObsidianSurface,
        titleContentColor = CrispWhite,
        title = { Text(title) },
        text = {
            LazyColumn(
                modifier = Modifier.heightIn(max = 320.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items(options) { option ->
                    val selected = option == current
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (selected) ElectricPurple.copy(alpha = 0.24f) else ObsidianSurfaceVariant)
                            .clickable { onSelect(option) }
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(option, color = CrispWhite, style = MaterialTheme.typography.bodyLarge)
                        if (selected) {
                            Icon(Icons.Rounded.Check, contentDescription = "Selected", tint = EmeraldSwitchGreen)
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Close", color = SlateText)
            }
        }
    )
}

@Composable
private fun NotificationPrefRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = CrispWhite, modifier = Modifier.weight(1f))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = CrispWhite,
                checkedTrackColor = EmeraldSwitchGreen
            )
        )
    }
}
