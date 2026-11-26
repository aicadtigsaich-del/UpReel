package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AlternateEmail
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Sms
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.media.downloadShortVideoToDownloads
import com.example.data.model.ShortVideo
import com.example.data.model.UiState
import com.example.ui.components.EmptyReelState
import com.example.ui.components.SyncedAudioTrackPlayer
import com.example.ui.components.UpReelBrandBadge
import com.example.ui.components.UserAvatar
import com.example.ui.components.VideoCommentsBottomSheet
import com.example.ui.components.VideoPlayerSurface
import com.example.ui.components.formatCompactCount
import com.example.ui.theme.CrimsonRed
import com.example.ui.theme.CrispWhite
import com.example.ui.theme.ElectricPurple
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceVariant
import com.example.ui.theme.SlateText
import com.example.ui.theme.SubtleBorder
import com.example.ui.viewmodel.UpReelViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeFeedScreen(
    viewModel: UpReelViewModel,
    initialVideoId: String? = null,
    onOpenCreate: () -> Unit,
    onOpenCreatorProfile: (String) -> Unit,
    onHashtagClick: (String) -> Unit
) {
    val videosState by viewModel.publicVideos.collectAsStateWithLifecycle()
    val likedIds by viewModel.likedVideoIds.collectAsStateWithLifecycle()
    val followingIds by viewModel.followingIds.collectAsStateWithLifecycle()
    val creators by viewModel.creators.collectAsStateWithLifecycle()
    val currentProfileState by viewModel.currentUserProfile.collectAsStateWithLifecycle()

    val creatorAvatarLookup = remember(creators, currentProfileState) {
        buildMap {
            creators.forEach { if (it.avatarUrl.isNotBlank()) put(it.userId, it.avatarUrl) }
            (currentProfileState as? UiState.Success)?.data?.let { me ->
                put(me.userId, me.avatarUrl)
            }
        }
    }

    var feedTab by remember { mutableStateOf("For You") }
    var isMuted by remember { mutableStateOf(false) }
    var activeCommentsVideo by remember { mutableStateOf<ShortVideo?>(null) }
    var activeShareVideo by remember { mutableStateOf<ShortVideo?>(null) }
    var reportTargetVideo by remember { mutableStateOf<ShortVideo?>(null) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBlack)
    ) {
        when (val state = videosState) {
            UiState.Loading -> {
                CircularProgressIndicator(
                    modifier = Modifier.align(Alignment.Center),
                    color = CrimsonRed
                )
            }
            is UiState.Error -> {
                EmptyReelState(
                    title = "Couldn't load Shorts",
                    subtitle = state.message,
                    modifier = Modifier.align(Alignment.Center)
                )
            }
            is UiState.Success -> {
                val filteredVideos = remember(state.data, feedTab, followingIds) {
                    val base = if (feedTab == "Following") {
                        state.data.filter { it.creatorId in followingIds || it.creatorId == viewModel.currentUserId }
                    } else {
                        state.data
                    }
                    if (!initialVideoId.isNullOrBlank()) {
                        val idx = base.indexOfFirst { it.id == initialVideoId }
                        if (idx > 0) {
                            listOf(base[idx]) + base.filterIndexed { i, _ -> i != idx }
                        } else base
                    } else base
                }

                if (filteredVideos.isEmpty()) {
                    EmptyReelState(
                        title = if (feedTab == "Following") "No Following Shorts Yet" else "No Shorts Yet",
                        subtitle = if (feedTab == "Following")
                            "Follow creators in Discover or switch to For You to watch Shorts."
                        else
                            "Be the first to record or upload a Short on UpReel!",
                        actionLabel = "Create a Short",
                        onAction = onOpenCreate,
                        modifier = Modifier.align(Alignment.Center)
                    )
                } else {
                    val pagerState = rememberPagerState(pageCount = { filteredVideos.size })
                    val viewedSet = remember { mutableSetOf<String>() }

                    LaunchedEffect(pagerState.currentPage, filteredVideos) {
                        val activeVideo = filteredVideos.getOrNull(pagerState.currentPage)
                        if (activeVideo != null && viewedSet.add(activeVideo.id)) {
                            viewModel.recordVideoView(activeVideo.id)
                        }
                    }

                    VerticalPager(
                        state = pagerState,
                        key = { index -> filteredVideos[index].id },
                        modifier = Modifier.fillMaxSize(),
                        beyondViewportPageCount = 1
                    ) { page ->
                        val video = filteredVideos[page]
                        val isActive = page == pagerState.currentPage
                        val isLiked = video.id in likedIds
                        val isFollowing = video.creatorId in followingIds
                        val liveAvatarUrl = creatorAvatarLookup[video.creatorId] ?: video.creatorAvatarUrl

                        ShortReelPage(
                            video = video,
                            resolvedAvatarUrl = liveAvatarUrl,
                            isActive = isActive,
                            isMuted = isMuted,
                            isLiked = isLiked,
                            isFollowing = isFollowing,
                            isOwnVideo = video.creatorId == viewModel.currentUserId,
                            onToggleMute = { isMuted = !isMuted },
                            onToggleLike = { viewModel.toggleLike(video) },
                            onDoubleTapLike = { if (!isLiked) viewModel.toggleLike(video) },
                            onToggleFollow = {
                                viewModel.toggleFollowById(
                                    creatorId = video.creatorId,
                                    creatorUsername = video.creatorUsername,
                                    creatorDisplayName = video.creatorDisplayName,
                                    creatorAvatarUrl = liveAvatarUrl
                                )
                            },
                            onOpenComments = { activeCommentsVideo = video },
                            onOpenCreator = { onOpenCreatorProfile(video.creatorId) },
                            onHashtagClick = onHashtagClick,
                            onReport = { reportTargetVideo = video },
                            onShare = { activeShareVideo = video }
                        )
                    }
                }
            }
        }

        // Floating Top Feed Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            UpReelBrandBadge()

            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(ObsidianBlack.copy(alpha = 0.55f))
                    .border(1.dp, CrispWhite.copy(alpha = 0.14f), RoundedCornerShape(50))
                    .padding(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                listOf("For You", "Following").forEach { tab ->
                    val selected = feedTab == tab
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(if (selected) CrimsonRed else Color.Transparent)
                            .clickable { feedTab = tab }
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                            .testTag("feed_tab_${tab.lowercase().replace(" ", "_")}")
                    ) {
                        Text(
                            text = tab,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (selected) CrispWhite else CrispWhite.copy(alpha = 0.72f)
                        )
                    }
                }
            }
        }
    }

    activeCommentsVideo?.let { video ->
        VideoCommentsBottomSheet(
            video = video,
            viewModel = viewModel,
            onDismiss = { activeCommentsVideo = null },
            onCreatorClick = { uid ->
                activeCommentsVideo = null
                onOpenCreatorProfile(uid)
            }
        )
    }

    activeShareVideo?.let { video ->
        ShareShortBottomSheet(
            video = video,
            viewModel = viewModel,
            onDismiss = { activeShareVideo = null },
            onReport = {
                activeShareVideo = null
                reportTargetVideo = video
            }
        )
    }

    reportTargetVideo?.let { video ->
        ReportDialog(
            title = "Report Short by @${video.creatorUsername}",
            onDismiss = { reportTargetVideo = null },
            onSubmit = { reason, details ->
                viewModel.reportContent(video.creatorId, video.id, reason, details)
                reportTargetVideo = null
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ShortReelPage(
    video: ShortVideo,
    resolvedAvatarUrl: String,
    isActive: Boolean,
    isMuted: Boolean,
    isLiked: Boolean,
    isFollowing: Boolean,
    isOwnVideo: Boolean,
    onToggleMute: () -> Unit,
    onToggleLike: () -> Unit,
    onDoubleTapLike: () -> Unit,
    onToggleFollow: () -> Unit,
    onOpenComments: () -> Unit,
    onOpenCreator: () -> Unit,
    onHashtagClick: (String) -> Unit,
    onReport: () -> Unit,
    onShare: () -> Unit
) {
    val context = LocalContext.current
    var isUserPaused by remember(video.id) { mutableStateOf(false) }
    var showHeartBurst by remember { mutableStateOf(false) }
    var progress by remember(video.id) { mutableFloatStateOf(0f) }
    var positionMs by remember(video.id) { mutableLongStateOf(0L) }
    var totalDurationMs by remember(video.id) { mutableLongStateOf(video.durationMs.coerceAtLeast(1L)) }
    var seekRequestPositionMs by remember(video.id) { mutableStateOf<Long?>(null) }
    var seekRequestNonce by remember(video.id) { mutableIntStateOf(0) }

    LaunchedEffect(showHeartBurst) {
        if (showHeartBurst) {
            delay(650L)
            showHeartBurst = false
        }
    }

    val likeScale by animateFloatAsState(
        targetValue = if (isLiked) 1.18f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "likeScale"
    )

    val discTransition = rememberInfiniteTransition(label = "musicDisc")
    val discRotation by discTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "discAngle"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(video.id) {
                detectTapGestures(
                    onTap = { isUserPaused = !isUserPaused },
                    onDoubleTap = {
                        showHeartBurst = true
                        onDoubleTapLike()
                    }
                )
            }
    ) {
        VideoPlayerSurface(
            videoUrl = video.videoUrl,
            filterName = video.filterName,
            overlayText = video.overlayText,
            overlayColorHex = video.overlayColorHex,
            trimStartMs = video.trimStartMs,
            trimEndMs = video.trimEndMs,
            isActive = isActive,
            isMuted = if (video.musicUrl.isNotBlank()) true else isMuted,
            isUserPaused = isUserPaused,
            thumbnailUrl = video.thumbnailUrl,
            seekRequestPositionMs = seekRequestPositionMs,
            seekRequestNonce = seekRequestNonce,
            modifier = Modifier.fillMaxSize(),
            onProgressChange = { progress = it },
            onPositionChange = { pos, dur ->
                positionMs = pos
                if (dur > 0L) totalDurationMs = dur
            }
        )

        if (video.musicUrl.isNotBlank()) {
            SyncedAudioTrackPlayer(
                musicUrl = video.musicUrl,
                isActive = isActive,
                isMuted = isMuted,
                isUserPaused = isUserPaused
            )
        }

        // Bottom readability scrim
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(290.dp)
                .align(Alignment.BottomCenter)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.Transparent,
                            ObsidianBlack.copy(alpha = 0.72f),
                            ObsidianBlack.copy(alpha = 0.94f)
                        )
                    )
                )
        )

        // Pause indicator
        AnimatedVisibility(
            visible = isUserPaused,
            enter = fadeIn() + scaleIn(),
            exit = fadeOut() + scaleOut(),
            modifier = Modifier.align(Alignment.Center)
        ) {
            Box(
                modifier = Modifier
                    .size(72.dp)
                    .clip(CircleShape)
                    .background(ObsidianBlack.copy(alpha = 0.6f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.PlayArrow,
                    contentDescription = "Paused",
                    tint = CrispWhite,
                    modifier = Modifier.size(42.dp)
                )
            }
        }

        // Double-tap heart burst
        AnimatedVisibility(
            visible = showHeartBurst,
            enter = scaleIn(spring(dampingRatio = Spring.DampingRatioMediumBouncy)) + fadeIn(),
            exit = fadeOut() + scaleOut(),
            modifier = Modifier.align(Alignment.Center)
        ) {
            Icon(
                imageVector = Icons.Filled.Favorite,
                contentDescription = null,
                tint = CrimsonRed,
                modifier = Modifier.size(96.dp)
            )
        }

        // Right Action Rail
        Column(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 12.dp, bottom = 22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(contentAlignment = Alignment.BottomCenter) {
                UserAvatar(
                    avatarUrl = resolvedAvatarUrl,
                    displayName = video.creatorDisplayName,
                    size = 48.dp,
                    borderColor = CrispWhite,
                    onClick = onOpenCreator
                )
                if (!isOwnVideo && !isFollowing) {
                    Box(
                        modifier = Modifier
                            .size(20.dp)
                            .clip(CircleShape)
                            .background(CrimsonRed)
                            .clickable(onClick = onToggleFollow)
                            .testTag("rail_follow_${video.id}"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = "Follow creator",
                            tint = CrispWhite,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }

            ReelActionButton(
                icon = if (isLiked) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                label = formatCompactCount(video.likesCount),
                tint = if (isLiked) CrimsonRed else CrispWhite,
                modifier = Modifier
                    .scale(likeScale)
                    .testTag("like_button_${video.id}"),
                contentDescription = if (isLiked) "Unlike video" else "Like video",
                onClick = onToggleLike
            )

            ReelActionButton(
                icon = Icons.Rounded.ChatBubbleOutline,
                label = formatCompactCount(video.commentsCount),
                tint = CrispWhite,
                modifier = Modifier.testTag("comment_button_${video.id}"),
                contentDescription = "Open comments",
                onClick = onOpenComments
            )

            ReelActionButton(
                icon = Icons.Rounded.Share,
                label = formatCompactCount(video.sharesCount),
                tint = CrispWhite,
                modifier = Modifier.testTag("share_button_${video.id}"),
                contentDescription = "Share video",
                onClick = onShare
            )

            ReelActionButton(
                icon = Icons.Rounded.Visibility,
                label = formatCompactCount(video.viewsCount),
                tint = SlateText,
                contentDescription = "Views count",
                onClick = {}
            )

            IconButton(
                onClick = onToggleMute,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(CircleShape)
                    .background(ObsidianBlack.copy(alpha = 0.5f))
                    .testTag("mute_button_${video.id}")
            ) {
                Icon(
                    imageVector = if (isMuted) Icons.AutoMirrored.Rounded.VolumeOff else Icons.AutoMirrored.Rounded.VolumeUp,
                    contentDescription = if (isMuted) "Unmute" else "Mute",
                    tint = CrispWhite,
                    modifier = Modifier.size(20.dp)
                )
            }

            if (!isOwnVideo) {
                IconButton(
                    onClick = onReport,
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Flag,
                        contentDescription = "Report video",
                        tint = SlateText,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            // Rotating vinyl music disc
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .rotate(if (isActive && !isUserPaused) discRotation else 0f)
                    .clip(CircleShape)
                    .background(
                        Brush.sweepGradient(listOf(ObsidianElevatedColor, ElectricPurple, CrimsonRed, ObsidianElevatedColor))
                    )
                    .border(2.dp, CrispWhite.copy(alpha = 0.4f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.MusicNote,
                    contentDescription = null,
                    tint = CrispWhite,
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        // Bottom Left Metadata Overlay
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth(0.78f)
                .padding(start = 16.dp, bottom = 22.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "@${video.creatorUsername}",
                    style = MaterialTheme.typography.titleMedium,
                    color = CrispWhite,
                    modifier = Modifier
                        .clickable(onClick = onOpenCreator)
                        .testTag("creator_name_${video.id}")
                )
                if (!isOwnVideo) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(
                                if (isFollowing) ObsidianSurfaceVariant.copy(alpha = 0.8f)
                                else CrimsonRed
                            )
                            .border(
                                1.dp,
                                if (isFollowing) CrispWhite.copy(alpha = 0.28f) else Color.Transparent,
                                RoundedCornerShape(50)
                            )
                            .clickable(onClick = onToggleFollow)
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                            .testTag("follow_chip_${video.id}")
                    ) {
                        Text(
                            text = if (isFollowing) "Following" else "Follow",
                            style = MaterialTheme.typography.labelSmall,
                            color = CrispWhite
                        )
                    }
                }
            }

            if (video.title.isNotBlank()) {
                Spacer(Modifier.height(6.dp))
                Text(
                    text = video.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = CrispWhite,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (video.caption.isNotBlank()) {
                Spacer(Modifier.height(4.dp))
                Text(
                    text = video.caption,
                    style = MaterialTheme.typography.bodyMedium,
                    color = CrispWhite.copy(alpha = 0.94f),
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (video.hashtags.isNotEmpty()) {
                Spacer(Modifier.height(6.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    video.hashtags.take(5).forEach { tag ->
                        Text(
                            text = "#$tag",
                            style = MaterialTheme.typography.labelMedium,
                            color = ElectricPurple,
                            modifier = Modifier.clickable { onHashtagClick(tag) }
                        )
                    }
                }
            }

            Spacer(Modifier.height(8.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(ObsidianBlack.copy(alpha = 0.5f))
                    .padding(horizontal = 10.dp, vertical = 5.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.MusicNote,
                    contentDescription = null,
                    tint = CrimsonRed,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(Modifier.width(6.dp))
                val soundLabel = listOf(video.musicTitle, video.musicArtist)
                    .filter { it.isNotBlank() }
                    .joinToString(" • ")
                    .ifBlank { "Original Sound" }
                Text(
                    text = soundLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = CrispWhite,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        // Interactive scrub bar when paused; sleek progress hairline while playing
        if (isUserPaused) {
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .background(ObsidianBlack.copy(alpha = 0.65f))
                    .padding(horizontal = 14.dp, vertical = 4.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = formatElapsedMs(positionMs),
                        style = MaterialTheme.typography.labelSmall,
                        color = CrispWhite
                    )
                    Text(
                        text = formatElapsedMs(totalDurationMs),
                        style = MaterialTheme.typography.labelSmall,
                        color = SlateText
                    )
                }
                Slider(
                    value = progress.coerceIn(0f, 1f),
                    onValueChange = { frac ->
                        progress = frac
                        val startOffset = video.trimStartMs.coerceAtLeast(0L)
                        val span = if (video.trimEndMs > startOffset && video.trimEndMs <= totalDurationMs) {
                            (video.trimEndMs - startOffset).coerceAtLeast(1L)
                        } else {
                            totalDurationMs.coerceAtLeast(1L)
                        }
                        seekRequestPositionMs = startOffset + (span * frac).toLong()
                        seekRequestNonce += 1
                    },
                    colors = SliderDefaults.colors(
                        thumbColor = CrimsonRed,
                        activeTrackColor = CrimsonRed,
                        inactiveTrackColor = CrispWhite.copy(alpha = 0.25f)
                    ),
                    modifier = Modifier.height(26.dp)
                )
            }
        } else {
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.5.dp)
                    .align(Alignment.BottomCenter),
                color = CrimsonRed,
                trackColor = CrispWhite.copy(alpha = 0.2f)
            )
        }
    }
}

private fun formatElapsedMs(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val mins = totalSec / 60L
    val secs = totalSec % 60L
    return String.format("%d:%02d", mins, secs)
}

private val ObsidianElevatedColor = Color(0xFF252535)

@Composable
private fun ReelActionButton(
    icon: ImageVector,
    label: String,
    tint: Color,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clickable(onClick = onClick)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(32.dp)
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = CrispWhite
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ShareShortBottomSheet(
    video: ShortVideo,
    viewModel: UpReelViewModel,
    onDismiss: () -> Unit,
    onReport: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val creators by viewModel.creators.collectAsStateWithLifecycle()
    val repostedIds by viewModel.repostedVideoIds.collectAsStateWithLifecycle()
    val isReposted = video.id in repostedIds

    val realOtherCreators = remember(creators, viewModel.currentUserId) {
        creators.filter { it.userId != viewModel.currentUserId }
    }
    var isDownloading by remember { mutableStateOf(false) }

    val shareHeadline = video.title.ifBlank { video.caption }.ifBlank { "Short by @${video.creatorUsername}" }
    val shareMessage = "Watch @${video.creatorUsername} on UpReel: $shareHeadline\n${video.videoUrl}"

    fun launchPackageOrFallback(pkg: String, fallbackUrl: String?) {
        viewModel.recordVideoShare(video.id)
        val targeted = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, shareMessage)
            setPackage(pkg)
        }
        val launched = runCatching { context.startActivity(targeted) }.isSuccess
        if (!launched) {
            if (!fallbackUrl.isNullOrBlank()) {
                val webIntent = Intent(Intent.ACTION_VIEW, Uri.parse(fallbackUrl))
                if (runCatching { context.startActivity(webIntent) }.isFailure) {
                    context.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_TEXT, shareMessage)
                    }, "Share Short"))
                }
            } else {
                context.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_TEXT, shareMessage)
                }, "Share Short"))
            }
        }
        onDismiss()
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = ObsidianSurface,
        contentColor = CrispWhite
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp)
                .padding(bottom = 26.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Send to", style = MaterialTheme.typography.titleMedium, color = CrispWhite)
                    Text(
                        text = shareHeadline,
                        style = MaterialTheme.typography.bodySmall,
                        color = SlateText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close share sheet", tint = SlateText)
                }
            }

            // Send directly to real registered creators on UpReel (no fake users)
            if (realOtherCreators.isEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(ObsidianSurfaceVariant)
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Other creators who join UpReel will appear here for direct in-app sending.",
                        style = MaterialTheme.typography.bodySmall,
                        color = SlateText
                    )
                }
            } else {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(realOtherCreators, key = { it.userId }) { recipient ->
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .width(72.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    viewModel.sendDirectMessage(
                                        recipient = recipient,
                                        text = "Shared a Short: $shareHeadline",
                                        sharedVideoId = video.id
                                    ) { ok ->
                                        if (ok) {
                                            viewModel.recordVideoShare(video.id)
                                            viewModel.showMessage("Sent Short to @${recipient.username}")
                                            onDismiss()
                                        }
                                    }
                                }
                                .padding(vertical = 4.dp)
                                .testTag("share_send_user_${recipient.userId}")
                        ) {
                            UserAvatar(
                                avatarUrl = recipient.avatarUrl,
                                displayName = recipient.displayName,
                                size = 50.dp,
                                borderColor = ElectricPurple
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = recipient.displayName,
                                style = MaterialTheme.typography.labelSmall,
                                color = CrispWhite,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            HorizontalDivider(color = SubtleBorder)

            // Primary UpReel Actions: Repost, Copy Video, Download Video, SMS, Email
            LazyRow(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                item {
                    ShareActionPill(
                        icon = if (isReposted) Icons.Rounded.CheckCircle else Icons.Rounded.Repeat,
                        label = if (isReposted) "Reposted" else "Repost",
                        containerColor = if (isReposted) Color(0xFF2ECC71) else ElectricPurple,
                        testTag = "share_repost_button",
                        onClick = {
                            viewModel.toggleRepost(video)
                            onDismiss()
                        }
                    )
                }
                item {
                    ShareActionPill(
                        icon = Icons.Rounded.ContentCopy,
                        label = "Copy Video",
                        containerColor = ObsidianSurfaceVariant,
                        testTag = "share_copy_video_button",
                        onClick = {
                            val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                            cb?.setPrimaryClip(ClipData.newPlainText("UpReel Short", video.videoUrl))
                            viewModel.recordVideoShare(video.id)
                            viewModel.showMessage("Video link copied to clipboard")
                            onDismiss()
                        }
                    )
                }
                item {
                    ShareActionPill(
                        icon = Icons.Rounded.Download,
                        label = if (isDownloading) "Saving..." else "Download",
                        containerColor = CrimsonRed,
                        testTag = "share_download_video_button",
                        onClick = {
                            if (!isDownloading) {
                                isDownloading = true
                                scope.launch {
                                    val res = downloadShortVideoToDownloads(
                                        context = context,
                                        videoUrl = video.videoUrl,
                                        title = video.title.ifBlank { video.caption },
                                        videoId = video.id
                                    )
                                    isDownloading = false
                                    res.onSuccess { msg ->
                                        viewModel.showMessage(msg)
                                        onDismiss()
                                    }.onFailure { err ->
                                        viewModel.showMessage(err.localizedMessage ?: "Download failed")
                                    }
                                }
                            }
                        }
                    )
                }
                item {
                    ShareActionPill(
                        icon = Icons.Rounded.Sms,
                        label = "SMS",
                        containerColor = Color(0xFF2ECC71),
                        testTag = "share_sms_button",
                        onClick = {
                            viewModel.recordVideoShare(video.id)
                            val smsIntent = Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:")).apply {
                                putExtra("sms_body", shareMessage)
                            }
                            if (runCatching { context.startActivity(smsIntent) }.isFailure) {
                                viewModel.showMessage("No SMS app available")
                            }
                            onDismiss()
                        }
                    )
                }
                item {
                    ShareActionPill(
                        icon = Icons.Rounded.Email,
                        label = "Email",
                        containerColor = Color(0xFF4285F4),
                        testTag = "share_email_button",
                        onClick = {
                            viewModel.recordVideoShare(video.id)
                            val emailIntent = Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:")).apply {
                                putExtra(Intent.EXTRA_SUBJECT, "Watch @${video.creatorUsername} on UpReel")
                                putExtra(Intent.EXTRA_TEXT, shareMessage)
                            }
                            if (runCatching { context.startActivity(emailIntent) }.isFailure) {
                                viewModel.showMessage("No Email app available")
                            }
                            onDismiss()
                        }
                    )
                }
            }

            // External Social Channels Row: Facebook, Instagram, Twitter/X, More, Report
            LazyRow(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                item {
                    ShareActionPill(
                        icon = Icons.Rounded.Public,
                        label = "Facebook",
                        containerColor = Color(0xFF1877F2),
                        testTag = "share_facebook_button",
                        onClick = {
                            launchPackageOrFallback(
                                pkg = "com.facebook.katana",
                                fallbackUrl = "https://www.facebook.com/sharer/sharer.php?u=${Uri.encode(video.videoUrl)}"
                            )
                        }
                    )
                }
                item {
                    ShareActionPill(
                        icon = Icons.Rounded.CameraAlt,
                        label = "Instagram",
                        containerColor = Color(0xFFE1306C),
                        testTag = "share_instagram_button",
                        onClick = {
                            launchPackageOrFallback(pkg = "com.instagram.android", fallbackUrl = null)
                        }
                    )
                }
                item {
                    ShareActionPill(
                        icon = Icons.Rounded.AlternateEmail,
                        label = "Twitter / X",
                        containerColor = Color(0xFF1D9BF0),
                        testTag = "share_twitter_button",
                        onClick = {
                            launchPackageOrFallback(
                                pkg = "com.twitter.android",
                                fallbackUrl = "https://twitter.com/intent/tweet?text=${Uri.encode(shareMessage)}"
                            )
                        }
                    )
                }
                item {
                    ShareActionPill(
                        icon = Icons.Rounded.MoreHoriz,
                        label = "More",
                        containerColor = ObsidianSurfaceVariant,
                        testTag = "share_more_button",
                        onClick = {
                            viewModel.recordVideoShare(video.id)
                            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_TEXT, shareMessage)
                            }
                            context.startActivity(Intent.createChooser(shareIntent, "Share UpReel Short"))
                            onDismiss()
                        }
                    )
                }
                if (video.creatorId != viewModel.currentUserId) {
                    item {
                        ShareActionPill(
                            icon = Icons.Rounded.Flag,
                            label = "Report",
                            containerColor = Color(0xFF3A1D24),
                            testTag = "share_report_button",
                            onClick = onReport
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ShareActionPill(
    icon: ImageVector,
    label: String,
    containerColor: Color,
    testTag: String,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .width(68.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp)
            .testTag(testTag)
    ) {
        Box(
            modifier = Modifier
                .size(52.dp)
                .clip(CircleShape)
                .background(containerColor)
                .border(1.dp, CrispWhite.copy(alpha = 0.14f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = label, tint = CrispWhite, modifier = Modifier.size(24.dp))
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = CrispWhite,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
fun ReportDialog(
    title: String,
    onDismiss: () -> Unit,
    onSubmit: (reason: String, details: String) -> Unit
) {
    val reasons = listOf("Spam or misleading", "Harassment or hate", "Unsafe content", "Copyright issue")
    var selectedReason by remember { mutableStateOf(reasons.first()) }
    var details by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ObsidianSurface,
        titleContentColor = CrispWhite,
        textContentColor = SlateText,
        title = { Text(title, style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                reasons.forEach { reason ->
                    val selected = reason == selectedReason
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (selected) CrimsonRed.copy(alpha = 0.2f) else ObsidianSurfaceVariant)
                            .border(
                                1.dp,
                                if (selected) CrimsonRed else Color.Transparent,
                                RoundedCornerShape(10.dp)
                            )
                            .clickable { selectedReason = reason }
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = reason,
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (selected) CrispWhite else SlateText
                        )
                    }
                }
                OutlinedTextField(
                    value = details,
                    onValueChange = { details = it.take(500) },
                    label = { Text("Additional details (optional)") },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSubmit(selectedReason, details) },
                colors = ButtonDefaults.buttonColors(containerColor = CrimsonRed, contentColor = CrispWhite)
            ) {
                Text("Submit Report")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = SlateText)
            }
        }
    )
}
