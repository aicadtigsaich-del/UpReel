package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.media.MediaRecorder
import android.net.Uri
import android.os.Build
import android.util.Log
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Tag
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.RangeSlider
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.data.media.compressImageUriToDataUri
import com.example.data.media.copyPickedMediaToInternal
import com.example.data.media.deleteTempClipIfNeeded
import com.example.data.media.extractVideoThumbnailDataUri
import com.example.data.media.importVideoToInternalReels
import com.example.data.media.persistTempClipToReels
import com.example.data.media.probeVideoDurationMs
import com.example.data.model.StudioSounds
import com.example.data.model.UiState
import com.example.data.model.VideoFilter
import com.example.data.model.VideoUploadState
import com.example.ui.components.SyncedAudioTrackPlayer
import com.example.ui.components.VideoPlayerSurface
import com.example.ui.components.rememberGifImageLoader
import com.example.ui.theme.CrimsonRed
import com.example.ui.theme.CrispWhite
import com.example.ui.theme.ElectricPurple
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceVariant
import com.example.ui.theme.SlateText
import com.example.ui.theme.SubtleBorder
import com.example.ui.theme.SuccessEmerald
import com.example.ui.viewmodel.UpReelViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.File

private enum class StudioTab(val label: String) {
    TRIM("Trim"),
    FILTERS("Filters"),
    TEXT("Text"),
    SOUND("Own Song"),
    COVER("Thumbnail"),
    PUBLISH("Publish")
}

private val suggestedStudioTags = listOf(
    "upreel", "shorts", "fyp", "music", "dance", "comedy", "vlog", "cinematic", "gaming"
)

