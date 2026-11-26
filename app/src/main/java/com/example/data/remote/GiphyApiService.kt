package com.example.data.remote

import android.util.Log
import com.example.BuildConfig
import com.example.data.model.GiphyGifItem
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import retrofit2.HttpException
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.GET
import retrofit2.http.Query
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

data class GiphySearchResponse(
    val data: List<GiphyGifDto>? = emptyList()
)

data class GiphyGifDto(
    val id: String? = null,
    val title: String? = null,
    val images: GiphyImagesDto? = null
)

data class GiphyImagesDto(
    val fixed_width: GiphyImageRendition? = null,
    val fixed_width_downsampled: GiphyImageRendition? = null,
    val fixed_width_small: GiphyImageRendition? = null,
    val downsized_medium: GiphyImageRendition? = null,
    val downsized: GiphyImageRendition? = null,
    val preview_gif: GiphyImageRendition? = null,
    val original: GiphyImageRendition? = null
)

data class GiphyImageRendition(
    val url: String? = null
)

interface GiphyApiService {
    @GET("gifs/trending")
    suspend fun getTrendingGifs(
        @Query("api_key") apiKey: String,
        @Query("limit") limit: Int = 30,
        @Query("rating") rating: String = "pg-13"
    ): GiphySearchResponse

    @GET("gifs/search")
    suspend fun searchGifs(
        @Query("api_key") apiKey: String,
        @Query("q") query: String,
        @Query("limit") limit: Int = 30,
        @Query("rating") rating: String = "pg-13",
        @Query("lang") lang: String = "en"
    ): GiphySearchResponse
}

sealed interface GiphySearchState {
    data object Idle : GiphySearchState
    data object Loading : GiphySearchState
    data object MissingApiKey : GiphySearchState
    data class Success(val items: List<GiphyGifItem>) : GiphySearchState
    data class Error(val message: String) : GiphySearchState
}

internal fun normalizeGiphyMediaUrl(rawUrl: String): String {
    val trimmed = rawUrl.trim()
    if (trimmed.isBlank()) return ""
    return if (trimmed.startsWith("http://", ignoreCase = true)) {
        "https://" + trimmed.substring("http://".length)
    } else {
        trimmed
    }
}

fun buildGiphyWebsiteSearchUrl(query: String): String {
    val cleaned = query.trim()
    if (cleaned.isBlank()) return "https://giphy.com/"
    val slug = URLEncoder.encode(cleaned, "UTF-8").replace("+", "-")
    return "https://giphy.com/search/$slug"
}

internal fun GiphyGifDto.toGiphyGifItem(): GiphyGifItem? {
    val safeId = id?.trim().orEmpty()
    val imgs = images ?: return null
    val preview = listOf(
        imgs.fixed_width_downsampled?.url,
        imgs.fixed_width?.url,
        imgs.fixed_width_small?.url,
        imgs.downsized?.url,
        imgs.preview_gif?.url,
        imgs.original?.url
    ).firstNotNullOfOrNull { normalizeGiphyMediaUrl(it.orEmpty()).ifBlank { null } }

    val full = listOf(
        imgs.downsized_medium?.url,
        imgs.downsized?.url,
        imgs.fixed_width?.url,
        imgs.original?.url,
        preview
    ).firstNotNullOfOrNull { normalizeGiphyMediaUrl(it.orEmpty()).ifBlank { null } }

    if (preview.isNullOrBlank() || full.isNullOrBlank() || safeId.isBlank()) return null

    return GiphyGifItem(
        id = safeId,
        title = title?.takeIf { it.isNotBlank() } ?: "GIF",
        previewUrl = preview,
        fullUrl = full
    )
}

