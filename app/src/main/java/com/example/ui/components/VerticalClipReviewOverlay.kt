package com.example.ui.components

import androidx.activity.compose.BackHandler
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
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.media.formatByteSize
import com.example.data.model.VideoUploadState
import com.example.ui.theme.CrimsonRed
import com.example.ui.theme.CrispWhite
import com.example.ui.theme.ElectricPurple
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceVariant
import com.example.ui.theme.SlateText
import com.example.ui.theme.SubtleBorder
import com.example.ui.theme.SuccessEmerald
import kotlin.math.roundToInt

data class CapturedVerticalClip(
    val localUri: String,
    val durationMs: Long,
    val fileSizeBytes: Long
)

@Composable
fun VerticalClipReviewOverlay(
    clip: CapturedVerticalClip,
    uploadState: VideoUploadState,
    onRetake: () -> Unit,
    onSaveToFirebaseStorage: () -> Unit,
    onContinueToStudio: (String) -> Unit,
    onMessage: (String) -> Unit
) {
    val clipboardManager = LocalClipboardManager.current
    var isPaused by remember(clip.localUri) { mutableStateOf(false) }
    var playbackProgress by remember(clip.localUri) { mutableFloatStateOf(0f) }

    BackHandler { onRetake() }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBlack)
    ) {
        // Adaptive 9:16 vertical short-form video preview player
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = 148.dp, top = 64.dp),
            contentAlignment = Alignment.Center
        ) {
            val containerRatio = if (maxHeight > 0.dp) maxWidth / maxHeight else 9f / 16f
            val frameModifier = if (containerRatio > 9f / 16f) {
                Modifier
                    .fillMaxHeight()
                    .aspectRatio(9f / 16f)
            } else {
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .aspectRatio(9f / 16f)
            }

            Box(
                modifier = frameModifier
                    .clip(RoundedCornerShape(22.dp))
                    .background(ObsidianSurface)
                    .border(1.5.dp, ElectricPurple.copy(alpha = 0.55f), RoundedCornerShape(22.dp))
                    .clickable { isPaused = !isPaused }
                    .testTag("captured_vertical_video_preview")
            ) {
                VideoPlayerSurface(
                    videoUrl = clip.localUri,
                    filterName = "Original",
                    overlayText = "",
                    overlayColorHex = "#FFFFFF",
                    trimStartMs = 0L,
                    trimEndMs = clip.durationMs.coerceAtLeast(0L),
                    isActive = true,
                    isMuted = false,
                    isUserPaused = isPaused,
                    modifier = Modifier.fillMaxSize(),
                    onProgressChange = { playbackProgress = it }
                )

                if (isPaused) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .size(64.dp)
                            .clip(CircleShape)
                            .background(ObsidianBlack.copy(alpha = 0.68f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PlayArrow,
                            contentDescription = "Resume recorded clip",
                            tint = CrispWhite,
                            modifier = Modifier.size(36.dp)
                        )
                    }
                }

                LinearProgressIndicator(
                    progress = { playbackProgress },
                    color = CrimsonRed,
                    trackColor = CrispWhite.copy(alpha = 0.22f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.dp)
                        .align(Alignment.BottomCenter)
                )
            }
        }

        // Top Review Header Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedButton(
                onClick = onRetake,
                enabled = uploadState !is VideoUploadState.Uploading,
                shape = RoundedCornerShape(50),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                modifier = Modifier.testTag("retake_vertical_clip_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Refresh,
                    contentDescription = "Retake video",
                    tint = CrispWhite,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text("Retake", color = CrispWhite, style = MaterialTheme.typography.labelLarge)
            }

            val seconds = ((clip.durationMs / 1000.0).roundToInt()).coerceAtLeast(1)
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(ObsidianSurfaceVariant.copy(alpha = 0.9f))
                    .border(1.dp, SubtleBorder, RoundedCornerShape(50))
                    .padding(horizontal = 14.dp, vertical = 8.dp)
            ) {
                Text(
                    text = "9:16 Vertical • ${seconds}s • ${formatByteSize(clip.fileSizeBytes)}",
                    style = MaterialTheme.typography.labelMedium,
                    color = CrispWhite,
                    modifier = Modifier.testTag("captured_clip_metadata_label")
                )
            }
        }

        // Bottom Firebase Storage Upload & Studio Controls
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        listOf(Color.Transparent, ObsidianBlack.copy(alpha = 0.96f), ObsidianBlack)
                    )
                )
                .navigationBarsPadding()
                .padding(horizontal = 18.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            when (uploadState) {
                is VideoUploadState.Idle -> {
                    Text(
                        text = "Vertical 9:16 clip ready. Save to Firebase Storage for cross-device streaming or open Studio.",
                        style = MaterialTheme.typography.bodySmall,
                        color = SlateText
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = { onContinueToStudio(clip.localUri) },
                            shape = RoundedCornerShape(50),
                            modifier = Modifier
                                .weight(0.9f)
                                .height(50.dp)
                                .testTag("continue_to_studio_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoFixHigh,
                                contentDescription = null,
                                tint = ElectricPurple,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text("Edit Clip", color = CrispWhite, maxLines = 1)
                        }

                        Button(
                            onClick = onSaveToFirebaseStorage,
                            shape = RoundedCornerShape(50),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = CrimsonRed,
                                contentColor = CrispWhite
                            ),
                            modifier = Modifier
                                .weight(1.3f)
                                .height(50.dp)
                                .testTag("save_to_firebase_storage_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CloudUpload,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text("Save to Firebase", fontWeight = FontWeight.SemiBold, maxLines = 1)
                        }
                    }
                }

                is VideoUploadState.Uploading -> {
                    val percent = (uploadState.progress * 100f).roundToInt().coerceIn(0, 100)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(ObsidianSurface)
                            .border(1.dp, ElectricPurple.copy(alpha = 0.5f), RoundedCornerShape(16.dp))
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Uploading 9:16 Short to Firebase Storage...",
                                style = MaterialTheme.typography.labelLarge,
                                color = CrispWhite
                            )
                            Text(
                                text = "$percent%",
                                style = MaterialTheme.typography.labelLarge,
                                color = ElectricPurple,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        LinearProgressIndicator(
                            progress = { uploadState.progress.coerceIn(0f, 1f) },
                            color = CrimsonRed,
                            trackColor = SubtleBorder,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(50))
                                .testTag("firebase_upload_progress_bar")
                        )
                        val totalText = if (uploadState.totalBytes > 0L) {
                            "${formatByteSize(uploadState.bytesTransferred)} / ${formatByteSize(uploadState.totalBytes)}"
                        } else {
                            "Preparing upload..."
                        }
                        Text(
                            text = totalText,
                            style = MaterialTheme.typography.bodySmall,
                            color = SlateText
                        )
                    }
                }

                is VideoUploadState.Uploaded -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(ObsidianSurface)
                            .border(1.dp, SuccessEmerald.copy(alpha = 0.65f), RoundedCornerShape(16.dp))
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.testTag("firebase_upload_success_badge")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CloudDone,
                                contentDescription = "Saved to Firebase Storage",
                                tint = SuccessEmerald,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = "Saved to Firebase Storage",
                                style = MaterialTheme.typography.titleSmall,
                                color = SuccessEmerald,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = uploadState.storagePath,
                                style = MaterialTheme.typography.bodySmall,
                                color = SlateText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(
                                onClick = {
                                    clipboardManager.setText(AnnotatedString(uploadState.downloadUrl))
                                    onMessage("Firebase Storage URL copied!")
                                },
                                modifier = Modifier.testTag("copy_firebase_video_url_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ContentCopy,
                                    contentDescription = "Copy Firebase Storage download URL",
                                    tint = ElectricPurple,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }

                    Button(
                        onClick = { onContinueToStudio(uploadState.downloadUrl) },
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ElectricPurple,
                            contentColor = CrispWhite
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("edit_saved_cloud_short_button")
                    ) {
                        Icon(Icons.Rounded.AutoFixHigh, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Edit & Publish Short", fontWeight = FontWeight.Bold)
                    }
                }

                is VideoUploadState.Failed -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(CrimsonRed.copy(alpha = 0.14f))
                            .border(1.dp, CrimsonRed.copy(alpha = 0.6f), RoundedCornerShape(14.dp))
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "Firebase Storage Upload Unavailable",
                            style = MaterialTheme.typography.labelLarge,
                            color = CrimsonRed
                        )
                        Text(
                            text = uploadState.message,
                            style = MaterialTheme.typography.bodySmall,
                            color = CrispWhite,
                            modifier = Modifier.testTag("firebase_upload_error_text")
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = { onContinueToStudio(clip.localUri) },
                            shape = RoundedCornerShape(50),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("edit_locally_fallback_button")
                        ) {
                            Text("Edit Locally", color = CrispWhite, maxLines = 1)
                        }

                        Button(
                            onClick = onSaveToFirebaseStorage,
                            shape = RoundedCornerShape(50),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = CrimsonRed,
                                contentColor = CrispWhite
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("retry_firebase_upload_button")
                        ) {
                            Text("Retry Upload", maxLines = 1)
                        }
                    }
                }
            }
        }
    }
}
