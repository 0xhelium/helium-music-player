package com.helium.musicplayer.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import com.helium.musicplayer.core.model.ServerConfig
import com.helium.musicplayer.core.model.ServerHealthInfo
import com.helium.musicplayer.ui.theme.LocalHeliumCorners
import com.helium.musicplayer.ui.theme.MotionTokens
import com.helium.musicplayer.ui.theme.bouncyClickable
import com.moriafly.salt.ui.ItemDivider
import com.moriafly.salt.ui.SaltTheme
import com.moriafly.salt.ui.Text
import java.net.URI
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

enum class ConnectionBadgeState {
    CONNECTED,
    SYNCING,
    INTERRUPTED,
    OFFLINE_MODE,
    LOCAL_ONLY
}

fun formatSyncTimeFriendly(timestampMs: Long): String {
    if (timestampMs <= 0L) return "尚未同步"
    val now = Calendar.getInstance()
    val target = Calendar.getInstance().apply { timeInMillis = timestampMs }
    val hm = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(timestampMs))
    return when {
        now.get(Calendar.YEAR) == target.get(Calendar.YEAR) &&
            now.get(Calendar.DAY_OF_YEAR) == target.get(Calendar.DAY_OF_YEAR) -> "今天 $hm 同步过"
        now.get(Calendar.YEAR) == target.get(Calendar.YEAR) &&
            now.get(Calendar.DAY_OF_YEAR) - target.get(Calendar.DAY_OF_YEAR) == 1 -> "昨天 $hm 同步过"
        else -> SimpleDateFormat("MM.dd HH:mm", Locale.getDefault()).format(Date(timestampMs)) + " 同步过"
    }
}

