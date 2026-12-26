package com.helium.musicplayer.data.metadata

internal fun matchScore(title: String, artist: String, album: String, duration: Long,
    candidate: String, singer: String, release: String, length: Long): Int {
    if (title.isBlank() || title != candidate || artist.isBlank() || artist != singer) return 0
    if (release.isBlank() && length == 0L) return 90
    val delta = kotlin.math.abs(duration - length)
    if (duration > 0 && length > 0 && delta > 6000) return 0
    return 75 + (if (album.isNotBlank() && album == release) 10 else 0) +
        (if (duration <= 0 || length <= 0) 5 else if (delta < 3000) 15 else 8)
}
