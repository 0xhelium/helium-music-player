package com.helium.musicplayer.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.helium.musicplayer.core.model.Album
import com.helium.musicplayer.core.model.Artist
import com.helium.musicplayer.core.model.SourceType
import com.helium.musicplayer.core.model.Track
import com.helium.musicplayer.ui.LocalPlayerInset
import com.helium.musicplayer.ui.components.CoverArt
import com.helium.musicplayer.ui.components.TrackRow
import com.helium.musicplayer.ui.theme.LocalHeliumCorners
import com.helium.musicplayer.ui.theme.musicSurface
import com.moriafly.salt.ui.Button
import com.moriafly.salt.ui.ButtonType
import com.moriafly.salt.ui.ItemDivider
import com.moriafly.salt.ui.SaltTheme
import com.moriafly.salt.ui.Text
import com.moriafly.salt.ui.TitleBar
import com.moriafly.salt.ui.UnstableSaltUiApi

@OptIn(UnstableSaltUiApi::class)
@Composable
fun FavoriteTracksScreen(
    tracks: List<Track>,
    currentTrackId: String?,
    isPlaying: Boolean,
    activeDownloads: Map<String, Float>,
    cachedTrackIds: Set<String>,
    showCacheBadges: Boolean,
    isOfflineOrDisconnected: Boolean,
    onBack: () -> Unit,
    onPlayTracks: (List<Track>, Int) -> Unit,
    onPlayNext: (Track) -> Unit,
    onAddToQueue: (Track) -> Unit,
    onAddToPlaylist: (Track) -> Unit,
    onDownloadTrack: (Track) -> Unit,
    onDeleteOffline: (String) -> Unit,
    onShowSpecs: (Track) -> Unit,
    onToggleStar: (Track) -> Unit,
    onStartTrackMix: (Track) -> Unit,
    onStartArtistMix: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxSize().musicSurface()) {
        TitleBar(onBack = onBack, text = "喜欢的歌曲")
        if (tracks.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text("还没有喜欢的歌曲", fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                    Text("在播放页或歌曲列表点击爱心即可收藏", color = SaltTheme.colors.subText, fontSize = 13.sp)
                }
            }
            return
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = LocalPlayerInset.current)
        ) {
            item(key = "fav_tracks_actions") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Button(
                        onClick = { onPlayTracks(tracks, 0) },
                        text = "播放全部 (${tracks.size})",
                        type = ButtonType.Highlight,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = { onPlayTracks(tracks.shuffled(), 0) }) {
                        Icon(Icons.Rounded.Shuffle, contentDescription = "随机播放", tint = SaltTheme.colors.text)
                    }
                }
            }
            itemsIndexed(tracks, key = { _, t -> t.id }) { idx, track ->
                val isCached = track.id in cachedTrackIds
                val isDimmed = isOfflineOrDisconnected &&
                    track.sourceType != SourceType.LOCAL &&
                    !track.isDownloadedOffline &&
                    !isCached
                Column(modifier = Modifier.padding(horizontal = 12.dp)) {
                    TrackRow(
                        track = track,
                        isCurrent = track.id == currentTrackId,
                        isPlaying = isPlaying,
                        isStreamCached = isCached,
                        showCacheBadge = showCacheBadges,
                        isDimmedOffline = isDimmed,
                        downloadProgress = activeDownloads[track.id],
                        onClick = { onPlayTracks(tracks, idx) },
                        onToggleStar = { onToggleStar(track) },
                        onPlayNext = { onPlayNext(track) },
                        onAddToQueue = { onAddToQueue(track) },
                        onAddToPlaylist = { onAddToPlaylist(track) },
                        onDownloadOffline = { onDownloadTrack(track) },
                        onDeleteOffline = { onDeleteOffline(track.id) },
                        onShowSpecs = { onShowSpecs(track) },
                        onStartTrackMix = { onStartTrackMix(track) },
                        onStartArtistMix = { onStartArtistMix(track.artist) },
                        showSourceBadge = true
                    )
                    if (idx < tracks.lastIndex) {
                        ItemDivider(startIndent = 64.dp)
                    }
                }
            }
        }
    }
}

