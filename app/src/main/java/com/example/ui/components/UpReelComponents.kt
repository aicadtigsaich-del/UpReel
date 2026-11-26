package com.example.ui.components

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.view.LayoutInflater
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.annotation.OptIn
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import coil.ImageLoader
import coil.compose.AsyncImage
import coil.decode.GifDecoder
import coil.decode.ImageDecoderDecoder
import coil.request.ImageRequest
import com.example.R
import com.example.data.media.decodeBase64DataUriBitmap
import com.example.data.media.extractVideoFrameBitmap
import com.example.data.media.resolvePlayableMediaUri
import com.example.data.model.ShortVideo
import com.example.data.model.VideoFilter
import com.example.ui.theme.CrimsonRed
import com.example.ui.theme.CrispWhite
import com.example.ui.theme.ElectricPurple
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.ObsidianSurfaceVariant
import com.example.ui.theme.SlateText
import kotlinx.coroutines.delay

object UpReelGifImageLoader {
    @Volatile
    private var instance: ImageLoader? = null

    fun get(context: Context): ImageLoader {
        return instance ?: synchronized(this) {
            instance ?: ImageLoader.Builder(context.applicationContext)
                .components {
                    if (Build.VERSION.SDK_INT >= 28) {
                        add(ImageDecoderDecoder.Factory())
                    } else {
                        add(GifDecoder.Factory())
                    }
                }
                .crossfade(false)
                .build()
                .also { instance = it }
        }
    }
}

@Composable
fun rememberGifImageLoader(): ImageLoader {
    val context = LocalContext.current
    return remember(context.applicationContext) {
        UpReelGifImageLoader.get(context)
    }
}

