package com.helium.musicplayer.data

import com.helium.musicplayer.core.model.*
import com.helium.musicplayer.data.db.PlayHistoryEntity
import com.helium.musicplayer.ui.screens.artistSongs
import kotlinx.serialization.json.Json
import org.junit.Assert.*
import org.junit.Test

class PlayerRefinementsTest {
    private val nd = SourceType.NAVIDROME
    private val singer = Artist("nd:p", "nd", nd, "NAS", "p", "甲")
    private val album = Album("nd:a", "nd", nd, "NAS", "a", "夜", "甲")
    private val song = Track("nd:1", "nd", nd, "NAS", "1", "月光", "甲", "夜",
        albumId = "a", artistId = "p", year = 2001, genre = "Jazz", suffix = "flac",
        streamUrl = "url", coverArtKey = "album", isStarred = true)

    @Test fun sameNameDoesNotMixArtistsOrServers() {
        val tracks = listOf(song, song.copy(artistId = "q"), song.copy(sourceId = "other"))
        assertEquals(listOf(song), artistSongs(singer, null, tracks, emptyList()))
    }

    @Test fun selectedAlbumUsesTrackOrderAndCurrentArtwork() {
        val first = song.copy(id = "nd:2", remoteId = "2", trackNumber = 1)
        val updated = song.withCover("new")
        val tracks = listOf(updated, first, song.copy(id = "nd:3", remoteId = "3", albumId = "b"))
        assertEquals(listOf(first, updated), artistSongs(singer, album, tracks, emptyList()))
        assertEquals(listOf(updated), artistSongs(singer, album, tracks, listOf(song, song)))
    }

    @Test fun changedCoverInvalidatesSharedAlbumKey() {
        val first = song.withCover("one")
        val second = first.withCover("two")
        assertNotEquals(song.coverArtKey, first.coverArtKey)
        assertNotEquals(first.coverArtKey, second.coverArtKey)
        assertSame(second, second.withCover("two"))
        assertEquals("two", second.coverArtUrl)
    }

    @Test fun oldRulesStillDecode() {
        val old = Json.decodeFromString(SmartRule.serializer(), """{"name":"喜欢","favorites":true}""")
        assertEquals(listOf(song), old.select(listOf(song, song.copy(isStarred = false)), emptyList()))
    }

    @Test fun combinedFiltersSurviveRoundTrip() {
        val rule = SmartRule("夜晚", artist = "乙，甲", title = "月", album = "夜", genre = "jazz",
            exclude = "live,翻唱", yearFrom = 2000, yearTo = 2010, lossless = true, offlineOnly = true,
            order = SmartOrder.YEAR, limit = 1)
        assertEquals(rule, Json.decodeFromString(SmartRule.serializer(), Json.encodeToString(SmartRule.serializer(), rule)))
        val local = song.copy(offlineFilePath = "/music/song.flac")
        val tracks = listOf(song, local.copy(year = null), local.copy(year = 2005, title = "月光 Live"),
            local.copy(suffix = "mp3"), local.copy(year = 2000), local)
        assertEquals(listOf(local), rule.copy(limit = 0).select(tracks, emptyList()).take(1))
        assertEquals(2, rule.copy(limit = 0).select(tracks, emptyList()).size)
        assertEquals(listOf(local), rule.select(tracks, emptyList()))
    }

    @Test fun playCountsDoNotDoubleCountServerHistory() {
        val event = PlayHistoryEntity(0, song.id, "月光", "甲", "夜", "a", "p", "nd", "NAS", null, null, 10, 10)
        val track = song.copy(playCount = 1)
        val rule = SmartRule("常听", minPlays = 2)
        assertTrue(rule.select(listOf(track), listOf(event)).isEmpty())
        assertEquals(listOf(track), rule.select(listOf(track), listOf(event, event)))
    }
}
