package com.example.ui.components

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.data.media.compressBitmapResultToDataUri
import com.example.data.media.compressImageUriToDataUri
import com.example.ui.theme.CrimsonRed
import com.example.ui.theme.CrispWhite
import com.example.ui.theme.ElectricPurple
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceVariant
import com.example.ui.theme.SlateText
import com.example.ui.theme.SubtleBorder
import kotlinx.coroutines.launch

/**
 * Reusable PFP upload chooser supporting Photo Library (PickVisualMedia),
 * Device Photo Files (GetContent), Camera Selfie, Web URL, and Reset.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PfpUploadBottomSheet(
    currentAvatarUrl: String,
    displayName: String,
    onDismiss: () -> Unit,
    onAvatarSelected: (newAvatarUrl: String, onFinished: () -> Unit) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var isProcessing by remember { mutableStateOf(false) }
    var errorText by remember { mutableStateOf<String?>(null) }
    var showUrlInput by remember { mutableStateOf(false) }
    var urlInput by remember {
        mutableStateOf(
            if (currentAvatarUrl.startsWith("http://", true) || currentAvatarUrl.startsWith("https://", true)) {
                currentAvatarUrl
            } else {
                ""
            }
        )
    }

    fun handlePickedUri(uri: Uri?) {
        if (uri == null) return
        isProcessing = true
        errorText = null
        scope.launch {
            val result = compressImageUriToDataUri(context, uri)
            result.onSuccess { dataUri ->
                onAvatarSelected(dataUri) {
                    isProcessing = false
                    onDismiss()
                }
            }.onFailure { err ->
                isProcessing = false
                errorText = err.localizedMessage ?: "Could not load selected photo from library."
            }
        }
    }

    val filePhotoLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        handlePickedUri(uri)
    }

    val galleryPhotoLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        handlePickedUri(uri)
    }

    val cameraPreviewLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicturePreview()
    ) { bitmap ->
        if (bitmap != null) {
            isProcessing = true
            errorText = null
            scope.launch {
                val res = compressBitmapResultToDataUri(bitmap)
                res.onSuccess { dataUri ->
                    onAvatarSelected(dataUri) {
                        isProcessing = false
                        onDismiss()
                    }
                }.onFailure { err ->
                    isProcessing = false
                    errorText = err.localizedMessage ?: "Could not process camera photo."
                }
            }
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            runCatching { cameraPreviewLauncher.launch(null) }.onFailure {
                errorText = "No camera app available on this device."
            }
        } else {
            errorText = "Camera permission is required to take a profile photo."
        }
    }

    ModalBottomSheet(
        onDismissRequest = { if (!isProcessing) onDismiss() },
        sheetState = sheetState,
        containerColor = ObsidianSurface,
        contentColor = CrispWhite
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    UserAvatar(
                        avatarUrl = currentAvatarUrl,
                        displayName = displayName,
                        size = 48.dp,
                        borderColor = ElectricPurple
                    )
                    Column {
                        Text(
                            text = "Upload Profile Photo",
                            style = MaterialTheme.typography.titleMedium,
                            color = CrispWhite
                        )
                        Text(
                            text = "Choose from Photo Library, Device Files, or Camera",
                            style = MaterialTheme.typography.labelSmall,
                            color = SlateText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                IconButton(
                    onClick = { if (!isProcessing) onDismiss() },
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close", tint = SlateText)
                }
            }

            if (isProcessing) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(ObsidianSurfaceVariant)
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(22.dp),
                        color = CrimsonRed,
                        strokeWidth = 2.5.dp
                    )
                    Text(
                        text = "Processing and syncing profile photo...",
                        style = MaterialTheme.typography.bodyMedium,
                        color = CrispWhite
                    )
                }
            }

            if (!errorText.isNullOrBlank()) {
                Text(
                    text = errorText!!,
                    style = MaterialTheme.typography.bodySmall,
                    color = CrimsonRed,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(CrimsonRed.copy(alpha = 0.14f))
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                )
            }

            PfpOptionTile(
                icon = Icons.Rounded.PhotoLibrary,
                iconTint = CrimsonRed,
                title = "Photo Library (Gallery)",
                subtitle = "Pick a photo from your Photos & Albums",
                enabled = !isProcessing,
                testTag = "pfp_option_gallery",
                onClick = {
                    errorText = null
                    val launched = runCatching {
                        galleryPhotoLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    }.isSuccess
                    if (!launched) {
                        runCatching { filePhotoLauncher.launch("image/*") }.onFailure {
                            errorText = "Unable to open Photo Library on this device."
                        }
                    }
                }
            )

            PfpOptionTile(
                icon = Icons.Rounded.FolderOpen,
                iconTint = ElectricPurple,
                title = "Browse Device Photo Files",
                subtitle = "Downloads, Screenshots, Drive & Photo folders",
                enabled = !isProcessing,
                testTag = "pfp_option_files",
                onClick = {
                    errorText = null
                    runCatching { filePhotoLauncher.launch("image/*") }.onFailure {
                        errorText = "Unable to open file browser."
                    }
                }
            )

            PfpOptionTile(
                icon = Icons.Rounded.PhotoCamera,
                iconTint = CrispWhite,
                title = "Take Selfie with Camera",
                subtitle = "Capture a fresh profile photo right now",
                enabled = !isProcessing,
                testTag = "pfp_option_camera",
                onClick = {
                    errorText = null
                    val granted = ContextCompat.checkSelfPermission(
                        context,
                        Manifest.permission.CAMERA
                    ) == PackageManager.PERMISSION_GRANTED
                    if (granted) {
                        runCatching { cameraPreviewLauncher.launch(null) }.onFailure {
                            errorText = "No camera app available on this device."
                        }
                    } else {
                        cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                    }
                }
            )

            PfpOptionTile(
                icon = Icons.Rounded.Link,
                iconTint = ElectricPurple,
                title = "Paste Photo URL",
                subtitle = "Use a direct https:// image link",
                enabled = !isProcessing,
                testTag = "pfp_option_url",
                onClick = { showUrlInput = !showUrlInput }
            )

            AnimatedVisibility(visible = showUrlInput) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = urlInput,
                        onValueChange = { urlInput = it },
                        placeholder = { Text("https://example.com/avatar.jpg") },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = ElectricPurple,
                            unfocusedBorderColor = SubtleBorder,
                            focusedTextColor = CrispWhite,
                            unfocusedTextColor = CrispWhite
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("pfp_url_input")
                    )
                    Button(
                        onClick = {
                            val trimmed = urlInput.trim()
                            if (trimmed.startsWith("http://", true) || trimmed.startsWith("https://", true)) {
                                isProcessing = true
                                errorText = null
                                onAvatarSelected(trimmed) {
                                    isProcessing = false
                                    onDismiss()
                                }
                            } else {
                                errorText = "Enter a valid http:// or https:// photo link."
                            }
                        },
                        enabled = !isProcessing && urlInput.isNotBlank(),
                        colors = ButtonDefaults.buttonColors(containerColor = CrimsonRed, contentColor = CrispWhite),
                        modifier = Modifier.height(50.dp)
                    ) {
                        Text("Use")
                    }
                }
            }

            if (currentAvatarUrl.isNotBlank()) {
                PfpOptionTile(
                    icon = Icons.Rounded.DeleteOutline,
                    iconTint = CrimsonRed,
                    title = "Remove Current PFP",
                    subtitle = "Switch back to your initial monogram",
                    enabled = !isProcessing,
                    testTag = "pfp_option_remove",
                    onClick = {
                        isProcessing = true
                        errorText = null
                        onAvatarSelected("") {
                            isProcessing = false
                            onDismiss()
                        }
                    }
                )
            }
        }
    }
}

@Composable
private fun PfpOptionTile(
    icon: ImageVector,
    iconTint: Color,
    title: String,
    subtitle: String,
    enabled: Boolean,
    testTag: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(14.dp))
            .background(ObsidianSurfaceVariant)
            .border(1.dp, SubtleBorder, RoundedCornerShape(14.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(iconTint.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(20.dp))
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.titleSmall, color = CrispWhite)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = SlateText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
