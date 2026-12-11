package com.example.data.lyrics

import com.example.data.local.TrackEntity

/** Cleaned-up search terms for a track. Kept free of Android APIs so it can be unit tested. */
data class LyricsQuery(
    val title: String,
    val artist: String,
    val album: String,
    val durationSec: Int
) {
    companion object {
        private val unknownArtists = setOf(
            "неизвестный исполнитель", "unknown", "unknown artist", "<unknown>", "various artists"
        )
        private val placeholderAlbums = setOf(
            "неизвестный альбом", "unknown album", "локальная коллекция", "сингл", "<unknown>"
        )
        private val noiseInBrackets = Regex(
            """\s*[(\[][^)\]]*(official|video|audio|lyrics|lyric|remaster|hq|hd|visualizer|клип|премьера)[^)\]]*[)\]]""",
            RegexOption.IGNORE_CASE
        )
        private val trackNumberPrefix = Regex("""^\d{1,3}\s*[-._)]\s*""")

        fun from(track: TrackEntity): LyricsQuery =
            from(track.title, track.artist, track.album, track.durationMs)

        fun from(rawTitle: String, rawArtist: String, rawAlbum: String, durationMs: Long): LyricsQuery {
            var title = rawTitle.trim()
            var artist = rawArtist.trim().takeUnless { it.lowercase() in unknownArtists }.orEmpty()

            title = title.replace(noiseInBrackets, "").trim()
            title = title.replace(trackNumberPrefix, "").trim()

            // Files named "Artist - Title" without tags.
            if (artist.isEmpty() && title.contains(" - ")) {
                artist = title.substringBefore(" - ").trim()
                title = title.substringAfter(" - ").trim()
            }

            val album = rawAlbum.trim().takeUnless {
                it.isEmpty() || it.lowercase() in placeholderAlbums
            }.orEmpty()

            return LyricsQuery(
                title = title,
                artist = artist,
                album = album,
                durationSec = (durationMs / 1000).toInt()
            )
        }
    }
}
