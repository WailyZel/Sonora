package com.example.data.lyrics

import android.content.Context
import com.example.data.local.TrackEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.security.MessageDigest
import kotlin.math.abs

sealed interface LyricsResult {
    data class Found(val lyrics: Lyrics) : LyricsResult
    data object NotFound : LyricsResult
    data class Error(val message: String) : LyricsResult
}

/**
 * Fetches lyrics from LRCLIB (https://lrclib.net), a free open lyrics database with
 * synced (LRC) lyrics. No API key needed. Results, including "not found", are cached on disk
 * so each track is requested only once.
 */
class LyricsRepository(context: Context) {

    private val cacheDir = File(context.filesDir, "lyrics").apply { mkdirs() }
    private val memoryCache = HashMap<String, LyricsResult>()

    suspend fun getLyrics(track: TrackEntity, forceRefresh: Boolean = false): LyricsResult =
        withContext(Dispatchers.IO) {
            val query = LyricsQuery.from(track)
            val key = query.cacheKey()
            if (!forceRefresh) {
                synchronized(memoryCache) { memoryCache[key] }?.let { return@withContext it }
                readDiskCache(key)?.let { cached ->
                    synchronized(memoryCache) { memoryCache[key] = cached }
                    return@withContext cached
                }
            }

            val result = try {
                fetchExact(query) ?: fetchBySearch(query)
            } catch (e: IOException) {
                return@withContext LyricsResult.Error("Нет соединения с сервером текстов")
            } catch (e: Exception) {
                return@withContext LyricsResult.Error("Не удалось загрузить текст")
            }

            val finalResult = result?.let { LyricsResult.Found(it) } ?: LyricsResult.NotFound
            synchronized(memoryCache) { memoryCache[key] = finalResult }
            writeDiskCache(key, result)
            finalResult
        }

    private fun fetchExact(query: LyricsQuery): Lyrics? {
        if (query.artist.isBlank()) return null
        val params = buildList {
            add("artist_name" to query.artist)
            add("track_name" to query.title)
            if (query.album.isNotBlank()) add("album_name" to query.album)
            if (query.durationSec > 0) add("duration" to query.durationSec.toString())
        }
        val body = httpGet("$BASE_URL/get?${encode(params)}") ?: return null
        return parseRecord(JSONObject(body))
    }

    private fun fetchBySearch(query: LyricsQuery): Lyrics? {
        val params = if (query.artist.isNotBlank()) {
            listOf("track_name" to query.title, "artist_name" to query.artist)
        } else {
            listOf("q" to query.title)
        }
        val body = httpGet("$BASE_URL/search?${encode(params)}") ?: return null
        val array = JSONArray(body)
        val candidates = (0 until array.length()).map { array.getJSONObject(it) }
        val best = candidates
            .filter { query.durationSec <= 0 || abs(it.optDouble("duration", 0.0) - query.durationSec) <= 5.0 }
            .sortedByDescending { !it.isNull("syncedLyrics") }
            .firstOrNull()
            ?: return null
        return parseRecord(best)
    }

    private fun parseRecord(json: JSONObject): Lyrics? {
        val synced = json.optStringOrNull("syncedLyrics")
        val plain = json.optStringOrNull("plainLyrics").orEmpty()
        val lyrics = Lyrics(
            syncedLines = LrcParser.parse(synced),
            plainText = plain,
            isInstrumental = json.optBoolean("instrumental", false)
        )
        return lyrics.takeUnless { it.isEmpty }
    }

    /** Returns the body, or null on 404. Throws IOException on network problems. */
    private fun httpGet(url: String): String? {
        val connection = (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = 10_000
            readTimeout = 15_000
            setRequestProperty("User-Agent", USER_AGENT)
            setRequestProperty("Accept", "application/json")
        }
        try {
            return when (connection.responseCode) {
                HttpURLConnection.HTTP_OK -> connection.inputStream.bufferedReader().use { it.readText() }
                HttpURLConnection.HTTP_NOT_FOUND -> null
                else -> throw IOException("HTTP ${connection.responseCode}")
            }
        } finally {
            connection.disconnect()
        }
    }

    private fun readDiskCache(key: String): LyricsResult? {
        val file = File(cacheDir, "$key.json")
        if (!file.exists()) return null
        return runCatching {
            val json = JSONObject(file.readText())
            if (json.optBoolean("notFound", false)) {
                // Re-check tracks without lyrics after a week: LRCLIB keeps growing.
                if (System.currentTimeMillis() - file.lastModified() > NOT_FOUND_TTL_MS) null
                else LyricsResult.NotFound
            } else {
                LyricsResult.Found(
                    Lyrics(
                        syncedLines = LrcParser.parse(json.optStringOrNull("synced")),
                        plainText = json.optStringOrNull("plain").orEmpty(),
                        isInstrumental = json.optBoolean("instrumental", false)
                    )
                )
            }
        }.getOrNull()
    }

    private fun writeDiskCache(key: String, lyrics: Lyrics?) {
        runCatching {
            val json = JSONObject()
            if (lyrics == null) {
                json.put("notFound", true)
            } else {
                json.put("synced", lyrics.syncedLines.joinToString("\n") { it.toLrc() })
                json.put("plain", lyrics.plainText)
                json.put("instrumental", lyrics.isInstrumental)
            }
            File(cacheDir, "$key.json").writeText(json.toString())
        }
    }

    private fun LyricLine.toLrc(): String {
        val minutes = timeMs / 60_000
        val seconds = (timeMs % 60_000) / 1_000
        val millis = timeMs % 1_000
        return "[%02d:%02d.%03d]%s".format(minutes, seconds, millis, text)
    }

    private fun JSONObject.optStringOrNull(name: String): String? =
        if (isNull(name)) null else optString(name).takeIf { it.isNotBlank() }

    private fun encode(params: List<Pair<String, String>>): String =
        params.joinToString("&") { (k, v) -> "$k=${URLEncoder.encode(v, "UTF-8")}" }

    private fun LyricsQuery.cacheKey(): String {
        val digest = MessageDigest.getInstance("SHA-1")
            .digest("$artist|$title|$durationSec".lowercase().toByteArray())
        return digest.joinToString("") { "%02x".format(it) }
    }

    companion object {
        private const val BASE_URL = "https://lrclib.net/api"
        private const val USER_AGENT = "Sonora/1.0 (Android music player)"
        private const val NOT_FOUND_TTL_MS = 7L * 24 * 60 * 60 * 1000
    }
}