@Composable
fun CreateScreen(
    viewModel: UpReelViewModel,
    onPublished: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var selectedVideoUri by remember { mutableStateOf<String?>(null) }
    var showUrlDialog by remember { mutableStateOf(false) }
    var isCopyingGalleryVideo by remember { mutableStateOf(false) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            isCopyingGalleryVideo = true
            scope.launch {
                val res = importVideoToInternalReels(context, uri)
                isCopyingGalleryVideo = false
                res.onSuccess { persisted ->
                    selectedVideoUri = persisted
                }.onFailure { err ->
                    viewModel.showMessage(err.localizedMessage ?: "Could not import selected video")
                }
            }
        }
    }

    val fileVideoLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            isCopyingGalleryVideo = true
            scope.launch {
                val res = importVideoToInternalReels(context, uri)
                isCopyingGalleryVideo = false
                res.onSuccess { persisted ->
                    selectedVideoUri = persisted
                }.onFailure { err ->
                    viewModel.showMessage(err.localizedMessage ?: "Could not import selected video file")
                }
            }
        }
    }

    if (selectedVideoUri == null) {
        CameraRecordingScreen(
            viewModel = viewModel,
            isBusy = isCopyingGalleryVideo,
            onVideoCaptured = { capturedUri -> selectedVideoUri = capturedUri },
            onCaptureMessage = { msg -> viewModel.showMessage(msg) },
            onPickFromGallery = {
                val ok = runCatching {
                    photoPickerLauncher.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                    )
                }.isSuccess
                if (!ok) runCatching { fileVideoLauncher.launch("video/*") }
            },
            onPickFromFiles = {
                runCatching { fileVideoLauncher.launch("video/*") }
            },
            onOpenUrlDialog = { showUrlDialog = true }
        )
    } else {
        val activeUri = selectedVideoUri!!
        val handleBackToCamera = {
            viewModel.resetVideoUploadState()
            deleteTempClipIfNeeded(context, activeUri)
            selectedVideoUri = null
        }
        BackHandler { handleBackToCamera() }
        StudioEditorScreen(
            videoUri = activeUri,
            viewModel = viewModel,
            onBack = handleBackToCamera,
            onPublished = {
                viewModel.resetVideoUploadState()
                selectedVideoUri = null
                onPublished()
            }
        )
    }

    if (showUrlDialog) {
        var urlInput by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showUrlDialog = false },
            containerColor = ObsidianSurface,
            titleContentColor = CrispWhite,
            textContentColor = SlateText,
            title = { Text("Attach Video Stream URL") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Paste an HTTPS MP4 or HLS video link to edit and publish to UpReel.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    OutlinedTextField(
                        value = urlInput,
                        onValueChange = { urlInput = it },
                        placeholder = { Text("https://...") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val trimmed = urlInput.trim()
                        if (trimmed.startsWith("http://") || trimmed.startsWith("https://")) {
                            selectedVideoUri = trimmed
                            showUrlDialog = false
                        } else {
                            viewModel.showMessage("Enter a valid http(s):// video URL")
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CrimsonRed, contentColor = CrispWhite)
                ) {
                    Text("Use Video")
                }
            },
            dismissButton = {
                TextButton(onClick = { showUrlDialog = false }) {
                    Text("Cancel", color = SlateText)
                }
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StudioEditorScreen(
    videoUri: String,
    viewModel: UpReelViewModel,
    onBack: () -> Unit,
    onPublished: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val gifImageLoader = rememberGifImageLoader()
    val profileState by viewModel.currentUserProfile.collectAsStateWithLifecycle()
    val videoUploadState by viewModel.videoUploadState.collectAsStateWithLifecycle()
    val creatorProfile = (profileState as? UiState.Success)?.data
    val creatorHandle = creatorProfile?.username?.takeIf { it.isNotBlank() } ?: "creator"

    var workingVideoUri by remember(videoUri) { mutableStateOf(videoUri) }
    var activeTab by remember { mutableStateOf(StudioTab.PUBLISH) }
    var durationMs by remember(videoUri) { mutableLongStateOf(15_000L) }
    var trimRange by remember(videoUri) { mutableStateOf(0f..15_000f) }
    var isPreviewPaused by remember(videoUri) { mutableStateOf(false) }
    var previewProgress by remember(videoUri) { mutableFloatStateOf(0f) }
    var selectedFilter by remember { mutableStateOf(VideoFilter.ORIGINAL) }
    var overlayText by remember { mutableStateOf("") }
    var overlayColorHex by remember { mutableStateOf("#FFFFFF") }

    // Music / Own Song studio state
    var selectedSound by remember { mutableStateOf(StudioSounds.presets.first()) }
    var customMusicTitle by remember { mutableStateOf("") }
    var ownSongUri by remember { mutableStateOf("") }
    var ownSongTitle by remember { mutableStateOf("") }
    var ownSongArtist by remember(creatorHandle) { mutableStateOf("@$creatorHandle") }
    var isRecordingAudio by remember { mutableStateOf(false) }
    var audioRecordSeconds by remember { mutableLongStateOf(0L) }
    var audioRecorder by remember { mutableStateOf<MediaRecorder?>(null) }
    var pendingAudioFilePath by remember { mutableStateOf<String?>(null) }
    var isAudioPreviewPlaying by remember { mutableStateOf(true) }

    // Thumbnail & Title & Tags state
    var thumbnailUrl by remember { mutableStateOf("") }
    var coverFramePositionMs by remember { mutableFloatStateOf(500f) }
    var isExtractingThumbnail by remember { mutableStateOf(false) }
    var videoTitle by remember { mutableStateOf("") }
    var caption by remember { mutableStateOf("") }
    var hashtagsInput by remember { mutableStateOf("upreel shorts") }
    var isPublic by remember { mutableStateOf(true) }
    var isPublishing by remember { mutableStateOf(false) }

    LaunchedEffect(videoUri) {
        isExtractingThumbnail = true
        val probedDuration = probeVideoDurationMs(context, videoUri)
        if (probedDuration > 0L) {
            durationMs = probedDuration
            trimRange = 0f..probedDuration.toFloat()
        }
        val initialThumb = extractVideoThumbnailDataUri(context, videoUri, 500L)
        if (!initialThumb.isNullOrBlank()) {
            thumbnailUrl = initialThumb
        }
        isExtractingThumbnail = false
    }

    LaunchedEffect(isRecordingAudio) {
        if (isRecordingAudio) {
            audioRecordSeconds = 0L
            while (isRecordingAudio) {
                delay(1000L)
                audioRecordSeconds += 1L
            }
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            runCatching { audioRecorder?.stop() }
            runCatching { audioRecorder?.release() }
            audioRecorder = null
        }
    }

    fun startOwnSongRecording() {
        try {
            val dir = File(context.filesDir, "songs").apply { mkdirs() }
            val outFile = File(dir, "own_song_${System.currentTimeMillis()}.m4a")
            val recorder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                MediaRecorder(context)
            } else {
                @Suppress("DEPRECATION")
                MediaRecorder()
            }
            recorder.apply {
                setAudioSource(MediaRecorder.AudioSource.MIC)
                setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                setAudioEncodingBitRate(128_000)
                setAudioSamplingRate(44_100)
                setOutputFile(outFile.absolutePath)
                prepare()
                start()
            }
            audioRecorder = recorder
            pendingAudioFilePath = outFile.absolutePath
            isRecordingAudio = true
        } catch (e: Exception) {
            Log.e("OwnSongRecorder", "Audio recording failed", e)
            viewModel.showMessage("Could not start mic recording. Check microphone availability or import an audio track.")
        }
    }

    fun stopOwnSongRecording() {
        val recorder = audioRecorder
        val path = pendingAudioFilePath
        audioRecorder = null
        isRecordingAudio = false
        val stoppedOk = runCatching { recorder?.stop() }.isSuccess
        runCatching { recorder?.release() }
        if (stoppedOk && !path.isNullOrBlank() && File(path).exists() && File(path).length() > 0L) {
            ownSongUri = Uri.fromFile(File(path)).toString()
            if (ownSongTitle.isBlank()) {
                ownSongTitle = "My Original Song"
            }
            isAudioPreviewPlaying = true
            viewModel.showMessage("Own song recorded & synced to your Short!")
        } else {
            viewModel.showMessage("Recording was too short. Try recording at least 1 second.")
        }
    }

    val recordAudioPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            startOwnSongRecording()
        } else {
            viewModel.showMessage("Microphone permission is needed to record your own song.")
        }
    }

    val importAudioLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val asset = copyPickedMediaToInternal(context, uri, "songs", "imported_song", "audio")
                if (asset != null) {
                    ownSongUri = asset.uri
                    if (ownSongTitle.isBlank()) {
                        ownSongTitle = "My Original Track"
                    }
                    isAudioPreviewPlaying = true
                    viewModel.showMessage("Custom audio track attached!")
                } else {
                    viewModel.showMessage("Could not import selected audio file.")
                }
            }
        }
    }

    val coverImagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            isExtractingThumbnail = true
            scope.launch {
                val compressed = compressImageUriToDataUri(context, uri, maxDimensionPx = 360)
                isExtractingThumbnail = false
                compressed.onSuccess { dataUri ->
                    thumbnailUrl = dataUri
                    viewModel.showMessage("Custom thumbnail selected!")
                }.onFailure { err ->
                    viewModel.showMessage(err.localizedMessage ?: "Could not load thumbnail image.")
                }
            }
        }
    }

    val hasOwnSongAudio = ownSongUri.isNotBlank()
    if (hasOwnSongAudio) {
        SyncedAudioTrackPlayer(
            musicUrl = ownSongUri,
            isActive = !isRecordingAudio && isAudioPreviewPlaying && !isPreviewPaused,
            isMuted = isRecordingAudio,
            isUserPaused = !isAudioPreviewPlaying || isPreviewPaused
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBlack)
            .statusBarsPadding()
            .imePadding()
    ) {
        // Header bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back to camera", tint = CrispWhite)
            }
            Text("Edit Short", style = MaterialTheme.typography.titleLarge, color = CrispWhite)
            Button(
                onClick = {
                    isPublishing = true
                    val tags = hashtagsInput
                        .split(" ", ",", "#")
                        .map { it.trim().lowercase() }
                        .filter { it.isNotBlank() }
                        .distinct()
                    val effectiveMusicTitle = when {
                        hasOwnSongAudio -> ownSongTitle.trim().ifBlank { "My Original Song" }
                        customMusicTitle.isNotBlank() -> customMusicTitle.trim()
                        else -> selectedSound.title
                    }
                    val effectiveMusicArtist = when {
                        hasOwnSongAudio -> ownSongArtist.trim().ifBlank { "@$creatorHandle" }
                        customMusicTitle.isNotBlank() -> "@$creatorHandle"
                        else -> selectedSound.artist
                    }
                    scope.launch {
                        val isRemoteVideo = workingVideoUri.startsWith("https://", ignoreCase = true) ||
                            workingVideoUri.startsWith("http://", ignoreCase = true)
                        val finalVideoUri = if (isRemoteVideo) {
                            workingVideoUri
                        } else {
                            val uploaded = viewModel.uploadClipForPublish(workingVideoUri, durationMs)
                            val cloudUrl = uploaded.getOrNull()?.downloadUrl
                            if (!cloudUrl.isNullOrBlank()) {
                                deleteTempClipIfNeeded(context, workingVideoUri)
                                workingVideoUri = cloudUrl
                                cloudUrl
                            } else {
                                persistTempClipToReels(context, workingVideoUri)
                            }
                        }
                        viewModel.publishVideo(
                            videoUrl = finalVideoUri,
                            thumbnailUrl = thumbnailUrl,
                            title = videoTitle.trim(),
                            caption = caption,
                            hashtags = tags,
                            musicTitle = effectiveMusicTitle,
                            musicArtist = effectiveMusicArtist,
                            musicUrl = ownSongUri,
                            filterName = selectedFilter.label,
                            overlayText = overlayText,
                            overlayColorHex = overlayColorHex,
                            trimStartMs = trimRange.start.toLong(),
                            trimEndMs = trimRange.endInclusive.toLong(),
                            durationMs = durationMs,
                            visibility = if (isPublic) "public" else "private"
                        ) { ok ->
                            isPublishing = false
                            if (ok) onPublished()
                        }
                    }
                },
                enabled = !isPublishing && !isRecordingAudio && videoUploadState !is VideoUploadState.Uploading,
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(containerColor = CrimsonRed, contentColor = CrispWhite),
                modifier = Modifier.testTag("publish_short_button")
            ) {
                if (isPublishing || videoUploadState is VideoUploadState.Uploading) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), color = CrispWhite, strokeWidth = 2.dp)
                } else {
                    Text("Publish", style = MaterialTheme.typography.labelLarge)
                }
            }
        }

        // Video Preview (tap to toggle Play / Pause)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(0.46f)
                .padding(horizontal = 24.dp)
                .clip(RoundedCornerShape(22.dp))
                .border(1.dp, SubtleBorder, RoundedCornerShape(22.dp))
                .clickable { isPreviewPaused = !isPreviewPaused }
        ) {
            VideoPlayerSurface(
                videoUrl = workingVideoUri,
                filterName = selectedFilter.label,
                overlayText = overlayText,
                overlayColorHex = overlayColorHex,
                trimStartMs = trimRange.start.toLong(),
                trimEndMs = trimRange.endInclusive.toLong(),
                isActive = true,
                isMuted = hasOwnSongAudio || isRecordingAudio,
                isUserPaused = isPreviewPaused,
                thumbnailUrl = thumbnailUrl,
                modifier = Modifier.fillMaxSize(),
                onDurationReady = { dur ->
                    if (dur > 0L && durationMs != dur) {
                        durationMs = dur
                        trimRange = 0f..dur.toFloat()
                    }
                },
                onProgressChange = { previewProgress = it }
            )
            // Firebase Storage hosting badge / 1-tap upload pill
            val isHostedRemote = workingVideoUri.startsWith("https://", ignoreCase = true) ||
                workingVideoUri.startsWith("http://", ignoreCase = true)
            Row(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(10.dp)
                    .clip(RoundedCornerShape(50))
                    .background(ObsidianBlack.copy(alpha = 0.72f))
                    .border(
                        1.dp,
                        if (isHostedRemote) SuccessEmerald.copy(alpha = 0.7f) else ElectricPurple.copy(alpha = 0.7f),
                        RoundedCornerShape(50)
                    )
                    .clickable(enabled = !isHostedRemote && videoUploadState !is VideoUploadState.Uploading && !isPublishing) {
                        viewModel.uploadRecordedVideoToFirebaseStorage(workingVideoUri, durationMs) { res ->
                            res.onSuccess { uploaded ->
                                deleteTempClipIfNeeded(context, workingVideoUri)
                                workingVideoUri = uploaded.downloadUrl
                            }
                        }
                    }
                    .padding(horizontal = 10.dp, vertical = 6.dp)
                    .testTag("studio_upload_to_firebase_button"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Icon(
                    imageVector = if (isHostedRemote) Icons.Rounded.CloudDone else Icons.Rounded.CloudUpload,
                    contentDescription = if (isHostedRemote) "Saved to Firebase Storage" else "Save to Firebase Storage",
                    tint = if (isHostedRemote) SuccessEmerald else ElectricPurple,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = when {
                        isHostedRemote -> "Firebase Storage"
                        videoUploadState is VideoUploadState.Uploading -> "Uploading..."
                        else -> "Save to Cloud"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = CrispWhite
                )
            }
            if (isPreviewPaused) {
                Box(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .size(58.dp)
                        .clip(CircleShape)
                        .background(ObsidianBlack.copy(alpha = 0.65f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = "Resume preview",
                        tint = CrispWhite,
                        modifier = Modifier.size(34.dp)
                    )
                }
            }
            if (hasOwnSongAudio) {
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(10.dp)
                        .clip(RoundedCornerShape(50))
                        .background(ObsidianBlack.copy(alpha = 0.72f))
                        .border(1.dp, ElectricPurple.copy(alpha = 0.65f), RoundedCornerShape(50))
                        .padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.MusicNote, contentDescription = null, tint = CrimsonRed, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = ownSongTitle.ifBlank { "My Original Song" },
                        style = MaterialTheme.typography.labelSmall,
                        color = CrispWhite,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            androidx.compose.material3.LinearProgressIndicator(
                progress = { previewProgress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(3.dp)
                    .align(Alignment.BottomCenter),
                color = CrimsonRed,
                trackColor = CrispWhite.copy(alpha = 0.22f)
            )
        }

        Spacer(Modifier.height(10.dp))

        // Studio Tool Selector Bar
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(StudioTab.entries) { tab ->
                val selected = tab == activeTab
                val icon = when (tab) {
                    StudioTab.TRIM -> Icons.Rounded.ContentCut
                    StudioTab.FILTERS -> Icons.Rounded.AutoAwesome
                    StudioTab.TEXT -> Icons.Rounded.TextFields
                    StudioTab.SOUND -> Icons.Rounded.MusicNote
                    StudioTab.COVER -> Icons.Rounded.Image
                    StudioTab.PUBLISH -> Icons.Rounded.Check
                }
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(if (selected) ElectricPurple else ObsidianSurfaceVariant)
                        .clickable { activeTab = tab }
                        .padding(horizontal = 14.dp, vertical = 8.dp)
                        .testTag("studio_tab_${tab.name.lowercase()}"),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(icon, contentDescription = null, tint = CrispWhite, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(tab.label, style = MaterialTheme.typography.labelMedium, color = CrispWhite)
                }
            }
        }

        Spacer(Modifier.height(10.dp))

        // Active Tool Controls
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(0.48f)
                .background(ObsidianSurface, RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
                .padding(16.dp)
        ) {
            val fieldColors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = ElectricPurple,
                unfocusedBorderColor = SubtleBorder,
                focusedTextColor = CrispWhite,
                unfocusedTextColor = CrispWhite,
                focusedLabelColor = ElectricPurple,
                unfocusedLabelColor = SlateText
            )

            when (activeTab) {
                StudioTab.TRIM -> {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Trim Clip Duration", style = MaterialTheme.typography.titleMedium, color = CrispWhite)
                        Text(
                            text = "Start: ${trimRange.start.toLong() / 1000}s   •   End: ${trimRange.endInclusive.toLong() / 1000}s",
                            style = MaterialTheme.typography.bodyMedium,
                            color = ElectricPurple
                        )
                        RangeSlider(
                            value = trimRange,
                            onValueChange = { next ->
                                if (next.endInclusive - next.start >= 1000f) {
                                    trimRange = next
                                }
                            },
                            valueRange = 0f..durationMs.toFloat().coerceAtLeast(2000f),
                            colors = SliderDefaults.colors(
                                thumbColor = CrimsonRed,
                                activeTrackColor = CrimsonRed,
                                inactiveTrackColor = SubtleBorder
                            )
                        )
                    }
                }

                StudioTab.FILTERS -> {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("Filters & Color Effects", style = MaterialTheme.typography.titleMedium, color = CrispWhite)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            items(VideoFilter.entries) { filter ->
                                val selected = filter == selectedFilter
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(if (selected) CrimsonRed.copy(alpha = 0.25f) else ObsidianSurfaceVariant)
                                        .border(1.5.dp, if (selected) CrimsonRed else SubtleBorder, RoundedCornerShape(14.dp))
                                        .clickable { selectedFilter = filter }
                                        .padding(12.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(44.dp)
                                            .clip(CircleShape)
                                            .background(
                                                if (filter == VideoFilter.ORIGINAL) ObsidianBlack
                                                else Color(filter.tintHex)
                                            )
                                            .border(1.dp, CrispWhite.copy(alpha = 0.4f), CircleShape)
                                    )
                                    Spacer(Modifier.height(6.dp))
                                    Text(filter.label, style = MaterialTheme.typography.labelSmall, color = CrispWhite)
                                }
                            }
                        }
                    }
                }

                StudioTab.TEXT -> {
                    Column(
                        modifier = Modifier.verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text("On-Screen Text & Sticker", style = MaterialTheme.typography.titleMedium, color = CrispWhite)
                        OutlinedTextField(
                            value = overlayText,
                            onValueChange = { overlayText = it.take(120) },
                            label = { Text("Sticker text on video") },
                            singleLine = true,
                            colors = fieldColors,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            listOf("#FFFFFF", "#FF2D55", "#8B5CF6", "#FFD60A", "#00F5D4").forEach { hex ->
                                val selected = overlayColorHex == hex
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(Color(android.graphics.Color.parseColor(hex)))
                                        .border(if (selected) 3.dp else 1.dp, if (selected) CrispWhite else SubtleBorder, CircleShape)
                                        .clickable { overlayColorHex = hex }
                                )
                            }
                        }
                    }
                }

                StudioTab.SOUND -> {
                    Column(
                        modifier = Modifier.verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text("Create Your Own Song & Sounds", style = MaterialTheme.typography.titleMedium, color = CrispWhite)

                        // Own Song Studio Card
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(ObsidianSurfaceVariant)
                                .border(
                                    1.dp,
                                    if (hasOwnSongAudio || isRecordingAudio) CrimsonRed.copy(alpha = 0.7f) else SubtleBorder,
                                    RoundedCornerShape(16.dp)
                                )
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Rounded.Mic, contentDescription = null, tint = CrimsonRed, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = when {
                                            isRecordingAudio -> "Recording Song ${String.format("%02d:%02d", audioRecordSeconds / 60, audioRecordSeconds % 60)}"
                                            hasOwnSongAudio -> "Own Song Attached"
                                            else -> "Record or Import Own Song"
                                        },
                                        style = MaterialTheme.typography.titleSmall,
                                        color = if (isRecordingAudio) CrimsonRed else CrispWhite
                                    )
                                }
                                if (hasOwnSongAudio && !isRecordingAudio) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        IconButton(
                                            onClick = { isAudioPreviewPlaying = !isAudioPreviewPlaying },
                                            modifier = Modifier.size(32.dp)
                                        ) {
                                            Icon(
                                                imageVector = if (isAudioPreviewPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                                contentDescription = "Preview own song",
                                                tint = ElectricPurple
                                            )
                                        }
                                        IconButton(
                                            onClick = { ownSongUri = "" },
                                            modifier = Modifier.size(32.dp)
                                        ) {
                                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Remove own song", tint = CrimsonRed)
                                        }
                                    }
                                }
                            }

                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = {
                                        if (isRecordingAudio) {
                                            stopOwnSongRecording()
                                        } else {
                                            val granted = ContextCompat.checkSelfPermission(
                                                context,
                                                Manifest.permission.RECORD_AUDIO
                                            ) == PackageManager.PERMISSION_GRANTED
                                            if (granted) startOwnSongRecording()
                                            else recordAudioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                        }
                                    },
                                    modifier = Modifier.weight(1f).testTag("record_own_song_button"),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (isRecordingAudio) ElectricPurple else CrimsonRed,
                                        contentColor = CrispWhite
                                    ),
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp)
                                ) {
                                    Icon(
                                        imageVector = if (isRecordingAudio) Icons.Rounded.Stop else Icons.Rounded.Mic,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(if (isRecordingAudio) "Stop" else "Record Song", maxLines = 1, style = MaterialTheme.typography.labelMedium)
                                }
                                OutlinedButton(
                                    onClick = { importAudioLauncher.launch("audio/*") },
                                    enabled = !isRecordingAudio,
                                    modifier = Modifier.weight(1f).testTag("import_own_song_button"),
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp)
                                ) {
                                    Icon(Icons.Rounded.LibraryMusic, contentDescription = null, modifier = Modifier.size(16.dp), tint = ElectricPurple)
                                    Spacer(Modifier.width(6.dp))
                                    Text("Import Audio", maxLines = 1, style = MaterialTheme.typography.labelMedium, color = CrispWhite)
                                }
                            }

                            if (hasOwnSongAudio) {
                                OutlinedTextField(
                                    value = ownSongTitle,
                                    onValueChange = { ownSongTitle = it.take(80) },
                                    label = { Text("Own Song Title") },
                                    singleLine = true,
                                    colors = fieldColors,
                                    modifier = Modifier.fillMaxWidth().testTag("own_song_title_input")
                                )
                                OutlinedTextField(
                                    value = ownSongArtist,
                                    onValueChange = { ownSongArtist = it.take(60) },
                                    label = { Text("Artist Credit") },
                                    singleLine = true,
                                    colors = fieldColors,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }

                        Text("Studio Sound Library", style = MaterialTheme.typography.labelLarge, color = SlateText)
                        StudioSounds.presets.forEach { sound ->
                            val selected = !hasOwnSongAudio && sound.id == selectedSound.id && customMusicTitle.isBlank()
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (selected) ElectricPurple.copy(alpha = 0.25f) else ObsidianSurfaceVariant)
                                    .border(1.dp, if (selected) ElectricPurple else Color.Transparent, RoundedCornerShape(12.dp))
                                    .clickable {
                                        selectedSound = sound
                                        customMusicTitle = ""
                                        ownSongUri = ""
                                    }
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Rounded.MusicNote, contentDescription = null, tint = CrimsonRed)
                                    Spacer(Modifier.width(10.dp))
                                    Column {
                                        Text(sound.title, style = MaterialTheme.typography.titleSmall, color = CrispWhite)
                                        Text(sound.artist, style = MaterialTheme.typography.labelSmall, color = SlateText)
                                    }
                                }
                                if (sound.bpm > 0) {
                                    Text("${sound.bpm} BPM", style = MaterialTheme.typography.labelSmall, color = ElectricPurple)
                                }
                            }
                        }
                        OutlinedTextField(
                            value = customMusicTitle,
                            onValueChange = {
                                customMusicTitle = it.take(100)
                                if (it.isNotBlank()) ownSongUri = ""
                            },
                            label = { Text("Or enter custom sound label") },
                            singleLine = true,
                            colors = fieldColors,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                StudioTab.COVER -> {
                    Column(
                        modifier = Modifier.verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text("Video Thumbnail & Cover", style = MaterialTheme.typography.titleMedium, color = CrispWhite)
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(86.dp)
                                    .aspectRatio(9f / 14f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(ObsidianBlack)
                                    .border(1.5.dp, ElectricPurple.copy(alpha = 0.7f), RoundedCornerShape(12.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                if (thumbnailUrl.isNotBlank()) {
                                    AsyncImage(
                                        model = thumbnailUrl,
                                        imageLoader = gifImageLoader,
                                        contentDescription = "Selected video thumbnail",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                } else {
                                    Icon(Icons.Rounded.Image, contentDescription = null, tint = SlateText)
                                }
                                if (isExtractingThumbnail) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .background(ObsidianBlack.copy(alpha = 0.55f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        CircularProgressIndicator(modifier = Modifier.size(22.dp), color = CrimsonRed, strokeWidth = 2.dp)
                                    }
                                }
                            }
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "Frame time: ${(coverFramePositionMs / 1000f).let { String.format("%.1fs", it) }}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = ElectricPurple
                                )
                                Slider(
                                    value = coverFramePositionMs.coerceIn(0f, durationMs.toFloat().coerceAtLeast(1000f)),
                                    onValueChange = { coverFramePositionMs = it },
                                    valueRange = 0f..durationMs.toFloat().coerceAtLeast(1000f),
                                    colors = SliderDefaults.colors(
                                        thumbColor = CrimsonRed,
                                        activeTrackColor = CrimsonRed,
                                        inactiveTrackColor = SubtleBorder
                                    ),
                                    modifier = Modifier.testTag("thumbnail_frame_slider")
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(
                                        onClick = {
                                            isExtractingThumbnail = true
                                            scope.launch {
                                                val captured = extractVideoThumbnailDataUri(
                                                    context,
                                                    workingVideoUri,
                                                    coverFramePositionMs.toLong()
                                                )
                                                isExtractingThumbnail = false
                                                if (!captured.isNullOrBlank()) {
                                                    thumbnailUrl = captured
                                                    viewModel.showMessage("Captured thumbnail frame!")
                                                } else {
                                                    viewModel.showMessage("Could not grab frame; try uploading a cover photo.")
                                                }
                                            }
                                        },
                                        enabled = !isExtractingThumbnail,
                                        modifier = Modifier.weight(1f).testTag("capture_thumbnail_frame_button"),
                                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 6.dp)
                                    ) {
                                        Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(14.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Grab Frame", maxLines = 1, style = MaterialTheme.typography.labelSmall)
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            coverImagePicker.launch(
                                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                            )
                                        },
                                        modifier = Modifier.weight(1f).testTag("upload_thumbnail_button"),
                                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 6.dp)
                                    ) {
                                        Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(14.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Upload Cover", maxLines = 1, style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                            }
                        }
                    }
                }

                StudioTab.PUBLISH -> {
                    Column(
                        modifier = Modifier.verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        // Quick cover + title strip
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(width = 52.dp, height = 74.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(ObsidianSurfaceVariant)
                                    .border(1.dp, ElectricPurple.copy(alpha = 0.6f), RoundedCornerShape(10.dp))
                                    .clickable { activeTab = StudioTab.COVER },
                                contentAlignment = Alignment.Center
                            ) {
                                if (thumbnailUrl.isNotBlank()) {
                                    AsyncImage(
                                        model = thumbnailUrl,
                                        imageLoader = gifImageLoader,
                                        contentDescription = "Edit cover thumbnail",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                } else {
                                    Icon(Icons.Rounded.Image, contentDescription = "Pick thumbnail", tint = SlateText, modifier = Modifier.size(20.dp))
                                }
                            }
                            OutlinedTextField(
                                value = videoTitle,
                                onValueChange = { videoTitle = it.take(100) },
                                label = { Text("Video Title") },
                                placeholder = { Text("Give your Short a catchy title...") },
                                singleLine = true,
                                colors = fieldColors,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("video_title_input")
                            )
                        }

                        OutlinedTextField(
                            value = caption,
                            onValueChange = { caption = it.take(300) },
                            label = { Text("Write video description") },
                            maxLines = 3,
                            colors = fieldColors,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("video_caption_input")
                        )

                        OutlinedTextField(
                            value = hashtagsInput,
                            onValueChange = { hashtagsInput = it.take(160) },
                            label = { Text("Tags & Hashtags (space or # separated)") },
                            leadingIcon = { Icon(Icons.Rounded.Tag, contentDescription = null, tint = ElectricPurple) },
                            singleLine = true,
                            colors = fieldColors,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("video_hashtags_input")
                        )

                        // Interactive tag chips (tap suggested tags to add/remove)
                        val activeTags = remember(hashtagsInput) {
                            hashtagsInput.split(" ", ",", "#")
                                .map { it.trim().lowercase() }
                                .filter { it.isNotBlank() }
                                .distinct()
                        }
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(suggestedStudioTags) { suggested ->
                                val included = suggested in activeTags
                                Row(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(50))
                                        .background(
                                            if (included) ElectricPurple.copy(alpha = 0.28f) else ObsidianSurfaceVariant
                                        )
                                        .border(
                                            1.dp,
                                            if (included) ElectricPurple else SubtleBorder,
                                            RoundedCornerShape(50)
                                        )
                                        .clickable {
                                            val updated = if (included) {
                                                activeTags - suggested
                                            } else {
                                                activeTags + suggested
                                            }
                                            hashtagsInput = updated.joinToString(" ")
                                        }
                                        .padding(horizontal = 10.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "#$suggested",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (included) CrispWhite else SlateText
                                    )
                                    if (included) {
                                        Spacer(Modifier.width(4.dp))
                                        Icon(Icons.Rounded.Close, contentDescription = null, tint = CrispWhite, modifier = Modifier.size(12.dp))
                                    }
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = if (isPublic) Icons.Rounded.Public else Icons.Rounded.Lock,
                                    contentDescription = null,
                                    tint = if (isPublic) ElectricPurple else SlateText
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = if (isPublic) "Public on Shorts Feed" else "Private (Only Me)",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = CrispWhite
                                )
                            }
                            Switch(
                                checked = isPublic,
                                onCheckedChange = { isPublic = it },
                                colors = SwitchDefaults.colors(checkedThumbColor = CrispWhite, checkedTrackColor = CrimsonRed)
                            )
                        }
                    }
                }
            }
        }
    }
}


