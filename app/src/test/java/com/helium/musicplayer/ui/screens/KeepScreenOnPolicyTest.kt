package com.helium.musicplayer.ui.screens

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class KeepScreenOnPolicyTest {

    @Test
    fun `keeps screen on only when playing on portrait lyrics page without overlays`() {
        assertTrue(
            shouldKeepScreenOnForLyrics(
                isNowPlayingOpen = true,
                isLandscape = false,
                isOnLyricsPage = true,
                isPlaying = true,
                hasLyrics = true,
                hasOverlayOpen = false
            )
        )
    }

    @Test
    fun `allows screen sleep when paused or on cover page or outside now playing`() {
        // Paused on lyrics page -> allow sleep
        assertFalse(
            shouldKeepScreenOnForLyrics(
                isNowPlayingOpen = true,
                isLandscape = false,
                isOnLyricsPage = true,
                isPlaying = false,
                hasLyrics = true,
                hasOverlayOpen = false
            )
        )
        // Cover page (including LYRICS_FIRST / IMMERSIVE) -> allow sleep
        assertFalse(
            shouldKeepScreenOnForLyrics(
                isNowPlayingOpen = true,
                isLandscape = false,
                isOnLyricsPage = false,
                isPlaying = true,
                hasLyrics = true,
                hasOverlayOpen = false
            )
        )
        // Outside NowPlayingScreen (Home / Library / Mine / Settings) -> allow sleep
        assertFalse(
            shouldKeepScreenOnForLyrics(
                isNowPlayingOpen = false,
                isLandscape = false,
                isOnLyricsPage = true,
                isPlaying = true,
                hasLyrics = true,
                hasOverlayOpen = false
            )
        )
        // Landscape split view -> allow sleep
        assertFalse(
            shouldKeepScreenOnForLyrics(
                isNowPlayingOpen = true,
                isLandscape = true,
                isOnLyricsPage = true,
                isPlaying = true,
                hasLyrics = true,
                hasOverlayOpen = false
            )
        )
        // No lyrics available -> allow sleep
        assertFalse(
            shouldKeepScreenOnForLyrics(
                isNowPlayingOpen = true,
                isLandscape = false,
                isOnLyricsPage = true,
                isPlaying = true,
                hasLyrics = false,
                hasOverlayOpen = false
            )
        )
        // Any modal/sheet/dialog open -> allow sleep
        assertFalse(
            shouldKeepScreenOnForLyrics(
                isNowPlayingOpen = true,
                isLandscape = false,
                isOnLyricsPage = true,
                isPlaying = true,
                hasLyrics = true,
                hasOverlayOpen = true
            )
        )
    }
}
