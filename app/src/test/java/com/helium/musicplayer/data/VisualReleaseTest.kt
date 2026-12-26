package com.helium.musicplayer.data

import com.helium.musicplayer.core.model.SourceType
import com.helium.musicplayer.core.model.Track
import com.helium.musicplayer.ui.screens.dailyTracks
import kotlinx.serialization.json.Json
import org.junit.Assert.*
import org.junit.Test

class VisualReleaseTest {
    private val track = Track("local:1", "local", SourceType.LOCAL, "本地", "1", "歌", "歌手", "专辑", streamUrl = "content://song")

    @Test fun oldSettingsKeepClassicAppearance() {
        val prefs = Json.decodeFromString<Visuals>("{}")
        assertEquals(0, prefs.mode)
        assertFalse(prefs.fused || prefs.swipe)
    }

    @Test fun oldRulesStillRequireEveryCondition() {
        val rule = Json.decodeFromString<SmartRule>("""{"name":"旧规则","artist":"歌手","favorites":true}""")
        assertTrue(rule.select(listOf(track), emptyList()).isEmpty())
        assertEquals(listOf(track), rule.copy(matchAny = true).select(listOf(track), emptyList()))
    }

    @Test fun anyModeKeepsExclusionsAndSourceMandatory() {
        val rule = SmartRule("测试", artist = "歌手", source = "local", exclude = "现场", matchAny = true)
        val pool = listOf(track, track.copy(id = "2", title = "现场"), track.copy(id = "3", sourceId = "server"))
        assertEquals(listOf(track), rule.select(pool, emptyList()))
    }

    @Test fun recommendationsAreStableAndRotateBetweenBatches() {
        val pool = (1..6).map { track.copy(id = it.toString(), artist = "歌手$it") }
        fun picks(batch: Int) = dailyTracks(pool + pool, emptyMap(), 123L, batch)
        assertEquals(picks(0), picks(0))
        assertEquals(3, picks(0).size)
        assertEquals(pool.toSet(), (picks(0) + picks(1)).toSet())
    }

    @Test fun sparsePoolNeverInventsSongs() {
        assertTrue(dailyTracks(emptyList(), emptyMap(), 1, 0).isEmpty())
        assertEquals(listOf(track), dailyTracks(listOf(track, track), emptyMap(), 1, 3))
    }
}
