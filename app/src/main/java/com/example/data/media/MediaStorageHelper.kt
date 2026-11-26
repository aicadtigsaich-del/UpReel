package com.example.data.media

import android.app.DownloadManager
import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.ImageDecoder
import android.graphics.Matrix
import android.media.ExifInterface
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.util.Base64
import android.util.Log
import android.webkit.MimeTypeMap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.InputStream
import java.nio.ByteBuffer

data class CopiedMediaAsset(
    val uri: String,
    val mediaType: String // "image", "video", or "audio"
)

fun normalizePlayableUriString(raw: String): String {
    val trimmed = raw.trim()
    if (trimmed.isBlank()) return ""
    return when {
        trimmed.startsWith("/") -> "file://$trimmed"
        else -> trimmed
    }
}

fun resolvePlayableMediaUri(raw: String): Uri {
    val normalized = normalizePlayableUriString(raw)
    if (normalized.isBlank()) return Uri.EMPTY
    return if (normalized.startsWith("file://")) {
        val path = Uri.parse(normalized).path
        if (!path.isNullOrBlank()) Uri.fromFile(File(path)) else Uri.parse(normalized)
    } else {
        Uri.parse(normalized)
    }
}

fun isLocalMediaUri(raw: String): Boolean {
    val trimmed = raw.trim()
    return trimmed.startsWith("file://", ignoreCase = true) ||
        trimmed.startsWith("content://", ignoreCase = true) ||
        trimmed.startsWith("/")
}

fun buildDownloadFileName(rawTitle: String, videoId: String = ""): String {
    val sanitized = rawTitle.trim()
        .replace(Regex("[^a-zA-Z0-9_\\- ]"), "")
        .replace(Regex("\\s+"), "_")
        .take(40)
        .ifBlank { videoId.take(12).ifBlank { "upreel_short" } }
    return "UpReel_${sanitized}_${System.currentTimeMillis() % 100000}.mp4"
}

fun decodeImageDataUriBytes(uriString: String): ByteArray? {
    val trimmed = uriString.trim()
    if (!trimmed.startsWith("data:image/", ignoreCase = true)) return null
    val commaIdx = trimmed.indexOf(',')
    if (commaIdx <= 0 || commaIdx >= trimmed.lastIndex) return null
    val meta = trimmed.substring(0, commaIdx).lowercase()
    if (!meta.contains(";base64")) return null
    val payload = trimmed.substring(commaIdx + 1)
    return runCatching {
        java.util.Base64.getDecoder().decode(payload)
    }.getOrElse {
        runCatching { Base64.decode(payload, Base64.DEFAULT) }.getOrNull()
    }
}

fun decodeBase64DataUriBitmap(uriString: String): Bitmap? {
    val bytes = decodeImageDataUriBytes(uriString) ?: return null
    if (bytes.isEmpty()) return null
    return runCatching {
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
    }.getOrNull()
}

suspend fun copyPickedMediaToInternal(
    context: Context,
    sourceUri: Uri,
    folderName: String,
    filePrefix: String,
    forcedType: String? = null
): CopiedMediaAsset? = withContext(Dispatchers.IO) {
    try {
        val mime = context.contentResolver.getType(sourceUri).orEmpty().lowercase()
        val mediaType = forcedType ?: when {
            mime.startsWith("video") -> "video"
            mime.startsWith("audio") -> "audio"
            else -> "image"
        }
        val ext = when {
            mediaType == "video" -> resolveVideoExtension(mime)
            mediaType == "audio" -> when {
                mime.contains("mpeg") || mime.contains("mp3") -> "mp3"
                mime.contains("wav") -> "wav"
                mime.contains("ogg") -> "ogg"
                else -> "m4a"
            }
            mime.contains("gif") -> "gif"
            mime.contains("png") -> "png"
            mime.contains("webp") -> "webp"
            else -> "jpg"
        }
        val dir = File(context.filesDir, folderName).apply { mkdirs() }
        val outFile = File(dir, "${filePrefix}_${System.currentTimeMillis()}.$ext")
        var copiedBytes = 0L
        context.contentResolver.openInputStream(sourceUri)?.use { input ->
            outFile.outputStream().use { output ->
                copiedBytes = input.copyTo(output)
            }
        } ?: return@withContext null
        if (copiedBytes <= 0L) {
            outFile.delete()
            return@withContext null
        }
        CopiedMediaAsset(
            uri = Uri.fromFile(outFile).toString(),
            mediaType = mediaType
        )
    } catch (e: Exception) {
        Log.e("MediaStorageHelper", "Failed copying media URI $sourceUri", e)
        null
    }
}

