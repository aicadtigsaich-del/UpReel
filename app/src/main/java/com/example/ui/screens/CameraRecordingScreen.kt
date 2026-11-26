package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import android.util.Log
import android.view.Surface
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.AspectRatio
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.Preview
import androidx.camera.core.resolutionselector.AspectRatioStrategy
import androidx.camera.core.resolutionselector.ResolutionSelector
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.video.FallbackStrategy
import androidx.camera.video.FileOutputOptions
import androidx.camera.video.Quality
import androidx.camera.video.QualitySelector
import androidx.camera.video.Recorder
import androidx.camera.video.Recording
import androidx.camera.video.VideoCapture
import androidx.camera.video.VideoRecordEvent
import androidx.camera.view.PreviewView
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Cameraswitch
import androidx.compose.material.icons.rounded.FlashOff
import androidx.compose.material.icons.rounded.FlashOn
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.media.clampClipDurationSeconds
import com.example.data.media.createTempCameraClipFile
import com.example.data.media.deleteTempClipIfNeeded
import com.example.ui.components.CapturedVerticalClip
import com.example.ui.components.VerticalClipReviewOverlay
import com.example.ui.theme.CrimsonRed
import com.example.ui.theme.CrispWhite
import com.example.ui.theme.ElectricPurple
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.ObsidianSurfaceVariant
import com.example.ui.theme.SlateText
import com.example.ui.theme.SubtleBorder
import com.example.ui.viewmodel.UpReelViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.io.File

private val ClipDurationPresets = listOf(15, 30, 45, 60)

