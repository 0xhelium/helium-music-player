package com.helium.musicplayer.data

import com.helium.musicplayer.core.model.SourceType
import com.helium.musicplayer.core.model.Track
import com.helium.musicplayer.data.db.PlayHistoryEntity
import kotlinx.serialization.Serializable

@Serializable
data class SmartRule(
    val name: String,
    val artist: String = "",
    val genre: String = "",
    val favorites: Boolean = false,
    val unheard: Boolean = false,
    val dormantDays: Int = 0
) {
    fun select(tracks: List<Track>, history: List<PlayHistoryEntity>, now: Long = System.currentTimeMillis()): List<Track> {
        val last = history.groupBy { it.trackId }.mapValues { (_, plays) -> plays.maxOf { it.playedAtMs } }
        return tracks.filter { song ->
            val played = maxOf(last[song.id] ?: 0, song.lastPlayedMs ?: 0)
            (!favorites || song.isStarred) && song.artist.contains(artist, true) &&
                song.genre.orEmpty().contains(genre, true) &&
                (!unheard || (played == 0L && song.playCount == 0)) &&
                (dormantDays == 0 || played in 1L..(now - dormantDays * 86_400_000L))
        }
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
