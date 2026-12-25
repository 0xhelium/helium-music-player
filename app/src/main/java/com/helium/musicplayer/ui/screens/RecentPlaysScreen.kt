package com.helium.musicplayer.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.AllInclusive
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.helium.musicplayer.core.model.Album
import com.helium.musicplayer.core.model.Artist
import com.helium.musicplayer.core.model.Playlist
import com.helium.musicplayer.core.model.RecentSourceKind
import com.helium.musicplayer.core.model.Track
import com.helium.musicplayer.data.MixKind
import com.helium.musicplayer.data.RecentShortcut
import com.helium.musicplayer.data.db.PlayHistoryEntity
import com.helium.musicplayer.data.db.RecentPlaySourceEntity
import com.helium.musicplayer.ui.LibraryUiState
import com.helium.musicplayer.ui.components.CoverArt
import com.helium.musicplayer.ui.components.ElasticSegmentedControl
import com.helium.musicplayer.ui.components.TrackActionSheet
import com.helium.musicplayer.ui.theme.LocalHeliumCorners
import com.helium.musicplayer.ui.theme.bouncyClickable
import com.moriafly.salt.ui.ItemDivider
import com.moriafly.salt.ui.SaltTheme
import com.moriafly.salt.ui.Text
import java.text.SimpleDateFormat
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.util.Date
import java.util.Locale

