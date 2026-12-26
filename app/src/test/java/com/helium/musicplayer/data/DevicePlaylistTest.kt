package com.helium.musicplayer.data

import com.helium.musicplayer.core.model.Playlist
import com.helium.musicplayer.core.model.SourceType
import com.helium.musicplayer.core.model.Track
import com.helium.musicplayer.player.HiddenQueue
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.*
import org.junit.Test

class DevicePlaylistTest {
    private val local = Track("local:1", DEVICE, SourceType.LOCAL, "本地", "1", "A", "Artist", "Album",
        streamUrl = "content://music/1", localFilePath = "/Music/a.mp3", durationMs = 9000)
    private val cloud = local.copy(id = "nas:2", sourceId = "nas", sourceName = "NAS", remoteId = "2",
        title = "B", sourceType = SourceType.NAVIDROME, localFilePath = null, streamUrl = "https://host/?token=SECRET",
        coverArtUrl = "https://host/SECRET")
    private val third = local.copy(id = "local:3", remoteId = "3")
    private val mixed = listOf(local, cloud, third)
    private val sources = listOf(DEVICE, "nas")
    private val p = Playlist("local:x", DEVICE, SourceType.LOCAL, "本地歌单", "x", "测试")
    private val row = CollectionRow(p.id, true, Json.encodeToString(p), "", 1)

    @Test fun selectionRespectsFilterAndDisconnection() {
        assertEquals(DEVICE, preferredDestination(DEVICE, sources, emptyList(), "nas"))
        assertEquals("nas", preferredDestination("nas", sources, emptyList()))
        assertEquals(DEVICE, preferredDestination("nas", listOf(DEVICE), emptyList()))
        assertEquals("nas", preferredDestination("all", sources, emptyList(), "nas"))
    }

    @Test fun selectionUsesActualTracks() {
        assertEquals(DEVICE, preferredDestination("nas", sources, mixed))
        assertEquals("nas", preferredDestination(DEVICE, sources, listOf(cloud)))
        assertEquals(DEVICE, preferredDestination("nas", sources, listOf(local)))
        assertEquals(listOf(cloud), mixed.forDestination("nas"))
        assertEquals(mixed, (mixed + cloud).forDestination(DEVICE))
    }

    @Test fun editPreservesOrderAndSummary() {
        val updated = row.updated(mixed + cloud)
        assertEquals(mixed, updated.tracks())
        assertEquals(27000L, updated.playlist().durationMs)
        assertEquals("混合来源", updated.playlist().comment)
        assertEquals(listOf(cloud), updated.updated(listOf(cloud)).tracks())
        assertEquals(0, updated.updated(emptyList()).playlist().songCount)
    }

    @Test fun largePlaylistRoundtrip() {
        val songs = List(3000) { cloud.copy(id = "nas:$it", remoteId = it.toString()) }
        assertEquals(songs, row.updated(songs).tracks())
    }

    @Test fun backupStripsUrlsAndPaths() {
        val file = encodeLists(listOf(row.updated(mixed)))
        assertFalse(file.contains("SECRET"))
        assertFalse(file.contains("/Music/"))
        val restored = decodeLists(file).single()
        assertEquals(mixed.map { it.id }, restored.songs.map { it.id })
        assertTrue(restored.songs.all { it.streamUrl.isBlank() && it.localFilePath == null })
    }

    @Test fun m3uExcludesRemoteTokens() {
        val file = m3u(mixed)
        assertFalse(file.contains("SECRET"))
        assertTrue(file.contains("/Music/a.mp3"))
    }

    @Test fun hiddenEntriesSurviveOfflineEdits() {
        val full = listOf(cloud, local, cloud, third, cloud)
        val gaps = HiddenQueue.from(full) { it != cloud }
        val visible = gaps.visible(full)
        assertEquals(listOf(local, third), visible)
        assertEquals(full, gaps.merge(visible))
        assertEquals(3, gaps.fullIndex(1))
        assertEquals(1, gaps.visibleIndex(3))
        assertEquals(listOf(cloud, third, cloud, local, cloud), gaps.merge(visible.reversed()))
        assertEquals(listOf(cloud, cloud, third, cloud), gaps.remove(0).merge(listOf(third)))
        assertEquals(listOf(cloud, local, cloud, third, third, cloud), gaps.insert(1, 1).merge(listOf(local, third, third)))
    }

    @Test fun entirelyUnavailableQueueIsRecoverable() {
        val gaps = HiddenQueue.from(mixed) { false }
        assertTrue(gaps.visible(mixed).isEmpty())
        assertEquals(mixed, gaps.merge(emptyList()))
    }
}
