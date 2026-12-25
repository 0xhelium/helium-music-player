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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import kotlinx.coroutines.launch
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
import com.helium.musicplayer.core.model.Playlist
import com.helium.musicplayer.core.model.SourceType
import com.helium.musicplayer.core.model.Track
import com.helium.musicplayer.ui.AlbumDetailUiState
import com.helium.musicplayer.ui.ArtistDetailUiState
import com.helium.musicplayer.ui.PlaylistDetailUiState
import com.helium.musicplayer.ui.components.CoverArt
import com.helium.musicplayer.ui.components.SourceChipBadge
import com.helium.musicplayer.ui.components.TrackRow
import com.moriafly.salt.ui.Button
import com.moriafly.salt.ui.ButtonType
import com.moriafly.salt.ui.ItemDivider
import com.moriafly.salt.ui.ItemEdit
import com.moriafly.salt.ui.RoundedColumn
import com.moriafly.salt.ui.SaltTheme
import com.moriafly.salt.ui.Text
import com.moriafly.salt.ui.TitleBar
import com.moriafly.salt.ui.UnstableSaltUiApi

@OptIn(UnstableSaltUiApi::class)
@Composable
fun AlbumDetailScreen(
    state: AlbumDetailUiState,
    currentTrackId: String?,
    isPlaying: Boolean = false,
    activeDownloads: Map<String, Float>,
    cachedTrackIds: Set<String> = emptySet(),
    showCacheBadges: Boolean = true,
    isOfflineOrDisconnected: Boolean = false,
    onBack: () -> Unit,
    onPlayTracks: (List<Track>, Int) -> Unit,
    onPlayNext: (Track) -> Unit,
    onAddToQueue: (Track) -> Unit,
    onAddToPlaylist: (Track) -> Unit,
    onDownloadTrack: (Track) -> Unit,
    onDownloadAll: (List<Track>, String) -> Unit,
    onDeleteOffline: (String) -> Unit,
    onShowSpecs: (Track) -> Unit,
    onToggleStar: (Track) -> Unit,
    onStartTrackMix: (Track) -> Unit = {},
    onStartArtistMix: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val album = state.album
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(SaltTheme.colors.background)
    ) {
        TitleBar(
            onBack = onBack,
            text = album?.title ?: "专辑详情"
        )

        if (state.isLoading) {
            com.helium.musicplayer.ui.components.TrackListSkeleton(count = 8)
            return
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 96.dp)
        ) {
            if (album != null) {
                item {
                    RoundedColumn {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CoverArt(
                                url = album.coverArtUrl,
                                cacheKey = album.coverArtKey?.let { "cover:${album.sourceId}:$it" },
                                contentDescription = album.title,
                                cornerRadius = 12.dp,
                                isAlbumPlaceholder = true,
                                modifier = Modifier.size(96.dp)
                            )
                            Spacer(modifier = Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = album.title,
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = album.artist,
                                    color = SaltTheme.colors.subText,
                                    style = SaltTheme.textStyles.sub
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    SourceChipBadge(
                                        sourceType = album.sourceType,
                                        label = if (album.sourceType == SourceType.LOCAL) "本地" else album.sourceName
                                    )
                                    Text(
                                        text = buildString {
                                            append("${state.tracks.size} 首")
                                            album.year?.let { append(" · $it") }
                                        },
                                        color = SaltTheme.colors.subText,
                                        style = SaltTheme.textStyles.sub
                                    )
                                }
                            }
                        }

                        if (state.tracks.isNotEmpty()) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Button(
                                        onClick = { onPlayTracks(state.tracks, 0) },
                                        text = "播放全部",
                                        type = ButtonType.Highlight,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Button(
                                        onClick = { onPlayTracks(state.tracks.shuffled(), 0) },
                                        text = "随机播放",
                                        type = ButtonType.Sub,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                if (album.sourceType != SourceType.LOCAL) {
                                    Button(
                                        onClick = { onDownloadAll(state.tracks, album.title) },
                                        text = "离线下载整张专辑",
                                        type = ButtonType.Sub,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }
                        }
                    }
                }
            }

            itemsIndexed(state.tracks, key = { _, t -> t.id }) { index, track ->
                Column(
                    modifier = Modifier
                        .padding(horizontal = 12.dp)
                        .background(SaltTheme.colors.subBackground)
                ) {
                    val isCached = track.id in cachedTrackIds
                    val isDimmed = isOfflineOrDisconnected &&
                        track.sourceType != com.helium.musicplayer.core.model.SourceType.LOCAL &&
                        !track.isDownloadedOffline &&
                        !isCached
                    TrackRow(
                        track = track,
                        isCurrent = track.id == currentTrackId,
                        isPlaying = isPlaying,
                        isStreamCached = isCached,
                        showCacheBadge = showCacheBadges,
                        isDimmedOffline = isDimmed,
                        downloadProgress = activeDownloads[track.id],
                        onClick = { onPlayTracks(state.tracks, index) },
                        onToggleStar = { onToggleStar(track) },
                        onPlayNext = { onPlayNext(track) },
                        onAddToQueue = { onAddToQueue(track) },
                        onAddToPlaylist = { onAddToPlaylist(track) },
                        onDownloadOffline = { onDownloadTrack(track) },
                        onDeleteOffline = { onDeleteOffline(track.id) },
                        onShowSpecs = { onShowSpecs(track) },
                        onStartTrackMix = { onStartTrackMix(track) },
                        onStartArtistMix = { onStartArtistMix(track.artist) },
                        trackNumberPrefix = track.trackNumber ?: (index + 1),
                        showSourceBadge = false
                    )
                    if (index < state.tracks.lastIndex) {
                        ItemDivider(startIndent = 42.dp)
                    }
                }
            }
        }
    }
}

