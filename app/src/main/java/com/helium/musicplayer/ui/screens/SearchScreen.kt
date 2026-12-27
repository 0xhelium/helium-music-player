package com.helium.musicplayer.ui.screens

import com.helium.musicplayer.ui.theme.musicSurface

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.helium.musicplayer.core.model.Album
import com.helium.musicplayer.core.model.Artist
import com.helium.musicplayer.core.model.Playlist
import com.helium.musicplayer.core.model.Track
import com.helium.musicplayer.ui.SearchUiState
import com.helium.musicplayer.ui.components.CoverArt
import com.helium.musicplayer.ui.components.FilterPill
import com.helium.musicplayer.ui.components.TrackListSkeleton
import com.helium.musicplayer.ui.components.TrackRow
import com.helium.musicplayer.ui.components.UnifiedStateKind
import com.helium.musicplayer.ui.components.UnifiedStateView
import com.helium.musicplayer.ui.components.buildHighlightedAnnotatedString
import com.moriafly.salt.ui.ItemDivider
import com.moriafly.salt.ui.ItemOuterTitle
import com.moriafly.salt.ui.RoundedColumn
import com.moriafly.salt.ui.SaltTheme
import com.moriafly.salt.ui.Text
import com.moriafly.salt.ui.TitleBar
import com.moriafly.salt.ui.UnstableSaltUiApi

private enum class SearchTypeTab(val label: String) {
    ALL("全部"),
    TRACKS("歌曲"),
    ALBUMS("专辑"),
    ARTISTS("歌手"),
    PLAYLISTS("歌单")
}

private enum class SearchFacetFilter(val label: String) {
    ALL("全部"),
    STARRED("仅收藏"),
    OFFLINE("已离线")
}

