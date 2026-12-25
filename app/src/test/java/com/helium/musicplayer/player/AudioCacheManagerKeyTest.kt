package com.helium.musicplayer.player

import com.helium.musicplayer.core.model.SourceType
import com.helium.musicplayer.core.model.Track
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AudioCacheManagerKeyTest {

    private fun sampleTrack(streamUrl: String, offlinePath: String? = null) = Track(
        id = "nav:123",
        sourceId = "nav",
        sourceType = SourceType.NAVIDROME,
        sourceName = "Navidrome",
        remoteId = "123",
        title = "Seven Miles",
        artist = "Jay",
        album = "Common Jasmin Orange",
        streamUrl = streamUrl,
        offlineFilePath = offlinePath
    )

    @Test
    fun cacheKeyIsolatesWifiRawFromCellularTranscoded() {
        val rawTrack = sampleTrack("https://music.example.com/rest/stream?id=123&format=raw")
        val opusTrack = sampleTrack("https://music.example.com/rest/stream?id=123&maxBitRate=192&format=opus")

        val rawKey = AudioCacheManager.buildCacheKey(rawTrack)
        val opusKey = AudioCacheManager.buildCacheKey(opusTrack)

        assertEquals("nav:123:raw:0", rawKey)
        assertEquals("nav:123:opus:192", opusKey)
        assertNotEquals(rawKey, opusKey)
    }

    @Test
    fun offlineOrLocalTrackUsesTrackId() {
        val downloaded = sampleTrack(
            streamUrl = "https://music.example.com/rest/stream?id=123&format=raw",
            offlinePath = "/storage/emulated/0/offline/123.flac"
        )
        assertEquals("nav:123", AudioCacheManager.buildCacheKey(downloaded))
    }

    @Test
    fun detectsTranscodedVsRawStreams() {
        assertFalse(AudioCacheManager.isTranscodedStream("https://music.example.com/rest/stream?id=123&format=raw"))
        assertFalse(AudioCacheManager.isTranscodedStream("https://music.example.com/rest/stream?id=123"))
        assertTrue(AudioCacheManager.isTranscodedStream("https://music.example.com/rest/stream?id=123&maxBitRate=192&format=opus"))
        assertTrue(AudioCacheManager.isTranscodedStream("https://music.example.com/rest/stream?id=123&format=mp3"))
    }
}
