package com.helium.musicplayer.ui.screens

import com.helium.musicplayer.ui.theme.musicSurface

import androidx.compose.foundation.layout.offset
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.helium.musicplayer.core.model.Album
import com.helium.musicplayer.core.model.Artist
import com.helium.musicplayer.core.model.HomeSectionKind
import com.helium.musicplayer.core.model.Playlist
import com.helium.musicplayer.core.model.ServerHealthInfo
import com.helium.musicplayer.core.model.Track
import com.helium.musicplayer.data.AppPreferences
import com.helium.musicplayer.data.Arrival
import com.helium.musicplayer.data.ListeningStatsSummary
import com.helium.musicplayer.data.MixKind
import com.helium.musicplayer.data.RecentShortcut
import com.helium.musicplayer.data.SmartRediscoveryBuckets
import com.helium.musicplayer.ui.LibraryTab
import com.helium.musicplayer.ui.LibraryUiState
import com.helium.musicplayer.ui.components.ConnectionBadgeState
import com.helium.musicplayer.ui.components.ConnectionStatusSheet
import com.helium.musicplayer.ui.components.CoverArt
import com.helium.musicplayer.ui.components.extractServerHost
import com.helium.musicplayer.ui.theme.LocalHeliumCorners
import com.helium.musicplayer.ui.theme.bouncyClickable
import com.moriafly.salt.ui.SaltTheme
import com.moriafly.salt.ui.Text
import java.time.LocalTime

data class HomeDashboardUiState(
    val buckets: SmartRediscoveryBuckets = SmartRediscoveryBuckets(),
    val stats: ListeningStatsSummary = ListeningStatsSummary(),
    val recentShortcuts: List<RecentShortcut> = emptyList(),
    val arrivals: List<Arrival> = emptyList(),
    val statsWindowDays: Int = 7
)

