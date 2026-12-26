package com.helium.musicplayer.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shuffle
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
import com.helium.musicplayer.ui.components.TrackRow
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
                androidx.compose.material3.DropdownMenuItem({ Text(text) }, { open = false; select(i) })
            }
        }
    }
}

private enum class TrackSortOption(val label: String) {
    DEFAULT("默认"),
    RECENT_ADDED("最近添加"),
    MOST_PLAYED("播放最多"),
    TITLE("按标题"),
    ARTIST("按歌手"), YEAR("发行年份")
}

private enum class TrackFilterOption(val label: String) {
    ALL("全部"),
    LOSSLESS("无损"),
    OFFLINE("已离线"), CACHED("已缓存"), STARRED("已收藏"), FORMAT("格式")
}

@OptIn(UnstableSaltUiApi::class, androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun LibraryScreen(
    locateRequest: Int,
    onVisibleSong: (Boolean) -> Unit,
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
    onCreatePlaylist: (String, String) -> Unit,
    onAddServer: () -> Unit,
    modifier: Modifier = Modifier
) {
    var compactHeader by remember(libraryState.selectedTab, preferences.selectedSourceFilter) { mutableStateOf(false) }
    val sources = buildList {
        add(AppPreferences.SOURCE_FILTER_ALL to "全部来源")
        if (preferences.localEnabled) add(LocalMusicSource.SOURCE_ID to "本地音乐")
        preferences.servers.filter { it.enabled }.forEach { add(it.id to it.name.ifBlank { it.type.displayLabel }) }
    }
    androidx.compose.material3.pulltorefresh.PullToRefreshBox(libraryState.isLoading, onRefresh, modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize().background(SaltTheme.colors.background)) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                androidx.compose.animation.AnimatedVisibility(!compactHeader) {
                    Text("曲库", fontSize = 24.sp, fontWeight = FontWeight.Bold)
                }
                Box(Modifier.weight(1f)) {
                    LibraryMenu((sources.find { it.first == preferences.selectedSourceFilter }?.second ?: "全部来源") + " ▾",
                        sources.map { it.second }) { onSelectSourceFilter(sources[it].first) }
                }
                IconButton(onOpenSearch) { Icon(Icons.Rounded.Search, "搜索", tint = SaltTheme.colors.text) }
                LibraryMenu("•••", listOf("添加音乐源", "同步曲库")) { if (it == 0) onAddServer() else onRefresh() }
            }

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

@Composable
private fun TracksListContent(
    onScrolled: (Boolean) -> Unit,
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
    var filterOption by remember { mutableStateOf(TrackFilterOption.ALL) }
    var multiSelectMode by remember { mutableStateOf(false) }
    var selectedIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    val listState = rememberLazyListState()
    var reverse by remember { mutableStateOf(false) }
    var format by remember { mutableStateOf("") }
    val formats = remember(tracks) { tracks.mapNotNull { it.suffix?.uppercase() }.distinct().sorted() }
    val displayedTracks = remember(tracks, sortOption, filterOption, reverse, format, cachedTrackIds) {
        val filtered = when (filterOption) {
            TrackFilterOption.ALL -> tracks
            TrackFilterOption.LOSSLESS -> tracks.filter { it.isLosslessFormat }
            TrackFilterOption.CACHED -> tracks.filter { it.id in cachedTrackIds }
            TrackFilterOption.STARRED -> tracks.filter { it.isStarred }
            TrackFilterOption.FORMAT -> tracks.filter { it.suffix.equals(format, true) }
            TrackFilterOption.OFFLINE -> tracks.filter { t ->
                t.sourceType == SourceType.LOCAL || t.isDownloadedOffline
            }
        }
        when (sortOption) {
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
    LaunchedEffect(listState, currentTrackId) {
        androidx.compose.runtime.snapshotFlow {
            val layout = listState.layoutInfo
            layout.visibleItemsInfo.any { it.key == currentTrackId && it.offset >= layout.viewportStartOffset &&
                it.offset + it.size <= layout.viewportEndOffset - layout.afterContentPadding }
        }.collect { onVisibleSong(it) }
    }
    androidx.compose.runtime.DisposableEffect(Unit) { onDispose { onVisibleSong(false); onScrolled(false) } }
    var flash by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(flash) { if (flash != null) { kotlinx.coroutines.delay(850); flash = null } }

    val context = androidx.compose.ui.platform.LocalContext.current
    var seenRequest by remember { mutableStateOf(locateRequest) }
    var requestedAtSize by remember(locateRequest) { mutableStateOf(-1) }
    LaunchedEffect(locateRequest, filterOption, isLoadingMore, tracks.size) {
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
            filterOption = TrackFilterOption.ALL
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
                        val options = TrackFilterOption.entries.filter { it != TrackFilterOption.FORMAT }
                        val label = when (filterOption) {
                            TrackFilterOption.ALL -> "筛选"
                            TrackFilterOption.FORMAT -> format
                            else -> filterOption.label
                        }
                        LibraryMenu("$label ▾", options.map { it.label } + formats) { i ->
                            filterOption = options.getOrNull(i) ?: TrackFilterOption.FORMAT
                            format = formats.getOrNull(i - options.size).orEmpty()
                        }
                        LibraryMenu("${sortOption.label} ▾", TrackSortOption.entries.map { it.label }) {
                            sortOption = TrackSortOption.entries[it]
                            reverse = false
                        }
                        val desc = sortOption in listOf(TrackSortOption.YEAR, TrackSortOption.MOST_PLAYED, TrackSortOption.RECENT_ADDED)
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
                                filterOption != TrackFilterOption.ALL -> "筛选出 ${displayedTracks.size} 首歌曲"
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
                if (hasMore && filterOption == TrackFilterOption.ALL && index >= displayedTracks.lastIndex - 10) {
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

            if (!isLoadingMore && filterOption == TrackFilterOption.ALL && (hasMore || totalCount > tracks.size)) {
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
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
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
            columns = GridCells.Fixed(2),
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
                Column(
                    modifier = Modifier
                        .clip(SaltTheme.shapes.medium)
                        .background(SaltTheme.colors.subBackground)
                        .border(Dp.Hairline, SaltTheme.colors.stroke, SaltTheme.shapes.medium)
                        .clickable { onOpenAlbum(album) }
                        .padding(10.dp)
                ) {
                    CoverArt(
                        url = album.coverArtUrl,
                        cacheKey = album.coverArtKey?.let { "cover:${album.sourceId}:$it" },
                        contentDescription = album.title,
                        cornerRadius = 10.dp,
                        isAlbumPlaceholder = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(1f)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = album.title,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = album.artist,
                        color = SaltTheme.colors.subText,
                        style = SaltTheme.textStyles.sub,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SourceChipBadge(
                            sourceType = album.sourceType,
                            label = if (album.sourceType == SourceType.LOCAL) "本地" else album.sourceName
                        )
                        album.year?.let { year ->
                            Text(
                                text = year.toString(),
                                color = SaltTheme.colors.subText,
                                fontSize = 11.sp
                            )
                        }
                    }
                }
            }

            if (isLoadingMore) {
                item(span = { GridItemSpan(2) }) {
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

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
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
                    scope.launch { listState.scrollToItem(idx) }
                }
            },
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 4.dp)
        )
    }
}

@OptIn(UnstableSaltUiApi::class)
@Composable
private fun PlaylistsListContent(
    playlists: List<Playlist>,
    writableSources: List<Pair<String, String>>,
    showAddServerAction: Boolean,
    onOpenPlaylist: (Playlist) -> Unit,
    onCreatePlaylist: (String, String) -> Unit,
    onAddServer: () -> Unit
) {
    var showCreateDialog by remember { mutableStateOf(false) }
    var newName by remember { mutableStateOf("") }
    var selectedSourceId by remember(writableSources) { mutableStateOf(writableSources.firstOrNull()?.first.orEmpty()) }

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
                    label = "+ 新建在线歌单",
                    selected = true,
                    onClick = {
                        newName = ""
                        selectedSourceId = writableSources.first().first
                        showCreateDialog = true
                    }
                )
            }
        }

        if (playlists.isEmpty()) {
            EmptyLibraryCard(
                title = "暂无歌单",
                subtitle = "连接 Navidrome 或 Jellyfin 服务器后会自动同步在线歌单，也支持直接新建歌单",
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

    if (showCreateDialog) {
        AlertDialog(
            onDismissRequest = { showCreateDialog = false },
            containerColor = SaltTheme.colors.subBackground,
            title = { Text("新建 Navidrome 歌单", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (writableSources.size > 1) {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(writableSources) { (id, label) ->
                                FilterPill(
                                    label = label,
                                    selected = selectedSourceId == id,
                                    onClick = { selectedSourceId = id }
                                )
                            }
                        }
                    }
                    ItemEdit(
                        text = newName,
                        onChange = { newName = it },
                        hint = "输入歌单名称"
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (newName.isNotBlank() && selectedSourceId.isNotBlank()) {
                            onCreatePlaylist(selectedSourceId, newName.trim())
                            showCreateDialog = false
                        }
                    }
                ) {
                    Text("创建", color = SaltTheme.colors.highlight)
                }
            },
            dismissButton = {
                TextButton(onClick = { showCreateDialog = false }) {
                    Text("取消", color = SaltTheme.colors.subText)
                }
            }
        )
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