fun extractServerHost(baseUrl: String): String {
    return runCatching {
        val normalized = if (baseUrl.startsWith("http://") || baseUrl.startsWith("https://")) baseUrl else "https://$baseUrl"
        URI(normalized).host?.takeIf { it.isNotBlank() } ?: baseUrl
    }.getOrDefault(baseUrl)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ConnectionStatusSheet(
    badgeState: ConnectionBadgeState,
    primaryServer: ServerConfig?,
    serverHealth: ServerHealthInfo?,
    lastSyncMs: Long,
    isSyncing: Boolean,
    offlineModeEnabled: Boolean,
    errorDetail: String?,
    onSyncNow: () -> Unit,
    onToggleOfflineMode: (Boolean) -> Unit,
    onOpenServerSettings: () -> Unit,
    onDismiss: () -> Unit
) {
    val corners = LocalHeliumCorners.current
    var showDifferenceHelp by remember { mutableStateOf(false) }

    val (icon, title, tint, bgTint, description) = when (badgeState) {
        ConnectionBadgeState.CONNECTED -> Quintuple(
            Icons.Rounded.CloudDone,
            "已连接",
            Color(0xFF2E7D32),
            Color(0xFF2E7D32).copy(alpha = 0.14f),
            "曲库、封面、播放都走服务器。播过的歌同时存进本机缓存，以后连不上时照样能播。"
        )
        ConnectionBadgeState.SYNCING -> Quintuple(
            Icons.Rounded.CloudSync,
            "同步中",
            SaltTheme.colors.highlight,
            SaltTheme.colors.highlight.copy(alpha = 0.14f),
            "正在从服务器拉取最新曲库、专辑与歌单索引，现有缓存曲目可直接播放。"
        )
        ConnectionBadgeState.INTERRUPTED -> Quintuple(
            Icons.Rounded.CloudOff,
            "连接中断",
            Color(0xFFD97706),
            Color(0xFFD97706).copy(alpha = 0.16f),
            buildString {
                append("暂时连不上服务器，已下载与已缓存的歌曲照常能播，网络恢复后会自动重连。")
                if (!errorDetail.isNullOrBlank()) append("\n原因：$errorDetail")
            }
        )
        ConnectionBadgeState.OFFLINE_MODE -> Quintuple(
            Icons.Rounded.CloudOff,
            "离线模式",
            SaltTheme.colors.highlight,
            SaltTheme.colors.highlight.copy(alpha = 0.15f),
            "当前由你手动开启离线模式，不发任何网络请求，只展示和播放本地、已下载与已缓存的歌。"
        )
        ConnectionBadgeState.LOCAL_ONLY -> Quintuple(
            Icons.Rounded.Smartphone,
            "仅本地曲库",
            SaltTheme.colors.subText,
            SaltTheme.colors.subText.copy(alpha = 0.14f),
            "当前未启用远程服务器，仅播放手机本地音乐文件。随时可在设置中添加 Navidrome / Jellyfin / WebDAV。"
        )
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = SaltTheme.colors.subBackground,
        shape = corners.sheetShape
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 26.dp)
                .animateContentSize(MotionTokens.contentSizeSpring),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1. Header: Status Icon + Title + Host/User + Latency Pill
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(CircleShape)
                        .background(bgTint),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = tint,
                        modifier = Modifier.size(24.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = title,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold
                        )
                        val latency = serverHealth?.latencyMs
                        if (latency != null && !offlineModeEnabled && badgeState != ConnectionBadgeState.LOCAL_ONLY) {
                            val latencyColor = when {
                                latency < 200L -> Color(0xFF2E7D32)
                                latency < 600L -> Color(0xFFD97706)
                                else -> Color(0xFFE53935)
                            }
                            Text(
                                text = "$latency ms",
                                color = latencyColor,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier
                                    .clip(corners.pillShape)
                                    .background(latencyColor.copy(alpha = 0.13f))
                                    .padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }
                    if (primaryServer != null) {
                        val host = extractServerHost(primaryServer.baseUrl)
                        val user = primaryServer.username.trim()
                        Text(
                            text = if (user.isNotBlank()) "$host · $user" else host,
                            color = SaltTheme.colors.subText,
                            fontSize = 13.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    } else {
                        Text(
                            text = "点此前往配置远程音乐源",
                            color = SaltTheme.colors.highlight,
                            fontSize = 12.sp,
                            modifier = Modifier.clickable {
                                onDismiss()
                                onOpenServerSettings()
                            }
                        )
                    }
                }
            }

            // 2. Plain-language explanation
            Text(
                text = description,
                color = SaltTheme.colors.text.copy(alpha = 0.86f),
                fontSize = 13.5.sp,
                lineHeight = 20.sp
            )

            // 3. Action Card: Library Sync + Offline Mode toggle
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(corners.cardShape)
                    .background(SaltTheme.colors.background)
                    .border(Dp.Hairline, SaltTheme.colors.stroke, corners.cardShape)
            ) {
                // Row A: 曲库同步
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Sync,
                        contentDescription = null,
                        tint = SaltTheme.colors.highlight,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "曲库同步",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = if (isSyncing) "正在同步最新曲库…" else formatSyncTimeFriendly(lastSyncMs),
                            color = SaltTheme.colors.subText,
                            fontSize = 12.sp
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    val canSync = !offlineModeEnabled && !isSyncing
                    Box(
                        modifier = Modifier
                            .clip(corners.pillShape)
                            .background(
                                if (canSync) SaltTheme.colors.highlight
                                else SaltTheme.colors.subText.copy(alpha = 0.18f)
                            )
                            .bouncyClickable(enabled = canSync, onClick = onSyncNow)
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        if (isSyncing) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                                color = SaltTheme.colors.highlight
                            )
                        } else {
                            Text(
                                text = "现在同步",
                                color = if (canSync) SaltTheme.colors.onHighlight else SaltTheme.colors.subText,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }

                ItemDivider(startIndent = 48.dp)

                // Row B: 离线模式
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onToggleOfflineMode(!offlineModeEnabled) }
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CloudOff,
                        contentDescription = null,
                        tint = if (offlineModeEnabled) SaltTheme.colors.highlight else SaltTheme.colors.subText,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "离线模式",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "不发任何网络请求，只播下载的和缓存的歌",
                            color = SaltTheme.colors.subText,
                            fontSize = 12.sp
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Switch(
                        checked = offlineModeEnabled,
                        onCheckedChange = onToggleOfflineMode,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = SaltTheme.colors.onHighlight,
                            checkedTrackColor = SaltTheme.colors.highlight
                        )
                    )
                }
            }

            // 4. Bottom expandable FAQ ("在线、连接中断、离线模式有什么区别？")
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier
                        .clip(corners.smallShape)
                        .clickable { showDifferenceHelp = !showDifferenceHelp }
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.HelpOutline,
                        contentDescription = null,
                        tint = SaltTheme.colors.highlight,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "在线、连接中断、离线模式有什么区别？",
                        color = SaltTheme.colors.text.copy(alpha = 0.85f),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium
                    )
                }

                AnimatedVisibility(visible = showDifferenceHelp) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(corners.cardShape)
                            .background(SaltTheme.colors.background)
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        StatusExplainBullet(
                            title = "已连接（在线）",
                            body = "曲库、封面、播放和收藏均正常与服务器交互；听过的歌曲会自动写入本机流缓存。"
                        )
                        StatusExplainBullet(
                            title = "连接中断",
                            body = "网络异常或服务器暂时不可达时自动进入。本地曲库、已下载和已缓存歌曲照常可播，恢复联网后自动续连。"
                        )
                        StatusExplainBullet(
                            title = "离线模式",
                            body = "由你手动开启（适合飞行/省流量场景）。完全不发任何网络请求，未离线/未缓存曲目会被过滤或置灰。"
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StatusExplainBullet(title: String, body: String) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = title,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = SaltTheme.colors.highlight
        )
        Text(
            text = body,
            fontSize = 12.sp,
            color = SaltTheme.colors.subText,
            lineHeight = 17.sp
        )
    }
}

private data class Quintuple<A, B, C, D, E>(
    val first: A,
    val second: B,
    val third: C,
    val fourth: D,
    val fifth: E
)
