package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

data class UploadedVideoResult(
    val downloadUrl: String,
    val storagePath: String
)

sealed interface VideoUploadState {
    data object Idle : VideoUploadState
    data class Uploading(
        val progress: Float,
        val bytesTransferred: Long,
        val totalBytes: Long
    ) : VideoUploadState
    data class Uploaded(
        val downloadUrl: String,
        val storagePath: String
    ) : VideoUploadState
    data class Failed(
        val message: String,
        val localFileUri: String
    ) : VideoUploadState
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val username: String = "",
    val displayName: String = "",
    val bio: String = "",
    val avatarUrl: String = "",
    val bannerUrl: String = "",
    val bannerMediaType: String = "",
    val websiteUrl: String = "",
    val youtubeHandle: String = "",
    val facebookHandle: String = "",
    val instagramHandle: String = "",
    val twitterHandle: String = "",
    val followersCount: Long = 0L,
    val followingCount: Long = 0L,
    val likesReceivedCount: Long = 0L,
    val privateAccount: Boolean = false,
    val allowMessages: Boolean = true,
    val allowComments: Boolean = true,
    val discoverable: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class UserPrivateAccount(
    @DocumentId val id: String = "",
    val userId: String = "",
    val email: String = "",
    val blockedUserIds: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FollowEdge(
    @DocumentId val id: String = "",
    val userId: String = "",
    val targetUserId: String = "",
    val username: String = "",
    val displayName: String = "",
    val avatarUrl: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class LikedVideoRef(
    @DocumentId val id: String = "",
    val userId: String = "",
    val videoId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class RepostedVideoRef(
    @DocumentId val id: String = "",
    val userId: String = "",
    val videoId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class LikedCommentRef(
    @DocumentId val id: String = "",
    val userId: String = "",
    val commentId: String = "",
    val videoId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ShortVideo(
    @DocumentId val id: String = "",
    val creatorId: String = "",
    val creatorUsername: String = "",
    val creatorDisplayName: String = "",
    val creatorAvatarUrl: String = "",
    val videoUrl: String = "",
    val thumbnailUrl: String = "",
    val title: String = "",
    val caption: String = "",
    val hashtags: List<String> = emptyList(),
    val musicTitle: String = "",
    val musicArtist: String = "",
    val musicUrl: String = "",
    val filterName: String = "Original",
    val overlayText: String = "",
    val overlayColorHex: String = "#FFFFFF",
    val trimStartMs: Long = 0L,
    val trimEndMs: Long = 0L,
    val durationMs: Long = 0L,
    val likesCount: Long = 0L,
    val commentsCount: Long = 0L,
    val viewsCount: Long = 0L,
    val sharesCount: Long = 0L,
    val visibility: String = "public",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class VideoComment(
    @DocumentId val id: String = "",
    val videoId: String = "",
    val authorId: String = "",
    val authorUsername: String = "",
    val authorAvatarUrl: String = "",
    val text: String = "",
    val mediaUrl: String = "",
    val mediaType: String = "",
    val parentCommentId: String = "",
    val likesCount: Long = 0L,
    val visibility: String = "public",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class GiphyGifItem(
    val id: String,
    val title: String,
    val previewUrl: String,
    val fullUrl: String
)

@Keep
@IgnoreExtraProperties
data class UserNotification(
    @DocumentId val id: String = "",
    val recipientId: String = "",
    val actorId: String = "",
    val actorUsername: String = "",
    val actorAvatarUrl: String = "",
    val type: String = "like",
    val videoId: String = "",
    val messagePreview: String = "",
    val read: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Conversation(
    @DocumentId val id: String = "",
    val participantIds: List<String> = emptyList(),
    val participantAId: String = "",
    val participantAName: String = "",
    val participantAAvatar: String = "",
    val participantBId: String = "",
    val participantBName: String = "",
    val participantBAvatar: String = "",
    val lastMessageText: String = "",
    val lastSenderId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class DirectMessage(
    @DocumentId val id: String = "",
    val conversationId: String = "",
    val senderId: String = "",
    val participantIds: List<String> = emptyList(),
    val text: String = "",
    val sharedVideoId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class UserReport(
    @DocumentId val id: String = "",
    val reporterId: String = "",
    val targetUserId: String = "",
    val targetVideoId: String = "",
    val reason: String = "",
    val details: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

enum class VideoFilter(val label: String, val tintHex: Long, val alpha: Float) {
    ORIGINAL("Original", 0x00000000, 0f),
    CRIMSON("Crimson", 0xFFFF2D55, 0.16f),
    VIOLET("Violet", 0xFF8B5CF6, 0.18f),
    NOIR("Noir", 0xFF0A0A12, 0.30f),
    SUNSET("Sunset", 0xFFFF7A33, 0.15f),
    CYBER("Cyber", 0xFF00D2FF, 0.15f);

    companion object {
        fun fromLabel(raw: String): VideoFilter =
            entries.firstOrNull { it.label.equals(raw, ignoreCase = true) } ?: ORIGINAL
    }
}

data class SoundTrack(
    val id: String,
    val title: String,
    val artist: String,
    val bpm: Int
)

object StudioSounds {
    val presets = listOf(
        SoundTrack("orig", "Original Sound", "Creator Audio", 0),
        SoundTrack("neon_pulse", "Midnight Pulse", "UpReel Studio", 124),
        SoundTrack("crimson_drift", "Crimson Drift", "Velvet Bass", 130),
        SoundTrack("purple_sky", "Electric Skyline", "Kova Beats", 118),
        SoundTrack("lofi_cut", "Late Night Cut", "Mono Tape", 92),
        SoundTrack("hyper_reel", "Hyper Reel", "Synth Lab", 140)
    )
}
