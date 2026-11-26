package com.example.ui.components

import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.webkit.JavascriptInterface
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.automirrored.rounded.Reply
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.GifBox
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.ImageLoader
import coil.compose.AsyncImage
import com.example.data.media.copyPickedMediaToInternal
import com.example.data.model.GiphyGifItem
import com.example.data.model.ShortVideo
import com.example.data.model.UiState
import com.example.data.model.VideoComment
import com.example.data.remote.GiphySearchState
import com.example.data.remote.buildGiphyWebsiteSearchUrl
import com.example.data.remote.parseDirectGifOrGiphyLink
import com.example.ui.theme.CrimsonRed
import com.example.ui.theme.CrispWhite
import com.example.ui.theme.ElectricPurple
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceVariant
import com.example.ui.theme.SlateText
import com.example.ui.theme.SubtleBorder
import com.example.ui.viewmodel.UpReelViewModel
import com.google.firebase.Timestamp
import kotlinx.coroutines.launch

const val MAX_COMMENT_LENGTH = 300

fun normalizeCommentDraft(rawText: String, maxChars: Int = MAX_COMMENT_LENGTH): String =
    rawText.trim().take(maxChars.coerceAtLeast(1))

fun formatCommentRelativeTime(createdAt: Timestamp?, nowMs: Long = System.currentTimeMillis()): String {
    if (createdAt == null) return "Just now"
    val diffMs = (nowMs - createdAt.toDate().time).coerceAtLeast(0L)
    val minutes = diffMs / 60_000L
    val hours = diffMs / 3_600_000L
    val days = diffMs / 86_400_000L
    return when {
        minutes < 1L -> "Just now"
        minutes < 60L -> "${minutes}m"
        hours < 24L -> "${hours}h"
        days < 7L -> "${days}d"
        else -> "${days / 7L}w"
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VideoCommentsBottomSheet(
    video: ShortVideo,
    viewModel: UpReelViewModel,
    onDismiss: () -> Unit,
    onCreatorClick: (String) -> Unit
) {
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val scope = rememberCoroutineScope()
    val gifImageLoader = rememberGifImageLoader()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var retryNonce by remember(video.id) { mutableIntStateOf(0) }
    val commentsFlow = remember(video.id, retryNonce) {
        viewModel.observeCommentsState(video.id)
    }
    val commentsState by commentsFlow.collectAsStateWithLifecycle(initialValue = UiState.Loading)
    val likedCommentIds by viewModel.likedCommentIds.collectAsStateWithLifecycle()
    val creators by viewModel.creators.collectAsStateWithLifecycle()
    val currentProfileState by viewModel.currentUserProfile.collectAsStateWithLifecycle()

    val currentUserProfile = (currentProfileState as? UiState.Success)?.data
    val creatorProfile = remember(creators, currentUserProfile, video.creatorId) {
        if (currentUserProfile?.userId == video.creatorId) {
            currentUserProfile
        } else {
            creators.firstOrNull { it.userId == video.creatorId }
        }
    }
    val commentsAllowedByCreator = creatorProfile?.allowComments ?: true

    val avatarLookup = remember(creators, currentUserProfile) {
        buildMap {
            creators.forEach { if (it.avatarUrl.isNotBlank()) put(it.userId, it.avatarUrl) }
            currentUserProfile?.let { put(it.userId, it.avatarUrl) }
        }
    }

    var commentText by remember(video.id) { mutableStateOf("") }
    var replyingTo by remember(video.id) { mutableStateOf<VideoComment?>(null) }
    var pendingMediaUrl by remember(video.id) { mutableStateOf("") }
    var pendingMediaType by remember(video.id) { mutableStateOf("") } // "image", "gif", "video"
    var isImportingMedia by remember(video.id) { mutableStateOf(false) }
    var isSubmitting by remember(video.id) { mutableStateOf(false) }
    var submitError by remember(video.id) { mutableStateOf<String?>(null) }
    var showGiphyPicker by remember(video.id) { mutableStateOf(false) }
    var commentPendingDelete by remember(video.id) { mutableStateOf<VideoComment?>(null) }

    val commentPhotoFilesPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            isImportingMedia = true
            scope.launch {
                val asset = copyPickedMediaToInternal(context, uri, "comments_media", "cimg", "image")
                isImportingMedia = false
                if (asset != null) {
                    pendingMediaUrl = asset.uri
                    pendingMediaType = "image"
                    submitError = null
                } else {
                    viewModel.showMessage("Could not import photo")
                }
            }
        }
    }

    val commentPhotoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            isImportingMedia = true
            scope.launch {
                val asset = copyPickedMediaToInternal(context, uri, "comments_media", "cimg", "image")
                isImportingMedia = false
                if (asset != null) {
                    pendingMediaUrl = asset.uri
                    pendingMediaType = "image"
                    submitError = null
                } else {
                    viewModel.showMessage("Could not import photo")
                }
            }
        }
    }

    val commentVideoFilesPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            isImportingMedia = true
            scope.launch {
                val asset = copyPickedMediaToInternal(context, uri, "comments_media", "cvid", "video")
                isImportingMedia = false
                if (asset != null) {
                    pendingMediaUrl = asset.uri
                    pendingMediaType = "video"
                    submitError = null
                } else {
                    viewModel.showMessage("Could not import video")
                }
            }
        }
    }

    val commentVideoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            isImportingMedia = true
            scope.launch {
                val asset = copyPickedMediaToInternal(context, uri, "comments_media", "cvid", "video")
                isImportingMedia = false
                if (asset != null) {
                    pendingMediaUrl = asset.uri
                    pendingMediaType = "video"
                    submitError = null
                } else {
                    viewModel.showMessage("Could not import video")
                }
            }
        }
    }

    fun submitComment() {
        val cleanText = normalizeCommentDraft(commentText)
        if (isSubmitting || isImportingMedia) return
        if (cleanText.isBlank() && pendingMediaUrl.isBlank()) return

        submitError = null
        isSubmitting = true
        focusManager.clearFocus()
        viewModel.addComment(
            video = video,
            text = cleanText,
            mediaUrl = pendingMediaUrl,
            mediaType = pendingMediaType,
            parentCommentId = replyingTo?.id.orEmpty()
        ) { success ->
            isSubmitting = false
            if (success) {
                commentText = ""
                pendingMediaUrl = ""
                pendingMediaType = ""
                replyingTo = null
                submitError = null
            } else {
                submitError = "Could not post comment. Check your connection and try again."
            }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = ObsidianSurface,
        contentColor = CrispWhite,
        modifier = Modifier.testTag("video_comments_sheet")
    ) {
        AnimatedContent(
            targetState = showGiphyPicker,
            label = "commentsGiphySwitch"
        ) { inGiphyMode ->
            if (inGiphyMode) {
                GiphyPickerPanel(
                    viewModel = viewModel,
                    onBack = { showGiphyPicker = false },
                    onDismiss = onDismiss,
                    onSelectGif = { gif ->
                        pendingMediaUrl = gif.fullUrl
                        pendingMediaType = "gif"
                        submitError = null
                        showGiphyPicker = false
                    },
                    onPickLocalGif = { localUri ->
                        pendingMediaUrl = localUri
                        pendingMediaType = "gif"
                        submitError = null
                        showGiphyPicker = false
                    }
                )
            } else {
                val loadedCount = (commentsState as? UiState.Success)?.data?.size
                val headerCount = loadedCount?.toLong() ?: video.commentsCount

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 420.dp, max = 620.dp)
                        .imePadding()
                ) {
                    // Header
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "Comments",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = CrispWhite
                                )
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(50))
                                        .background(ObsidianSurfaceVariant)
                                        .padding(horizontal = 9.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        text = formatCompactCount(headerCount),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = ElectricPurple
                                    )
                                }
                            }
                            val subtitle = video.title.ifBlank { video.caption }
                            if (subtitle.isNotBlank()) {
                                Text(
                                    text = subtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = SlateText,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("close_comments_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Close comments",
                                tint = SlateText
                            )
                        }
                    }
                    HorizontalDivider(color = SubtleBorder)

                    // Comments Body (Loading / Error / Empty / List)
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                    ) {
                        when (val state = commentsState) {
                            UiState.Loading -> {
                                Column(
                                    modifier = Modifier.align(Alignment.Center),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    CircularProgressIndicator(color = CrimsonRed)
                                    Text(
                                        text = "Loading comments...",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = SlateText
                                    )
                                }
                            }

                            is UiState.Error -> {
                                Column(
                                    modifier = Modifier
                                        .align(Alignment.Center)
                                        .padding(24.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.ErrorOutline,
                                        contentDescription = null,
                                        tint = CrimsonRed,
                                        modifier = Modifier.size(36.dp)
                                    )
                                    Text(
                                        text = "Couldn't load comments",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = CrispWhite
                                    )
                                    Text(
                                        text = state.message,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = SlateText,
                                        textAlign = TextAlign.Center
                                    )
                                    Button(
                                        onClick = { retryNonce += 1 },
                                        shape = RoundedCornerShape(50),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = CrimsonRed,
                                            contentColor = CrispWhite
                                        ),
                                        modifier = Modifier.testTag("retry_comments_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Refresh,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Text("Retry")
                                    }
                                }
                            }

                            is UiState.Success -> {
                                val comments = state.data
                                val topLevel = remember(comments) {
                                    comments.filter { it.parentCommentId.isBlank() }
                                }
                                val repliesByParent = remember(comments) {
                                    comments.filter { it.parentCommentId.isNotBlank() }
                                        .groupBy { it.parentCommentId }
                                }

                                if (comments.isEmpty()) {
                                    Column(
                                        modifier = Modifier
                                            .align(Alignment.Center)
                                            .padding(28.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(56.dp)
                                                .clip(CircleShape)
                                                .background(ObsidianSurfaceVariant),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.ChatBubbleOutline,
                                                contentDescription = null,
                                                tint = ElectricPurple,
                                                modifier = Modifier.size(26.dp)
                                            )
                                        }
                                        Text(
                                            text = "No comments yet",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = CrispWhite
                                        )
                                        Text(
                                            text = if (commentsAllowedByCreator) {
                                                "Start the conversation on @${video.creatorUsername}'s Short."
                                            } else {
                                                "The creator has turned off new comments on this Short."
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = SlateText,
                                            textAlign = TextAlign.Center
                                        )
                                    }
                                } else {
                                    LazyColumn(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .testTag("comments_list"),
                                        contentPadding = PaddingValues(16.dp),
                                        verticalArrangement = Arrangement.spacedBy(16.dp)
                                    ) {
                                        items(topLevel, key = { it.id }) { comment ->
                                            Column {
                                                CommentRow(
                                                    comment = comment,
                                                    resolvedAvatarUrl = avatarLookup[comment.authorId]
                                                        ?: comment.authorAvatarUrl,
                                                    isVideoCreator = comment.authorId == video.creatorId,
                                                    isOwnComment = comment.authorId == viewModel.currentUserId,
                                                    isReply = false,
                                                    isLiked = comment.id in likedCommentIds,
                                                    canReply = commentsAllowedByCreator,
                                                    gifImageLoader = gifImageLoader,
                                                    onCreatorClick = { onCreatorClick(comment.authorId) },
                                                    onReply = { replyingTo = comment },
                                                    onLike = { viewModel.toggleCommentLike(video.id, comment.id) },
                                                    onDelete = { commentPendingDelete = comment }
                                                )
                                                val replies = repliesByParent[comment.id].orEmpty()
                                                replies.forEach { reply ->
                                                    Spacer(Modifier.height(10.dp))
                                                    CommentRow(
                                                        comment = reply,
                                                        resolvedAvatarUrl = avatarLookup[reply.authorId]
                                                            ?: reply.authorAvatarUrl,
                                                        isVideoCreator = reply.authorId == video.creatorId,
                                                        isOwnComment = reply.authorId == viewModel.currentUserId,
                                                        isReply = true,
                                                        isLiked = reply.id in likedCommentIds,
                                                        canReply = commentsAllowedByCreator,
                                                        gifImageLoader = gifImageLoader,
                                                        onCreatorClick = { onCreatorClick(reply.authorId) },
                                                        onReply = { replyingTo = comment },
                                                        onLike = { viewModel.toggleCommentLike(video.id, reply.id) },
                                                        onDelete = { commentPendingDelete = reply }
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Active reply context bar
                    replyingTo?.let { parent ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(ObsidianSurfaceVariant)
                                .padding(start = 16.dp, end = 6.dp, top = 4.dp, bottom = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Replying to @${parent.authorUsername}",
                                style = MaterialTheme.typography.labelMedium,
                                color = ElectricPurple,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(
                                onClick = { replyingTo = null },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("cancel_reply_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Cancel reply",
                                    tint = SlateText,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }

                    // Pending media attachment preview bar
                    if (pendingMediaUrl.isNotBlank() || isImportingMedia) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(ObsidianSurfaceVariant)
                                .padding(horizontal = 16.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            if (isImportingMedia) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        color = CrimsonRed,
                                        strokeWidth = 2.dp
                                    )
                                    Text(
                                        text = "Attaching media...",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = CrispWhite
                                    )
                                }
                            } else {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    if (pendingMediaType == "video") {
                                        Box(
                                            modifier = Modifier
                                                .size(44.dp)
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(ObsidianBlack),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Videocam,
                                                contentDescription = "Video attachment",
                                                tint = ElectricPurple
                                            )
                                        }
                                    } else {
                                        AsyncImage(
                                            model = pendingMediaUrl,
                                            imageLoader = gifImageLoader,
                                            contentDescription = "Media attachment preview",
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier
                                                .size(44.dp)
                                                .clip(RoundedCornerShape(8.dp))
                                        )
                                    }
                                    Text(
                                        text = when (pendingMediaType) {
                                            "gif" -> "GIPHY GIF attached"
                                            "video" -> "Video attached"
                                            else -> "Photo attached"
                                        },
                                        style = MaterialTheme.typography.labelMedium,
                                        color = CrispWhite
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        pendingMediaUrl = ""
                                        pendingMediaType = ""
                                    },
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = "Remove attachment",
                                        tint = SlateText
                                    )
                                }
                            }
                        }
                    }

                    // Inline submission error bar
                    submitError?.let { errorMsg ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(CrimsonRed.copy(alpha = 0.16f))
                                .padding(horizontal = 16.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = errorMsg,
                                style = MaterialTheme.typography.labelSmall,
                                color = CrispWhite,
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(onClick = { submitError = null }) {
                                Text("Dismiss", color = CrispWhite)
                            }
                        }
                    }

                    HorizontalDivider(color = SubtleBorder)

                    // Sticky Composer Footer
                    if (!commentsAllowedByCreator) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(ObsidianBlack)
                                .navigationBarsPadding()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Lock,
                                contentDescription = null,
                                tint = SlateText,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "Comments are turned off by @${video.creatorUsername}",
                                style = MaterialTheme.typography.bodySmall,
                                color = SlateText
                            )
                        }
                    } else {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(ObsidianBlack)
                                .navigationBarsPadding()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                currentUserProfile?.let { me ->
                                    UserAvatar(
                                        avatarUrl = me.avatarUrl,
                                        displayName = me.displayName.ifBlank { me.username },
                                        size = 36.dp,
                                        borderColor = ElectricPurple
                                    )
                                    Spacer(Modifier.width(8.dp))
                                }

                                OutlinedTextField(
                                    value = commentText,
                                    onValueChange = { next ->
                                        commentText = next.take(MAX_COMMENT_LENGTH)
                                        if (submitError != null) submitError = null
                                    },
                                    enabled = !isSubmitting,
                                    placeholder = {
                                        Text(
                                            text = if (replyingTo != null) {
                                                "Write a reply..."
                                            } else {
                                                "Add a comment..."
                                            },
                                            color = SlateText
                                        )
                                    },
                                    maxLines = 4,
                                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                                    keyboardActions = KeyboardActions(onSend = { submitComment() }),
                                    shape = RoundedCornerShape(22.dp),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = ElectricPurple,
                                        unfocusedBorderColor = SubtleBorder,
                                        focusedTextColor = CrispWhite,
                                        unfocusedTextColor = CrispWhite,
                                        focusedContainerColor = ObsidianSurfaceVariant,
                                        unfocusedContainerColor = ObsidianSurfaceVariant
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("comment_input")
                                )

                                Spacer(Modifier.width(8.dp))

                                val canSend = !isSubmitting &&
                                    !isImportingMedia &&
                                    (commentText.trim().isNotEmpty() || pendingMediaUrl.isNotBlank())
                                IconButton(
                                    onClick = { submitComment() },
                                    enabled = canSend,
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(CircleShape)
                                        .background(if (canSend) CrimsonRed else ObsidianSurfaceVariant)
                                        .testTag("send_comment_button")
                                ) {
                                    if (isSubmitting) {
                                        CircularProgressIndicator(
                                            color = CrispWhite,
                                            strokeWidth = 2.dp,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    } else {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Rounded.Send,
                                            contentDescription = "Send comment",
                                            tint = if (canSend) CrispWhite else SlateText
                                        )
                                    }
                                }
                            }

                            // Media attachment quick tools + character count indicator
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    IconButton(
                                        onClick = {
                                            val ok = runCatching {
                                                commentPhotoPicker.launch(
                                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                                )
                                            }.isSuccess
                                            if (!ok) runCatching { commentPhotoFilesPicker.launch("image/*") }
                                        },
                                        enabled = !isSubmitting,
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .testTag("comment_photo_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Image,
                                            contentDescription = "Attach photo",
                                            tint = ElectricPurple
                                        )
                                    }
                                    IconButton(
                                        onClick = {
                                            val ok = runCatching {
                                                commentVideoPicker.launch(
                                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                                                )
                                            }.isSuccess
                                            if (!ok) runCatching { commentVideoFilesPicker.launch("video/*") }
                                        },
                                        enabled = !isSubmitting,
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .testTag("comment_video_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Videocam,
                                            contentDescription = "Attach video",
                                            tint = ElectricPurple
                                        )
                                    }
                                    IconButton(
                                        onClick = {
                                            viewModel.loadTrendingGifs()
                                            showGiphyPicker = true
                                        },
                                        enabled = !isSubmitting,
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .testTag("comment_gif_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.GifBox,
                                            contentDescription = "Search Giphy GIFs",
                                            tint = CrimsonRed
                                        )
                                    }
                                }

                                if (commentText.length >= 220) {
                                    Text(
                                        text = "${commentText.length}/$MAX_COMMENT_LENGTH",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (commentText.length >= MAX_COMMENT_LENGTH) CrimsonRed else SlateText,
                                        modifier = Modifier.padding(end = 6.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    commentPendingDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { commentPendingDelete = null },
            containerColor = ObsidianSurface,
            titleContentColor = CrispWhite,
            textContentColor = SlateText,
            title = { Text("Delete comment?", style = MaterialTheme.typography.titleMedium) },
            text = { Text("This will permanently remove your comment from this Short.") },
            confirmButton = {
                Button(
                    onClick = {
                        val idToDelete = target.id
                        commentPendingDelete = null
                        viewModel.deleteComment(video.id, idToDelete)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CrimsonRed, contentColor = CrispWhite),
                    modifier = Modifier.testTag("confirm_delete_comment_button")
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { commentPendingDelete = null }) {
                    Text("Cancel", color = SlateText)
                }
            }
        )
    }
}

@Composable
private fun CommentRow(
    comment: VideoComment,
    resolvedAvatarUrl: String,
    isVideoCreator: Boolean,
    isOwnComment: Boolean,
    isReply: Boolean,
    isLiked: Boolean,
    canReply: Boolean,
    gifImageLoader: ImageLoader,
    onCreatorClick: () -> Unit,
    onReply: () -> Unit,
    onLike: () -> Unit,
    onDelete: () -> Unit
) {
    var isVideoPlaying by remember(comment.id) { mutableStateOf(false) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = if (isReply) 38.dp else 0.dp)
            .testTag("comment_row_${comment.id}"),
        verticalAlignment = Alignment.Top
    ) {
        UserAvatar(
            avatarUrl = resolvedAvatarUrl,
            displayName = comment.authorUsername,
            size = if (isReply) 28.dp else 36.dp,
            borderColor = if (isVideoCreator) CrimsonRed else ElectricPurple,
            onClick = onCreatorClick
        )
        Spacer(Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "@${comment.authorUsername}",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = SlateText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.clickable(onClick = onCreatorClick)
                )
                if (isVideoCreator) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(CrimsonRed.copy(alpha = 0.22f))
                            .padding(horizontal = 5.dp, vertical = 1.dp)
                    ) {
                        Text(
                            text = "Creator",
                            style = MaterialTheme.typography.labelSmall,
                            color = CrimsonRed
                        )
                    }
                }
                Text(
                    text = "• ${formatCommentRelativeTime(comment.createdAt)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = SlateText.copy(alpha = 0.78f),
                    maxLines = 1
                )
            }

            if (comment.text.isNotBlank()) {
                Spacer(Modifier.height(3.dp))
                Text(
                    text = comment.text,
                    style = MaterialTheme.typography.bodyMedium,
                    color = CrispWhite
                )
            }

            if (comment.mediaUrl.isNotBlank()) {
                Spacer(Modifier.height(6.dp))
                if (comment.mediaType == "video") {
                    Box(
                        modifier = Modifier
                            .width(176.dp)
                            .height(210.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .border(1.dp, SubtleBorder, RoundedCornerShape(12.dp))
                            .clickable { isVideoPlaying = !isVideoPlaying }
                            .testTag("comment_video_${comment.id}")
                    ) {
                        VideoPlayerSurface(
                            videoUrl = comment.mediaUrl,
                            filterName = "Original",
                            overlayText = "",
                            overlayColorHex = "#FFFFFF",
                            trimStartMs = 0L,
                            trimEndMs = 0L,
                            isActive = isVideoPlaying,
                            isMuted = false,
                            isUserPaused = !isVideoPlaying,
                            modifier = Modifier.fillMaxSize()
                        )
                        if (!isVideoPlaying) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.Center)
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(ObsidianBlack.copy(alpha = 0.65f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.PlayArrow,
                                    contentDescription = "Play video comment",
                                    tint = CrispWhite
                                )
                            }
                        }
                    }
                } else {
                    AsyncImage(
                        model = comment.mediaUrl,
                        imageLoader = gifImageLoader,
                        contentDescription = if (comment.mediaType == "gif") "GIF comment" else "Photo comment",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .width(190.dp)
                            .height(140.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .border(1.dp, SubtleBorder, RoundedCornerShape(12.dp))
                            .testTag("comment_media_${comment.id}")
                    )
                }
            }

            Spacer(Modifier.height(4.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (canReply) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .clickable(onClick = onReply)
                            .padding(vertical = 4.dp, horizontal = 4.dp)
                            .testTag("reply_comment_${comment.id}"),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Reply,
                            contentDescription = null,
                            tint = SlateText,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text("Reply", style = MaterialTheme.typography.labelSmall, color = SlateText)
                    }
                }
                if (isOwnComment) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .clickable(onClick = onDelete)
                            .padding(vertical = 4.dp, horizontal = 4.dp)
                            .testTag("delete_comment_${comment.id}"),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = null,
                            tint = SlateText,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(Modifier.width(3.dp))
                        Text("Delete", style = MaterialTheme.typography.labelSmall, color = SlateText)
                    }
                }
            }
        }
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .clickable(onClick = onLike)
                .testTag("like_comment_${comment.id}")
        ) {
            Icon(
                imageVector = if (isLiked) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                contentDescription = if (isLiked) "Unlike comment" else "Like comment",
                tint = if (isLiked) CrimsonRed else SlateText,
                modifier = Modifier.size(18.dp)
            )
            if (comment.likesCount > 0) {
                Text(
                    text = formatCompactCount(comment.likesCount),
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isLiked) CrimsonRed else SlateText
                )
            }
        }
    }
}

