package com.helium.musicplayer.ui.components

import com.helium.musicplayer.core.model.LyricLine
import com.helium.musicplayer.data.AppPreferences
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LyricBilingualModeTest {

    @Test
    fun `both mode returns original and translation`() {
        val line = LyricLine(timestampMs = 1000L, text = "Hello world", secondaryText = "你好世界")
        assertEquals("Hello world", line.primaryTextForMode(LYRIC_BILINGUAL_BOTH))
        assertEquals("你好世界", line.secondaryTextForMode(LYRIC_BILINGUAL_BOTH))
    }

    @Test
    fun `original only mode hides translation for cover and preview`() {
        val line = LyricLine(timestampMs = 1000L, text = "Hello world", secondaryText = "你好世界")
        assertEquals("Hello world", line.primaryTextForMode(LYRIC_BILINGUAL_ORIGINAL_ONLY))
        assertNull(line.secondaryTextForMode(LYRIC_BILINGUAL_ORIGINAL_ONLY))
    }

    @Test
    fun `translation only mode promotes translation and falls back to original when blank`() {
        val bilingual = LyricLine(timestampMs = 1000L, text = "Hello world", secondaryText = "你好世界")
        assertEquals("你好世界", bilingual.primaryTextForMode(LYRIC_BILINGUAL_TRANSLATION_ONLY))
        assertNull(bilingual.secondaryTextForMode(LYRIC_BILINGUAL_TRANSLATION_ONLY))

        val mono = LyricLine(timestampMs = 2000L, text = "Instrumental", secondaryText = "   ")
        assertEquals("Instrumental", mono.primaryTextForMode(LYRIC_BILINGUAL_TRANSLATION_ONLY))
        assertNull(mono.secondaryTextForMode(LYRIC_BILINGUAL_TRANSLATION_ONLY))
    }

    @Test
    fun `defaults for persisted lyric bilingual mode and pull refresh min duration`() {
        assertEquals(LYRIC_BILINGUAL_BOTH, AppPreferences().lyricBilingualMode)
        assertTrue(MIN_PULL_REFRESH_DISPLAY_MS >= 600L)
    }
}
