package com.helium.musicplayer.data.metadata

import com.helium.musicplayer.core.model.Album
import com.helium.musicplayer.core.model.SourceType
import com.helium.musicplayer.data.AppPreferences
import kotlinx.coroutines.runBlocking
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.Assert.*
import org.junit.Test

class AlbumInfoTest {
    private val album = Album("1", "local", SourceType.LOCAL, "本地", "1", "测试集", "甲歌手", year = 2022)

    private fun service(server: MockWebServer): MetadataEnrichmentService {
        val base = server.url("/").toString().trimEnd('/')
        return MetadataEnrichmentService(OkHttpClient(), musicBrainzBaseUrl = base, zhWikiBaseUrl = base)
    }

    @Test fun matchesArtistAndYearBeforeCombiningSources() = runBlocking {
        MockWebServer().use { server ->
            server.enqueue(MockResponse().setBody("""{"releases":[
                {"title":"测试集","artist-credit":[{"name":"乙歌手"}],"date":"2022"},
                {"title":"测试集","artist-credit":[{"name":"甲歌手"}],"date":"2023"},
                {"title":"测试集","artist-credit":[{"name":"甲歌手"}],"date":"2022-03-10",
                 "label-info":[{"label":{"name":"甲厂牌"}}],"release-group":{"primary-type":"Single"}}
            ]}"""))
            server.enqueue(MockResponse().setBody("""{"title":"测试集 (专辑)","extract":"《测试集》是甲歌手的单曲。"}"""))
            val result = service(server).albumInfo(album, AppPreferences())
            assertEquals("2022-03-10", result?.date)
            assertEquals("甲厂牌", result?.label)
            assertEquals("单曲", result?.type)
            assertEquals("《测试集》是甲歌手的单曲。", result?.description)
            assertEquals(2, server.requestCount)
        }
    }

    @Test fun offlineOrDisabledNeverRequestsEvenOnRefresh() = runBlocking {
        MockWebServer().use { server ->
            val client = service(server)
            assertNull(client.albumInfo(album, AppPreferences(offlineModeEnabled = true), true))
            assertNull(client.albumInfo(album, AppPreferences(metadataEnrichEnabled = false)))
            assertEquals(0, server.requestCount)
        }
    }

    @Test fun rejectsUnrelatedWikiAndMalformedResponse() = runBlocking {
        MockWebServer().use { server ->
            server.enqueue(MockResponse().setBody("""{"title":"测试集","extract":"《测试集》是乙歌手的专辑。"}"""))
            server.enqueue(MockResponse().setBody("invalid"))
            assertNull(service(server).albumInfo(album, AppPreferences(enrichUseMusicBrainz = false)))
            assertEquals(2, server.requestCount)
        }
    }
}
