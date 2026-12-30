package com.helium.musicplayer.ui.screens

import com.helium.musicplayer.ui.theme.musicSurface
import com.helium.musicplayer.ui.theme.sharedArtwork

import androidx.compose.foundation.background
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckBox
import androidx.compose.material.icons.rounded.CheckBoxOutlineBlank
import androidx.compose.material.icons.rounded.CloudQueue
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.helium.musicplayer.core.model.Album
import com.helium.musicplayer.core.model.AlbumListType
import com.helium.musicplayer.core.model.Artist
import com.helium.musicplayer.core.model.Playlist
import com.helium.musicplayer.core.model.SourceType
import com.helium.musicplayer.core.model.Track
import com.helium.musicplayer.data.AppPreferences
import com.helium.musicplayer.source.local.LocalMusicSource
import com.helium.musicplayer.ui.LibraryTab
import com.helium.musicplayer.ui.LibraryUiState
import com.helium.musicplayer.ui.components.AlphabetIndexBar
import com.helium.musicplayer.ui.components.CoverArt
import com.helium.musicplayer.ui.components.FilterPill
import com.helium.musicplayer.ui.components.SourceChipBadge
import com.helium.musicplayer.ui.components.TopBarActionIconButton
import com.helium.musicplayer.ui.components.TrackRow
import com.helium.musicplayer.ui.components.UnifiedPageTopBar
import com.moriafly.salt.ui.Button
import com.moriafly.salt.ui.ButtonType
import com.moriafly.salt.ui.Item
import com.moriafly.salt.ui.ItemDivider
import com.moriafly.salt.ui.ItemEdit
import com.moriafly.salt.ui.ItemInfo
import com.moriafly.salt.ui.ItemInfoType
import com.moriafly.salt.ui.RoundedColumn
import com.moriafly.salt.ui.SaltTheme
import com.moriafly.salt.ui.Text
import com.moriafly.salt.ui.UnstableSaltUiApi
import kotlinx.coroutines.launch

@Composable
private fun LibraryMenu(label: String, options: List<String>, select: (Int) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box {
        Text(label, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
            color = SaltTheme.colors.highlight, fontSize = 14.sp, fontWeight = FontWeight.SemiBold,
            modifier = Modifier.clickable { open = true }.padding(horizontal = 8.dp, vertical = 12.dp))
        androidx.compose.material3.DropdownMenu(open, { open = false }, containerColor = SaltTheme.colors.subBackground) {
            options.forEachIndexed { i, text ->
                androidx.compose.material3.DropdownMenuItem({ Text(if (label == "$text ▾") "✓  $text" else text) }, { open = false; select(i) })
            }
        }
    }
}

private enum class TrackSortOption(val label: String) {
    DEFAULT("默认"),
    RECENT_ADDED("最近添加"),
    MOST_PLAYED("播放最多"),
    TITLE("按标题"),
    ARTIST("按歌手"), YEAR("发行年份"), ALBUM("按专辑"), LAST("最近播放"), LENGTH("时长")
}

private enum class TrackFilterOption(val label: String) {
    ALL("全部"),
    LOSSLESS("无损"), LOSSY("有损"), HIRES("Hi-Res"), NOT_DOWNLOADED("未下载"), UNSTARRED("未收藏"),
    OFFLINE("已离线"), CACHED("已缓存"), STARRED("已收藏"), FORMAT("格式")
}

