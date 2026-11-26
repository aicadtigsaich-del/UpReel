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
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.AlternateEmail
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.PlayCircleFilled
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.R
import com.example.data.media.copyPickedMediaToInternal
import com.example.data.model.ShortVideo
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import com.example.data.preferences.ThemeWallpaperConfig
import com.example.ui.components.EmptyReelState
import com.example.ui.components.PfpUploadBottomSheet
import com.example.ui.components.ThemeWallpaperBackdrop
import com.example.ui.components.UserAvatar
import com.example.ui.components.VideoPlayerSurface
import com.example.ui.components.buildSocialProfileUrl
import com.example.ui.components.formatCompactCount
import com.example.ui.components.openExternalUrl
import com.example.ui.components.rememberGifImageLoader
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProfileScreen(
    viewModel: UpReelViewModel,
    targetUserId: String = viewModel.currentUserId,
    isNestedRoute: Boolean = false,
    onBack: () -> Unit = {},
    onOpenSettings: () -> Unit = {},
    onOpenVideo: (String) -> Unit,
    onOpenChat: (String) -> Unit,
    onOpenCreate: () -> Unit = {}
) {
    val context = LocalContext.current
    val gifImageLoader = rememberGifImageLoader()
    val isOwnProfile = targetUserId == viewModel.currentUserId
    val currentProfileState by viewModel.currentUserProfile.collectAsStateWithLifecycle()
    val creators by viewModel.creators.collectAsStateWithLifecycle()
    val followingIds by viewModel.followingIds.collectAsStateWithLifecycle()
    val publicVideosState by viewModel.publicVideos.collectAsStateWithLifecycle()
    val likedIds by viewModel.likedVideoIds.collectAsStateWithLifecycle()
    val repostedIds by viewModel.repostedVideoIds.collectAsStateWithLifecycle()
    val themeWallpaper by viewModel.themeWallpaper.collectAsStateWithLifecycle()
    val appSettings by viewModel.appSettings.collectAsStateWithLifecycle()

    var viewedProfile by remember(targetUserId) { mutableStateOf<UserProfile?>(null) }

    LaunchedEffect(targetUserId, currentProfileState, creators) {
        viewedProfile = if (isOwnProfile) {
            (currentProfileState as? UiState.Success)?.data
        } else {
            creators.firstOrNull { it.userId == targetUserId } ?: viewModel.fetchUserProfile(targetUserId)
        }
    }

    val creatorVideos by viewModel.observeCreatorVideos(targetUserId)
        .collectAsStateWithLifecycle(initialValue = emptyList())

    val allPublicVideos = (publicVideosState as? UiState.Success)?.data.orEmpty()
    val likedVideos = remember(allPublicVideos, likedIds) {
        val set = likedIds.toSet()
        allPublicVideos.filter { it.id in set }
    }
    val repostedVideos = remember(allPublicVideos, repostedIds) {
        val set = repostedIds.toSet()
        allPublicVideos.filter { it.id in set }
    }

    var activeTab by remember { mutableStateOf("Shorts") }
    var showEditDialog by remember { mutableStateOf(false) }
    var showReportDialog by remember { mutableStateOf(false) }
    var showMoreMenu by remember { mutableStateOf(false) }
    var showBannerQuickMenu by remember { mutableStateOf(false) }
    var showConnectionsDialog by remember { mutableStateOf<String?>(null) }
    var showPfpSheet by remember { mutableStateOf(false) }
    var isUploadingPfp by remember { mutableStateOf(false) }

    val bannerScope = rememberCoroutineScope()
    val quickBannerPhotoFilesPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        val p = viewedProfile
        if (uri != null && p != null) {
            bannerScope.launch {
                val asset = copyPickedMediaToInternal(context, uri, "banners", "banner", "image")
                if (asset != null) {
                    viewModel.updateProfile(
                        username = p.username,
                        displayName = p.displayName,
                        bio = p.bio,
                        avatarUrl = p.avatarUrl,
                        bannerUrl = asset.uri,
                        bannerMediaType = "image",
                        websiteUrl = p.websiteUrl,
                        youtubeHandle = p.youtubeHandle,
                        facebookHandle = p.facebookHandle,
                        instagramHandle = p.instagramHandle,
                        twitterHandle = p.twitterHandle
                    )
                }
            }
        }
    }

    val quickBannerPhotoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        val p = viewedProfile
        if (uri != null && p != null) {
            bannerScope.launch {
                val asset = copyPickedMediaToInternal(context, uri, "banners", "banner", "image")
                if (asset != null) {
                    viewModel.updateProfile(
                        username = p.username,
                        displayName = p.displayName,
                        bio = p.bio,
                        avatarUrl = p.avatarUrl,
                        bannerUrl = asset.uri,
                        bannerMediaType = "image",
                        websiteUrl = p.websiteUrl,
                        youtubeHandle = p.youtubeHandle,
                        facebookHandle = p.facebookHandle,
                        instagramHandle = p.instagramHandle,
                        twitterHandle = p.twitterHandle
                    )
                }
            }
        }
    }

    val quickBannerVideoFilesPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        val p = viewedProfile
        if (uri != null && p != null) {
            bannerScope.launch {
                val asset = copyPickedMediaToInternal(context, uri, "banners", "banner", "video")
                if (asset != null) {
                    viewModel.updateProfile(
                        username = p.username,
                        displayName = p.displayName,
                        bio = p.bio,
                        avatarUrl = p.avatarUrl,
                        bannerUrl = asset.uri,
                        bannerMediaType = "video",
                        websiteUrl = p.websiteUrl,
                        youtubeHandle = p.youtubeHandle,
                        facebookHandle = p.facebookHandle,
                        instagramHandle = p.instagramHandle,
                        twitterHandle = p.twitterHandle
                    )
                }
            }
        }
    }

    val quickBannerVideoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        val p = viewedProfile
        if (uri != null && p != null) {
            bannerScope.launch {
                val asset = copyPickedMediaToInternal(context, uri, "banners", "banner", "video")
                if (asset != null) {
                    viewModel.updateProfile(
                        username = p.username,
                        displayName = p.displayName,
                        bio = p.bio,
                        avatarUrl = p.avatarUrl,
                        bannerUrl = asset.uri,
                        bannerMediaType = "video",
                        websiteUrl = p.websiteUrl,
                        youtubeHandle = p.youtubeHandle,
                        facebookHandle = p.facebookHandle,
                        instagramHandle = p.instagramHandle,
                        twitterHandle = p.twitterHandle
                    )
                }
            }
        }
    }

    val profile = viewedProfile
    val hasWallpaper = themeWallpaper.uri.isNotBlank()

    if (profile == null) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(if (hasWallpaper) Color.Transparent else MaterialTheme.colorScheme.background),
            contentAlignment = Alignment.Center
        ) {
            CircularProgressIndicator(color = CrimsonRed)
        }
        return
    }

    val isFollowing = profile.userId in followingIds

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(if (hasWallpaper) Color.Transparent else MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(bottom = 28.dp)
    ) {
        item {
            // Overlapping Studio Hero Banner + Centered Creator Avatar
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(276.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(228.dp)
                        .clip(RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp))
                ) {
                    when {
                        profile.bannerUrl.isNotBlank() && profile.bannerMediaType == "video" -> {
                            VideoPlayerSurface(
                                videoUrl = profile.bannerUrl,
                                filterName = "Original",
                                overlayText = "",
                                overlayColorHex = "#FFFFFF",
                                trimStartMs = 0L,
                                trimEndMs = 0L,
                                isActive = true,
                                isMuted = true,
                                isUserPaused = false,
                                showErrorMessage = false,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                        profile.bannerUrl.isNotBlank() -> {
                            AsyncImage(
                                model = profile.bannerUrl,
                                imageLoader = gifImageLoader,
                                contentDescription = "Profile banner",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                        else -> {
                            Image(
                                painter = painterResource(id = R.drawable.upreel_studio_banner_1795219031177),
                                contentDescription = "Profile banner",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }

                    // Top status bar scrim + bottom feather scrim (leaving the middle crisp & vivid)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(86.dp)
                            .align(Alignment.TopCenter)
                            .background(
                                Brush.verticalGradient(
                                    listOf(
                                        ObsidianBlack.copy(alpha = 0.56f),
                                        Color.Transparent
                                    )
                                )
                            )
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(74.dp)
                            .align(Alignment.BottomCenter)
                            .background(
                                Brush.verticalGradient(
                                    listOf(
                                        Color.Transparent,
                                        ObsidianBlack.copy(alpha = 0.72f)
                                    )
                                )
                            )
                    )
                    // Signature Crimson -> Purple bottom accent border along banner edge
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(2.dp)
                            .align(Alignment.BottomCenter)
                            .background(
                                Brush.horizontalGradient(
                                    listOf(
                                        CrimsonRed,
                                        ElectricPurple,
                                        CrimsonRed
                                    )
                                )
                            )
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .statusBarsPadding()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (isNestedRoute) {
                            IconButton(
                                onClick = onBack,
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(ObsidianBlack.copy(alpha = 0.55f))
                                    .border(1.dp, CrispWhite.copy(alpha = 0.16f), CircleShape)
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = CrispWhite)
                            }
                        } else {
                            Spacer(Modifier.width(48.dp))
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            IconButton(
                                onClick = {
                                    val intent = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(
                                            Intent.EXTRA_TEXT,
                                            "Check out @${profile.username} on UpReel — Watch Shorts. Create More."
                                        )
                                    }
                                    context.startActivity(Intent.createChooser(intent, "Share Profile"))
                                },
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(ObsidianBlack.copy(alpha = 0.55f))
                                    .border(1.dp, CrispWhite.copy(alpha = 0.16f), CircleShape)
                                    .testTag("share_profile_button")
                            ) {
                                Icon(Icons.Rounded.Share, contentDescription = "Share profile", tint = CrispWhite)
                            }

                            if (isOwnProfile) {
                                IconButton(
                                    onClick = onOpenSettings,
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(ObsidianBlack.copy(alpha = 0.55f))
                                        .border(1.dp, CrispWhite.copy(alpha = 0.16f), CircleShape)
                                        .testTag("settings_button")
                                ) {
                                    Icon(Icons.Rounded.Settings, contentDescription = "Settings", tint = CrispWhite)
                                }
                            } else {
                                Box {
                                    IconButton(
                                        onClick = { showMoreMenu = true },
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .background(ObsidianBlack.copy(alpha = 0.55f))
                                            .border(1.dp, CrispWhite.copy(alpha = 0.16f), CircleShape)
                                    ) {
                                        Icon(Icons.Rounded.MoreVert, contentDescription = "Creator options", tint = CrispWhite)
                                    }
                                    DropdownMenu(
                                        expanded = showMoreMenu,
                                        onDismissRequest = { showMoreMenu = false }
                                    ) {
                                        DropdownMenuItem(
                                            text = { Text("Block @${profile.username}") },
                                            leadingIcon = { Icon(Icons.Rounded.Block, contentDescription = null) },
                                            onClick = {
                                                showMoreMenu = false
                                                viewModel.blockUser(profile.userId)
                                                if (isNestedRoute) onBack()
                                            }
                                        )
                                        DropdownMenuItem(
                                            text = { Text("Report Creator") },
                                            leadingIcon = { Icon(Icons.Rounded.Flag, contentDescription = null) },
                                            onClick = {
                                                showMoreMenu = false
                                                showReportDialog = true
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (profile.bannerUrl.isNotBlank() && profile.bannerMediaType == "video") {
                        Row(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(start = 14.dp, bottom = 14.dp)
                                .clip(RoundedCornerShape(50))
                                .background(ObsidianBlack.copy(alpha = 0.65f))
                                .border(1.dp, ElectricPurple.copy(alpha = 0.6f), RoundedCornerShape(50))
                                .padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.Videocam, contentDescription = null, tint = CrimsonRed, modifier = Modifier.size(14.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("LIVE BANNER", style = MaterialTheme.typography.labelSmall, color = CrispWhite)
                        }
                    }

                    if (isOwnProfile) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(end = 14.dp, bottom = 14.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(ObsidianBlack.copy(alpha = 0.7f))
                                    .border(1.dp, CrispWhite.copy(alpha = 0.25f), RoundedCornerShape(50))
                                    .clickable { showBannerQuickMenu = true }
                                    .padding(horizontal = 12.dp, vertical = 7.dp)
                                    .testTag("banner_quick_edit_pill"),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Rounded.PhotoCamera, contentDescription = "Change banner", tint = CrimsonRed, modifier = Modifier.size(15.dp))
                                Spacer(Modifier.width(5.dp))
                                Text("Banner", style = MaterialTheme.typography.labelSmall, color = CrispWhite)
                            }
                            DropdownMenu(
                                expanded = showBannerQuickMenu,
                                onDismissRequest = { showBannerQuickMenu = false }
                            ) {
                                DropdownMenuItem(
                                    text = { Text("Choose Photo Banner") },
                                    leadingIcon = { Icon(Icons.Rounded.Image, contentDescription = null, tint = ElectricPurple) },
                                    onClick = {
                                        showBannerQuickMenu = false
                                        val ok = runCatching {
                                            quickBannerPhotoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                        }.isSuccess
                                        if (!ok) runCatching { quickBannerPhotoFilesPicker.launch("image/*") }
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Browse Photo Files") },
                                    leadingIcon = { Icon(Icons.Rounded.FolderOpen, contentDescription = null, tint = ElectricPurple) },
                                    onClick = {
                                        showBannerQuickMenu = false
                                        runCatching { quickBannerPhotoFilesPicker.launch("image/*") }
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Choose Video Banner") },
                                    leadingIcon = { Icon(Icons.Rounded.Videocam, contentDescription = null, tint = CrimsonRed) },
                                    onClick = {
                                        showBannerQuickMenu = false
                                        val ok = runCatching {
                                            quickBannerVideoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly))
                                        }.isSuccess
                                        if (!ok) runCatching { quickBannerVideoFilesPicker.launch("video/*") }
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Profile & Theme Studio") },
                                    leadingIcon = { Icon(Icons.Rounded.Edit, contentDescription = null) },
                                    onClick = {
                                        showBannerQuickMenu = false
                                        showEditDialog = true
                                    }
                                )
                                if (profile.bannerUrl.isNotBlank()) {
                                    DropdownMenuItem(
                                        text = { Text("Reset to Default Banner") },
                                        leadingIcon = { Icon(Icons.Rounded.Close, contentDescription = null, tint = CrimsonRed) },
                                        onClick = {
                                            showBannerQuickMenu = false
                                            viewModel.updateProfile(
                                                username = profile.username,
                                                displayName = profile.displayName,
                                                bio = profile.bio,
                                                avatarUrl = profile.avatarUrl,
                                                bannerUrl = "",
                                                bannerMediaType = "",
                                                websiteUrl = profile.websiteUrl,
                                                youtubeHandle = profile.youtubeHandle,
                                                facebookHandle = profile.facebookHandle,
                                                instagramHandle = profile.instagramHandle,
                                                twitterHandle = profile.twitterHandle
                                            )
                                        }
                                    )
                                }
                            }
                        }
                    }
                }

                // Floating Creator Avatar overlapping the lower edge of the banner
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .size(106.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .size(102.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.linearGradient(listOf(CrimsonRed, ElectricPurple))
                            )
                            .padding(2.5.dp)
                            .clip(CircleShape)
                            .background(ObsidianBlack)
                            .padding(3.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        UserAvatar(
                            avatarUrl = profile.avatarUrl,
                            displayName = profile.displayName,
                            size = 92.dp,
                            borderColor = Color.Transparent,
                            onClick = if (isOwnProfile && !isUploadingPfp) {
                                { showPfpSheet = true }
                            } else null
                        )
                        if (isUploadingPfp) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(CircleShape)
                                    .background(ObsidianBlack.copy(alpha = 0.65f)),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(28.dp),
                                    color = CrimsonRed,
                                    strokeWidth = 2.5.dp
                                )
                            }
                        }
                    }

                    if (isOwnProfile) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(CrimsonRed)
                                .border(2.dp, ObsidianBlack, CircleShape)
                                .clickable(enabled = !isUploadingPfp) { showPfpSheet = true }
                                .testTag("profile_avatar_upload_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PhotoCamera,
                                contentDescription = "Upload profile picture",
                                tint = CrispWhite,
                                modifier = Modifier.size(17.dp)
                            )
                        }
                    }
                }
            }
        }

        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Spacer(Modifier.height(8.dp))
                Text(
                    text = profile.displayName,
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "@${profile.username}",
                    style = MaterialTheme.typography.labelLarge,
                    color = ElectricPurple
                )
                if (profile.bio.isNotBlank()) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = profile.bio,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }

                // Website, YouTube, Facebook, Instagram, Twitter/X Links
                val socialLinks = listOfNotNull(
                    buildSocialProfileUrl("website", profile.websiteUrl)?.let {
                        SocialChipItem("Website", Icons.Rounded.Language, ElectricPurple, it, "profile_website_link")
                    },
                    buildSocialProfileUrl("youtube", profile.youtubeHandle)?.let {
                        SocialChipItem("YouTube", Icons.Rounded.PlayCircleFilled, Color(0xFFFF0000), it, "profile_youtube_link")
                    },
                    buildSocialProfileUrl("facebook", profile.facebookHandle)?.let {
                        SocialChipItem("Facebook", Icons.Rounded.Public, Color(0xFF1877F2), it, "profile_facebook_link")
                    },
                    buildSocialProfileUrl("instagram", profile.instagramHandle)?.let {
                        SocialChipItem("Instagram", Icons.Rounded.CameraAlt, Color(0xFFE1306C), it, "profile_instagram_link")
                    },
                    buildSocialProfileUrl("twitter", profile.twitterHandle)?.let {
                        SocialChipItem("Twitter / X", Icons.Rounded.AlternateEmail, CrispWhite, it, "profile_twitter_link")
                    }
                )

                if (socialLinks.isNotEmpty()) {
                    Spacer(Modifier.height(12.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        socialLinks.forEach { item ->
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.9f))
                                    .border(1.dp, item.accent.copy(alpha = 0.45f), RoundedCornerShape(50))
                                    .clickable { openExternalUrl(context, item.url) }
                                    .padding(horizontal = 12.dp, vertical = 7.dp)
                                    .testTag(item.testTag),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = item.icon,
                                    contentDescription = item.label,
                                    tint = item.accent,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = item.label,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(Modifier.width(4.dp))
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                                    contentDescription = null,
                                    tint = SlateText,
                                    modifier = Modifier.size(12.dp)
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(16.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (hasWallpaper) 0.78f else 0.92f))
                        .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = if (hasWallpaper) 0.45f else 0.15f), RoundedCornerShape(18.dp))
                        .padding(vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    ProfileStat(
                        count = profile.followingCount,
                        label = "Following",
                        onClick = { if (isOwnProfile) showConnectionsDialog = "Following" }
                    )
                    ProfileStat(
                        count = profile.followersCount,
                        label = "Followers",
                        onClick = { if (isOwnProfile) showConnectionsDialog = "Followers" }
                    )
                    ProfileStat(
                        count = profile.likesReceivedCount,
                        label = "Likes",
                        onClick = {}
                    )
                }

                Spacer(Modifier.height(16.dp))

                if (isOwnProfile) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = { showEditDialog = true },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("edit_profile_button"),
                            shape = RoundedCornerShape(50),
                            colors = ButtonDefaults.buttonColors(containerColor = CrimsonRed, contentColor = CrispWhite)
                        ) {
                            Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Edit Profile")
                        }
                        OutlinedButton(
                            onClick = onOpenSettings,
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("profile_settings_pill"),
                            shape = RoundedCornerShape(50)
                        ) {
                            Icon(Icons.Rounded.Settings, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Settings")
                        }
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = { viewModel.toggleFollow(profile) },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("profile_follow_button"),
                            shape = RoundedCornerShape(50),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isFollowing) ObsidianSurfaceVariant else CrimsonRed,
                                contentColor = CrispWhite
                            )
                        ) {
                            Text(if (isFollowing) "Following" else "Follow")
                        }
                        if (profile.allowMessages) {
                            OutlinedButton(
                                onClick = { onOpenChat(profile.userId) },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("profile_message_button"),
                                shape = RoundedCornerShape(50)
                            ) {
                                Icon(Icons.Rounded.ChatBubbleOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Message")
                            }
                        }
                    }
                }

                Spacer(Modifier.height(18.dp))

                // Uploaded, Reposts, Liked tabs
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (hasWallpaper) 0.78f else 0.92f))
                        .padding(4.dp)
                ) {
                    val tabs = if (isOwnProfile) listOf("Shorts", "Reposts", "Liked") else listOf("Shorts")
                    tabs.forEach { tab ->
                        val selected = activeTab == tab
                        val count = when (tab) {
                            "Shorts" -> creatorVideos.size
                            "Reposts" -> repostedVideos.size
                            else -> likedVideos.size
                        }
                        val tabIcon = when (tab) {
                            "Shorts" -> Icons.Rounded.VideoLibrary
                            "Reposts" -> Icons.Rounded.Repeat
                            else -> Icons.Rounded.Favorite
                        }
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (selected) ElectricPurple else Color.Transparent)
                                .clickable { activeTab = tab }
                                .padding(vertical = 10.dp)
                                .testTag("profile_tab_${tab.lowercase()}"),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = tabIcon,
                                contentDescription = null,
                                tint = if (selected) CrispWhite else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(5.dp))
                            Text(
                                text = "$tab ($count)",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (selected) CrispWhite else MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1
                            )
                        }
                    }
                }

                Spacer(Modifier.height(14.dp))
            }
        }

        val displayedVideos = when (activeTab) {
            "Shorts" -> creatorVideos
            "Reposts" -> repostedVideos
            else -> likedVideos
        }

        if (displayedVideos.isEmpty()) {
            item {
                EmptyReelState(
                    title = when (activeTab) {
                        "Shorts" -> "No Uploaded Shorts"
                        "Reposts" -> "No Reposted Shorts Yet"
                        else -> "No Liked Shorts Yet"
                    },
                    subtitle = when {
                        activeTab == "Shorts" && isOwnProfile ->
                            "Record or upload your first Short to build your UpReel channel."
                        activeTab == "Reposts" ->
                            "Tap Share -> Repost on any Short to spotlight it on your profile."
                        else ->
                            "Videos you heart in the Shorts feed appear here."
                    },
                    actionLabel = if (activeTab == "Shorts" && isOwnProfile) "Create Short" else null,
                    onAction = if (activeTab == "Shorts" && isOwnProfile) onOpenCreate else null
                )
            }
        } else {
            item {
                Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        AdaptiveVideoGrid(
                            videos = displayedVideos,
                            onOpenVideo = onOpenVideo,
                            animatedThumbnails = appSettings.animatedThumbnails
                        )
                        if (isOwnProfile && activeTab == "Shorts") {
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = "Manage Uploaded Shorts",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            displayedVideos.forEach { video ->
                                ManageOwnVideoRow(
                                    video = video,
                                    onWatch = { onOpenVideo(video.id) },
                                    onDelete = { viewModel.deleteVideo(video.id) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showEditDialog) {
        EditProfileDialog(
            profile = profile,
            currentWallpaper = themeWallpaper,
            onDismiss = { showEditDialog = false },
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
                    if (ok) showEditDialog = false
                }
            }
        )
    }

    if (showReportDialog) {
        ReportDialog(
            title = "Report @${profile.username}",
            onDismiss = { showReportDialog = false },
            onSubmit = { reason, details ->
                viewModel.reportContent(profile.userId, "", reason, details)
                showReportDialog = false
            }
        )
    }

    if (showPfpSheet && isOwnProfile) {
        PfpUploadBottomSheet(
            currentAvatarUrl = profile.avatarUrl,
            displayName = profile.displayName,
            onDismiss = { showPfpSheet = false },
            onAvatarSelected = { newAvatarUrl, onFinished ->
                isUploadingPfp = true
                viewModel.updateProfileAvatar(newAvatarUrl) {
                    isUploadingPfp = false
                    onFinished()
                }
            }
        )
    }

    showConnectionsDialog?.let { mode ->
        ConnectionsDialog(
            mode = mode,
            viewModel = viewModel,
            onDismiss = { showConnectionsDialog = null },
            onOpenCreator = { uid ->
                showConnectionsDialog = null
                onOpenChat(uid)
            }
        )
    }
}

private data class SocialChipItem(
    val label: String,
    val icon: ImageVector,
    val accent: Color,
    val url: String,
    val testTag: String
)

data class EditProfileFormResult(
    val username: String,
    val displayName: String,
    val bio: String,
    val avatarUrl: String,
    val bannerUrl: String,
    val bannerMediaType: String,
    val websiteUrl: String,
    val youtubeHandle: String,
    val facebookHandle: String,
    val instagramHandle: String,
    val twitterHandle: String
)

@Composable
private fun ManageOwnVideoRow(
    video: ShortVideo,
    onWatch: () -> Unit,
    onDelete: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.92f))
            .clickable(onClick = onWatch)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = video.title.ifBlank { video.caption }.ifBlank { "Untitled Short" },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "${video.viewsCount} views • ${video.likesCount} likes • ${video.visibility}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        IconButton(onClick = onDelete) {
            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete Short", tint = CrimsonRed)
        }
    }
}

