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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DownloadDone
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
import com.helium.musicplayer.core.model.SourceType
import com.helium.musicplayer.core.model.Track
import com.helium.musicplayer.data.OfflineDownloadStatus
import com.helium.musicplayer.data.OfflineDownloadTask
import com.helium.musicplayer.data.db.OfflineTrackEntity
import com.helium.musicplayer.ui.components.FilterPill
import com.helium.musicplayer.ui.components.UnifiedStateKind
import com.helium.musicplayer.ui.components.UnifiedStateView
import com.helium.musicplayer.ui.components.formatFileSize
import com.moriafly.salt.ui.Button
import com.moriafly.salt.ui.ButtonType
import com.moriafly.salt.ui.ItemDivider
import com.moriafly.salt.ui.ItemSwitcher
import com.moriafly.salt.ui.RoundedColumn
import com.moriafly.salt.ui.SaltTheme
import com.moriafly.salt.ui.Text
import com.moriafly.salt.ui.TitleBar
import com.moriafly.salt.ui.UnstableSaltUiApi

private enum class OfflineCenterTab(val label: String) {
    DOWNLOADED("已下载"),
    QUEUE("下载队列"),
    ALBUMS("按专辑")
}

@OptIn(UnstableSaltUiApi::class)
@Composable
fun OfflineCenterScreen(
    offlineTracks: List<OfflineTrackEntity>,
    downloadTasks: Map<String, OfflineDownloadTask>,
    libraryTracks: List<Track>,
    currentTrackId: String?,
    wifiOnlyEnabled: Boolean,
    onBack: () -> Unit,
    onToggleWifiOnly: (Boolean) -> Unit,
    onPlayTracks: (List<Track>, Int) -> Unit,
    onDeleteOffline: (String) -> Unit,
    onClearAllOffline: () -> Unit,
    onPauseTask: (String) -> Unit,
    onResumeOrRetryTask: (String) -> Unit,
    onRetryAllFailed: () -> Unit,
    onCancelTask: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedTab by remember { mutableStateOf(OfflineCenterTab.DOWNLOADED) }
    var showClearConfirm by remember { mutableStateOf(false) }

    val libraryById = remember(libraryTracks) { libraryTracks.associateBy { it.id } }
    val playableOfflineTracks = remember(offlineTracks, libraryById) {
        offlineTracks.map { entity ->
            libraryById[entity.trackId]?.copy(offlineFilePath = entity.localPath)
                ?: Track(
                    id = entity.trackId,
                    sourceId = entity.sourceId,
                    sourceType = SourceType.NAVIDROME,
                    sourceName = "离线文件",
                    remoteId = entity.trackId.substringAfter(':', entity.trackId),
                    title = entity.title,
                    artist = entity.artist,
                    album = entity.album,
                    suffix = entity.localPath.substringAfterLast('.', "").takeIf { it.length in 2..5 },
                    streamUrl = "file://${entity.localPath}",
                    offlineFilePath = entity.localPath
                )
        }
    }
    val totalBytes = remember(offlineTracks) { offlineTracks.sumOf { it.fileSizeBytes } }
    val taskList = remember(downloadTasks) {
        downloadTasks.values.sortedByDescending { it.updatedAtMs }
    }
    val retryableCount = remember(taskList) {
        taskList.count {
            it.status == OfflineDownloadStatus.FAILED || it.status == OfflineDownloadStatus.PAUSED
        }
    }
    val albumGroups = remember(playableOfflineTracks) {
        playableOfflineTracks
            .groupBy { it.album.ifBlank { "未知专辑" } }
            .entries
            .sortedByDescending { it.value.size }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(SaltTheme.colors.background)
    ) {
        TitleBar(
            onBack = onBack,
            text = "离线下载中心",
            showBackBtn = true
        )

        RoundedColumn {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${offlineTracks.size} 首已离线 · ${formatFileSize(totalBytes)}",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (taskList.isNotEmpty()) {
                            "进行中 / 队列任务 ${taskList.size} 项"
                        } else {
                            "支持断点续传，无网环境可直接播放"
                        },
                        color = SaltTheme.colors.subText,
                        style = SaltTheme.textStyles.sub
                    )
                }
                if (playableOfflineTracks.isNotEmpty()) {
                    Button(
                        onClick = { onPlayTracks(playableOfflineTracks, 0) },
                        text = "播放全部",
                        type = ButtonType.Highlight
                    )
                }
            }
            ItemDivider()
            ItemSwitcher(
                state = wifiOnlyEnabled,
                onChange = onToggleWifiOnly,
                text = "仅在 Wi-Fi 下离线下载",
                sub = "开启后使用移动网络时自动暂停下载任务"
            )
            if (retryableCount > 0 || offlineTracks.isNotEmpty()) {
                ItemDivider()
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (retryableCount > 0) {
                        Button(
                            onClick = onRetryAllFailed,
                            text = "全部继续/重试 ($retryableCount)",
                            type = ButtonType.Highlight,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    if (offlineTracks.isNotEmpty()) {
                        Button(
                            onClick = { showClearConfirm = true },
                            text = "清空全部离线",
                            type = ButtonType.Sub,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OfflineCenterTab.entries.forEach { tab ->
                val countSuffix = when (tab) {
                    OfflineCenterTab.DOWNLOADED -> " (${offlineTracks.size})"
                    OfflineCenterTab.QUEUE -> if (taskList.isNotEmpty()) " (${taskList.size})" else ""
                    OfflineCenterTab.ALBUMS -> " (${albumGroups.size})"
                }
                FilterPill(
                    label = tab.label + countSuffix,
                    selected = selectedTab == tab,
                    onClick = { selectedTab = tab },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        when (selectedTab) {
            OfflineCenterTab.DOWNLOADED -> {
                if (playableOfflineTracks.isEmpty()) {
                    UnifiedStateView(
                        kind = UnifiedStateKind.OFFLINE,
                        title = "还没有离线下载的歌曲",
                        subtitle = "在曲库、专辑或歌单中点击下载，即可离线保存并在无网时直接播放"
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(bottom = 96.dp)
                    ) {
                        itemsIndexed(playableOfflineTracks, key = { _, t -> t.id }) { idx, track ->
                            val entity = offlineTracks.getOrNull(idx)
                            val isCur = track.id == currentTrackId
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onPlayTracks(playableOfflineTracks, idx) }
                                    .padding(horizontal = 16.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.DownloadDone,
                                    contentDescription = null,
                                    tint = if (isCur) SaltTheme.colors.highlight else SaltTheme.colors.subText,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = track.title,
                                        color = if (isCur) SaltTheme.colors.highlight else SaltTheme.colors.text,
                                        fontWeight = if (isCur) FontWeight.Bold else FontWeight.Medium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = buildString {
                                            append(track.artist)
                                            if (track.album.isNotBlank()) append(" · ${track.album}")
                                            entity?.let { append(" · ${formatFileSize(it.fileSizeBytes)}") }
                                        },
                                        color = SaltTheme.colors.subText,
                                        style = SaltTheme.textStyles.sub,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                IconButton(
                                    onClick = { onDeleteOffline(track.id) },
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.DeleteOutline,
                                        contentDescription = "删除离线文件",
                                        tint = SaltTheme.colors.subText,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                            ItemDivider(startIndent = 48.dp)
                        }
                    }
                }
            }

            OfflineCenterTab.QUEUE -> {
                if (taskList.isEmpty()) {
                    UnifiedStateView(
                        kind = UnifiedStateKind.EMPTY,
                        title = "当前没有进行中的下载任务",
                        subtitle = "下载中、已暂停或失败的离线任务会集中展示在这里，支持断点续传与一键重试"
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(taskList, key = { it.track.id }) { task ->
                            val isFailed = task.status == OfflineDownloadStatus.FAILED
                            val isDownloading = task.status == OfflineDownloadStatus.DOWNLOADING
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(SaltTheme.colors.subBackground)
                                    .border(Dp.Hairline, SaltTheme.colors.stroke, RoundedCornerShape(10.dp))
                                    .padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = task.track.title,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = buildString {
                                                append(task.status.label)
                                                if (task.totalBytes > 0L) {
                                                    append(" · ${formatFileSize(task.bytesDownloaded)} / ${formatFileSize(task.totalBytes)}")
                                                } else if (task.bytesDownloaded > 0L) {
                                                    append(" · ${formatFileSize(task.bytesDownloaded)}")
                                                }
                                            },
                                            color = if (isFailed) Color(0xFFE53935) else SaltTheme.colors.subText,
                                            style = SaltTheme.textStyles.sub,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    if (isDownloading) {
                                        IconButton(
                                            onClick = { onPauseTask(task.track.id) },
                                            modifier = Modifier.size(48.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Pause,
                                                contentDescription = "暂停下载",
                                                tint = SaltTheme.colors.highlight
                                            )
                                        }
                                    } else {
                                        IconButton(
                                            onClick = { onResumeOrRetryTask(task.track.id) },
                                            modifier = Modifier.size(48.dp)
                                        ) {
                                            Icon(
                                                imageVector = if (isFailed) Icons.Rounded.Refresh else Icons.Rounded.PlayArrow,
                                                contentDescription = if (isFailed) "重试下载" else "继续下载",
                                                tint = SaltTheme.colors.highlight
                                            )
                                        }
                                    }
                                    IconButton(
                                        onClick = { onCancelTask(task.track.id) },
                                        modifier = Modifier.size(48.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Close,
                                            contentDescription = "取消任务",
                                            tint = SaltTheme.colors.subText
                                        )
                                    }
                                }
                                if (isDownloading || task.progress > 0f) {
                                    LinearProgressIndicator(
                                        progress = { task.progress.coerceIn(0f, 1f) },
                                        color = if (isFailed) Color(0xFFE53935) else SaltTheme.colors.highlight,
                                        trackColor = SaltTheme.colors.stroke,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(4.dp)
                                            .clip(RoundedCornerShape(2.dp))
                                    )
                                }
                                if (!task.errorMessage.isNullOrBlank()) {
                                    Text(
                                        text = task.errorMessage,
                                        color = if (isFailed) Color(0xFFE53935) else SaltTheme.colors.subText,
                                        fontSize = 11.sp,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                        item { Spacer(modifier = Modifier.height(84.dp)) }
                    }
                }
            }

            OfflineCenterTab.ALBUMS -> {
                if (albumGroups.isEmpty()) {
                    UnifiedStateView(
                        kind = UnifiedStateKind.OFFLINE,
                        title = "暂无已离线专辑",
                        subtitle = "下载整张专辑或任意歌曲后，这里会按专辑自动整理"
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(bottom = 96.dp)
                    ) {
                        items(albumGroups, key = { it.key }) { (albumTitle, tracks) ->
                            val first = tracks.first()
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onPlayTracks(tracks, 0) }
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(SaltTheme.colors.highlight.copy(alpha = 0.12f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Album,
                                        contentDescription = null,
                                        tint = SaltTheme.colors.highlight
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = albumTitle,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${first.artist} · ${tracks.size} 首已离线",
                                        color = SaltTheme.colors.subText,
                                        style = SaltTheme.textStyles.sub,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Icon(
                                    imageVector = Icons.Rounded.PlayArrow,
                                    contentDescription = "播放专辑",
                                    tint = SaltTheme.colors.highlight
                                )
                            }
                            ItemDivider(startIndent = 72.dp)
                        }
                    }
                }
            }
        }
    }

    if (showClearConfirm) {
        AlertDialog(
            onDismissRequest = { showClearConfirm = false },
            containerColor = SaltTheme.colors.subBackground,
            title = { Text("清空全部离线文件", fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "确定要删除全部 ${offlineTracks.size} 首离线歌曲（${formatFileSize(totalBytes)}）吗？此操作不会删除服务器上的原文件。",
                    color = SaltTheme.colors.subText
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showClearConfirm = false
                        onClearAllOffline()
                    }
                ) {
                    Text("确认清空", color = Color(0xFFE53935), fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearConfirm = false }) {
                    Text("取消", color = SaltTheme.colors.subText)
                }
            }
        )
    }
}
