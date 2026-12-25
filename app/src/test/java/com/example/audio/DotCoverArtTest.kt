package com.example.audio

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DotCoverArtTest {

    @Test
    fun `the same track always gets the same pattern`() {
        assertArrayEquals(DotCoverArt.pattern("Луна", "Sonora"), DotCoverArt.pattern("Луна", "Sonora"), 0f)
        assertFalse(DotCoverArt.pattern("Луна", "Sonora").contentEquals(DotCoverArt.pattern("Солнце", "Sonora")))
    }

    @Test
    fun `a dark cover is stretched to visible dots`() {
        val dark = FloatArray(1600) { 0.02f + 0.1f * (it / 1600f) }
        val stretched = DotCoverArt.stretchContrast(dark)
        assertTrue(stretched.max() == 1f)
        assertTrue(stretched.min() == 0f)
    }

    @Test
    fun `a flat cover does not break the contrast`() {
        assertTrue(DotCoverArt.stretchContrast(FloatArray(1600) { 0.5f }).all { it in 0f..1f })
    }
}
