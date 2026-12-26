package com.helium.musicplayer.data.metadata

import java.io.File
import java.util.zip.GZIPInputStream
import org.junit.Assert.*
import org.junit.Test

class DisplayAndMatchTest {
    @Test fun bundledDictionariesWorkInBothDirections() {
        for ((prefix,input,expected) in listOf(Triple("TS","音樂與專輯","音乐与专辑"),Triple("ST","音乐与专辑","音樂與專輯"))) {
            val mode = if (prefix == "TS") 1 else 2
            val dict = ChineseDisplay.load(mode) { File("src/main/assets/$it").inputStream() }
            assertEquals("[00:01.50]$expected",dict.convert("[00:01.50]$input"))
        }
    }

    @Test fun androidMergedAssetsHaveNoGzipSuffix() {
        for ((mode, input, expected) in listOf(Triple(1,"音樂與專輯","音乐与专辑"), Triple(2,"音乐与专辑","音樂與專輯"))) {
            val dict = ChineseDisplay.load(mode) { path ->
                assertFalse(path.endsWith(".gz"))
                GZIPInputStream(File("src/main/assets/$path.gz").inputStream())
            }
            assertEquals(expected, dict.convert(input))
        }
    }

    @Test fun missingOrDamagedAssetsPreserveOriginalText() {
        val text = "[00:01.50]音樂"
        val missing = ChineseDisplay.load(1) { throw java.io.FileNotFoundException(it) }
        val broken = ChineseDisplay.load(1) { path ->
            if (!path.endsWith(".gz")) throw java.io.FileNotFoundException(path)
            "broken".byteInputStream()
        }
        assertEquals(text, missing.convert(text))
        assertEquals(text, broken.convert(text))
    }

    @Test fun manualSearchHonorsOrderAndDoesNotStopAfterEightImages() = kotlinx.coroutines.runBlocking {
        val server = okhttp3.mockwebserver.MockWebServer()
        server.start()
        try {
            for (region in listOf("hk","tw")) {
                val results = (1..9).joinToString(",") { """{"trackName":"song","artistName":"artist","artworkUrl100":"https://example.org/$region/$it.jpg"}""" }
                server.enqueue(okhttp3.mockwebserver.MockResponse().setBody("""{"results":[$results]}"""))
            }
            val service = MetadataEnrichmentService(okhttp3.OkHttpClient(), itunesBaseUrl=server.url("/").toString().trimEnd('/'))
            val prefs = com.helium.musicplayer.data.AppPreferences(enrichUseMusicBrainz=false,
                visuals=com.helium.musicplayer.data.Visuals(regions="hk,tw,hk"))
            assertEquals(18,service.searchCoverCandidates("song","artist",prefs).size)
            assertEquals("hk",server.takeRequest().requestUrl?.queryParameter("country"))
            assertEquals("tw",server.takeRequest().requestUrl?.queryParameter("country"))
            assertTrue(service.searchCoverCandidates("song","artist",prefs.copy(offlineModeEnabled=true)).isEmpty())
            assertEquals(2,server.requestCount)
        } finally { server.shutdown() }
    }

    @Test fun longestPhraseWins() {
        val dict = ChineseDisplay(sequenceOf("後\t后","皇後\t皇后", "後臺\t后台"))
        assertEquals("后台",dict.convert("後臺"))
    }

    @Test fun rejectOtherVersionsAndDifferentPerformers() {
        fun match(title: String="song", artist: String="artist", duration: Long=220000L) =
            matchScore("song","artist","album",220000L,title,artist,"album",duration)
        assertEquals(100,match())
        assertEquals(0,match(title="songlive"))
        assertEquals(0,match(artist="other"))
        assertEquals(0,match(duration=240000L))
    }
}
