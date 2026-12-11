package com.example.data.online

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

// Robolectric provides a real org.json implementation for JVM tests.
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class JamendoApiTest {

    private val sample = """
        {
          "headers": {"status": "success", "code": 0, "results_count": 2},
          "results": [
            {
              "id": "1848357",
              "name": "mañana será tarde",
              "duration": 272,
              "artist_name": "fankel",
              "album_name": "",
              "image": "https://usercontent.jamendo.com?type=album&id=368084&width=300&trackid=1848357",
              "audio": "https://prod-1.storage.jamendo.com/?trackid=1848357&format=mp32&from=app-test",
              "audiodownload": "https://prod-1.storage.jamendo.com/download/track/1848357/mp32/",
              "audiodownload_allowed": true,
              "license_ccurl": "http://creativecommons.org/licenses/by-nc-nd/3.0/"
            },
            {
              "id": "1880336",
              "name": "No download",
              "duration": 100,
              "artist_name": "someone",
              "album_name": "Album",
              "image": "",
              "audio": "https://prod-1.storage.jamendo.com/?trackid=1880336&format=mp32&from=app-test",
              "audiodownload": "",
              "audiodownload_allowed": false
            },
            { "id": "1", "name": "No stream", "audio": "" }
          ]
        }
    """.trimIndent()

    @Test
    fun parsesTracksAndSkipsOnesWithoutStream() {
        val tracks = JamendoApi.parseTracks(sample)
        assertEquals(2, tracks.size)
        val first = tracks[0]
        assertEquals("1848357", first.remoteId)
        assertEquals("fankel", first.artist)
        assertEquals("Сингл", first.album)
        assertEquals(272, first.durationSec)
        assertTrue(first.downloadAllowed)
    }

    @Test
    fun entityHidesDownloadUrlWhenNotAllowed() {
        val tracks = JamendoApi.parseTracks(sample)
        val allowed = tracks[0].toEntity()
        val blocked = tracks[1].toEntity()
        assertTrue(allowed.isOnline)
        assertEquals(272_000L, allowed.durationMs)
        assertEquals(tracks[0].streamUrl, allowed.uriString)
        assertTrue(allowed.downloadUrl.isNotEmpty())
        assertEquals("", blocked.downloadUrl)
        assertEquals(null, blocked.artworkUrl)
    }

    @Test(expected = JamendoException::class)
    fun failedStatusThrows() {
        JamendoApi.parseTracks("""{"headers":{"status":"failed","error_message":"Invalid client id"},"results":[]}""")
    }

    @Test
    fun buildsSearchUrl() {
        val url = JamendoApi.buildTracksUrl("abc", OnlineCatalogRequest.Search("daft punk"), offset = 30, limit = 30)
        assertTrue(url.startsWith("https://api.jamendo.com/v3.0/tracks/?"))
        assertTrue(url.contains("client_id=abc"))
        assertTrue(url.contains("search=daft+punk"))
        assertTrue(url.contains("offset=30"))
        assertFalse(url.contains("tags="))
    }

    @Test
    fun buildsGenreUrl() {
        val url = JamendoApi.buildTracksUrl("abc", OnlineCatalogRequest.Genre("rock"), offset = 0, limit = 30)
        assertTrue(url.contains("tags=rock"))
        assertTrue(url.contains("order=popularity_month"))
    }
}