fun resolveVideoExtension(mime: String): String {
    val lower = mime.lowercase()
    return when {
        lower.contains("webm") -> "webm"
        lower.contains("3gpp2") -> "3g2"
        lower.contains("3gpp") -> "3gp"
        lower.contains("matroska") || lower.contains("mkv") -> "mkv"
        lower.contains("quicktime") || lower.contains("mov") -> "mov"
        lower.contains("mp4") || lower.contains("m4v") -> "mp4"
        else -> {
            val mapped = runCatching {
                MimeTypeMap.getSingleton().getExtensionFromMimeType(lower)?.lowercase()
            }.getOrNull()
            if (!mapped.isNullOrBlank() && mapped in setOf("mp4", "webm", "3gp", "3g2", "mkv", "mov", "m4v")) {
                mapped
            } else {
                "mp4"
            }
        }
    }
}

suspend fun importVideoToInternalReels(
    context: Context,
    sourceUri: Uri
): Result<String> = withContext(Dispatchers.IO) {
    var outFile: File? = null
    try {
        val mime = context.contentResolver.getType(sourceUri).orEmpty()
        val ext = resolveVideoExtension(mime)
        val dir = File(context.filesDir, "reels").apply { mkdirs() }
        val target = File(dir, "upload_${System.currentTimeMillis()}.$ext")
        outFile = target

        val input = context.contentResolver.openInputStream(sourceUri)
            ?: return@withContext Result.failure(IllegalStateException("Unable to open selected video file."))

        var bytesCopied = 0L
        input.use { src ->
            target.outputStream().use { dst ->
                bytesCopied = src.copyTo(dst)
            }
        }

        if (bytesCopied <= 0L || !target.exists() || target.length() <= 0L) {
            target.delete()
            return@withContext Result.failure(IllegalStateException("Selected video file was empty or unreadable."))
        }

        val localUri = Uri.fromFile(target).toString()
        Result.success(localUri)
    } catch (e: Exception) {
        runCatching { outFile?.delete() }
        Log.e("MediaStorageHelper", "Video import failed for $sourceUri", e)
        Result.failure(IllegalStateException(e.localizedMessage ?: "Could not import selected video."))
    }
}

private fun readUriBytesSinglePass(context: Context, sourceUri: Uri, maxBytes: Int = 25 * 1024 * 1024): ByteArray? {
    val stream: InputStream? = runCatching {
        context.contentResolver.openInputStream(sourceUri)
    }.getOrNull() ?: runCatching {
        context.contentResolver.openFileDescriptor(sourceUri, "r")?.let { pfd ->
            android.os.ParcelFileDescriptor.AutoCloseInputStream(pfd)
        }
    }.getOrNull()

    return stream?.use { input ->
        val out = ByteArrayOutputStream()
        val buffer = ByteArray(16 * 1024)
        var total = 0
        while (true) {
            val read = input.read(buffer)
            if (read <= 0) break
            total += read
            if (total > maxBytes) {
                break
            }
            out.write(buffer, 0, read)
        }
        out.toByteArray().takeIf { it.isNotEmpty() }
    }
}