@OptIn(UnstableSaltUiApi::class, androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun LibraryScreen(
    locateRequest: Int,
    onVisibleSong: (Boolean) -> Unit,
    onTrackListScrolling: (Boolean) -> Unit = {},
    preferences: AppPreferences,
    libraryState: LibraryUiState,
    artistAvatarMap: Map<String, String> = emptyMap(),
    cachedTrackIds: Set<String> = emptySet(),
    isOfflineOrDisconnected: Boolean = false,
    currentTrackId: String?,
    isPlaying: Boolean = false,
    activeDownloads: Map<String, Float>,
    writablePlaylistSources: List<Pair<String, String>>,
    hasLocalAudioPermission: Boolean,
    onOpenSearch: () -> Unit = {},
    onEnsureArtistAvatar: (Artist) -> Unit = {},
    onRequestLocalPermission: () -> Unit,
    onRefresh: () -> Unit,
    onLoadMoreTracks: () -> Unit,
    onLoadMoreAlbums: () -> Unit,
    onSelectSourceFilter: (String) -> Unit,
    onSelectTab: (LibraryTab) -> Unit,
    onSelectAlbumListType: (AlbumListType) -> Unit,
    onPlayTracks: (List<Track>, Int) -> Unit,
    onPlayNext: (Track) -> Unit,
    onAddToQueue: (Track) -> Unit,
    onPlayNextBatch: (List<Track>) -> Unit = {},
    onAddMany: (List<Track>) -> Unit,
    onAddToQueueBatch: (List<Track>) -> Unit = {},
    onDownloadBatch: (List<Track>, String) -> Unit = { _, _ -> },
    onAddToPlaylist: (Track) -> Unit,
    onDownloadOffline: (Track) -> Unit,
    onStartTrackMix: (Track) -> Unit = {},
    onStartArtistMix: (String) -> Unit = {},
    onDeleteOffline: (String) -> Unit,
    onShowSpecs: (Track) -> Unit,
    onToggleStar: (Track) -> Unit,
    onOpenAlbum: (Album) -> Unit,
    onOpenArtist: (Artist) -> Unit,
    onOpenPlaylist: (Playlist) -> Unit,
    onCreatePlaylist: () -> Unit,
    onAddServer: () -> Unit,
    modifier: Modifier = Modifier
) {
    var compactHeader by remember(libraryState.selectedTab, preferences.selectedSourceFilter) { mutableStateOf(false) }
    val sources = buildList {
        add(AppPreferences.SOURCE_FILTER_ALL to "全部来源")
        if (preferences.localEnabled) add(LocalMusicSource.SOURCE_ID to "本地音乐")
        preferences.servers.filter { it.enabled }.forEach { add(it.id to it.name.ifBlank { it.type.displayLabel }) }
    }
    val currentSourceLabel = sources.find { it.first == preferences.selectedSourceFilter }?.second ?: "全部来源"
    Column(modifier.fillMaxSize().musicSurface()) {
        UnifiedPageTopBar(
            title = "曲库",
            showDivider = compactHeader
        ) {
            Box {
                var sourceMenuOpen by remember { mutableStateOf(false) }
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(SaltTheme.colors.text.copy(alpha = 0.065f))
                        .clickable { sourceMenuOpen = true }
                        .padding(horizontal = 11.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = currentSourceLabel,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        color = SaltTheme.colors.text,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.widthIn(max = 96.dp)
                    )
                    Icon(
                        imageVector = Icons.Rounded.KeyboardArrowDown,
                        contentDescription = "切换来源",
                        tint = SaltTheme.colors.subText,
                        modifier = Modifier.size(16.dp)
                    )
                }
                androidx.compose.material3.DropdownMenu(
                    expanded = sourceMenuOpen,
                    onDismissRequest = { sourceMenuOpen = false },
                    containerColor = SaltTheme.colors.subBackground
                ) {
                    sources.forEach { (id, label) ->
                        val selected = id == preferences.selectedSourceFilter
                        androidx.compose.material3.DropdownMenuItem(
                            text = { Text(if (selected) "✓  $label" else label) },
                            onClick = {
                                sourceMenuOpen = false
                                onSelectSourceFilter(id)
                            }
                        )
                    }
                }
            }
            TopBarActionIconButton(
                icon = Icons.Rounded.Search,
                contentDescription = "搜索",
                onClick = onOpenSearch
            )
            Box {
                var moreOpen by remember { mutableStateOf(false) }
                TopBarActionIconButton(
                    icon = Icons.Rounded.MoreVert,
                    contentDescription = "更多",
                    onClick = { moreOpen = true }
                )
                androidx.compose.material3.DropdownMenu(
                    expanded = moreOpen,
                    onDismissRequest = { moreOpen = false },
                    containerColor = SaltTheme.colors.subBackground
                ) {
                    androidx.compose.material3.DropdownMenuItem(
                        text = { Text("添加音乐源") },
                        onClick = { moreOpen = false; onAddServer() }
                    )
                    androidx.compose.material3.DropdownMenuItem(
                        text = { Text("同步曲库") },
                        onClick = { moreOpen = false; onRefresh() }
                    )
                }
            }
        }
        com.helium.musicplayer.ui.components.HeliumPullToRefreshBox(libraryState.isRefreshing, onRefresh, Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {

            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                items(LibraryTab.entries) { tab ->
                    val selected = tab == libraryState.selectedTab
                    Column(
                        modifier = Modifier
                            .clickable { onSelectTab(tab) }
                            .padding(vertical = 4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = tab.label,
                            color = if (selected) SaltTheme.colors.highlight else SaltTheme.colors.subText,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            fontSize = 15.sp
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Box(
                            modifier = Modifier
                                .width(20.dp)
                                .height(3.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(
                                    if (selected) SaltTheme.colors.highlight else SaltTheme.colors.background
                                )
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            if (preferences.localEnabled && !hasLocalAudioPermission &&
                (preferences.selectedSourceFilter == AppPreferences.SOURCE_FILTER_ALL ||
                    preferences.selectedSourceFilter == LocalMusicSource.SOURCE_ID)
            ) {
                RoundedColumn {
                    Item(
                        onClick = onRequestLocalPermission,
                        text = "授予本地音频权限",
                        sub = "允许扫描设备中的本地音乐文件",
                        iconPainter = rememberVectorPainter(Icons.Rounded.FolderOpen)
                    )
                }
            }

            if (libraryState.errors.isNotEmpty()) {
                RoundedColumn {
                    ItemInfo(
                        text = libraryState.errors.joinToString("\n"),
                        infoType = ItemInfoType.Warning
                    )
                }
            }

            if (libraryState.isLoading) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.TopCenter
                ) {
                    com.helium.musicplayer.ui.components.TrackListSkeleton(count = 9)
                }
            } else {
                Box(modifier = Modifier.weight(1f)) {
                    val showAddServerAction = preferences.servers.none { it.enabled }
                    androidx.compose.runtime.key(preferences.selectedSourceFilter) {
                        when (libraryState.selectedTab) {
                        LibraryTab.TRACKS -> TracksListContent(
                            locateRequest = locateRequest,
                            onVisibleSong = onVisibleSong,
                            onScrolled = { compactHeader = it },
                            onScrollingChanged = onTrackListScrolling,
                            detailed = preferences.detailedRows,
                            showSource = preferences.detailedRows || preferences.selectedSourceFilter == AppPreferences.SOURCE_FILTER_ALL,
                            onRetrySync = onRefresh,
                            tracks = libraryState.tracks,
                            totalCount = libraryState.displayTrackCount,
                            currentTrackId = currentTrackId,
                            isPlaying = isPlaying,
                            activeDownloads = activeDownloads,
                            cachedTrackIds = cachedTrackIds,
                            showCacheBadges = preferences.showCacheBadgesOnline || isOfflineOrDisconnected,
                            isOfflineOrDisconnected = isOfflineOrDisconnected,
                            hasMore = libraryState.hasMoreTracks,
                            isLoadingMore = libraryState.isLoadingMoreTracks,
                            showAddServerAction = showAddServerAction,
                            enableSortAndFilter = true,
                            onLoadMore = onLoadMoreTracks,
                            onPlayTracks = onPlayTracks,
                            onPlayNext = onPlayNext,
                            onAddToQueue = onAddToQueue,
                            onPlayNextBatch = onPlayNextBatch,
                            onAddMany = onAddMany,
                            onAddToQueueBatch = onAddToQueueBatch,
                            onDownloadBatch = onDownloadBatch,
                            onAddToPlaylist = onAddToPlaylist,
                            onDownloadOffline = onDownloadOffline,
                            onDeleteOffline = onDeleteOffline,
                            onStartTrackMix = onStartTrackMix,
                            onStartArtistMix = onStartArtistMix,
                            onShowSpecs = onShowSpecs,
                            onToggleStar = onToggleStar,
                            onAddServer = onAddServer
                        )

                        LibraryTab.ALBUMS -> AlbumsGridContent(
                            albums = libraryState.albums,
                            selectedType = libraryState.albumListType,
                            hasMore = libraryState.hasMoreAlbums,
                            isLoadingMore = libraryState.isLoadingMoreAlbums,
                            showAddServerAction = showAddServerAction,
                            onLoadMore = onLoadMoreAlbums,
                            onSelectType = onSelectAlbumListType,
                            onOpenAlbum = onOpenAlbum,
                            onAddServer = onAddServer
                        )

                        LibraryTab.ARTISTS -> ArtistsListContent(
                            artists = libraryState.artists,
                            artistAvatarMap = artistAvatarMap,
                            showAddServerAction = showAddServerAction,
                            onOpenArtist = onOpenArtist,
                            onEnsureArtistAvatar = onEnsureArtistAvatar,
                            onAddServer = onAddServer
                        )

                        LibraryTab.PLAYLISTS -> PlaylistsListContent(
                            playlists = libraryState.playlists,
                            writableSources = writablePlaylistSources,
                            showAddServerAction = showAddServerAction,
                            onOpenPlaylist = onOpenPlaylist,
                            onCreatePlaylist = onCreatePlaylist,
                            onAddServer = onAddServer
                        )

                        LibraryTab.STARRED -> TracksListContent(
                            locateRequest = locateRequest,
                            onVisibleSong = onVisibleSong,
                            onScrolled = { compactHeader = it },
                            onScrollingChanged = onTrackListScrolling,
                            detailed = preferences.detailedRows,
                            showSource = preferences.detailedRows || preferences.selectedSourceFilter == AppPreferences.SOURCE_FILTER_ALL,
                            onRetrySync = onRefresh,
                            tracks = libraryState.starredTracks,
                            totalCount = libraryState.starredTracks.size,
                            currentTrackId = currentTrackId,
                            isPlaying = isPlaying,
                            activeDownloads = activeDownloads,
                            cachedTrackIds = cachedTrackIds,
                            showCacheBadges = preferences.showCacheBadgesOnline || isOfflineOrDisconnected,
                            isOfflineOrDisconnected = isOfflineOrDisconnected,
                            hasMore = false,
                            isLoadingMore = false,
                            showAddServerAction = false,
                            enableSortAndFilter = true,
                            onLoadMore = {},
                            onPlayTracks = onPlayTracks,
                            onPlayNext = onPlayNext,
                            onAddToQueue = onAddToQueue,
                            onPlayNextBatch = onPlayNextBatch,
                            onAddMany = onAddMany,
                            onAddToQueueBatch = onAddToQueueBatch,
                            onDownloadBatch = onDownloadBatch,
                            onAddToPlaylist = onAddToPlaylist,
                            onDownloadOffline = onDownloadOffline,
                            onDeleteOffline = onDeleteOffline,
                            onStartTrackMix = onStartTrackMix,
                            onStartArtistMix = onStartArtistMix,
                            onShowSpecs = onShowSpecs,
                            onToggleStar = onToggleStar,
                            onAddServer = onAddServer,
                            emptyTitle = "暂无收藏歌曲",
                            emptySubtitle = "点击红心即可收藏，本地收藏自动持久化，远程收藏同步至服务器"
                        )
                        }
                    }
                }
            }
        }
    }
    }
}

@OptIn(UnstableSaltUiApi::class)
@Composable
private fun TracksListContent(
    onScrolled: (Boolean) -> Unit,
    onScrollingChanged: (Boolean) -> Unit = {},
    detailed: Boolean,
    showSource: Boolean,
    locateRequest: Int,
    onVisibleSong: (Boolean) -> Unit,
    onRetrySync: () -> Unit,
    tracks: List<Track>,
    totalCount: Int,
    currentTrackId: String?,
    isPlaying: Boolean = false,
    activeDownloads: Map<String, Float>,
    cachedTrackIds: Set<String> = emptySet(),
    showCacheBadges: Boolean = true,
    isOfflineOrDisconnected: Boolean = false,
    hasMore: Boolean,
    isLoadingMore: Boolean,
    showAddServerAction: Boolean,
    enableSortAndFilter: Boolean = false,
    onLoadMore: () -> Unit,
    onPlayTracks: (List<Track>, Int) -> Unit,
    onPlayNext: (Track) -> Unit,
    onAddToQueue: (Track) -> Unit,
    onPlayNextBatch: (List<Track>) -> Unit = {},
    onAddMany: (List<Track>) -> Unit,
    onAddToQueueBatch: (List<Track>) -> Unit = {},
    onDownloadBatch: (List<Track>, String) -> Unit = { _, _ -> },
    onAddToPlaylist: (Track) -> Unit,
    onDownloadOffline: (Track) -> Unit,
    onDeleteOffline: (String) -> Unit,
    onStartTrackMix: (Track) -> Unit = {},
    onStartArtistMix: (String) -> Unit = {},
    onShowSpecs: (Track) -> Unit,
    onToggleStar: (Track) -> Unit,
    onAddServer: () -> Unit,
    emptyTitle: String = "曲库还是空的",
    emptySubtitle: String = "你可以添加 Navidrome / Jellyfin / WebDAV 远程源，或授予本地音频权限扫描设备歌曲"
) {
    if (tracks.isEmpty()) {
        EmptyLibraryCard(
            title = emptyTitle,
            subtitle = emptySubtitle,
            showAddServerAction = showAddServerAction,
            onAddServer = onAddServer
        )
        return
    }

    var sortOption by remember { mutableStateOf(TrackSortOption.DEFAULT) }
    var filters by remember { mutableStateOf(setOf<TrackFilterOption>()) }
    var fromYear by remember { mutableStateOf("") }
    var toYear by remember { mutableStateOf("") }
    var showFilters by remember { mutableStateOf(false) }
    val filtering = filters.isNotEmpty() || fromYear.isNotEmpty() || toYear.isNotEmpty()
    val swipe = com.helium.musicplayer.ui.theme.LocalVisuals.current.swipe
    var multiSelectMode by remember { mutableStateOf(false) }
    var selectedIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    val listState = rememberLazyListState()
    var reverse by remember { mutableStateOf(false) }
    var format by remember { mutableStateOf("") }
    val formats = remember(tracks) { tracks.mapNotNull { it.suffix?.uppercase() }.distinct().sorted() }
    val displayedTracks = remember(tracks, sortOption, filters, reverse, format, cachedTrackIds, fromYear, toYear) {
        val filtered = tracks.filter { t ->
            (fromYear.isEmpty() || (t.year ?: 0) >= (fromYear.toIntOrNull() ?: 0)) &&
            (toYear.isEmpty() || (t.year ?: Int.MAX_VALUE) <= (toYear.toIntOrNull() ?: Int.MAX_VALUE)) &&
            filters.all { when (it) {
                TrackFilterOption.ALL -> true
                TrackFilterOption.LOSSLESS -> t.isLosslessFormat
                TrackFilterOption.LOSSY -> !t.isLosslessFormat
                TrackFilterOption.HIRES -> t.isLosslessFormat && ((t.bitDepth ?: 0) > 16 || (t.sampleRateHz ?: 0) > 48000)
                TrackFilterOption.CACHED -> t.id in cachedTrackIds
                TrackFilterOption.STARRED -> t.isStarred
                TrackFilterOption.UNSTARRED -> !t.isStarred
                TrackFilterOption.FORMAT -> t.suffix.equals(format, true)
                TrackFilterOption.OFFLINE -> t.sourceType == SourceType.LOCAL || t.isDownloadedOffline
                TrackFilterOption.NOT_DOWNLOADED -> t.sourceType != SourceType.LOCAL && !t.isDownloadedOffline
            } }
        }
        when (sortOption) {
            TrackSortOption.LAST -> filtered.sortedByDescending { it.lastPlayedMs }
            TrackSortOption.LENGTH -> filtered.sortedBy { it.durationMs }
            TrackSortOption.ALBUM -> filtered.sortedBy { it.album.lowercase() }
            TrackSortOption.DEFAULT -> filtered
            TrackSortOption.RECENT_ADDED -> filtered.sortedByDescending { it.createdMs ?: 0L }
            TrackSortOption.MOST_PLAYED -> filtered.sortedByDescending { it.playCount }
            TrackSortOption.TITLE -> filtered.sortedBy { it.displayTitle.lowercase() }
            TrackSortOption.YEAR -> filtered.sortedByDescending { it.year }
            TrackSortOption.ARTIST -> filtered.sortedBy { it.artist.lowercase() }
        }.let { if (reverse) it.asReversed() else it }
    }
    LaunchedEffect(listState) {
        androidx.compose.runtime.snapshotFlow { listState.firstVisibleItemIndex > 1 }.collect { onScrolled(it) }
    }
    LaunchedEffect(listState) {
        androidx.compose.runtime.snapshotFlow { listState.isScrollInProgress }.collect { onScrollingChanged(it) }
    }
    LaunchedEffect(listState, currentTrackId) {
        androidx.compose.runtime.snapshotFlow {
            val layout = listState.layoutInfo
            layout.visibleItemsInfo.any { it.key == currentTrackId && it.offset >= layout.viewportStartOffset &&
                it.offset + it.size <= layout.viewportEndOffset - layout.afterContentPadding }
        }.collect { onVisibleSong(it) }
    }
    androidx.compose.runtime.DisposableEffect(Unit) { onDispose { onVisibleSong(false); onScrolled(false); onScrollingChanged(false) } }
    var flash by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(flash) { if (flash != null) { kotlinx.coroutines.delay(850); flash = null } }

    val context = androidx.compose.ui.platform.LocalContext.current
    if (showFilters) androidx.compose.material3.AlertDialog(onDismissRequest = { showFilters = false },
        containerColor = SaltTheme.colors.subBackground, shape = SaltTheme.shapes.large,
        title = { Text("筛选歌曲 · ${displayedTracks.size} 首", fontWeight = FontWeight.Bold) },
        text = {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                val groups = listOf("音质" to listOf(TrackFilterOption.LOSSLESS, TrackFilterOption.LOSSY, TrackFilterOption.HIRES),
                    "可用状态" to listOf(TrackFilterOption.OFFLINE, TrackFilterOption.CACHED, TrackFilterOption.NOT_DOWNLOADED),
                    "收藏" to listOf(TrackFilterOption.STARRED, TrackFilterOption.UNSTARRED))
                groups.forEach { (title,options) -> item {
                    Text(title, color = SaltTheme.colors.subText)
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        options.forEach { option ->
                            FilterPill(option.label, option in filters, {
                                filters = if (option in filters) filters - option else (filters - options.toSet()) + option
                            }, Modifier.weight(1f))
                        }
                    }
                } }
                item {
                    LibraryMenu("格式 · " + format.ifBlank { "全部" } + " ▾", listOf("全部") + formats) {
                        format = formats.getOrNull(it - 1).orEmpty()
                        filters = if (it == 0) filters - TrackFilterOption.FORMAT else filters + TrackFilterOption.FORMAT
                    }
                    Text("发行年份", color = SaltTheme.colors.subText)
                    Row {
                        Box(Modifier.weight(1f)) { com.moriafly.salt.ui.ItemEdit(text = fromYear, onChange = { fromYear = it.filter(Char::isDigit).take(4) }, hint = "起始") }
                        Box(Modifier.weight(1f)) { com.moriafly.salt.ui.ItemEdit(text = toYear, onChange = { toYear = it.filter(Char::isDigit).take(4) }, hint = "截止") }
                    }
                }
            }
        }, confirmButton = { TextButton({ showFilters = false }) { Text("显示结果", color = SaltTheme.colors.highlight) } },
        dismissButton = { TextButton({ filters = emptySet(); format = ""; fromYear = ""; toYear = "" }) { Text("重置") } })
    var seenRequest by remember { mutableStateOf(locateRequest) }
    var requestedAtSize by remember(locateRequest) { mutableStateOf(-1) }
    LaunchedEffect(locateRequest, filtering, isLoadingMore, tracks.size) {
        if (seenRequest == locateRequest || currentTrackId == null) return@LaunchedEffect
        if (isLoadingMore) return@LaunchedEffect
        if (tracks.none { it.id == currentTrackId }) {
            if (hasMore && tracks.size != requestedAtSize) {
                requestedAtSize = tracks.size
                onLoadMore()
                return@LaunchedEffect
            }
            seenRequest = locateRequest
            android.widget.Toast.makeText(context, "当前歌曲不在已加载的列表中，请检查音乐源或继续加载", android.widget.Toast.LENGTH_SHORT).show()
            return@LaunchedEffect
        }
        val index = displayedTracks.indexOfFirst { it.id == currentTrackId }
        if (index < 0) {
            filters = emptySet(); fromYear = ""; toYear = ""
            return@LaunchedEffect
        }
        seenRequest = locateRequest
        val headerCount = if (enableSortAndFilter) 2 else 1
        val target = headerCount + index
        listState.animateScrollToItem(target, -listState.layoutInfo.viewportSize.height / 3)
        flash = currentTrackId
    }

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = com.helium.musicplayer.ui.LocalPlayerInset.current)
        ) {
            if (enableSortAndFilter) {
                item(key = "filter_sort_row") {
                    Row(Modifier.fillMaxWidth().padding(horizontal = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(if (filtering) "筛选 · ${displayedTracks.size}" else "筛选 ▾",
                            Modifier.clickable { showFilters = true }.padding(10.dp), color = SaltTheme.colors.highlight, fontSize = 13.sp)
                        LibraryMenu("${sortOption.label} ▾", TrackSortOption.entries.map { it.label }) {
                            sortOption = TrackSortOption.entries[it]
                            reverse = false
                        }
                        val desc = sortOption in listOf(TrackSortOption.LAST, TrackSortOption.YEAR, TrackSortOption.MOST_PLAYED, TrackSortOption.RECENT_ADDED)
                        Text(if (sortOption == TrackSortOption.DEFAULT) (if (reverse) "逆序" else "顺序")
                            else if (desc != reverse) "↓ 降序" else "↑ 升序", fontSize = 13.sp,
                            modifier = Modifier.clickable { reverse = !reverse }.padding(8.dp))
                    }
                }
            }

            if (multiSelectMode) {
                item(key = "multiselect_bar") {
                    val chosenTracks = displayedTracks.filter { it.id in selectedIds }
                    val barShape = com.helium.musicplayer.ui.theme.LocalHeliumCorners.current.cardShape
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 6.dp)
                            .clip(barShape)
                            .background(SaltTheme.colors.highlight.copy(alpha = 0.12f))
                            .border(Dp.Hairline, SaltTheme.colors.highlight.copy(alpha = 0.4f), barShape)
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "已选 ${chosenTracks.size} 首歌曲",
                                fontWeight = FontWeight.SemiBold,
                                color = SaltTheme.colors.highlight,
                                fontSize = 13.sp
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                Text(
                                    text = if (selectedIds.size == displayedTracks.size) "全不选" else "全选",
                                    color = SaltTheme.colors.highlight,
                                    fontSize = 12.sp,
                                    modifier = Modifier.clickable {
                                        selectedIds = if (selectedIds.size == displayedTracks.size) {
                                            emptySet()
                                        } else {
                                            displayedTracks.map { it.id }.toSet()
                                        }
                                    }
                                )
                                Text(
                                    text = "完成",
                                    color = SaltTheme.colors.subText,
                                    fontSize = 12.sp,
                                    modifier = Modifier.clickable {
                                        multiSelectMode = false
                                        selectedIds = emptySet()
                                    }
                                )
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilterPill("存歌单", chosenTracks.isNotEmpty(), {
                                if (chosenTracks.isNotEmpty()) onAddMany(chosenTracks)
                            }, Modifier.weight(1f))
                            FilterPill(
                                label = "下一首播",
                                selected = chosenTracks.isNotEmpty(),
                                onClick = {
                                    if (chosenTracks.isNotEmpty()) {
                                        onPlayNextBatch(chosenTracks)
                                        multiSelectMode = false
                                        selectedIds = emptySet()
                                    }
                                },
                                modifier = Modifier.weight(1f)
                            )
                            FilterPill(
                                label = "加入队列",
                                selected = chosenTracks.isNotEmpty(),
                                onClick = {
                                    if (chosenTracks.isNotEmpty()) {
                                        onAddToQueueBatch(chosenTracks)
                                        multiSelectMode = false
                                        selectedIds = emptySet()
                                    }
                                },
                                modifier = Modifier.weight(1f)
                            )
                            FilterPill(
                                label = "批量下载",
                                selected = chosenTracks.isNotEmpty(),
                                onClick = {
                                    if (chosenTracks.isNotEmpty()) {
                                        onDownloadBatch(chosenTracks, "已选 ${chosenTracks.size} 首")
                                        multiSelectMode = false
                                        selectedIds = emptySet()
                                    }
                                },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            } else {
                item(key = "count_header") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = when {
                                filtering -> "筛选出 ${displayedTracks.size} 首歌曲"
                                totalCount > tracks.size -> "已加载 ${tracks.size} / 共 $totalCount 首歌曲"
                                else -> "共 ${tracks.size} 首歌曲"
                            },
                            color = SaltTheme.colors.subText,
                            style = SaltTheme.textStyles.sub
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Box(
                                modifier = Modifier
                                    .clip(com.helium.musicplayer.ui.theme.LocalHeliumCorners.current.smallShape)
                                    .background(SaltTheme.colors.subBackground)
                                    .border(Dp.Hairline, SaltTheme.colors.stroke, com.helium.musicplayer.ui.theme.LocalHeliumCorners.current.smallShape)
                                    .clickable {
                                        multiSelectMode = true
                                        selectedIds = emptySet()
                                    }
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = "多选",
                                    color = SaltTheme.colors.text,
                                    style = SaltTheme.textStyles.sub
                                )
                            }
                            Row(
                                modifier = Modifier
                                    .clip(com.helium.musicplayer.ui.theme.LocalHeliumCorners.current.smallShape)
                                    .background(SaltTheme.colors.highlight.copy(alpha = 0.12f))
                                    .clickable {
                                        if (displayedTracks.isNotEmpty()) onPlayTracks(displayedTracks.shuffled(), 0)
                                    }
                                    .padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Shuffle,
                                    contentDescription = "随机播放",
                                    tint = SaltTheme.colors.highlight,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "随机播放",
                                    color = SaltTheme.colors.highlight,
                                    style = SaltTheme.textStyles.sub,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
            }

            itemsIndexed(displayedTracks, key = { _, t -> t.id }) { index, track ->
                if (hasMore && !filtering && index >= displayedTracks.lastIndex - 10) {
                    LaunchedEffect(displayedTracks.size) { onLoadMore() }
                }
                val isSelected = track.id in selectedIds
                val highlight by androidx.compose.animation.core.animateFloatAsState(if (flash == track.id) 0.18f else 0f, label = "locate")
                Column(
                    modifier = Modifier.animateItem()
                        .padding(horizontal = 12.dp)
                        .background(
                            if (highlight > 0f) SaltTheme.colors.highlight.copy(alpha = highlight) else if (multiSelectMode && isSelected) {
                                SaltTheme.colors.highlight.copy(alpha = 0.08f)
                            } else {
                                SaltTheme.colors.subBackground
                            }
                        )
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (multiSelectMode) {
                            Icon(
                                imageVector = if (isSelected) Icons.Rounded.CheckBox else Icons.Rounded.CheckBoxOutlineBlank,
                                contentDescription = "选择",
                                tint = if (isSelected) SaltTheme.colors.highlight else SaltTheme.colors.subText,
                                modifier = Modifier
                                    .padding(start = 10.dp)
                                    .size(22.dp)
                                    .clickable {
                                        selectedIds = if (isSelected) selectedIds - track.id else selectedIds + track.id
                                    }
                            )
                        }
                        Box(modifier = Modifier.weight(1f)) {
                            val isCached = track.id in cachedTrackIds
                            val isDimmed = isOfflineOrDisconnected &&
                                track.sourceType != SourceType.LOCAL &&
                                !track.isDownloadedOffline &&
                                !isCached
                            TrackRow(
                                modifier = if (!swipe || multiSelectMode) Modifier else Modifier.pointerInput(track.id) {
                                    var drag = 0f
                                    detectHorizontalDragGestures(onDragStart = { drag = 0f }, onDragEnd = {
                                        if (drag < -76.dp.toPx()) onAddToPlaylist(track)
                                    }) { change, amount -> drag += amount; change.consume() }
                                },
                                track = track,
                                isCurrent = track.id == currentTrackId,
                                isPlaying = isPlaying,
                                showSourceBadge = showSource, detailed = detailed,
                                isStreamCached = isCached,
                                showCacheBadge = showCacheBadges,
                                isDimmedOffline = isDimmed,
                                downloadProgress = activeDownloads[track.id],
                                onClick = {
                                    if (multiSelectMode) {
                                        selectedIds = if (isSelected) selectedIds - track.id else selectedIds + track.id
                                    } else {
                                        onPlayTracks(displayedTracks, index)
                                    }
                                },
                                onToggleStar = { onToggleStar(track) },
                                onPlayNext = { onPlayNext(track) },
                                onAddToQueue = { onAddToQueue(track) },
                                onAddToPlaylist = { onAddToPlaylist(track) },
                                onDownloadOffline = { onDownloadOffline(track) },
                                onDeleteOffline = { onDeleteOffline(track.id) },
                                onShowSpecs = { onShowSpecs(track) },
                                onStartTrackMix = { onStartTrackMix(track) },
                                onStartArtistMix = { onStartArtistMix(track.artist) }
                            )
                        }
                    }
                    if (index < displayedTracks.lastIndex) {
                        ItemDivider(startIndent = 72.dp)
                    }
                }
            }

            if (!isLoadingMore && !filtering && (hasMore || totalCount > tracks.size)) {
                item(key = "tracks_retry") {
                    androidx.compose.material3.TextButton(
                        modifier = Modifier.fillMaxWidth(),
                        onClick = if (hasMore) onLoadMore else onRetrySync
                    ) {
                        Text(if (hasMore) "继续加载" else "服务器报告 $totalCount 首 · 重新同步", color = SaltTheme.colors.highlight)
                    }
                }
            }
            if (isLoadingMore) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(
                            color = SaltTheme.colors.highlight,
                            modifier = Modifier.size(24.dp),
                            strokeWidth = 2.dp
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AlbumsGridContent(
    albums: List<Album>,
    selectedType: AlbumListType,
    hasMore: Boolean,
    isLoadingMore: Boolean,
    showAddServerAction: Boolean,
    onLoadMore: () -> Unit,
    onSelectType: (AlbumListType) -> Unit,
    onOpenAlbum: (Album) -> Unit,
    onAddServer: () -> Unit
) {
    val prefs = androidx.compose.ui.platform.LocalContext.current.getSharedPreferences("library_ui", 0)
    var columns by remember { mutableStateOf(prefs.getInt("albums", 2)) }
    Column(modifier = Modifier.fillMaxSize()) {
        val sortOptions = listOf(
            AlbumListType.RECENT to "最近播放",
            AlbumListType.NEWEST to "最新添加",
            AlbumListType.FREQUENT to "最常播放",
            AlbumListType.ALPHABETICAL to "按名称",
            AlbumListType.RANDOM to "随机发现"
        )
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item {
                LibraryMenu(when(columns) { 1 -> "列表 ▾"; 2 -> "双列 ▾"; else -> "三列 ▾" }, listOf("列表","双列","三列")) {
                    columns = it + 1; prefs.edit().putInt("albums", columns).apply()
                }
            }
            items(sortOptions) { (type, label) ->
                FilterPill(
                    label = label,
                    selected = type == selectedType,
                    onClick = { onSelectType(type) }
                )
            }
        }

        if (albums.isEmpty()) {
            EmptyLibraryCard(
                title = "暂无专辑",
                subtitle = "连接远程服务器或扫描本地歌曲后将在此展示专辑",
                showAddServerAction = showAddServerAction,
                onAddServer = onAddServer
            )
            return
        }

        LazyVerticalGrid(
            columns = GridCells.Fixed(columns),
            contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 14.dp, bottom = com.helium.musicplayer.ui.LocalPlayerInset.current),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            items(albums.size, key = { albums[it].id }) { index ->
                val album = albums[index]
                if (hasMore && index >= albums.lastIndex - 6) {
                    LaunchedEffect(albums.size) { onLoadMore() }
                }
                val layout = Modifier.fillMaxWidth().clip(SaltTheme.shapes.medium).clickable { onOpenAlbum(album) }
                val info = listOfNotNull(album.artist, album.year?.toString()).joinToString(" · ")
                if (columns == 1) Row(layout, verticalAlignment = Alignment.CenterVertically) {
                    CoverArt(album.displayCover(), album.title, Modifier.size(70.dp).sharedArtwork("album:${album.id}"), cornerRadius = com.helium.musicplayer.ui.theme.LocalHeliumCorners.current.medium)
                    Column(Modifier.weight(1f).padding(start = 12.dp)) {
                        Text(album.title, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(info, fontSize = 13.sp, color = SaltTheme.colors.subText, maxLines = 1)
                        Text("${album.songCount} 首 · ${album.sourceName}", fontSize = 12.sp, color = SaltTheme.colors.subText)
                    }
                } else Column(layout) {
                    CoverArt(album.displayCover(), album.title, Modifier.fillMaxWidth().aspectRatio(1f).sharedArtwork("album:${album.id}"),
                        cacheKey = album.coverArtKey?.let { "cover:${album.sourceId}:$it" }, isAlbumPlaceholder = true,
                        cornerRadius = com.helium.musicplayer.ui.theme.LocalHeliumCorners.current.medium)
                    Text(album.title, Modifier.padding(top = 7.dp), fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(info, fontSize = 12.sp, color = SaltTheme.colors.subText, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }

            if (isLoadingMore) {
                item(span = { GridItemSpan(columns) }) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(
                            color = SaltTheme.colors.highlight,
                            modifier = Modifier.size(24.dp),
                            strokeWidth = 2.dp
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ArtistsListContent(
    artists: List<Artist>,
    artistAvatarMap: Map<String, String> = emptyMap(),
    showAddServerAction: Boolean,
    onOpenArtist: (Artist) -> Unit,
    onEnsureArtistAvatar: (Artist) -> Unit = {},
    onAddServer: () -> Unit
) {
    if (artists.isEmpty()) {
        EmptyLibraryCard(
            title = "暂无歌手",
            subtitle = "连接远程服务器或扫描本地歌曲后将在此展示歌手列表",
            showAddServerAction = showAddServerAction,
            onAddServer = onAddServer
        )
        return
    }

    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()

    val prefs = androidx.compose.ui.platform.LocalContext.current.getSharedPreferences("library_ui", 0)
    var grid by remember { mutableStateOf(prefs.getBoolean("artists", false)) }
    var bubble by remember { mutableStateOf<Char?>(null) }
    val feedback = androidx.compose.ui.platform.LocalHapticFeedback.current
    LaunchedEffect(bubble) { kotlinx.coroutines.delay(550); bubble = null }
    val gridState = androidx.compose.foundation.lazy.grid.rememberLazyGridState()
    // Sort artists by Pinyin initial (A-Z, Chinese names mapped via PinyinMatcher, symbols/numbers under '#')
    val sortedArtists = remember(artists) {
        artists.sortedWith(
            compareBy<Artist>(
                { artist ->
                    val firstCh = artist.name.trim().firstOrNull()
                    val letter = firstCh?.let {
                        com.helium.musicplayer.core.util.PinyinMatcher.firstLetterOf(it)?.uppercaseChar()
                    }
                    if (letter != null && letter in 'A'..'Z') letter.code else 'Z'.code + 1
                },
                { artist -> com.helium.musicplayer.core.util.PinyinMatcher.toInitials(artist.name) },
                { artist -> artist.name.lowercase() }
            )
        )
    }

    val indexByLetter = remember(sortedArtists) {
        buildMap<Char, Int> {
            sortedArtists.forEachIndexed { idx, artist ->
                val firstCh = artist.name.trim().firstOrNull()
                val mapped = firstCh?.let {
                    com.helium.musicplayer.core.util.PinyinMatcher.firstLetterOf(it)?.uppercaseChar()
                }
                val ch = if (mapped != null && mapped in 'A'..'Z') mapped else '#'
                putIfAbsent(ch, idx)
            }
        }
    }
    val letters = remember(indexByLetter) { indexByLetter.keys.sortedBy { if (it == '#') 'Z' + 1 else it } }

    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            val first = if (grid) gridState.firstVisibleItemIndex else listState.firstVisibleItemIndex
            Text("${indexByLetter.entries.lastOrNull { it.value <= first }?.key ?: '#'}   ·   ${artists.size} 位歌手",
                Modifier.weight(1f), color = SaltTheme.colors.subText)
            TextButton({ grid = !grid; prefs.edit().putBoolean("artists",grid).apply() }) {
                Text(if (grid) "列表" else "头像网格", color = SaltTheme.colors.highlight)
            }
        }
    Box(modifier = Modifier.fillMaxSize()) {
        if (grid) LazyVerticalGrid(columns = GridCells.Fixed(3), state = gridState,
            contentPadding = PaddingValues(start = 10.dp, end = 36.dp, bottom = com.helium.musicplayer.ui.LocalPlayerInset.current)) {
            items(sortedArtists.size, key = { sortedArtists[it].id }) { i ->
                val artist = sortedArtists[i]
                val url = artistAvatarMap[artist.name.trim().lowercase()] ?: artist.coverArtUrl
                LaunchedEffect(artist.id) { if (url.isNullOrBlank()) onEnsureArtistAvatar(artist) }
                Column(Modifier.clickable { onOpenArtist(artist) }.padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    CoverArt(
                        url = url,
                        contentDescription = artist.name,
                        cacheKey = url?.let { "artist_avatar:${artist.name.trim().lowercase()}:$it" },
                        isArtistAvatar = true,
                        modifier = Modifier.fillMaxWidth().aspectRatio(1f).clip(androidx.compose.foundation.shape.CircleShape)
                    )
                    Text(artist.name, Modifier.padding(top = 7.dp), maxLines = 1, overflow = TextOverflow.Ellipsis, fontSize = 13.sp)
                }
            }
        } else LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(top = 8.dp, bottom = com.helium.musicplayer.ui.LocalPlayerInset.current, end = 36.dp)
        ) {
            itemsIndexed(sortedArtists, key = { _, a -> a.id }) { index, artist ->
                val artistKey = artist.name.trim().lowercase()
                val avatarUrl = artistAvatarMap[artistKey]?.takeIf { it.isNotBlank() }
                    ?: artist.coverArtUrl?.takeIf { it.isNotBlank() }
                LaunchedEffect(artistKey, artist.coverArtUrl) {
                    if (artist.coverArtUrl.isNullOrBlank()) {
                        onEnsureArtistAvatar(artist)
                    }
                }
                Column(
                    modifier = Modifier
                        .padding(horizontal = 12.dp)
                        .background(SaltTheme.colors.subBackground)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOpenArtist(artist) }
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (!avatarUrl.isNullOrBlank()) {
                            CoverArt(
                                url = avatarUrl,
                                cacheKey = "artist_avatar:$artistKey:$avatarUrl",
                                contentDescription = artist.name,
                                cornerRadius = 22.dp,
                                isArtistAvatar = true,
                                modifier = Modifier.size(44.dp)
                            )
                        } else {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(22.dp))
                                    .background(SaltTheme.colors.highlight.copy(alpha = 0.12f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Person,
                                    contentDescription = null,
                                    tint = SaltTheme.colors.highlight
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = artist.name,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${artist.albumCount} 张专辑",
                                color = SaltTheme.colors.subText,
                                style = SaltTheme.textStyles.sub
                            )
                        }
                        SourceChipBadge(
                            sourceType = artist.sourceType,
                            label = if (artist.sourceType == SourceType.LOCAL) "本地" else artist.sourceName
                        )
                    }
                    if (index < artists.lastIndex) {
                        ItemDivider(startIndent = 68.dp)
                    }
                }
            }
        }

        AlphabetIndexBar(
            letters = letters,
            onSelectLetter = { ch ->
                indexByLetter[ch]?.let { idx ->
                    if (bubble != ch) feedback.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove)
                    bubble = ch
                    scope.launch { if (grid) gridState.scrollToItem(idx) else listState.scrollToItem(idx) }
                }
            },
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 4.dp)
        )
        bubble?.let { letter ->
            Box(Modifier.align(Alignment.Center).size(80.dp).clip(SaltTheme.shapes.large).background(SaltTheme.colors.highlight),
                contentAlignment = Alignment.Center) { Text(letter.toString(), color = SaltTheme.colors.onHighlight, fontSize = 32.sp) }
        }
    }
    }
}

@OptIn(UnstableSaltUiApi::class)
@Composable
private fun PlaylistsListContent(
    playlists: List<Playlist>,
    writableSources: List<Pair<String, String>>,
    showAddServerAction: Boolean,
    onOpenPlaylist: (Playlist) -> Unit,
    onCreatePlaylist: () -> Unit,
    onAddServer: () -> Unit
) {
    Column(modifier = Modifier.fillMaxSize()) {
        if (writableSources.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "共 ${playlists.size} 个歌单",
                    color = SaltTheme.colors.subText,
                    style = SaltTheme.textStyles.sub
                )
                FilterPill(
                    label = "+ 新建歌单", selected = true, onClick = onCreatePlaylist
                )
            }
        }

        if (playlists.isEmpty()) {
            EmptyLibraryCard(
                title = "暂无歌单",
                subtitle = "新建本地歌单，或切换来源查看在线歌单",
                showAddServerAction = showAddServerAction,
                onAddServer = onAddServer
            )
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(top = 8.dp, bottom = com.helium.musicplayer.ui.LocalPlayerInset.current)
            ) {
                itemsIndexed(playlists, key = { _, p -> p.id }) { index, playlist ->
                    Column(
                        modifier = Modifier
                            .padding(horizontal = 12.dp)
                            .background(SaltTheme.colors.subBackground)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onOpenPlaylist(playlist) }
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CoverArt(
                                url = playlist.coverArtUrl,
                                contentDescription = playlist.name,
                                cornerRadius = 8.dp,
                                modifier = Modifier.size(48.dp)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = playlist.name,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${playlist.songCount} 首歌曲",
                                    color = SaltTheme.colors.subText,
                                    style = SaltTheme.textStyles.sub
                                )
                            }
                            SourceChipBadge(
                                sourceType = playlist.sourceType,
                                label = playlist.sourceName
                            )
                        }
                        if (index < playlists.lastIndex) {
                            ItemDivider(startIndent = 74.dp)
                        }
                    }
                }
            }
        }
    }

}

@Composable
private fun EmptyLibraryCard(
    title: String,
    subtitle: String,
    showAddServerAction: Boolean = true,
    onAddServer: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        RoundedColumn(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    imageVector = Icons.Rounded.CloudQueue,
                    contentDescription = null,
                    tint = SaltTheme.colors.highlight,
                    modifier = Modifier.size(44.dp)
                )
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = title,
                    fontWeight = FontWeight.Bold,
                    fontSize = 17.sp
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = subtitle,
                    color = SaltTheme.colors.subText,
                    style = SaltTheme.textStyles.sub
                )
                if (showAddServerAction) {
                    Spacer(modifier = Modifier.height(16.dp))
                    Button(
                        onClick = onAddServer,
                        text = "添加远程音乐服务器",
                        type = ButtonType.Highlight,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}
