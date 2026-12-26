package com.helium.musicplayer.data

import com.helium.musicplayer.core.model.Album
import com.helium.musicplayer.core.model.Track

data class Arrival(val album: Album?, val songs: List<Track>)

internal fun groupArrivals(tracks: List<Track>, albums: List<Album>): List<Arrival> {
    val byId = albums.associateBy { it.sourceId to it.remoteId }
    val byName = albums.groupBy { Triple(it.sourceId, it.title.trim().lowercase(), it.artist.trim().lowercase()) }
    // Some sources omit creation dates. Stable sorting preserves their native order.
    val recent = tracks.sortedByDescending { it.createdMs }.take(60)
    val groups = recent.groupBy { song ->
        val name = song.album.trim().lowercase()
        val artist = song.artist.trim().lowercase()
        val id = song.albumId?.takeIf { it.isNotBlank() }
        when {
            id != null -> Triple(song.sourceId, "id", id)
            name.isBlank() || name in setOf("未知专辑", "unknown album", "<unknown>") ->
                Triple(song.sourceId, "track", song.id)
            else -> {
                val known = byName[Triple(song.sourceId, name, artist)]?.singleOrNull()
                if (known != null) Triple(song.sourceId, "id", known.remoteId)
                else Triple(song.sourceId, "name:$artist", name)
            }
        }
    }
    val entries = groups.map { (key, songs) ->
        val first = songs.first()
        val album = if (key.second != "id") null else byId[key.first to key.third]
            ?: Album("${first.sourceId}:${key.third}", first.sourceId, first.sourceType, first.sourceName,
                key.third, first.album, first.artist, first.artistId, songCount = songs.size,
                coverArtUrl = first.coverArtUrl, coverArtKey = first.coverArtKey)
        Arrival(album, songs)
    }
    val used = entries.mapNotNull { it.album?.id }.toSet()
    return (entries.asSequence() + albums.asSequence().filterNot { it.id in used }.map { Arrival(it, emptyList()) })
        .take(12).toList()
}