private fun decodeBitmapWithFallback(
    imageBytes: ByteArray,
    maxDimensionPx: Int
): Bitmap? {
    if (imageBytes.isEmpty()) return null

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
        val decodedModern = runCatching {
            val source = ImageDecoder.createSource(ByteBuffer.wrap(imageBytes))
            ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                val rawW = info.size.width
                val rawH = info.size.height
                val longest = maxOf(rawW, rawH).coerceAtLeast(1)
                val targetLimit = (maxDimensionPx * 2).coerceAtLeast(256)
                if (longest > targetLimit) {
                    val ratio = targetLimit.toFloat() / longest.toFloat()
                    decoder.setTargetSize(
                        (rawW * ratio).toInt().coerceAtLeast(1),
                        (rawH * ratio).toInt().coerceAtLeast(1)
                    )
                }
            }
        }.getOrNull()
        if (decodedModern != null) return decodedModern
    }

    val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeByteArray(imageBytes, 0, imageBytes.size, boundsOpts)
    val rawW = boundsOpts.outWidth
    val rawH = boundsOpts.outHeight
    var sampleSize = 1
    if (rawW > 0 && rawH > 0) {
        val targetMax = (maxDimensionPx * 2).coerceAtLeast(256)
        while (rawW / sampleSize > targetMax || rawH / sampleSize > targetMax) {
            sampleSize *= 2
        }
    }

    val decodeOpts = BitmapFactory.Options().apply {
        inSampleSize = sampleSize
        inPreferredConfig = Bitmap.Config.ARGB_8888
    }
    val decoded = BitmapFactory.decodeByteArray(imageBytes, 0, imageBytes.size, decodeOpts) ?: return null

    val rotationDegrees = runCatching {
        ByteArrayInputStream(imageBytes).use { exifStream ->
            when (ExifInterface(exifStream).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
                ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                else -> 0f
            }
        }
    }.getOrDefault(0f)

    return if (rotationDegrees != 0f) {
        val matrix = Matrix().apply { postRotate(rotationDegrees) }
        val rotated = Bitmap.createBitmap(decoded, 0, 0, decoded.width, decoded.height, matrix, true)
        if (rotated !== decoded) decoded.recycle()
        rotated
    } else {
        decoded
    }
}

suspend fun compressImageUriToDataUri(
    context: Context,
    sourceUri: Uri,
    maxDimensionPx: Int = 240,
    maxCharLength: Int = 60_000
): Result<String> = withContext(Dispatchers.IO) {
    try {
        val imageBytes = readUriBytesSinglePass(context, sourceUri)
            ?: return@withContext Result.failure(IllegalStateException("Cannot read selected photo from library."))

        val decoded = decodeBitmapWithFallback(imageBytes, maxDimensionPx)
            ?: return@withContext Result.failure(IllegalStateException("Unsupported or corrupted image format."))

        val dataUri = compressBitmapToDataUri(decoded, maxDimensionPx, maxCharLength)
        runCatching { if (!decoded.isRecycled) decoded.recycle() }

        if (dataUri == null) {
            Result.failure(IllegalStateException("Photo is too large to process. Try another image."))
        } else {
            Result.success(dataUri)
        }
    } catch (e: Exception) {
        Log.e("MediaStorageHelper", "Failed compressing image $sourceUri", e)
        Result.failure(IllegalStateException(e.localizedMessage ?: "Failed to process selected image."))
    }
}

fun compressBitmapToDataUri(
    bitmap: Bitmap,
    maxDimensionPx: Int = 360,
    maxCharLength: Int = 60_000
): String? {
    if (bitmap.isRecycled || bitmap.width <= 0 || bitmap.height <= 0) return null

    // Flatten alpha onto obsidian backdrop so transparent PNG/WebP PFPs compress cleanly as JPEG
    val opaqueBitmap: Bitmap = if (bitmap.hasAlpha() || bitmap.config != Bitmap.Config.ARGB_8888) {
        Bitmap.createBitmap(bitmap.width, bitmap.height, Bitmap.Config.ARGB_8888).also { canvasBmp ->
            val canvas = Canvas(canvasBmp)
            canvas.drawColor(android.graphics.Color.rgb(20, 20, 28))
            canvas.drawBitmap(bitmap, 0f, 0f, null)
        }
    } else {
        bitmap
    }

    val dimensionSteps = buildList {
        add(maxDimensionPx)
        listOf(192, 144, 108, 84).forEach { step ->
            if (step < maxDimensionPx) add(step)
        }
    }
    val qualities = listOf(84, 72, 58, 44, 30)

    var encodedResult: String? = null
    for (dimLimit in dimensionSteps) {
        val scale = minOf(1f, dimLimit.toFloat() / maxOf(opaqueBitmap.width, opaqueBitmap.height).toFloat())
        val scaled = if (scale < 0.99f) {
            val w = (opaqueBitmap.width * scale).toInt().coerceAtLeast(1)
            val h = (opaqueBitmap.height * scale).toInt().coerceAtLeast(1)
            Bitmap.createScaledBitmap(opaqueBitmap, w, h, true)
        } else {
            opaqueBitmap
        }

        for (q in qualities) {
            val baos = ByteArrayOutputStream()
            scaled.compress(Bitmap.CompressFormat.JPEG, q, baos)
            val bytes = baos.toByteArray()
            val b64 = Base64.encodeToString(bytes, Base64.NO_WRAP)
            val candidate = "data:image/jpeg;base64,$b64"
            if (candidate.length <= maxCharLength) {
                encodedResult = candidate
                break
            }
        }

        if (scaled !== opaqueBitmap) {
            runCatching { if (!scaled.isRecycled) scaled.recycle() }
        }
        if (encodedResult != null) break
    }

    if (opaqueBitmap !== bitmap) {
        runCatching { if (!opaqueBitmap.isRecycled) opaqueBitmap.recycle() }
    }
    return encodedResult
}

