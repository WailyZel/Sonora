package com.example.data.online

import com.example.data.local.TrackEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

/** A track from the online catalog, before it is saved to the local database. */
data class OnlineTrack(
    val remoteId: String,
    val title: String,
    val artist: String,
    val album: String,
    val durationSec: Int,
    val imageUrl: String,
    val streamUrl: String,
    val downloadUrl: String,
    val downloadAllowed: Boolean,
    val licenseUrl: String
) {
    fun toEntity(): TrackEntity = TrackEntity(
        uriString = streamUrl,
        title = title,
        artist = artist,
        album = album,
        durationMs = durationSec * 1000L,
        formatLabel = "STREAM",
        bitrateKbps = 256,
        sampleRateHz = 44100,
        isDeviceTrack = false,
        artworkUrl = imageUrl.ifBlank { null },
        isOnline = true,
        remoteId = remoteId,
        downloadUrl = if (downloadAllowed) downloadUrl else "",
        licenseUrl = licenseUrl
    )
}

/** What to show in the online tab. */
sealed interface OnlineCatalogRequest {
    data object Popular : OnlineCatalogRequest
    data class Genre(val tag: String) : OnlineCatalogRequest
    data class Search(val query: String) : OnlineCatalogRequest
}

class JamendoException(message: String) : IOException(message)

/**
 * Client for the Jamendo API v3 (https://developer.jamendo.com/v3.0).
 * Jamendo hosts independent music under Creative Commons licenses; the API is free for
 * non-commercial apps and needs only a client_id.
 */
class JamendoApi(private val clientId: String) {

    val isConfigured: Boolean get() = clientId.isNotBlank()

    suspend fun tracks(
        request: OnlineCatalogRequest,
        offset: Int = 0,
        limit: Int = PAGE_SIZE
    ): List<OnlineTrack> = withContext(Dispatchers.IO) {
        if (!isConfigured) throw JamendoException("Не задан JAMENDO_CLIENT_ID")
        val url = buildTracksUrl(clientId, request, offset, limit)
        parseTracks(httpGet(url))
    }

    private fun httpGet(url: String): String {
        val connection = (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = 10_000
            readTimeout = 15_000
            setRequestProperty("Accept", "application/json")
        }
        try {
            val code = connection.responseCode
            if (code != HttpURLConnection.HTTP_OK) throw JamendoException("HTTP $code")
            return connection.inputStream.bufferedReader().use { it.readText() }
        } finally {
            connection.disconnect()
        }
    }

    companion object {
        const val PAGE_SIZE = 30
        private const val BASE_URL = "https://api.jamendo.com/v3.0/tracks/"

        /** Genres shown as chips. Values are Jamendo tags. */
        val GENRES: List<Pair<String, String>> = listOf(
            "pop" to "Поп",
            "rock" to "Рок",
            "electronic" to "Электроника",
            "hiphop" to "Хип-хоп",
            "jazz" to "Джаз",
            "classical" to "Классика",
            "ambient" to "Эмбиент",
            "lounge" to "Лаунж",
            "metal" to "Метал",
            "folk" to "Фолк",
            "soundtrack" to "Саундтреки"
        )

        fun buildTracksUrl(
            clientId: String,
            request: OnlineCatalogRequest,
            offset: Int,
            limit: Int
        ): String {
            val params = mutableListOf(
                "client_id" to clientId,
                "format" to "json",
                "limit" to limit.toString(),
                "offset" to offset.toString(),
                "audioformat" to "mp32",
                "audiodlformat" to "mp32",
                "imagesize" to "300"
            )
            when (request) {
                OnlineCatalogRequest.Popular -> params += "order" to "popularity_week"
                is OnlineCatalogRequest.Genre -> {
                    params += "tags" to request.tag
                    params += "order" to "popularity_month"
                }
                is OnlineCatalogRequest.Search -> {
                    params += "search" to request.query.trim()
                    params += "order" to "relevance"
                }
            }
            return BASE_URL + "?" + params.joinToString("&") { (k, v) ->
                "$k=${URLEncoder.encode(v, "UTF-8")}"
            }
        }

        fun parseTracks(body: String): List<OnlineTrack> {
            val root = JSONObject(body)
            val headers = root.optJSONObject("headers")
            if (headers != null && headers.optString("status") == "failed") {
                throw JamendoException(headers.optString("error_message").ifBlank { "Ошибка Jamendo" })
            }
            val results = root.optJSONArray("results") ?: return emptyList()
            return (0 until results.length()).mapNotNull { i ->
                val item = results.optJSONObject(i) ?: return@mapNotNull null
                val stream = item.optString("audio")
                if (stream.isBlank()) return@mapNotNull null
                OnlineTrack(
                    remoteId = item.optString("id"),
                    title = item.optString("name").ifBlank { "Без названия" },
                    artist = item.optString("artist_name").ifBlank { "Неизвестный исполнитель" },
                    album = item.optString("album_name").ifBlank { "Сингл" },
                    durationSec = item.optInt("duration", 0),
                    imageUrl = item.optString("image").ifBlank { item.optString("album_image") },
                    streamUrl = stream,
                    downloadUrl = item.optString("audiodownload"),
                    downloadAllowed = item.optBoolean("audiodownload_allowed", false),
                    licenseUrl = item.optString("license_ccurl")
                )
            }
        }
    }
}
