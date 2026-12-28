package com.helium.musicplayer.data

import com.helium.musicplayer.core.model.Album
import com.helium.musicplayer.core.model.Artist
import com.helium.musicplayer.core.model.LyricLine
import com.helium.musicplayer.core.model.SourceType
import com.helium.musicplayer.core.model.Track
import com.helium.musicplayer.data.db.PlayHistoryEntity
import com.helium.musicplayer.source.local.LrcParser
import com.helium.musicplayer.ui.components.computeLyricLineProgress
import com.helium.musicplayer.ui.screens.generateRecommendedQueue
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId

class V15OptimizationTest {

    private fun sampleTrack(
        idx: Int,
        artist: String = "Artist $idx",
        album: String = "Album $idx",
        starred: Boolean = false,
        playCount: Int = 0,
        lastPlayedMs: Long? = null
    ) = Track(
        id = "srv:t$idx",
        sourceId = "srv",
        sourceType = SourceType.NAVIDROME,
        sourceName = "Navidrome",
        remoteId = "t$idx",
        title = "Song $idx",
        artist = artist,
        album = album,
        albumId = "al$idx",
        artistId = "ar$idx",
        streamUrl = "https://example.com/$idx",
        isStarred = starred,
        playCount = playCount,
        lastPlayedMs = lastPlayedMs
    )

    @Test
    fun enhancedWordTimedLrcParsesAndInterpolatesAccurately() {
        val raw = "[00:10.00]<00:10.00>你<00:10.50>好<00:11.00>世<00:11.50>界<00:12.00>"
        val parsed = LrcParser.parse(raw)!!
        assertEquals(1, parsed.syncedLines.size)
        val line = parsed.syncedLines.first()
        assertEquals("你好世界", line.text)
        assertEquals(4, line.words.size)

        assertEquals(0f, computeLyricLineProgress(line, 14_000L, 60_000L, 10_000L), 0.01f)
        assertEquals(0.5f, computeLyricLineProgress(line, 14_000L, 60_000L, 11_000L), 0.02f)
        assertEquals(1f, computeLyricLineProgress(line, 14_000L, 60_000L, 12_000L), 0.01f)
    }

    @Test
    fun standardLrcLineProgressInterpolatesSmoothly() {
        val line = LyricLine(timestampMs = 10_000L, text = "Plain synced line")
        assertEquals(0f, computeLyricLineProgress(line, 14_000L, 60_000L, 10_000L), 0.01f)
        assertEquals(0.5f, computeLyricLineProgress(line, 14_000L, 60_000L, 12_000L), 0.01f)
        assertEquals(1f, computeLyricLineProgress(line, 14_000L, 60_000L, 14_500L), 0.01f)
    }

    @Test
    fun recommendationsGenerate20UniqueTracksWithFavoriteBoostAndNoConsecutiveArtist() {
        val now = 1_750_000_000_000L
        val pool = (1..40).map { i ->
            sampleTrack(
                idx = i,
                artist = if (i <= 5) "FavArtist" else "Artist $i",
                album = if (i in 6..8) "FavAlbum" else "Album $i",
                starred = i == 1 || i == 2,
                playCount = if (i in 10..15) 5 else 0
            )
        }
        val favArtists = listOf(
            Artist("srv:ar1", "srv", SourceType.NAVIDROME, "Navidrome", "ar1", "FavArtist", isStarred = true)
        )
        val favAlbums = listOf(
            Album("srv:al6", "srv", SourceType.NAVIDROME, "Navidrome", "al6", "FavAlbum", "Artist 6", isStarred = true)
        )

        val batch0 = generateRecommendedQueue(
            pool = pool,
            starredArtists = favArtists,
            starredAlbums = favAlbums,
            history = emptyList(),
            day = 20_000L,
            batch = 0,
            queueSize = 20,
            nowMs = now
        )
        assertEquals(20, batch0.size)
        assertEquals(20, batch0.map { it.id }.distinct().size)
        for (i in 1 until batch0.size) {
            assertNotEquals("Consecutive duplicate artist at $i", batch0[i - 1].artist, batch0[i].artist)
        }
        // High-weight favorites should be selected into batch 0
        assertTrue(batch0.any { it.id == "srv:t1" || it.id == "srv:t2" })

        // Next batch should minimize overlap with batch0
        val batch1 = generateRecommendedQueue(
            pool = pool,
            starredArtists = favArtists,
            starredAlbums = favAlbums,
            history = emptyList(),
            day = 20_000L,
            batch = 1,
            previousBatchIds = batch0.mapTo(hashSetOf()) { it.id },
            queueSize = 20,
            nowMs = now
        )
        assertEquals(20, batch1.size)
        val overlap = batch1.count { it.id in batch0.map { b -> b.id }.toSet() }
        assertTrue("Expected minimal overlap between batches, got $overlap", overlap <= 4)
    }

