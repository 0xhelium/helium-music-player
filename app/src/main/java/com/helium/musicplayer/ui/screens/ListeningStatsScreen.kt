package com.helium.musicplayer.ui.screens

import com.helium.musicplayer.ui.theme.musicSurface

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.ui.input.pointer.pointerInput
import kotlin.math.roundToInt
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Schedule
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.helium.musicplayer.data.ListeningStatsSummary
import com.helium.musicplayer.ui.theme.LocalHeliumCorners
import com.moriafly.salt.ui.SaltTheme
import com.moriafly.salt.ui.Text

@Composable
internal fun ListeningPreview(stats: ListeningStatsSummary, open: () -> Unit) {
    val colors = SaltTheme.colors
    val shape = LocalHeliumCorners.current.cardShape
    Column(Modifier.padding(horizontal = 16.dp).fillMaxWidth().clip(shape)
        .background(colors.subBackground).clickable(onClick = open).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("听歌足迹", fontSize = 17.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
            Text("近 ${stats.windowDays} 天 · 详情  ›", fontSize = 13.sp, color = colors.highlight)
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            listOf("${stats.totalPlays} 次" to "播放", "%.1f 小时".format(stats.totalHours) to "时长",
                "${stats.uniqueArtists} 位" to "歌手").forEach { (value, label) ->
                Column {
                    Text(value, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                    Text(label, fontSize = 12.sp, color = colors.text.copy(alpha = 0.68f))
                }
            }
        }
        Canvas(Modifier.fillMaxWidth().height(36.dp)) {
            val counts = stats.currentDailyCounts
            val max = (counts.maxOrNull() ?: 0).coerceAtLeast(1)
            val step = size.width / counts.size.coerceAtLeast(1)
            counts.forEachIndexed { index, count ->
                val x = (index + 0.5f) * step
                drawLine(if (count > 0) colors.highlight else colors.stroke, Offset(x, size.height - 3.dp.toPx()),
                    Offset(x, size.height - 3.dp.toPx() - (size.height - 6.dp.toPx()) * count / max),
                    strokeWidth = minOf(step * 0.55f, 8.dp.toPx()), cap = StrokeCap.Round)
            }
        }
        Text(stats.peakInsight, fontSize = 13.sp, color = colors.text.copy(alpha = 0.78f))
    }
}

@Composable
internal fun ListeningStatsScreen(
    plays: List<com.helium.musicplayer.data.db.PlayHistoryEntity>,
    dashboard: HomeDashboardUiState,
    aiInsightState: com.helium.musicplayer.ui.AiInsightUiState,
    hasDeepSeekConfigured: Boolean,
    onSelectWindow: (Int) -> Unit,
    onGenerateAiInsight: () -> Unit,
    onOpenMonthlyReport: () -> Unit,
    onOpenSettings: () -> Unit,
    onBack: () -> Unit
) {
    Column(Modifier.fillMaxSize().musicSurface()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, "返回", tint = SaltTheme.colors.text) }
            Text("听歌足迹", fontSize = 20.sp, fontWeight = FontWeight.Bold)
        }
        LazyColumn(contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = com.helium.musicplayer.ui.LocalPlayerInset.current)) {
            item {
                ListeningStatsCard(dashboard.stats, dashboard.statsWindowDays, aiInsightState, hasDeepSeekConfigured,
                    onSelectWindow, onGenerateAiInsight, onOpenMonthlyReport, onOpenSettings)
            }
            val recent = plays.filter { it.playedAtMs >= System.currentTimeMillis() - dashboard.statsWindowDays * 86400000L }
            if (recent.isNotEmpty()) item {
                val groups = listOf("常听歌手" to recent.map { it.artist }, "常听单曲" to recent.map { it.title + " · " + it.artist },
                    "音乐来源" to recent.map { it.sourceName })
                groups.forEach { (title, names) ->
                    Column(Modifier.fillMaxWidth().padding(vertical = 12.dp)) {
                        Text(title, fontWeight = FontWeight.Bold, fontSize = 17.sp)
                        names.groupingBy { it }.eachCount().entries.sortedByDescending { it.value }.take(5).forEachIndexed { i,entry ->
                            Row(Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
                                Text("0${i+1}    ", color = SaltTheme.colors.highlight)
                                Text(entry.key, Modifier.weight(1f), maxLines = 1)
                                Text("${entry.value} 次", color = SaltTheme.colors.subText)
                            }
                        }
                    }
                }
                Text("按近 ${dashboard.statsWindowDays} 天记录统计，最多取最近 2000 条", fontSize = 12.sp, color = SaltTheme.colors.subText)
            }

        }
    }
}

