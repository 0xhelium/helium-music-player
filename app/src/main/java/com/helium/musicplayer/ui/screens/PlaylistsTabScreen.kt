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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shuffle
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.helium.musicplayer.core.model.Playlist
import com.helium.musicplayer.data.MixKind
import com.helium.musicplayer.ui.components.AnimatedPlayingIndicator
import com.helium.musicplayer.ui.components.CoverArt
import com.helium.musicplayer.ui.components.FilterPill
import com.helium.musicplayer.ui.components.SourceChipBadge
import com.helium.musicplayer.ui.theme.LocalHeliumCorners
import com.helium.musicplayer.ui.theme.bouncyClickable
import com.moriafly.salt.ui.ItemDivider
import com.moriafly.salt.ui.ItemEdit
import com.moriafly.salt.ui.ItemOuterTitle
import com.moriafly.salt.ui.SaltTheme
import com.moriafly.salt.ui.Text
import com.moriafly.salt.ui.UnstableSaltUiApi

@OptIn(UnstableSaltUiApi::class)
@Composable
fun PlaylistsTabScreen(
    playlists: List<Playlist>,
    writableSources: List<Pair<String, String>>,
    hasDeepSeekConfigured: Boolean,
    activeMixKind: MixKind? = null,
    isPlaying: Boolean = false,
    hasActiveTrack: Boolean = false,
    onOpenSearch: () -> Unit = {},
    onOpenPlaylist: (Playlist) -> Unit,
    onCreatePlaylist: (String, String) -> Unit,
    onPlayMix: (MixKind) -> Unit,
    onOpenAiPlaylist: () -> Unit,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showCreateDialog by remember { mutableStateOf(false) }
    var newName by remember { mutableStateOf("") }
    var selectedSourceId by remember(writableSources) { mutableStateOf(writableSources.firstOrNull()?.first.orEmpty()) }

    val corners = LocalHeliumCorners.current
    val cardShape = corners.cardShape

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(SaltTheme.colors.background)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 8.dp, top = 10.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("歌单", fontSize = 22.sp, fontWeight = FontWeight.Bold)
                Text(
                    text = "${playlists.size} 个在线歌单 · 4 个智能混音 · DeepSeek AI",
                    color = SaltTheme.colors.subText,
                    style = SaltTheme.textStyles.sub
                )
            }
            IconButton(onClick = onOpenSearch) {
                Icon(
                    imageVector = Icons.Rounded.Search,
                    contentDescription = "搜索",
                    tint = SaltTheme.colors.text
                )
            }
            if (writableSources.isNotEmpty()) {
                IconButton(
                    onClick = {
                        newName = ""
                        selectedSourceId = writableSources.first().first
                        showCreateDialog = true
                    }
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = "新建歌单",
                        tint = SaltTheme.colors.text
                    )
                }
            }
            IconButton(onClick = onRefresh) {
                Icon(
                    imageVector = Icons.Rounded.Refresh,
                    contentDescription = "刷新",
                    tint = SaltTheme.colors.text
                )
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 96.dp)
        ) {
            item { ItemOuterTitle(text = "智能混音与 AI 策展") }
            item {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 14.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    item {
                        Column(
                            modifier = Modifier
                                .width(152.dp)
                                .bouncyClickable(onClick = onOpenAiPlaylist)
                                .clip(cardShape)
                                .background(SaltTheme.colors.subBackground)
                                .border(Dp.Hairline, SaltTheme.colors.stroke, cardShape)
                                .padding(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFF7C3AED)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AutoAwesome,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(17.dp)
                                )
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "AI 智能歌单",
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 14.sp,
                                color = SaltTheme.colors.text
                            )
                            Text(
                                text = if (hasDeepSeekConfigured) "DeepSeek 按常听/场景生成" else "点击配置 DeepSeek API",
                                color = SaltTheme.colors.subText,
                                fontSize = 11.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    val mixItems = listOf(
                        Triple(MixKind.FREQUENT_HITS, Icons.Rounded.LocalFireDepartment, Color(0xFF8A731F)),
                        Triple(MixKind.FAVORITE_MIX, Icons.Rounded.Favorite, Color(0xFFB82B36)),
                        Triple(MixKind.RECENT_MIX, Icons.Rounded.AutoAwesome, Color(0xFF3E6B52)),
                        Triple(MixKind.RANDOM_ROAM, Icons.Rounded.Shuffle, Color(0xFF5D6B9E))
                    )
                    items(mixItems) { (kind, icon, color) ->
                        val isActiveMix = activeMixKind == kind && hasActiveTrack
                        Column(
                            modifier = Modifier
                                .width(138.dp)
                                .bouncyClickable { onPlayMix(kind) }
                                .clip(cardShape)
                                .background(
                                    if (isActiveMix) SaltTheme.colors.highlight.copy(alpha = 0.10f)
                                    else SaltTheme.colors.subBackground
                                )
                                .border(
                                    width = if (isActiveMix) 1.2.dp else Dp.Hairline,
                                    color = if (isActiveMix) SaltTheme.colors.highlight else SaltTheme.colors.stroke,
                                    shape = cardShape
                                )
                                .padding(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(30.dp)
                                        .clip(CircleShape)
                                        .background(color),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = icon,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(17.dp)
                                    )
                                }
                                if (isActiveMix) {
                                    AnimatedPlayingIndicator(
                                        isPlaying = isPlaying,
                                        tint = SaltTheme.colors.highlight,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = kind.title,
                                fontWeight = if (isActiveMix) FontWeight.Bold else FontWeight.SemiBold,
                                fontSize = 14.sp,
                                color = if (isActiveMix) SaltTheme.colors.highlight else SaltTheme.colors.text
                            )
                            Text(
                                kind.subtitle,
                                color = SaltTheme.colors.subText,
                                fontSize = 11.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            item { ItemOuterTitle(text = "在线歌单 (${playlists.size})") }

            if (playlists.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.QueueMusic,
                                contentDescription = null,
                                tint = SaltTheme.colors.subText,
                                modifier = Modifier.size(36.dp)
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "暂无在线歌单，点击右上角 + 可直接在 Navidrome 新建",
                                color = SaltTheme.colors.subText,
                                style = SaltTheme.textStyles.sub
                            )
                        }
                    }
                }
            } else {
                itemsIndexed(playlists, key = { _, p -> p.id }) { index, playlist ->
                    Column(
                        modifier = Modifier
                            .padding(horizontal = 14.dp)
                            .background(SaltTheme.colors.subBackground)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onOpenPlaylist(playlist) }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CoverArt(
                                url = playlist.coverArtUrl,
                                cacheKey = playlist.coverArtKey?.let { "cover:${playlist.sourceId}:$it" },
                                contentDescription = playlist.name,
                                cornerRadius = 6.dp,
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
                            ItemDivider(startIndent = 72.dp)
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
            shape = cardShape,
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