suspend fun compressBitmapResultToDataUri(
    bitmap: Bitmap,
    maxDimensionPx: Int = 240,
    maxCharLength: Int = 60_000
): Result<String> = withContext(Dispatchers.IO) {
    try {
        val dataUri = compressBitmapToDataUri(bitmap, maxDimensionPx, maxCharLength)
        if (dataUri == null) {
            Result.failure(IllegalStateException("Captured photo could not be compressed."))
        } else {
            Result.success(dataUri)
        }
    } catch (e: Exception) {
        Result.failure(IllegalStateException(e.localizedMessage ?: "Failed to process captured photo."))
    }
}

suspend fun probeVideoDurationMs(
    context: Context,
    videoUri: String
): Long = withContext(Dispatchers.IO) {
    val normalized = normalizePlayableUriString(videoUri)
    if (normalized.isBlank()) return@withContext 0L
    val retriever = MediaMetadataRetriever()
    try {
        when {
            normalized.startsWith("http://", ignoreCase = true) ||
                normalized.startsWith("https://", ignoreCase = true) -> {
                retriever.setDataSource(normalized, emptyMap())
            }
            normalized.startsWith("file://", ignoreCase = true) -> {
                val path = Uri.parse(normalized).path ?: return@withContext 0L
                if (!File(path).exists()) return@withContext 0L
                retriever.setDataSource(path)
            }
            normalized.startsWith("content://", ignoreCase = true) -> {
                retriever.setDataSource(context, Uri.parse(normalized))
            }
            else -> {
                val f = File(normalized)
                if (!f.exists()) return@withContext 0L
                retriever.setDataSource(normalized)
            }
        }
        retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
            ?.toLongOrNull()
            ?.coerceAtLeast(0L)
            ?: 0L
    } catch (e: Exception) {
        Log.w("MediaStorageHelper", "Could not probe duration for $videoUri", e)
        0L
    } finally {
        runCatching { retriever.release() }
    }
}