@Composable
private fun ListeningStatsCard(
    stats: ListeningStatsSummary,
    windowDays: Int,
    aiInsightState: com.helium.musicplayer.ui.AiInsightUiState,
    hasDeepSeekConfigured: Boolean,
    onSelectWindow: (Int) -> Unit,
    onGenerateAiInsight: () -> Unit,
    onOpenMonthlyReport: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val cardShape = LocalHeliumCorners.current.cardShape
    val smallShape = LocalHeliumCorners.current.smallShape
    val accent = SaltTheme.colors.highlight
    val mutedLine = SaltTheme.colors.subText.copy(alpha = 0.45f)
    val gridColor = SaltTheme.colors.stroke

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(cardShape)
            .background(SaltTheme.colors.subBackground)
            .border(Dp.Hairline, SaltTheme.colors.stroke, cardShape)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Header + 7d / 30d segmented switch
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(smallShape)
                    .background(accent.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.TrendingUp,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(18.dp)
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text("听歌统计", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                Text(
                    "每日播放次数 · 本地与远程曲库",
                    color = SaltTheme.colors.subText,
                    fontSize = 11.sp
                )
            }
            Row(
                modifier = Modifier
                    .clip(smallShape)
                    .musicSurface()
                    .border(Dp.Hairline, SaltTheme.colors.stroke, smallShape)
                    .padding(2.dp)
            ) {
                listOf(7 to "7天", 30 to "30天").forEach { (days, label) ->
                    val selected = windowDays == days
                    Box(
                        modifier = Modifier
                            .clip(LocalHeliumCorners.current.smallShape)
                            .background(if (selected) accent else Color.Transparent)
                            .clickable { onSelectWindow(days) }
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
        }

        // Smooth Dual-Curve Line Chart
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(smallShape)
                .background(SaltTheme.colors.background.copy(alpha = 0.7f))
                .padding(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .width(12.dp)
                        .height(2.5.dp)
                        .background(accent)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "近${windowDays}天",
                    fontSize = 10.sp,
                    color = SaltTheme.colors.subText
                )
                Spacer(modifier = Modifier.width(10.dp))
                Box(
                    modifier = Modifier
                        .width(12.dp)
                        .height(2.dp)
                        .background(mutedLine)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "前${windowDays}天",
                    fontSize = 10.sp,
                    color = SaltTheme.colors.subText
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            val curData = stats.currentDailyCounts.ifEmpty { List(7) { 0 } }
            val prevData = stats.previousDailyCounts.ifEmpty { List(curData.size) { 0 } }
            val maxVal = maxOf(
                curData.maxOrNull() ?: 0,
                prevData.maxOrNull() ?: 0,
                4
            ).toFloat()

            var selectedDay by remember(stats.dateLabels, curData.size) { mutableStateOf(curData.lastIndex) }
            Text("${stats.dateLabels.getOrNull(selectedDay).orEmpty()}  ·  ${curData[selectedDay]} 次播放   /   纵轴 0–${maxVal.toInt()} 次",
                fontSize = 12.sp, color = SaltTheme.colors.text)
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(110.dp)
                    .pointerInput(curData.size) {
                        detectTapGestures { point ->
                            selectedDay = chartIndex(point.x, size.width, curData.size)
                        }
                    }
                    .pointerInput(curData.size) {
                        detectHorizontalDragGestures { change, _ ->
                            selectedDay = chartIndex(change.position.x, size.width, curData.size)
                        }
                    }
            ) {
                val w = size.width
                val h = size.height
                val topPad = 8.dp.toPx()
                val bottomPad = 6.dp.toPx()
                val usableH = (h - topPad - bottomPad).coerceAtLeast(1f)

                // 3 horizontal dashed grid lines
                for (i in 0..2) {
                    val y = topPad + usableH * (i / 2f)
                    drawLine(
                        color = gridColor,
                        start = Offset(0f, y),
                        end = Offset(w, y),
                        strokeWidth = 1.dp.toPx()
                    )
                }

                fun pointsFor(values: List<Int>): List<Offset> {
                    if (values.size <= 1) return listOf(Offset(0f, topPad + usableH))
                    val stepX = w / (values.size - 1).toFloat()
                    return values.mapIndexed { idx, v ->
                        val x = idx * stepX
                        val y = topPad + usableH * (1f - (v / maxVal).coerceIn(0f, 1f))
                        Offset(x, y)
                    }
                }

                fun smoothPath(pts: List<Offset>): Path {
                    val p = Path()
                    if (pts.isEmpty()) return p
                    p.moveTo(pts.first().x, pts.first().y)
                    for (i in 0 until pts.lastIndex) {
                        val p0 = pts[i]
                        val p1 = pts[i + 1]
                        val midX = (p0.x + p1.x) / 2f
                        p.cubicTo(midX, p0.y, midX, p1.y, p1.x, p1.y)
                    }
                    return p
                }

                val prevPts = pointsFor(prevData)
                val prevPath = smoothPath(prevPts)
                drawPath(
                    path = prevPath,
                    color = mutedLine,
                    style = Stroke(
                        width = 1.5.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
                    )
                )

                val curPts = pointsFor(curData)
                val curPath = smoothPath(curPts)
                if (curPts.size >= 2) {
                    val fillPath = Path().apply {
                        addPath(curPath)
                        lineTo(curPts.last().x, topPad + usableH)
                        lineTo(curPts.first().x, topPad + usableH)
                        close()
                    }
                    drawPath(
                        path = fillPath,
                        brush = Brush.verticalGradient(
                            colors = listOf(accent.copy(alpha = 0.24f), Color.Transparent),
                            startY = topPad,
                            endY = topPad + usableH
                        )
                    )
                }
                drawPath(
                    path = curPath,
                    color = accent,
                    style = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Round)
                )
                curPts.getOrNull(selectedDay)?.let { endPt ->
                    drawLine(accent.copy(alpha = 0.35f), Offset(endPt.x, topPad), Offset(endPt.x, h - bottomPad), 1.dp.toPx())
                    drawCircle(color = accent, radius = 3.5.dp.toPx(), center = endPt)
                }
            }

            // Date labels row
            if (stats.dateLabels.isNotEmpty()) {
                val labelsToShow = if (stats.dateLabels.size <= 7) {
                    stats.dateLabels
                } else {
                    listOf(
                        stats.dateLabels.first(),
                        stats.dateLabels[stats.dateLabels.size / 3],
                        stats.dateLabels[(stats.dateLabels.size * 2) / 3],
                        stats.dateLabels.last()
                    )
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    labelsToShow.forEach { label ->
                        Text(
                            text = label,
                            color = SaltTheme.colors.subText,
                            fontSize = 10.sp
                        )
                    }
                }
            }
        }

        // 6 stat tiles (3x2 grid)
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                StatsMetricTile(
                    icon = Icons.Rounded.PlayArrow,
                    label = "播放",
                    value = "${stats.totalPlays}",
                    unit = "次",
                    highlighted = true,
                    modifier = Modifier.weight(1f)
                )
                StatsMetricTile(
                    icon = Icons.Rounded.Schedule,
                    label = "时长",
                    value = "%.1f".format(stats.totalHours),
                    unit = "小时",
                    modifier = Modifier.weight(1f)
                )
                StatsMetricTile(
                    icon = Icons.Rounded.Mic,
                    label = "歌手",
                    value = "${stats.uniqueArtists}",
                    unit = "位",
                    modifier = Modifier.weight(1f)
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                StatsMetricTile(
                    icon = Icons.Rounded.Album,
                    label = "专辑",
                    value = "${stats.uniqueAlbums}",
                    unit = "张",
                    modifier = Modifier.weight(1f)
                )
                StatsMetricTile(
                    icon = Icons.Rounded.Favorite,
                    label = "收藏",
                    value = "${stats.starredCount}",
                    unit = "首",
                    modifier = Modifier.weight(1f)
                )
                StatsMetricTile(
                    icon = Icons.Rounded.LocalFireDepartment,
                    label = "连续",
                    value = "${stats.streakDays}",
                    unit = "天",
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Bottom natural-language habit insight bar + AI taste commentary
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(smallShape)
                .musicSurface()
                .padding(horizontal = 10.dp, vertical = 9.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(15.dp)
                )
                Text(
                    text = stats.peakInsight,
                    color = SaltTheme.colors.text,
                    fontSize = 12.sp,
                    modifier = Modifier.weight(1f)
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .clip(LocalHeliumCorners.current.smallShape)
                        .background(SaltTheme.colors.subBackground)
                        .border(Dp.Hairline, SaltTheme.colors.stroke, LocalHeliumCorners.current.smallShape)
                        .clickable(onClick = onOpenMonthlyReport)
                        .padding(horizontal = 9.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = "周报 · 月报 · 年报",
                        color = SaltTheme.colors.text,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
                Box(
                    modifier = Modifier
                        .clip(LocalHeliumCorners.current.smallShape)
                        .background(accent.copy(alpha = 0.14f))
                        .clickable(enabled = !aiInsightState.isGenerating) {
                            if (hasDeepSeekConfigured) onGenerateAiInsight() else onOpenSettings()
                        }
                        .padding(horizontal = 9.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = when {
                            aiInsightState.isGenerating -> "点评中..."
                            aiInsightState.insight != null -> "刷新 AI 点评"
                            else -> "AI 口味点评"
                        },
                        color = accent,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            aiInsightState.error?.let { err ->
                Text(
                    text = err,
                    color = Color(0xFFD32F2F),
                    fontSize = 11.sp
                )
            }

            aiInsightState.insight?.let { insight ->
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(LocalHeliumCorners.current.smallShape)
                        .background(accent.copy(alpha = 0.08f))
                        .border(Dp.Hairline, accent.copy(alpha = 0.3f), LocalHeliumCorners.current.smallShape)
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "DeepSeek 画像 · ${insight.personaTag}",
                        color = accent,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = insight.summary,
                        color = SaltTheme.colors.text,
                        fontSize = 12.sp
                    )
                }
            }
        }
    }
}

@Composable
private fun StatsMetricTile(
    icon: ImageVector,
    label: String,
    value: String,
    unit: String,
    highlighted: Boolean = false,
    modifier: Modifier = Modifier
) {
    val shape = LocalHeliumCorners.current.smallShape
    val accent = SaltTheme.colors.highlight
    Column(
        modifier = modifier
            .clip(shape)
            .background(
                if (highlighted) accent.copy(alpha = 0.08f)
                else SaltTheme.colors.background
            )
            .border(
                width = if (highlighted) 1.dp else Dp.Hairline,
                color = if (highlighted) accent.copy(alpha = 0.55f) else SaltTheme.colors.stroke,
                shape = shape
            )
            .padding(horizontal = 10.dp, vertical = 8.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (highlighted) accent else SaltTheme.colors.subText,
                modifier = Modifier.size(13.dp)
            )
            Text(
                text = label,
                color = SaltTheme.colors.subText,
                fontSize = 11.sp
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
        Row(verticalAlignment = Alignment.Bottom) {
            Text(
                text = value,
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                color = SaltTheme.colors.text,
                maxLines = 1
            )
            Spacer(modifier = Modifier.width(3.dp))
            Text(
                text = unit,
                color = SaltTheme.colors.subText,
                fontSize = 10.sp
            )
        }
    }
}

internal fun chartIndex(x: Float, width: Int, count: Int): Int =
    (x / width.coerceAtLeast(1) * (count - 1)).roundToInt().coerceIn(0, (count - 1).coerceAtLeast(0))