    @Test
    fun recommendationsRespectLibrarySmallerThan20() {
        val smallPool = (1..7).map { sampleTrack(it) }
        val result = generateRecommendedQueue(pool = smallPool, day = 100L, batch = 0, queueSize = 20)
        assertEquals(7, result.size)
        assertEquals(7, result.map { it.id }.distinct().size)
    }

    @Test
    fun periodStatsCalendarAndAnnualReportUseRealHistoryOnly() {
        val zone = ZoneId.of("UTC")
        fun epoch(year: Int, month: Int, day: Int, hour: Int): Long =
            LocalDate.of(year, month, day).atTime(hour, 0).atZone(zone).toInstant().toEpochMilli()

        val history = listOf(
            PlayHistoryEntity(1, "s:1", "Track A", "Artist A", "Album A", "al1", "ar1", "s", "Nav", "https://c/1", "k1", epoch(2026, 12, 28, 21), 180_000L),
            PlayHistoryEntity(2, "s:1", "Track A", "Artist A", "Album A", "al1", "ar1", "s", "Nav", "https://c/1", "k1", epoch(2026, 12, 27, 21), 240_000L),
            PlayHistoryEntity(3, "s:2", "Track B", "Artist B", "Album B", "al2", "ar2", "s", "Nav", "https://c/2", "k2", epoch(2026, 12, 26, 9), 180_000L),
            PlayHistoryEntity(4, "s:3", "Track C", "Artist A", "Album C", "al3", "ar1", "s", "Nav", null, null, epoch(2026, 6, 10, 22), 300_000L)
        )

        val nowMs = epoch(2026, 12, 28, 23)
        val todayStats = ListeningStatsEngine.computePeriodStats(history, StatsPeriod.TODAY, nowMs, zone)
        assertEquals(1, todayStats.totalPlays)
        assertEquals(3L, todayStats.totalMinutes)

        val allTime = ListeningStatsEngine.computePeriodStats(history, StatsPeriod.ALL_TIME, nowMs, zone)
        assertEquals(4, allTime.totalPlays)
        assertEquals(15L, allTime.totalMinutes)
        assertEquals("Artist A", allTime.topArtists.first().title)
        assertEquals("Album A", allTime.topAlbums.first().title)

        val decCalendar = ListeningStatsEngine.groupHistoryByDate(history, YearMonth.of(2026, 12), zone)
        assertEquals(3, decCalendar.size)
        assertEquals(1, decCalendar[LocalDate.of(2026, 12, 28)]?.size)

        val annual2026 = ListeningStatsEngine.computeAnnualReport(history, 2026, zone)
        assertEquals(4, annual2026.totalPlays)
        assertEquals(4, annual2026.activeDays)
        assertEquals(3, annual2026.longestStreakDays)
        assertEquals(3, annual2026.monthlyPlays[11]) // December
        assertEquals(1, annual2026.monthlyPlays[5])  // June
        assertEquals("Track A", annual2026.heroTrackTitle)

        // Empty year must not fabricate fake data
        val annual2025 = ListeningStatsEngine.computeAnnualReport(history, 2025, zone)
        assertEquals(0, annual2025.totalPlays)
        assertEquals(0L, annual2025.totalMinutes)
        assertTrue(annual2025.topTracks.isEmpty())
    }
}
