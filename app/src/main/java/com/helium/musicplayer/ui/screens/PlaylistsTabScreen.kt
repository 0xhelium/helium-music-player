package com.helium.musicplayer.ui.screens

import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.FormatListBulleted
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.DashboardCustomize
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FilterList
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.helium.musicplayer.core.model.Playlist
import com.helium.musicplayer.data.CollectionRow
import com.helium.musicplayer.data.SmartRule
import com.helium.musicplayer.data.db.PlayHistoryEntity
import com.helium.musicplayer.ui.LocalPlayerInset
import com.helium.musicplayer.ui.components.CoverArt
import com.helium.musicplayer.ui.components.TopBarActionIconButton
import com.helium.musicplayer.ui.components.UnifiedPageTopBar
import com.helium.musicplayer.ui.theme.LocalHeliumCorners
import com.helium.musicplayer.ui.theme.bouncyClickable
import com.helium.musicplayer.ui.theme.musicSurface
import com.moriafly.salt.ui.ItemDivider
import com.moriafly.salt.ui.SaltTheme
import com.moriafly.salt.ui.Text
import com.moriafly.salt.ui.UnstableSaltUiApi
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

private data class WeeklyFootprintSnapshot(
    val totalMinutes: Long,
    val songCount: Int,
    val dailyMinutes: List<Long>,
    val dayLabels: List<String>,
    val topCoverUrl: String?,
    val topCoverKey: String?
)

private fun computeWeeklyFootprint(history: List<PlayHistoryEntity>): WeeklyFootprintSnapshot {
    val zone = ZoneId.systemDefault()
    val today = LocalDate.now(zone)
    val startDate = today.minusDays(6)
    val dailyMs = LongArray(7)
    var totalMs = 0L
    var count = 0
    val coverCounts = LinkedHashMap<Pair<String, String?>, Int>()
    val weekdayChars = listOf("一", "二", "三", "四", "五", "六", "日")
    val labels = (0..6).map { offset ->
        val dow = startDate.plusDays(offset.toLong()).dayOfWeek.value
        weekdayChars[(dow - 1).coerceIn(0, 6)]
    }

    for (entry in history) {
        val date = Instant.ofEpochMilli(entry.playedAtMs).atZone(zone).toLocalDate()
        if (!date.isBefore(startDate) && !date.isAfter(today)) {
            val idx = (date.toEpochDay() - startDate.toEpochDay()).toInt().coerceIn(0, 6)
            val listened = entry.listenedMs.coerceAtLeast(0L)
            dailyMs[idx] += listened
            totalMs += listened
            count++
            val url = entry.coverArtUrl?.takeIf { it.isNotBlank() }
            if (url != null) {
                val key = url to entry.coverArtKey?.let { "cover:${entry.sourceId}:$it" }
                coverCounts[key] = (coverCounts[key] ?: 0) + 1
            }
        }
    }
    val topCover = coverCounts.entries.maxByOrNull { it.value }?.key
        ?: history.firstOrNull { !it.coverArtUrl.isNullOrBlank() }?.let {
            it.coverArtUrl!! to it.coverArtKey?.let { key -> "cover:${it.sourceId}:$key" }
        }
    return WeeklyFootprintSnapshot(
        totalMinutes = totalMs / 60_000L,
        songCount = count,
        dailyMinutes = dailyMs.map { it / 60_000L },
        dayLabels = labels,
        topCoverUrl = topCover?.first,
        topCoverKey = topCover?.second
    )
}

