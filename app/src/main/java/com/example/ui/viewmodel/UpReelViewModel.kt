package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.firebase.UpReelRepository
import com.example.data.firebase.unwrapFirestoreError
import com.example.data.model.Conversation
import com.example.data.model.DirectMessage
import com.example.data.model.FollowEdge
import com.example.data.model.ShortVideo
import com.example.data.model.UiState
import com.example.data.model.UploadedVideoResult
import com.example.data.model.UserNotification
import com.example.data.model.UserPrivateAccount
import com.example.data.model.UserProfile
import com.example.data.model.VideoComment
import com.example.data.model.VideoUploadState
import com.example.data.preferences.AppSettingsConfig
import com.example.data.preferences.ThemePreferencesRepository
import com.example.data.preferences.ThemeWallpaperConfig
import com.example.data.remote.GiphyRepository
import com.example.data.remote.GiphySearchState
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class UpReelViewModel(
    private val repository: UpReelRepository,
    private val themePrefs: ThemePreferencesRepository,
    val currentUserId: String,
    private val giphyRepository: GiphyRepository = GiphyRepository()
) : ViewModel() {

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    val darkMode: StateFlow<Boolean> = themePrefs.darkModeFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), true)

    val themeWallpaper: StateFlow<ThemeWallpaperConfig> = themePrefs.themeWallpaperFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), ThemeWallpaperConfig())

    val appSettings: StateFlow<AppSettingsConfig> = themePrefs.appSettingsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), AppSettingsConfig())

    private val _giphyState = MutableStateFlow<GiphySearchState>(GiphySearchState.Idle)
    val giphyState: StateFlow<GiphySearchState> = _giphyState.asStateFlow()
    private var giphySearchJob: Job? = null

    private val _videoUploadState = MutableStateFlow<VideoUploadState>(VideoUploadState.Idle)
    val videoUploadState: StateFlow<VideoUploadState> = _videoUploadState.asStateFlow()
    private var videoUploadJob: Job? = null

    val currentUserProfile: StateFlow<UiState<UserProfile?>> =
        repository.observeCurrentUserProfile(currentUserId)
            .map<UserProfile?, UiState<UserProfile?>> { UiState.Success(it) }
            .catch { error ->
                val root = unwrapFirestoreError(error)
                Log.w(TAG, "Error observing profile", root)
                emit(UiState.Error(root.message ?: "Failed to load profile"))
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), UiState.Loading)

    val privateAccount: StateFlow<UserPrivateAccount?> =
        repository.observePrivateAccount(currentUserId)
            .catch { error ->
                val root = unwrapFirestoreError(error)
                Log.w(TAG, "Error observing private account", root)
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), null)

    private val blockedIdsFlow: Flow<Set<String>> = privateAccount.map { it?.blockedUserIds?.toSet() ?: emptySet() }

    val publicVideos: StateFlow<UiState<List<ShortVideo>>> =
        combine(
            repository.observePublicVideos(),
            blockedIdsFlow
        ) { videos, blocked ->
            videos.filter { it.creatorId !in blocked }
        }
            .map<List<ShortVideo>, UiState<List<ShortVideo>>> { UiState.Success(it) }
            .catch { error ->
                val root = unwrapFirestoreError(error)
                Log.w(TAG, "Error observing videos", root)
                emit(UiState.Error(root.message ?: "Failed to load Shorts feed"))
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), UiState.Loading)

    val creators: StateFlow<List<UserProfile>> =
        combine(
            repository.observeDiscoverableCreators(),
            blockedIdsFlow
        ) { list, blocked ->
            list.filter { it.userId !in blocked }
        }
            .catch { error ->
                val root = unwrapFirestoreError(error)
                Log.w(TAG, "Error observing creators", root)
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), emptyList())

    val followingIds: StateFlow<Set<String>> =
        repository.observeFollowingIds(currentUserId)
            .catch { error ->
                val root = unwrapFirestoreError(error)
                Log.w(TAG, "Error observing following", root)
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), emptySet())

    val followingList: StateFlow<List<FollowEdge>> =
        repository.observeFollowingList(currentUserId)
            .catch { unwrapFirestoreError(it) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), emptyList())

    val followersList: StateFlow<List<FollowEdge>> =
        repository.observeFollowersList(currentUserId)
            .catch { unwrapFirestoreError(it) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), emptyList())

    val likedVideoIds: StateFlow<List<String>> =
        repository.observeLikedVideoIds(currentUserId)
            .catch { error ->
                val root = unwrapFirestoreError(error)
                Log.w(TAG, "Error observing likes", root)
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), emptyList())

    val repostedVideoIds: StateFlow<List<String>> =
        repository.observeRepostedVideoIds(currentUserId)
            .catch { error ->
                val root = unwrapFirestoreError(error)
                Log.w(TAG, "Error observing reposts", root)
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), emptyList())

    val likedCommentIds: StateFlow<Set<String>> =
        repository.observeLikedCommentIds(currentUserId)
            .catch { error ->
                val root = unwrapFirestoreError(error)
                Log.w(TAG, "Error observing liked comments", root)
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), emptySet())

    val notifications: StateFlow<UiState<List<UserNotification>>> =
        repository.observeNotifications(currentUserId)
            .map<List<UserNotification>, UiState<List<UserNotification>>> { UiState.Success(it) }
            .catch { error ->
                val root = unwrapFirestoreError(error)
                Log.w(TAG, "Error observing notifications", root)
                emit(UiState.Error(root.message ?: "Failed to load notifications"))
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), UiState.Loading)

    val unreadNotificationsCount: StateFlow<Int> =
        notifications.map { state ->
            if (state is UiState.Success) state.data.count { !it.read } else 0
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), 0)

    val conversations: StateFlow<UiState<List<Conversation>>> =
        repository.observeConversations(currentUserId)
            .map<List<Conversation>, UiState<List<Conversation>>> { UiState.Success(it) }
            .catch { error ->
                val root = unwrapFirestoreError(error)
                Log.w(TAG, "Error observing conversations", root)
                emit(UiState.Error(root.message ?: "Failed to load messages"))
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), UiState.Loading)

    fun observeCreatorVideos(creatorId: String): Flow<List<ShortVideo>> =
        repository.observeCreatorVideos(creatorId, includePrivate = creatorId == currentUserId)
            .catch { unwrapFirestoreError(it) }

    fun observeComments(videoId: String): Flow<List<VideoComment>> =
        repository.observeComments(videoId)
            .catch { unwrapFirestoreError(it) }

    fun observeCommentsState(videoId: String): Flow<UiState<List<VideoComment>>> =
        repository.observeComments(videoId)
            .map<List<VideoComment>, UiState<List<VideoComment>>> { UiState.Success(it) }
            .catch { error ->
                val root = unwrapFirestoreError(error)
                Log.w(TAG, "Error observing comments for $videoId", root)
                emit(UiState.Error(root.message ?: "Failed to load comments"))
            }

    fun observeMessages(conversationId: String): Flow<List<DirectMessage>> =
        repository.observeMessages(conversationId)
            .catch { unwrapFirestoreError(it) }

    fun conversationIdWith(otherUserId: String): String =
        repository.conversationIdFor(currentUserId, otherUserId)

    fun clearMessage() {
        _snackbarMessage.value = null
    }

    fun showMessage(msg: String) {
        _snackbarMessage.value = msg
    }

    fun setDarkMode(enabled: Boolean) {
        viewModelScope.launch {
            themePrefs.setDarkMode(enabled)
        }
    }

    fun setThemeWallpaper(uri: String, mediaType: String) {
        viewModelScope.launch {
            themePrefs.setThemeWallpaper(uri, mediaType)
            _snackbarMessage.value = "Theme wallpaper updated"
        }
    }

    fun setThemeWallpaperDim(dimAlpha: Float) {
        viewModelScope.launch {
            themePrefs.setThemeWallpaperDim(dimAlpha)
        }
    }

    fun clearThemeWallpaper() {
        viewModelScope.launch {
            themePrefs.clearThemeWallpaper()
            _snackbarMessage.value = "Theme wallpaper reset"
        }
    }

    fun setAppLanguage(language: String) {
        viewModelScope.launch {
            themePrefs.setLanguage(language)
            _snackbarMessage.value = "Language set to $language"
        }
    }

    fun setAppRegion(region: String) {
        viewModelScope.launch {
            themePrefs.setRegion(region)
            _snackbarMessage.value = "Region set to $region"
        }
    }

    fun updatePushNotificationPreferences(likes: Boolean, comments: Boolean, follows: Boolean, messages: Boolean) {
        viewModelScope.launch {
            themePrefs.setPushNotificationPreferences(likes, comments, follows, messages)
            _snackbarMessage.value = "Notification preferences saved"
        }
    }

    fun setAnimatedThumbnails(enabled: Boolean) {
        viewModelScope.launch {
            themePrefs.setAnimatedThumbnails(enabled)
        }
    }

    fun setHideLocationInfo(enabled: Boolean) {
        viewModelScope.launch {
            themePrefs.setHideLocationInfo(enabled)
        }
    }

    fun toggleBestFan(userId: String) {
        viewModelScope.launch {
            themePrefs.toggleBestFan(userId)
        }
    }

    fun loadTrendingGifs() {
        giphySearchJob?.cancel()
        giphySearchJob = viewModelScope.launch {
            _giphyState.value = GiphySearchState.Loading
            _giphyState.value = giphyRepository.fetchTrending()
        }
    }

    fun searchGifs(query: String) {
        giphySearchJob?.cancel()
        giphySearchJob = viewModelScope.launch {
            delay(300L)
            _giphyState.value = GiphySearchState.Loading
            _giphyState.value = if (query.isBlank()) {
                giphyRepository.fetchTrending()
            } else {
                giphyRepository.search(query)
            }
        }
    }

    fun submitGifSearch(query: String) {
        giphySearchJob?.cancel()
        giphySearchJob = viewModelScope.launch {
            _giphyState.value = GiphySearchState.Loading
            _giphyState.value = if (query.isBlank()) {
                giphyRepository.fetchTrending()
            } else {
                giphyRepository.search(query)
            }
        }
    }

    fun createAccountProfile(
        username: String,
        displayName: String,
        bio: String,
        avatarUrl: String,
        email: String,
        onComplete: (Boolean) -> Unit = {}
    ) {
        viewModelScope.launch {
            val res = repository.createAccountProfile(username, displayName, bio, avatarUrl, email)
            res.onFailure { _snackbarMessage.value = it.localizedMessage ?: "Failed to create profile" }
            onComplete(res.isSuccess)
        }
    }

    fun updateProfile(
        username: String,
        displayName: String,
        bio: String,
        avatarUrl: String,
        bannerUrl: String = "",
        bannerMediaType: String = "",
        websiteUrl: String = "",
        youtubeHandle: String = "",
        facebookHandle: String = "",
        instagramHandle: String = "",
        twitterHandle: String = "",
        onComplete: (Boolean) -> Unit = {}
    ) {
        viewModelScope.launch {
            val res = repository.updateProfile(
                username = username,
                displayName = displayName,
                bio = bio,
                avatarUrl = avatarUrl,
                bannerUrl = bannerUrl,
                bannerMediaType = bannerMediaType,
                websiteUrl = websiteUrl,
                youtubeHandle = youtubeHandle,
                facebookHandle = facebookHandle,
                instagramHandle = instagramHandle,
                twitterHandle = twitterHandle
            )
            res.onSuccess { _snackbarMessage.value = "Profile updated" }
                .onFailure { _snackbarMessage.value = it.localizedMessage ?: "Failed to update profile" }
            onComplete(res.isSuccess)
        }
    }

    fun updateProfileAvatar(
        avatarUrl: String,
        onComplete: (Boolean) -> Unit = {}
    ) {
        val current = (currentUserProfile.value as? UiState.Success)?.data ?: run {
            _snackbarMessage.value = "Profile not loaded yet"
            onComplete(false)
            return
        }
        viewModelScope.launch {
            val res = repository.updateProfile(
                username = current.username,
                displayName = current.displayName,
                bio = current.bio,
                avatarUrl = avatarUrl,
                bannerUrl = current.bannerUrl,
                bannerMediaType = current.bannerMediaType,
                websiteUrl = current.websiteUrl,
                youtubeHandle = current.youtubeHandle,
                facebookHandle = current.facebookHandle,
                instagramHandle = current.instagramHandle,
                twitterHandle = current.twitterHandle
            )
            res.onSuccess { _snackbarMessage.value = "Profile picture updated!" }
                .onFailure { _snackbarMessage.value = it.localizedMessage ?: "Could not save profile picture" }
            onComplete(res.isSuccess)
        }
    }

    fun updatePrivacySettings(
        privateAccount: Boolean,
        allowMessages: Boolean,
        allowComments: Boolean
    ) {
        viewModelScope.launch {
            val res = repository.updatePrivacySettings(privateAccount, allowMessages, allowComments)
            res.onFailure { _snackbarMessage.value = it.localizedMessage ?: "Failed to update privacy" }
        }
    }

    fun toggleFollow(targetProfile: UserProfile) {
        val current = (currentUserProfile.value as? UiState.Success)?.data ?: return
        val isFollowing = targetProfile.userId in followingIds.value
        viewModelScope.launch {
            val res = repository.toggleFollow(current, targetProfile, isFollowing)
            res.onFailure { _snackbarMessage.value = it.localizedMessage ?: "Could not update follow" }
        }
    }

    fun toggleFollowById(creatorId: String, creatorUsername: String, creatorDisplayName: String, creatorAvatarUrl: String) {
        val target = creators.value.firstOrNull { it.userId == creatorId } ?: UserProfile(
            userId = creatorId,
            username = creatorUsername,
            displayName = creatorDisplayName,
            avatarUrl = creatorAvatarUrl
        )
        toggleFollow(target)
    }

    fun toggleLike(video: ShortVideo) {
        val current = (currentUserProfile.value as? UiState.Success)?.data ?: return
        val isLiked = video.id in likedVideoIds.value
        viewModelScope.launch {
            val res = repository.toggleLike(current, video, isLiked)
            res.onFailure { _snackbarMessage.value = it.localizedMessage ?: "Could not update like" }
        }
    }

    fun recordVideoView(videoId: String) {
        viewModelScope.launch {
            repository.incrementVideoView(videoId)
        }
    }

    fun recordVideoShare(videoId: String) {
        viewModelScope.launch {
            repository.incrementVideoShare(videoId)
        }
    }

    fun toggleRepost(video: ShortVideo) {
        val isReposted = video.id in repostedVideoIds.value
        viewModelScope.launch {
            val res = repository.toggleRepost(video, isReposted)
            res.onSuccess {
                _snackbarMessage.value = if (isReposted) "Removed from Reposts" else "Reposted to your profile!"
            }.onFailure {
                _snackbarMessage.value = it.localizedMessage ?: "Could not update repost"
            }
        }
    }

    fun addComment(
        video: ShortVideo,
        text: String,
        mediaUrl: String = "",
        mediaType: String = "",
        parentCommentId: String = "",
        onComplete: (Boolean) -> Unit = {}
    ) {
        val current = (currentUserProfile.value as? UiState.Success)?.data ?: run {
            _snackbarMessage.value = "Please finish loading your profile before commenting"
            onComplete(false)
            return
        }
        viewModelScope.launch {
            val res = repository.addComment(current, video, text, mediaUrl, mediaType, parentCommentId)
            res.onFailure { _snackbarMessage.value = it.localizedMessage ?: "Failed to post comment" }
            onComplete(res.isSuccess)
        }
    }

    fun deleteComment(
        videoId: String,
        commentId: String,
        onComplete: (Boolean) -> Unit = {}
    ) {
        viewModelScope.launch {
            val res = repository.deleteComment(videoId, commentId)
            res.onSuccess { _snackbarMessage.value = "Comment deleted" }
                .onFailure { _snackbarMessage.value = it.localizedMessage ?: "Failed to delete comment" }
            onComplete(res.isSuccess)
        }
    }

    fun toggleCommentLike(videoId: String, commentId: String) {
        val isCurrentlyLiked = commentId in likedCommentIds.value
        viewModelScope.launch {
            val res = repository.toggleCommentLike(videoId, commentId, isCurrentlyLiked)
            res.onFailure { _snackbarMessage.value = it.localizedMessage ?: "Could not update comment like" }
        }
    }

    fun resetVideoUploadState() {
        videoUploadJob?.cancel()
        videoUploadJob = null
        _videoUploadState.value = VideoUploadState.Idle
    }

    fun uploadRecordedVideoToFirebaseStorage(
        localVideoUri: String,
        durationMs: Long = 0L,
        onComplete: (Result<UploadedVideoResult>) -> Unit = {}
    ) {
        videoUploadJob?.cancel()
        _videoUploadState.value = VideoUploadState.Uploading(
            progress = 0f,
            bytesTransferred = 0L,
            totalBytes = 0L
        )
        videoUploadJob = viewModelScope.launch {
            val result = repository.uploadVerticalShortVideo(
                localVideoUri = localVideoUri,
                durationMs = durationMs,
                onProgress = { fraction, transferred, total ->
                    _videoUploadState.value = VideoUploadState.Uploading(
                        progress = fraction,
                        bytesTransferred = transferred,
                        totalBytes = total
                    )
                }
            )
            result.onSuccess { uploaded ->
                _videoUploadState.value = VideoUploadState.Uploaded(
                    downloadUrl = uploaded.downloadUrl,
                    storagePath = uploaded.storagePath
                )
                _snackbarMessage.value = "Vertical clip saved to Firebase Storage!"
            }.onFailure { err ->
                val msg = err.localizedMessage ?: "Upload to Firebase Storage failed"
                _videoUploadState.value = VideoUploadState.Failed(
                    message = msg,
                    localFileUri = localVideoUri
                )
                _snackbarMessage.value = msg
            }
            onComplete(result)
        }
    }

    suspend fun uploadClipForPublish(
        localVideoUri: String,
        durationMs: Long = 0L
    ): Result<UploadedVideoResult> {
        _videoUploadState.value = VideoUploadState.Uploading(0f, 0L, 0L)
        val result = repository.uploadVerticalShortVideo(
            localVideoUri = localVideoUri,
            durationMs = durationMs,
            onProgress = { fraction, transferred, total ->
                _videoUploadState.value = VideoUploadState.Uploading(fraction, transferred, total)
            }
        )
        result.onSuccess { uploaded ->
            _videoUploadState.value = VideoUploadState.Uploaded(
                downloadUrl = uploaded.downloadUrl,
                storagePath = uploaded.storagePath
            )
        }.onFailure { err ->
            _videoUploadState.value = VideoUploadState.Failed(
                message = err.localizedMessage ?: "Firebase Storage upload failed",
                localFileUri = localVideoUri
            )
        }
        return result
    }

    fun publishVideo(
        videoUrl: String,
        thumbnailUrl: String = "",
        title: String = "",
        caption: String,
        hashtags: List<String>,
        musicTitle: String,
        musicArtist: String,
        musicUrl: String = "",
        filterName: String,
        overlayText: String,
        overlayColorHex: String,
        trimStartMs: Long,
        trimEndMs: Long,
        durationMs: Long,
        visibility: String,
        onComplete: (Boolean) -> Unit
    ) {
        val current = (currentUserProfile.value as? UiState.Success)?.data ?: run {
            onComplete(false)
            return
        }
        viewModelScope.launch {
            val res = repository.publishVideo(
                creator = current,
                videoUrl = videoUrl,
                thumbnailUrl = thumbnailUrl,
                title = title,
                caption = caption,
                hashtags = hashtags,
                musicTitle = musicTitle,
                musicArtist = musicArtist,
                musicUrl = musicUrl,
                filterName = filterName,
                overlayText = overlayText,
                overlayColorHex = overlayColorHex,
                trimStartMs = trimStartMs,
                trimEndMs = trimEndMs,
                durationMs = durationMs,
                visibility = visibility
            )
            res.onSuccess { _snackbarMessage.value = "Short published to UpReel!" }
                .onFailure { _snackbarMessage.value = it.localizedMessage ?: "Failed to publish Short" }
            onComplete(res.isSuccess)
        }
    }

    fun deleteVideo(videoId: String) {
        viewModelScope.launch {
            val res = repository.deleteVideo(videoId)
            res.onSuccess { _snackbarMessage.value = "Short deleted" }
                .onFailure { _snackbarMessage.value = it.localizedMessage ?: "Failed to delete Short" }
        }
    }

    fun markNotificationRead(notificationId: String) {
        viewModelScope.launch {
            repository.markNotificationRead(currentUserId, notificationId)
        }
    }

    fun markAllNotificationsRead() {
        val list = (notifications.value as? UiState.Success)?.data ?: return
        val unreadIds = list.filter { !it.read }.map { it.id }
        if (unreadIds.isEmpty()) return
        viewModelScope.launch {
            repository.markAllNotificationsRead(currentUserId, unreadIds)
        }
    }

    fun sendDirectMessage(
        recipient: UserProfile,
        text: String,
        sharedVideoId: String = "",
        onComplete: (Boolean) -> Unit = {}
    ) {
        val current = (currentUserProfile.value as? UiState.Success)?.data ?: return
        viewModelScope.launch {
            val res = repository.sendDirectMessage(current, recipient, text, sharedVideoId)
            res.onFailure { _snackbarMessage.value = it.localizedMessage ?: "Failed to send message" }
            onComplete(res.isSuccess)
        }
    }

    fun blockUser(targetUserId: String) {
        viewModelScope.launch {
            val res = repository.blockUser(targetUserId)
            res.onSuccess { _snackbarMessage.value = "User blocked" }
                .onFailure { _snackbarMessage.value = it.localizedMessage ?: "Could not block user" }
        }
    }

    fun unblockUser(targetUserId: String) {
        viewModelScope.launch {
            val res = repository.unblockUser(targetUserId)
            res.onSuccess { _snackbarMessage.value = "User unblocked" }
                .onFailure { _snackbarMessage.value = it.localizedMessage ?: "Could not unblock user" }
        }
    }

    fun reportContent(targetUserId: String, targetVideoId: String, reason: String, details: String) {
        viewModelScope.launch {
            val res = repository.reportUserOrVideo(targetUserId, targetVideoId, reason, details)
            res.onSuccess { _snackbarMessage.value = "Report submitted. Thank you for keeping UpReel safe." }
                .onFailure { _snackbarMessage.value = it.localizedMessage ?: "Could not submit report" }
        }
    }

    suspend fun fetchUserProfile(userId: String): UserProfile? =
        repository.getUserProfile(userId).getOrNull()

    private companion object {
        const val TAG = "UpReelVM"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
