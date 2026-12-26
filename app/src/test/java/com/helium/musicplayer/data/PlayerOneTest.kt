package com.helium.musicplayer.data

import com.helium.musicplayer.core.model.SourceType
import com.helium.musicplayer.core.model.Track
import com.helium.musicplayer.ui.screens.queueDropIndex
import com.helium.musicplayer.update.SemVerComparator
import org.junit.Assert.*
import org.junit.Test

class PlayerOneTest {
    @Test fun twoPartReleaseCanUpgradeAndDoesNotRepeat() {
        assertTrue(SemVerComparator.isNewer("v1.0", "0.12.0"))
        assertFalse(SemVerComparator.isNewer("v1.0", "1.0"))
        assertFalse(SemVerComparator.isNewer("v1.0.0", "1.0"))
        assertTrue(SemVerComparator.isNewer("v1.0.1", "1.0"))
    }

    @Test fun queueDragRespectsItemBounds() {
        assertEquals(0, queueDropIndex(2, -900f, 60, 35))
        assertEquals(34, queueDropIndex(32, 900f, 60, 35))
        assertEquals(0, queueDropIndex(0, 100f, 60, 1))
    }

    @Test fun queueDragUsesRowHeightAndDirection() {
        assertEquals(5, queueDropIndex(5, 20f, 60, 35))
        assertEquals(2, queueDropIndex(5, -181f, 60, 35))
        assertEquals(7, queueDropIndex(5, 121f, 60, 35))
    }

    @Test fun mp3WithSampleDepthIsNotLossless() {
        val mp3 = Track("a", "nd", SourceType.NAVIDROME, "NAS", "a", "歌", "歌手", "专辑",
            bitDepth = 16, suffix = "mp3", streamUrl = "url")
        val flac = mp3.copy(suffix = "FLAC")
        assertFalse(mp3.isLosslessFormat)
        assertTrue(flac.isLosslessFormat)
        assertEquals(listOf(flac), SmartRule("无损", lossless = true).select(listOf(mp3, flac), emptyList()))
    }
}