private val giphyQuickCategories = listOf(
    "Trending",
    "Fire",
    "Laugh",
    "Hype",
    "Love",
    "Clap",
    "Dance",
    "Shocked"
)

private enum class GiphyPickerMode(val label: String) {
    API_GRID("GIF Search"),
    WEBSITE("GIPHY Website")
}

private class GiphyWebJsBridge(
    private val onUrlDetected: (String) -> Unit
) {
    @JavascriptInterface
    fun onGifClicked(url: String) {
        onUrlDetected(url)
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun GiphyPickerPanel(
    viewModel: UpReelViewModel,
    onBack: () -> Unit,
    onDismiss: () -> Unit,
    onSelectGif: (GiphyGifItem) -> Unit,
    onPickLocalGif: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val giphyState by viewModel.giphyState.collectAsStateWithLifecycle()
    val gifImageLoader = rememberGifImageLoader()
    val focusManager = LocalFocusManager.current

    var pickerMode by remember { mutableStateOf(GiphyPickerMode.API_GRID) }
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("Trending") }
    var directGifLink by remember { mutableStateOf("") }
    var websiteUrl by remember { mutableStateOf("https://giphy.com/") }
    var isWebLoading by remember { mutableStateOf(false) }
    var detectedWebGif by remember { mutableStateOf<GiphyGifItem?>(null) }

    val localGifPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val asset = copyPickedMediaToInternal(context, uri, "comments_media", "cgif", "image")
                if (asset != null) {
                    onPickLocalGif(asset.uri)
                } else {
                    viewModel.showMessage("Could not import GIF")
                }
            }
        }
    }

    fun triggerSearch(term: String) {
        if (pickerMode == GiphyPickerMode.WEBSITE || giphyState is GiphySearchState.MissingApiKey) {
            websiteUrl = buildGiphyWebsiteSearchUrl(term)
            if (giphyState is GiphySearchState.MissingApiKey) {
                pickerMode = GiphyPickerMode.WEBSITE
            }
        }
        viewModel.submitGifSearch(term)
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .height(580.dp)
            .imePadding()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("giphy_back_button")) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back to comments", tint = CrispWhite)
                }
                Icon(Icons.Rounded.GifBox, contentDescription = null, tint = CrimsonRed, modifier = Modifier.size(24.dp))
                Text("GIPHY Search", style = MaterialTheme.typography.titleMedium, color = CrispWhite)
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                OutlinedButton(
                    onClick = {
                        localGifPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    modifier = Modifier.testTag("giphy_device_gif_button")
                ) {
                    Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, tint = ElectricPurple, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Device", style = MaterialTheme.typography.labelSmall, color = CrispWhite)
                }
                IconButton(
                    onClick = { openExternalUrl(context, buildGiphyWebsiteSearchUrl(searchQuery)) },
                    modifier = Modifier.testTag("giphy_open_external_button")
                ) {
                    Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = "Open giphy.com in browser", tint = ElectricPurple)
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close GIPHY picker", tint = SlateText)
                }
            }
        }

        // Mode switcher: GIF Search (API) | GIPHY Website (live giphy.com)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(ObsidianSurfaceVariant)
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            GiphyPickerMode.entries.forEach { mode ->
                val selected = pickerMode == mode
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(9.dp))
                        .background(if (selected) ElectricPurple else Color.Transparent)
                        .clickable {
                            pickerMode = mode
                            if (mode == GiphyPickerMode.WEBSITE) {
                                websiteUrl = buildGiphyWebsiteSearchUrl(searchQuery)
                            }
                        }
                        .padding(vertical = 8.dp)
                        .testTag("giphy_mode_${mode.name.lowercase()}"),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = if (mode == GiphyPickerMode.WEBSITE) Icons.Rounded.Language else Icons.Rounded.GifBox,
                        contentDescription = null,
                        tint = if (selected) CrispWhite else SlateText,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = mode.label,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (selected) CrispWhite else SlateText
                    )
                }
            }
        }

        OutlinedTextField(
            value = searchQuery,
            onValueChange = { next ->
                searchQuery = next
                selectedCategory = if (next.isBlank()) "Trending" else ""
                if (pickerMode == GiphyPickerMode.API_GRID) {
                    viewModel.searchGifs(next)
                }
            },
            placeholder = {
                Text(
                    text = if (pickerMode == GiphyPickerMode.WEBSITE) {
                        "Search giphy.com website..."
                    } else {
                        "Search GIPHY or paste .gif link..."
                    },
                    color = SlateText
                )
            },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = "Search GIFs", tint = ElectricPurple) },
            trailingIcon = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = {
                            searchQuery = ""
                            selectedCategory = "Trending"
                            if (pickerMode == GiphyPickerMode.WEBSITE) {
                                websiteUrl = "https://giphy.com/"
                            } else {
                                viewModel.loadTrendingGifs()
                            }
                        }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Clear search", tint = SlateText)
                        }
                    }
                    IconButton(
                        onClick = {
                            focusManager.clearFocus()
                            triggerSearch(searchQuery)
                        },
                        modifier = Modifier.testTag("giphy_search_submit")
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "Run GIF search", tint = CrimsonRed)
                    }
                }
            },
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(
                onSearch = {
                    focusManager.clearFocus()
                    triggerSearch(searchQuery)
                }
            ),
            shape = RoundedCornerShape(14.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = ElectricPurple,
                unfocusedBorderColor = SubtleBorder,
                focusedTextColor = CrispWhite,
                unfocusedTextColor = CrispWhite,
                focusedContainerColor = ObsidianSurfaceVariant,
                unfocusedContainerColor = ObsidianSurfaceVariant
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("giphy_search_input")
        )

        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(giphyQuickCategories) { category ->
                val isSelected = selectedCategory == category
                FilterChip(
                    selected = isSelected,
                    onClick = {
                        selectedCategory = category
                        focusManager.clearFocus()
                        if (category == "Trending") {
                            searchQuery = ""
                            websiteUrl = "https://giphy.com/trending-gifs"
                            viewModel.loadTrendingGifs()
                        } else {
                            searchQuery = category.lowercase()
                            websiteUrl = buildGiphyWebsiteSearchUrl(category)
                            viewModel.submitGifSearch(category)
                        }
                    },
                    label = { Text(category) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = CrimsonRed,
                        selectedLabelColor = CrispWhite,
                        containerColor = ObsidianSurfaceVariant,
                        labelColor = SlateText
                    ),
                    modifier = Modifier.testTag("giphy_chip_${category.lowercase()}")
                )
            }
        }

        if (pickerMode == GiphyPickerMode.WEBSITE) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(ObsidianBlack)
                    .border(1.dp, SubtleBorder, RoundedCornerShape(14.dp))
            ) {
                var webViewRef by remember { mutableStateOf<WebView?>(null) }
                var lastLoadedUrl by remember { mutableStateOf("") }
                DisposableEffect(Unit) {
                    onDispose {
                        webViewRef?.destroy()
                        webViewRef = null
                    }
                }
                AndroidView(
                    factory = { ctx ->
                        WebView(ctx).apply {
                            webViewRef = this
                            settings.javaScriptEnabled = true
                            settings.domStorageEnabled = true
                            settings.allowFileAccess = false
                            settings.allowContentAccess = false
                            addJavascriptInterface(
                                GiphyWebJsBridge { clickedUrl ->
                                    val parsed = parseDirectGifOrGiphyLink(clickedUrl)
                                    if (parsed != null) {
                                        post { detectedWebGif = parsed }
                                    }
                                },
                                "UpReelGiphy"
                            )
                            webViewClient = object : WebViewClient() {
                                override fun shouldOverrideUrlLoading(
                                    view: WebView?,
                                    request: WebResourceRequest?
                                ): Boolean {
                                    val target = request?.url ?: return false
                                    val host = target.host.orEmpty().lowercase()
                                    val isSafeGiphy = target.scheme == "https" &&
                                        (host == "giphy.com" || host.endsWith(".giphy.com"))
                                    if (!isSafeGiphy) return true
                                    parseDirectGifOrGiphyLink(target.toString())?.let { parsed ->
                                        detectedWebGif = parsed
                                    }
                                    return false
                                }

                                override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                                    isWebLoading = true
                                    url?.let { current ->
                                        parseDirectGifOrGiphyLink(current)?.let { parsed ->
                                            detectedWebGif = parsed
                                        }
                                    }
                                }

                                override fun onPageFinished(view: WebView?, url: String?) {
                                    isWebLoading = false
                                    url?.let { current ->
                                        parseDirectGifOrGiphyLink(current)?.let { parsed ->
                                            detectedWebGif = parsed
                                        }
                                    }
                                    view?.evaluateJavascript(
                                        """
                                        (function() {
                                          if (window.__upReelHooked) return;
                                          window.__upReelHooked = true;
                                          document.addEventListener('click', function(e) {
                                            var el = e.target;
                                            while (el && el !== document) {
                                              if (el.tagName === 'A' && el.href) {
                                                UpReelGiphy.onGifClicked(el.href);
                                              } else if (el.tagName === 'IMG' && el.src) {
                                                UpReelGiphy.onGifClicked(el.src);
                                              }
                                              el = el.parentElement;
                                            }
                                          }, true);
                                        })();
                                        """.trimIndent(),
                                        null
                                    )
                                }
                            }
                            lastLoadedUrl = websiteUrl
                            loadUrl(websiteUrl)
                        }
                    },
                    update = { webView ->
                        if (lastLoadedUrl != websiteUrl) {
                            lastLoadedUrl = websiteUrl
                            webView.loadUrl(websiteUrl)
                        }
                    },
                    modifier = Modifier.fillMaxSize()
                )
                if (isWebLoading) {
                    LinearProgressIndicator(
                        color = CrimsonRed,
                        trackColor = ObsidianSurfaceVariant,
                        modifier = Modifier
                            .fillMaxWidth()
                            .align(Alignment.TopCenter)
                    )
                }
            }

            detectedWebGif?.let { picked ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(ObsidianSurfaceVariant)
                        .border(1.dp, ElectricPurple, RoundedCornerShape(12.dp))
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        AsyncImage(
                            model = picked.previewUrl,
                            imageLoader = gifImageLoader,
                            contentDescription = "Detected GIF",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(8.dp))
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "GIF ready to attach",
                            style = MaterialTheme.typography.labelLarge,
                            color = CrispWhite
                        )
                    }
                    Button(
                        onClick = { onSelectGif(picked) },
                        colors = ButtonDefaults.buttonColors(containerColor = CrimsonRed, contentColor = CrispWhite),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                        modifier = Modifier.testTag("attach_web_gif_button")
                    ) {
                        Text("Attach GIF", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        } else {
            BoxWithConstraints(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                val columns = if (maxWidth >= 560.dp) 3 else 2

                when (val state = giphyState) {
                    GiphySearchState.Idle, GiphySearchState.Loading -> {
                        Column(
                            modifier = Modifier.align(Alignment.Center),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            CircularProgressIndicator(color = CrimsonRed)
                            Text(
                                text = if (searchQuery.isBlank()) "Loading trending GIFs..." else "Searching GIPHY for \"$searchQuery\"...",
                                style = MaterialTheme.typography.bodySmall,
                                color = SlateText
                            )
                        }
                    }

                    GiphySearchState.MissingApiKey -> {
                        Column(
                            modifier = Modifier
                                .align(Alignment.Center)
                                .padding(12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "Search GIPHY Website Live",
                                style = MaterialTheme.typography.titleMedium,
                                color = CrispWhite,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = "Browse & search giphy.com directly inside UpReel now, paste any GIPHY/GIF link below, or configure GIPHY_API_KEY in AI Studio Secrets for inline API results.",
                                style = MaterialTheme.typography.bodySmall,
                                color = SlateText,
                                textAlign = TextAlign.Center
                            )
                            Button(
                                onClick = {
                                    websiteUrl = buildGiphyWebsiteSearchUrl(searchQuery)
                                    pickerMode = GiphyPickerMode.WEBSITE
                                },
                                shape = RoundedCornerShape(50),
                                colors = ButtonDefaults.buttonColors(containerColor = ElectricPurple, contentColor = CrispWhite),
                                modifier = Modifier.testTag("open_giphy_website_tab_button")
                            ) {
                                Icon(Icons.Rounded.Language, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = if (searchQuery.isBlank()) "Browse giphy.com Website" else "Search \"$searchQuery\" on giphy.com"
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedTextField(
                                    value = directGifLink,
                                    onValueChange = { directGifLink = it },
                                    placeholder = { Text("https://...giphy.gif", color = SlateText) },
                                    leadingIcon = { Icon(Icons.Rounded.Link, contentDescription = null, tint = ElectricPurple) },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                                Button(
                                    onClick = {
                                        val parsed = parseDirectGifOrGiphyLink(directGifLink)
                                        if (parsed != null) onSelectGif(parsed)
                                    },
                                    enabled = parseDirectGifOrGiphyLink(directGifLink) != null,
                                    colors = ButtonDefaults.buttonColors(containerColor = CrimsonRed, contentColor = CrispWhite)
                                ) {
                                    Text("Attach")
                                }
                            }
                        }
                    }

                    is GiphySearchState.Error -> {
                        Column(
                            modifier = Modifier
                                .align(Alignment.Center)
                                .padding(16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = state.message,
                                style = MaterialTheme.typography.bodySmall,
                                color = CrimsonRed,
                                textAlign = TextAlign.Center
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = { viewModel.submitGifSearch(searchQuery) },
                                    colors = ButtonDefaults.buttonColors(containerColor = ElectricPurple, contentColor = CrispWhite)
                                ) {
                                    Text("Retry")
                                }
                                OutlinedButton(
                                    onClick = {
                                        websiteUrl = buildGiphyWebsiteSearchUrl(searchQuery)
                                        pickerMode = GiphyPickerMode.WEBSITE
                                    }
                                ) {
                                    Text("GIPHY Website", color = CrispWhite)
                                }
                            }
                        }
                    }

                    is GiphySearchState.Success -> {
                        if (state.items.isEmpty()) {
                            Column(
                                modifier = Modifier.align(Alignment.Center),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "No GIFs found for \"$searchQuery\"",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = SlateText
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    TextButton(onClick = {
                                        searchQuery = ""
                                        selectedCategory = "Trending"
                                        viewModel.loadTrendingGifs()
                                    }) {
                                        Text("Back to Trending", color = ElectricPurple)
                                    }
                                    TextButton(onClick = {
                                        websiteUrl = buildGiphyWebsiteSearchUrl(searchQuery)
                                        pickerMode = GiphyPickerMode.WEBSITE
                                    }) {
                                        Text("Try giphy.com", color = CrimsonRed)
                                    }
                                }
                            }
                        } else {
                            LazyVerticalGrid(
                                columns = GridCells.Fixed(columns),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxSize()
                            ) {
                                items(state.items, key = { it.id }) { gif ->
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .aspectRatio(1.15f)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(ObsidianSurfaceVariant)
                                            .border(1.dp, SubtleBorder, RoundedCornerShape(12.dp))
                                            .clickable { onSelectGif(gif) }
                                            .testTag("giphy_item_${gif.id}")
                                    ) {
                                        AsyncImage(
                                            model = gif.previewUrl,
                                            imageLoader = gifImageLoader,
                                            contentDescription = gif.title,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.BottomEnd)
                                                .padding(6.dp)
                                                .clip(RoundedCornerShape(6.dp))
                                                .background(ObsidianBlack.copy(alpha = 0.68f))
                                                .padding(horizontal = 5.dp, vertical = 2.dp)
                                        ) {
                                            Text("GIF", style = MaterialTheme.typography.labelSmall, color = CrispWhite)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Powered by GIPHY",
                style = MaterialTheme.typography.labelSmall,
                color = SlateText
            )
            Text(
                text = if (pickerMode == GiphyPickerMode.WEBSITE) "Tap any GIF on giphy.com to attach" else "Tap any GIF to attach",
                style = MaterialTheme.typography.labelSmall,
                color = ElectricPurple
            )
        }
    }
}