@OptIn(UnstableSaltUiApi::class, ExperimentalLayoutApi::class)
@Composable
fun SearchScreen(
    plays: List<com.helium.musicplayer.data.db.PlayHistoryEntity>,
    state: SearchUiState,
    searchHistory: List<String> = emptyList(),
    pinnedHistory: List<String> = emptyList(),
    isOffline: Boolean = false,
    artistAvatarMap: Map<String, String> = emptyMap(),
    cachedTrackIds: Set<String> = emptySet(),
    showCacheBadges: Boolean = true,
    currentTrackId: String?,
    isPlaying: Boolean = false,
    activeDownloads: Map<String, Float>,
    onBack: () -> Unit = {},
    onQueryChange: (String) -> Unit,
    onTogglePinHistory: (String) -> Unit = {},
    onRemoveHistory: (String) -> Unit = {},
    onClearHistory: () -> Unit = {},
    onPlayTracks: (List<Track>, Int) -> Unit,
    onPlayNext: (Track) -> Unit,
    onAddToQueue: (Track) -> Unit,
    onAddToPlaylist: (Track) -> Unit,
    onDownloadOffline: (Track) -> Unit,
    onDeleteOffline: (String) -> Unit,
    onShowSpecs: (Track) -> Unit,
    onToggleStar: (Track) -> Unit,
    onStartTrackMix: (Track) -> Unit = {},
    onStartArtistMix: (String) -> Unit = {},
    onOpenAlbum: (Album) -> Unit,
    onOpenArtist: (Artist) -> Unit,
    onOpenPlaylist: (Playlist) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val focusRequester = remember { androidx.compose.ui.focus.FocusRequester() }
    val keyboardController = androidx.compose.ui.platform.LocalSoftwareKeyboardController.current
    var selectedType by remember { mutableStateOf(SearchTypeTab.ALL) }
    var selectedFacet by remember { mutableStateOf(SearchFacetFilter.ALL) }
    var selectedSourceName by remember { mutableStateOf<String?>(null) }

    androidx.compose.runtime.LaunchedEffect(Unit) {
        kotlinx.coroutines.delay(90L)
        runCatching {
            focusRequester.requestFocus()
            keyboardController?.show()
        }
    }

    val availableSources = remember(state.result) {
        (state.result.tracks.map { it.sourceName } +
            state.result.albums.map { it.sourceName } +
            state.result.artists.map { it.sourceName } +
            state.result.playlists.map { it.sourceName })
            .filter { it.isNotBlank() }
            .distinct()
    }

    var mergeVersions by remember { mutableStateOf(false) }
    val matchedTracks = remember(state.result.tracks, selectedFacet, selectedSourceName) {
        state.result.tracks.filter { t ->
            val matchFacet = when (selectedFacet) {
                SearchFacetFilter.ALL -> true
                SearchFacetFilter.STARRED -> t.isStarred
                SearchFacetFilter.OFFLINE -> t.isDownloadedOffline || t.sourceType == com.helium.musicplayer.core.model.SourceType.LOCAL
            }
            val matchSrc = selectedSourceName == null || t.sourceName == selectedSourceName
            matchFacet && matchSrc
        }
    }
    val filteredTracks = remember(matchedTracks, mergeVersions, cachedTrackIds) {
        if (mergeVersions) com.helium.musicplayer.data.Discovery.aggregate(matchedTracks, cachedTrackIds) else matchedTracks
    }
    val filteredAlbums = remember(state.result.albums, selectedSourceName, selectedFacet) {
        if (selectedFacet != SearchFacetFilter.ALL) emptyList()
        else state.result.albums.filter { selectedSourceName == null || it.sourceName == selectedSourceName }
    }
    val filteredArtists = remember(state.result.artists, selectedSourceName, selectedFacet) {
        if (selectedFacet != SearchFacetFilter.ALL) emptyList()
        else state.result.artists.filter { selectedSourceName == null || it.sourceName == selectedSourceName }
    }
    val filteredPlaylists = remember(state.result.playlists, selectedSourceName, selectedFacet) {
        if (selectedFacet != SearchFacetFilter.ALL) emptyList()
        else state.result.playlists.filter { selectedSourceName == null || it.sourceName == selectedSourceName }
    }

    val hasAnyResult = filteredTracks.isNotEmpty() ||
        filteredAlbums.isNotEmpty() ||
        filteredArtists.isNotEmpty() ||
        filteredPlaylists.isNotEmpty()

    Column(
        modifier = modifier
            .fillMaxSize()
            .musicSurface()
    ) {
        TitleBar(
            onBack = onBack,
            text = if (isOffline) "搜索（离线模式）" else "聚合搜索",
            showBackBtn = true
        )

        RoundedColumn {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(modifier = Modifier.weight(1f)) {
                    if (state.query.isEmpty()) {
                        Text(
                            text = "搜索歌名/歌手/专辑/歌单，支持拼音首字母（如 zjl / tfz）",
                            color = SaltTheme.colors.subText,
                            fontSize = 14.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    androidx.compose.foundation.text.BasicTextField(
                        value = state.query,
                        onValueChange = onQueryChange,
                        singleLine = true,
                        textStyle = androidx.compose.ui.text.TextStyle(
                            color = SaltTheme.colors.text,
                            fontSize = 15.sp
                        ),
                        cursorBrush = androidx.compose.ui.graphics.SolidColor(SaltTheme.colors.highlight),
                        keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                            imeAction = androidx.compose.ui.text.input.ImeAction.Search
                        ),
                        keyboardActions = androidx.compose.foundation.text.KeyboardActions(
                            onSearch = { keyboardController?.hide() }
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .focusRequester(focusRequester)
                    )
                }
                if (state.query.isNotEmpty()) {
                    IconButton(
                        onClick = {
                            onQueryChange("")
                            selectedType = SearchTypeTab.ALL
                            selectedFacet = SearchFacetFilter.ALL
                            selectedSourceName = null
                        },
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Clear,
                            contentDescription = "清除搜索词",
                            tint = SaltTheme.colors.subText,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }

        if (state.query.isNotBlank()) {
            // Type tabs: 全部 / 歌曲 / 专辑 / 歌手 / 歌单
            LazyRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                contentPadding = PaddingValues(horizontal = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(SearchTypeTab.entries) { tab ->
                    val count = when (tab) {
                        SearchTypeTab.ALL -> filteredTracks.size + filteredAlbums.size + filteredArtists.size + filteredPlaylists.size
                        SearchTypeTab.TRACKS -> filteredTracks.size
                        SearchTypeTab.ALBUMS -> filteredAlbums.size
                        SearchTypeTab.ARTISTS -> filteredArtists.size
                        SearchTypeTab.PLAYLISTS -> filteredPlaylists.size
                    }
                    FilterPill(
                        label = if (count > 0) "${tab.label} $count" else tab.label,
                        selected = selectedType == tab,
                        onClick = { selectedType = tab }
                    )
                }
            }

            // Facet + source filters
            LazyRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp, bottom = 4.dp),
                contentPadding = PaddingValues(horizontal = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items(SearchFacetFilter.entries) { facet ->
                    FilterPill(
                        label = facet.label,
                        selected = selectedFacet == facet,
                        onClick = { selectedFacet = facet }
                    )
                }
                if (availableSources.size > 1) {
                    items(availableSources) { srcName ->
                        FilterPill(
                            label = srcName,
                            selected = selectedSourceName == srcName,
                            onClick = {
                                selectedSourceName = if (selectedSourceName == srcName) null else srcName
                            }
                        )
                    }
                }
            }
        }

        when {
            state.isSearching && !hasAnyResult -> {
                TrackListSkeleton(count = 7)
            }

            state.query.isBlank() -> {
                val recent = remember(pinnedHistory, searchHistory) {
                    val merged = LinkedHashMap<String, String>()
                    (searchHistory + pinnedHistory).forEach { kw ->
                        val clean = kw.trim()
                        if (clean.isNotEmpty()) merged.putIfAbsent(clean.lowercase(), clean)
                    }
                    merged.values.toList()
                }
                val top = remember(plays) { plays.groupingBy { it.artist }.eachCount().entries.sortedByDescending { it.value }.take(5) }
                if (recent.isNotEmpty() || top.isNotEmpty()) {
                    Column(
                        modifier = Modifier
                            .verticalScroll(rememberScrollState()).padding(bottom = com.helium.musicplayer.ui.LocalPlayerInset.current).fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "最近搜索",
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 14.sp
                                )
                                Text(
                                    text = "长按单条可删除",
                                    color = SaltTheme.colors.subText,
                                    fontSize = 11.sp
                                )
                            }
                            Text(
                                text = "清空记录",
                                color = SaltTheme.colors.subText,
                                fontSize = 12.sp,
                                modifier = Modifier
                                    .clickable(onClick = onClearHistory)
                                    .padding(horizontal = 6.dp, vertical = 4.dp)
                            )
                        }
                        HistoryChipsFlow(
                            items = recent,
                            onSelect = onQueryChange,
                            onRemove = onRemoveHistory
                        )
                        if (top.isNotEmpty()) Text("常听歌手", fontWeight = FontWeight.Bold)
                        top.forEach { entry ->
                            Row(Modifier.fillMaxWidth().clickable { onQueryChange(entry.key) }.padding(vertical = 8.dp)) {
                                Text(entry.key, Modifier.weight(1f), maxLines = 1)
                                Text("${entry.value} 次  ›", color = SaltTheme.colors.subText)
                            }
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = if (isOffline) {
                                "当前处于离线状态：仅秒速检索本地、已离线及已缓存曲库"
                            } else {
                                "提示：先秒出本地与缓存结果，再合并远程曲库；支持拼音首字母（如 zjl / tfz / zly）"
                            },
                            color = SaltTheme.colors.subText,
                            style = SaltTheme.textStyles.sub
                        )
                    }
                } else {
                    UnifiedStateView(
                        kind = if (isOffline) UnifiedStateKind.OFFLINE else UnifiedStateKind.EMPTY,
                        title = if (isOffline) "离线搜索已就绪" else "聚合搜索本地与全部远程音乐源",
                        subtitle = "支持歌名、歌手、专辑、歌单及中文拼音首字母（如 zjl / tfz）"
                    )
                }
            }

            !hasAnyResult -> {
                UnifiedStateView(
                    kind = if (isOffline) UnifiedStateKind.OFFLINE else UnifiedStateKind.EMPTY,
                    title = "未找到与“${state.query}”相关的内容",
                    subtitle = if (selectedFacet != SearchFacetFilter.ALL || selectedSourceName != null) {
                        "可尝试清除上方筛选条件查看更多结果"
                    } else if (isOffline) {
                        "当前处于离线状态，仅搜索本地与已缓存内容"
                    } else {
                        "尝试更换关键词或检查音乐源连接"
                    },
                    actionLabel = if (selectedFacet != SearchFacetFilter.ALL || selectedSourceName != null) "重置筛选" else null,
                    onAction = if (selectedFacet != SearchFacetFilter.ALL || selectedSourceName != null) {
                        {
                            selectedFacet = SearchFacetFilter.ALL
                            selectedSourceName = null
                        }
                    } else null
                )
            }

            else -> {
                val highlightColor = SaltTheme.colors.highlight
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = com.helium.musicplayer.ui.LocalPlayerInset.current)
                ) {
                    if (selectedType == SearchTypeTab.ALL) {
                        filteredArtists.firstOrNull { it.name.equals(state.query.trim(), true) }?.let { artist ->
                            item {
                                Column(Modifier.padding(16.dp).fillMaxWidth().clip(SaltTheme.shapes.medium)
                                    .background(SaltTheme.colors.highlight.copy(alpha=.11f)).clickable { onOpenArtist(artist) }.padding(16.dp)) {
                                    Text("最佳匹配 · 歌手", color = SaltTheme.colors.highlight, fontSize = 12.sp)
                                    Text(artist.name + "  ›", fontSize = 19.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                    if (state.isSearching) {
                        item {
                            Text(
                                text = "已先展示本地与缓存结果，正在合并远程曲库...",
                                color = SaltTheme.colors.highlight,
                                fontSize = 11.sp,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                            )
                        }
                    }

                    if ((selectedType == SearchTypeTab.ALL || selectedType == SearchTypeTab.TRACKS) && filteredTracks.isNotEmpty()) {
                        item {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(Modifier.weight(1f)) { ItemOuterTitle(text = "歌曲 (${filteredTracks.size})") }
                                androidx.compose.material3.TextButton(onClick = { mergeVersions = !mergeVersions }) {
                                    Text(if (mergeVersions) "显示所有版本" else "合并跨源同曲", color = SaltTheme.colors.highlight)
                                }
                            }
                        }
                        itemsIndexed(filteredTracks, key = { _, t -> "s_t_${t.id}" }) { index, track ->
                            Column(
                                modifier = Modifier
                                    .padding(horizontal = 12.dp)
                                    .background(SaltTheme.colors.subBackground)
                            ) {
                                val isCached = track.id in cachedTrackIds
                                val isDimmed = isOffline &&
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
                                    onClick = { onPlayTracks(filteredTracks, index) },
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
                                if (index < filteredTracks.lastIndex) {
                                    ItemDivider(startIndent = 72.dp)
                                }
                            }
                        }
                    }

                    if ((selectedType == SearchTypeTab.ALL || selectedType == SearchTypeTab.ALBUMS) && filteredAlbums.isNotEmpty()) {
                        item { ItemOuterTitle(text = "专辑 (${filteredAlbums.size})") }
                        itemsIndexed(filteredAlbums, key = { _, a -> "s_a_${a.id}" }) { index, album ->
                            Column(
                                modifier = Modifier
                                    .padding(horizontal = 12.dp)
                                    .background(SaltTheme.colors.subBackground)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { onOpenAlbum(album) }
                                        .padding(horizontal = 14.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    CoverArt(
                                        url = album.displayCover(),
                                        contentDescription = album.title,
                                        cornerRadius = 8.dp,
                                        isAlbumPlaceholder = true,
                                        modifier = Modifier.size(46.dp)
                                    )
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        androidx.compose.material3.Text(
                                            text = buildHighlightedAnnotatedString(album.title, state.query, highlightColor),
                                            color = SaltTheme.colors.text,
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.Medium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${album.artist} · ${album.sourceName}",
                                            color = SaltTheme.colors.subText,
                                            style = SaltTheme.textStyles.sub,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                if (index < filteredAlbums.lastIndex) {
                                    ItemDivider(startIndent = 72.dp)
                                }
                            }
                        }
                    }

                    if ((selectedType == SearchTypeTab.ALL || selectedType == SearchTypeTab.ARTISTS) && filteredArtists.isNotEmpty()) {
                        item { ItemOuterTitle(text = "歌手 (${filteredArtists.size})") }
                        itemsIndexed(filteredArtists, key = { _, ar -> "s_ar_${ar.id}" }) { index, artist ->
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
                                    val avatarUrl = artistAvatarMap[artist.name.trim().lowercase()]
                                        ?: artist.coverArtUrl?.takeIf { it.isNotBlank() }
                                    if (!avatarUrl.isNullOrBlank()) {
                                        CoverArt(
                                            url = avatarUrl,
                                            cacheKey = "artist_avatar:${artist.name.trim().lowercase()}",
                                            contentDescription = artist.name,
                                            cornerRadius = 20.dp,
                                            modifier = Modifier.size(40.dp)
                                        )
                                        Spacer(modifier = Modifier.width(12.dp))
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        androidx.compose.material3.Text(
                                            text = buildHighlightedAnnotatedString(artist.name, state.query, highlightColor),
                                            color = SaltTheme.colors.text,
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.Medium
                                        )
                                        Text(
                                            text = "${artist.albumCount} 张专辑 · ${artist.sourceName}",
                                            color = SaltTheme.colors.subText,
                                            style = SaltTheme.textStyles.sub
                                        )
                                    }
                                }
                                if (index < filteredArtists.lastIndex) {
                                    ItemDivider()
                                }
                            }
                        }
                    }

                    if ((selectedType == SearchTypeTab.ALL || selectedType == SearchTypeTab.PLAYLISTS) && filteredPlaylists.isNotEmpty()) {
                        item { ItemOuterTitle(text = "歌单 (${filteredPlaylists.size})") }
                        itemsIndexed(filteredPlaylists, key = { _, pl -> "s_pl_${pl.id}" }) { index, playlist ->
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
                                    Box(
                                        modifier = Modifier
                                            .size(42.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(SaltTheme.colors.highlight.copy(alpha = 0.12f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Rounded.QueueMusic,
                                            contentDescription = null,
                                            tint = SaltTheme.colors.highlight,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        androidx.compose.material3.Text(
                                            text = buildHighlightedAnnotatedString(playlist.name, state.query, highlightColor),
                                            color = SaltTheme.colors.text,
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.Medium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${playlist.songCount} 首 · ${playlist.sourceName}",
                                            color = SaltTheme.colors.subText,
                                            style = SaltTheme.textStyles.sub
                                        )
                                    }
                                }
                                if (index < filteredPlaylists.lastIndex) {
                                    ItemDivider(startIndent = 68.dp)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalFoundationApi::class)
@Composable
private fun HistoryChipsFlow(
    items: List<String>,
    onSelect: (String) -> Unit,
    onRemove: (String) -> Unit
) {
    val corners = com.helium.musicplayer.ui.theme.LocalHeliumCorners.current
    val haptic = androidx.compose.ui.platform.LocalHapticFeedback.current
    val chipShape = corners.pillShape
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items.forEach { keyword ->
            Row(
                modifier = Modifier
                    .clip(chipShape)
                    .background(SaltTheme.colors.subBackground)
                    .border(Dp.Hairline, SaltTheme.colors.stroke, chipShape)
                    .combinedClickable(
                        onClick = { onSelect(keyword) },
                        onLongClick = {
                            haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress)
                            onRemove(keyword)
                        }
                    )
                    .padding(horizontal = 12.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.History,
                    contentDescription = null,
                    tint = SaltTheme.colors.subText,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = keyword,
                    fontSize = 13.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
