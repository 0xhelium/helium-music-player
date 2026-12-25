package com.helium.musicplayer.source.navidrome

import com.helium.musicplayer.core.model.ServerConfig
import com.helium.musicplayer.data.LibraryRepository
import com.helium.musicplayer.ui.components.alphabetIndex
import kotlinx.coroutines.runBlocking
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.Dispatcher
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okhttp3.mockwebserver.RecordedRequest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class NavidromePagingTest {
    @Test fun shortSecondPageContinuesAt601() = verifyPages(641, false, listOf(0, 500, 601))
    @Test fun shortFirstPageDoesNotSkipRows() = verifyPages(641, false, listOf(0, 460, 561), firstSize = 460)
    @Test fun missingSearchResultsAreRepairedFromNativeLibrary() = verifyPages(601, true, listOf(0, 500, 601))
    @Test fun duplicatePageDoesNotLoopOrInventSongs() = verifyPages(601, false, listOf(0, 500, 601), duplicate = true)

    private fun verifyPages(
        searchTotal: Int, repair: Boolean, expectedOffsets: List<Int>,
        firstSize: Int = 500, duplicate: Boolean = false
    ) = runBlocking {
        val offsets = java.util.Collections.synchronizedList(mutableListOf<Int>())
        MockWebServer().use { server ->
            server.dispatcher = object : Dispatcher() {
                override fun dispatch(request: RecordedRequest): MockResponse {
                    val url = request.requestUrl!!
                    val path = url.encodedPath
                    if (path == "/auth/login") return MockResponse().setBody("""{"token":"test"}""")
                    if (path.startsWith("/api/")) {
                        val songs = path == "/api/song"
                        val start = url.queryParameter("_start")!!.toInt()
                        val end = url.queryParameter("_end")!!.toInt()
                        val rows = if (songs && repair && end > 1) {
                            (start until minOf(end, 641)).joinToString(",") { """{"id":"$it","title":"song$it","duration":120.5,"starred":false}""" }
                        } else ""
                        return MockResponse().addHeader("X-Total-Count", if (songs) 641 else 1).setBody("[$rows]")
                    }
                    val field = if ("search3" in path) {
                        val offset = url.queryParameter("songOffset")!!.toInt()
                        offsets.add(offset)
                        val start = if (duplicate && offset == 601) 500 else offset
                        val size = if (offset == 0) firstSize else 101
                        val songs = (start until minOf(searchTotal, start + size)).joinToString(",") { """{"id":"$it","title":"song$it"}""" }
                        ""","searchResult3":{"song":[$songs]}"""
                    } else ""
                    return MockResponse().setBody("""{"subsonic-response":{"status":"ok"$field}}""")
                }
            }
            server.start()
            val config = ServerConfig(id = "nd", name = "NAS", baseUrl = server.url("/").toString(), username = "u", password = "p")
            val client = OkHttpClient()
            val repo = LibraryRepository(NavidromeMusicSource(config, client), client)
            val servers = listOf(config)
            val snapshot = repo.loadLibrary(servers, false, config.id)
            val tracks = snapshot.tracks.toMutableList()
            var next = snapshot.trackOffsetsBySource
            val errors = mutableListOf<String>()
            while (next.isNotEmpty()) {
                check(offsets.size < 5)
                val page = repo.loadMoreTracks(servers, false, config.id, 0, next, snapshot.trackTotalsBySource, tracks)
                next = page.nextOffsetsBySource
                tracks.addAll(page.items)
                errors.addAll(page.errors)
            }
            assertEquals(expectedOffsets, offsets)
            val total = if (repair) 641 else searchTotal
            assertEquals(total, tracks.size)
            assertEquals((0 until total).map { "nd:$it" }.toSet(), tracks.map { it.id }.toSet())
            assertEquals(total < 641, errors.isNotEmpty())
            if (repair) assertEquals(120000L, tracks.last().durationMs)
        }
    }

    @Test fun indexGestureClampsBothEndsAndTracksTheFinger() {
        assertEquals(0, alphabetIndex(-10f, 270, 27))
        assertEquals(12, alphabetIndex(125f, 270, 27))
        assertEquals(26, alphabetIndex(280f, 270, 27))
        assertTrue(alphabetIndex(90f, 100, 4) > alphabetIndex(30f, 100, 4))
    }
}
