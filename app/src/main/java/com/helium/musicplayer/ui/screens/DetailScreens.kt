package com.helium.musicplayer.ui.screens

import com.helium.musicplayer.ui.theme.musicSurface
import com.helium.musicplayer.ui.theme.sharedArtwork

import androidx.compose.foundation.background
import com.helium.musicplayer.data.onDevice
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.ui.draw.shadow
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material3.IconButton
import androidx.compose.material3.Icon
import com.helium.musicplayer.ui.theme.LocalHeliumCorners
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
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.zIndex
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.statusBars
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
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
    listened: Set<String>,
    onArtist: (Track) -> Unit,
    state: AlbumDetailUiState,
    loadInfo: suspend (Album, Boolean) -> com.helium.musicplayer.data.metadata.AlbumInfo?,
    enrichEnabled: Boolean,
    searchCover: suspend (String, String) -> List<com.helium.musicplayer.data.metadata.CoverCandidate>,
    otherAlbums: List<Album> = emptyList(),
    onAlbum: (Album) -> Unit = {},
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
    onToggleAlbumStar: (Album) -> Unit = {},
    onStartTrackMix: (Track) -> Unit = {},
    onStartArtistMix: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val artwork = LocalAlbumArtwork.current
    val original = state.album
    val custom = original?.let { artwork?.get(it) }
    val album = if (custom == null) original else original?.copy(coverArtUrl = custom, coverArtKey = null)
    var showInfo by remember(album?.id) { mutableStateOf(false) }
    var picking by androidx.compose.runtime.saveable.rememberSaveable(album?.id) { mutableStateOf(false) }
    if (album != null && showInfo) AlbumInfoDialog(album, state.tracks.size, isOfflineOrDisconnected,
        enrichEnabled, loadInfo, onClose = { showInfo = false }, onChange = { picking = true; showInfo = false })
    if (album != null && picking && artwork != null) ArtworkPickerSheet(
        name = album.title, original = null, kind = "封面", offline = isOfflineOrDisconnected,
        albums = emptyList(), canReset = custom != null,
        onSearchCandidates = { searchCover(it, album.artist) },
        onSelectImage = { url, _ -> artwork[album] = url; picking = false },
        onResetToDefault = { artwork[album] = null; picking = false },
        onDismiss = { picking = false }
    )
    val multiDisc = remember(state.tracks) { state.tracks.map { it.discNumber ?: 1 }.distinct().size > 1 }
    val listState = rememberLazyListState()
    val collapsed by remember { derivedStateOf { listState.firstVisibleItemIndex > 0 } }
    Column(
        modifier = modifier
            .fillMaxSize()
            .musicSurface()
    ) {
        TitleBar(
            onBack = onBack,
            text = if (collapsed) album?.title.orEmpty() else "专辑"
        )

        if (state.isLoading) {
            com.helium.musicplayer.ui.components.TrackListSkeleton(count = 8)
            return
        }
        val albumTint = com.helium.musicplayer.ui.components.rememberPlaybackAccent(
            state.tracks.firstOrNull()?.let { song ->
                if (album?.coverArtUrl == null) song else song.copy(coverArtUrl = album.coverArtUrl, coverArtKey = album.coverArtKey)
            }
        )
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = com.helium.musicplayer.ui.LocalPlayerInset.current)
        ) {
            if (album != null) {
                item {
                    Column(Modifier.fillMaxWidth().background(androidx.compose.ui.graphics.Brush.verticalGradient(
                        listOf(Color.Transparent, albumTint.copy(alpha = .28f), Color.Transparent)))) {
                        Row(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 20.dp),
                            horizontalArrangement = Arrangement.spacedBy(18.dp), verticalAlignment = Alignment.CenterVertically) {
                            CoverArt(
                                url = album.coverArtUrl,
                                cacheKey = album.coverArtKey?.let { "cover:${album.sourceId}:$it" },
                                contentDescription = "查看《${album.title}》专辑资料",
                                cornerRadius = LocalHeliumCorners.current.medium,
                                isAlbumPlaceholder = true,
                                modifier = Modifier.fillMaxWidth(.41f).aspectRatio(1f).sharedArtwork("album:${album.id}")
                                    .shadow(12.dp, LocalHeliumCorners.current.cardShape).clickable { showInfo = true }
                            )
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                                SourceChipBadge(sourceType = album.sourceType,
                                    label = if (album.sourceType == SourceType.LOCAL) "本地" else album.sourceName)
                                Text(album.title, fontSize = 22.sp, fontWeight = FontWeight.Bold,
                                    maxLines = 3, overflow = TextOverflow.Ellipsis)
                                Text(album.artist, Modifier.clickable(enabled = state.tracks.isNotEmpty()) {
                                    state.tracks.firstOrNull()?.let { onArtist(it.copy(artist = album.artist, artistId = album.artistId)) }
                                }, color = SaltTheme.colors.highlight, fontSize = 15.sp)
                                val duration = state.tracks.sumOf { it.durationMs }
                                Text(listOfNotNull(album.year?.takeIf { it > 0 }?.toString(), "${state.tracks.size} 首",
                                    if (duration > 0) com.helium.musicplayer.ui.components.formatDuration(duration) else null)
                                    .joinToString(" · "), color = SaltTheme.colors.subText, fontSize = 13.sp)
                                Text("专辑资料  ›", Modifier.clickable { showInfo = true }.padding(vertical = 5.dp),
                                    fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (state.tracks.isNotEmpty()) {
                                Button(
                                    onClick = { onPlayTracks(state.tracks, 0) },
                                    text = "播放全部",
                                    type = ButtonType.Highlight,
                                    modifier = Modifier.weight(1f)
                                )
                            } else {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                            IconButton({ onToggleAlbumStar(album) }) {
                                Icon(
                                    imageVector = if (album.isStarred) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                    contentDescription = if (album.isStarred) "取消收藏专辑" else "收藏专辑",
                                    tint = if (album.isStarred) Color(0xFFE05A5A) else SaltTheme.colors.text
                                )
                            }
                            if (state.tracks.isNotEmpty()) {
                                IconButton({ onPlayTracks(state.tracks.shuffled(), 0) }) {
                                    Icon(Icons.Rounded.Shuffle, "随机播放", tint = SaltTheme.colors.text)
                                }
                                if (album.sourceType != SourceType.LOCAL) {
                                    val remaining = state.tracks.filterNot { it.isDownloadedOffline || it.id in activeDownloads }
                                    val done = state.tracks.count { it.isDownloadedOffline }
                                    IconButton({ onDownloadAll(remaining, album.title) }, enabled = remaining.isNotEmpty()) {
                                        when {
                                            done == state.tracks.size -> Text("已离线", fontSize = 12.sp)
                                            state.tracks.any { it.id in activeDownloads } -> Text("$done/${state.tracks.size}", fontSize = 11.sp)
                                            else -> Icon(Icons.Rounded.Download, "下载专辑", tint = SaltTheme.colors.text)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (state.tracks.isNotEmpty()) item {
                val unheard = state.tracks.filter { it.playCount == 0 && (it.lastPlayedMs ?: 0L) == 0L && it.id !in listened }
                val count = state.tracks.size - unheard.size
                Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("已听 $count / ${state.tracks.size} 首", Modifier.weight(1f), fontSize = 13.sp)
                        if (unheard.isNotEmpty()) Text("播放未听 · ${unheard.size}", Modifier.clickable { onPlayTracks(unheard,0) }.padding(8.dp),
                            color = SaltTheme.colors.highlight, fontSize = 13.sp)
                    }
                    androidx.compose.material3.LinearProgressIndicator(progress = { count.toFloat()/state.tracks.size },
                        modifier = Modifier.fillMaxWidth().padding(top = 6.dp), color = SaltTheme.colors.highlight, trackColor = SaltTheme.colors.stroke)
                }
            }
            itemsIndexed(state.tracks, key = { _, t -> t.id }) { index, track ->
                if (multiDisc && (index == 0 || (state.tracks[index-1].discNumber ?: 1) != (track.discNumber ?: 1)))
                    Text("CD ${track.discNumber ?: 1}", Modifier.padding(16.dp), fontWeight = FontWeight.Bold)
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
                        subtitle = track.artist.takeUnless { it.equals(album?.artist, true) }.orEmpty(),
                        trackNumberPrefix = track.trackNumber ?: (index + 1),
                        showSourceBadge = false
                    )
                    if (index < state.tracks.lastIndex) {
                        ItemDivider(startIndent = 42.dp)
                    }
                }
            }
            if (album != null && album.artist.isNotBlank()) item {
                val related = remember(album,otherAlbums) {
                    otherAlbums.filter { it.id != album.id && it.artist.equals(album.artist,true) }.take(6)
                }
                if (related.isNotEmpty()) Column(Modifier.fillMaxWidth().padding(16.dp)) {
                    Text("更多专辑", fontWeight = FontWeight.Bold, fontSize = 17.sp)
                    related.chunked(3).forEach { group ->
                        Row(Modifier.fillMaxWidth().padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            group.forEach { other ->
                                Column(Modifier.weight(1f).clickable { onAlbum(other) }) {
                                    CoverArt(other.displayCover(), other.title, Modifier.fillMaxWidth().aspectRatio(1f),
                                        cornerRadius = LocalHeliumCorners.current.medium)
                                    Text(other.title, maxLines = 1, overflow = TextOverflow.Ellipsis, fontSize = 13.sp)
                                }
                            }
                            repeat(3-group.size) { Spacer(Modifier.weight(1f)) }
                        }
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
    offline: Boolean,
    libraryTracks: List<Track>,
    historyCounts: Map<String, Int> = emptyMap(),
    onMix: (String) -> Unit = {},
    currentId: String?,
    isPlaying: Boolean,
    onSelectAlbum: (Album?) -> Unit,
    onPlay: (List<Track>, Int) -> Unit,
    onQueue: (Track) -> Unit,
    onNext: (Track) -> Unit,
    onStar: (Track) -> Unit,
    onToggleArtistStar: (Artist) -> Unit = {},
    onBack: () -> Unit,
    onOpenAlbum: (Album) -> Unit,
    onRefreshArtistInfo: () -> Unit = {},
    onSearchAvatarCandidates: suspend (String) -> List<com.helium.musicplayer.data.metadata.CoverCandidate> = { emptyList() },
    onApplyManualAvatar: (artistName: String, avatarUrl: String, sourceLabel: String) -> Unit = { _, _, _ -> },
    onResetAvatar: (artistName: String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val prefs = remember { context.getSharedPreferences("artist_portraits", 0) }
    val photoKey = state.artist?.id.orEmpty()
    var portrait by remember(photoKey) { mutableStateOf(prefs.getString(photoKey, null)) }
    var focus by remember(photoKey) { androidx.compose.runtime.mutableIntStateOf(prefs.getInt("focus:$photoKey", 1).coerceIn(0, 2)) }
    var pickingPhoto by androidx.compose.runtime.saveable.rememberSaveable(photoKey) { mutableStateOf(false) }
    var photoPreview by remember { mutableStateOf(false) }
    val defaultScript = if (com.helium.musicplayer.ui.theme.LocalVisuals.current.bioSimplified) 1 else 0
    var showAvatarPicker by androidx.compose.runtime.saveable.rememberSaveable(photoKey) { mutableStateOf(false) }
    var script by remember(defaultScript) { androidx.compose.runtime.mutableIntStateOf(defaultScript) }
    val rawBio = if (photoPreview) state.enrichment?.bio.orEmpty() else ""
    val bio by androidx.compose.runtime.produceState(rawBio, rawBio, script) {
        value = if (script == 0 || rawBio.isBlank()) rawBio else kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) {
            runCatching {
                com.helium.musicplayer.data.metadata.ChineseDisplay.table(context, script).convert(rawBio)
            }.getOrDefault(rawBio)
        }
    }
    var menu by remember { mutableStateOf(false) }
    val songList = androidx.compose.runtime.key(state.artist?.id, state.selectedAlbum?.id) { rememberLazyListState() }
    var offset by remember(photoKey) { androidx.compose.runtime.mutableFloatStateOf(0f) }
    var extent by remember(photoKey) { androidx.compose.runtime.mutableFloatStateOf(0f) }
    val collapsed by remember(photoKey) { derivedStateOf { extent > 0f && offset >= extent - .5f } }
    val scroll = remember(photoKey) {
        object : androidx.compose.ui.input.nestedscroll.NestedScrollConnection {
            fun shift(dy: Float): androidx.compose.ui.geometry.Offset {
                val limit = extent.coerceAtLeast(0f)
                val before = offset
                offset = (before - dy).coerceIn(0f, limit)
                return androidx.compose.ui.geometry.Offset(0f, before - offset)
            }
            override fun onPreScroll(available: androidx.compose.ui.geometry.Offset, source: androidx.compose.ui.input.nestedscroll.NestedScrollSource) =
                shift(available.y.coerceAtMost(0f))
            override fun onPostScroll(consumed: androidx.compose.ui.geometry.Offset, available: androidx.compose.ui.geometry.Offset,
                source: androidx.compose.ui.input.nestedscroll.NestedScrollSource) = shift(available.y.coerceAtLeast(0f))
        }
    }
    val density = androidx.compose.ui.platform.LocalDensity.current
    val headerMin = WindowInsets.statusBars.getTop(density) + with(density) { 48.dp.roundToPx() }
    Box(modifier.fillMaxSize().musicSurface()) {
        Row(Modifier.fillMaxWidth().zIndex(1f).then(if (collapsed || state.isLoading) Modifier.background(Color(0xff24262c))
            else Modifier.background(androidx.compose.ui.graphics.Brush.verticalGradient(listOf(Color.Black.copy(alpha=.55f),Color.Transparent))))
            .statusBarsPadding(), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack,"返回",tint=Color.White) }
            if (collapsed) Text(state.artist?.name.orEmpty(),Modifier.weight(1f),color=Color.White,
                fontWeight=FontWeight.Bold,maxLines=1,overflow=TextOverflow.Ellipsis)
            else Spacer(Modifier.weight(1f))
            state.artist?.let { currentArtist ->
                IconButton(onClick = { onToggleArtistStar(currentArtist) }) {
                    Icon(
                        imageVector = if (currentArtist.isStarred) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                        contentDescription = if (currentArtist.isStarred) "取消收藏歌手" else "收藏歌手",
                        tint = if (currentArtist.isStarred) Color(0xFFFF6B6B) else Color.White
                    )
                }
            }
            Spacer(Modifier.width(44.dp))
        }
        Column(Modifier.fillMaxSize().nestedScroll(scroll)) {
        val artist = state.artist
        if (state.isLoading) {
            Spacer(Modifier.statusBarsPadding().height(48.dp))
            com.helium.musicplayer.ui.components.TrackListSkeleton(count = 8)
        } else if (artist != null) {
        val selected = state.selectedAlbum
        val allSongs = remember(artist, libraryTracks) { artistSongs(artist, null, libraryTracks, emptyList()) }
        val songs = remember(artist, selected, state.albumTracks, libraryTracks) {
            if (selected == null) allSongs else artistSongs(artist, selected, libraryTracks, state.albumTracks)
        }
        Box(Modifier.fillMaxWidth().clipToBounds().layout { measurable, constraints ->
            val p = measurable.measure(constraints.copy(minHeight = 0))
            val maxCollapse = (p.height - headerMin).coerceAtLeast(0)
            val top = offset.toInt().coerceIn(0, maxCollapse)
            layout(p.width, (p.height - top).coerceAtLeast(0)) { p.placeRelative(0, -top) }
        }) {
                val enrichment = state.enrichment
                val isManualOverride = enrichment?.sourceName == com.helium.musicplayer.data.metadata.MetadataEnrichmentService.MANUAL_SOURCE_NAME
                // Priority: 1) Manual override -> 2) Artist's own server cover -> 3) Auto-enriched -> 4) Album cover
                val avatarUrl = (if (isManualOverride) enrichment?.avatarUrl?.takeIf { it.isNotBlank() } else null)
                    ?: artist.coverArtUrl?.takeIf { it.isNotBlank() }
                    ?: enrichment?.avatarUrl?.takeIf { it.isNotBlank() }
                    ?: state.albums.firstOrNull { !it.coverArtUrl.isNullOrBlank() }?.coverArtUrl
                val picture = portrait ?: avatarUrl
                val screenHeight = androidx.compose.ui.platform.LocalConfiguration.current.screenHeightDp
                val top = remember(allSongs, historyCounts) {
                    allSongs.map { it to maxOf(it.playCount, historyCounts[it.id] ?: 0) }
                        .filter { it.second > 0 }.sortedByDescending { it.second }.take(3)
                }
                if (photoPreview) MusicInfoDialog(
                    artist.name, picture, true, "${state.albums.size} 张专辑 · ${allSongs.size} 首",
                    onClose = { photoPreview = false },
                    onChange = { photoPreview = false; pickingPhoto = true; showAvatarPicker = true }
                ) {
                    if (bio.isNotBlank() && android.os.Build.VERSION.SDK_INT >= 29) Row {
                        listOf("原文", "简体", "繁體").forEachIndexed { index, label ->
                            TextButton({ script = index }) {
                                Text(label, color = Color.White.copy(alpha = if (script == index) 1f else .6f))
                            }
                        }
                    }
                    androidx.compose.material3.Text(bio.ifBlank { if (state.isLoadingEnrichment) "正在查询简介…" else "暂无歌手简介" },
                        color = Color.White.copy(alpha = .85f), fontSize = 16.sp, lineHeight = 27.sp)
                    if (!offline && !state.isLoadingEnrichment) TextButton(onRefreshArtistInfo) {
                        Text(if (bio.isBlank()) "补全简介" else "重新匹配简介", color = Color.White)
                    }
                }
                Column(Modifier.onSizeChanged { size ->
                    val nextExtent = (size.height - headerMin).coerceAtLeast(0).toFloat()
                    if (extent != nextExtent) {
                        extent = nextExtent
                        if (offset > nextExtent) offset = nextExtent
                    }
                }) {
                    val safeFocus = focus.coerceIn(0, 2)
                    Box(Modifier.fillMaxWidth().height((screenHeight * (if (screenHeight < 540) .31f else .37f)).coerceIn(100f,410f).dp)) {
                        CoverArt(picture,artist.name,Modifier.fillMaxSize()
                            .clickable { photoPreview = true },cornerRadius = 0.dp,
                            imageAlignment = listOf(Alignment.TopCenter,Alignment.Center,Alignment.BottomCenter)[safeFocus])
                        Box(Modifier.matchParentSize().background(androidx.compose.ui.graphics.Brush.verticalGradient(
                            listOf(Color.Black.copy(alpha=.22f), Color.Transparent, Color.Black.copy(alpha=.82f)))))
                        Column(Modifier.align(Alignment.BottomStart).padding(16.dp).padding(end = 92.dp)) {
                            Text(artist.name, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 25.sp, maxLines = 1)
                            Text("${state.albums.size} 张专辑 · ${allSongs.size} 首",color = Color.White, fontSize = 13.sp)
                        }
                        TextButton({ onMix(artist.name) }, Modifier.align(Alignment.BottomEnd).padding(8.dp)) {
                            Text("歌手混音", color = Color.White)
                        }
                        Box(Modifier.align(Alignment.TopEnd).statusBarsPadding()) {
                            IconButton({ menu = true }) { Icon(Icons.Rounded.MoreVert, "歌手选项", tint = Color.White) }
                            androidx.compose.material3.DropdownMenu(menu, { menu = false }, containerColor = SaltTheme.colors.subBackground) {
                                androidx.compose.material3.DropdownMenuItem({ Text("更换头像") }, { menu = false; pickingPhoto = false; showAvatarPicker = true })
                                androidx.compose.material3.DropdownMenuItem({ Text("更换写真") }, { menu = false; pickingPhoto = true; showAvatarPicker = true })
                                androidx.compose.material3.DropdownMenuItem({ Text("写真位置 · " + listOf("靠上","居中","靠下")[safeFocus]) }, {
                                    focus = (safeFocus+1)%3
                                    prefs.edit().putInt("focus:$photoKey",focus).apply()
                                })
                                if (portrait != null) androidx.compose.material3.DropdownMenuItem({ Text("恢复默认写真") }, {
                                    menu = false; portrait = null; prefs.edit().remove(photoKey).apply()
                                })
                                androidx.compose.material3.DropdownMenuItem({ Text(if (state.isLoadingEnrichment) "匹配中…" else "补全简介") },
                                    { menu = false; onRefreshArtistInfo() }, enabled = !offline && !state.isLoadingEnrichment)
                            }
                        }
                    }
                    if (screenHeight >= 680 && top.isNotEmpty()) {
                        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text("最常听",fontWeight=FontWeight.Bold,fontSize=13.sp)
                            top.forEachIndexed { i, (song, plays) ->
                                Column(Modifier.weight(1f).clickable { onPlay(top.map { it.first },i) }.padding(6.dp)) {
                                    Text(song.displayTitle,maxLines=1,overflow=TextOverflow.Ellipsis,fontSize=13.sp)
                                    Text("$plays 次",color=SaltTheme.colors.subText,fontSize=11.sp)
                                }
                            }
                        }
                    }
                }
        }

        Row(Modifier.fillMaxWidth().weight(1f).padding(horizontal = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Column(Modifier.weight(0.32f)) {
                var newest by remember(artist.id) { mutableStateOf<Boolean?>(null) }
                val albums = remember(state.albums, newest) {
                    val unique = state.albums.distinctBy { it.id }
                    when(newest) {
                        true -> unique.sortedByDescending { it.year }
                        false -> unique.sortedBy { it.year ?: Int.MAX_VALUE }
                        null -> unique.sortedBy { it.title.lowercase() }
                    }
                }
                Text("专辑 ${albums.size} " + when(newest) { null -> "⇅"; true -> "↓"; false -> "↑" }, fontWeight = FontWeight.Bold,
                    modifier = Modifier.clickable { newest = when (newest) { null -> true; true -> false; false -> null } }.padding(vertical = 12.dp))
                LazyColumn(contentPadding = PaddingValues(bottom = com.helium.musicplayer.ui.LocalPlayerInset.current),
                    verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    item {
                        Text("全部歌曲", fontSize = 14.sp, fontWeight = FontWeight.SemiBold,
                            color = if (selected == null) SaltTheme.colors.highlight else SaltTheme.colors.text,
                            modifier = Modifier.fillMaxWidth().clip(LocalHeliumCorners.current.cardShape)
                                .background(SaltTheme.colors.subBackground).clickable { onSelectAlbum(null) }.padding(10.dp))
                    }
                    items(albums, key = { it.id }) { album ->
                        val active = album.id == selected?.id
                        Column(Modifier.fillMaxWidth().clip(LocalHeliumCorners.current.cardShape)
                            .background(if (active) SaltTheme.colors.highlight.copy(alpha = 0.14f) else SaltTheme.colors.subBackground)
                            .clickable { if (active) onOpenAlbum(album) else onSelectAlbum(album) }.padding(8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            CoverArt(url = album.displayCover(), contentDescription = album.title,
                                cornerRadius = LocalHeliumCorners.current.small, isAlbumPlaceholder = true,
                                modifier = Modifier.width(60.dp).aspectRatio(1f))
                            Text(album.title, fontSize = 13.sp, maxLines = 2, overflow = TextOverflow.Ellipsis,
                                color = if (active) SaltTheme.colors.highlight else SaltTheme.colors.text)
                            Text(listOfNotNull(album.year?.toString(), "${album.songCount} 首").joinToString(" · "), fontSize = 11.sp, color = SaltTheme.colors.subText)
                        }
                    }
                }
            }
            Column(Modifier.weight(0.68f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("歌曲 · ${songs.size}", fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                    IconButton({ onPlay(songs.shuffled(), 0) }, enabled = songs.isNotEmpty()) {
                        Icon(Icons.Rounded.Shuffle, "随机播放", tint = SaltTheme.colors.highlight)
                    }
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
                    LazyColumn(state = songList, contentPadding = PaddingValues(bottom = com.helium.musicplayer.ui.LocalPlayerInset.current)) {
                        itemsIndexed(songs, key = { _, song -> song.id }) { index, song ->
                            TrackRow(track = song, isCurrent = currentId == song.id, isPlaying = isPlaying,
                                trackNumberPrefix = index + 1, showSourceBadge = false, compact = true,
                                subtitle = when {
                                    !song.artist.equals(artist.name, true) -> song.artist
                                    selected == null -> song.album
                                    else -> com.helium.musicplayer.ui.components.formatDuration(song.durationMs)
                                },
                                onClick = { onPlay(songs, index) }, onToggleStar = { onStar(song) },
                                onPlayNext = { onNext(song) }, onAddToQueue = { onQueue(song) })
                        }
                    }
                }
            }
        }
        }
        }
    }
    val artistForSheet = state.artist
    if (showAvatarPicker && artistForSheet != null) {
        ArtworkPickerSheet(
            name = artistForSheet.name, original = artistForSheet.coverArtUrl,
            kind = if (pickingPhoto) "写真" else "头像", offline = offline,
            albums = state.albums,
            canReset = if (pickingPhoto) portrait != null else !state.enrichment?.avatarUrl.isNullOrBlank(),
            onSearchCandidates = onSearchAvatarCandidates,
            onSelectImage = { url, label ->
                if (pickingPhoto) { portrait = url; prefs.edit().putString(photoKey,url).apply() }
                else onApplyManualAvatar(artistForSheet.name, url, label)
                showAvatarPicker = false
            },
            onResetToDefault = {
                if (pickingPhoto) { portrait = null; prefs.edit().remove(photoKey).apply() }
                else onResetAvatar(artistForSheet.name)
                showAvatarPicker = false
            },
            onDismiss = { showAvatarPicker = false }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, UnstableSaltUiApi::class)
@Composable
private fun ArtworkPickerSheet(
    name: String,
    original: String?,
    kind: String,
    offline: Boolean,
    albums: List<Album>,
    canReset: Boolean,
    onSearchCandidates: suspend (String) -> List<com.helium.musicplayer.data.metadata.CoverCandidate>,
    onSelectImage: (url: String, sourceLabel: String) -> Unit,
    onResetToDefault: () -> Unit,
    onDismiss: () -> Unit
) {
    val corners = com.helium.musicplayer.ui.theme.LocalHeliumCorners.current
    val scope = rememberCoroutineScope()
    var queryText by remember(name) { mutableStateOf(name) }
    var candidates by remember { mutableStateOf<List<com.helium.musicplayer.data.metadata.CoverCandidate>>(emptyList()) }
    var isSearching by remember { mutableStateOf(false) }
    var searchedOnce by remember { mutableStateOf(false) }

    val albumCovers = remember(albums, original) {
        buildList {
            original?.takeIf { it.isNotBlank() }?.let {
                add(Triple(it, "曲库原图", name))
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
                .verticalScroll(rememberScrollState()).padding(bottom = 26.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "更换「${name}」" + kind,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (canReset) {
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

            PhoneImageButton { onSelectImage(it, "手机相册") }
            if (albumCovers.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "从曲库选择",
                        color = SaltTheme.colors.subText,
                        fontSize = 12.sp
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(albumCovers, key = { it.first }) { (url, label, title) ->
                            Column(
                                modifier = Modifier
                                    .width(74.dp)
                                    .clip(corners.cardShape)
                                    .clickable { onSelectImage(url, label) },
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

            if (!offline) Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "搜索网络图片",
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
                            hint = "输入搜索关键词"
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
                        items(candidates.distinctBy { it.url }, key = { it.url }) { cand ->
                            Column(
                                modifier = Modifier
                                    .clip(corners.cardShape)
                                    .clickable { onSelectImage(cand.url, cand.sourceName) },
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
                        text = "未搜到候选图片，可尝试修改关键词",
                        color = SaltTheme.colors.subText,
                        fontSize = 12.sp
                    )
                }
            }


        }
    }
}

@OptIn(UnstableSaltUiApi::class)
@Composable
fun PlaylistDetailScreen(
    pureOffline: Boolean,
    candidates: List<Track>,
    onExport: (android.net.Uri, List<Track>) -> Unit,
    onCopy: (Playlist, List<Track>) -> Unit,
    onArrange: (Playlist, List<Track>, String?) -> Unit,
    onAdd: (Track) -> Unit,
    wifiOnly: Boolean,
    onWifi: (Boolean) -> Unit,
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
    val context = androidx.compose.ui.platform.LocalContext.current
    var reveal by remember(playlist?.id, isOfflineOrDisconnected) { mutableStateOf(false) }
    var manage by remember(playlist?.id) { mutableStateOf(false) }
    var download by remember(playlist?.id) { mutableStateOf(false) }
    val exportable = remember(state.tracks) { state.tracks.filter { it.isDownloadedOffline || (it.sourceId == "local" && it.streamUrl.isNotBlank()) } }
    val export = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.CreateDocument("audio/x-mpegurl")
    ) { uri -> if (uri != null) onExport(uri, exportable) }
    var arrange by remember(playlist?.id) { mutableStateOf(false) }
    val canEdit = state.canEdit && (playlist?.onDevice == true || !isOfflineOrDisconnected)
    val cached = if (isOfflineOrDisconnected) state.cached else state.cached + cachedTrackIds
    val playable = remember(state.tracks, cached, state.unavailable, isOfflineOrDisconnected) {
        state.tracks.filter { it.isDownloadedOffline || (it.id !in state.unavailable &&
            (it.sourceType == com.helium.musicplayer.core.model.SourceType.LOCAL || it.id in cached || !isOfflineOrDisconnected)) }
    }
    val allowed = remember(playable) { playable.map { it.id }.toSet() }
    val hidden = state.tracks.size - playable.size
    val queue = if (pureOffline) state.tracks.filter { it.id !in state.unavailable || it.isDownloadedOffline } else playable
    fun playList(songs: List<Track>, selected: Int? = null) {
        val start = selected ?: songs.indexOfFirst { it.id in allowed }
        if (start in songs.indices) onPlayTracks(songs, start)
    }
    val pending = remember(state.tracks, state.unavailable, activeDownloads.keys) { state.tracks.distinctBy { it.id }.filter { it.sourceType != com.helium.musicplayer.core.model.SourceType.LOCAL &&
        !it.isDownloadedOffline && it.id !in activeDownloads && it.id !in state.unavailable } }
    var showRenameDialog by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }
    var renameText by remember(playlist) { mutableStateOf(playlist?.name.orEmpty()) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .musicSurface()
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
            contentPadding = PaddingValues(bottom = com.helium.musicplayer.ui.LocalPlayerInset.current)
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
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                CoverArt(playlist.coverArtUrl ?: state.tracks.firstOrNull()?.coverArtUrl, playlist.name,
                                    Modifier.size(82.dp), cornerRadius = LocalHeliumCorners.current.medium)
                                Spacer(Modifier.width(12.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(playlist.name,maxLines=1,overflow=TextOverflow.Ellipsis,fontWeight=FontWeight.Bold,fontSize=18.sp)
                                    Text(playlist.sourceName + " · 共 ${state.tracks.size} 首", fontWeight = FontWeight.Bold)
                                    Text(when {
                                        state.error != null -> state.error
                                        isOfflineOrDisconnected -> "离线可播 ${playable.size} 首"
                                        state.tracks.isEmpty() -> "从歌曲菜单或曲库多选添加歌曲"
                                        else -> if (playlist.onDevice) playlist.comment ?: "本地歌单" else "在线歌单"
                                    }, color = SaltTheme.colors.subText, fontSize = 13.sp)
                                }
                                Box {
                                    IconButton({ manage = true }) { Icon(Icons.Rounded.MoreVert, "管理歌单", tint = SaltTheme.colors.text) }
                                    androidx.compose.material3.DropdownMenu(manage, { manage = false }, containerColor = SaltTheme.colors.subBackground) {
                                        if (state.tracks.isNotEmpty()) {
                                            androidx.compose.material3.DropdownMenuItem({ Text("复制到新歌单") }, {
                                                manage = false; onCopy(playlist, state.tracks)
                                            })
                                            if (exportable.isNotEmpty()) androidx.compose.material3.DropdownMenuItem({
                                                Text("导出 M3U8 · 本机 ${exportable.size} 首")
                                            }, { manage = false; export.launch(playlist.name + ".m3u8") })
                                            if (playlist.onDevice) androidx.compose.material3.DropdownMenuItem({ Text("编辑歌曲与封面") }, {
                                                manage = false; arrange = true
                                            })
                                        }
                                        if (canEdit) {
                                            androidx.compose.material3.DropdownMenuItem({ Text("重命名") }, {
                                                manage = false; renameText = playlist.name; showRenameDialog = true
                                            })
                                            androidx.compose.material3.DropdownMenuItem({ Text("删除歌单", color = androidx.compose.ui.graphics.Color(0xffcc4848)) }, {
                                                manage = false; showDeleteDialog = true
                                            })
                                        }
                                        if (!canEdit && state.tracks.isEmpty()) androidx.compose.material3.DropdownMenuItem({ Text("只读歌单") }, {}, enabled = false)
                                    }
                                }
                            }
                            if (playable.isNotEmpty()) Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Button(onClick = { playList(queue) }, text = "播放全部 · ${playable.size}", type = ButtonType.Highlight, modifier = Modifier.weight(1f))
                                Button(onClick = { playList(queue.shuffled()) }, text = "随机播放", type = ButtonType.Sub, modifier = Modifier.weight(1f))
                            }
                            if (hidden > 0) Text(if (reveal) "隐藏 $hidden 首不可播放歌曲" else "已隐藏 $hidden 首不可播放歌曲  ·  查看全部",
                                modifier = Modifier.fillMaxWidth().clickable { reveal = !reveal }.padding(vertical = 9.dp), color = SaltTheme.colors.highlight)
                            if (!isOfflineOrDisconnected && state.tracks.any { it.sourceId != "local" }) {
                                Text("↓  整单离线 · 待下载 ${pending.size} 首" + if (autoOffline) " · 自动补齐" else "",
                                    Modifier.fillMaxWidth().clickable { download = true }.padding(vertical = 8.dp), color = SaltTheme.colors.highlight)
                            }
                        }
                    }
                }
            }

            itemsIndexed(if (reveal) state.tracks else playable, key = { idx, t -> "${idx}_${t.id}" }) { index, track ->
                Column(
                    modifier = Modifier
                        .padding(horizontal = 12.dp)
                        .background(SaltTheme.colors.subBackground)
                ) {
                    val isCached = track.id in cached
                    val unavailable = track.id !in allowed
                    val reason = if (track.id in state.unavailable) "文件或音乐源不可用" else "未下载或未完整缓存"
                    TrackRow(
                        modifier = Modifier.graphicsLayer { alpha = if (unavailable) 0.52f else 1f },
                        subtitle = if (unavailable) "${track.artist} · $reason" else null,
                        onAddToPlaylist = { onAdd(track) },
                        track = track,
                        isCurrent = track.id == currentTrackId,
                        isPlaying = isPlaying,
                        isStreamCached = isCached,
                        showCacheBadge = showCacheBadges,

                        downloadProgress = activeDownloads[track.id],
                        onClick = {
                            if (unavailable) android.widget.Toast.makeText(context, reason, android.widget.Toast.LENGTH_SHORT).show()
                            else {
                                val shown = if (reveal) state.tracks else playable
                                val occurrence = shown.take(index).count { it.id == track.id }
                                playList(queue, queue.indices.filter { queue[it].id == track.id }.getOrNull(occurrence))
                            }
                        },
                        onToggleStar = if (isOfflineOrDisconnected || track.id in state.unavailable) null else ({ onToggleStar(track) }),
                        onPlayNext = if (unavailable) null else ({ onPlayNext(track) }),
                        onAddToQueue = if (unavailable) null else ({ onAddToQueue(track) }),
                        onDownloadOffline = if (isOfflineOrDisconnected || track.id in state.unavailable) null else ({ onDownloadTrack(track) }),
                        onDeleteOffline = { onDeleteOffline(track.id) },
                        onShowSpecs = { onShowSpecs(track) },
                        onStartTrackMix = if (isOfflineOrDisconnected || track.id in state.unavailable) null else ({ onStartTrackMix(track) }),
                        onStartArtistMix = if (isOfflineOrDisconnected || track.id in state.unavailable) null else ({ onStartArtistMix(track.artist) }),
                        onRemoveFromPlaylist = if (canEdit && playlist != null) {
                            { onRemoveTrackAt(playlist, if (reveal) index else state.tracks.indices.filter { state.tracks[it].id in allowed }[index]) }
                        } else null
                    )
                    if (index < state.tracks.lastIndex) {
                        ItemDivider(startIndent = 72.dp)
                    }
                }
            }
        }
    }

    if (arrange && playlist != null) ArrangeDialog(state.tracks, state.unavailable, candidates, { arrange = false }) { songs, cover ->
        onArrange(playlist, songs, cover)
        arrange = false
    }
    if (download && playlist != null && !isOfflineOrDisconnected) {
        var auto by remember { mutableStateOf(autoOffline) }
        var wifi by remember { mutableStateOf(wifiOnly) }
        val estimate = pending.sumOf { (it.bitRateKbps ?: 0).toLong() * it.durationMs / 8 }
        AlertDialog(onDismissRequest = { download = false }, containerColor = SaltTheme.colors.subBackground,
            title = { Text("整单离线", fontWeight = FontWeight.Bold) },
            text = {
                Column {
                    Text("本地 ${state.tracks.count { it.sourceId == "local" }} 首 · 已下载 ${state.tracks.count { it.isDownloadedOffline }} 首")
                    Text("待下载 ${pending.size} 首" + if (estimate > 0 && pending.all { it.bitRateKbps != null }) " · 约 ${com.helium.musicplayer.ui.components.formatFileSize(estimate)}" else "")
                    if (state.unavailable.isNotEmpty()) Text("已跳过不可用的音乐源", color = SaltTheme.colors.subText)
                    Row(verticalAlignment = Alignment.CenterVertically) { androidx.compose.material3.Checkbox(auto, { auto = it }); Text("自动补齐新增歌曲") }
                    Row(verticalAlignment = Alignment.CenterVertically) { androidx.compose.material3.Checkbox(wifi, { wifi = it }); Text("仅 Wi-Fi 下载（全局）") }
                }
            }, confirmButton = { TextButton({
                if (wifi != wifiOnly) onWifi(wifi)
                if (auto != autoOffline) onAutoOffline()
                if (!auto || autoOffline) onDownloadAll(pending, playlist.name)
                download = false
            }) { Text(if (pending.isEmpty()) "保存" else "开始下载", color = SaltTheme.colors.highlight) } },
            dismissButton = { TextButton({ download = false }) { Text("取消") } })
    }

    if (showRenameDialog && playlist != null && canEdit) {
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

    if (showDeleteDialog && playlist != null && canEdit) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            containerColor = SaltTheme.colors.subBackground,
            title = { Text("删除歌单", fontWeight = FontWeight.Bold) },
            text = { Text(if (playlist.onDevice) "删除本地歌单「${playlist.name}」？歌曲文件和服务器歌单都会保留。"
                else "确定从「${playlist.sourceName}」删除歌单「${playlist.name}」吗？") },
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
    }.distinctBy { it.id }
    if (fetched.isNotEmpty()) {
        val current = sourceSongs.associateBy { it.id }
        return fetched.distinctBy { it.id }.map { song -> current[song.id] ?: song }
    }
    return sourceSongs.filter { song ->
        if (!song.albumId.isNullOrBlank()) song.albumId == album.remoteId
        else song.album.equals(album.title, true) && song.artist.equals(artist.name, true)
    }.distinctBy { it.id }.sortedWith(compareBy({ it.discNumber ?: 1 }, { it.trackNumber ?: Int.MAX_VALUE }))
}

@OptIn(com.moriafly.salt.ui.UnstableSaltUiApi::class)
@Composable
private fun ArrangeDialog(initial: List<Track>, missing: Set<String>, candidates: List<Track>, close: () -> Unit, save: (List<Track>, String?) -> Unit) {
    var list by remember { mutableStateOf(initial) }
    var replace by remember { mutableStateOf<Track?>(null) }
    replace?.let { old ->
        var query by remember { mutableStateOf(old.title) }
        val hits = remember(query, list, candidates) {
            val used = list.map { it.id }.toSet()
            candidates.filter { it.id !in used && (it.title.contains(query, true) || it.artist.contains(query, true)) }
        }
        AlertDialog(onDismissRequest = { replace = null }, containerColor = SaltTheme.colors.subBackground,
            title = { Text("重新关联 · ${old.title}") },
            text = {
                Column {
                    ItemEdit(text = query, onChange = { query = it }, hint = "搜索当前曲库")
                    LazyColumn {
                        if (hits.isEmpty()) item { Text("当前曲库没有可选歌曲", color = SaltTheme.colors.subText) }
                        itemsIndexed(hits) { _, song ->
                            Column(Modifier.fillMaxWidth().clickable {
                                list = list.map { if (it.id == old.id) song else it }
                                replace = null
                            }.padding(vertical = 12.dp)) {
                                Text(song.title)
                                Text("${song.artist} · ${song.album} · ${song.sourceName}", fontSize = 12.sp, color = SaltTheme.colors.subText)
                            }
                        }
                    }
                }
            }, confirmButton = { TextButton({ replace = null }) { Text("取消") } })
        return
    }
    var cover by remember { mutableStateOf<String?>(null) }
    AlertDialog(onDismissRequest = close, containerColor = SaltTheme.colors.subBackground,
        title = { Text("编辑歌单 · ${list.size} 首", fontWeight = FontWeight.Bold) },
        text = {
            LazyColumn(Modifier.fillMaxWidth()) {
                itemsIndexed(list, key = { _, t -> t.id }) { i,t ->
                    Column(Modifier.padding(vertical = 6.dp)) {
                        Text(t.title, maxLines = 1, fontWeight = FontWeight.Bold)
                        if (t.id in missing) Text("音乐源不可用 · 重新关联", Modifier.clickable { replace = t }.padding(vertical = 8.dp),
                            color = SaltTheme.colors.highlight, fontSize = 13.sp)
                        Row {
                            TextButton({ cover = t.id }) { Text(if (cover == t.id) "已选封面" else "设封面", fontSize = 12.sp) }
                            for (d in listOf(-1,1)) TextButton({ list = list.toMutableList().apply { add(i+d, removeAt(i)) } },
                                modifier = Modifier.weight(1f), enabled = i+d in list.indices) { Text(if (d < 0) "↑" else "↓") }
                            TextButton({ list = list - t }) { Text("移除", fontSize = 12.sp) }
                        }
                    }
                }
            }
        }, confirmButton = { TextButton({ save(list, cover) }) { Text("保存", color = SaltTheme.colors.highlight) } },
        dismissButton = { TextButton(close) { Text("取消") } })
}