@OptIn(UnstableSaltUiApi::class, ExperimentalMaterial3Api::class)
@Composable
fun ArtistDetailScreen(
    state: ArtistDetailUiState,
    libraryTracks: List<Track>,
    currentId: String?,
    isPlaying: Boolean,
    onSelectAlbum: (Album?) -> Unit,
    onPlay: (List<Track>, Int) -> Unit,
    onQueue: (Track) -> Unit,
    onNext: (Track) -> Unit,
    onStar: (Track) -> Unit,
    onBack: () -> Unit,
    onOpenAlbum: (Album) -> Unit,
    onRefreshArtistInfo: () -> Unit = {},
    onSearchAvatarCandidates: suspend (String) -> List<com.helium.musicplayer.data.metadata.CoverCandidate> = { emptyList() },
    onApplyManualAvatar: (artistName: String, avatarUrl: String, sourceLabel: String) -> Unit = { _, _, _ -> },
    onResetAvatar: (artistName: String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    var showAvatarPicker by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(SaltTheme.colors.background)
    ) {
        TitleBar(
            onBack = onBack,
            text = state.artist?.name ?: "歌手详情"
        )

        if (state.isLoading) {
            com.helium.musicplayer.ui.components.TrackListSkeleton(count = 8)
            return
        }

        val artist = state.artist ?: return
        val selected = state.selectedAlbum
        val songs = remember(artist, selected, state.albumTracks, libraryTracks) {
            artistSongs(artist, selected, libraryTracks, state.albumTracks)
        }
        val height = androidx.compose.ui.platform.LocalConfiguration.current.screenHeightDp
        LazyColumn(Modifier.fillMaxWidth().heightIn(max = (height * 0.25f).dp)) {
            item {
                val enrichment = state.enrichment
                val isManualOverride = enrichment?.sourceName == com.helium.musicplayer.data.metadata.MetadataEnrichmentService.MANUAL_SOURCE_NAME
                // Priority: 1) Manual override -> 2) Artist's own server cover -> 3) Auto-enriched -> 4) Album cover
                val avatarUrl = (if (isManualOverride) enrichment?.avatarUrl?.takeIf { it.isNotBlank() } else null)
                    ?: artist.coverArtUrl?.takeIf { it.isNotBlank() }
                    ?: enrichment?.avatarUrl?.takeIf { it.isNotBlank() }
                    ?: state.albums.firstOrNull { !it.coverArtUrl.isNullOrBlank() }?.coverArtUrl
                val corners = com.helium.musicplayer.ui.theme.LocalHeliumCorners.current
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                        .clip(corners.cardShape)
                        .background(SaltTheme.colors.subBackground)
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(64.dp)
                                .clip(corners.cardShape)
                                .clickable { showAvatarPicker = true }
                        ) {
                            CoverArt(
                                url = avatarUrl,
                                cacheKey = avatarUrl?.let { "artist_detail:${artist.name.trim().lowercase()}:$it" },
                                contentDescription = artist.name,
                                cornerRadius = corners.medium,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = artist.name,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = buildString {
                                    append("${state.albums.size} 张专辑")
                                    when {
                                        isManualOverride -> append(" · 头像：手动替换")
                                        !artist.coverArtUrl.isNullOrBlank() -> append(" · 头像：曲库原图")
                                        !enrichment?.sourceName.isNullOrBlank() -> append(" · 来源：${enrichment?.sourceName}")
                                    }
                                },
                                color = SaltTheme.colors.subText,
                                fontSize = 11.sp
                            )
                        }
                        Column(
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            horizontalAlignment = Alignment.End
                        ) {
                            Text(
                                text = "更换头像",
                                color = SaltTheme.colors.text,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier
                                    .clip(corners.smallShape)
                                    .background(SaltTheme.colors.background)
                                    .clickable { showAvatarPicker = true }
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                            Text(
                                text = if (state.isLoadingEnrichment) "匹配中..." else "补全简介",
                                color = SaltTheme.colors.highlight,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier
                                    .clip(corners.smallShape)
                                    .background(SaltTheme.colors.highlight.copy(alpha = 0.14f))
                                    .clickable(enabled = !state.isLoadingEnrichment, onClick = onRefreshArtistInfo)
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                    enrichment?.bio?.takeIf { it.isNotBlank() }?.let { bio ->
                        Text(
                            text = bio,
                            color = SaltTheme.colors.subText,
                            fontSize = 12.sp
                        )
                    }
                }
            }
        }

        Row(Modifier.fillMaxWidth().weight(1f).padding(horizontal = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Column(Modifier.weight(0.34f)) {
                Text("专辑 · ${state.albums.size}", fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(vertical = 12.dp))
                LazyColumn(contentPadding = PaddingValues(bottom = 110.dp),
                    verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    item {
                        Text("全部歌曲", fontSize = 14.sp, fontWeight = FontWeight.SemiBold,
                            color = if (selected == null) SaltTheme.colors.highlight else SaltTheme.colors.text,
                            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp))
                                .background(SaltTheme.colors.subBackground).clickable { onSelectAlbum(null) }.padding(10.dp))
                    }
                    items(state.albums, key = { it.id }) { album ->
                        val active = album.id == selected?.id
                        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp))
                            .background(if (active) SaltTheme.colors.highlight.copy(alpha = 0.14f) else SaltTheme.colors.subBackground)
                            .clickable { onSelectAlbum(album) }.padding(8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            CoverArt(url = album.coverArtUrl, contentDescription = album.title,
                                cornerRadius = 6.dp, isAlbumPlaceholder = true,
                                modifier = Modifier.width(84.dp).aspectRatio(1f))
                            Text(album.title, fontSize = 13.sp, maxLines = 2, overflow = TextOverflow.Ellipsis,
                                color = if (active) SaltTheme.colors.highlight else SaltTheme.colors.text)
                            Text("${album.songCount} 首", fontSize = 11.sp, color = SaltTheme.colors.subText)
                        }
                    }
                }
            }
            Column(Modifier.weight(0.66f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("歌曲 · ${songs.size}", fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                    TextButton({ onPlay(songs, 0) }, enabled = songs.isNotEmpty()) {
                        Text("全部播放", fontSize = 13.sp, color = SaltTheme.colors.highlight)
                    }
                }
                if (selected != null) {
                    Text("查看专辑  ${selected.title}  ›", color = SaltTheme.colors.highlight, fontSize = 13.sp,
                        maxLines = 1, overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.fillMaxWidth().clickable { onOpenAlbum(selected) }.padding(vertical = 8.dp))
                }
                if (state.loadingSongs) androidx.compose.material3.LinearProgressIndicator(Modifier.fillMaxWidth())
                if (!state.loadingSongs && songs.isEmpty()) {
                    Text(if (state.error != null) "加载失败，请重新选择专辑" else "暂无歌曲，可从左侧选择专辑",
                        color = SaltTheme.colors.subText, modifier = Modifier.padding(vertical = 12.dp))
                }
                androidx.compose.runtime.key(artist.id, selected?.id) {
                    LazyColumn(contentPadding = PaddingValues(bottom = 110.dp)) {
                        itemsIndexed(songs, key = { _, song -> song.id }) { index, song ->
                            TrackRow(track = song, isCurrent = currentId == song.id, isPlaying = isPlaying,
                                trackNumberPrefix = index + 1, showSourceBadge = false, compact = true,
                                onClick = { onPlay(songs, index) }, onToggleStar = { onStar(song) },
                                onPlayNext = { onNext(song) }, onAddToQueue = { onQueue(song) })
                        }
                    }
                }
            }
        }
    }

    val artistForSheet = state.artist
    if (showAvatarPicker && artistForSheet != null) {
        ArtistAvatarPickerSheet(
            artist = artistForSheet,
            albums = state.albums,
            hasCustomOrNetworkAvatar = !state.enrichment?.avatarUrl.isNullOrBlank(),
            onSearchCandidates = onSearchAvatarCandidates,
            onSelectAvatar = { url, label ->
                onApplyManualAvatar(artistForSheet.name, url, label)
                showAvatarPicker = false
            },
            onResetToDefault = {
                onResetAvatar(artistForSheet.name)
                showAvatarPicker = false
            },
            onDismiss = { showAvatarPicker = false }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, UnstableSaltUiApi::class)
@Composable
private fun ArtistAvatarPickerSheet(
    artist: Artist,
    albums: List<Album>,
    hasCustomOrNetworkAvatar: Boolean,
    onSearchCandidates: suspend (String) -> List<com.helium.musicplayer.data.metadata.CoverCandidate>,
    onSelectAvatar: (url: String, sourceLabel: String) -> Unit,
    onResetToDefault: () -> Unit,
    onDismiss: () -> Unit
) {
    val corners = com.helium.musicplayer.ui.theme.LocalHeliumCorners.current
    val scope = rememberCoroutineScope()
    var queryText by remember(artist.name) { mutableStateOf(artist.name) }
    var customUrlText by remember { mutableStateOf("") }
    var candidates by remember { mutableStateOf<List<com.helium.musicplayer.data.metadata.CoverCandidate>>(emptyList()) }
    var isSearching by remember { mutableStateOf(false) }
    var searchedOnce by remember { mutableStateOf(false) }

    val albumCovers = remember(albums, artist.coverArtUrl) {
        buildList {
            artist.coverArtUrl?.takeIf { it.isNotBlank() }?.let {
                add(Triple(it, "曲库原图", artist.name))
            }
            albums.forEach { al ->
                val url = al.coverArtUrl?.takeIf { it.isNotBlank() } ?: return@forEach
                if (none { it.first == url }) {
                    add(Triple(url, "专辑封面", al.title))
                }
            }
        }
    }

    fun runSearch() {
        val q = queryText.trim()
        if (q.isEmpty() || isSearching) return
        scope.launch {
            isSearching = true
            candidates = runCatching { onSearchCandidates(q) }.getOrDefault(emptyList())
            isSearching = false
            searchedOnce = true
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = SaltTheme.colors.subBackground,
        shape = corners.sheetShape
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 26.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "更换「${artist.name}」头像",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (hasCustomOrNetworkAvatar) {
                    Text(
                        text = "恢复默认原图",
                        color = SaltTheme.colors.highlight,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier
                            .clip(corners.smallShape)
                            .background(SaltTheme.colors.highlight.copy(alpha = 0.14f))
                            .clickable(onClick = onResetToDefault)
                            .padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }

            if (albumCovers.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "从曲库已有封面挑选（不联网、零误差）",
                        color = SaltTheme.colors.subText,
                        fontSize = 12.sp
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(albumCovers, key = { it.first }) { (url, label, title) ->
                            Column(
                                modifier = Modifier
                                    .width(74.dp)
                                    .clip(corners.cardShape)
                                    .clickable { onSelectAvatar(url, label) },
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                CoverArt(
                                    url = url,
                                    contentDescription = title,
                                    cornerRadius = corners.medium,
                                    modifier = Modifier.size(72.dp)
                                )
                                Text(
                                    text = title,
                                    fontSize = 10.sp,
                                    color = SaltTheme.colors.subText,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "搜索网络候选头像（可改关键词提高准确度）",
                    color = SaltTheme.colors.subText,
                    fontSize = 12.sp
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(modifier = Modifier.weight(1f)) {
                        ItemEdit(
                            text = queryText,
                            onChange = { queryText = it },
                            hint = "输入歌手名或英文名"
                        )
                    }
                    Button(
                        onClick = { runSearch() },
                        text = if (isSearching) "搜索中" else "搜索",
                        type = ButtonType.Highlight
                    )
                }

                if (isSearching) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 18.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(24.dp),
                            strokeWidth = 2.dp,
                            color = SaltTheme.colors.highlight
                        )
                    }
                } else if (candidates.isNotEmpty()) {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(3),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 220.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(candidates, key = { it.url }) { cand ->
                            Column(
                                modifier = Modifier
                                    .clip(corners.cardShape)
                                    .clickable { onSelectAvatar(cand.url, cand.sourceName) },
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                CoverArt(
                                    url = cand.url,
                                    contentDescription = cand.title,
                                    cornerRadius = corners.medium,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .aspectRatio(1f)
                                )
                                Text(
                                    text = "${cand.sourceName} · ${cand.title}",
                                    color = SaltTheme.colors.subText,
                                    fontSize = 10.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                } else if (searchedOnce) {
                    Text(
                        text = "未搜到候选图片，可尝试修改关键词或粘贴自定义图片链接",
                        color = SaltTheme.colors.subText,
                        fontSize = 12.sp
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(modifier = Modifier.weight(1f)) {
                    ItemEdit(
                        text = customUrlText,
                        onChange = { customUrlText = it },
                        hint = "或粘贴任意图片直链 https://..."
                    )
                }
                Button(
                    onClick = {
                        val u = customUrlText.trim()
                        if (u.startsWith("http://") || u.startsWith("https://")) {
                            onSelectAvatar(u, "自定义链接")
                        }
                    },
                    text = "应用",
                    type = ButtonType.Sub
                )
            }
        }
    }
}

@OptIn(UnstableSaltUiApi::class)
@Composable
fun PlaylistDetailScreen(
    autoOffline: Boolean,
    onAutoOffline: () -> Unit,
    state: PlaylistDetailUiState,
    currentTrackId: String?,
    isPlaying: Boolean = false,
    activeDownloads: Map<String, Float>,
    cachedTrackIds: Set<String> = emptySet(),
    showCacheBadges: Boolean = true,
    isOfflineOrDisconnected: Boolean = false,
    onBack: () -> Unit,
    onPlayTracks: (List<Track>, Int) -> Unit,
    onPlayNext: (Track) -> Unit,
    onAddToQueue: (Track) -> Unit,
    onDownloadTrack: (Track) -> Unit,
    onDownloadAll: (List<Track>, String) -> Unit,
    onDeleteOffline: (String) -> Unit,
    onShowSpecs: (Track) -> Unit,
    onToggleStar: (Track) -> Unit,
    onStartTrackMix: (Track) -> Unit = {},
    onStartArtistMix: (String) -> Unit = {},
    onRenamePlaylist: (Playlist, String) -> Unit,
    onDeletePlaylist: (Playlist) -> Unit,
    onRemoveTrackAt: (Playlist, Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val playlist = state.playlist
    var showRenameDialog by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }
    var renameText by remember(playlist) { mutableStateOf(playlist?.name.orEmpty()) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(SaltTheme.colors.background)
    ) {
        TitleBar(
            onBack = onBack,
            text = playlist?.name ?: "歌单详情"
        )

        if (state.isLoading) {
            com.helium.musicplayer.ui.components.TrackListSkeleton(count = 8)
            return
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 96.dp)
        ) {
            if (playlist != null) {
                item {
                    RoundedColumn {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (state.tracks.isNotEmpty()) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Button(
                                        onClick = { onPlayTracks(state.tracks, 0) },
                                        text = "播放全部 (${state.tracks.size})",
                                        type = ButtonType.Highlight,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Button(
                                        onClick = { onPlayTracks(state.tracks.shuffled(), 0) },
                                        text = "随机播放",
                                        type = ButtonType.Sub,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                Button(
                                    onClick = { onDownloadAll(state.tracks, playlist.name) },
                                    text = "离线下载整张歌单",
                                    type = ButtonType.Sub,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Button(
                                    onClick = onAutoOffline,
                                    text = if (autoOffline) "自动补齐下载已开启 · 关闭" else "自动下载歌单新增歌曲",
                                    type = ButtonType.Sub,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                            if (state.canEdit) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Button(
                                        onClick = {
                                            renameText = playlist.name
                                            showRenameDialog = true
                                        },
                                        text = "重命名歌单",
                                        type = ButtonType.Sub,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Button(
                                        onClick = { showDeleteDialog = true },
                                        text = "删除歌单",
                                        type = ButtonType.Sub,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            itemsIndexed(state.tracks, key = { idx, t -> "${idx}_${t.id}" }) { index, track ->
                Column(
                    modifier = Modifier
                        .padding(horizontal = 12.dp)
                        .background(SaltTheme.colors.subBackground)
                ) {
                    val isCached = track.id in cachedTrackIds
                    val isDimmed = isOfflineOrDisconnected &&
                        track.sourceType != com.helium.musicplayer.core.model.SourceType.LOCAL &&
                        !track.isDownloadedOffline &&
                        !isCached
                    TrackRow(
                        track = track,
                        isCurrent = track.id == currentTrackId,
                        isPlaying = isPlaying,
                        isStreamCached = isCached,
                        showCacheBadge = showCacheBadges,
                        isDimmedOffline = isDimmed,
                        downloadProgress = activeDownloads[track.id],
                        onClick = { onPlayTracks(state.tracks, index) },
                        onToggleStar = { onToggleStar(track) },
                        onPlayNext = { onPlayNext(track) },
                        onAddToQueue = { onAddToQueue(track) },
                        onDownloadOffline = { onDownloadTrack(track) },
                        onDeleteOffline = { onDeleteOffline(track.id) },
                        onShowSpecs = { onShowSpecs(track) },
                        onStartTrackMix = { onStartTrackMix(track) },
                        onStartArtistMix = { onStartArtistMix(track.artist) },
                        onRemoveFromPlaylist = if (state.canEdit && playlist != null) {
                            { onRemoveTrackAt(playlist, index) }
                        } else null
                    )
                    if (index < state.tracks.lastIndex) {
                        ItemDivider(startIndent = 72.dp)
                    }
                }
            }
        }
    }

    if (showRenameDialog && playlist != null) {
        AlertDialog(
            onDismissRequest = { showRenameDialog = false },
            containerColor = SaltTheme.colors.subBackground,
            title = { Text("重命名歌单", fontWeight = FontWeight.Bold) },
            text = {
                ItemEdit(
                    text = renameText,
                    onChange = { renameText = it },
                    hint = "新歌单名称"
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (renameText.isNotBlank()) {
                            onRenamePlaylist(playlist, renameText.trim())
                            showRenameDialog = false
                        }
                    }
                ) {
                    Text("确定", color = SaltTheme.colors.highlight)
                }
            },
            dismissButton = {
                TextButton(onClick = { showRenameDialog = false }) {
                    Text("取消", color = SaltTheme.colors.subText)
                }
            }
        )
    }

    if (showDeleteDialog && playlist != null) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            containerColor = SaltTheme.colors.subBackground,
            title = { Text("删除歌单", fontWeight = FontWeight.Bold) },
            text = { Text("确定要从服务器删除歌单「${playlist.name}」吗？") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteDialog = false
                        onDeletePlaylist(playlist)
                    }
                ) {
                    Text("删除", color = Color(0xFFE53935))
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) {
                    Text("取消", color = SaltTheme.colors.subText)
                }
            }
        )
    }
}

internal fun artistSongs(artist: Artist, album: Album?, library: List<Track>, fetched: List<Track>): List<Track> {
    val sourceSongs = library.filter { it.sourceId == artist.sourceId }
    if (album == null) return sourceSongs.filter { song ->
        if (!song.artistId.isNullOrBlank() && artist.remoteId != artist.name) song.artistId == artist.remoteId
        else song.artist.trim().equals(artist.name.trim(), ignoreCase = true)
    }
    if (fetched.isNotEmpty()) {
        val current = sourceSongs.associateBy { it.id }
        return fetched.distinctBy { it.id }.map { song -> current[song.id] ?: song }
    }
    return sourceSongs.filter { song ->
        if (!song.albumId.isNullOrBlank()) song.albumId == album.remoteId
        else song.album.equals(album.title, true) && song.artist.equals(artist.name, true)
    }.sortedWith(compareBy({ it.discNumber ?: 1 }, { it.trackNumber ?: Int.MAX_VALUE }))
}
