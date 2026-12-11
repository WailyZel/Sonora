package com.example.data.lyrics

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LrcParserTest {

    @Test
    fun parsesBasicLines() {
        val lines = LrcParser.parse(
            """
            [ar:Artist]
            [ti:Title]
            [00:12.34]First line
            [00:15.5]Second line
            [01:02.123]Third line
            """.trimIndent()
        )
        assertEquals(
            listOf(
                LyricLine(12_340, "First line"),
                LyricLine(15_500, "Second line"),
                LyricLine(62_123, "Third line")
            ),
            lines
        )
    }

    @Test
    fun expandsRepeatedTimestampsAndSorts() {
        val lines = LrcParser.parse("[00:30.00][00:10.00]Chorus\n[00:20.00]Verse")
        assertEquals(listOf(10_000L, 20_000L, 30_000L), lines.map { it.timeMs })
        assertEquals(listOf("Chorus", "Verse", "Chorus"), lines.map { it.text })
    }

    @Test
    fun appliesOffset() {
        val lines = LrcParser.parse("[offset:+500]\n[00:01.00]Hi")
        assertEquals(500L, lines.single().timeMs)
    }

    @Test
    fun keepsEmptyLinesAsPauses() {
        val lines = LrcParser.parse("[00:01.00]Hi\n[00:05.00]")
        assertEquals("", lines[1].text)
    }

    @Test
    fun emptyInputGivesNoLines() {
        assertTrue(LrcParser.parse(null).isEmpty())
        assertTrue(LrcParser.parse("plain text without tags").isEmpty())
    }

    @Test
    fun findsActiveLine() {
        val lines = listOf(LyricLine(1_000, "a"), LyricLine(2_000, "b"), LyricLine(3_000, "c"))
        assertEquals(-1, LrcParser.activeLineIndex(lines, 500))
        assertEquals(0, LrcParser.activeLineIndex(lines, 1_000))
        assertEquals(1, LrcParser.activeLineIndex(lines, 2_999))
        assertEquals(2, LrcParser.activeLineIndex(lines, 10_000))
        assertEquals(-1, LrcParser.activeLineIndex(emptyList(), 10_000))
    }
}

class LyricsQueryTest {

    @Test
    fun splitsArtistFromFileNameWhenTagsMissing() {
        val q = LyricsQuery.from("03 - Daft Punk - One More Time", "Неизвестный исполнитель", "Локальная коллекция", 320_500)
        assertEquals("Daft Punk", q.artist)
        assertEquals("One More Time", q.title)
        assertEquals("", q.album)
        assertEquals(320, q.durationSec)
    }

    @Test
    fun removesVideoNoiseFromTitle() {
        val q = LyricsQuery.from("Song (Official Music Video)", "Artist", "Album", 0)
        assertEquals("Song", q.title)
        assertEquals("Artist", q.artist)
        assertEquals("Album", q.album)
    }

    @Test
    fun keepsMeaningfulBrackets() {
        val q = LyricsQuery.from("Song (feat. Someone)", "Artist", "", 0)
        assertEquals("Song (feat. Someone)", q.title)
    }
}
