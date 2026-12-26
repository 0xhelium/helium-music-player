package com.helium.musicplayer.data

import com.helium.musicplayer.core.model.*
import com.helium.musicplayer.ui.components.miniLyric
import com.helium.musicplayer.ui.screens.chartIndex
import org.junit.Assert.*
import org.junit.Test

class HomePresentationTest {
    private val track = Track("a:1", "a", SourceType.NAVIDROME, "NAS", "1", "甲 - 月光", "甲", "夜",
        albumId = "n", streamUrl = "url", createdMs = 1L)
    private val album = Album("a:n", "a", SourceType.NAVIDROME, "NAS", "n", "夜", "甲", songCount = 2)

    @Test fun displayTitleOnlyStripsExactArtistPrefix() {
        assertEquals("月光", track.displayTitle)
        assertEquals("甲 - 月光", track.title)
        listOf("甲乙 - 月光", "乙 - 月光", "甲 - ", "甲-乙").forEach {
            assertEquals(it, track.copy(title = it).displayTitle)
        }
    }

    @Test fun creditsDoNotReplaceTheArtistLine() {
        listOf("作词: 某人", "编曲：某人", "Produced by Somebody", "  ").forEach { assertNull(miniLyric(it)) }
        assertEquals("作曲的人", miniLyric("作曲的人"))
    }

    @Test fun groupAlbumsBySourceAndKeepNewestFirst() {
        val recent = track.copy(id = "a:2", remoteId = "2", createdMs = 3L)
        val other = track.copy(id = "b:1", sourceId = "b", createdMs = 2L)
        val result = groupArrivals(listOf(track, other, recent), listOf(album))
        assertEquals(2, result.size)
        assertEquals(album, result.first().album)
        assertEquals(listOf(recent, track), result.first().songs)
        assertEquals(listOf(other), result.last().songs)
    }

    @Test fun titlesWithoutAlbumMetadataStaySeparate() {
        val single = track.copy(albumId = null, album = "未知专辑")
        assertEquals(2, groupArrivals(listOf(single, single.copy(id = "a:2")), emptyList()).size)
    }

    @Test fun missingAlbumIdUsesUniqueArtistAndTitle() {
        val unlinked = track.copy(albumId = null)
        assertEquals(album, groupArrivals(listOf(unlinked), listOf(album)).single().album)
        assertEquals(listOf(album), groupArrivals(emptyList(), listOf(album)).map { it.album })
    }

    @Test fun chartSelectionClampsAtBothEdges() {
        assertEquals(0, chartIndex(-4f, 300, 7))
        assertEquals(3, chartIndex(150f, 300, 7))
        assertEquals(29, chartIndex(302f, 300, 30))
        assertEquals(0, chartIndex(20f, 0, 1))
    }
}