@Composable
fun ThemeWallpaperBackdrop(
    uri: String,
    mediaType: String,
    modifier: Modifier = Modifier
) {
    if (uri.isBlank()) return
    val imageLoader = rememberGifImageLoader()
    Box(modifier = modifier) {
        if (mediaType == "video") {
            VideoPlayerSurface(
                videoUrl = uri,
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
        } else {
            AsyncImage(
                model = uri,
                imageLoader = imageLoader,
                contentDescription = "Theme wallpaper",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

fun buildSocialProfileUrl(platform: String, rawValue: String): String? {
    val trimmed = rawValue.trim()
    if (trimmed.isBlank()) return null
    if (trimmed.startsWith("http://", ignoreCase = true) || trimmed.startsWith("https://", ignoreCase = true)) {
        return trimmed
    }
    val cleanedNoAt = trimmed.removePrefix("@").trimStart('/')
    return when (platform) {
        "youtube" -> {
            val ytPath = if (trimmed.startsWith("@")) trimmed else "@$cleanedNoAt"
            "https://www.youtube.com/$ytPath"
        }
        "facebook" -> "https://www.facebook.com/$cleanedNoAt"
        "instagram" -> "https://www.instagram.com/$cleanedNoAt"
        "twitter" -> "https://x.com/$cleanedNoAt"
        else -> "https://$trimmed"
    }
}

fun openExternalUrl(context: Context, url: String) {
    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
    runCatching { context.startActivity(intent) }
}

@Composable
fun UpReelBrandBadge(
    modifier: Modifier = Modifier,
    showTagline: Boolean = false
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Image(
            painter = painterResource(id = R.drawable.upreel_up_brand_logo),
            contentDescription = "UpReel logo",
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(36.dp)
                .clip(RoundedCornerShape(10.dp))
                .border(1.dp, CrispWhite.copy(alpha = 0.16f), RoundedCornerShape(10.dp))
        )
        Spacer(Modifier.width(10.dp))
        Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "Up",
                    style = MaterialTheme.typography.titleLarge,
                    color = CrispWhite
                )
                Text(
                    text = "Reel",
                    style = MaterialTheme.typography.titleLarge,
                    color = CrimsonRed
                )
            }
            if (showTagline) {
                Text(
                    text = "Watch Shorts. Create More.",
                    style = MaterialTheme.typography.labelSmall,
                    color = SlateText
                )
            }
        }
    }
}

@Composable
fun UserAvatar(
    avatarUrl: String,
    displayName: String,
    size: Dp = 42.dp,
    borderColor: Color = CrimsonRed,
    onClick: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val initial = displayName.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "U"
    val baseModifier = Modifier
        .size(size)
        .clip(CircleShape)
        .border(1.5.dp, borderColor, CircleShape)
        .background(
            Brush.linearGradient(listOf(CrimsonRed.copy(alpha = 0.85f), ElectricPurple.copy(alpha = 0.85f)))
        )
        .let { if (onClick != null) it.clickable(onClick = onClick) else it }

    val inlineBitmap = remember(avatarUrl) {
        if (avatarUrl.startsWith("data:image/", ignoreCase = true)) {
            decodeBase64DataUriBitmap(avatarUrl)
        } else {
            null
        }
    }

    Box(modifier = baseModifier, contentAlignment = Alignment.Center) {
        // Always keep initial underneath as seamless fallback if network/local photo fails
        Text(
            text = initial,
            color = CrispWhite,
            fontWeight = FontWeight.Bold,
            fontSize = (size.value * 0.42f).sp
        )

        if (inlineBitmap != null) {
            Image(
                bitmap = inlineBitmap.asImageBitmap(),
                contentDescription = "$displayName avatar",
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )
        } else if (avatarUrl.isNotBlank() && !avatarUrl.startsWith("data:", ignoreCase = true)) {
            AsyncImage(
                model = remember(avatarUrl) {
                    ImageRequest.Builder(context)
                        .data(avatarUrl)
                        .crossfade(false)
                        .build()
                },
                contentDescription = "$displayName avatar",
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )
        }
    }
}

fun formatCompactCount(count: Long): String {
    return when {
        count >= 1_000_000L -> String.format("%.1fM", count / 1_000_000.0).replace(".0M", "M")
        count >= 1_000L -> String.format("%.1fK", count / 1_000.0).replace(".0K", "K")
        else -> count.toString()
    }
}

fun parseColorHex(hex: String, fallback: Color = CrispWhite): Color {
    return try {
        Color(android.graphics.Color.parseColor(hex))
    } catch (_: Exception) {
        fallback
    }
}

@OptIn(UnstableApi::class)
@Composable
fun VideoPlayerSurface(
    videoUrl: String,
    filterName: String,
    overlayText: String,
    overlayColorHex: String,
    trimStartMs: Long,
    trimEndMs: Long,
    isActive: Boolean,
    isMuted: Boolean,
    isUserPaused: Boolean,
    modifier: Modifier = Modifier,
    showErrorMessage: Boolean = true,
    thumbnailUrl: String = "",
    seekRequestPositionMs: Long? = null,
    seekRequestNonce: Int = 0,
    onDurationReady: (Long) -> Unit = {},
    onProgressChange: (Float) -> Unit = {},
    onPositionChange: (Long, Long) -> Unit = { _, _ -> }
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var retryNonce by remember(videoUrl) { mutableIntStateOf(0) }
    var hasPlaybackError by remember(videoUrl, retryNonce) { mutableStateOf(false) }
    var isBuffering by remember(videoUrl, isActive, retryNonce) { mutableStateOf(isActive) }
    var hasRenderedFirstFrame by remember(videoUrl, isActive, retryNonce) { mutableStateOf(false) }
    var durationMs by remember(videoUrl) { mutableLongStateOf(0L) }

    val posterDataUriBitmap = remember(thumbnailUrl) {
        if (thumbnailUrl.startsWith("data:image/", ignoreCase = true)) {
            decodeBase64DataUriBitmap(thumbnailUrl)
        } else null
    }
    val localPosterBitmap by produceState<Bitmap?>(initialValue = null, videoUrl, thumbnailUrl) {
        value = if (thumbnailUrl.isBlank() && videoUrl.isNotBlank()) {
            extractVideoFrameBitmap(context, videoUrl, trimStartMs.coerceAtLeast(300L))
        } else null
    }

    // Only allocate an ExoPlayer hardware decoder when this page/surface is active!
    // Prevents MediaCodec decoder exhaustion across offscreen VerticalPager pages.
    val activePlayer: ExoPlayer? = remember(videoUrl, isActive, retryNonce) {
        if (!isActive || videoUrl.isBlank()) {
            null
        } else {
            runCatching {
                val playableUri = resolvePlayableMediaUri(videoUrl)
                ExoPlayer.Builder(context).build().apply {
                    repeatMode = Player.REPEAT_MODE_ONE
                    setMediaItem(MediaItem.fromUri(playableUri))
                    prepare()
                }
            }.getOrNull()
        }
    }

    if (isActive && activePlayer == null && videoUrl.isNotBlank() && !hasPlaybackError) {
        hasPlaybackError = true
        isBuffering = false
    }

    if (activePlayer != null) {
        DisposableEffect(activePlayer) {
            val listener = object : Player.Listener {
                override fun onPlaybackStateChanged(playbackState: Int) {
                    isBuffering = playbackState == Player.STATE_BUFFERING
                    if (playbackState == Player.STATE_READY) {
                        val dur = activePlayer.duration.coerceAtLeast(0L)
                        if (dur > 0L) {
                            durationMs = dur
                            onDurationReady(dur)
                        }
                        if (trimStartMs > 0L && activePlayer.currentPosition < trimStartMs) {
                            activePlayer.seekTo(trimStartMs)
                        }
                    }
                }

                override fun onRenderedFirstFrame() {
                    hasRenderedFirstFrame = true
                    isBuffering = false
                }

                override fun onPlayerError(error: PlaybackException) {
                    hasPlaybackError = true
                    isBuffering = false
                }
            }
            activePlayer.addListener(listener)
            onDispose {
                activePlayer.removeListener(listener)
                activePlayer.release()
            }
        }

        LaunchedEffect(activePlayer, isActive, isUserPaused, isMuted, hasPlaybackError) {
            activePlayer.volume = if (isMuted) 0f else 1f
            activePlayer.playWhenReady = !hasPlaybackError && isActive && !isUserPaused
        }

        LaunchedEffect(activePlayer, seekRequestNonce) {
            val targetMs = seekRequestPositionMs
            if (seekRequestNonce > 0 && targetMs != null && !hasPlaybackError) {
                activePlayer.seekTo(targetMs.coerceAtLeast(0L))
            }
        }

        DisposableEffect(lifecycleOwner, activePlayer, isActive, isUserPaused, hasPlaybackError) {
            val observer = LifecycleEventObserver { _, event ->
                when (event) {
                    Lifecycle.Event.ON_PAUSE -> activePlayer.pause()
                    Lifecycle.Event.ON_RESUME -> {
                        if (isActive && !isUserPaused && !hasPlaybackError) {
                            activePlayer.play()
                        }
                    }
                    else -> Unit
                }
            }
            lifecycleOwner.lifecycle.addObserver(observer)
            onDispose {
                lifecycleOwner.lifecycle.removeObserver(observer)
            }
        }

        LaunchedEffect(activePlayer, isActive, isUserPaused, trimStartMs, trimEndMs, durationMs) {
            while (isActive && !hasPlaybackError) {
                val dur = if (durationMs > 0L) durationMs else activePlayer.duration.coerceAtLeast(1L)
                val pos = activePlayer.currentPosition.coerceAtLeast(0L)
                if (trimEndMs > trimStartMs && trimEndMs <= dur) {
                    if (pos >= trimEndMs || pos < trimStartMs) {
                        activePlayer.seekTo(trimStartMs)
                    }
                    val span = (trimEndMs - trimStartMs).coerceAtLeast(1L)
                    onProgressChange(((pos - trimStartMs).toFloat() / span.toFloat()).coerceIn(0f, 1f))
                    onPositionChange((pos - trimStartMs).coerceIn(0L, span), span)
                } else {
                    onProgressChange((pos.toFloat() / dur.toFloat()).coerceIn(0f, 1f))
                    onPositionChange(pos.coerceIn(0L, dur), dur)
                }
                delay(100L)
            }
        }
    }

    val filter = VideoFilter.fromLabel(filterName)

    Box(modifier = modifier.background(ObsidianBlack)) {
        if (activePlayer != null && !hasPlaybackError) {
            AndroidView(
                factory = { ctx ->
                    val inflated = runCatching {
                        LayoutInflater.from(ctx).inflate(R.layout.player_view_texture, null) as? PlayerView
                    }.getOrNull()
                    (inflated ?: PlayerView(ctx)).apply {
                        useController = false
                        resizeMode = AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                        layoutParams = FrameLayout.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.MATCH_PARENT
                        )
                        player = activePlayer
                    }
                },
                update = { view ->
                    if (view.player !== activePlayer) {
                        view.player = activePlayer
                    }
                },
                modifier = Modifier.fillMaxSize()
            )
        }

        // Poster frame shown smoothly when inactive, loading first frame, or on playback error
        if (!isActive || hasPlaybackError || !hasRenderedFirstFrame) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                Color(0xFF140D1E),
                                ObsidianBlack,
                                Color(0xFF1D0A14)
                            )
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                val posterAlpha = if (hasPlaybackError && showErrorMessage) 0.36f else 1f
                when {
                    posterDataUriBitmap != null -> {
                        Image(
                            bitmap = posterDataUriBitmap.asImageBitmap(),
                            contentDescription = "Reel cover",
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop,
                            alpha = posterAlpha
                        )
                    }
                    thumbnailUrl.isNotBlank() && !thumbnailUrl.startsWith("data:", ignoreCase = true) -> {
                        AsyncImage(
                            model = thumbnailUrl,
                            contentDescription = "Reel cover",
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop,
                            alpha = posterAlpha
                        )
                    }
                    localPosterBitmap != null -> {
                        Image(
                            bitmap = localPosterBitmap!!.asImageBitmap(),
                            contentDescription = "Reel cover",
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop,
                            alpha = posterAlpha
                        )
                    }
                    hasPlaybackError -> {
                        Image(
                            painter = painterResource(id = R.drawable.upreel_studio_banner_1795219031177),
                            contentDescription = "Reel visual backdrop",
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop,
                            alpha = if (showErrorMessage) 0.42f else 0.92f
                        )
                    }
                }

                if (isActive && isBuffering && !hasPlaybackError) {
                    CircularProgressIndicator(
                        color = CrimsonRed,
                        modifier = Modifier.size(36.dp),
                        strokeWidth = 3.dp
                    )
                }

                if (hasPlaybackError && showErrorMessage) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(24.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.VideoLibrary,
                            contentDescription = "Video source unavailable",
                            tint = CrispWhite.copy(alpha = 0.88f),
                            modifier = Modifier.size(44.dp)
                        )
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = "Could not play this Short",
                            style = MaterialTheme.typography.titleSmall,
                            color = CrispWhite,
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = if (videoUrl.startsWith("http", ignoreCase = true)) {
                                "Check your connection or tap Retry to reload the stream."
                            } else {
                                "Local clips play on the uploader's device; public HTTPS streams play everywhere."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = SlateText,
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(14.dp))
                        Button(
                            onClick = {
                                hasPlaybackError = false
                                isBuffering = true
                                retryNonce += 1
                            },
                            shape = RoundedCornerShape(50),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = CrimsonRed,
                                contentColor = CrispWhite
                            )
                        ) {
                            Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Retry Playback", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }
        }

        if (filter.alpha > 0f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(filter.tintHex).copy(alpha = filter.alpha))
            )
        }

        if (overlayText.isNotBlank()) {
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(horizontal = 24.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(ObsidianBlack.copy(alpha = 0.55f))
                    .border(1.dp, CrispWhite.copy(alpha = 0.18f), RoundedCornerShape(12.dp))
                    .padding(horizontal = 16.dp, vertical = 10.dp)
            ) {
                Text(
                    text = overlayText,
                    style = MaterialTheme.typography.titleLarge,
                    color = parseColorHex(overlayColorHex, CrispWhite),
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
fun SyncedAudioTrackPlayer(
    musicUrl: String,
    isActive: Boolean,
    isMuted: Boolean,
    isUserPaused: Boolean
) {
    if (musicUrl.isBlank() || !isActive) return
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var hasAudioError by remember(musicUrl) { mutableStateOf(false) }

    val audioPlayer = remember(musicUrl) {
        runCatching {
            ExoPlayer.Builder(context).build().apply {
                repeatMode = Player.REPEAT_MODE_ONE
                setMediaItem(MediaItem.fromUri(resolvePlayableMediaUri(musicUrl)))
                prepare()
            }
        }.getOrNull()
    } ?: return

    DisposableEffect(audioPlayer) {
        val listener = object : Player.Listener {
            override fun onPlayerError(error: PlaybackException) {
                hasAudioError = true
            }
        }
        audioPlayer.addListener(listener)
        onDispose {
            audioPlayer.removeListener(listener)
            audioPlayer.release()
        }
    }

    LaunchedEffect(isActive, isUserPaused, isMuted, hasAudioError) {
        audioPlayer.volume = if (isMuted) 0f else 1f
        audioPlayer.playWhenReady = !hasAudioError && isActive && !isUserPaused
    }

    DisposableEffect(lifecycleOwner, audioPlayer, isActive, isUserPaused, hasAudioError) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_PAUSE -> audioPlayer.pause()
                Lifecycle.Event.ON_RESUME -> {
                    if (isActive && !isUserPaused && !hasAudioError) audioPlayer.play()
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
}

@Composable
fun VideoGridCard(
    video: ShortVideo,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    animatedThumbnails: Boolean = true
) {
    val context = LocalContext.current
    val gifImageLoader = rememberGifImageLoader()
    val filter = VideoFilter.fromLabel(video.filterName)

    val inlineThumbBitmap = remember(video.thumbnailUrl) {
        if (video.thumbnailUrl.startsWith("data:image/", ignoreCase = true)) {
            decodeBase64DataUriBitmap(video.thumbnailUrl)
        } else null
    }

    val fallbackFrameBitmap by produceState<Bitmap?>(initialValue = null, video.videoUrl, video.thumbnailUrl) {
        value = if (video.thumbnailUrl.isBlank() && video.videoUrl.isNotBlank()) {
            extractVideoFrameBitmap(context, video.videoUrl, 450L)
        } else {
            null
        }
    }

    val motionScale = if (animatedThumbnails) {
        val transition = rememberInfiniteTransition(label = "thumbMotion")
        val animated by transition.animateFloat(
            initialValue = 1.0f,
            targetValue = 1.06f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 4200, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "thumbScale"
        )
        animated
    } else {
        1.0f
    }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(ObsidianSurfaceVariant)
            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f), RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
    ) {
        val imageModifier = Modifier
            .fillMaxSize()
            .graphicsLayer {
                scaleX = motionScale
                scaleY = motionScale
            }

        when {
            inlineThumbBitmap != null -> {
                Image(
                    bitmap = inlineThumbBitmap.asImageBitmap(),
                    contentDescription = video.title.ifBlank { video.caption.ifBlank { "Short video thumbnail" } },
                    contentScale = ContentScale.Crop,
                    modifier = imageModifier
                )
            }
            video.thumbnailUrl.isNotBlank() && !video.thumbnailUrl.startsWith("data:", ignoreCase = true) -> {
                AsyncImage(
                    model = video.thumbnailUrl,
                    imageLoader = gifImageLoader,
                    contentDescription = video.title.ifBlank { video.caption.ifBlank { "Short video thumbnail" } },
                    contentScale = ContentScale.Crop,
                    modifier = imageModifier
                )
            }
            fallbackFrameBitmap != null -> {
                Image(
                    bitmap = fallbackFrameBitmap!!.asImageBitmap(),
                    contentDescription = video.title.ifBlank { video.caption.ifBlank { "Short video thumbnail" } },
                    contentScale = ContentScale.Crop,
                    modifier = imageModifier
                )
            }
            else -> {
                Image(
                    painter = painterResource(id = R.drawable.upreel_studio_banner_1795219031177),
                    contentDescription = video.title.ifBlank { video.caption.ifBlank { "Short video thumbnail" } },
                    contentScale = ContentScale.Crop,
                    modifier = imageModifier
                )
            }
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color(filter.tintHex).copy(alpha = (filter.alpha + 0.14f).coerceAtMost(0.45f)),
                            ObsidianBlack.copy(alpha = 0.16f),
                            ObsidianBlack.copy(alpha = 0.88f)
                        )
                    )
                )
        )
        if (video.overlayText.isNotBlank()) {
            Text(
                text = video.overlayText,
                style = MaterialTheme.typography.labelLarge,
                color = parseColorHex(video.overlayColorHex, CrispWhite),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(horizontal = 10.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(ObsidianBlack.copy(alpha = 0.55f))
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            )
        }
        Row(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(8.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(ObsidianBlack.copy(alpha = 0.58f))
                .padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Filled.PlayArrow,
                contentDescription = null,
                tint = CrimsonRed,
                modifier = Modifier.size(14.dp)
            )
            Spacer(Modifier.width(2.dp))
            Text(
                text = formatCompactCount(video.viewsCount),
                style = MaterialTheme.typography.labelSmall,
                color = CrispWhite
            )
        }

        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .padding(10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                UserAvatar(
                    avatarUrl = video.creatorAvatarUrl,
                    displayName = video.creatorDisplayName,
                    size = 22.dp,
                    borderColor = ElectricPurple
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = "@${video.creatorUsername}",
                    style = MaterialTheme.typography.labelMedium,
                    color = CrispWhite,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            val displayHeadline = video.title.ifBlank { video.caption }
            if (displayHeadline.isNotBlank()) {
                Spacer(Modifier.height(4.dp))
                Text(
                    text = displayHeadline,
                    style = if (video.title.isNotBlank()) MaterialTheme.typography.labelLarge else MaterialTheme.typography.bodySmall,
                    color = CrispWhite.copy(alpha = 0.94f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (video.musicTitle.isNotBlank()) {
                Spacer(Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.MusicNote,
                        contentDescription = null,
                        tint = ElectricPurple,
                        modifier = Modifier.size(12.dp)
                    )
                    Spacer(Modifier.width(3.dp))
                    Text(
                        text = video.musicTitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = SlateText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
fun EmptyReelState(
    title: String,
    subtitle: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Image(
            painter = painterResource(id = R.drawable.upreel_empty_reel_1795219030802),
            contentDescription = title,
            modifier = Modifier
                .size(180.dp)
                .clip(RoundedCornerShape(24.dp)),
            contentScale = ContentScale.Crop
        )
        Spacer(Modifier.height(16.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        if (actionLabel != null && onAction != null) {
            Spacer(Modifier.height(16.dp))
            androidx.compose.material3.Button(
                onClick = onAction,
                shape = RoundedCornerShape(50),
                colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                    containerColor = CrimsonRed,
                    contentColor = CrispWhite
                )
            ) {
                Text(text = actionLabel, style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}