@OptIn(UnstableSaltUiApi::class)
@Composable
fun FavoriteAlbumsScreen(
    albums: List<Album>,
    onBack: () -> Unit,
    onOpenAlbum: (Album) -> Unit,
    onToggleAlbumStar: (Album) -> Unit,
    modifier: Modifier = Modifier
) {
    val corners = LocalHeliumCorners.current
    Column(modifier = modifier.fillMaxSize().musicSurface()) {
        TitleBar(onBack = onBack, text = "收藏专辑")
        if (albums.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text("还没有收藏专辑", fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                    Text("在专辑详情页点击爱心即可加入收藏", color = SaltTheme.colors.subText, fontSize = 13.sp)
                }
            }
            return
        }

        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 8.dp,
                bottom = LocalPlayerInset.current
            ),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            items(albums, key = { it.id }) { album ->
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(corners.cardShape)
                        .clickable { onOpenAlbum(album) }
                ) {
                    Box(modifier = Modifier.fillMaxWidth().aspectRatio(1f)) {
                        val coverUrl = album.displayCover()
                        val isCustomCover = coverUrl != album.coverArtUrl
                        CoverArt(
                            url = coverUrl,
                            cacheKey = if (isCustomCover) null else album.coverArtKey?.let { "cover:${album.sourceId}:$it" },
                            contentDescription = album.title,
                            cornerRadius = 12.dp,
                            isAlbumPlaceholder = true,
                            modifier = Modifier.fillMaxSize()
                        )
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(8.dp)
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(Color.Black.copy(alpha = 0.42f))
                                .clickable { onToggleAlbumStar(album) },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Favorite,
                                contentDescription = "取消收藏专辑",
                                tint = Color(0xFFFF6B6B),
                                modifier = Modifier.size(17.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = album.title,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = buildString {
                            append(album.artist)
                            if (album.songCount > 0) append(" · ${album.songCount} 首")
                        },
                        fontSize = 12.sp,
                        color = SaltTheme.colors.subText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@OptIn(UnstableSaltUiApi::class)
@Composable
fun FavoriteArtistsScreen(
    artists: List<Artist>,
    artistAvatarMap: Map<String, String>,
    onBack: () -> Unit,
    onOpenArtist: (Artist) -> Unit,
    onToggleArtistStar: (Artist) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxSize().musicSurface()) {
        TitleBar(onBack = onBack, text = "收藏歌手")
        if (artists.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text("还没有收藏歌手", fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                    Text("在歌手详情页点击爱心即可加入收藏", color = SaltTheme.colors.subText, fontSize = 13.sp)
                }
            }
            return
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(top = 6.dp, bottom = LocalPlayerInset.current)
        ) {
            itemsIndexed(artists, key = { _, a -> a.id }) { idx, artist ->
                val artistKey = artist.name.trim().lowercase()
                val avatarUrl = artistAvatarMap[artistKey]?.takeIf { it.isNotBlank() }
                    ?: artist.coverArtUrl?.takeIf { it.isNotBlank() }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpenArtist(artist) }
                        .padding(horizontal = 20.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CoverArt(
                        url = avatarUrl,
                        cacheKey = avatarUrl?.let { "artist_avatar:$artistKey:$it" },
                        contentDescription = artist.name,
                        cornerRadius = 28.dp,
                        isArtistAvatar = true,
                        modifier = Modifier.size(54.dp).clip(CircleShape)
                    )
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = artist.name,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = buildString {
                                if (artist.albumCount > 0) append("${artist.albumCount} 张专辑")
                                else append("歌手")
                                if (artist.sourceName.isNotBlank()) append(" · ${artist.sourceName}")
                            },
                            fontSize = 12.sp,
                            color = SaltTheme.colors.subText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(onClick = { onToggleArtistStar(artist) }) {
                        Icon(
                            imageVector = Icons.Rounded.Favorite,
                            contentDescription = "取消收藏歌手",
                            tint = Color(0xFFE05A5A),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                if (idx < artists.lastIndex) {
                    ItemDivider(startIndent = 88.dp)
                }
            }
        }
    }
}