@Composable
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
fun HomeScreen(
    history: List<com.helium.musicplayer.data.db.PlayHistoryEntity>,
    cachedIds: Set<String>,
    playerCard: @Composable () -> Unit,
    listState: androidx.compose.foundation.lazy.LazyListState,
    onBucket: (Rediscovery, List<Track>) -> Unit,
    preferences: AppPreferences,
    libraryState: LibraryUiState,
    dashboardState: HomeDashboardUiState,
    serverHealthMap: Map<String, ServerHealthInfo> = emptyMap(),
    isNetworkOnline: Boolean = true,
    activeMixKind: MixKind? = null,
    currentTrackId: String?,
    isPlaying: Boolean = false,
    onOpenSearch: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenRecentPlays: () -> Unit = {},
    onRefresh: () -> Unit,
    onProbeLatency: () -> Unit = {},
    onToggleOfflineMode: (Boolean) -> Unit = {},
    onNavigateLibraryTab: (LibraryTab) -> Unit,
    onNavigatePlaylistsTab: () -> Unit,
    onPlayMix: (MixKind) -> Unit,
    onRecordRediscoveryPlayed: (bucketKey: String, title: String, count: Int) -> Unit = { _, _, _ -> },
    onRecordFavoritesPlayed: (count: Int, coverUrl: String?) -> Unit = { _, _ -> },
    onOpenAiPlaylist: () -> Unit,
    onPlayTracks: (List<Track>, Int) -> Unit,
    onOpenAlbum: (Album) -> Unit,
    onOpenArtist: (Artist) -> Unit,
    onOpenPlaylist: (Playlist) -> Unit,
    onOpenStats: () -> Unit,
    modifier: Modifier = Modifier
) {
    val corners = LocalHeliumCorners.current
    var arrivalMode by remember { mutableStateOf(0) } // 0 = 入库, 1 = 收藏
    var showConnectionSheet by remember { mutableStateOf(false) }

    val enabledServers = preferences.servers.filter { it.enabled }
    val primaryServer = enabledServers.firstOrNull { it.id == preferences.selectedSourceFilter }
        ?: enabledServers.firstOrNull()
    val primaryHealth = primaryServer?.let { serverHealthMap[it.id] }

    val badgeState = when {
        preferences.offlineModeEnabled -> ConnectionBadgeState.OFFLINE_MODE
        enabledServers.isEmpty() -> ConnectionBadgeState.LOCAL_ONLY
        libraryState.isLoading -> ConnectionBadgeState.SYNCING
        !isNetworkOnline || libraryState.errors.isNotEmpty() || (primaryHealth != null && !primaryHealth.isReachable) ->
            ConnectionBadgeState.INTERRUPTED
        else -> ConnectionBadgeState.CONNECTED
    }

    val hour = remember { LocalTime.now().hour }
    val greeting = when (hour) {
        in 5..10 -> "早上好"
        in 11..13 -> "中午好"
        in 14..17 -> "下午好"
        in 18..22 -> "晚上好"
        else -> "夜深了"
    }
    val displayUsername = primaryServer?.username?.trim()?.takeIf { it.isNotBlank() }
    val heroGreeting = if (displayUsername != null) "$greeting，$displayUsername" else greeting

    val cardShape = RoundedCornerShape(corners.large)
    val smallShape = corners.smallShape
    val pillShape = corners.pillShape
    val pool = remember(libraryState.tracks, preferences.offlineModeEnabled, isNetworkOnline, cachedIds) {
        libraryState.tracks.filter { (!preferences.offlineModeEnabled && isNetworkOnline) ||
            it.sourceType == com.helium.musicplayer.core.model.SourceType.LOCAL || it.isDownloadedOffline || it.id in cachedIds }
    }
    var batch by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(0) }
    val picks = remember(pool, history, batch, hour) {
        val favorites = history.take(150).groupingBy { it.artist }.eachCount()
        dailyTracks(pool, favorites, System.currentTimeMillis() / 86400000, batch)
    }
    val visibleSections = remember(preferences.homeSectionOrder, preferences.hiddenHomeSections) {
        preferences.homeSectionOrder.filterNot { it in preferences.hiddenHomeSections }
    }

    PullToRefreshBox(isRefreshing = libraryState.isLoading, onRefresh = onRefresh, modifier = modifier.fillMaxSize()) {
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .musicSurface(),
            contentPadding = PaddingValues(bottom = com.helium.musicplayer.ui.LocalPlayerInset.current),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 1. Top Header Bar with clickable Connection Status Pill & quick actions
            item(key = "home_top_header") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 8.dp, top = 2.dp, bottom = 0.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val (statusBg, statusFg, statusIcon, statusLabel) = when (badgeState) {
                        ConnectionBadgeState.CONNECTED -> Quadruple(
                            Color(0xFF2E7D32).copy(alpha = 0.14f),
                            Color(0xFF2E7D32),
                            Icons.Rounded.CloudDone,
                            "已连接"
                        )
                        ConnectionBadgeState.SYNCING -> Quadruple(
                            SaltTheme.colors.highlight.copy(alpha = 0.15f),
                            SaltTheme.colors.highlight,
                            Icons.Rounded.CloudSync,
                            "同步中"
                        )
                        ConnectionBadgeState.INTERRUPTED -> Quadruple(
                            Color(0xFFD97706).copy(alpha = 0.16f),
                            Color(0xFFD97706),
                            Icons.Rounded.CloudOff,
                            "连接中断"
                        )
                        ConnectionBadgeState.OFFLINE_MODE -> Quadruple(
                            SaltTheme.colors.highlight.copy(alpha = 0.16f),
                            SaltTheme.colors.highlight,
                            Icons.Rounded.CloudOff,
                            "离线模式"
                        )
                        ConnectionBadgeState.LOCAL_ONLY -> Quadruple(
                            SaltTheme.colors.subText.copy(alpha = 0.12f),
                            SaltTheme.colors.subText,
                            Icons.Rounded.CloudOff,
                            "仅本地"
                        )
                    }
                    Row(
                        modifier = Modifier
                            .bouncyClickable(pressedScale = 0.94f) {
                                onProbeLatency()
                                showConnectionSheet = true
                            }
                            .padding(horizontal = 6.dp, vertical = 11.dp)
                            .clip(pillShape)
                            .background(if (badgeState == ConnectionBadgeState.CONNECTED) Color.Transparent else statusBg)
                            .padding(horizontal = 9.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = statusIcon,
                            contentDescription = statusLabel.takeIf { badgeState == ConnectionBadgeState.CONNECTED },
                            tint = statusFg,
                            modifier = Modifier.size(18.dp)
                        )
                        if (badgeState != ConnectionBadgeState.CONNECTED) Text(
                            text = statusLabel,
                            color = statusFg,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }

                    Row(Modifier.weight(1f).padding(start = 10.dp).clip(pillShape)
                        .background(SaltTheme.colors.text.copy(alpha = .065f)).clickable(onClick = onOpenSearch)
                        .padding(horizontal = 12.dp, vertical = 11.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Search, null, tint = SaltTheme.colors.subText, modifier = Modifier.size(19.dp))
                        Text("搜索歌曲、歌手、专辑", Modifier.padding(start = 8.dp), fontSize = 13.sp,
                            color = SaltTheme.colors.subText, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    IconButton(onClick = onOpenSettings) {
                        Icon(
                            imageVector = Icons.Outlined.Settings,
                            contentDescription = "设置",
                            tint = SaltTheme.colors.text
                        )
                    }
                }
            }

            val welcome = HomeSectionKind.HERO in visibleSections
            if (currentTrackId != null || welcome) item(key = "home_feature") {
                val count = if (currentTrackId != null && welcome) 2 else 1
                val pager = androidx.compose.foundation.pager.rememberPagerState { count }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    androidx.compose.foundation.pager.HorizontalPager(
                        state = pager, modifier = Modifier.fillMaxWidth(), beyondViewportPageCount = count - 1
                    ) { page ->
                        if (page == 0 && currentTrackId != null) {
                            playerCard()
                        } else {
                            val accent = SaltTheme.colors.highlight
                            val heroBrush = Brush.linearGradient(
                                colors = listOf(
                                    accent.copy(alpha = 0.94f),
                                    accent.copy(alpha = 0.72f)
                                )
                            )
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp)
                                    .clip(cardShape)
                                    .background(heroBrush)
                                    .padding(14.dp)
                            ) {
                                Text(
                                    text = heroGreeting,
                                    color = Color.White,
                                    fontSize = 20.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                if (primaryServer != null) {
                                    Spacer(modifier = Modifier.height(3.dp))
                                    Text(
                                        text = "为你从「${extractServerHost(primaryServer.baseUrl)}」挑选 — 接着听、发现新的、回到熟悉的",
                                        color = Color.White.copy(alpha = 0.82f),
                                        fontSize = 11.5.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Spacer(modifier = Modifier.height(12.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    HeroStatBlock(
                                        count = libraryState.displayTrackCount,
                                        label = "曲目",
                                        accent = Color(0xFF6B5A14),
                                        onClick = { onNavigateLibraryTab(LibraryTab.TRACKS) },
                                        modifier = Modifier.weight(1f)
                                    )
                                    HeroStatBlock(
                                        count = libraryState.displayAlbumCount,
                                        label = "专辑",
                                        accent = Color(0xFFB33A2B),
                                        onClick = { onNavigateLibraryTab(LibraryTab.ALBUMS) },
                                        modifier = Modifier.weight(1f)
                                    )
                                    HeroStatBlock(
                                        count = libraryState.displayArtistCount,
                                        label = "歌手",
                                        accent = Color(0xFF7D6515),
                                        onClick = { onNavigateLibraryTab(LibraryTab.ARTISTS) },
                                        modifier = Modifier.weight(1f)
                                    )
                                    HeroStatBlock(
                                        count = libraryState.displayPlaylistCount,
                                        label = "歌单",
                                        accent = Color(0xFF4F5D3A),
                                        onClick = onNavigatePlaylistsTab,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }
                    if (count > 1) Row(Modifier.padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        repeat(count) { index ->
                            val selected = index == pager.currentPage
                            Box(Modifier.width(if (selected) 16.dp else 5.dp).height(5.dp)
                                .clip(CircleShape).background(if (selected) SaltTheme.colors.highlight else SaltTheme.colors.stroke))
                        }
                    }
                }
            }

            visibleSections.forEach { section ->
                when (section) {
                    HomeSectionKind.HERO -> Unit
                    HomeSectionKind.PICKS -> if (picks.isNotEmpty()) item(key = "daily") {
                        Column {
                            SectionHeader(title = when(hour) {
                                in 5..10 -> "清晨，听点喜欢的"
                                in 11..17 -> "午后随心听"
                                in 18..22 -> "今晚的私人推荐"
                                else -> "夜深了，慢慢听"
                            }, actionText = if (pool.size > 3) "换一批 ↻" else null, onActionClick = { batch++ })
                            val reduce = com.helium.musicplayer.ui.theme.rememberReducedMotionEnabled()
                            androidx.compose.animation.Crossfade(picks, animationSpec = androidx.compose.animation.core.tween(if (reduce) 0 else 270), label = "picks") { group ->
                                Column {
                                    group.forEachIndexed { i,t ->
                                        Row(Modifier.fillMaxWidth().bouncyClickable { onPlayTracks(group,i) }.padding(horizontal = 16.dp, vertical = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically) {
                                            CoverArt(t.coverArtUrl, t.displayTitle, Modifier.size(45.dp), cornerRadius = corners.small)
                                            Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                                                Text(t.displayTitle, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                Text(t.artist + " · " + t.album, fontSize = 12.sp, color = SaltTheme.colors.subText, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            }
                                            Text("▶", color = SaltTheme.colors.highlight, modifier = Modifier.padding(10.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                    HomeSectionKind.MIXES -> item(key = "home_section_mixes") {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            SectionHeader(title = "为你混音", actionText = "✦ AI 生成", onActionClick = onOpenAiPlaylist)
                            MixGrid(activeMixKind.takeIf { currentTrackId != null }, isPlaying, onPlayMix, pool)
                        }
                    }

                    HomeSectionKind.REDISCOVERY -> item(key = "home_section_rediscovery") {
                        val buckets = dashboardState.buckets
                        val visible = Rediscovery.entries.filter { it.tracks(buckets).isNotEmpty() }
                        if (visible.isNotEmpty()) Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            SectionHeader(title = "拾遗")
                            visible.chunked(2).forEach { group ->
                                Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    group.forEach { bucket ->
                                        val songs = bucket.tracks(buckets)
                                        RediscoveryCard(
                                            songs = songs, title = bucket.title, wide = group.size == 1,
                                            onOpen = { onBucket(bucket, songs) }, modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    HomeSectionKind.RECENT -> if (dashboardState.recentShortcuts.isNotEmpty()) {
                        item(key = "home_section_recent") {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                SectionHeader(
                                    title = "最近播放",
                                    actionText = "全部",
                                    onActionClick = onOpenRecentPlays
                                )
                                Column(
                                    modifier = Modifier.padding(horizontal = 16.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    dashboardState.recentShortcuts.chunked(2).forEach { pair ->
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            pair.forEach { shortcut ->
                                                RecentShortcutCard(
                                                    shortcut = shortcut,
                                                    onClick = {
                                                        when (shortcut) {
                                                            is RecentShortcut.ArtistShortcut -> onOpenArtist(shortcut.artist)
                                                            is RecentShortcut.AlbumShortcut -> onOpenAlbum(shortcut.album)
                                                            is RecentShortcut.PlaylistShortcut -> onOpenPlaylist(shortcut.playlist)
                                                            is RecentShortcut.SmartBucketShortcut -> {
                                                                if (shortcut.tracks.isNotEmpty()) {
                                                                    onRecordRediscoveryPlayed(shortcut.bucketKey, shortcut.title, shortcut.tracks.size)
                                                                    onPlayTracks(shortcut.tracks.shuffled(), 0)
                                                                }
                                                            }
                                                        }
                                                    },
                                                    modifier = Modifier.weight(1f)
                                                )
                                            }
                                            if (pair.size == 1) {
                                                Spacer(modifier = Modifier.weight(1f))
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    HomeSectionKind.NEW_ARRIVALS -> if (dashboardState.arrivals.isNotEmpty() || libraryState.starredTracks.isNotEmpty()) item(key = "home_section_new_arrivals") {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "最近添加",
                                    fontSize = 17.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(modifier = Modifier.weight(1f))
                                // Compact segmented toggle (入库 / 收藏)
                                Row(
                                    modifier = Modifier
                                        .clip(smallShape)
                                        .background(SaltTheme.colors.subBackground)
                                        .border(Dp.Hairline, SaltTheme.colors.stroke, smallShape)
                                        .padding(2.dp)
                                ) {
                                    listOf("入库", "收藏").forEachIndexed { idx, label ->
                                        val selected = arrivalMode == idx
                                        Box(
                                            modifier = Modifier
                                                .clip(smallShape)
                                                .background(if (selected) SaltTheme.colors.highlight else Color.Transparent)
                                                .clickable { arrivalMode = idx }
                                                .padding(horizontal = 10.dp, vertical = 4.dp)
                                        ) {
                                            Text(
                                                text = label,
                                                color = if (selected) SaltTheme.colors.onHighlight else SaltTheme.colors.subText,
                                                fontSize = 11.sp,
                                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                                            )
                                        }
                                    }
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "全部 >",
                                    color = SaltTheme.colors.subText,
                                    fontSize = 12.sp,
                                    modifier = Modifier
                                        .clickable {
                                            onNavigateLibraryTab(if (arrivalMode == 0) LibraryTab.ALBUMS else LibraryTab.STARRED)
                                        }
                                        .padding(vertical = 4.dp)
                                )
                            }

                            if (arrivalMode == 0 && dashboardState.arrivals.isEmpty()) {
                                Text("暂无近期入库歌曲", modifier = Modifier.padding(horizontal = 16.dp))
                            } else if (arrivalMode == 0) {
                                val arrivals = dashboardState.arrivals
                                LazyRow(contentPadding = PaddingValues(horizontal = 16.dp),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    items(arrivals) { entry ->
                                        val album = entry.album
                                        val track = entry.songs.firstOrNull()
                                        val play = {
                                            if (entry.songs.isNotEmpty()) onPlayTracks(entry.songs, 0)
                                            else if (album != null) onOpenAlbum(album)
                                        }
                                        val grouped = entry.songs.size > 1 || (album?.songCount ?: 0) > 1
                                        ArrivalCoverCard(
                                            badge = when {
                                                entry.songs.size > 1 -> "近期 ${entry.songs.size} 首"
                                                grouped || track == null -> "专辑"
                                                else -> "单曲"
                                            },
                                            title = if (grouped || track == null) album?.title ?: track?.album.orEmpty() else track.displayTitle,
                                            subtitle = album?.artist ?: track?.artist.orEmpty(),
                                            coverUrl = album?.coverArtUrl ?: track?.coverArtUrl,
                                            cacheKey = if (album?.coverArtUrl != null) album.coverArtKey?.let { "cover:${album.sourceId}:$it" }
                                                else track?.coverArtKey?.let { "cover:${track.sourceId}:$it" },
                                            onClick = { if (album != null && grouped) onOpenAlbum(album) else play() },
                                            onPlay = play.takeIf { entry.songs.isNotEmpty() }
                                        )
                                    }
                                }
                            } else {
                                val favs = libraryState.starredTracks.take(12)
                                if (favs.isEmpty()) {
                                    Text(
                                        text = "还没有收藏的歌曲，点击红心即可加入",
                                        color = SaltTheme.colors.subText,
                                        style = SaltTheme.textStyles.sub,
                                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                                    )
                                } else {
                                    LazyRow(
                                        contentPadding = PaddingValues(horizontal = 16.dp),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        items(favs, key = { "fav_t_${it.id}" }) { track ->
                                            ArrivalCoverCard(
                                                badge = "收藏",
                                                title = track.displayTitle,
                                                subtitle = track.artist,
                                                coverUrl = track.coverArtUrl,
                                                cacheKey = track.coverArtKey?.let { "cover:${track.sourceId}:$it" },
                                                onClick = {
                                                    onRecordFavoritesPlayed(libraryState.starredTracks.size, track.coverArtUrl)
                                                    onPlayTracks(favs, favs.indexOf(track).coerceAtLeast(0))
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    HomeSectionKind.STATS -> item(key = "home_section_stats") {
                        ListeningPreview(dashboardState.stats, onOpenStats)
                    }
                }
            }
        }
    }

    if (showConnectionSheet) {
        ConnectionStatusSheet(
            badgeState = badgeState,
            primaryServer = primaryServer,
            serverHealth = primaryHealth,
            lastSyncMs = preferences.lastLibrarySyncMs,
            isSyncing = libraryState.isLoading,
            offlineModeEnabled = preferences.offlineModeEnabled,
            errorDetail = libraryState.errors.firstOrNull() ?: primaryHealth?.errorSummary,
            onSyncNow = { onRefresh() },
            onToggleOfflineMode = { onToggleOfflineMode(it) },
            onOpenServerSettings = onOpenSettings,
            onDismiss = { showConnectionSheet = false }
        )
    }

}

@Composable
private fun HeroStatBlock(
    count: Int,
    label: String,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val countText = count.toString()
    val numberFontSize = when {
        countText.length >= 6 -> 13.sp
        countText.length == 5 -> 15.sp
        countText.length == 4 -> 17.sp
        else -> 20.sp
    }
    val corners = LocalHeliumCorners.current
    Column(
        modifier = modifier
            .bouncyClickable(onClick = onClick)
            .clip(corners.smallShape)
            .background(Color.White.copy(alpha = 0.94f))
            .padding(horizontal = 6.dp, vertical = 8.dp)
    ) {
        Text(
            text = countText,
            color = accent,
            fontSize = numberFontSize,
            letterSpacing = if (countText.length >= 5) (-0.5).sp else 0.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Visible
        )
        Text(
            text = label,
            color = Color(0xFF6B6559),
            fontSize = 11.sp,
            maxLines = 1
        )
    }
}

@Composable
private fun SectionHeader(
    title: String,
    subtitle: String? = null,
    actionText: String? = null,
    onActionClick: (() -> Unit)? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            fontSize = 17.sp,
            fontWeight = FontWeight.Bold
        )
        if (!subtitle.isNullOrBlank()) {
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = subtitle,
                color = SaltTheme.colors.subText,
                fontSize = 12.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false)
            )
        }
        Spacer(modifier = Modifier.weight(1f))
        if (!actionText.isNullOrBlank() && onActionClick != null) {
            Text(
                text = "$actionText  ›",
                color = SaltTheme.colors.highlight,
                fontSize = 13.sp,
                modifier = Modifier
                    .clickable(onClick = onActionClick)
                    .padding(vertical = 6.dp)
            )
        }
    }
}

@Composable
private fun CoverStack(songs: List<Track>, size: Dp, count: Int) {
    val corners = LocalHeliumCorners.current
    val covers = remember(songs, count) {
        songs.asSequence().filter { !it.coverArtUrl.isNullOrBlank() }
            .distinctBy { it.coverArtUrl }.take(count).toList().ifEmpty { songs.take(1) }
    }
    val step = size * 0.46f
    Box(Modifier.size(size + step * (covers.size - 1).coerceAtLeast(0), size)) {
        covers.indices.reversed().forEach { i ->
            val song = covers[i]
            CoverArt(song.coverArtUrl, contentDescription = song.displayTitle,
                cacheKey = song.coverArtKey?.let { "cover:${song.sourceId}:$it" },
                cornerRadius = corners.small, modifier = Modifier.offset(x = step * i).size(size)
                    .border(1.dp, SaltTheme.colors.subBackground, corners.smallShape))
        }
    }
}

@Composable
private fun RediscoveryCard(
    songs: List<Track>, title: String, wide: Boolean, onOpen: () -> Unit, modifier: Modifier
) {
    val corners = LocalHeliumCorners.current
    val surface = modifier.clip(corners.cardShape).background(SaltTheme.colors.subBackground)
        .bouncyClickable(onClick = onOpen).padding(12.dp)
    val label: @Composable () -> Unit = {
        Text(title, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
        Text("${songs.size} 首", color = SaltTheme.colors.text.copy(alpha = 0.68f), fontSize = 12.sp)
    }
    if (wide) {
        Row(surface, verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) { label() }
            CoverStack(songs, 48.dp, 4)
        }
    } else {
        Column(surface) {
            CoverStack(songs, 42.dp, 3)
            Spacer(Modifier.height(8.dp))
            label()
        }
    }
}

@Composable
private fun RecentShortcutCard(
    shortcut: RecentShortcut,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val corners = LocalHeliumCorners.current
    val shape = corners.smallShape
    Row(
        modifier = modifier
            .bouncyClickable(onClick = onClick)
            .clip(shape)
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (shortcut is RecentShortcut.SmartBucketShortcut && shortcut.tracks.isNotEmpty()) {
            CoverStack(shortcut.tracks, 30.dp, 2)
        } else CoverArt(
            url = shortcut.coverArtUrl,
            cacheKey = shortcut.coverArtKey,
            contentDescription = shortcut.title,
            cornerRadius = if (shortcut is RecentShortcut.ArtistShortcut) 20.dp else corners.small,
            modifier = Modifier.size(40.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = shortcut.title,
                fontWeight = FontWeight.Medium,
                fontSize = 13.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = shortcut.subtitle,
                color = SaltTheme.colors.text.copy(alpha = 0.68f),
                fontSize = 11.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun ArrivalCoverCard(
    badge: String,
    title: String,
    subtitle: String,
    coverUrl: String?,
    cacheKey: String?,
    onClick: () -> Unit,
    onPlay: (() -> Unit)? = onClick
) {
    val corners = LocalHeliumCorners.current
    Column(
        modifier = Modifier
            .width(126.dp)
            .bouncyClickable(onClick = onClick)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
        ) {
            CoverArt(
                url = coverUrl,
                cacheKey = cacheKey,
                contentDescription = title,
                cornerRadius = corners.medium,
                isAlbumPlaceholder = badge == "专辑",
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(6.dp)
                    .clip(LocalHeliumCorners.current.smallShape)
                    .background(Color.Black.copy(alpha = 0.56f))
                    .padding(horizontal = 6.dp, vertical = 2.dp)
            ) {
                Text(
                    text = badge,
                    color = Color.White,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Medium
                )
            }
            if (onPlay != null) Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(6.dp)
                    .size(48.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onPlay)
                    .padding(5.dp)
                    .clip(CircleShape)
                    .background(SaltTheme.colors.highlight),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.PlayArrow,
                    contentDescription = "播放",
                    tint = Color.White,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = title,
            fontWeight = FontWeight.SemiBold,
            fontSize = 13.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = subtitle,
            color = SaltTheme.colors.subText,
            fontSize = 11.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

private data class Quadruple<A, B, C, D>(
    val first: A,
    val second: B,
    val third: C,
    val fourth: D
)

internal fun dailyTracks(pool: List<Track>, favoriteArtists: Map<String, Int>, day: Long, batch: Int): List<Track> {
    if (pool.isEmpty()) return emptyList()
    val sorted = pool.distinctBy { it.id }.shuffled(kotlin.random.Random(day))
        .sortedByDescending { (favoriteArtists[it.artist] ?: 0).coerceAtMost(6) + (if (it.isStarred) 3 else 0) +
            (if (it.playCount == 0) 2 else 0) }
    val varied = sorted.distinctBy { it.artist }
    val items = varied + (sorted - varied.toSet())
    return List(minOf(3,items.size)) { items[((batch.toLong()*3 + it) % items.size).toInt()] }
}