@OptIn(UnstableSaltUiApi::class, ExperimentalMaterial3Api::class)
@Composable
fun PlaylistsTabScreen(
    rows: List<CollectionRow>,
    playlists: List<Playlist>,
    starredTrackCount: Int,
    starredAlbumCount: Int,
    starredArtistCount: Int,
    offlineDownloadCount: Int,
    playHistory: List<PlayHistoryEntity>,
    onOpenFavoriteTracks: () -> Unit,
    onOpenFavoriteAlbums: () -> Unit,
    onOpenFavoriteArtists: () -> Unit,
    onOpenOfflineCenter: () -> Unit,
    onOpenFootprint: () -> Unit,
    onTools: () -> Unit,
    onCreateSmartRule: () -> Unit,
    onCreateFromTemplate: () -> Unit,
    onBackup: () -> Unit,
    rules: List<SmartRule>,
    onRule: (SmartRule) -> Unit,
    onOpenSearch: () -> Unit = {},
    onOpenPlaylist: (Playlist) -> Unit,
    onCreatePlaylist: () -> Unit,
    onSaveRule: (SmartRule) -> Unit,
    pinned: Set<String>,
    pin: (Playlist) -> Unit,
    swap: (String, String) -> Unit,
    onOpenAiPlaylist: () -> Unit,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val prefs = remember(context) { context.getSharedPreferences("playlist_ui", 0) }
    var grid by remember { mutableStateOf(prefs.getBoolean("grid", false)) }
    val groups = remember(playlists) { playlists.groupBy { it.sourceId } }
    val hasMultipleSources = groups.size > 1
    var selectedSource by remember(groups.keys) { mutableStateOf<String?>(null) }
    var collapsedSources by remember {
        mutableStateOf(prefs.getStringSet("collapsed", emptySet()).orEmpty().toSet())
    }
    var smartRulesCollapsed by remember { mutableStateOf(false) }
    var showCreateSheet by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()
    val scrolled by remember {
        derivedStateOf { listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 12 }
    }
    val weeklyFootprint = remember(playHistory) { computeWeeklyFootprint(playHistory) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .musicSurface()
    ) {
        UnifiedPageTopBar(
            title = "我的",
            showDivider = scrolled
        ) {
            TopBarActionIconButton(
                icon = Icons.Rounded.Search,
                contentDescription = "搜索",
                onClick = onOpenSearch
            )
            TopBarActionIconButton(
                icon = Icons.Rounded.Add,
                contentDescription = "新建",
                onClick = { showCreateSheet = true }
            )
            Box {
                var menuOpen by remember { mutableStateOf(false) }
                TopBarActionIconButton(
                    icon = Icons.Rounded.MoreVert,
                    contentDescription = "更多",
                    onClick = { menuOpen = true }
                )
                DropdownMenu(
                    expanded = menuOpen,
                    onDismissRequest = { menuOpen = false },
                    containerColor = SaltTheme.colors.subBackground
                ) {
                    DropdownMenuItem(
                        text = { Text("歌单与听歌记录备份") },
                        onClick = { menuOpen = false; onBackup() }
                    )
                    DropdownMenuItem(
                        text = { Text("刷新歌单") },
                        onClick = { menuOpen = false; onRefresh() }
                    )
                }
            }
        }

        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(top = 6.dp, bottom = LocalPlayerInset.current)
        ) {
            // ② 收藏与下载（四列等宽图标入口，无外框、无多余标题）
            item(key = "my_quick_entries") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    QuickSpaceEntry(
                        icon = Icons.Rounded.Favorite,
                        label = "喜欢的歌曲",
                        count = starredTrackCount,
                        iconTint = Color(0xFFD45B63),
                        iconBg = Color(0xFFD45B63).copy(alpha = 0.13f),
                        onClick = onOpenFavoriteTracks,
                        modifier = Modifier.weight(1f)
                    )
                    QuickSpaceEntry(
                        icon = Icons.Rounded.Album,
                        label = "收藏专辑",
                        count = starredAlbumCount,
                        iconTint = Color(0xFF5D7BB0),
                        iconBg = Color(0xFF5D7BB0).copy(alpha = 0.13f),
                        onClick = onOpenFavoriteAlbums,
                        modifier = Modifier.weight(1f)
                    )
                    QuickSpaceEntry(
                        icon = Icons.Rounded.Person,
                        label = "收藏歌手",
                        count = starredArtistCount,
                        iconTint = Color(0xFF538F7B),
                        iconBg = Color(0xFF538F7B).copy(alpha = 0.13f),
                        onClick = onOpenFavoriteArtists,
                        modifier = Modifier.weight(1f)
                    )
                    QuickSpaceEntry(
                        icon = Icons.Rounded.Download,
                        label = "离线下载",
                        count = offlineDownloadCount,
                        iconTint = Color(0xFFB88446),
                        iconBg = Color(0xFFB88446).copy(alpha = 0.13f),
                        onClick = onOpenOfflineCenter,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // ③ 音乐足迹横向数据卡片
            item(key = "my_music_footprint") {
                MusicFootprintBannerCard(
                    snapshot = weeklyFootprint,
                    onClick = onOpenFootprint,
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp)
                )
            }

            // ④ 我的歌单标题栏
            item(key = "my_playlists_header") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 20.dp, end = 12.dp, top = 8.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "我的歌单",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "${playlists.size}",
                        fontSize = 13.sp,
                        color = SaltTheme.colors.subText.copy(alpha = 0.78f),
                        modifier = Modifier.weight(1f)
                    )
                    if (hasMultipleSources) {
                        Box {
                            var filterOpen by remember { mutableStateOf(false) }
                            IconButton(
                                onClick = { filterOpen = true },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.FilterList,
                                    contentDescription = "按来源筛选",
                                    tint = if (selectedSource != null) SaltTheme.colors.highlight else SaltTheme.colors.subText,
                                    modifier = Modifier.size(21.dp)
                                )
                            }
                            DropdownMenu(
                                expanded = filterOpen,
                                onDismissRequest = { filterOpen = false },
                                containerColor = SaltTheme.colors.subBackground
                            ) {
                                DropdownMenuItem(
                                    text = { Text(if (selectedSource == null) "✓  全部来源" else "全部来源") },
                                    onClick = { selectedSource = null; filterOpen = false }
                                )
                                groups.forEach { (id, items) ->
                                    val name = items.first().sourceName
                                    DropdownMenuItem(
                                        text = { Text(if (selectedSource == id) "✓  $name" else name) },
                                        onClick = { selectedSource = id; filterOpen = false }
                                    )
                                }
                            }
                        }
                    }
                    IconButton(
                        onClick = {
                            grid = !grid
                            prefs.edit().putBoolean("grid", grid).apply()
                        },
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            imageVector = if (grid) Icons.AutoMirrored.Rounded.FormatListBulleted else Icons.Rounded.GridView,
                            contentDescription = if (grid) "切换列表视图" else "切换网格视图",
                            tint = SaltTheme.colors.subText,
                            modifier = Modifier.size(21.dp)
                        )
                    }
                }
            }

            if (playlists.isEmpty()) {
                item(key = "my_playlists_empty") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(onClick = onCreatePlaylist)
                            .padding(horizontal = 20.dp, vertical = 18.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(56.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(SaltTheme.colors.highlight.copy(alpha = 0.12f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = null,
                                tint = SaltTheme.colors.highlight,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        Column {
                            Text(
                                text = "创建第一张歌单",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Medium,
                                color = SaltTheme.colors.text
                            )
                            Text(
                                text = "整理你喜欢的曲目或用 AI 快速生成",
                                fontSize = 13.sp,
                                color = SaltTheme.colors.subText
                            )
                        }
                    }
                }
            }

            groups.forEach { (id, group) ->
                if (selectedSource != null && id != selectedSource) return@forEach

                // 仅在多来源时展示来源分组与折叠箭头
                if (hasMultipleSources) {
                    val isCollapsed = id in collapsedSources
                    item(key = "source_header:$id") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    collapsedSources = if (isCollapsed) collapsedSources - id else collapsedSources + id
                                    prefs.edit().putStringSet("collapsed", collapsedSources).apply()
                                }
                                .padding(start = 20.dp, end = 16.dp, top = 10.dp, bottom = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${group.first().sourceName} · ${group.size}",
                                fontSize = 13.sp,
                                color = SaltTheme.colors.subText,
                                modifier = Modifier.weight(1f)
                            )
                            Icon(
                                imageVector = if (isCollapsed) Icons.Rounded.KeyboardArrowDown else Icons.Rounded.KeyboardArrowUp,
                                contentDescription = if (isCollapsed) "展开" else "收起",
                                tint = SaltTheme.colors.subText,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }

                if (!hasMultipleSources || id !in collapsedSources) {
                    if (grid) {
                        itemsIndexed(
                            group.chunked(2),
                            key = { _, row -> "grid:$id:${row.first().id}" }
                        ) { rowIndex, row ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 18.dp, vertical = 6.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                row.forEachIndexed { colIndex, playlist ->
                                    val absoluteIdx = rowIndex * 2 + colIndex
                                    PlaylistGridCard(
                                        playlist = playlist,
                                        rows = rows,
                                        isPinned = playlist.id in pinned,
                                        isLocal = id == "local",
                                        group = group,
                                        indexInGroup = absoluteIdx,
                                        onOpen = { onOpenPlaylist(playlist) },
                                        onPin = { pin(playlist) },
                                        onSwap = swap,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                if (row.size == 1) Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    } else {
                        itemsIndexed(
                            group,
                            key = { _, p -> "list:${p.id}" }
                        ) { index, playlist ->
                            PlaylistLightweightRow(
                                playlist = playlist,
                                rows = rows,
                                isPinned = playlist.id in pinned,
                                isLocal = id == "local",
                                group = group,
                                indexInGroup = index,
                                onOpen = { onOpenPlaylist(playlist) },
                                onPin = { pin(playlist) },
                                onSwap = swap
                            )
                            if (index < group.lastIndex) {
                                ItemDivider(startIndent = 90.dp)
                            }
                        }
                    }
                }
            }

            // ⑤ 智能歌单（仅在有内容时展示，位于普通歌单下方）
            if (rules.isNotEmpty()) {
                item(key = "smart_rules_header") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { smartRulesCollapsed = !smartRulesCollapsed }
                            .padding(start = 20.dp, end = 12.dp, top = 18.dp, bottom = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "智能歌单",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "${rules.size}",
                            fontSize = 13.sp,
                            color = SaltTheme.colors.subText.copy(alpha = 0.78f),
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = "管理",
                            fontSize = 13.sp,
                            color = SaltTheme.colors.highlight,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable(onClick = onTools)
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                        Icon(
                            imageVector = if (smartRulesCollapsed) Icons.Rounded.KeyboardArrowDown else Icons.Rounded.KeyboardArrowUp,
                            contentDescription = if (smartRulesCollapsed) "展开智能歌单" else "收起智能歌单",
                            tint = SaltTheme.colors.subText,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                if (!smartRulesCollapsed) {
                    itemsIndexed(rules, key = { idx, rule -> "smart_rule_${idx}_${rule.name}" }) { idx, rule ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onRule(rule) }
                                .padding(start = 20.dp, end = 12.dp, top = 10.dp, bottom = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(SaltTheme.colors.highlight.copy(alpha = 0.11f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AutoFixHigh,
                                    contentDescription = null,
                                    tint = SaltTheme.colors.highlight,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = rule.name,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = rule.order.label + if (rule.limit > 0) " · 最多 ${rule.limit} 首" else " · 动态更新",
                                    fontSize = 12.sp,
                                    color = SaltTheme.colors.subText
                                )
                            }
                            IconButton(
                                onClick = { onRule(rule) },
                                modifier = Modifier.size(40.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.PlayArrow,
                                    contentDescription = "播放智能歌单",
                                    tint = SaltTheme.colors.highlight,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                            Box {
                                var ruleMenu by remember(rule.name) { mutableStateOf(false) }
                                IconButton(
                                    onClick = { ruleMenu = true },
                                    modifier = Modifier.size(40.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.MoreVert,
                                        contentDescription = "更多",
                                        tint = SaltTheme.colors.subText,
                                        modifier = Modifier.size(19.dp)
                                    )
                                }
                                DropdownMenu(
                                    expanded = ruleMenu,
                                    onDismissRequest = { ruleMenu = false },
                                    containerColor = SaltTheme.colors.subBackground
                                ) {
                                    DropdownMenuItem(
                                        text = { Text("存为歌单") },
                                        onClick = { ruleMenu = false; onSaveRule(rule) }
                                    )
                                    DropdownMenuItem(
                                        text = { Text("编辑或删除规则") },
                                        onClick = { ruleMenu = false; onTools() }
                                    )
                                }
                            }
                        }
                        if (idx < rules.lastIndex) {
                            ItemDivider(startIndent = 76.dp)
                        }
                    }
                }
            }
        }
    }

    if (showCreateSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showCreateSheet = false },
            sheetState = sheetState,
            containerColor = SaltTheme.colors.subBackground,
            shape = LocalHeliumCorners.current.sheetShape
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 26.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = "新建",
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(bottom = 8.dp)
                )
                CreateSheetItem(
                    icon = Icons.AutoMirrored.Rounded.PlaylistAdd,
                    title = "新建歌单",
                    subtitle = "手动创建并整理你的歌单",
                    onClick = { showCreateSheet = false; onCreatePlaylist() }
                )
                CreateSheetItem(
                    icon = Icons.Rounded.AutoAwesome,
                    title = "AI 创建歌单",
                    subtitle = "描述心情或场景，从曲库里挑歌",
                    onClick = { showCreateSheet = false; onOpenAiPlaylist() }
                )
                CreateSheetItem(
                    icon = Icons.Rounded.AutoFixHigh,
                    title = "创建智能歌单",
                    subtitle = "按歌手、年代、收藏或播放次数自动更新",
                    onClick = { showCreateSheet = false; onCreateSmartRule() }
                )
                CreateSheetItem(
                    icon = Icons.Rounded.DashboardCustomize,
                    title = "从模板创建",
                    subtitle = "一键套用千禧年代、离线收藏等预设规则",
                    onClick = { showCreateSheet = false; onCreateFromTemplate() }
                )
            }
        }
    }
}

@Composable
private fun QuickSpaceEntry(
    icon: ImageVector,
    label: String,
    count: Int,
    iconTint: Color,
    iconBg: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .bouncyClickable(pressedScale = 0.95f, onClick = onClick)
            .padding(vertical = 8.dp, horizontal = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .size(50.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(iconBg),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = iconTint,
                modifier = Modifier.size(23.dp)
            )
        }
        Text(
            text = label,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = count.toString(),
            fontSize = 12.sp,
            color = SaltTheme.colors.subText
        )
    }
}