suspend fun extractVideoFrameBitmap(
    context: Context,
    videoUri: String,
    positionMs: Long = 500L
): Bitmap? = withContext(Dispatchers.IO) {
    val normalized = normalizePlayableUriString(videoUri)
    if (normalized.isBlank()) return@withContext null
    val retriever = MediaMetadataRetriever()
    try {
        when {
            normalized.startsWith("http://", ignoreCase = true) ||
                normalized.startsWith("https://", ignoreCase = true) -> {
                retriever.setDataSource(normalized, emptyMap())
            }
            normalized.startsWith("file://", ignoreCase = true) -> {
                val path = Uri.parse(normalized).path ?: return@withContext null
                if (!File(path).exists()) return@withContext null
                retriever.setDataSource(path)
            }
            normalized.startsWith("content://", ignoreCase = true) -> {
                retriever.setDataSource(context, Uri.parse(normalized))
            }
            else -> {
                val f = File(normalized)
                if (!f.exists()) return@withContext null
                retriever.setDataSource(normalized)
            }
        }
        val rawBitmap = retriever.getFrameAtTime(
            (positionMs.coerceAtLeast(0L)) * 1000L,
            MediaMetadataRetriever.OPTION_CLOSEST_SYNC
        ) ?: retriever.frameAtTime ?: return@withContext null

        val maxDim = 540f
        val scale = minOf(1f, maxDim / maxOf(rawBitmap.width, rawBitmap.height).coerceAtLeast(1))
        if (scale < 0.99f) {
            val w = (rawBitmap.width * scale).toInt().coerceAtLeast(1)
            val h = (rawBitmap.height * scale).toInt().coerceAtLeast(1)
            val scaled = Bitmap.createScaledBitmap(rawBitmap, w, h, true)
            if (scaled !== rawBitmap) rawBitmap.recycle()
            scaled
        } else {
            rawBitmap
        }
    } catch (e: Exception) {
        Log.w("MediaStorageHelper", "Could not extract video frame for $videoUri", e)
        null
    } finally {
        runCatching { retriever.release() }
    }
}

suspend fun extractVideoThumbnailDataUri(
    context: Context,
    videoUri: String,
    positionMs: Long = 500L
): String? = withContext(Dispatchers.IO) {
    val bmp = extractVideoFrameBitmap(context, videoUri, positionMs) ?: return@withContext null
    try {
        compressBitmapToDataUri(bmp, maxDimensionPx = 360, maxCharLength = 60_000)
            ?: run {
                val dir = File(context.filesDir, "thumbnails").apply { mkdirs() }
                val outFile = File(dir, "thumb_${System.currentTimeMillis()}.jpg")
                outFile.outputStream().use { out ->
                    bmp.compress(Bitmap.CompressFormat.JPEG, 82, out)
                }
                Uri.fromFile(outFile).toString()
            }
    } catch (e: Exception) {
        Log.e("MediaStorageHelper", "Failed saving extracted thumbnail", e)
        null
    } finally {
        runCatching { if (!bmp.isRecycled) bmp.recycle() }
    }
}

suspend fun extractVideoThumbnailToInternal(
    context: Context,
    videoUri: String,
    positionMs: Long = 500L
): String? = extractVideoThumbnailDataUri(context, videoUri, positionMs)

suspend fun downloadShortVideoToDownloads(
    context: Context,
    videoUrl: String,
    title: String,
    videoId: String
): Result<String> = withContext(Dispatchers.IO) {
    val trimmed = normalizePlayableUriString(videoUrl)
    if (trimmed.isBlank()) {
        return@withContext Result.failure(IllegalStateException("Video URL is missing."))
    }
    val fileName = buildDownloadFileName(title, videoId)
    return@withContext try {
        if (trimmed.startsWith("http://", ignoreCase = true) || trimmed.startsWith("https://", ignoreCase = true)) {
            val dm = context.getSystemService(Context.DOWNLOAD_SERVICE) as? DownloadManager
                ?: return@withContext Result.failure(IllegalStateException("Download manager unavailable."))
            val req = DownloadManager.Request(Uri.parse(trimmed)).apply {
                setTitle(title.ifBlank { "UpReel Short" })
                setDescription("Downloading Short from UpReel")
                setMimeType("video/mp4")
                setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, fileName)
            }
            dm.enqueue(req)
            Result.success("Downloading $fileName to Downloads")
        } else {
            val sourceStream: InputStream = when {
                trimmed.startsWith("file://", ignoreCase = true) -> {
                    val path = Uri.parse(trimmed).path ?: throw IllegalStateException("Invalid local path")
                    val f = File(path)
                    if (!f.exists()) throw IllegalStateException("Local clip is on the creator's device only.")
                    f.inputStream()
                }
                trimmed.startsWith("content://", ignoreCase = true) -> {
                    context.contentResolver.openInputStream(Uri.parse(trimmed))
                        ?: throw IllegalStateException("Cannot read selected video clip.")
                }
                else -> File(trimmed).inputStream()
            }

            sourceStream.use { input ->
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    val values = ContentValues().apply {
                        put(MediaStore.Downloads.DISPLAY_NAME, fileName)
                        put(MediaStore.Downloads.MIME_TYPE, "video/mp4")
                        put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS + "/UpReel")
                    }
                    val targetUri = context.contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                        ?: throw IllegalStateException("Could not create download file.")
                    context.contentResolver.openOutputStream(targetUri)?.use { out ->
                        input.copyTo(out)
                    } ?: throw IllegalStateException("Could not write downloaded clip.")
                    Result.success("Saved to Downloads/UpReel/$fileName")
                } else {
                    val dir = context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS)
                        ?: File(context.filesDir, "downloads")
                    dir.mkdirs()
                    val outFile = File(dir, fileName)
                    outFile.outputStream().use { out -> input.copyTo(out) }
                    Result.success("Saved as ${outFile.name}")
                }
            }
        }
    } catch (e: Exception) {
        Log.w("MediaStorageHelper", "Download failed for $trimmed", e)
        Result.failure(e)
    }
}