private data class RecentSourceCardModel(
    val key: String,
    val kind: RecentSourceKind,
    val targetId: String,
    val title: String,
    val subtitle: String,
    val coverArtUrl: String?,
    val coverArtKey: String?,
    val accentColor: Color,
    val onOpen: () -> Unit,
    val onQuickPlay: () -> Unit
)

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun RecentPlaysScreen(
    recentSources: List<RecentPlaySourceEntity>,
    playHistory: List<PlayHistoryEntity>,
    dashboardState: HomeDashboardUiState,
    libraryState: LibraryUiState,
    artistAvatarMap: Map<String, String>,
    cachedTrackIds: Set<String>,
    currentTrackId: String?,
    onBack: () -> Unit,
    onPlayMix: (MixKind) -> Unit,
    onStartTrackMix: (Track) -> Unit,
    onStartArtistMix: (String) -> Unit,
    onPlayTracks: (List<Track>, Int) -> Unit,
    onPlayNext: (Track) -> Unit,
    onAddToQueue: (Track) -> Unit,
    onAddToPlaylist: (Track) -> Unit,
    onDownloadOffline: (Track) -> Unit,
    onDeleteOffline: (String) -> Unit,
    onShowSpecs: (Track) -> Unit,
    onToggleStar: (Track) -> Unit,
    onOpenAlbum: (Album) -> Unit,
    onOpenArtist: (Artist) -> Unit,
    onOpenPlaylist: (Playlist) -> Unit,
    onClearSources: () -> Unit,
    onClearHistory: () -> Unit,
    modifier: Modifier = Modifier
) {
    val corners = LocalHeliumCorners.current
    var selectedTab by remember { mutableIntStateOf(0) } // 0 = 来源, 1 = 单曲
    var actionSheetTrack by remember { mutableStateOf<Track?>(null) }

    val trackById = remember(libraryState.tracks) { libraryState.tracks.associateBy { it.id } }
    val albumById = remember(libraryState.albums) { libraryState.albums.associateBy { it.id } }
    val artistById = remember(libraryState.artists) { libraryState.artists.associateBy { it.id } }
    val playlistById = remember(libraryState.playlists) { libraryState.playlists.associateBy { it.id } }

    // Build unified source grid items: explicit recorded sources first, then fallback dashboard shortcuts
    val sourceCards = remember(recentSources, dashboardState, libraryState, artistAvatarMap) {
        val list = mutableListOf<RecentSourceCardModel>()
        val seenKeys = HashSet<String>()

        for (entity in recentSources) {
            if (!seenKeys.add(entity.sourceKey)) continue
            val kind = runCatching { RecentSourceKind.valueOf(entity.kind) }.getOrDefault(RecentSourceKind.MIX)
            val model = buildModelFromEntity(
                entity = entity,
                kind = kind,
                albumById = albumById,
                artistById = artistById,
                playlistById = playlistById,
                trackById = trackById,
                libraryState = libraryState,
                dashboardState = dashboardState,
                artistAvatarMap = artistAvatarMap,
                onPlayMix = onPlayMix,
                onStartTrackMix = onStartTrackMix,
                onStartArtistMix = onStartArtistMix,
                onPlayTracks = onPlayTracks,
                onOpenAlbum = onOpenAlbum,
                onOpenArtist = onOpenArtist,
                onOpenPlaylist = onOpenPlaylist
            )
            if (model != null) list += model
        }

        // Supplement with dashboard shortcuts & built-in mixes so grid always feels alive
        for (sc in dashboardState.recentShortcuts) {
            val scKey = when (sc) {
                is RecentShortcut.AlbumShortcut -> "al:${sc.album.id}"
                is RecentShortcut.ArtistShortcut -> "ar:${sc.artist.id}"
                is RecentShortcut.PlaylistShortcut -> "pl:${sc.playlist.id}"
                is RecentShortcut.SmartBucketShortcut -> "sb:${sc.bucketKey}"
            }
            if (!seenKeys.add(scKey)) continue
            when (sc) {
                is RecentShortcut.AlbumShortcut -> list += RecentSourceCardModel(
                    key = scKey,
                    kind = RecentSourceKind.ALBUM,
                    targetId = sc.album.id,
                    title = sc.album.title,
                    subtitle = "${sc.album.songCount} 首",
                    coverArtUrl = sc.coverArtUrl,
                    coverArtKey = sc.coverArtKey,
                    accentColor = Color(0xFF6B5A14),
                    onOpen = { onOpenAlbum(sc.album) },
                    onQuickPlay = {
                        val tracks = libraryState.tracks.filter {
                            it.albumId == sc.album.id || it.album.equals(sc.album.title, ignoreCase = true)
                        }
                        if (tracks.isNotEmpty()) onPlayTracks(tracks, 0) else onOpenAlbum(sc.album)
                    }
                )
                is RecentShortcut.ArtistShortcut -> list += RecentSourceCardModel(
                    key = scKey,
                    kind = RecentSourceKind.ARTIST,
                    targetId = sc.artist.id,
                    title = sc.artist.name,
                    subtitle = sc.subtitle,
                    coverArtUrl = artistAvatarMap[sc.artist.name.trim().lowercase()] ?: sc.coverArtUrl,
                    coverArtKey = sc.coverArtKey,
                    accentColor = Color(0xFF4A5D52),
                    onOpen = { onOpenArtist(sc.artist) },
                    onQuickPlay = { onStartArtistMix(sc.artist.name) }
                )
                is RecentShortcut.PlaylistShortcut -> list += RecentSourceCardModel(
                    key = scKey,
                    kind = RecentSourceKind.PLAYLIST,
                    targetId = sc.playlist.id,
                    title = sc.playlist.name,
                    subtitle = "${sc.playlist.songCount} 首",
                    coverArtUrl = sc.coverArtUrl,
                    coverArtKey = sc.coverArtKey,
                    accentColor = Color(0xFF5D6B9E),
                    onOpen = { onOpenPlaylist(sc.playlist) },
                    onQuickPlay = { onOpenPlaylist(sc.playlist) }
                )
                is RecentShortcut.SmartBucketShortcut -> list += RecentSourceCardModel(
                    key = scKey,
                    kind = RecentSourceKind.REDISCOVERY,
                    targetId = sc.bucketKey,
                    title = sc.title,
                    subtitle = "${sc.tracks.size} 首",
                    coverArtUrl = null,
                    coverArtKey = null,
                    accentColor = if (sc.bucketKey == "oldies") Color(0xFFD9C378) else Color(0xFF4A6B5D),
                    onOpen = { if (sc.tracks.isNotEmpty()) onPlayTracks(sc.tracks.shuffled(), 0) },
                    onQuickPlay = { if (sc.tracks.isNotEmpty()) onPlayTracks(sc.tracks.shuffled(), 0) }
                )
            }
        }

        if (libraryState.starredTracks.isNotEmpty() && seenKeys.add("fav:all")) {
            list += RecentSourceCardModel(
                key = "fav:all",
                kind = RecentSourceKind.FAVORITES,
                targetId = "all",
                title = "我的收藏",
                subtitle = "${libraryState.starredTracks.size} 首",
                coverArtUrl = null,
                coverArtKey = null,
                accentColor = Color(0xFFA82C2E),
                onOpen = { onPlayTracks(libraryState.starredTracks, 0) },
                onQuickPlay = { onPlayTracks(libraryState.starredTracks.shuffled(), 0) }
            )
        }
        list
    }

    // Group playHistory by LocalDate descending
    val groupedTracks = remember(playHistory) {
        val zone = ZoneId.systemDefault()
        val today = LocalDate.now(zone)
        playHistory
            .groupBy { Instant.ofEpochMilli(it.playedAtMs).atZone(zone).toLocalDate() }
            .entries
            .sortedByDescending { it.key }
            .map { (date, entries) ->
                val label = when {
                    date == today -> "今天"
                    date == today.minusDays(1) -> "昨天"
                    date.year == today.year -> "${date.monthValue} 月 ${date.dayOfMonth} 日"
                    else -> "${date.year} 年 ${date.monthValue} 月 ${date.dayOfMonth} 日"
                }
                label to entries
            }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(SaltTheme.colors.background)
    ) {
        // Header bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "返回",
                    tint = SaltTheme.colors.text
                )
            }
            Text(
                text = "最近播放",
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f)
            )
            IconButton(
                onClick = {
                    if (selectedTab == 0) onClearSources() else onClearHistory()
                }
            ) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = "清空记录",
                    tint = SaltTheme.colors.subText
                )
            }
        }

        // Elastic Segmented Switch: 来源 | 单曲
        ElasticSegmentedControl(
            options = listOf(
                "来源" to Icons.Rounded.Layers,
                "单曲" to Icons.Rounded.MusicNote
            ),
            selectedIndex = selectedTab,
            onSelect = { selectedTab = it },
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
        )

        AnimatedContent(
            targetState = selectedTab,
            transitionSpec = {
                fadeIn(tween(180)) togetherWith fadeOut(tween(130))
            },
            modifier = Modifier.weight(1f),
            label = "recentPlaysTabContent"
        ) { tab ->
            if (tab == 0) {
                if (sourceCards.isEmpty()) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "播放歌单、专辑、歌手或混音后，会按时间汇总在这里",
                            color = SaltTheme.colors.subText,
                            fontSize = 13.sp
                        )
                    }
                } else {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(3),
                        contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 10.dp, bottom = 96.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(sourceCards, key = { it.key }) { item ->
                            RecentSourceGridCard(item = item)
                        }
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 8.dp, bottom = 96.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Explanatory note matching screenshot 2
                    item(key = "scrobble_note") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 4.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Smartphone,
                                contentDescription = null,
                                tint = SaltTheme.colors.subText,
                                modifier = Modifier
                                    .padding(top = 2.dp)
                                    .size(15.dp)
                            )
                            Text(
                                text = "这台手机上播过的，播到一半或满 4 分钟才算一遍（跟 Scrobble 门槛）",
                                color = SaltTheme.colors.subText,
                                fontSize = 12.sp,
                                lineHeight = 17.sp
                            )
                        }
                    }

                    if (groupedTracks.isEmpty()) {
                        item(key = "empty_history") {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 48.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "还没有单曲播放记录，听完半首歌后会出现在这里",
                                    color = SaltTheme.colors.subText,
                                    fontSize = 13.sp
                                )
                            }
                        }
                    } else {
                        groupedTracks.forEach { (dateLabel, entries) ->
                            item(key = "group_$dateLabel") {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(
                                            text = dateLabel,
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = "${entries.size} 首",
                                            color = SaltTheme.colors.subText,
                                            fontSize = 12.sp
                                        )
                                    }

                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(corners.cardShape)
                                            .background(SaltTheme.colors.subBackground)
                                            .border(Dp.Hairline, SaltTheme.colors.stroke, corners.cardShape)
                                    ) {
                                        val timeFmt = remember { SimpleDateFormat("HH:mm", Locale.getDefault()) }
                                        entries.forEachIndexed { idx, entry ->
                                            val resolvedTrack = trackById[entry.trackId]
                                            val isCurrent = entry.trackId == currentTrackId
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .combinedClickable(
                                                        onClick = {
                                                            if (resolvedTrack != null) {
                                                                val queue = entries.mapNotNull { trackById[it.trackId] }
                                                                val startIdx = queue.indexOfFirst { it.id == resolvedTrack.id }.coerceAtLeast(0)
                                                                onPlayTracks(if (queue.isNotEmpty()) queue else listOf(resolvedTrack), startIdx)
                                                            }
                                                        },
                                                        onLongClick = {
                                                            if (resolvedTrack != null) actionSheetTrack = resolvedTrack
                                                        }
                                                    )
                                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                CoverArt(
                                                    url = resolvedTrack?.coverArtUrl ?: entry.coverArtUrl,
                                                    cacheKey = (resolvedTrack?.coverArtKey ?: entry.coverArtKey)?.let { "cover:${entry.sourceId}:$it" },
                                                    contentDescription = entry.title,
                                                    cornerRadius = corners.small + 2.dp,
                                                    modifier = Modifier.size(44.dp)
                                                )
                                                Spacer(modifier = Modifier.width(12.dp))
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = entry.title,
                                                        color = if (isCurrent) SaltTheme.colors.highlight else SaltTheme.colors.text,
                                                        fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Medium,
                                                        fontSize = 14.sp,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                    Spacer(modifier = Modifier.height(2.dp))
                                                    Text(
                                                        text = buildString {
                                                            append(entry.artist)
                                                            if (entry.album.isNotBlank()) append(" · ${entry.album}")
                                                        },
                                                        color = SaltTheme.colors.subText,
                                                        fontSize = 12.sp,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                                Spacer(modifier = Modifier.width(8.dp))
                                                Text(
                                                    text = timeFmt.format(Date(entry.playedAtMs)),
                                                    color = SaltTheme.colors.subText,
                                                    fontSize = 12.sp
                                                )
                                            }
                                            if (idx < entries.lastIndex) {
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
        }
    }

    actionSheetTrack?.let { t ->
        TrackActionSheet(
            track = t,
            isStreamCached = t.id in cachedTrackIds,
            onDismiss = { actionSheetTrack = null },
            onPlayNow = { onPlayTracks(listOf(t), 0) },
            onPlayNext = { onPlayNext(t) },
            onAddToQueue = { onAddToQueue(t) },
            onAddToPlaylist = { onAddToPlaylist(t) },
            onStartTrackMix = { onStartTrackMix(t) },
            onStartArtistMix = { onStartArtistMix(t.artist) },
            onToggleStar = { onToggleStar(t) },
            onDownloadOffline = { onDownloadOffline(t) },
            onDeleteOffline = { onDeleteOffline(t.id) },
            onShowSpecs = { onShowSpecs(t) }
        )
    }
}

@Composable
private fun RecentSourceGridCard(
    item: RecentSourceCardModel
) {
    val corners = LocalHeliumCorners.current
    val (badgeIcon, badgeBg, badgeFg) = when (item.kind) {
        RecentSourceKind.MIX -> Triple(Icons.Rounded.AllInclusive, Color(0xFFE6F0D8), Color(0xFF2D4A22))
        RecentSourceKind.PLAYLIST -> Triple(Icons.AutoMirrored.Rounded.QueueMusic, Color(0xFF2B2D30).copy(alpha = 0.78f), Color.White)
        RecentSourceKind.ALBUM -> Triple(Icons.Rounded.Album, Color(0xFF3E3524).copy(alpha = 0.80f), Color.White)
        RecentSourceKind.ARTIST -> Triple(Icons.Rounded.Person, Color(0xFF3F5347), Color.White)
        RecentSourceKind.REDISCOVERY -> Triple(Icons.Rounded.Lightbulb, Color(0xFF424743).copy(alpha = 0.82f), Color.White)
        RecentSourceKind.FAVORITES -> Triple(Icons.Rounded.Favorite, Color(0xFFFFEBEE), Color(0xFFB71C1C))
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .bouncyClickable(onClick = item.onOpen),
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .clip(corners.cardShape)
                .background(item.accentColor)
        ) {
            if (!item.coverArtUrl.isNullOrBlank()) {
                CoverArt(
                    url = item.coverArtUrl,
                    cacheKey = item.coverArtKey,
                    contentDescription = item.title,
                    cornerRadius = corners.medium,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                // Stylized topographic/wave pattern background for Mix / Rediscovery / Favorites
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.linearGradient(
                                listOf(item.accentColor, item.accentColor.copy(alpha = 0.78f))
                            )
                        )
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val lineColor = Color.White.copy(alpha = 0.14f)
                        for (i in 0..4) {
                            val y = size.height * (0.18f + i * 0.18f)
                            val p = Path().apply {
                                moveTo(0f, y)
                                cubicTo(
                                    size.width * 0.35f, y - 16f,
                                    size.width * 0.65f, y + 16f,
                                    size.width, y - 4f
                                )
                            }
                            drawPath(p, color = lineColor, style = Stroke(width = 1.5f))
                        }
                    }
                    val centerIcon: ImageVector = when (item.kind) {
                        RecentSourceKind.MIX -> Icons.Rounded.LocalFireDepartment
                        RecentSourceKind.REDISCOVERY -> Icons.Rounded.History
                        RecentSourceKind.FAVORITES -> Icons.Rounded.Favorite
                        RecentSourceKind.ARTIST -> Icons.Rounded.Person
                        RecentSourceKind.ALBUM -> Icons.Rounded.Album
                        RecentSourceKind.PLAYLIST -> Icons.AutoMirrored.Rounded.QueueMusic
                    }
                    Icon(
                        imageVector = centerIcon,
                        contentDescription = null,
                        tint = if (item.accentColor == Color(0xFFD9C378)) Color(0xFF3E3008) else Color.White.copy(alpha = 0.92f),
                        modifier = Modifier
                            .align(Alignment.Center)
                            .size(34.dp)
                    )
                }
            }

            // Top-left source kind badge
            Row(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(6.dp)
                    .clip(corners.pillShape)
                    .background(badgeBg)
                    .padding(horizontal = 6.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Icon(
                    imageVector = badgeIcon,
                    contentDescription = null,
                    tint = badgeFg,
                    modifier = Modifier.size(10.dp)
                )
                Text(
                    text = item.kind.label,
                    color = badgeFg,
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1
                )
            }

            // Bottom-right quick play circle
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(6.dp)
                    .size(30.dp)
                    .bouncyClickable(pressedScale = 0.90f, onClick = item.onQuickPlay)
                    .clip(CircleShape)
                    .background(SaltTheme.colors.highlight.copy(alpha = 0.94f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.PlayArrow,
                    contentDescription = "播放",
                    tint = SaltTheme.colors.onHighlight,
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        Column(modifier = Modifier.padding(horizontal = 2.dp)) {
            Text(
                text = item.title,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = item.subtitle,
                color = SaltTheme.colors.subText,
                fontSize = 11.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

private fun buildModelFromEntity(
    entity: RecentPlaySourceEntity,
    kind: RecentSourceKind,
    albumById: Map<String, Album>,
    artistById: Map<String, Artist>,
    playlistById: Map<String, Playlist>,
    trackById: Map<String, Track>,
    libraryState: LibraryUiState,
    dashboardState: HomeDashboardUiState,
    artistAvatarMap: Map<String, String>,
    onPlayMix: (MixKind) -> Unit,
    onStartTrackMix: (Track) -> Unit,
    onStartArtistMix: (String) -> Unit,
    onPlayTracks: (List<Track>, Int) -> Unit,
    onOpenAlbum: (Album) -> Unit,
    onOpenArtist: (Artist) -> Unit,
    onOpenPlaylist: (Playlist) -> Unit
): RecentSourceCardModel? {
    return when (kind) {
        RecentSourceKind.MIX -> {
            val builtIn = runCatching { MixKind.valueOf(entity.targetId) }.getOrNull()
            val accent = when {
                entity.sourceKey.contains("FAVORITE") || entity.sourceKey.startsWith("mix_artist:") -> Color(0xFF9F2A2C)
                entity.sourceKey.contains("RECENT") -> Color(0xFF3E6B52)
                else -> Color(0xFF7B6B28)
            }
            val trigger: () -> Unit = {
                when {
                    builtIn != null -> onPlayMix(builtIn)
                    entity.sourceKey.startsWith("mix_artist:") -> onStartArtistMix(entity.targetId)
                    entity.sourceKey.startsWith("mix_track:") -> trackById[entity.targetId]?.let { onStartTrackMix(it) }
                    else -> onPlayMix(MixKind.RANDOM_ROAM)
                }
            }
            RecentSourceCardModel(
                key = entity.sourceKey,
                kind = kind,
                targetId = entity.targetId,
                title = entity.title,
                subtitle = entity.subtitle,
                coverArtUrl = if (builtIn != null) null else entity.coverArtUrl,
                coverArtKey = entity.coverArtKey,
                accentColor = accent,
                onOpen = trigger,
                onQuickPlay = trigger
            )
        }
        RecentSourceKind.ALBUM -> {
            val al = albumById[entity.targetId]
            val openFn = { if (al != null) onOpenAlbum(al) }
            val playFn = {
                val tracks = libraryState.tracks.filter {
                    it.albumId == entity.targetId || (al != null && it.album.equals(al.title, ignoreCase = true))
                }
                if (tracks.isNotEmpty()) onPlayTracks(tracks, 0) else openFn()
            }
            RecentSourceCardModel(
                key = entity.sourceKey,
                kind = kind,
                targetId = entity.targetId,
                title = al?.title ?: entity.title,
                subtitle = entity.subtitle,
                coverArtUrl = al?.coverArtUrl ?: entity.coverArtUrl,
                coverArtKey = entity.coverArtKey,
                accentColor = Color(0xFF6B5A14),
                onOpen = openFn,
                onQuickPlay = playFn
            )
        }
        RecentSourceKind.ARTIST -> {
            val ar = artistById[entity.targetId]
            val name = ar?.name ?: entity.title
            RecentSourceCardModel(
                key = entity.sourceKey,
                kind = kind,
                targetId = entity.targetId,
                title = name,
                subtitle = entity.subtitle,
                coverArtUrl = artistAvatarMap[name.trim().lowercase()] ?: ar?.coverArtUrl ?: entity.coverArtUrl,
                coverArtKey = entity.coverArtKey,
                accentColor = Color(0xFF4A5D52),
                onOpen = { if (ar != null) onOpenArtist(ar) else onStartArtistMix(name) },
                onQuickPlay = { onStartArtistMix(name) }
            )
        }
        RecentSourceKind.PLAYLIST -> {
            val pl = playlistById[entity.targetId]
            val openFn = { if (pl != null) onOpenPlaylist(pl) }
            RecentSourceCardModel(
                key = entity.sourceKey,
                kind = kind,
                targetId = entity.targetId,
                title = pl?.name ?: entity.title,
                subtitle = entity.subtitle,
                coverArtUrl = pl?.coverArtUrl ?: entity.coverArtUrl,
                coverArtKey = entity.coverArtKey,
                accentColor = Color(0xFF5D6B9E),
                onOpen = openFn,
                onQuickPlay = openFn
            )
        }
        RecentSourceKind.REDISCOVERY -> {
            val tracks = when (entity.targetId) {
                "unheard" -> dashboardState.buckets.unheardNew
                "forgotten" -> dashboardState.buckets.forgottenFavorites
                "oldies" -> dashboardState.buckets.nostalgicOldies
                "frequent" -> dashboardState.buckets.frequentUnstarred
                else -> dashboardState.buckets.nostalgicOldies
            }
            val playFn = { if (tracks.isNotEmpty()) onPlayTracks(tracks.shuffled(), 0) }
            RecentSourceCardModel(
                key = entity.sourceKey,
                kind = kind,
                targetId = entity.targetId,
                title = entity.title,
                subtitle = "${tracks.size} 首",
                coverArtUrl = null,
                coverArtKey = null,
                accentColor = if (entity.targetId == "oldies") Color(0xFFD9C378) else Color(0xFF4A6B5D),
                onOpen = playFn,
                onQuickPlay = playFn
            )
        }
        RecentSourceKind.FAVORITES -> {
            val playFn = { if (libraryState.starredTracks.isNotEmpty()) onPlayTracks(libraryState.starredTracks.shuffled(), 0) }
            RecentSourceCardModel(
                key = entity.sourceKey,
                kind = kind,
                targetId = entity.targetId,
                title = entity.title,
                subtitle = "${libraryState.starredTracks.size} 首",
                coverArtUrl = null,
                coverArtKey = null,
                accentColor = Color(0xFFA82C2E),
                onOpen = playFn,
                onQuickPlay = playFn
            )
        }
    }
}