fun parseDirectGifOrGiphyLink(rawInput: String): GiphyGifItem? {
    val trimmed = rawInput.trim()
    if (!trimmed.startsWith("https://", ignoreCase = true) && !trimmed.startsWith("http://", ignoreCase = true)) {
        return null
    }
    val secure = normalizeGiphyMediaUrl(trimmed)
    val lower = secure.lowercase()
    val pathNoQuery = secure.substringBefore("?").trimEnd('/')

    return when {
        ".gif" in lower || ".webp" in lower -> {
            GiphyGifItem(
                id = "link_${secure.hashCode()}",
                title = "GIF",
                previewUrl = secure,
                fullUrl = secure
            )
        }
        "giphy.com/search/" in lower || "giphy.com/explore/" in lower -> null
        "i.giphy.com/" in lower -> {
            val seg = pathNoQuery.substringAfter("i.giphy.com/").substringBefore("/")
            val giphyId = seg.substringBefore(".").trim()
            if (giphyId.isNotBlank() && giphyId.none { it == ' ' }) {
                val directUrl = "https://media.giphy.com/media/$giphyId/giphy.gif"
                GiphyGifItem(
                    id = "giphy_$giphyId",
                    title = "GIPHY GIF",
                    previewUrl = directUrl,
                    fullUrl = directUrl
                )
            } else null
        }
        "giphy.com/gifs/" in lower || "giphy.com/stickers/" in lower || "giphy.com/embed/" in lower || "giphy.com/media/" in lower -> {
            val giphyId = when {
                "giphy.com/media/" in lower -> {
                    val afterMedia = secure.substringAfter("/media/").substringBefore("?")
                    val parts = afterMedia.split('/').filter { it.isNotBlank() }
                    parts.lastOrNull { it.length >= 6 && !it.contains('.') }
                        ?: parts.firstOrNull { !it.contains('.') }
                        ?: ""
                }
                "giphy.com/embed/" in lower -> {
                    pathNoQuery.substringAfterLast('/')
                }
                else -> {
                    val lastSegment = pathNoQuery.substringAfterLast('/')
                    lastSegment.substringAfterLast('-').ifBlank { lastSegment }
                }
            }
            if (giphyId.isNotBlank() && giphyId.none { it == '/' || it == ' ' }) {
                val directUrl = "https://media.giphy.com/media/$giphyId/giphy.gif"
                GiphyGifItem(
                    id = "giphy_$giphyId",
                    title = "GIPHY GIF",
                    previewUrl = directUrl,
                    fullUrl = directUrl
                )
            } else null
        }
        else -> null
    }
}

class GiphyRepository {
    private val moshi: Moshi = Moshi.Builder()
        .add(KotlinJsonAdapterFactory())
        .build()

    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .addInterceptor { chain ->
            val req = chain.request().newBuilder()
                .header("Accept", "application/json")
                .header("User-Agent", "UpReel-Android/3.0")
                .build()
            chain.proceed(req)
        }
        .build()

    private val api: GiphyApiService = Retrofit.Builder()
        .baseUrl("https://api.giphy.com/v1/")
        .client(client)
        .addConverterFactory(MoshiConverterFactory.create(moshi))
        .build()
        .create(GiphyApiService::class.java)

    private fun configuredApiKey(): String? {
        val raw = BuildConfig.GIPHY_API_KEY.trim()
        if (raw.isBlank() || raw == "MY_GIPHY_API_KEY") return null
        return raw
    }

    suspend fun fetchTrending(): GiphySearchState = withContext(Dispatchers.IO) {
        val key = configuredApiKey() ?: return@withContext GiphySearchState.MissingApiKey
        try {
            val response = api.getTrendingGifs(apiKey = key)
            GiphySearchState.Success(response.data.orEmpty().mapNotNull { it.toGiphyGifItem() })
        } catch (e: HttpException) {
            Log.w(TAG, "Giphy trending HTTP ${e.code()}", e)
            when (e.code()) {
                401, 403 -> GiphySearchState.Error("GIPHY API key was rejected (${e.code()}). Verify GIPHY_API_KEY in Secrets or use GIPHY Website tab.")
                429 -> GiphySearchState.Error("Giphy rate limit reached (429). Use GIPHY Website tab or retry in a moment.")
                else -> GiphySearchState.Error("Giphy error (${e.code()}). Please try again.")
            }
        } catch (e: Exception) {
            Log.w(TAG, "Giphy trending failed", e)
            GiphySearchState.Error(e.localizedMessage ?: "Failed to load trending GIFs")
        }
    }

    suspend fun search(query: String): GiphySearchState = withContext(Dispatchers.IO) {
        val trimmed = query.trim()
        if (trimmed.isBlank()) return@withContext fetchTrending()
        val direct = parseDirectGifOrGiphyLink(trimmed)
        if (direct != null) {
            return@withContext GiphySearchState.Success(listOf(direct))
        }
        val key = configuredApiKey() ?: return@withContext GiphySearchState.MissingApiKey
        try {
            val response = api.searchGifs(apiKey = key, query = trimmed)
            GiphySearchState.Success(response.data.orEmpty().mapNotNull { it.toGiphyGifItem() })
        } catch (e: HttpException) {
            Log.w(TAG, "Giphy search HTTP ${e.code()} for '$trimmed'", e)
            when (e.code()) {
                401, 403 -> GiphySearchState.Error("GIPHY API key was rejected (${e.code()}). Verify GIPHY_API_KEY in Secrets or use GIPHY Website tab.")
                429 -> GiphySearchState.Error("Giphy rate limit reached (429). Use GIPHY Website tab or retry in a moment.")
                else -> GiphySearchState.Error("Giphy search error (${e.code()}). Please try again.")
            }
        } catch (e: Exception) {
            Log.w(TAG, "Giphy search failed for '$trimmed'", e)
            GiphySearchState.Error(e.localizedMessage ?: "Failed to search GIFs")
        }
    }

    private companion object {
        const val TAG = "GiphyRepository"
    }
}
