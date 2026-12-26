package com.helium.musicplayer.ui.screens

import com.helium.musicplayer.ui.theme.musicSurface

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.ui.draw.clip
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.helium.musicplayer.core.model.Playlist
import com.helium.musicplayer.data.MixKind
import com.helium.musicplayer.ui.components.CoverArt
import com.helium.musicplayer.ui.components.FilterPill
import com.helium.musicplayer.ui.components.SourceChipBadge
import com.helium.musicplayer.ui.theme.LocalHeliumCorners
import com.moriafly.salt.ui.ItemDivider
import com.moriafly.salt.ui.ItemEdit
import com.moriafly.salt.ui.ItemOuterTitle
import com.moriafly.salt.ui.SaltTheme
import com.moriafly.salt.ui.Text
import com.moriafly.salt.ui.UnstableSaltUiApi

@OptIn(UnstableSaltUiApi::class)
@Composable
fun PlaylistsTabScreen(
    rows: List<com.helium.musicplayer.data.CollectionRow>,
    songs: List<com.helium.musicplayer.core.model.Track>,
    playlists: List<Playlist>,
    writableSources: List<Pair<String, String>>,
    onTools: () -> Unit,
    onBackup: () -> Unit,
    rules: List<com.helium.musicplayer.data.SmartRule>,
    onRule: (com.helium.musicplayer.data.SmartRule) -> Unit,
    activeMixKind: MixKind? = null,
    isPlaying: Boolean = false,
    hasActiveTrack: Boolean = false,
    onOpenSearch: () -> Unit = {},
    onOpenPlaylist: (Playlist) -> Unit,
    onCreatePlaylist: () -> Unit,
    onSaveRule: (com.helium.musicplayer.data.SmartRule) -> Unit,
    pinned: Set<String>,
    pin: (Playlist) -> Unit,
    swap: (String, String) -> Unit,
    onPlayMix: (MixKind) -> Unit,
    onOpenAiPlaylist: () -> Unit,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier
) {
    val prefs = androidx.compose.ui.platform.LocalContext.current.getSharedPreferences("playlist_ui", 0)
    var grid by remember { mutableStateOf(prefs.getBoolean("grid", false)) }
    val groups = playlists.groupBy { it.sourceId }
    var source by remember(groups.keys) { mutableStateOf<String?>(null) }
    var collapsed by remember { mutableStateOf(prefs.getStringSet("collapsed", emptySet()).orEmpty().toSet()) }
    val corners = LocalHeliumCorners.current
    val cardShape = corners.cardShape

    Column(
        modifier = modifier
            .fillMaxSize()
            .musicSurface()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 8.dp, top = 10.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("歌单", modifier = Modifier.weight(1f), fontSize = 24.sp, fontWeight = FontWeight.Bold)
            IconButton(onClick = onOpenSearch) {
                Icon(
                    imageVector = Icons.Rounded.Search,
                    contentDescription = "搜索",
                    tint = SaltTheme.colors.text
                )
            }
            if (writableSources.isNotEmpty()) {
                IconButton(
                    onClick = onCreatePlaylist
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = "新建歌单",
                        tint = SaltTheme.colors.text
                    )
                }
            }
            Box {
                var menu by remember { mutableStateOf(false) }
                IconButton({ menu = true }) { Icon(Icons.Rounded.MoreVert, "更多", tint = SaltTheme.colors.text) }
                DropdownMenu(menu, { menu = false }, containerColor = SaltTheme.colors.subBackground) {
                    DropdownMenuItem({ Text("歌单与听歌记录备份") }, { menu = false; onBackup() })
                    DropdownMenuItem({ Text("刷新歌单") }, { menu = false; onRefresh() })
                }
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = com.helium.musicplayer.ui.LocalPlayerInset.current)
        ) {
            item {
                Column(Modifier.padding(horizontal = 16.dp).fillMaxWidth().clip(cardShape)
                    .background(SaltTheme.colors.highlight.copy(alpha = 0.10f)).clickable(onClick = onOpenAiPlaylist)
                    .padding(16.dp)) {
                    Text("✦  AI 创建歌单   ›", color = SaltTheme.colors.highlight, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                    Text("描述心情或场景，从曲库里挑歌", color = SaltTheme.colors.text.copy(alpha = 0.72f))
                }
            }
            item {
                Row(Modifier.fillMaxWidth().clickable(onClick = onTools).padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    Text("智能歌单 · ${rules.size}", modifier = Modifier.weight(1f), fontWeight = FontWeight.Bold)
                    Text(if (rules.isEmpty()) "从模板创建  ›" else "管理  ›", color = SaltTheme.colors.highlight)
                }
                rules.forEach { rule ->
                    Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 3.dp)
                        .clip(cardShape).background(SaltTheme.colors.subBackground)
                        .clickable { onRule(rule) }.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(rule.name, fontWeight = FontWeight.SemiBold)
                            Text(rule.order.label + if (rule.limit > 0) " · 最多 ${rule.limit} 首" else " · 动态更新", color = SaltTheme.colors.subText)
                        }
                        Text("存为歌单", Modifier.clickable { onSaveRule(rule) }.padding(10.dp), fontSize = 13.sp,
                            color = SaltTheme.colors.highlight)
                        Icon(Icons.Rounded.PlayArrow, "播放", tint = SaltTheme.colors.highlight)
                    }
                }
                Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("我的歌单 · ${playlists.size}", Modifier.weight(1f), fontWeight = FontWeight.Bold)
                    Box {
                        var opened by remember { mutableStateOf(false) }
                        Text((groups[source]?.firstOrNull()?.sourceName ?: "全部") + " ▾", Modifier.clickable { opened = true }.padding(10.dp), fontSize = 13.sp)
                        DropdownMenu(opened, { opened = false }, containerColor = SaltTheme.colors.subBackground) {
                            DropdownMenuItem({ Text("全部来源") }, { source = null; opened = false })
                            groups.forEach { (id, items) ->
                                DropdownMenuItem({ Text(items.first().sourceName) }, { source = id; opened = false })
                            }
                        }
                    }
                    TextButton({ grid = !grid; prefs.edit().putBoolean("grid", grid).apply() }) {
                        Text(if (grid) "列表" else "网格", color = SaltTheme.colors.highlight)
                    }
                }
            }
            if (playlists.isEmpty()) item {
                Text("＋  创建第一张歌单", Modifier.fillMaxWidth().clickable { onCreatePlaylist() }.padding(24.dp),
                    color = SaltTheme.colors.highlight)
            }
            groups.forEach { (id, group) ->
                if (source != null && id != source) return@forEach
                item(key = "section:$id") {
                    Row(Modifier.fillMaxWidth().clickable {
                        collapsed = if (id in collapsed) collapsed - id else collapsed + id
                        prefs.edit().putStringSet("collapsed", collapsed).apply()
                    }.padding(horizontal = 16.dp, vertical = 12.dp)) {
                        Text("${group.first().sourceName} · ${group.size}", Modifier.weight(1f), color = SaltTheme.colors.subText)
                        Text(if (id in collapsed) "展开" else "收起", fontSize = 12.sp, color = SaltTheme.colors.subText)
                    }
                }
                if (id !in collapsed) {
                    val columns = if (grid) 2 else 1
                    itemsIndexed(group.chunked(columns), key = { _, row -> "group:${row.first().id}" }) { index, row ->
                        Row(Modifier.padding(horizontal = 16.dp, vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            row.forEachIndexed { column, p ->
                                val i = index * columns + column
                                Column(Modifier.weight(1f).clip(cardShape).background(SaltTheme.colors.subBackground)
                                    .clickable { onOpenPlaylist(p) }.padding(10.dp)) {
                                    if (grid) PlaylistArt(p, rows, Modifier.fillMaxWidth().aspectRatio(1f))
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        if (!grid) {
                                            PlaylistArt(p, rows, Modifier.size(48.dp))
                                            Spacer(Modifier.width(12.dp))
                                        }
                                        Column(Modifier.weight(1f).padding(vertical = 6.dp)) {
                                            Text(p.name, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            Text((if (p.id in pinned) "置顶 · " else "") + "${p.songCount} 首" +
                                                if (p.comment == "混合来源") " · 混合" else "", fontSize = 12.sp, color = SaltTheme.colors.subText)
                                        }
                                        if (id == "local") Box {
                                            var menu by remember(p.id) { mutableStateOf(false) }
                                            IconButton({ menu = true }) { Icon(Icons.Rounded.MoreVert, "管理歌单", tint = SaltTheme.colors.subText) }
                                            DropdownMenu(menu, { menu = false }, containerColor = SaltTheme.colors.subBackground) {
                                                DropdownMenuItem({ Text(if (p.id in pinned) "取消置顶" else "置顶") }, { menu = false; pin(p) })
                                                for (offset in listOf(-1, 1)) {
                                                    val other = group.getOrNull(i + offset)
                                                    if (other != null && (p.id in pinned) == (other.id in pinned))
                                                        DropdownMenuItem({ Text(if (offset < 0) "上移" else "下移") }, { menu = false; swap(p.id, other.id) })
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                            if (grid && row.size == 1) Spacer(Modifier.weight(1f))
                        }
                    }
                }
            }
            item {
                ItemOuterTitle(text = "为你混音")
                MixGrid(activeMixKind.takeIf { hasActiveTrack }, isPlaying, onPlayMix, songs)
            }
        }
    }
}

@Composable
private fun PlaylistArt(p: Playlist, rows: List<com.helium.musicplayer.data.CollectionRow>, modifier: Modifier) {
    val row = rows.firstOrNull { it.id == p.id }
    val images by androidx.compose.runtime.produceState<List<String>>(emptyList(), row) {
        value = if (row == null || row.artwork != null) emptyList() else
            kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) {
                row.tracks().asSequence().filter { !it.coverArtUrl.isNullOrBlank() }
                    .distinctBy { it.sourceId to (it.coverArtKey ?: it.albumId ?: it.coverArtUrl) }
                    .take(4).mapNotNull { it.coverArtUrl }.toList()
            }
    }
    Box(modifier.clip(LocalHeliumCorners.current.smallShape)) {
        if (images.size < 2) CoverArt(images.firstOrNull() ?: p.coverArtUrl, p.name, Modifier.fillMaxSize())
        else Row(Modifier.fillMaxSize()) {
            images.chunked(if (images.size == 2) 1 else 2).forEach { group ->
                Column(Modifier.weight(1f).fillMaxHeight()) {
                    group.forEach { CoverArt(it, p.name, Modifier.fillMaxWidth().weight(1f), cornerRadius = 0.dp) }
                }
            }
        }
    }
}
