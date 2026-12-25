package com.example.ui.components

import org.junit.Assert.assertEquals
import org.junit.Test

class FormatUtilsTest {

    @Test
    fun `track count uses the right Russian plural`() {
        val expected = mapOf(
            0 to "0 треков",
            1 to "1 трек",
            2 to "2 трека",
            5 to "5 треков",
            11 to "11 треков",
            14 to "14 треков",
            21 to "21 трек",
            104 to "104 трека",
            112 to "112 треков"
        )
        expected.forEach { (count, text) -> assertEquals(text, pluralTracks(count)) }
    }

    @Test
    fun `total duration switches to hours after an hour`() {
        assertEquals("59 мин", formatTotalDuration(59 * 60_000L))
        assertEquals("3 ч 05 мин", formatTotalDuration((3 * 60 + 5) * 60_000L))
    }
}
