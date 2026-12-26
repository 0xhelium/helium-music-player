package com.helium.musicplayer.data

import com.helium.musicplayer.core.model.SourceType
import com.helium.musicplayer.core.model.Track
import com.helium.musicplayer.data.db.PlayHistoryEntity
import kotlinx.serialization.Serializable

enum class SmartOrder(val label: String) {
    RANDOM("随机"), NEWEST("最近入库"), YEAR("发行年降序"), PLAYS("播放最多"), TITLE("歌名")
}

@Serializable
data class SmartRule(
    val name: String,
    val artist: String = "",
    val genre: String = "",
    val favorites: Boolean = false,
    val unheard: Boolean = false,
    val dormantDays: Int = 0,
    val title: String = "",
    val album: String = "",
    val exclude: String = "",
    val yearFrom: Int = 0,
    val yearTo: Int = 0,
    val minPlays: Int = 0,
    val offlineOnly: Boolean = false,
    val lossless: Boolean = false,
    val order: SmartOrder = SmartOrder.RANDOM,
    val limit: Int = 0,
    val matchAny: Boolean = false,
    val source: String = ""
) {
    val needsHistory get() = unheard || dormantDays > 0 || minPlays > 0 || order == SmartOrder.PLAYS

    val rangeValid get() = yearFrom == 0 || yearTo == 0 || yearFrom <= yearTo

    private fun String.terms() = split(',', '，').map { it.trim() }.filter { it.isNotEmpty() }

    private fun String.matchesAny(terms: List<String>) =
        terms.isEmpty() || terms.any { contains(it, ignoreCase = true) }

    fun select(tracks: List<Track>, history: List<PlayHistoryEntity>, now: Long = System.currentTimeMillis()): List<Track> {
        val last = hashMapOf<String, Long>()
        val counts = hashMapOf<String, Int>()
        for (event in history) {
            last[event.trackId] = maxOf(last[event.trackId] ?: 0, event.playedAtMs)
            counts[event.trackId] = (counts[event.trackId] ?: 0) + 1
        }
        fun plays(t: Track) = maxOf(t.playCount, counts[t.id] ?: 0)
        val artists = artist.terms()
        val genres = genre.terms()
        val titles = title.terms()
        val albums = album.terms()
        val excluded = exclude.terms()
        val matches = tracks.filter { song ->
            val played = maxOf(last[song.id] ?: 0, song.lastPlayedMs ?: 0)
            if (excluded.isNotEmpty() && "${song.title} ${song.artist} ${song.album}".matchesAny(excluded)) return@filter false
            if (source.isNotBlank() && source != song.sourceId) return@filter false
            val conditions = buildList {
                if (favorites) add(song.isStarred)
                if (offlineOnly) add(song.isDownloadedOffline || song.sourceType == SourceType.LOCAL)
                if (lossless) add(song.isLosslessFormat)
                if (yearFrom > 0 || yearTo > 0) add(song.year != null && song.year >= yearFrom && (yearTo == 0 || song.year <= yearTo))
                if (minPlays > 0) add(plays(song) >= minPlays)
                if (unheard) add(played == 0L && plays(song) == 0)
                if (dormantDays > 0) add(played in 1L..(now - dormantDays * 86_400_000L))
                if (artists.isNotEmpty()) add(song.artist.matchesAny(artists))
                if (genres.isNotEmpty()) add(song.genre.orEmpty().matchesAny(genres))
                if (titles.isNotEmpty()) add(song.title.matchesAny(titles))
                if (albums.isNotEmpty()) add(song.album.matchesAny(albums))
            }
            conditions.isEmpty() || if (matchAny) conditions.any { it } else conditions.all { it }
        }
        return when (order) {
            SmartOrder.RANDOM -> matches.shuffled()
            SmartOrder.NEWEST -> matches.sortedByDescending { it.createdMs }
            SmartOrder.YEAR -> matches.sortedByDescending { it.year }
            SmartOrder.PLAYS -> matches.sortedByDescending(::plays)
            SmartOrder.TITLE -> matches.sortedBy { it.title.lowercase() }
        }.let { if (limit > 0) it.take(limit) else it }
    }
}

object Discovery {
    // Keep editions and versions separate. Only collapse matching recordings across sources.
    fun aggregate(tracks: List<Track>, cached: Set<String> = emptySet()): List<Track> {
        val quality = compareBy<Track> {
            it.sourceType == SourceType.LOCAL || it.isDownloadedOffline
        }.thenBy { it.id in cached }.thenBy { it.bitRateKbps ?: 0 }
        return tracks.groupBy { t ->
            if (t.durationMs <= 0 || t.album.isBlank() || t.artist.isBlank() || t.title.isBlank()) listOf(t.id)
            else listOf(t.title.trim().lowercase(), t.artist.trim().lowercase(), t.album.trim().lowercase(), t.durationMs / 1000)
        }.values.flatMap { group ->
            if (group.map { it.sourceId }.distinct().size == group.size) listOf(group.maxWith(quality))
            else group
        }
    }

    fun roam(tracks: List<Track>, history: List<PlayHistoryEntity>, limit: Int): List<Track> {
        val plays = history.groupingBy { it.trackId }.eachCount()
        val recent = history.take(15).mapTo(hashSetOf()) { it.trackId }
        val favoriteArtists = history.groupingBy { it.artist }.eachCount().entries
            .sortedByDescending { it.value }.take(15).map { it.key }.toSet()
        val pool = aggregate(tracks).distinctBy { it.id }.shuffled().sortedBy { it.id in recent }
        val familiar = pool.filter { it.isStarred || maxOf(it.playCount, plays[it.id] ?: 0) >= 3 }
        val new = pool.filter { it.playCount == 0 && it.id !in plays && it.lastPlayedMs == null }
        val related = pool.filter { it.artist in favoriteArtists }
        val forgotten = pool.filter { it.id !in recent && (it.playCount > 0 || it.id in plays) }
        val rotation = listOf(familiar, related, new, forgotten, familiar, related, pool)
        val used = hashSetOf<String>()
        return buildList<Track> {
            repeat(minOf(limit, pool.size)) { i ->
                val artist = lastOrNull()?.artist
                fun pick(source: List<Track>) = source.firstOrNull { it.id !in used && it.artist != artist }
                val next = pick(rotation[i % rotation.size]) ?: pick(pool) ?: pool.first { it.id !in used }
                add(next)
                used.add(next.id)
            }
        }
    }
}