@Composable
fun CameraRecordingScreen(
    viewModel: UpReelViewModel,
    isBusy: Boolean,
    onVideoCaptured: (String) -> Unit,
    onCaptureMessage: (String) -> Unit,
    onPickFromGallery: () -> Unit,
    onPickFromFiles: () -> Unit,
    onOpenUrlDialog: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val videoUploadState by viewModel.videoUploadState.collectAsStateWithLifecycle()

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        hasCameraPermission = result[Manifest.permission.CAMERA] == true ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
    }

    var maxDurationSeconds by remember { mutableIntStateOf(30) }
    var useFrontCamera by remember { mutableStateOf(false) }
    var recordAudio by remember { mutableStateOf(true) }
    var torchEnabled by remember { mutableStateOf(false) }
    var useCountdownTimer by remember { mutableStateOf(false) }
    var countdownValue by remember { mutableIntStateOf(0) }
    var isZoomed2x by remember { mutableStateOf(false) }

    var isRecording by remember { mutableStateOf(false) }
    var isStoppingRecording by remember { mutableStateOf(false) }
    var recordedDurationMs by remember { mutableLongStateOf(0L) }
    var activeRecording by remember { mutableStateOf<Recording?>(null) }
    var activeTempFile by remember { mutableStateOf<File?>(null) }
    var videoCapture by remember { mutableStateOf<VideoCapture<Recorder>?>(null) }
    var boundCamera by remember { mutableStateOf<Camera?>(null) }
    var cameraError by remember { mutableStateOf<String?>(null) }
    var capturedClip by remember { mutableStateOf<CapturedVerticalClip?>(null) }
    var handedOffToStudio by remember { mutableStateOf(false) }

    val maxDurationMs = clampClipDurationSeconds(maxDurationSeconds) * 1000L
    val progressFraction = if (isRecording && maxDurationMs > 0L) {
        (recordedDurationMs.toFloat() / maxDurationMs.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }

    fun startRecordingToTempFile() {
        val capture = videoCapture ?: return
        if (isRecording || isStoppingRecording || capturedClip != null) return

        val tempFile = createTempCameraClipFile(context)
        activeTempFile = tempFile
        recordedDurationMs = 0L
        isStoppingRecording = false

        val outputOptions = FileOutputOptions.Builder(tempFile).build()
        var pending = capture.output.prepareRecording(context, outputOptions)
        val audioGranted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        if (recordAudio && audioGranted) {
            pending = pending.withAudioEnabled()
        }

        isRecording = true
        activeRecording = pending.start(ContextCompat.getMainExecutor(context)) { event ->
            when (event) {
                is VideoRecordEvent.Status -> {
                    val elapsedMs = event.recordingStats.recordedDurationNanos / 1_000_000L
                    recordedDurationMs = elapsedMs
                    if (!isStoppingRecording && elapsedMs >= maxDurationMs) {
                        isStoppingRecording = true
                        activeRecording?.stop()
                    }
                }
                is VideoRecordEvent.Finalize -> {
                    val elapsedMs = event.recordingStats.recordedDurationNanos / 1_000_000L
                    isRecording = false
                    isStoppingRecording = false
                    activeRecording = null
                    activeTempFile = null
                    recordedDurationMs = 0L

                    if (event.hasError() && event.error != VideoRecordEvent.Finalize.ERROR_NONE) {
                        runCatching { tempFile.delete() }
                        onCaptureMessage("Recording failed (code ${event.error}). Try again.")
                    } else if (!tempFile.exists() || tempFile.length() <= 0L || elapsedMs < 800L) {
                        runCatching { tempFile.delete() }
                        onCaptureMessage("Clip too short — record at least 1 second.")
                    } else {
                        viewModel.resetVideoUploadState()
                        capturedClip = CapturedVerticalClip(
                            localUri = Uri.fromFile(tempFile).toString(),
                            durationMs = elapsedMs,
                            fileSizeBytes = tempFile.length()
                        )
                    }
                }
            }
        }
    }

    fun stopActiveRecording() {
        if (!isRecording || isStoppingRecording) return
        isStoppingRecording = true
        activeRecording?.stop()
    }

    LaunchedEffect(countdownValue) {
        if (countdownValue > 0) {
            delay(1000L)
            if (countdownValue == 1) {
                countdownValue = 0
                startRecordingToTempFile()
            } else {
                countdownValue -= 1
            }
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            runCatching { boundCamera?.cameraControl?.enableTorch(false) }
            activeRecording?.stop()
            activeRecording = null
            activeTempFile?.let { f ->
                runCatching { if (f.exists()) f.delete() }
            }
            activeTempFile = null
            if (!handedOffToStudio) {
                capturedClip?.let { clip ->
                    deleteTempClipIfNeeded(context, clip.localUri)
                }
            }
        }
    }

    val activeClip = capturedClip
    if (activeClip != null) {
        VerticalClipReviewOverlay(
            clip = activeClip,
            uploadState = videoUploadState,
            onRetake = {
                viewModel.resetVideoUploadState()
                deleteTempClipIfNeeded(context, activeClip.localUri)
                capturedClip = null
            },
            onSaveToFirebaseStorage = {
                viewModel.uploadRecordedVideoToFirebaseStorage(
                    localVideoUri = activeClip.localUri,
                    durationMs = activeClip.durationMs
                )
            },
            onContinueToStudio = { targetUri ->
                if (targetUri.startsWith("https://", ignoreCase = true) ||
                    targetUri.startsWith("http://", ignoreCase = true)
                ) {
                    deleteTempClipIfNeeded(context, activeClip.localUri)
                } else {
                    handedOffToStudio = true
                }
                capturedClip = null
                onVideoCaptured(targetUri)
            },
            onMessage = onCaptureMessage
        )
        return
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBlack)
    ) {
        if (hasCameraPermission) {
            val previewView = remember {
                PreviewView(context).apply {
                    implementationMode = PreviewView.ImplementationMode.COMPATIBLE
                    scaleType = PreviewView.ScaleType.FILL_CENTER
                }
            }

            LaunchedEffect(useFrontCamera, hasCameraPermission, activeClip == null) {
                try {
                    val providerFuture = ProcessCameraProvider.getInstance(context)
                    val provider = withContext(Dispatchers.Main) { providerFuture.get() }
                    val verticalResolutionSelector = ResolutionSelector.Builder()
                        .setAspectRatioStrategy(AspectRatioStrategy.RATIO_16_9_FALLBACK_AUTO_STRATEGY)
                        .build()
                    val preview = Preview.Builder()
                        .setResolutionSelector(verticalResolutionSelector)
                        .setTargetRotation(Surface.ROTATION_0)
                        .build().apply {
                            surfaceProvider = previewView.surfaceProvider
                        }
                    val qualitySelector = QualitySelector.fromOrderedList(
                        listOf(Quality.HD, Quality.FHD, Quality.SD),
                        FallbackStrategy.lowerQualityOrHigherThan(Quality.SD)
                    )
                    val recorder = Recorder.Builder()
                        .setAspectRatio(AspectRatio.RATIO_16_9)
                        .setQualitySelector(qualitySelector)
                        .build()
                    val capture = VideoCapture.Builder(recorder)
                        .setTargetRotation(Surface.ROTATION_0)
                        .build()
                    val selector = if (useFrontCamera) {
                        CameraSelector.DEFAULT_FRONT_CAMERA
                    } else {
                        CameraSelector.DEFAULT_BACK_CAMERA
                    }
                    provider.unbindAll()
                    val camera = provider.bindToLifecycle(lifecycleOwner, selector, preview, capture)
                    boundCamera = camera
                    videoCapture = capture
                    torchEnabled = false
                    isZoomed2x = false
                    cameraError = null
                } catch (e: Exception) {
                    Log.w("UpReelCamera", "CameraX bind failed", e)
                    cameraError = "Camera preview unavailable on this device. Upload from gallery or attach a URL below."
                }
            }

            if (cameraError == null) {
                BoxWithConstraints(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    val ratio = if (maxHeight > 0.dp) maxWidth / maxHeight else 9f / 16f
                    val viewportModifier = if (ratio > 9f / 16f) {
                        Modifier
                            .fillMaxHeight()
                            .aspectRatio(9f / 16f)
                            .clip(RoundedCornerShape(18.dp))
                    } else {
                        Modifier.fillMaxSize()
                    }
                    AndroidView(
                        factory = { previewView },
                        modifier = viewportModifier
                    )
                }
            }
        }

        if (!hasCameraPermission || cameraError != null) {
            Column(
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(horizontal = 28.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(84.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.linearGradient(
                                listOf(CrimsonRed.copy(alpha = 0.25f), ElectricPurple.copy(alpha = 0.25f))
                            )
                        )
                        .border(1.5.dp, ElectricPurple, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Videocam,
                        contentDescription = null,
                        tint = CrispWhite,
                        modifier = Modifier.size(40.dp)
                    )
                }
                Spacer(Modifier.height(18.dp))
                Text(
                    text = "UpReel Camera Studio",
                    style = MaterialTheme.typography.headlineSmall,
                    color = CrispWhite
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = cameraError ?: "Allow camera & microphone to record 15–60s Shorts directly into UpReel Studio, or upload an existing video.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = SlateText,
                    textAlign = TextAlign.Center
                )
                if (!hasCameraPermission) {
                    Spacer(Modifier.height(18.dp))
                    Button(
                        onClick = {
                            permissionLauncher.launch(
                                arrayOf(Manifest.permission.CAMERA, Manifest.permission.RECORD_AUDIO)
                            )
                        },
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.buttonColors(containerColor = ElectricPurple, contentColor = CrispWhite),
                        modifier = Modifier.testTag("grant_camera_permission_button")
                    ) {
                        Text("Enable Camera & Mic")
                    }
                }
                Spacer(Modifier.height(10.dp))
                OutlinedButton(
                    onClick = onPickFromFiles,
                    shape = RoundedCornerShape(50),
                    modifier = Modifier.testTag("browse_video_files_button")
                ) {
                    Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp), tint = ElectricPurple)
                    Spacer(Modifier.width(6.dp))
                    Text("Browse Device Video Files", color = CrispWhite)
                }
            }
        }

        // Countdown Overlay (3..2..1)
        AnimatedVisibility(
            visible = countdownValue > 0,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.Center)
        ) {
            Box(
                modifier = Modifier
                    .size(120.dp)
                    .clip(CircleShape)
                    .background(ObsidianBlack.copy(alpha = 0.72f))
                    .border(2.dp, CrimsonRed, CircleShape)
                    .clickable { countdownValue = 0 },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = countdownValue.toString(),
                    fontSize = 52.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = CrispWhite
                )
            }
        }

        // Top Camera Controls + Live Recording Progress Bar
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (isRecording) {
                LinearProgressIndicator(
                    progress = { progressFraction },
                    color = CrimsonRed,
                    trackColor = CrispWhite.copy(alpha = 0.25f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(5.dp)
                        .clip(RoundedCornerShape(50))
                        .testTag("recording_progress_bar")
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                val elapsedSec = (recordedDurationMs / 1000L).coerceAtLeast(0L)
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(ObsidianBlack.copy(alpha = 0.65f))
                        .border(
                            1.dp,
                            if (isRecording) CrimsonRed.copy(alpha = 0.8f) else CrispWhite.copy(alpha = 0.14f),
                            RoundedCornerShape(50)
                        )
                        .padding(horizontal = 14.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = if (isRecording) {
                            "REC ${String.format("%02d:%02d", elapsedSec / 60, elapsedSec % 60)} / ${maxDurationSeconds}s"
                        } else {
                            "CameraX 9:16 • Max ${maxDurationSeconds}s"
                        },
                        style = MaterialTheme.typography.labelLarge,
                        color = if (isRecording) CrimsonRed else CrispWhite,
                        modifier = Modifier.testTag("recording_timer_label")
                    )
                }

                if (hasCameraPermission && cameraError == null) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        val hasFlash = boundCamera?.cameraInfo?.hasFlashUnit() == true && !useFrontCamera
                        if (hasFlash) {
                            IconButton(
                                onClick = {
                                    val next = !torchEnabled
                                    runCatching { boundCamera?.cameraControl?.enableTorch(next) }
                                    torchEnabled = next
                                },
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(ObsidianBlack.copy(alpha = 0.6f))
                                    .testTag("camera_flash_button")
                            ) {
                                Icon(
                                    imageVector = if (torchEnabled) Icons.Rounded.FlashOn else Icons.Rounded.FlashOff,
                                    contentDescription = "Toggle flash",
                                    tint = if (torchEnabled) CrimsonRed else CrispWhite
                                )
                            }
                        }

                        IconButton(
                            onClick = { if (!isRecording) useCountdownTimer = !useCountdownTimer },
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(ObsidianBlack.copy(alpha = 0.6f))
                                .testTag("camera_countdown_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Timer,
                                contentDescription = if (useCountdownTimer) "3s countdown on" else "Countdown off",
                                tint = if (useCountdownTimer) ElectricPurple else CrispWhite
                            )
                        }

                        IconButton(
                            onClick = { if (!isRecording) recordAudio = !recordAudio },
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(ObsidianBlack.copy(alpha = 0.6f))
                                .testTag("camera_mic_button")
                        ) {
                            Icon(
                                imageVector = if (recordAudio) Icons.Rounded.Mic else Icons.Rounded.MicOff,
                                contentDescription = "Toggle mic",
                                tint = if (recordAudio) CrispWhite else CrimsonRed
                            )
                        }

                        IconButton(
                            onClick = { if (!isRecording && countdownValue == 0) useFrontCamera = !useFrontCamera },
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(ObsidianBlack.copy(alpha = 0.6f))
                                .testTag("camera_flip_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Cameraswitch,
                                contentDescription = "Flip camera",
                                tint = CrispWhite
                            )
                        }
                    }
                }
            }
        }

        // Right-side Zoom pill when CameraX zoom >= 2x is supported
        val maxZoom = boundCamera?.cameraInfo?.zoomState?.value?.maxZoomRatio ?: 1f
        if (hasCameraPermission && cameraError == null && maxZoom >= 2f) {
            Box(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(end = 16.dp)
                    .clip(CircleShape)
                    .background(ObsidianBlack.copy(alpha = 0.65f))
                    .border(1.dp, CrispWhite.copy(alpha = 0.25f), CircleShape)
                    .clickable {
                        val nextZoom = !isZoomed2x
                        runCatching {
                            boundCamera?.cameraControl?.setZoomRatio(if (nextZoom) 2f.coerceAtMost(maxZoom) else 1f)
                        }
                        isZoomed2x = nextZoom
                    }
                    .padding(horizontal = 12.dp, vertical = 10.dp)
                    .testTag("camera_zoom_button")
            ) {
                Text(
                    text = if (isZoomed2x) "2x" else "1x",
                    style = MaterialTheme.typography.labelLarge,
                    color = if (isZoomed2x) ElectricPurple else CrispWhite
                )
            }
        }

        // Bottom Duration Selector (15-60s) + Capture / Gallery / URL Dock
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(listOf(Color.Transparent, ObsidianBlack.copy(alpha = 0.94f)))
                )
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 15s / 30s / 45s / 60s Clip Length Presets
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(ObsidianBlack.copy(alpha = 0.72f))
                    .border(1.dp, SubtleBorder, RoundedCornerShape(50))
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ClipDurationPresets.forEach { sec ->
                    val selected = maxDurationSeconds == sec
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(if (selected) ElectricPurple else Color.Transparent)
                            .clickable(enabled = !isRecording && countdownValue == 0) {
                                maxDurationSeconds = sec
                            }
                            .padding(horizontal = 14.dp, vertical = 6.dp)
                            .testTag("duration_preset_${sec}s")
                    ) {
                        Text(
                            text = "${sec}s",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (selected) CrispWhite else SlateText,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                        )
                    }
                }
            }

            if (isBusy) {
                CircularProgressIndicator(color = CrimsonRed)
                Text("Importing video...", color = SlateText, style = MaterialTheme.typography.bodySmall)
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .clickable(enabled = !isRecording && countdownValue == 0, onClick = onPickFromGallery)
                            .padding(10.dp)
                            .testTag("gallery_upload_button")
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(ObsidianSurfaceVariant)
                                .border(1.dp, SubtleBorder, RoundedCornerShape(14.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.PhotoLibrary, contentDescription = "Upload from gallery", tint = CrispWhite)
                        }
                        Spacer(Modifier.height(6.dp))
                        Text("Gallery", style = MaterialTheme.typography.labelSmall, color = CrispWhite)
                    }

                    // Record / Stop Button with Live Circular Sweep Ring
                    val recordColor by animateColorAsState(
                        targetValue = when {
                            isRecording -> ElectricPurple
                            countdownValue > 0 -> SlateText
                            else -> CrimsonRed
                        },
                        label = "recColor"
                    )
                    Box(
                        modifier = Modifier
                            .size(86.dp)
                            .clickable(enabled = hasCameraPermission && videoCapture != null && !isStoppingRecording) {
                                when {
                                    isRecording -> stopActiveRecording()
                                    countdownValue > 0 -> countdownValue = 0
                                    useCountdownTimer -> countdownValue = 3
                                    else -> startRecordingToTempFile()
                                }
                            }
                            .testTag("record_video_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val strokeWidth = 4.dp.toPx()
                            drawArc(
                                color = CrispWhite.copy(alpha = 0.35f),
                                startAngle = 0f,
                                sweepAngle = 360f,
                                useCenter = false,
                                style = Stroke(width = strokeWidth)
                            )
                            if (isRecording) {
                                drawArc(
                                    color = CrimsonRed,
                                    startAngle = -90f,
                                    sweepAngle = progressFraction * 360f,
                                    useCenter = false,
                                    style = Stroke(width = strokeWidth + 1.5.dp.toPx(), cap = StrokeCap.Round)
                                )
                            } else {
                                drawArc(
                                    color = CrispWhite,
                                    startAngle = 0f,
                                    sweepAngle = 360f,
                                    useCenter = false,
                                    style = Stroke(width = strokeWidth)
                                )
                            }
                        }

                        Box(
                            modifier = Modifier
                                .size(if (isRecording) 34.dp else 64.dp)
                                .clip(if (isRecording) RoundedCornerShape(10.dp) else CircleShape)
                                .background(recordColor),
                            contentAlignment = Alignment.Center
                        ) {
                            if (isRecording) {
                                Icon(
                                    Icons.Rounded.Stop,
                                    contentDescription = "Stop recording",
                                    tint = CrispWhite,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                    }

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .clickable(enabled = !isRecording && countdownValue == 0, onClick = onOpenUrlDialog)
                            .padding(10.dp)
                            .testTag("url_upload_button")
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(ObsidianSurfaceVariant)
                                .border(1.dp, SubtleBorder, RoundedCornerShape(14.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.Link, contentDescription = "Attach video URL", tint = ElectricPurple)
                        }
                        Spacer(Modifier.height(6.dp))
                        Text("Video URL", style = MaterialTheme.typography.labelSmall, color = CrispWhite)
                    }
                }
            }
        }
    }
}
