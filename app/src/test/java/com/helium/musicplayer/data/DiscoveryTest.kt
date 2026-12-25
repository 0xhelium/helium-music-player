package com.helium.musicplayer.data

import com.helium.musicplayer.core.model.SourceType
import com.helium.musicplayer.core.model.Track
import com.helium.musicplayer.data.db.PlayHistoryEntity
import com.helium.musicplayer.player.offlineQueue
import org.junit.Assert.*
import org.junit.Test
import java.io.ByteArrayOutputStream

class DiscoveryTest {
    private val song = Track("a", "nas", SourceType.NAVIDROME, "NAS", "1", "月光", "甲", "夜",
        durationMs = 200000, genre = "Jazz", streamUrl = "remote")
    private val local = song.copy(id = "b", sourceType = SourceType.LOCAL, sourceId = "local")
    private val played = PlayHistoryEntity(1, "a", "月光", "甲", "夜", null, null,
        "nas", "NAS", "secret-url", "secret-key", 1000, 900)

    @Test fun mergeOnlyMatchingRecordingsAndPreferLocal() {
        val live = song.copy(id = "c", title = "月光 (Live)")
        assertEquals(listOf(local, live), Discovery.aggregate(listOf(song, local, live)))
        assertEquals(2, Discovery.aggregate(listOf(song, song.copy(id = "d"))).size)
        assertEquals(2, Discovery.aggregate(listOf(song, local.copy(durationMs = 0))).size)
    }

    @Test fun combineSmartRulesWithHistory() {
        val rule = SmartRule("夜", artist = "甲", genre = "jazz", unheard = true)
        val tracks = listOf(song, local, song.copy(id = "c", genre = "pop"))
        assertEquals(listOf(local), rule.select(tracks, listOf(played)))
        assertTrue(rule.copy(favorites = true).select(tracks, emptyList()).isEmpty())
        assertEquals(listOf(song), SmartRule("冷落", dormantDays = 60)
            .select(tracks, listOf(played), 61 * 86400000L))
    }

    @Test fun roamWithoutRepeatingRecordings() {
        val tracks = (1..40).map { song.copy(id = it.toString(), artist = "artist$it") }
        val mix = Discovery.roam(tracks, emptyList(), 35)
        assertEquals(35, mix.map { it.id }.distinct().size)
    }

    @Test fun rediscoverOnlyUnheardSongsFromStartedAlbums() {
        val missed = song.copy(id = "d", title = "星空")
        val untouched = song.copy(id = "e", album = "另一张")
        val buckets = ListeningStatsEngine.computeRediscoveryBuckets(listOf(song, missed, untouched), listOf(played))
        assertEquals(listOf(missed), buckets.missedAlbums)
    }

    @Test fun offlineSelectionKeepsDuplicatePosition() {
        val queue = listOf(song, local, song, local)
        assertEquals(listOf(local, local) to 1, offlineQueue(queue, 3) { it == local })
        assertNull(offlineQueue(queue, 0) { it == local })
    }

    @Test fun cancelledAndPausedDownloadsStayStopped() {
        assertFalse(canStartQueued(null))
        assertFalse(canStartQueued(OfflineDownloadStatus.PAUSED))
        assertFalse(canStartQueued(OfflineDownloadStatus.FAILED))
        assertTrue(canStartQueued(OfflineDownloadStatus.QUEUED))
    }

    @Test fun archiveStripsSecretsAndRejectsTruncation() {
        val output = ByteArrayOutputStream()
        HistoryArchive.write(output, listOf(played))
        val bytes = output.toByteArray()
        assertFalse(bytes.decodeToString().contains("secret"))
        assertEquals(played.copy(id = 0, coverArtUrl = null, coverArtKey = null),
            HistoryArchive.read(bytes.inputStream()).single())
        assertTrue(runCatching { HistoryArchive.read(bytes.copyOf(bytes.size - 6).inputStream()) }.isFailure)
    }
}
