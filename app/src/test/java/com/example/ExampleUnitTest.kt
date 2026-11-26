package com.example

import com.example.data.model.VideoFilter
import com.example.data.remote.GiphyGifDto
import com.example.data.remote.GiphyImageRendition
import com.example.data.remote.GiphyImagesDto
import com.example.data.remote.normalizeGiphyMediaUrl
import com.example.data.remote.parseDirectGifOrGiphyLink
import com.example.data.media.buildDownloadFileName
import com.example.data.media.clampClipDurationSeconds
import com.example.data.media.decodeImageDataUriBytes
import com.example.data.media.normalizePlayableUriString
import com.example.data.media.resolveVideoExtension
import com.example.data.remote.buildGiphyWebsiteSearchUrl
import com.example.data.remote.toGiphyGifItem
import com.example.ui.components.MAX_COMMENT_LENGTH
import com.example.ui.components.buildSocialProfileUrl
import com.example.ui.components.formatCommentRelativeTime
import com.example.ui.components.normalizeCommentDraft
import com.google.firebase.Timestamp
import java.util.Date
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {
    @Test
    fun socialProfileUrl_normalizesHandlesAndUrls() {
        assertEquals("https://www.youtube.com/@upreel", buildSocialProfileUrl("youtube", "upreel"))
        assertEquals("https://www.youtube.com/@upreel", buildSocialProfileUrl("youtube", "@upreel"))
        assertEquals("https://www.facebook.com/upreel.page", buildSocialProfileUrl("facebook", "upreel.page"))
        assertEquals("https://www.instagram.com/upreel.ig", buildSocialProfileUrl("instagram", "@upreel.ig"))
        assertEquals("https://x.com/upreel_x", buildSocialProfileUrl("twitter", "@upreel_x"))
        assertEquals("https://upreel.studio", buildSocialProfileUrl("website", "upreel.studio"))
        assertEquals("https://custom.link/me", buildSocialProfileUrl("website", "https://custom.link/me"))
        assertNull(buildSocialProfileUrl("instagram", "   "))
    }

    @Test
    fun videoFilter_parsesKnownAndFallbackLabels() {
        assertEquals(VideoFilter.CRIMSON, VideoFilter.fromLabel("crimson"))
        assertEquals(VideoFilter.ORIGINAL, VideoFilter.fromLabel("unknown"))
    }

    @Test
    fun giphyDto_upgradesHttpToHttpsAndHandlesNullableFields() {
        assertEquals(
            "https://media2.giphy.com/media/abc/200w.gif",
            normalizeGiphyMediaUrl("http://media2.giphy.com/media/abc/200w.gif")
        )
        val dto = GiphyGifDto(
            id = "abc123",
            title = null,
            images = GiphyImagesDto(
                fixed_width_downsampled = GiphyImageRendition("http://media1.giphy.com/media/abc123/200w_d.gif"),
                downsized_medium = GiphyImageRendition("http://media1.giphy.com/media/abc123/giphy.gif")
            )
        )
        val item = dto.toGiphyGifItem()
        assertNotNull(item)
        assertEquals("GIF", item?.title)
        assertEquals("https://media1.giphy.com/media/abc123/200w_d.gif", item?.previewUrl)
        assertEquals("https://media1.giphy.com/media/abc123/giphy.gif", item?.fullUrl)
    }

    @Test
    fun directGiphyShareUrl_convertsToHttpsMediaGifAndRejectsSearchUrl() {
        val item = parseDirectGifOrGiphyLink("https://giphy.com/gifs/excited-celebrate-3o7abKhOpu0NwenH3O")
        assertNotNull(item)
        assertEquals("https://media.giphy.com/media/3o7abKhOpu0NwenH3O/giphy.gif", item?.fullUrl)

        val iGiphy = parseDirectGifOrGiphyLink("https://i.giphy.com/media/3o7abKhOpu0NwenH3O/giphy.gif")
        assertNotNull(iGiphy)

        val sticker = parseDirectGifOrGiphyLink("https://giphy.com/stickers/dance-abc123XYZ")
        assertNotNull(sticker)
        assertEquals("https://media.giphy.com/media/abc123XYZ/giphy.gif", sticker?.fullUrl)

        assertNull(parseDirectGifOrGiphyLink("https://giphy.com/search/dance"))
        assertNull(parseDirectGifOrGiphyLink("random search words"))
    }

    @Test
    fun giphyWebsiteSearchUrl_formatsQueryCleanly() {
        assertEquals("https://giphy.com/", buildGiphyWebsiteSearchUrl("   "))
        assertEquals("https://giphy.com/search/happy-dance", buildGiphyWebsiteSearchUrl("happy dance"))
    }

    @Test
    fun downloadFileName_sanitizesTitlesAndFallsBackCleanly() {
        val named = buildDownloadFileName("My Cool Dance!! #fyp", "vid_123456")
        assertTrue(named.startsWith("UpReel_My_Cool_Dance_fyp_"))
        assertTrue(named.endsWith(".mp4"))

        val fallback = buildDownloadFileName("   !!!  ", "vid_987654")
        assertTrue(fallback.startsWith("UpReel_vid_987654_"))
        assertTrue(fallback.endsWith(".mp4"))
    }

    @Test
    fun playableUriNormalization_andVideoExtension_handleLocalAndRemoteMedia() {
        assertEquals(
            "file:///data/user/0/app/files/reels/clip.mp4",
            normalizePlayableUriString(" /data/user/0/app/files/reels/clip.mp4 ")
        )
        assertEquals(
            "https://cdn.example.com/short.mp4",
            normalizePlayableUriString("https://cdn.example.com/short.mp4")
        )
        assertEquals("webm", resolveVideoExtension("video/webm"))
        assertEquals("3gp", resolveVideoExtension("video/3gpp"))
        assertEquals("mkv", resolveVideoExtension("video/x-matroska"))
        assertEquals("mp4", resolveVideoExtension("video/mp4"))
    }

    @Test
    fun decodeImageDataUriBytes_parsesValidBase64AndRejectsNonDataUris() {
        val decoded = decodeImageDataUriBytes("data:image/jpeg;base64,SGVsbG8=")
        assertNotNull(decoded)
        assertArrayEquals("Hello".toByteArray(), decoded)

        assertNull(decodeImageDataUriBytes("https://example.com/avatar.jpg"))
        assertNull(decodeImageDataUriBytes("data:text/plain;base64,SGVsbG8="))
        assertNull(decodeImageDataUriBytes(""))
    }

    @Test
    fun cameraClipDurationLimit_clampsBetween15And60Seconds() {
        assertEquals(15, clampClipDurationSeconds(5))
        assertEquals(15, clampClipDurationSeconds(15))
        assertEquals(30, clampClipDurationSeconds(30))
        assertEquals(60, clampClipDurationSeconds(60))
        assertEquals(60, clampClipDurationSeconds(120))
    }

    @Test
    fun normalizeCommentDraft_trimsWhitespaceAndEnforcesMaxLength() {
        assertEquals("Nice clip!", normalizeCommentDraft("   Nice clip!  \n "))
        assertEquals("", normalizeCommentDraft("    \t\n  "))
        val oversized = "a".repeat(MAX_COMMENT_LENGTH + 45)
        assertEquals(MAX_COMMENT_LENGTH, normalizeCommentDraft(oversized).length)
    }

    @Test
    fun formatCommentRelativeTime_formatsSecondsMinutesHoursDays() {
        val nowMs = 1_700_000_000_000L
        assertEquals("Just now", formatCommentRelativeTime(null, nowMs))
        assertEquals("Just now", formatCommentRelativeTime(Timestamp(Date(nowMs - 20_000L)), nowMs))
        assertEquals("5m", formatCommentRelativeTime(Timestamp(Date(nowMs - 5 * 60_000L)), nowMs))
        assertEquals("3h", formatCommentRelativeTime(Timestamp(Date(nowMs - 3 * 3_600_000L)), nowMs))
        assertEquals("2d", formatCommentRelativeTime(Timestamp(Date(nowMs - 2 * 86_400_000L)), nowMs))
        assertEquals("2w", formatCommentRelativeTime(Timestamp(Date(nowMs - 14 * 86_400_000L)), nowMs))
    }

    @Test
    fun shortStoragePath_sanitizesUidAndFormatsMp4Path() {
        assertEquals(
            "users/abc_123-XYZ/shorts/short_1700000000000.mp4",
            com.example.data.media.buildShortStoragePath(" abc/123-XYZ ", 1_700_000_000_000L)
        )
        assertEquals(
            "users/user/shorts/short_42.mp4",
            com.example.data.media.buildShortStoragePath("   ", 42L)
        )
    }

    @Test
    fun formatByteSize_formatsBytesKilobytesAndMegabytes() {
        assertEquals("0 B", com.example.data.media.formatByteSize(-10L))
        assertEquals("512 B", com.example.data.media.formatByteSize(512L))
        assertEquals("2 KB", com.example.data.media.formatByteSize(2048L))
        assertEquals("1.5 MB", com.example.data.media.formatByteSize((1.5 * 1024 * 1024).toLong()))
    }
}