private const val TEMP_CAMERA_DIR = "camera_temp"
private const val STALE_TEMP_MAX_AGE_MS = 24L * 60L * 60L * 1000L

fun clampClipDurationSeconds(seconds: Int): Int = seconds.coerceIn(15, 60)

fun createTempCameraClipFile(context: Context): File {
    val dir = File(context.cacheDir, TEMP_CAMERA_DIR).apply { mkdirs() }
    val cutoff = System.currentTimeMillis() - STALE_TEMP_MAX_AGE_MS
    dir.listFiles()?.forEach { existing ->
        if (existing.isFile && existing.lastModified() < cutoff) {
            runCatching { existing.delete() }
        }
    }
    return File(dir, "clip_${System.currentTimeMillis()}.mp4")
}

fun isTempCameraUri(context: Context, uriString: String): Boolean {
    val normalized = normalizePlayableUriString(uriString)
    if (!normalized.startsWith("file://", ignoreCase = true)) return false
    val path = Uri.parse(normalized).path ?: return false
    val tempRoot = File(context.cacheDir, TEMP_CAMERA_DIR).absolutePath
    return path.startsWith(tempRoot)
}

suspend fun persistTempClipToReels(
    context: Context,
    uriString: String
): String = withContext(Dispatchers.IO) {
    if (!isTempCameraUri(context, uriString)) return@withContext uriString
    val sourcePath = Uri.parse(normalizePlayableUriString(uriString)).path ?: return@withContext uriString
    val sourceFile = File(sourcePath)
    if (!sourceFile.exists() || sourceFile.length() <= 0L) return@withContext uriString

    val reelsDir = File(context.filesDir, "reels").apply { mkdirs() }
    val targetFile = File(reelsDir, "short_${System.currentTimeMillis()}.mp4")
    return@withContext runCatching {
        sourceFile.inputStream().use { input ->
            targetFile.outputStream().use { output ->
                input.copyTo(output)
            }
        }
        if (targetFile.exists() && targetFile.length() > 0L) {
            runCatching { sourceFile.delete() }
            Uri.fromFile(targetFile).toString()
        } else {
            runCatching { targetFile.delete() }
            uriString
        }
    }.getOrElse {
        runCatching { targetFile.delete() }
        uriString
    }
}

fun deleteTempClipIfNeeded(context: Context, uriString: String) {
    if (!isTempCameraUri(context, uriString)) return
    val path = Uri.parse(normalizePlayableUriString(uriString)).path ?: return
    runCatching { File(path).delete() }
}

fun buildShortStoragePath(userId: String, timestampMs: Long = System.currentTimeMillis()): String {
    val safeUid = userId.trim().replace(Regex("[^a-zA-Z0-9_-]"), "_").ifBlank { "user" }
    return "users/$safeUid/shorts/short_${timestampMs}.mp4"
}

fun formatByteSize(bytes: Long): String {
    val safe = bytes.coerceAtLeast(0L)
    return when {
        safe >= 1024L * 1024L -> String.format("%.1f MB", safe / (1024.0 * 1024.0))
        safe >= 1024L -> String.format("%.0f KB", safe / 1024.0)
        else -> "$safe B"
    }
}