@Composable
private fun ProfileStat(
    count: Long,
    label: String,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 4.dp)
    ) {
        Text(
            text = formatCompactCount(count),
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
fun EditProfileDialog(
    profile: UserProfile,
    currentWallpaper: ThemeWallpaperConfig,
    onDismiss: () -> Unit,
    onSelectWallpaper: (uri: String, mediaType: String) -> Unit,
    onUpdateWallpaperDim: (Float) -> Unit = {},
    onClearWallpaper: () -> Unit,
    onSave: (EditProfileFormResult) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val gifImageLoader = rememberGifImageLoader()

    var username by remember { mutableStateOf(profile.username) }
    var displayName by remember { mutableStateOf(profile.displayName) }
    var bio by remember { mutableStateOf(profile.bio) }
    var avatarUrl by remember { mutableStateOf(profile.avatarUrl) }
    var bannerUrl by remember { mutableStateOf(profile.bannerUrl) }
    var bannerMediaType by remember { mutableStateOf(profile.bannerMediaType) }
    var websiteUrl by remember { mutableStateOf(profile.websiteUrl) }
    var youtubeHandle by remember { mutableStateOf(profile.youtubeHandle) }
    var facebookHandle by remember { mutableStateOf(profile.facebookHandle) }
    var instagramHandle by remember { mutableStateOf(profile.instagramHandle) }
    var twitterHandle by remember { mutableStateOf(profile.twitterHandle) }
    var isImportingMedia by remember { mutableStateOf(false) }
    var mediaImportError by remember { mutableStateOf<String?>(null) }
    var showPfpSheet by remember { mutableStateOf(false) }

    val bannerPhotoFilesPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            isImportingMedia = true
            mediaImportError = null
            scope.launch {
                val asset = copyPickedMediaToInternal(context, uri, "banners", "banner", "image")
                isImportingMedia = false
                if (asset != null) {
                    bannerUrl = asset.uri
                    bannerMediaType = "image"
                } else {
                    mediaImportError = "Could not load selected banner photo."
                }
            }
        }
    }

    val bannerPhotoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            isImportingMedia = true
            mediaImportError = null
            scope.launch {
                val asset = copyPickedMediaToInternal(context, uri, "banners", "banner", "image")
                isImportingMedia = false
                if (asset != null) {
                    bannerUrl = asset.uri
                    bannerMediaType = "image"
                } else {
                    mediaImportError = "Could not load selected banner photo."
                }
            }
        }
    }

    val bannerVideoFilesPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            isImportingMedia = true
            mediaImportError = null
            scope.launch {
                val asset = copyPickedMediaToInternal(context, uri, "banners", "banner", "video")
                isImportingMedia = false
                if (asset != null) {
                    bannerUrl = asset.uri
                    bannerMediaType = "video"
                } else {
                    mediaImportError = "Could not load selected banner video."
                }
            }
        }
    }

    val bannerVideoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            isImportingMedia = true
            mediaImportError = null
            scope.launch {
                val asset = copyPickedMediaToInternal(context, uri, "banners", "banner", "video")
                isImportingMedia = false
                if (asset != null) {
                    bannerUrl = asset.uri
                    bannerMediaType = "video"
                } else {
                    mediaImportError = "Could not load selected banner video."
                }
            }
        }
    }

    val wallpaperPhotoFilesPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            isImportingMedia = true
            mediaImportError = null
            scope.launch {
                val asset = copyPickedMediaToInternal(context, uri, "wallpapers", "wallpaper", "image")
                isImportingMedia = false
                if (asset != null) {
                    onSelectWallpaper(asset.uri, "image")
                } else {
                    mediaImportError = "Could not load selected wallpaper photo."
                }
            }
        }
    }

    val wallpaperPhotoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            isImportingMedia = true
            mediaImportError = null
            scope.launch {
                val asset = copyPickedMediaToInternal(context, uri, "wallpapers", "wallpaper", "image")
                isImportingMedia = false
                if (asset != null) {
                    onSelectWallpaper(asset.uri, "image")
                } else {
                    mediaImportError = "Could not load selected wallpaper photo."
                }
            }
        }
    }

    val wallpaperVideoFilesPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            isImportingMedia = true
            mediaImportError = null
            scope.launch {
                val asset = copyPickedMediaToInternal(context, uri, "wallpapers", "wallpaper", "video")
                isImportingMedia = false
                if (asset != null) {
                    onSelectWallpaper(asset.uri, "video")
                } else {
                    mediaImportError = "Could not load selected wallpaper video."
                }
            }
        }
    }

    val wallpaperVideoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            isImportingMedia = true
            mediaImportError = null
            scope.launch {
                val asset = copyPickedMediaToInternal(context, uri, "wallpapers", "wallpaper", "video")
                isImportingMedia = false
                if (asset != null) {
                    onSelectWallpaper(asset.uri, "video")
                } else {
                    mediaImportError = "Could not load selected wallpaper video."
                }
            }
        }
    }

    if (showPfpSheet) {
        PfpUploadBottomSheet(
            currentAvatarUrl = avatarUrl,
            displayName = displayName,
            onDismiss = { showPfpSheet = false },
            onAvatarSelected = { newUri, onFinished ->
                avatarUrl = newUri
                onFinished()
            }
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ObsidianSurface,
        titleContentColor = CrispWhite,
        title = { Text("Edit Profile & Studio Theme") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 500.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (isImportingMedia) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), color = CrimsonRed, strokeWidth = 2.dp)
                        Text("Processing selected media...", style = MaterialTheme.typography.labelMedium, color = ElectricPurple)
                    }
                }
                if (mediaImportError != null) {
                    Text(
                        text = mediaImportError!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = CrimsonRed
                    )
                }

                // Live Profile Banner & Avatar Preview Card
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(ObsidianSurfaceVariant)
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = when {
                                bannerUrl.isBlank() -> "Channel Banner: Studio Default"
                                bannerMediaType == "video" -> "Channel Banner: Live Video"
                                else -> "Channel Banner: Custom Photo"
                            },
                            style = MaterialTheme.typography.labelLarge,
                            color = CrispWhite
                        )
                        if (bannerUrl.isNotBlank()) {
                            IconButton(
                                onClick = {
                                    bannerUrl = ""
                                    bannerMediaType = ""
                                },
                                modifier = Modifier.size(28.dp)
                            ) {
                                Icon(Icons.Rounded.Close, contentDescription = "Clear banner", tint = SlateText, modifier = Modifier.size(16.dp))
                            }
                        }
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(114.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(92.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .border(1.dp, SubtleBorder, RoundedCornerShape(12.dp))
                        ) {
                            when {
                                bannerUrl.isNotBlank() && bannerMediaType == "video" -> {
                                    VideoPlayerSurface(
                                        videoUrl = bannerUrl,
                                        filterName = "Original",
                                        overlayText = "",
                                        overlayColorHex = "#FFFFFF",
                                        trimStartMs = 0L,
                                        trimEndMs = 0L,
                                        isActive = true,
                                        isMuted = true,
                                        isUserPaused = false,
                                        showErrorMessage = false,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                                bannerUrl.isNotBlank() -> {
                                    AsyncImage(
                                        model = bannerUrl,
                                        imageLoader = gifImageLoader,
                                        contentDescription = "Banner preview",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                                else -> {
                                    Image(
                                        painter = painterResource(id = R.drawable.upreel_studio_banner_1795219031177),
                                        contentDescription = "Default banner preview",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                            }
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(2.dp)
                                    .align(Alignment.BottomCenter)
                                    .background(Brush.horizontalGradient(listOf(CrimsonRed, ElectricPurple)))
                            )
                        }
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(ObsidianSurfaceVariant)
                                .padding(2.dp)
                        ) {
                            UserAvatar(
                                avatarUrl = avatarUrl,
                                displayName = displayName,
                                size = 44.dp,
                                onClick = { showPfpSheet = true }
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedButton(
                            onClick = { showPfpSheet = true },
                            modifier = Modifier.weight(1f).testTag("pick_avatar_button"),
                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 6.dp)
                        ) {
                            Icon(Icons.Rounded.PhotoCamera, contentDescription = null, modifier = Modifier.size(14.dp), tint = CrimsonRed)
                            Spacer(Modifier.width(3.dp))
                            Text("PFP", style = MaterialTheme.typography.labelSmall, maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = {
                                val ok = runCatching {
                                    bannerPhotoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                }.isSuccess
                                if (!ok) runCatching { bannerPhotoFilesPicker.launch("image/*") }
                            },
                            modifier = Modifier.weight(1f).testTag("pick_banner_photo_button"),
                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 6.dp)
                        ) {
                            Icon(Icons.Rounded.Image, contentDescription = null, modifier = Modifier.size(14.dp))
                            Spacer(Modifier.width(3.dp))
                            Text("Photo", style = MaterialTheme.typography.labelSmall, maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = {
                                val ok = runCatching {
                                    bannerVideoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly))
                                }.isSuccess
                                if (!ok) runCatching { bannerVideoFilesPicker.launch("video/*") }
                            },
                            modifier = Modifier.weight(1f).testTag("pick_banner_video_button"),
                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 6.dp)
                        ) {
                            Icon(Icons.Rounded.Videocam, contentDescription = null, modifier = Modifier.size(14.dp))
                            Spacer(Modifier.width(3.dp))
                            Text("Video", style = MaterialTheme.typography.labelSmall, maxLines = 1)
                        }
                    }
                }

                // Theme Wallpaper Visual Studio Card
                val hasWallpaper = currentWallpaper.uri.isNotBlank()
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(ObsidianSurfaceVariant)
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Wallpaper, contentDescription = null, tint = ElectricPurple, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = when {
                                    !hasWallpaper -> "Theme Wallpaper: Default"
                                    currentWallpaper.mediaType == "video" -> "Theme Wallpaper: Video active"
                                    else -> "Theme Wallpaper: Photo active"
                                },
                                style = MaterialTheme.typography.labelLarge,
                                color = CrispWhite
                            )
                        }
                        if (hasWallpaper) {
                            IconButton(onClick = onClearWallpaper, modifier = Modifier.size(28.dp)) {
                                Icon(Icons.Rounded.Close, contentDescription = "Reset wallpaper", tint = SlateText, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                    if (hasWallpaper) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(72.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .border(1.dp, ElectricPurple.copy(alpha = 0.4f), RoundedCornerShape(10.dp))
                        ) {
                            ThemeWallpaperBackdrop(
                                uri = currentWallpaper.uri,
                                mediaType = currentWallpaper.mediaType,
                                modifier = Modifier.fillMaxSize()
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(ObsidianBlack.copy(alpha = currentWallpaper.dimAlpha))
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Dimming", style = MaterialTheme.typography.labelSmall, color = SlateText)
                            Text("${(currentWallpaper.dimAlpha * 100f).roundToInt()}%", style = MaterialTheme.typography.labelSmall, color = ElectricPurple)
                        }
                        Slider(
                            value = currentWallpaper.dimAlpha,
                            onValueChange = onUpdateWallpaperDim,
                            valueRange = 0.10f..0.82f,
                            colors = SliderDefaults.colors(
                                thumbColor = CrimsonRed,
                                activeTrackColor = CrimsonRed,
                                inactiveTrackColor = SubtleBorder
                            )
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = {
                                val ok = runCatching {
                                    wallpaperPhotoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                }.isSuccess
                                if (!ok) runCatching { wallpaperPhotoFilesPicker.launch("image/*") }
                            },
                            modifier = Modifier.weight(1f).testTag("pick_wallpaper_photo_button"),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)
                        ) {
                            Icon(Icons.Rounded.Image, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Photo", style = MaterialTheme.typography.labelMedium, maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = {
                                val ok = runCatching {
                                    wallpaperVideoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly))
                                }.isSuccess
                                if (!ok) runCatching { wallpaperVideoFilesPicker.launch("video/*") }
                            },
                            modifier = Modifier.weight(1f).testTag("pick_wallpaper_video_button"),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)
                        ) {
                            Icon(Icons.Rounded.Videocam, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Video", style = MaterialTheme.typography.labelMedium, maxLines = 1)
                        }
                    }
                }

                HorizontalDivider(color = SubtleBorder)

                OutlinedTextField(
                    value = username,
                    onValueChange = { username = it.lowercase().replace(Regex("[^a-z0-9_.]"), "").take(30) },
                    label = { Text("Username") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = displayName,
                    onValueChange = { displayName = it.take(50) },
                    label = { Text("Display Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = bio,
                    onValueChange = { bio = it.take(200) },
                    label = { Text("Bio") },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )

                Text(
                    text = "Website & Social Apps",
                    style = MaterialTheme.typography.labelLarge,
                    color = ElectricPurple
                )
                OutlinedTextField(
                    value = websiteUrl,
                    onValueChange = { websiteUrl = it.take(200) },
                    label = { Text("Website URL") },
                    placeholder = { Text("https://yoursite.com") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("edit_website_input")
                )
                OutlinedTextField(
                    value = youtubeHandle,
                    onValueChange = { youtubeHandle = it.take(120) },
                    label = { Text("YouTube (@handle or URL)") },
                    placeholder = { Text("@yourchannel") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("edit_youtube_input")
                )
                OutlinedTextField(
                    value = facebookHandle,
                    onValueChange = { facebookHandle = it.take(120) },
                    label = { Text("Facebook (username or URL)") },
                    placeholder = { Text("your.page") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("edit_facebook_input")
                )
                OutlinedTextField(
                    value = instagramHandle,
                    onValueChange = { instagramHandle = it.take(120) },
                    label = { Text("Instagram (@handle or URL)") },
                    placeholder = { Text("@yourhandle") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("edit_instagram_input")
                )
                OutlinedTextField(
                    value = twitterHandle,
                    onValueChange = { twitterHandle = it.take(120) },
                    label = { Text("Twitter / X (@handle or URL)") },
                    placeholder = { Text("@yourhandle") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("edit_twitter_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        EditProfileFormResult(
                            username = username,
                            displayName = displayName,
                            bio = bio,
                            avatarUrl = avatarUrl,
                            bannerUrl = bannerUrl,
                            bannerMediaType = bannerMediaType,
                            websiteUrl = websiteUrl,
                            youtubeHandle = youtubeHandle,
                            facebookHandle = facebookHandle,
                            instagramHandle = instagramHandle,
                            twitterHandle = twitterHandle
                        )
                    )
                },
                enabled = username.length >= 3 && displayName.isNotBlank() && !isImportingMedia,
                colors = ButtonDefaults.buttonColors(containerColor = CrimsonRed, contentColor = CrispWhite),
                modifier = Modifier.testTag("save_profile_button")
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = SlateText)
            }
        }
    )
}

@Composable
private fun ConnectionsDialog(
    mode: String,
    viewModel: UpReelViewModel,
    onDismiss: () -> Unit,
    onOpenCreator: (String) -> Unit
) {
    val following by viewModel.followingList.collectAsStateWithLifecycle()
    val followers by viewModel.followersList.collectAsStateWithLifecycle()
    val itemsList = if (mode == "Following") following else followers

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ObsidianSurface,
        titleContentColor = CrispWhite,
        title = { Text(mode) },
        text = {
            if (itemsList.isEmpty()) {
                Text("No $mode yet.", color = SlateText, style = MaterialTheme.typography.bodyMedium)
            } else {
                LazyColumn(
                    modifier = Modifier.height(260.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(itemsList, key = { it.id }) { edge ->
                        val uid = if (mode == "Following") edge.targetUserId else edge.userId
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(ObsidianSurfaceVariant)
                                .clickable { onOpenCreator(uid) }
                                .padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            UserAvatar(avatarUrl = edge.avatarUrl, displayName = edge.displayName, size = 38.dp)
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Text(edge.displayName.ifBlank { "Creator" }, color = CrispWhite, style = MaterialTheme.typography.titleSmall)
                                Text("@${edge.username}", color = SlateText, style = MaterialTheme.typography.labelSmall)
                            }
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
