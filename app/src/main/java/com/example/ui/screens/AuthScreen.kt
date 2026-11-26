package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Login
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import com.example.R
import com.example.data.firebase.attemptAutoSignIn
import com.example.data.firebase.onGoogleSignInClicked
import com.example.ui.components.PfpUploadBottomSheet
import com.example.ui.components.UpReelBrandBadge
import com.example.ui.components.UserAvatar
import com.example.ui.theme.CrimsonRed
import com.example.ui.theme.CrispWhite
import com.example.ui.theme.ElectricPurple
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceVariant
import com.example.ui.theme.SlateText
import com.example.ui.theme.SubtleBorder

@Composable
fun AuthScreen(
    onAuthSuccess: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var isLoading by remember { mutableStateOf(false) }
    var autoCheckDone by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        attemptAutoSignIn(
            context = context,
            credentialManager = credentialManager,
            onAuthSuccess = {
                autoCheckDone = true
                onAuthSuccess()
            },
            onUnauthenticated = {
                autoCheckDone = true
            },
            scope = scope
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF1A0918),
                        ObsidianBlack,
                        Color(0xFF0E0B1D)
                    )
                )
            )
            .safeDrawingPadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 32.dp)
                .widthIn(max = 520.dp)
                .align(Alignment.Center),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            UpReelBrandBadge(showTagline = false)

            Spacer(Modifier.height(28.dp))

            Box(
                modifier = Modifier
                    .size(168.dp)
                    .clip(RoundedCornerShape(36.dp))
                    .background(Color.Black)
                    .border(
                        width = 1.5.dp,
                        brush = Brush.linearGradient(listOf(Color(0xFF0057FF), Color(0xFFFF00FF))),
                        shape = RoundedCornerShape(36.dp)
                    )
            ) {
                Image(
                    painter = painterResource(id = R.drawable.upreel_up_brand_logo),
                    contentDescription = "UpReel UP brand logo",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
            }

            Spacer(Modifier.height(28.dp))

            Text(
                text = "Watch Shorts.\nCreate More.\nShare Everything.",
                style = MaterialTheme.typography.displaySmall,
                color = CrispWhite,
                textAlign = TextAlign.Center
            )

            Spacer(Modifier.height(12.dp))

            Text(
                text = "Full-screen vertical reels, real creator tools, live reactions, and direct messaging.",
                style = MaterialTheme.typography.bodyLarge,
                color = SlateText,
                textAlign = TextAlign.Center
            )

            Spacer(Modifier.height(28.dp))

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = ObsidianSurface.copy(alpha = 0.92f)),
                border = androidx.compose.foundation.BorderStroke(1.dp, SubtleBorder)
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        FeaturePill(icon = Icons.Rounded.Videocam, label = "Create Reels", tint = CrimsonRed)
                        FeaturePill(icon = Icons.Rounded.AutoAwesome, label = "Filters & FX", tint = ElectricPurple)
                        FeaturePill(icon = Icons.Rounded.Person, label = "Real Creators", tint = CrispWhite)
                    }

                    Spacer(Modifier.height(22.dp))

                    Button(
                        onClick = {
                            errorMessage = null
                            isLoading = true
                            onGoogleSignInClicked(
                                context = context,
                                credentialManager = credentialManager,
                                onAuthSuccess = {
                                    isLoading = false
                                    onAuthSuccess()
                                },
                                onAuthError = { msg ->
                                    isLoading = false
                                    errorMessage = msg
                                },
                                scope = scope,
                                onAuthCancelled = {
                                    isLoading = false
                                }
                            )
                        },
                        enabled = !isLoading && autoCheckDone,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("google_sign_in_button"),
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = CrimsonRed,
                            contentColor = CrispWhite
                        )
                    ) {
                        if (isLoading || !autoCheckDone) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(22.dp),
                                color = CrispWhite,
                                strokeWidth = 2.5.dp
                            )
                            Spacer(Modifier.width(10.dp))
                            Text("Signing in...", style = MaterialTheme.typography.labelLarge)
                        } else {
                            Icon(Icons.AutoMirrored.Rounded.Login, contentDescription = null, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(10.dp))
                            Text("Sign in with Google", style = MaterialTheme.typography.labelLarge)
                        }
                    }

                    AnimatedVisibility(visible = errorMessage != null, enter = fadeIn()) {
                        Text(
                            text = errorMessage ?: "",
                            color = CrimsonRed,
                            style = MaterialTheme.typography.bodySmall,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(top = 12.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FeaturePill(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    tint: Color
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(ObsidianSurfaceVariant),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
        }
        Spacer(Modifier.height(6.dp))
        Text(text = label, style = MaterialTheme.typography.labelSmall, color = SlateText)
    }
}

@Composable
fun OnboardingProfileScreen(
    suggestedName: String,
    suggestedEmail: String,
    suggestedAvatarUrl: String,
    onCreateProfile: (username: String, displayName: String, bio: String, avatarUrl: String, onDone: (Boolean) -> Unit) -> Unit,
    onSignOut: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val defaultHandle = remember(suggestedName, suggestedEmail) {
        val base = suggestedName.ifBlank { suggestedEmail.substringBefore("@") }
            .lowercase()
            .replace(Regex("[^a-z0-9_]"), "")
            .take(18)
        if (base.length >= 3) base else "creator_${(100..999).random()}"
    }

    var username by remember { mutableStateOf(defaultHandle) }
    var displayName by remember { mutableStateOf(suggestedName.ifBlank { "UpReel Creator" }) }
    var bio by remember { mutableStateOf("") }
    var avatarUrl by remember { mutableStateOf(suggestedAvatarUrl) }
    var showPfpSheet by remember { mutableStateOf(false) }
    var isSaving by remember { mutableStateOf(false) }
    var validationError by remember { mutableStateOf<String?>(null) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBlack)
            .safeDrawingPadding()
            .imePadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(24.dp)
                .widthIn(max = 520.dp)
                .align(Alignment.Center),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            UpReelBrandBadge(showTagline = true)
            Spacer(Modifier.height(24.dp))

            Text(
                text = "Set Up Your Creator Account",
                style = MaterialTheme.typography.headlineMedium,
                color = CrispWhite
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = "Claim your @username and profile photo to publish Shorts, comment, and connect with creators.",
                style = MaterialTheme.typography.bodyMedium,
                color = SlateText,
                textAlign = TextAlign.Center
            )

            Spacer(Modifier.height(18.dp))

            Box(
                modifier = Modifier
                    .size(96.dp)
                    .clickable { showPfpSheet = true }
                    .testTag("onboarding_pfp_picker")
            ) {
                UserAvatar(
                    avatarUrl = avatarUrl,
                    displayName = displayName,
                    size = 92.dp,
                    borderColor = ElectricPurple
                )
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .size(30.dp)
                        .clip(CircleShape)
                        .background(CrimsonRed)
                        .border(2.dp, ObsidianBlack, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PhotoCamera,
                        contentDescription = "Upload profile photo",
                        tint = CrispWhite,
                        modifier = Modifier.size(15.dp)
                    )
                }
            }
            Text(
                text = "Tap to upload PFP from Photo Library",
                style = MaterialTheme.typography.labelSmall,
                color = SlateText,
                modifier = Modifier.padding(top = 6.dp)
            )

            Spacer(Modifier.height(20.dp))

            val fieldColors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = ElectricPurple,
                unfocusedBorderColor = SubtleBorder,
                focusedTextColor = CrispWhite,
                unfocusedTextColor = CrispWhite,
                focusedLabelColor = ElectricPurple,
                unfocusedLabelColor = SlateText,
                cursorColor = CrimsonRed
            )

            OutlinedTextField(
                value = username,
                onValueChange = {
                    username = it.lowercase().replace(Regex("[^a-z0-9_.]"), "").take(30)
                    validationError = null
                },
                label = { Text("Username (@handle)") },
                prefix = { Text("@", color = CrimsonRed, fontWeight = FontWeight.Bold) },
                singleLine = true,
                colors = fieldColors,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("onboarding_username_input")
            )

            Spacer(Modifier.height(14.dp))

            OutlinedTextField(
                value = displayName,
                onValueChange = {
                    displayName = it.take(50)
                    validationError = null
                },
                label = { Text("Display Name") },
                singleLine = true,
                colors = fieldColors,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("onboarding_displayname_input")
            )

            Spacer(Modifier.height(14.dp))

            OutlinedTextField(
                value = bio,
                onValueChange = { bio = it.take(200) },
                label = { Text("Bio (optional)") },
                maxLines = 3,
                colors = fieldColors,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("onboarding_bio_input")
            )

            if (validationError != null) {
                Spacer(Modifier.height(10.dp))
                Text(
                    text = validationError!!,
                    color = CrimsonRed,
                    style = MaterialTheme.typography.bodySmall
                )
            }

            Spacer(Modifier.height(24.dp))

            Button(
                onClick = {
                    if (username.length < 3) {
                        validationError = "Username must be at least 3 characters."
                        return@Button
                    }
                    if (displayName.isBlank()) {
                        validationError = "Please enter a display name."
                        return@Button
                    }
                    isSaving = true
                    onCreateProfile(username, displayName, bio, avatarUrl) { ok ->
                        isSaving = false
                        if (!ok) validationError = "Could not save profile. Please try again."
                    }
                },
                enabled = !isSaving,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("complete_profile_button"),
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(
                    containerColor = CrimsonRed,
                    contentColor = CrispWhite
                )
            ) {
                if (isSaving) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), color = CrispWhite, strokeWidth = 2.dp)
                } else {
                    Icon(Icons.Rounded.CheckCircle, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Start Watching & Creating", style = MaterialTheme.typography.labelLarge)
                }
            }

            Spacer(Modifier.height(12.dp))

            OutlinedButton(
                onClick = onSignOut,
                modifier = Modifier.fillMaxWidth().height(48.dp),
                shape = RoundedCornerShape(50),
                border = androidx.compose.foundation.BorderStroke(1.dp, SubtleBorder)
            ) {
                Text("Switch Account", color = SlateText)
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
                validationError = null
                onFinished()
            }
        )
    }
}
