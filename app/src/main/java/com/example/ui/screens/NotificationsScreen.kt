package com.example.ui.screens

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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.MailOutline
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.Conversation
import com.example.data.model.DirectMessage
import com.example.data.model.UiState
import com.example.data.model.UserNotification
import com.example.data.model.UserProfile
import com.example.ui.components.EmptyReelState
import com.example.ui.components.UserAvatar
import com.example.ui.theme.CrimsonRed
import com.example.ui.theme.CrispWhite
import com.example.ui.theme.ElectricPurple
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceVariant
import com.example.ui.theme.SlateText
import com.example.ui.theme.SubtleBorder
import com.example.ui.viewmodel.UpReelViewModel

@Composable
fun NotificationsScreen(
    viewModel: UpReelViewModel,
    onOpenVideo: (String) -> Unit,
    onOpenCreatorProfile: (String) -> Unit,
    onOpenChat: (String) -> Unit
) {
    val notificationsState by viewModel.notifications.collectAsStateWithLifecycle()
    val conversationsState by viewModel.conversations.collectAsStateWithLifecycle()
    val creators by viewModel.creators.collectAsStateWithLifecycle()
    val themeWallpaper by viewModel.themeWallpaper.collectAsStateWithLifecycle()

    var activeSection by remember { mutableStateOf("Activity") }
    var showNewMessageDialog by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(if (themeWallpaper.uri.isNotBlank()) Color.Transparent else MaterialTheme.colorScheme.background)
            .statusBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Inbox",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground
            )

            if (activeSection == "Activity") {
                IconButton(
                    onClick = { viewModel.markAllNotificationsRead() },
                    modifier = Modifier.testTag("mark_all_read_button")
                ) {
                    Icon(Icons.Rounded.DoneAll, contentDescription = "Mark all as read", tint = ElectricPurple)
                }
            } else {
                IconButton(
                    onClick = { showNewMessageDialog = true },
                    modifier = Modifier.testTag("new_dm_button")
                ) {
                    Icon(Icons.Rounded.EditNote, contentDescription = "New message", tint = CrimsonRed)
                }
            }
        }

        // Segmented toggle
        val hasWallpaper = themeWallpaper.uri.isNotBlank()
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (hasWallpaper) 0.78f else 1f))
                .padding(4.dp)
        ) {
            listOf("Activity", "Messages").forEach { tab ->
                val selected = activeSection == tab
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (selected) CrimsonRed else Color.Transparent)
                        .clickable { activeSection = tab }
                        .padding(vertical = 10.dp)
                        .testTag("inbox_tab_${tab.lowercase()}"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = tab,
                        style = MaterialTheme.typography.labelLarge,
                        color = if (selected) CrispWhite else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        Spacer(Modifier.height(10.dp))

        if (activeSection == "Activity") {
            when (val state = notificationsState) {
                UiState.Loading -> {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = CrimsonRed)
                    }
                }
                is UiState.Error -> {
                    EmptyReelState(title = "Notifications Unavailable", subtitle = state.message)
                }
                is UiState.Success -> {
                    if (state.data.isEmpty()) {
                        EmptyReelState(
                            title = "All Caught Up",
                            subtitle = "Likes, comments, replies, and new followers will appear here."
                        )
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            items(state.data, key = { it.id }) { notif ->
                                NotificationItemRow(
                                    notif = notif,
                                    hasWallpaper = hasWallpaper,
                                    onClick = {
                                        viewModel.markNotificationRead(notif.id)
                                        when {
                                            notif.type == "message" -> onOpenChat(notif.actorId)
                                            notif.videoId.isNotBlank() -> onOpenVideo(notif.videoId)
                                            else -> onOpenCreatorProfile(notif.actorId)
                                        }
                                    }
                                )
                            }
                        }
                    }
                }
            }
        } else {
            when (val state = conversationsState) {
                UiState.Loading -> {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = ElectricPurple)
                    }
                }
                is UiState.Error -> {
                    EmptyReelState(title = "Messages Unavailable", subtitle = state.message)
                }
                is UiState.Success -> {
                    if (state.data.isEmpty()) {
                        EmptyReelState(
                            title = "No Direct Messages Yet",
                            subtitle = "Tap the compose icon to start chatting with a creator on UpReel.",
                            actionLabel = "New Message",
                            onAction = { showNewMessageDialog = true }
                        )
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            items(state.data, key = { it.id }) { conv ->
                                ConversationRow(
                                    conversation = conv,
                                    currentUserId = viewModel.currentUserId,
                                    hasWallpaper = hasWallpaper,
                                    onClick = {
                                        val otherId = if (conv.participantAId == viewModel.currentUserId) {
                                            conv.participantBId
                                        } else conv.participantAId
                                        onOpenChat(otherId)
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showNewMessageDialog) {
        val otherCreators = remember(creators) { creators.filter { it.userId != viewModel.currentUserId && it.allowMessages } }
        AlertDialog(
            onDismissRequest = { showNewMessageDialog = false },
            containerColor = ObsidianSurface,
            titleContentColor = CrispWhite,
            title = { Text("Start Direct Message") },
            text = {
                if (otherCreators.isEmpty()) {
                    Text(
                        text = "No other creators available to message yet.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = SlateText
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier.height(280.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(otherCreators, key = { it.userId }) { user ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(ObsidianSurfaceVariant)
                                    .clickable {
                                        showNewMessageDialog = false
                                        onOpenChat(user.userId)
                                    }
                                    .padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                UserAvatar(
                                    avatarUrl = user.avatarUrl,
                                    displayName = user.displayName,
                                    size = 40.dp
                                )
                                Spacer(Modifier.width(10.dp))
                                Column {
                                    Text(user.displayName, style = MaterialTheme.typography.titleSmall, color = CrispWhite)
                                    Text("@${user.username}", style = MaterialTheme.typography.labelSmall, color = SlateText)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showNewMessageDialog = false }) {
                    Text("Close", color = SlateText)
                }
            }
        )
    }
}

@Composable
private fun NotificationItemRow(
    notif: UserNotification,
    hasWallpaper: Boolean = false,
    onClick: () -> Unit
) {
    val (icon, tint) = when (notif.type) {
        "like" -> Icons.Filled.Favorite to CrimsonRed
        "comment", "reply" -> Icons.Rounded.ChatBubble to ElectricPurple
        "follow" -> Icons.Rounded.PersonAdd to CrispWhite
        "message" -> Icons.Rounded.MailOutline to ElectricPurple
        else -> Icons.Rounded.Notifications to CrimsonRed
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(
                if (!notif.read) ElectricPurple.copy(alpha = if (hasWallpaper) 0.24f else 0.14f)
                else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (hasWallpaper) 0.78f else 1f)
            )
            .border(
                1.dp,
                if (!notif.read) ElectricPurple.copy(alpha = 0.45f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.45f),
                RoundedCornerShape(16.dp)
            )
            .clickable(onClick = onClick)
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        UserAvatar(
            avatarUrl = notif.actorAvatarUrl,
            displayName = notif.actorUsername,
            size = 44.dp,
            borderColor = tint
        )
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "@${notif.actorUsername}",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = notif.messagePreview.ifBlank { notif.type },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(Modifier.width(8.dp))
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
    }
}

@Composable
private fun ConversationRow(
    conversation: Conversation,
    currentUserId: String,
    hasWallpaper: Boolean = false,
    onClick: () -> Unit
) {
    val isA = conversation.participantAId == currentUserId
    val otherName = if (isA) conversation.participantBName else conversation.participantAName
    val otherAvatar = if (isA) conversation.participantBAvatar else conversation.participantAAvatar

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (hasWallpaper) 0.78f else 1f))
            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f), RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        UserAvatar(
            avatarUrl = otherAvatar,
            displayName = otherName,
            size = 48.dp,
            borderColor = ElectricPurple
        )
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = otherName,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = conversation.lastMessageText,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun ChatScreen(
    otherUserId: String,
    viewModel: UpReelViewModel,
    onBack: () -> Unit,
    onOpenCreatorProfile: (String) -> Unit
) {
    val creators by viewModel.creators.collectAsStateWithLifecycle()
    var recipient by remember(otherUserId, creators) {
        mutableStateOf(creators.firstOrNull { it.userId == otherUserId })
    }

    LaunchedEffect(otherUserId) {
        if (recipient == null) {
            recipient = viewModel.fetchUserProfile(otherUserId)
        }
    }

    val conversationId = remember(otherUserId) { viewModel.conversationIdWith(otherUserId) }
    val messages by viewModel.observeMessages(conversationId)
        .collectAsStateWithLifecycle(initialValue = emptyList())
    var messageInput by remember { mutableStateOf("") }
    val listState = rememberLazyListState()

    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.size - 1)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBlack)
            .statusBarsPadding()
            .imePadding()
    ) {
        // Chat top bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(ObsidianSurface)
                .padding(horizontal = 8.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = CrispWhite)
            }
            UserAvatar(
                avatarUrl = recipient?.avatarUrl ?: "",
                displayName = recipient?.displayName ?: "Creator",
                size = 38.dp,
                onClick = { onOpenCreatorProfile(otherUserId) }
            )
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.clickable { onOpenCreatorProfile(otherUserId) }) {
                Text(
                    text = recipient?.displayName ?: "Creator",
                    style = MaterialTheme.typography.titleMedium,
                    color = CrispWhite
                )
                Text(
                    text = recipient?.let { "@${it.username}" } ?: "",
                    style = MaterialTheme.typography.labelSmall,
                    color = SlateText
                )
            }
        }
        HorizontalDivider(color = SubtleBorder)

        LazyColumn(
            state = listState,
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(messages, key = { it.id }) { msg ->
                MessageBubble(
                    message = msg,
                    isMine = msg.senderId == viewModel.currentUserId
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(ObsidianSurface)
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = messageInput,
                onValueChange = { messageInput = it.take(500) },
                placeholder = { Text("Message...", color = SlateText) },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = ElectricPurple,
                    unfocusedBorderColor = SubtleBorder,
                    focusedTextColor = CrispWhite,
                    unfocusedTextColor = CrispWhite
                ),
                modifier = Modifier
                    .weight(1f)
                    .testTag("dm_input")
            )
            Spacer(Modifier.width(8.dp))
            IconButton(
                onClick = {
                    val target = recipient ?: return@IconButton
                    val text = messageInput.trim()
                    if (text.isNotEmpty()) {
                        viewModel.sendDirectMessage(target, text) { ok ->
                            if (ok) messageInput = ""
                        }
                    }
                },
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(CrimsonRed)
                    .testTag("dm_send_button")
            ) {
                Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "Send message", tint = CrispWhite)
            }
        }
    }
}

@Composable
private fun MessageBubble(
    message: DirectMessage,
    isMine: Boolean
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isMine) Arrangement.End else Arrangement.Start
    ) {
        Box(
            modifier = Modifier
                .clip(
                    RoundedCornerShape(
                        topStart = 18.dp,
                        topEnd = 18.dp,
                        bottomStart = if (isMine) 18.dp else 4.dp,
                        bottomEnd = if (isMine) 4.dp else 18.dp
                    )
                )
                .background(if (isMine) CrimsonRed else ObsidianSurfaceVariant)
                .padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            Text(
                text = message.text,
                style = MaterialTheme.typography.bodyMedium,
                color = CrispWhite
            )
        }
    }
}