@Composable
private fun MusicFootprintBannerCard(
    snapshot: WeeklyFootprintSnapshot,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = SaltTheme.configs.isDarkTheme
    val highlight = SaltTheme.colors.highlight
    val shape = RoundedCornerShape(18.dp)
    val hasCover = !snapshot.topCoverUrl.isNullOrBlank()
    val primaryTextColor = if (hasCover) Color.White else SaltTheme.colors.text
    val subTextColor = if (hasCover) Color.White.copy(alpha = 0.80f) else SaltTheme.colors.subText
    val barActiveColor = if (hasCover) Color.White.copy(alpha = 0.92f) else highlight
    val barMutedColor = if (hasCover) Color.White.copy(alpha = 0.40f) else SaltTheme.colors.subText.copy(alpha = 0.30f)
    val borderColor = if (hasCover) Color.White.copy(alpha = 0.12f) else SaltTheme.colors.stroke.copy(alpha = 0.65f)

    val durationText = remember(snapshot.totalMinutes) {
        val hours = snapshot.totalMinutes / 60L
        val mins = snapshot.totalMinutes % 60L
        when {
            hours > 0L && mins > 0L -> "$hours 小时 $mins 分钟"
            hours > 0L -> "$hours 小时"
            mins > 0L -> "$mins 分钟"
            else -> "0 分钟"
        }
    }
    val subtitleText = if (snapshot.songCount > 0) {
        "本周听了 ${snapshot.songCount} 首歌"
    } else {
        "本周暂无播放记录"
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(114.dp)
            .bouncyClickable(pressedScale = 0.98f, onClick = onClick)
            .clip(shape)
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        highlight.copy(alpha = if (isDark) 0.26f else 0.16f),
                        SaltTheme.colors.subBackground
                    )
                )
            )
            .border(0.5.dp, borderColor, shape)
    ) {
        if (hasCover) {
            CoverArt(
                url = snapshot.topCoverUrl,
                cacheKey = snapshot.topCoverKey,
                contentDescription = null,
                cornerRadius = 0.dp,
                modifier = Modifier
                    .fillMaxSize()
                    .blur(26.dp)
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                Color.Black.copy(alpha = 0.68f),
                                Color.Black.copy(alpha = 0.56f),
                                Color.Black.copy(alpha = 0.66f)
                            )
                        )
                    )
            )
        }

        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 18.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = "音乐足迹",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = subTextColor
                    )
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = null,
                        tint = subTextColor,
                        modifier = Modifier.size(16.dp)
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = durationText,
                    fontSize = 21.sp,
                    fontWeight = FontWeight.Bold,
                    color = primaryTextColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitleText,
                    fontSize = 12.sp,
                    color = subTextColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            // 简约七日听歌时长柱状图 + 星期缩写
            Column(
                modifier = Modifier.width(106.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(40.dp)
                ) {
                    val values = snapshot.dailyMinutes
                    val maxVal = (values.maxOrNull() ?: 0L).coerceAtLeast(1L)
                    val barCount = 7
                    val slotWidth = size.width / barCount
                    val barWidth = (slotWidth * 0.44f).coerceIn(4.dp.toPx(), 7.dp.toPx())
                    val minHeight = 4.5.dp.toPx()
                    for (i in 0 until barCount) {
                        val v = values.getOrElse(i) { 0L }
                        val ratio = if (v > 0L) (v.toFloat() / maxVal.toFloat()).coerceIn(0.20f, 1f) else 0f
                        val h = if (v > 0L) (size.height * ratio).coerceAtLeast(minHeight) else minHeight
                        val left = i * slotWidth + (slotWidth - barWidth) / 2f
                        drawRoundRect(
                            color = if (v > 0L) barActiveColor else barMutedColor,
                            topLeft = Offset(left, size.height - h),
                            size = Size(barWidth, h),
                            cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
                        )
                    }
                }
                Row(modifier = Modifier.fillMaxWidth()) {
                    snapshot.dayLabels.forEachIndexed { idx, label ->
                        Text(
                            text = label,
                            fontSize = 9.sp,
                            color = if (idx == 6) primaryTextColor.copy(alpha = 0.85f) else subTextColor.copy(alpha = 0.68f),
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PlaylistLightweightRow(
    playlist: Playlist,
    rows: List<CollectionRow>,
    isPinned: Boolean,
    isLocal: Boolean,
    group: List<Playlist>,
    indexInGroup: Int,
    onOpen: () -> Unit,
    onPin: () -> Unit,
    onSwap: (String, String) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpen)
            .padding(start = 20.dp, end = 12.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        PlaylistArt(
            p = playlist,
            rows = rows,
            cornerRadius = 12.dp,
            modifier = Modifier.size(56.dp)
        )
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = playlist.name,
                fontSize = 16.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = buildString {
                    if (isPinned) append("置顶 · ")
                    append("${playlist.songCount} 首")
                    if (playlist.comment == "混合来源") append(" · 混合")
                },
                fontSize = 13.sp,
                color = SaltTheme.colors.subText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Box {
            var menu by remember(playlist.id) { mutableStateOf(false) }
            IconButton(
                onClick = { menu = true },
                modifier = Modifier.size(48.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.MoreVert,
                    contentDescription = "歌单操作",
                    tint = SaltTheme.colors.subText,
                    modifier = Modifier.size(20.dp)
                )
            }
            DropdownMenu(
                expanded = menu,
                onDismissRequest = { menu = false },
                containerColor = SaltTheme.colors.subBackground
            ) {
                DropdownMenuItem(
                    text = { Text("打开歌单") },
                    onClick = { menu = false; onOpen() }
                )
                if (isLocal) {
                    DropdownMenuItem(
                        text = { Text(if (isPinned) "取消置顶" else "置顶") },
                        onClick = { menu = false; onPin() }
                    )
                    for (offset in listOf(-1, 1)) {
                        val other = group.getOrNull(indexInGroup + offset)
                        if (other != null) {
                            DropdownMenuItem(
                                text = { Text(if (offset < 0) "上移" else "下移") },
                                onClick = { menu = false; onSwap(playlist.id, other.id) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PlaylistGridCard(
    playlist: Playlist,
    rows: List<CollectionRow>,
    isPinned: Boolean,
    isLocal: Boolean,
    group: List<Playlist>,
    indexInGroup: Int,
    onOpen: () -> Unit,
    onPin: () -> Unit,
    onSwap: (String, String) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onOpen)
    ) {
        PlaylistArt(
            p = playlist,
            rows = rows,
            cornerRadius = 14.dp,
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = playlist.name,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = (if (isPinned) "置顶 · " else "") + "${playlist.songCount} 首",
                    fontSize = 12.sp,
                    color = SaltTheme.colors.subText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (isLocal) {
                Box {
                    var menu by remember(playlist.id) { mutableStateOf(false) }
                    IconButton(onClick = { menu = true }, modifier = Modifier.size(32.dp)) {
                        Icon(
                            imageVector = Icons.Rounded.MoreVert,
                            contentDescription = "歌单操作",
                            tint = SaltTheme.colors.subText,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    DropdownMenu(
                        expanded = menu,
                        onDismissRequest = { menu = false },
                        containerColor = SaltTheme.colors.subBackground
                    ) {
                        DropdownMenuItem(
                            text = { Text(if (isPinned) "取消置顶" else "置顶") },
                            onClick = { menu = false; onPin() }
                        )
                        for (offset in listOf(-1, 1)) {
                            val other = group.getOrNull(indexInGroup + offset)
                            if (other != null) {
                                DropdownMenuItem(
                                    text = { Text(if (offset < 0) "上移" else "下移") },
                                    onClick = { menu = false; onSwap(playlist.id, other.id) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CreateSheetItem(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(SaltTheme.colors.highlight.copy(alpha = 0.12f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = SaltTheme.colors.highlight,
                modifier = Modifier.size(20.dp)
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, fontSize = 15.sp, fontWeight = FontWeight.Medium)
            Text(text = subtitle, fontSize = 12.sp, color = SaltTheme.colors.subText)
        }
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = null,
            tint = SaltTheme.colors.subText,
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
private fun PlaylistArt(
    p: Playlist,
    rows: List<CollectionRow>,
    cornerRadius: androidx.compose.ui.unit.Dp = 12.dp,
    modifier: Modifier
) {
    val row = rows.firstOrNull { it.id == p.id }
    val images by androidx.compose.runtime.produceState<List<String>>(emptyList(), row) {
        value = if (row == null || row.artwork != null) emptyList() else
            kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) {
                row.tracks().asSequence().filter { !it.coverArtUrl.isNullOrBlank() }
                    .distinctBy { it.sourceId to (it.coverArtKey ?: it.albumId ?: it.coverArtUrl) }
                    .take(4).mapNotNull { it.coverArtUrl }.toList()
            }
    }
    Box(modifier.clip(RoundedCornerShape(cornerRadius))) {
        if (images.size < 2) {
            CoverArt(
                url = images.firstOrNull() ?: p.coverArtUrl,
                contentDescription = p.name,
                cornerRadius = cornerRadius,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Row(Modifier.fillMaxSize()) {
                images.chunked(if (images.size == 2) 1 else 2).forEach { group ->
                    Column(Modifier.weight(1f).fillMaxHeight()) {
                        group.forEach {
                            CoverArt(it, p.name, Modifier.fillMaxWidth().weight(1f), cornerRadius = 0.dp)
                        }
                    }
                }
            }
        }
    }
}
