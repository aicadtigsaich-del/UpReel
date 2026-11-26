package com.example.data.firebase

import android.content.Context
import android.net.Uri
import com.example.R
import com.example.data.media.buildShortStoragePath
import com.example.data.media.normalizePlayableUriString
import com.example.data.model.Conversation
import com.example.data.model.DirectMessage
import com.example.data.model.FollowEdge
import com.example.data.model.LikedCommentRef
import com.example.data.model.LikedVideoRef
import com.example.data.model.RepostedVideoRef
import com.example.data.model.ShortVideo
import com.example.data.model.UploadedVideoResult
import com.example.data.model.UserNotification
import com.example.data.model.UserPrivateAccount
import com.example.data.model.UserProfile
import com.example.data.model.VideoComment
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import com.google.firebase.storage.FirebaseStorage
import com.google.firebase.storage.StorageException
import com.google.firebase.storage.UploadTask
import com.google.firebase.storage.storage
import com.google.firebase.storage.storageMetadata
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.io.File

class UpReelRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
    private val storage: FirebaseStorage = Firebase.storage
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun sanitizeSyncedImageUri(raw: String, maxChars: Int = MAX_SYNCED_IMAGE_CHARS): String {
        val trimmed = raw.trim()
        if (trimmed.isBlank()) return ""
        return if (trimmed.startsWith("data:", ignoreCase = true)) {
            if (trimmed.length <= maxChars) trimmed else ""
        } else {
            trimmed.take(500)
        }
    }

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    private fun <T> Flow<T>.handleStreamErrors(uid: String, path: String): Flow<T> = catch { error ->
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, OperationType.LIST, path)
        }
        throw error
    }

    // --- User Profile & Private Account ---

    fun observeCurrentUserProfile(uid: String): Flow<UserProfile?> = flow {
        val activeUid = requireUserId()
        check(activeUid == uid)
        val path = "users/$uid"
        emitAll(
            db.collection("users").document(uid)
                .snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else null
                }
                .handleStreamErrors(uid, path)
        )
    }

    fun observeDiscoverableCreators(): Flow<List<UserProfile>> = flow {
        val uid = requireUserId()
        val path = "users"
        emitAll(
            db.collection("users")
                .whereEqualTo("discoverable", true)
                .snapshots()
                .map { snap ->
                    snap.toObjects(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.followersCount }
                }
                .handleStreamErrors(uid, path)
        )
    }

    fun observePrivateAccount(uid: String): Flow<UserPrivateAccount?> = flow {
        val activeUid = requireUserId()
        check(activeUid == uid)
        val path = "users/$uid/private/account"
        emitAll(
            db.collection("users").document(uid).collection("private").document("account")
                .snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(UserPrivateAccount::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else null
                }
                .handleStreamErrors(uid, path)
        )
    }

    suspend fun getUserProfile(targetUserId: String): Result<UserProfile?> {
        val path = "users/$targetUserId"
        return try {
            requireUserId()
            require(targetUserId.isNotBlank())
            val snap = db.collection("users").document(targetUserId).get().await()
            val profile = if (snap.exists()) {
                snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            } else null
            Result.success(profile)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, path)
            Result.failure(e)
        }
    }

    suspend fun createAccountProfile(
        username: String,
        displayName: String,
        bio: String,
        avatarUrl: String,
        email: String
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "users/$uid"
        return try {
            val cleanUsername = username.trim().lowercase().replace(Regex("[^a-z0-9_.]"), "").take(30)
            require(cleanUsername.length >= 3) { "Username must be at least 3 characters." }
            val cleanDisplay = displayName.trim().ifBlank { cleanUsername }.take(50)
            val cleanBio = bio.trim().take(200)
            val cleanAvatar = sanitizeSyncedImageUri(avatarUrl)

            val profileMap = mapOf(
                "userId" to uid,
                "username" to cleanUsername,
                "displayName" to cleanDisplay,
                "bio" to cleanBio,
                "avatarUrl" to cleanAvatar,
                "bannerUrl" to "",
                "bannerMediaType" to "",
                "websiteUrl" to "",
                "youtubeHandle" to "",
                "facebookHandle" to "",
                "instagramHandle" to "",
                "twitterHandle" to "",
                "followersCount" to 0L,
                "followingCount" to 0L,
                "likesReceivedCount" to 0L,
                "privateAccount" to false,
                "allowMessages" to true,
                "allowComments" to true,
                "discoverable" to true,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            val privateMap = mapOf(
                "userId" to uid,
                "email" to email.take(200),
                "blockedUserIds" to emptyList<String>(),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            val batch = db.batch()
            batch.set(db.collection("users").document(uid), profileMap)
            batch.set(
                db.collection("users").document(uid).collection("private").document("account"),
                privateMap
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateProfile(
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
        twitterHandle: String = ""
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "users/$uid"
        return try {
            val cleanUsername = username.trim().lowercase().replace(Regex("[^a-z0-9_.]"), "").take(30)
            require(cleanUsername.length >= 3) { "Username must be at least 3 characters." }
            val cleanDisplay = displayName.trim().ifBlank { cleanUsername }.take(50)
            val cleanAvatar = sanitizeSyncedImageUri(avatarUrl)
            val cleanBannerUrl = bannerUrl.trim().take(500)
            val cleanBannerType = when {
                cleanBannerUrl.isBlank() -> ""
                bannerMediaType == "video" -> "video"
                else -> "image"
            }
            db.collection("users").document(uid).update(
                mapOf(
                    "username" to cleanUsername,
                    "displayName" to cleanDisplay,
                    "bio" to bio.trim().take(200),
                    "avatarUrl" to cleanAvatar,
                    "bannerUrl" to cleanBannerUrl,
                    "bannerMediaType" to cleanBannerType,
                    "websiteUrl" to websiteUrl.trim().take(200),
                    "youtubeHandle" to youtubeHandle.trim().take(120),
                    "facebookHandle" to facebookHandle.trim().take(120),
                    "instagramHandle" to instagramHandle.trim().take(120),
                    "twitterHandle" to twitterHandle.trim().take(120),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            // Best-effort sync of creator metadata across user's published videos
            runCatching {
                val ownVideos = db.collection("videos")
                    .whereEqualTo("creatorId", uid)
                    .get()
                    .await()
                if (!ownVideos.isEmpty) {
                    val syncBatch = db.batch()
                    ownVideos.documents.take(400).forEach { doc ->
                        syncBatch.update(
                            doc.reference,
                            mapOf(
                                "creatorAvatarUrl" to cleanAvatar,
                                "creatorUsername" to cleanUsername,
                                "creatorDisplayName" to cleanDisplay,
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                    }
                    syncBatch.commit().await()
                }
            }

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updatePrivacySettings(
        privateAccount: Boolean,
        allowMessages: Boolean,
        allowComments: Boolean
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "users/$uid"
        return try {
            db.collection("users").document(uid).update(
                mapOf(
                    "privateAccount" to privateAccount,
                    "allowMessages" to allowMessages,
                    "allowComments" to allowComments,
                    "discoverable" to !privateAccount,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- Social Graph (Follow / Unfollow) ---

    fun observeFollowingIds(uid: String): Flow<Set<String>> = flow {
        val activeUid = requireUserId()
        check(activeUid == uid)
        val path = "users/$uid/following"
        emitAll(
            db.collection("users").document(uid).collection("following")
                .snapshots()
                .map { snap -> snap.documents.map { it.id }.toSet() }
                .handleStreamErrors(uid, path)
        )
    }

    fun observeFollowingList(uid: String): Flow<List<FollowEdge>> = flow {
        val activeUid = requireUserId()
        check(activeUid == uid)
        val path = "users/$uid/following"
        emitAll(
            db.collection("users").document(uid).collection("following")
                .snapshots()
                .map { snap -> snap.toObjects(FollowEdge::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .handleStreamErrors(uid, path)
        )
    }

    fun observeFollowersList(uid: String): Flow<List<FollowEdge>> = flow {
        val activeUid = requireUserId()
        check(activeUid == uid)
        val path = "users/$uid/followers"
        emitAll(
            db.collection("users").document(uid).collection("followers")
                .snapshots()
                .map { snap -> snap.toObjects(FollowEdge::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .handleStreamErrors(uid, path)
        )
    }

    suspend fun toggleFollow(
        currentProfile: UserProfile,
        targetProfile: UserProfile,
        currentlyFollowing: Boolean
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        if (targetProfile.userId == uid) return Result.success(Unit)
        val path = "users/$uid/following/${targetProfile.userId}"
        return try {
            val followingRef = db.collection("users").document(uid)
                .collection("following").document(targetProfile.userId)
            val followerRef = db.collection("users").document(targetProfile.userId)
                .collection("followers").document(uid)
            val currentUserRef = db.collection("users").document(uid)
            val targetUserRef = db.collection("users").document(targetProfile.userId)

            val batch = db.batch()
            if (currentlyFollowing) {
                batch.delete(followingRef)
                batch.delete(followerRef)
                batch.update(
                    currentUserRef,
                    mapOf("followingCount" to FieldValue.increment(-1L), "updatedAt" to FieldValue.serverTimestamp())
                )
                batch.update(
                    targetUserRef,
                    mapOf("followersCount" to FieldValue.increment(-1L), "updatedAt" to FieldValue.serverTimestamp())
                )
            } else {
                batch.set(
                    followingRef,
                    mapOf(
                        "userId" to uid,
                        "targetUserId" to targetProfile.userId,
                        "username" to targetProfile.username.take(30),
                        "displayName" to targetProfile.displayName.take(50),
                        "avatarUrl" to sanitizeSyncedImageUri(targetProfile.avatarUrl),
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
                batch.set(
                    followerRef,
                    mapOf(
                        "userId" to uid,
                        "targetUserId" to targetProfile.userId,
                        "username" to currentProfile.username.take(30),
                        "displayName" to currentProfile.displayName.take(50),
                        "avatarUrl" to sanitizeSyncedImageUri(currentProfile.avatarUrl),
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
                batch.update(
                    currentUserRef,
                    mapOf("followingCount" to FieldValue.increment(1L), "updatedAt" to FieldValue.serverTimestamp())
                )
                batch.update(
                    targetUserRef,
                    mapOf("followersCount" to FieldValue.increment(1L), "updatedAt" to FieldValue.serverTimestamp())
                )
                val notifRef = db.collection("users").document(targetProfile.userId)
                    .collection("notifications").document()
                batch.set(
                    notifRef,
                    mapOf(
                        "recipientId" to targetProfile.userId,
                        "actorId" to uid,
                        "actorUsername" to currentProfile.username.take(30),
                        "actorAvatarUrl" to sanitizeSyncedImageUri(currentProfile.avatarUrl),
                        "type" to "follow",
                        "videoId" to "",
                        "messagePreview" to "started following you",
                        "read" to false,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // --- Short Videos Feed ---

    fun observePublicVideos(): Flow<List<ShortVideo>> = flow {
        val uid = requireUserId()
        val path = "videos"
        emitAll(
            db.collection("videos")
                .whereEqualTo("visibility", "public")
                .snapshots()
                .map { snap ->
                    snap.toObjects(ShortVideo::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .handleStreamErrors(uid, path)
        )
    }

    fun observeCreatorVideos(creatorId: String, includePrivate: Boolean): Flow<List<ShortVideo>> = flow {
        val uid = requireUserId()
        val path = "videos"
        val query = if (includePrivate && creatorId == uid) {
            db.collection("videos").whereEqualTo("creatorId", creatorId)
        } else {
            db.collection("videos")
                .whereEqualTo("creatorId", creatorId)
                .whereEqualTo("visibility", "public")
        }
        emitAll(
            query.snapshots()
                .map { snap ->
                    snap.toObjects(ShortVideo::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .handleStreamErrors(uid, path)
        )
    }

    fun observeLikedVideoIds(uid: String): Flow<List<String>> = flow {
        val activeUid = requireUserId()
        check(activeUid == uid)
        val path = "users/$uid/liked_videos"
        emitAll(
            db.collection("users").document(uid).collection("liked_videos")
                .snapshots()
                .map { snap ->
                    snap.toObjects(LikedVideoRef::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                        .map { it.videoId }
                }
                .handleStreamErrors(uid, path)
        )
    }

    fun observeRepostedVideoIds(uid: String): Flow<List<String>> = flow {
        val activeUid = requireUserId()
        check(activeUid == uid)
        val path = "users/$uid/reposts"
        emitAll(
            db.collection("users").document(uid).collection("reposts")
                .snapshots()
                .map { snap ->
                    snap.toObjects(RepostedVideoRef::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                        .map { it.videoId }
                }
                .handleStreamErrors(uid, path)
        )
    }

    suspend fun uploadVerticalShortVideo(
        localVideoUri: String,
        durationMs: Long = 0L,
        onProgress: (Float, Long, Long) -> Unit = { _, _, _ -> }
    ): Result<UploadedVideoResult> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Sign in with Google before saving videos to Firebase Storage."))
        val normalizedUri = normalizePlayableUriString(localVideoUri)
        if (normalizedUri.isBlank()) {
            return Result.failure(IllegalArgumentException("No recorded video file found."))
        }
        val parsedUri = Uri.parse(normalizedUri)
        if (parsedUri.scheme.equals("file", ignoreCase = true)) {
            val file = parsedUri.path?.let(::File)
            if (file == null || !file.exists() || file.length() <= 0L) {
                return Result.failure(IllegalStateException("Recorded video file is missing or empty."))
            }
        }

        val storagePath = buildShortStoragePath(uid)
        val videoRef = storage.reference.child(storagePath)
        val metadata = storageMetadata {
            contentType = "video/mp4"
            setCustomMetadata("orientation", "vertical")
            setCustomMetadata("aspectRatio", "9:16")
            setCustomMetadata("durationMs", durationMs.coerceAtLeast(0L).toString())
            setCustomMetadata("uploaderUid", uid)
        }

        var uploadTask: UploadTask? = null
        return try {
            uploadTask = videoRef.putFile(parsedUri, metadata)
            uploadTask.addOnProgressListener { snapshot ->
                val total = snapshot.totalByteCount
                val transferred = snapshot.bytesTransferred
                val fraction = if (total > 0L) {
                    (transferred.toFloat() / total.toFloat()).coerceIn(0f, 1f)
                } else {
                    0f
                }
                onProgress(fraction, transferred, total)
            }
            uploadTask.await()
            val downloadUrl = videoRef.downloadUrl.await().toString()
            Result.success(
                UploadedVideoResult(
                    downloadUrl = downloadUrl,
                    storagePath = storagePath
                )
            )
        } catch (e: CancellationException) {
            runCatching { uploadTask?.cancel() }
            throw e
        } catch (e: Exception) {
            val storageErr = generateSequence<Throwable>(e) { it.cause }
                .filterIsInstance<StorageException>()
                .firstOrNull()
            if (storageErr != null) {
                val friendly = when (storageErr.errorCode) {
                    StorageException.ERROR_BUCKET_NOT_FOUND,
                    StorageException.ERROR_PROJECT_NOT_FOUND ->
                        "Firebase Storage bucket is not provisioned yet. Enable Storage in Firebase Console for this project."
                    StorageException.ERROR_NOT_AUTHORIZED,
                    StorageException.ERROR_NOT_AUTHENTICATED ->
                        "Firebase Storage rules rejected this upload. Check authenticated write rules in Firebase Console."
                    else -> storageErr.localizedMessage ?: "Firebase Storage upload failed (code ${storageErr.errorCode})."
                }
                Result.failure(IllegalStateException(friendly, storageErr))
            } else {
                Result.failure(e)
            }
        }
    }

    suspend fun publishVideo(
        creator: UserProfile,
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
        visibility: String
    ): Result<String> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val docRef = db.collection("videos").document()
        return try {
            require(videoUrl.isNotBlank()) { "Video source is required." }
            val cleanTags = hashtags
                .map { it.trim().removePrefix("#").lowercase() }
                .filter { it.isNotBlank() }
                .distinct()
                .take(15)
            val payload = mapOf(
                "creatorId" to uid,
                "creatorUsername" to creator.username.take(30),
                "creatorDisplayName" to creator.displayName.take(50),
                "creatorAvatarUrl" to sanitizeSyncedImageUri(creator.avatarUrl),
                "videoUrl" to videoUrl.take(1000),
                "thumbnailUrl" to sanitizeSyncedImageUri(thumbnailUrl, MAX_SYNCED_IMAGE_CHARS).let {
                    if (it.isBlank() && thumbnailUrl.isNotBlank() && !thumbnailUrl.startsWith("data:", ignoreCase = true)) {
                        thumbnailUrl.trim().take(1000)
                    } else it
                },
                "title" to title.trim().take(100),
                "caption" to caption.trim().take(300),
                "hashtags" to cleanTags,
                "musicTitle" to musicTitle.trim().take(100),
                "musicArtist" to musicArtist.trim().take(80),
                "musicUrl" to musicUrl.trim().take(1000),
                "filterName" to filterName.take(40),
                "overlayText" to overlayText.trim().take(120),
                "overlayColorHex" to overlayColorHex.take(16),
                "trimStartMs" to trimStartMs.coerceAtLeast(0L),
                "trimEndMs" to trimEndMs.coerceAtLeast(0L),
                "durationMs" to durationMs.coerceAtLeast(0L),
                "likesCount" to 0L,
                "commentsCount" to 0L,
                "viewsCount" to 0L,
                "sharesCount" to 0L,
                "visibility" to if (visibility == "private") "private" else "public",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun deleteVideo(videoId: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "videos/$videoId"
        return try {
            require(videoId.isNotBlank())
            db.collection("videos").document(videoId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleLike(
        currentProfile: UserProfile,
        video: ShortVideo,
        currentlyLiked: Boolean
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "videos/${video.id}"
        return try {
            val likedRef = db.collection("users").document(uid)
                .collection("liked_videos").document(video.id)
            val videoRef = db.collection("videos").document(video.id)
            val creatorRef = db.collection("users").document(video.creatorId)

            val batch = db.batch()
            val delta = if (currentlyLiked) -1L else 1L
            if (currentlyLiked) {
                batch.delete(likedRef)
            } else {
                batch.set(
                    likedRef,
                    mapOf(
                        "userId" to uid,
                        "videoId" to video.id,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.update(
                videoRef,
                mapOf("likesCount" to FieldValue.increment(delta), "updatedAt" to FieldValue.serverTimestamp())
            )
            batch.update(
                creatorRef,
                mapOf("likesReceivedCount" to FieldValue.increment(delta), "updatedAt" to FieldValue.serverTimestamp())
            )
            if (!currentlyLiked && video.creatorId != uid) {
                val notifRef = db.collection("users").document(video.creatorId)
                    .collection("notifications").document()
                batch.set(
                    notifRef,
                    mapOf(
                        "recipientId" to video.creatorId,
                        "actorId" to uid,
                        "actorUsername" to currentProfile.username.take(30),
                        "actorAvatarUrl" to sanitizeSyncedImageUri(currentProfile.avatarUrl),
                        "type" to "like",
                        "videoId" to video.id,
                        "messagePreview" to "liked your Short",
                        "read" to false,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun incrementVideoView(videoId: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "videos/$videoId"
        return try {
            db.collection("videos").document(videoId).update(
                mapOf("viewsCount" to FieldValue.increment(1L), "updatedAt" to FieldValue.serverTimestamp())
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun incrementVideoShare(videoId: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "videos/$videoId"
        return try {
            db.collection("videos").document(videoId).update(
                mapOf("sharesCount" to FieldValue.increment(1L), "updatedAt" to FieldValue.serverTimestamp())
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleRepost(video: ShortVideo, currentlyReposted: Boolean): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "users/$uid/reposts/${video.id}"
        return try {
            val repostRef = db.collection("users").document(uid).collection("reposts").document(video.id)
            val videoRef = db.collection("videos").document(video.id)
            val batch = db.batch()
            val delta = if (currentlyReposted) -1L else 1L
            if (currentlyReposted) {
                batch.delete(repostRef)
            } else {
                batch.set(
                    repostRef,
                    mapOf(
                        "userId" to uid,
                        "videoId" to video.id,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.update(
                videoRef,
                mapOf("sharesCount" to FieldValue.increment(delta), "updatedAt" to FieldValue.serverTimestamp())
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- Comments & Replies ---

    fun observeComments(videoId: String): Flow<List<VideoComment>> = flow {
        val uid = requireUserId()
        val path = "videos/$videoId/comments"
        emitAll(
            db.collection("videos").document(videoId).collection("comments")
                .whereEqualTo("visibility", "public")
                .snapshots()
                .map { snap ->
                    snap.toObjects(VideoComment::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.createdAt ?: Timestamp(0, 0) }
                }
                .handleStreamErrors(uid, path)
        )
    }

    fun observeLikedCommentIds(uid: String): Flow<Set<String>> = flow {
        val activeUid = requireUserId()
        check(activeUid == uid)
        val path = "users/$uid/liked_comments"
        emitAll(
            db.collection("users").document(uid).collection("liked_comments")
                .snapshots()
                .map { snap ->
                    snap.toObjects(LikedCommentRef::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .map { it.commentId.ifBlank { it.id } }
                        .toSet()
                }
                .handleStreamErrors(uid, path)
        )
    }

    suspend fun addComment(
        currentProfile: UserProfile,
        video: ShortVideo,
        text: String,
        mediaUrl: String = "",
        mediaType: String = "",
        parentCommentId: String = ""
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val commentRef = db.collection("videos").document(video.id).collection("comments").document()
        return try {
            val cleanText = text.trim().take(300)
            val cleanMediaUrl = mediaUrl.trim().take(1000)
            val cleanMediaType = if (cleanMediaUrl.isBlank()) "" else when (mediaType) {
                "image", "gif", "video" -> mediaType
                else -> "image"
            }
            require(cleanText.isNotBlank() || cleanMediaUrl.isNotBlank()) { "Comment cannot be empty." }
            val batch = db.batch()
            batch.set(
                commentRef,
                mapOf(
                    "videoId" to video.id,
                    "authorId" to uid,
                    "authorUsername" to currentProfile.username.take(30),
                    "authorAvatarUrl" to sanitizeSyncedImageUri(currentProfile.avatarUrl),
                    "text" to cleanText,
                    "mediaUrl" to cleanMediaUrl,
                    "mediaType" to cleanMediaType,
                    "parentCommentId" to parentCommentId,
                    "likesCount" to 0L,
                    "visibility" to "public",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                db.collection("videos").document(video.id),
                mapOf("commentsCount" to FieldValue.increment(1L), "updatedAt" to FieldValue.serverTimestamp())
            )
            if (video.creatorId != uid) {
                val preview = when {
                    cleanText.isNotBlank() -> cleanText
                    cleanMediaType == "gif" -> "Sent a GIF"
                    cleanMediaType == "video" -> "Sent a video comment"
                    cleanMediaType == "image" -> "Sent a photo comment"
                    else -> "Commented on your Short"
                }.take(200)
                val notifRef = db.collection("users").document(video.creatorId)
                    .collection("notifications").document()
                batch.set(
                    notifRef,
                    mapOf(
                        "recipientId" to video.creatorId,
                        "actorId" to uid,
                        "actorUsername" to currentProfile.username.take(30),
                        "actorAvatarUrl" to sanitizeSyncedImageUri(currentProfile.avatarUrl),
                        "type" to if (parentCommentId.isBlank()) "comment" else "reply",
                        "videoId" to video.id,
                        "messagePreview" to preview,
                        "read" to false,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, commentRef.path)
            Result.failure(e)
        }
    }

    suspend fun toggleCommentLike(videoId: String, commentId: String, currentlyLiked: Boolean): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val commentPath = "videos/$videoId/comments/$commentId"
        return try {
            val commentRef = db.document(commentPath)
            val likedRef = db.collection("users").document(uid)
                .collection("liked_comments").document(commentId)
            val delta = if (currentlyLiked) -1L else 1L
            val batch = db.batch()
            if (currentlyLiked) {
                batch.delete(likedRef)
            } else {
                batch.set(
                    likedRef,
                    mapOf(
                        "userId" to uid,
                        "commentId" to commentId,
                        "videoId" to videoId,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.update(
                commentRef,
                mapOf(
                    "likesCount" to FieldValue.increment(delta),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, commentPath)
            Result.failure(e)
        }
    }

    suspend fun deleteComment(videoId: String, commentId: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val commentPath = "videos/$videoId/comments/$commentId"
        return try {
            val videoRef = db.collection("videos").document(videoId)
            val commentRef = videoRef.collection("comments").document(commentId)
            db.runTransaction { transaction ->
                val commentSnap = transaction.get(commentRef)
                if (!commentSnap.exists()) return@runTransaction
                val authorId = commentSnap.getString("authorId").orEmpty()
                require(authorId == uid) { "You can only delete your own comments." }
                val videoSnap = transaction.get(videoRef)
                transaction.delete(commentRef)
                if (videoSnap.exists()) {
                    val currentCount = videoSnap.getLong("commentsCount") ?: 0L
                    if (currentCount > 0L) {
                        transaction.update(
                            videoRef,
                            mapOf(
                                "commentsCount" to currentCount - 1L,
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                    }
                }
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, commentPath)
            Result.failure(e)
        }
    }

    // --- Notifications ---

    fun observeNotifications(uid: String): Flow<List<UserNotification>> = flow {
        val activeUid = requireUserId()
        check(activeUid == uid)
        val path = "users/$uid/notifications"
        emitAll(
            db.collection("users").document(uid).collection("notifications")
                .snapshots()
                .map { snap ->
                    snap.toObjects(UserNotification::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .handleStreamErrors(uid, path)
        )
    }

    suspend fun markNotificationRead(uid: String, notificationId: String): Result<Unit> {
        val activeUid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        check(activeUid == uid)
        val path = "users/$uid/notifications/$notificationId"
        return try {
            db.document(path).update(mapOf("read" to true)).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun markAllNotificationsRead(uid: String, unreadIds: List<String>): Result<Unit> {
        val activeUid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        check(activeUid == uid)
        if (unreadIds.isEmpty()) return Result.success(Unit)
        val path = "users/$uid/notifications"
        return try {
            val batch = db.batch()
            unreadIds.take(400).forEach { id ->
                batch.update(db.collection("users").document(uid).collection("notifications").document(id), "read", true)
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- Direct Messages ---

    fun conversationIdFor(uidA: String, uidB: String): String =
        if (uidA <= uidB) "${uidA}_$uidB" else "${uidB}_$uidA"

    fun observeConversations(uid: String): Flow<List<Conversation>> = flow {
        val activeUid = requireUserId()
        check(activeUid == uid)
        val path = "conversations"
        emitAll(
            db.collection("conversations")
                .whereArrayContains("participantIds", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(Conversation::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.updatedAt ?: Timestamp(0, 0) }
                }
                .handleStreamErrors(uid, path)
        )
    }

    fun observeMessages(conversationId: String): Flow<List<DirectMessage>> = flow {
        val uid = requireUserId()
        val path = "conversations/$conversationId/messages"
        emitAll(
            db.collection("conversations").document(conversationId).collection("messages")
                .whereArrayContains("participantIds", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(DirectMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.createdAt ?: Timestamp(0, 0) }
                }
                .handleStreamErrors(uid, path)
        )
    }

    suspend fun sendDirectMessage(
        sender: UserProfile,
        recipient: UserProfile,
        text: String,
        sharedVideoId: String = ""
    ): Result<String> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val convId = conversationIdFor(uid, recipient.userId)
        val convRef = db.collection("conversations").document(convId)
        return try {
            val cleanText = text.trim().take(500)
            require(cleanText.isNotBlank()) { "Message cannot be empty." }
            val existingConv = convRef.get().await()
            val sortedIds = listOf(uid, recipient.userId).sorted()
            val firstUser = if (sortedIds[0] == uid) sender else recipient
            val secondUser = if (sortedIds[1] == uid) sender else recipient

            val batch = db.batch()
            if (!existingConv.exists()) {
                batch.set(
                    convRef,
                    mapOf(
                        "participantIds" to sortedIds,
                        "participantAId" to firstUser.userId,
                        "participantAName" to firstUser.displayName.take(50),
                        "participantAAvatar" to sanitizeSyncedImageUri(firstUser.avatarUrl),
                        "participantBId" to secondUser.userId,
                        "participantBName" to secondUser.displayName.take(50),
                        "participantBAvatar" to sanitizeSyncedImageUri(secondUser.avatarUrl),
                        "lastMessageText" to cleanText.take(300),
                        "lastSenderId" to uid,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            } else {
                batch.update(
                    convRef,
                    mapOf(
                        "lastMessageText" to cleanText.take(300),
                        "lastSenderId" to uid,
                        "participantAName" to firstUser.displayName.take(50),
                        "participantAAvatar" to sanitizeSyncedImageUri(firstUser.avatarUrl),
                        "participantBName" to secondUser.displayName.take(50),
                        "participantBAvatar" to sanitizeSyncedImageUri(secondUser.avatarUrl),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }

            val msgRef = convRef.collection("messages").document()
            batch.set(
                msgRef,
                mapOf(
                    "conversationId" to convId,
                    "senderId" to uid,
                    "participantIds" to sortedIds,
                    "text" to cleanText,
                    "sharedVideoId" to sharedVideoId.take(128),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )

            if (recipient.userId != uid) {
                val notifRef = db.collection("users").document(recipient.userId)
                    .collection("notifications").document()
                batch.set(
                    notifRef,
                    mapOf(
                        "recipientId" to recipient.userId,
                        "actorId" to uid,
                        "actorUsername" to sender.username.take(30),
                        "actorAvatarUrl" to sanitizeSyncedImageUri(sender.avatarUrl),
                        "type" to "message",
                        "videoId" to sharedVideoId.take(128),
                        "messagePreview" to cleanText.take(200),
                        "read" to false,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            Result.success(convId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, convRef.path)
            Result.failure(e)
        }
    }

    // --- Safety: Block & Report ---

    suspend fun blockUser(targetUserId: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "users/$uid/private/account"
        return try {
            db.document(path).update(
                mapOf(
                    "blockedUserIds" to FieldValue.arrayUnion(targetUserId),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun unblockUser(targetUserId: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "users/$uid/private/account"
        return try {
            db.document(path).update(
                mapOf(
                    "blockedUserIds" to FieldValue.arrayRemove(targetUserId),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun reportUserOrVideo(
        targetUserId: String,
        targetVideoId: String,
        reason: String,
        details: String
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val reportRef = db.collection("reports").document()
        return try {
            reportRef.set(
                mapOf(
                    "reporterId" to uid,
                    "targetUserId" to targetUserId.take(128),
                    "targetVideoId" to targetVideoId.take(128),
                    "reason" to reason.trim().take(200),
                    "details" to details.trim().take(500),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, reportRef.path)
            Result.failure(e)
        }
    }

    private companion object {
        const val MAX_SYNCED_IMAGE_CHARS = 75_000
    }
}
