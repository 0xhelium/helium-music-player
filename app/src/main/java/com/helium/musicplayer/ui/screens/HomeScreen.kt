package com.helium.musicplayer.ui.screens

import com.helium.musicplayer.ui.theme.musicSurface

import androidx.compose.foundation.layout.offset
import androidx.compose.material.icons.outlined.CloudDone
import androidx.compose.material.icons.outlined.Settings
import com.helium.musicplayer.ui.components.HeliumPullToRefreshBox
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.ui.graphics.graphicsLayer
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
import com.helium.musicplayer.ui.components.TopBarActionIconButton
import com.helium.musicplayer.ui.components.UnifiedPageTopBar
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
    artistAvatarMap: Map<String, String> = emptyMap(),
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
        libraryState.isLoading || libraryState.isRefreshing -> ConnectionBadgeState.SYNCING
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
    var previousBatchIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    val picks = remember(pool, libraryState.starredArtists, libraryState.starredAlbums, history, batch) {
        generateRecommendedQueue(
            pool = pool,
            starredArtists = libraryState.starredArtists,
            starredAlbums = libraryState.starredAlbums,
            history = history,
            day = System.currentTimeMillis() / 86_400_000L,
            batch = batch,
            previousBatchIds = previousBatchIds,
            queueSize = 20
        )
    }
    val displayedPicks = remember(picks) { picks.take(3) }
    val visibleSections = remember(preferences.homeSectionOrder, preferences.hiddenHomeSections) {
        preferences.homeSectionOrder.filterNot { it in preferences.hiddenHomeSections }
    }
    val homeScrolled by remember {
        androidx.compose.runtime.derivedStateOf {
            listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 12
        }
    }

    val isDarkTheme = SaltTheme.configs.isDarkTheme
    val connectedTint = if (isDarkTheme) Color(0xFF6BB177).copy(alpha = 0.82f) else Color(0xFF3A7D44).copy(alpha = 0.88f)
    val (statusBg, statusFg, statusIcon, statusLabel) = when (badgeState) {
        ConnectionBadgeState.CONNECTED -> Quadruple(
            connectedTint.copy(alpha = 0.14f),
            connectedTint,
            Icons.Outlined.CloudDone,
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

    Column(
        modifier = modifier
            .fillMaxSize()
            .musicSurface()
    ) {
        UnifiedPageTopBar(
            title = "Helium",
            showDivider = homeScrolled
        ) {
            if (badgeState == ConnectionBadgeState.CONNECTED) {
                TopBarActionIconButton(
                    icon = statusIcon,
                    contentDescription = statusLabel,
                    tint = statusFg,
                    onClick = {
                        onProbeLatency()
                        showConnectionSheet = true
                    }
                )
            } else {
                Row(
                    modifier = Modifier
                        .bouncyClickable(pressedScale = 0.94f) {
                            onProbeLatency()
                            showConnectionSheet = true
                        }
                        .padding(horizontal = 4.dp, vertical = 10.dp)
                        .clip(RoundedCornerShape(50))
                        .background(statusBg)
                        .padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = statusIcon,
                        contentDescription = statusLabel,
                        tint = statusFg,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = statusLabel,
                        color = statusFg,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
            TopBarActionIconButton(
                icon = Icons.Rounded.Search,
                contentDescription = "搜索",
                onClick = onOpenSearch
            )
            TopBarActionIconButton(
                icon = Icons.Outlined.Settings,
                contentDescription = "设置",
                onClick = onOpenSettings
            )
        }

        HeliumPullToRefreshBox(
            isRefreshing = libraryState.isRefreshing,
            onRefresh = onRefresh,
            modifier = Modifier.fillMaxSize()
        ) {
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(top = 4.dp, bottom = com.helium.musicplayer.ui.LocalPlayerInset.current),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                if (currentTrackId != null) item(key = "home_feature") { playerCard() }

            visibleSections.forEach { section ->
                when (section) {
                    HomeSectionKind.PICKS -> if (displayedPicks.isNotEmpty()) item(key = "daily") {
                        Column {
                            SectionHeader(
                                title = when (hour) {
                                    in 5..10 -> "清晨，听点喜欢的"
                                    in 11..17 -> "午后随心听"
                                    in 18..22 -> "今晚的私人推荐"
                                    else -> "夜深了，慢慢听"
                                },
                                actionText = if (pool.size > 3) "换一批 ↻" else null,
                                onActionClick = {
                                    previousBatchIds = picks.mapTo(hashSetOf()) { it.id }
                                    batch++
                                }
                            )
                            val reduce = com.helium.musicplayer.ui.theme.rememberReducedMotionEnabled()
                            androidx.compose.animation.Crossfade(
                                targetState = displayedPicks,
                                animationSpec = androidx.compose.animation.core.tween(if (reduce) 0 else 270),
                                label = "picks"
                            ) { visibleGroup ->
                                Column {
                                    visibleGroup.forEachIndexed { i, t ->
                                        Row(
                                            Modifier
                                                .fillMaxWidth()
                                                .bouncyClickable { onPlayTracks(picks, i) }
                                                .padding(horizontal = 16.dp, vertical = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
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
                                                    artistAvatarMap = artistAvatarMap,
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
                                        val custom = album?.let { LocalAlbumArtwork.current?.get(it) }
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
                                            coverUrl = custom ?: album?.coverArtUrl ?: track?.coverArtUrl,
                                            cacheKey = if (custom != null) null else if (album?.coverArtUrl != null) album.coverArtKey?.let { "cover:${album.sourceId}:$it" }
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
    }

    if (showConnectionSheet) {
        ConnectionStatusSheet(
            badgeState = badgeState,
            primaryServer = primaryServer,
            serverHealth = primaryHealth,
            lastSyncMs = preferences.lastLibrarySyncMs,
            isSyncing = libraryState.isLoading || libraryState.isRefreshing,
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
            val spin = remember { androidx.compose.runtime.mutableIntStateOf(0) }
            if (actionText == "换一批 ↻") {
                val angle = androidx.compose.animation.core.animateFloatAsState(spin.intValue * 360f,
                    androidx.compose.animation.core.tween(if (com.helium.musicplayer.ui.theme.rememberReducedMotionEnabled()) 0 else 320), label = "refresh")
                Text("↻", Modifier.clickable { spin.intValue++; onActionClick() }.padding(6.dp)
                    .graphicsLayer { rotationZ = angle.value }, color = SaltTheme.colors.highlight)
            }
            Text(
                text = if (actionText == "换一批 ↻") "换一批" else "$actionText  ›",
                color = SaltTheme.colors.highlight,
                fontSize = 13.sp,
                modifier = Modifier
                    .clickable { spin.intValue++; onActionClick() }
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
    val surface = modifier.bouncyClickable(onClick = onOpen).clip(corners.cardShape)
        .background(SaltTheme.colors.subBackground).padding(12.dp)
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
    artistAvatarMap: Map<String, String> = emptyMap(),
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val corners = LocalHeliumCorners.current
    val shape = corners.smallShape
    val isArtist = shortcut is RecentShortcut.ArtistShortcut
    val resolvedUrl = if (shortcut is RecentShortcut.ArtistShortcut) {
        val key = shortcut.artist.name.trim().lowercase()
        artistAvatarMap[key]?.takeIf { it.isNotBlank() } ?: shortcut.coverArtUrl
    } else {
        shortcut.coverArtUrl
    }
    val resolvedCacheKey = if (shortcut is RecentShortcut.ArtistShortcut) {
        val key = shortcut.artist.name.trim().lowercase()
        resolvedUrl?.let { "artist_avatar:$key:$it" }
    } else {
        shortcut.coverArtKey
    }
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
            url = resolvedUrl,
            cacheKey = resolvedCacheKey,
            contentDescription = shortcut.title,
            cornerRadius = if (isArtist) 20.dp else corners.small,
            isArtistAvatar = isArtist,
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

internal fun generateRecommendedQueue(
    pool: List<Track>,
    starredArtists: List<Artist> = emptyList(),
    starredAlbums: List<Album> = emptyList(),
    history: List<com.helium.musicplayer.data.db.PlayHistoryEntity> = emptyList(),
    day: Long,
    batch: Int,
    previousBatchIds: Set<String> = emptySet(),
    queueSize: Int = 20,
    nowMs: Long = System.currentTimeMillis()
): List<Track> {
    val uniquePool = pool.distinctBy { it.id }
    if (uniquePool.isEmpty() || queueSize <= 0) return emptyList()
    val targetCount = minOf(queueSize, uniquePool.size)

    val starredArtistKeys = hashSetOf<String>()
    val starredArtistNames = hashSetOf<String>()
    for (ar in starredArtists) {
        starredArtistKeys += ar.id
        starredArtistKeys += "${ar.sourceId}:${ar.remoteId}"
        val norm = ar.name.trim().lowercase()
        if (norm.isNotEmpty()) starredArtistNames += norm
    }

    val starredAlbumKeys = hashSetOf<String>()
    val starredAlbumTitles = hashSetOf<String>()
    for (al in starredAlbums) {
        starredAlbumKeys += al.id
        starredAlbumKeys += "${al.sourceId}:${al.remoteId}"
        val norm = al.title.trim().lowercase()
        if (norm.isNotEmpty()) starredAlbumTitles += "${al.sourceId}:$norm"
    }

    val historyCounts = hashMapOf<String, Int>()
    val historyLastPlayed = hashMapOf<String, Long>()
    val recentThresholdMs = nowMs - 86_400_000L
    val longUnplayedThresholdMs = nowMs - 30L * 86_400_000L
    val recentPlayedIds = hashSetOf<String>()

    history.forEachIndexed { idx, entry ->
        historyCounts[entry.trackId] = (historyCounts[entry.trackId] ?: 0) + 1
        val prev = historyLastPlayed[entry.trackId]
        if (prev == null || entry.playedAtMs > prev) {
            historyLastPlayed[entry.trackId] = entry.playedAtMs
        }
        if (idx < 20 || entry.playedAtMs >= recentThresholdMs) {
            recentPlayedIds += entry.trackId
        }
    }

    val rng = kotlin.random.Random(day * 1_000_003L + batch * 9_973L + uniquePool.size)
    val avoidPrevBatch = previousBatchIds.isNotEmpty() && uniquePool.size > 3

    data class ScoredTrack(
        val track: Track,
        val score: Double,
        val isUnheard: Boolean
    )

    val scored = uniquePool.map { t ->
        var score = 0.0
        if (t.isStarred) score += 6.0

        val artistMatched = (t.artistId != null && "${t.sourceId}:${t.artistId}" in starredArtistKeys) ||
            (t.artist.trim().lowercase() in starredArtistNames)
        if (artistMatched) score += 5.0

        val albumMatched = (t.albumId != null && "${t.sourceId}:${t.albumId}" in starredAlbumKeys) ||
            ("${t.sourceId}:${t.album.trim().lowercase()}" in starredAlbumTitles)
        if (albumMatched) score += 4.0

        val effectivePlays = maxOf(t.playCount, historyCounts[t.id] ?: 0)
        val effectiveLastPlayed = listOfNotNull(t.lastPlayedMs, historyLastPlayed[t.id]).maxOrNull()
        val isUnheard = effectivePlays == 0 && effectiveLastPlayed == null

        if (effectivePlays >= 3) score += 3.0
        if (effectivePlays > 0 && effectiveLastPlayed != null && effectiveLastPlayed < longUnplayedThresholdMs) {
            score += 2.0
        }
        if (isUnheard) score += 1.0
        if (t.id in recentPlayedIds) score -= 4.0
        if (avoidPrevBatch && t.id in previousBatchIds) score -= 9.5

        // Gentle deterministic randomness so batches feel alive without breaking preference order
        score += rng.nextDouble() * 2.8
        ScoredTrack(t, score, isUnheard)
    }.sortedByDescending { it.score }

    val explorationPool = scored.filter { it.isUnheard }.toMutableList()
    val mainPool = scored.toMutableList()
    val explorationSlots = when {
        targetCount >= 15 -> setOf(2, 7, 12, 17)
        targetCount >= 8 -> setOf(2, 6)
        targetCount >= 4 -> setOf(2)
        else -> emptySet()
    }

    val pickedIds = hashSetOf<String>()
    val result = ArrayList<Track>(targetCount)

    fun pickNextFrom(candidates: MutableList<ScoredTrack>, lastArtist: String?): Track? {
        val normLast = lastArtist?.trim()?.lowercase()
        val diffIdx = if (!normLast.isNullOrEmpty()) {
            candidates.indexOfFirst {
                it.track.id !in pickedIds && it.track.artist.trim().lowercase() != normLast
            }
        } else {
            candidates.indexOfFirst { it.track.id !in pickedIds }
        }
        val chosenIdx = if (diffIdx >= 0) diffIdx else candidates.indexOfFirst { it.track.id !in pickedIds }
        if (chosenIdx < 0) return null
        val chosen = candidates.removeAt(chosenIdx).track
        pickedIds += chosen.id
        return chosen
    }

    for (slot in 0 until targetCount) {
        val lastArtist = result.lastOrNull()?.artist
        val picked = if (slot in explorationSlots) {
            pickNextFrom(explorationPool, lastArtist) ?: pickNextFrom(mainPool, lastArtist)
        } else {
            pickNextFrom(mainPool, lastArtist)
        } ?: break
        result += picked
    }
    return result
}

internal fun dailyTracks(pool: List<Track>, favoriteArtists: Map<String, Int>, day: Long, batch: Int): List<Track> {
    if (pool.isEmpty()) return emptyList()
    val sorted = pool.distinctBy { it.id }.shuffled(kotlin.random.Random(day))
        .sortedByDescending { (favoriteArtists[it.artist] ?: 0).coerceAtMost(6) + (if (it.isStarred) 3 else 0) +
            (if (it.playCount == 0) 2 else 0) }
    val varied = sorted.distinctBy { it.artist }
    val items = varied + (sorted - varied.toSet())
    return List(minOf(3, items.size)) { items[((batch.toLong() * 3 + it) % items.size).toInt()] }
}
