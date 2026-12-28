package com.helium.musicplayer.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Share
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.helium.musicplayer.core.model.Track
import com.helium.musicplayer.data.ListeningStatsEngine
import com.helium.musicplayer.data.ListeningStatsSummary
import com.helium.musicplayer.data.RankedStatItem
import com.helium.musicplayer.data.StatsPeriod
import com.helium.musicplayer.data.db.PlayHistoryEntity
import com.helium.musicplayer.ui.LocalPlayerInset
import com.helium.musicplayer.ui.components.AnnualReportData
import com.helium.musicplayer.ui.components.AnnualReportPosterSheet
import com.helium.musicplayer.ui.components.CoverArt
import com.helium.musicplayer.ui.components.FilterPill
import com.helium.musicplayer.ui.theme.LocalHeliumCorners
import com.helium.musicplayer.ui.theme.musicSurface
import com.moriafly.salt.ui.ItemDivider
import com.moriafly.salt.ui.SaltTheme
import com.moriafly.salt.ui.Text
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlin.math.roundToInt

private enum class FootprintSectionTab(val label: String) {
    OVERVIEW("听歌统计"),
    CALENDAR("足迹日历"),
    ANNUAL("年度报告")
}

private fun formatMinutesReadable(totalMinutes: Long): String {
    val hours = totalMinutes / 60L
    val mins = totalMinutes % 60L
    return when {
        hours > 0L && mins > 0L -> "$hours 小时 $mins 分钟"
        hours > 0L -> "$hours 小时"
        mins > 0L -> "$mins 分钟"
        else -> "0 分钟"
    }
}

@Composable
internal fun ListeningPreview(stats: ListeningStatsSummary, open: () -> Unit) {
    val colors = SaltTheme.colors
    val shape = LocalHeliumCorners.current.cardShape
    Column(
        Modifier
            .padding(horizontal = 16.dp)
            .fillMaxWidth()
            .clip(shape)
            .background(colors.subBackground)
            .clickable(onClick = open)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("音乐足迹", fontSize = 17.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
            Text("近 ${stats.windowDays} 天 · 详情  ›", fontSize = 13.sp, color = colors.highlight)
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            listOf(
                "${stats.totalPlays} 次" to "播放",
                "%.1f 小时".format(stats.totalHours) to "时长",
                "${stats.uniqueArtists} 位" to "歌手"
            ).forEach { (value, label) ->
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
                drawLine(
                    if (count > 0) colors.highlight else colors.stroke,
                    Offset(x, size.height - 3.dp.toPx()),
                    Offset(x, size.height - 3.dp.toPx() - (size.height - 6.dp.toPx()) * count / max),
                    strokeWidth = minOf(step * 0.55f, 8.dp.toPx()),
                    cap = StrokeCap.Round
                )
            }
        }
        Text(stats.peakInsight, fontSize = 13.sp, color = colors.text.copy(alpha = 0.78f))
    }
}

@Composable
internal fun ListeningStatsScreen(
    plays: List<PlayHistoryEntity>,
    libraryTracks: List<Track> = emptyList(),
    dashboard: HomeDashboardUiState,
    aiInsightState: com.helium.musicplayer.ui.AiInsightUiState,
    hasDeepSeekConfigured: Boolean,
    onSelectWindow: (Int) -> Unit,
    onGenerateAiInsight: () -> Unit,
    onOpenMonthlyReport: () -> Unit,
    onPlayTrack: (Track) -> Unit = {},
    onFeedback: (String) -> Unit = {},
    onOpenSettings: () -> Unit,
    onBack: () -> Unit
) {
    var activeTab by remember { mutableStateOf(FootprintSectionTab.OVERVIEW) }
    var selectedPeriod by remember { mutableStateOf(StatsPeriod.WEEK) }
    var currentMonth by remember { mutableStateOf(YearMonth.now()) }
    var selectedDate by remember { mutableStateOf(LocalDate.now()) }

    val availableYears = remember(plays) {
        val zone = ZoneId.systemDefault()
        val nowYear = LocalDate.now(zone).year
        val fromHistory = plays.map {
            Instant.ofEpochMilli(it.playedAtMs).atZone(zone).year
        }.distinct()
        (fromHistory + nowYear).distinct().sortedDescending()
    }
    var selectedYear by remember(availableYears) { mutableIntStateOf(availableYears.first()) }
    var showAnnualPosterSheet by remember { mutableStateOf(false) }

    val periodReport = remember(plays, selectedPeriod) {
        ListeningStatsEngine.computePeriodStats(plays, selectedPeriod)
    }
    val annualReport = remember(plays, selectedYear) {
        ListeningStatsEngine.computeAnnualReport(plays, selectedYear)
    }
    val trackById = remember(libraryTracks) { libraryTracks.associateBy { it.id } }

    Column(Modifier.fillMaxSize().musicSurface()) {
        // Top header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .padding(horizontal = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, "返回", tint = SaltTheme.colors.text)
            }
            Text(
                text = "音乐足迹",
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f)
            )
            IconButton(
                onClick = {
                    if (activeTab == FootprintSectionTab.ANNUAL && annualReport.totalPlays > 0) {
                        showAnnualPosterSheet = true
                    } else {
                        onOpenMonthlyReport()
                    }
                }
            ) {
                Icon(
                    imageVector = Icons.Rounded.Share,
                    contentDescription = "分享报告",
                    tint = SaltTheme.colors.text,
                    modifier = Modifier.size(21.dp)
                )
            }
        }

        // Top 3 section tabs: 听歌统计 / 足迹日历 / 年度报告
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(SaltTheme.colors.subBackground)
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            FootprintSectionTab.entries.forEach { tab ->
                val selected = activeTab == tab
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(9.dp))
                        .background(if (selected) SaltTheme.colors.highlight else Color.Transparent)
                        .clickable { activeTab = tab }
                        .padding(vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = tab.label,
                        fontSize = 13.sp,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                        color = if (selected) SaltTheme.colors.onHighlight else SaltTheme.colors.subText
                    )
                }
            }
        }

        when (activeTab) {
            FootprintSectionTab.OVERVIEW -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = 16.dp,
                        end = 16.dp,
                        top = 10.dp,
                        bottom = LocalPlayerInset.current
                    ),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Period selector: 今日 / 本周 / 本月 / 年度 / 累计
                    item(key = "period_selector") {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(StatsPeriod.entries) { period ->
                                FilterPill(
                                    label = period.label,
                                    selected = selectedPeriod == period,
                                    onClick = { selectedPeriod = period }
                                )
                            }
                        }
                    }

                    // Period summary card
                    item(key = "period_summary") {
                        PeriodSummaryCard(report = periodReport)
                    }

                    // Trend curve & AI insight card
                    item(key = "trend_card") {
                        ListeningStatsCard(
                            stats = dashboard.stats,
                            windowDays = dashboard.statsWindowDays,
                            aiInsightState = aiInsightState,
                            hasDeepSeekConfigured = hasDeepSeekConfigured,
                            onSelectWindow = onSelectWindow,
                            onGenerateAiInsight = onGenerateAiInsight,
                            onOpenMonthlyReport = onOpenMonthlyReport,
                            onOpenSettings = onOpenSettings
                        )
                    }

                    // Top Songs / Top Artists / Top Albums for selected period
                    if (periodReport.topTracks.isNotEmpty()) {
                        item(key = "top_tracks") {
                            RankedSectionCard(
                                title = "最常听歌曲",
                                subtitle = "${selectedPeriod.label} Top ${periodReport.topTracks.take(5).size}",
                                items = periodReport.topTracks.take(5),
                                onClickItem = { item -> trackById[item.key]?.let(onPlayTrack) }
                            )
                        }
                    }
                    if (periodReport.topArtists.isNotEmpty()) {
                        item(key = "top_artists") {
                            RankedSectionCard(
                                title = "最常听歌手",
                                subtitle = "${selectedPeriod.label}偏好排名",
                                items = periodReport.topArtists.take(5)
                            )
                        }
                    }
                    if (periodReport.topAlbums.isNotEmpty()) {
                        item(key = "top_albums") {
                            RankedSectionCard(
                                title = "最常听专辑",
                                subtitle = "${selectedPeriod.label}专辑排名",
                                items = periodReport.topAlbums.take(5)
                            )
                        }
                    }
                }
            }

            FootprintSectionTab.CALENDAR -> {
                FootprintCalendarContent(
                    plays = plays,
                    yearMonth = currentMonth,
                    selectedDate = selectedDate,
                    trackById = trackById,
                    onChangeMonth = { nextMonth ->
                        currentMonth = nextMonth
                        selectedDate = if (nextMonth == YearMonth.now()) LocalDate.now() else nextMonth.atDay(1)
                    },
                    onSelectDate = { selectedDate = it },
                    onPlayTrack = onPlayTrack
                )
            }

            FootprintSectionTab.ANNUAL -> {
                AnnualReportContent(
                    years = availableYears,
                    selectedYear = selectedYear,
                    report = annualReport,
                    onSelectYear = { selectedYear = it },
                    onOpenPoster = { showAnnualPosterSheet = true }
                )
            }
        }
    }

    if (showAnnualPosterSheet) {
        AnnualReportPosterSheet(
            report = annualReport,
            onDismiss = { showAnnualPosterSheet = false },
            onFeedback = onFeedback
        )
    }
}

@Composable
private fun PeriodSummaryCard(report: com.helium.musicplayer.data.PeriodStatsReport) {
    val shape = LocalHeliumCorners.current.cardShape
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(SaltTheme.colors.subBackground)
            .border(Dp.Hairline, SaltTheme.colors.stroke, shape)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "${report.period.label}听歌总览",
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                color = SaltTheme.colors.subText
            )
            Text(
                text = "${report.totalPlays} 次播放",
                fontSize = 12.sp,
                color = SaltTheme.colors.highlight,
                fontWeight = FontWeight.SemiBold
            )
        }
        Text(
            text = formatMinutesReadable(report.totalMinutes),
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            MiniPeriodStat(value = "${report.uniqueTracks}", label = "听过歌曲")
            MiniPeriodStat(value = "${report.uniqueArtists}", label = "听过歌手")
            MiniPeriodStat(value = "${report.uniqueAlbums}", label = "听过专辑")
        }
    }
}

@Composable
private fun MiniPeriodStat(value: String, label: String) {
    Column {
        Text(text = value, fontSize = 16.sp, fontWeight = FontWeight.Bold)
        Text(text = label, fontSize = 11.sp, color = SaltTheme.colors.subText)
    }
}

@Composable
private fun RankedSectionCard(
    title: String,
    subtitle: String,
    items: List<RankedStatItem>,
    onClickItem: ((RankedStatItem) -> Unit)? = null
) {
    val shape = LocalHeliumCorners.current.cardShape
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(SaltTheme.colors.subBackground)
            .border(Dp.Hairline, SaltTheme.colors.stroke, shape)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(text = title, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            Text(text = subtitle, fontSize = 12.sp, color = SaltTheme.colors.subText)
        }
        Spacer(modifier = Modifier.height(2.dp))
        items.forEachIndexed { idx, item ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .then(if (onClickItem != null) Modifier.clickable { onClickItem(item) } else Modifier)
                    .padding(vertical = 6.dp, horizontal = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "0${idx + 1}",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (idx == 0) SaltTheme.colors.highlight else SaltTheme.colors.subText,
                    modifier = Modifier.width(26.dp)
                )
                CoverArt(
                    url = item.coverArtUrl,
                    cacheKey = item.coverArtKey,
                    contentDescription = item.title,
                    cornerRadius = 8.dp,
                    modifier = Modifier.size(40.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.title,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (item.subtitle.isNotBlank()) {
                        Text(
                            text = item.subtitle,
                            fontSize = 12.sp,
                            color = SaltTheme.colors.subText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "${item.count} 次",
                    fontSize = 12.sp,
                    color = SaltTheme.colors.subText,
                    fontWeight = FontWeight.Medium
                )
            }
            if (idx < items.lastIndex) {
                ItemDivider(startIndent = 36.dp)
            }
        }
    }
}

@Composable
private fun FootprintCalendarContent(
    plays: List<PlayHistoryEntity>,
    yearMonth: YearMonth,
    selectedDate: LocalDate,
    trackById: Map<String, Track>,
    onChangeMonth: (YearMonth) -> Unit,
    onSelectDate: (LocalDate) -> Unit,
    onPlayTrack: (Track) -> Unit
) {
    val byDate = remember(plays, yearMonth) {
        ListeningStatsEngine.groupHistoryByDate(plays, yearMonth)
    }
    val monthTotalPlays = remember(byDate) { byDate.values.sumOf { it.size } }
    val monthTotalMinutes = remember(byDate) {
        byDate.values.flatten().sumOf { it.listenedMs.coerceAtLeast(0L) } / 60_000L
    }
    val maxDayCount = remember(byDate) {
        (byDate.values.maxOfOrNull { it.size } ?: 1).coerceAtLeast(1)
    }
    val dayEntries = byDate[selectedDate].orEmpty()
    val timeFormatter = remember { DateTimeFormatter.ofPattern("HH:mm") }
    val dateFormatter = remember { DateTimeFormatter.ofPattern("yyyy 年 M 月 d 日") }
    val zone = remember { ZoneId.systemDefault() }
    val today = remember { LocalDate.now(zone) }
    val shape = LocalHeliumCorners.current.cardShape

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = 10.dp,
            bottom = LocalPlayerInset.current
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "calendar_card") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(shape)
                    .background(SaltTheme.colors.subBackground)
                    .border(Dp.Hairline, SaltTheme.colors.stroke, shape)
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = { onChangeMonth(yearMonth.minusMonths(1)) },
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(
                            Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                            contentDescription = "上个月",
                            tint = SaltTheme.colors.text
                        )
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "${yearMonth.year} 年 ${yearMonth.monthValue} 月",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "活跃 ${byDate.size} 天 · $monthTotalPlays 次 · ${formatMinutesReadable(monthTotalMinutes)}",
                            fontSize = 11.sp,
                            color = SaltTheme.colors.subText
                        )
                    }
                    val canGoNext = yearMonth.isBefore(YearMonth.now())
                    IconButton(
                        onClick = { if (canGoNext) onChangeMonth(yearMonth.plusMonths(1)) },
                        enabled = canGoNext,
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(
                            Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = "下个月",
                            tint = if (canGoNext) SaltTheme.colors.text else SaltTheme.colors.subText.copy(alpha = 0.35f)
                        )
                    }
                }

                // Weekday headers (Mon..Sun)
                Row(modifier = Modifier.fillMaxWidth()) {
                    listOf("一", "二", "三", "四", "五", "六", "日").forEach { wd ->
                        Text(
                            text = wd,
                            fontSize = 11.sp,
                            color = SaltTheme.colors.subText,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                // Calendar cells
                val firstDay = yearMonth.atDay(1)
                val leadingBlanks = (firstDay.dayOfWeek.value - 1).coerceIn(0, 6)
                val totalDays = yearMonth.lengthOfMonth()
                val cells = buildList<LocalDate?> {
                    repeat(leadingBlanks) { add(null) }
                    for (day in 1..totalDays) add(yearMonth.atDay(day))
                    while (size % 7 != 0) add(null)
                }

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    cells.chunked(7).forEach { week ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            week.forEach { date ->
                                if (date == null) {
                                    Spacer(modifier = Modifier.weight(1f).aspectRatio(1f))
                                } else {
                                    val count = byDate[date]?.size ?: 0
                                    val isSelected = date == selectedDate
                                    val isFuture = date.isAfter(today)
                                    val intensity = if (count > 0) (count.toFloat() / maxDayCount).coerceIn(0.22f, 1f) else 0f
                                    val bgColor = when {
                                        isSelected -> SaltTheme.colors.highlight
                                        count > 0 -> SaltTheme.colors.highlight.copy(alpha = 0.14f + intensity * 0.36f)
                                        else -> SaltTheme.colors.background.copy(alpha = 0.65f)
                                    }
                                    val fgColor = when {
                                        isSelected -> SaltTheme.colors.onHighlight
                                        isFuture -> SaltTheme.colors.subText.copy(alpha = 0.4f)
                                        count > 0 -> SaltTheme.colors.text
                                        else -> SaltTheme.colors.subText
                                    }
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .aspectRatio(1f)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(bgColor)
                                            .clickable(enabled = !isFuture) { onSelectDate(date) },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                            Text(
                                                text = "${date.dayOfMonth}",
                                                fontSize = 12.sp,
                                                fontWeight = if (isSelected || count > 0) FontWeight.SemiBold else FontWeight.Normal,
                                                color = fgColor
                                            )
                                            if (count > 0 && !isSelected) {
                                                Box(
                                                    modifier = Modifier
                                                        .padding(top = 2.dp)
                                                        .size(4.dp)
                                                        .clip(CircleShape)
                                                        .background(SaltTheme.colors.highlight)
                                                )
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

        // Selected day playback list
        item(key = "selected_day_header") {
            val dayMinutes = dayEntries.sumOf { it.listenedMs.coerceAtLeast(0L) } / 60_000L
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = selectedDate.format(dateFormatter),
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = if (dayEntries.isEmpty()) "无记录" else "${dayEntries.size} 首 · ${formatMinutesReadable(dayMinutes)}",
                    fontSize = 12.sp,
                    color = SaltTheme.colors.subText
                )
            }
        }

        if (dayEntries.isEmpty()) {
            item(key = "selected_day_empty") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(shape)
                        .background(SaltTheme.colors.subBackground)
                        .padding(vertical = 28.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "这一天暂无播放记录",
                        fontSize = 13.sp,
                        color = SaltTheme.colors.subText
                    )
                }
            }
        } else {
            items(dayEntries, key = { "day_${it.id}_${it.playedAtMs}" }) { entry ->
                val matchedTrack = trackById[entry.trackId]
                val playedTime = Instant.ofEpochMilli(entry.playedAtMs).atZone(zone).format(timeFormatter)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(SaltTheme.colors.subBackground)
                        .clickable(enabled = matchedTrack != null) { matchedTrack?.let(onPlayTrack) }
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CoverArt(
                        url = matchedTrack?.coverArtUrl ?: entry.coverArtUrl,
                        cacheKey = entry.coverArtKey?.let { "cover:${entry.sourceId}:$it" },
                        contentDescription = entry.title,
                        cornerRadius = 8.dp,
                        modifier = Modifier.size(44.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = entry.title,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = listOf(entry.artist, entry.album).filter { it.isNotBlank() }.joinToString(" · "),
                            fontSize = 12.sp,
                            color = SaltTheme.colors.subText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = playedTime,
                        fontSize = 12.sp,
                        color = SaltTheme.colors.subText
                    )
                }
            }
        }
    }
}

@Composable
private fun AnnualReportContent(
    years: List<Int>,
    selectedYear: Int,
    report: AnnualReportData,
    onSelectYear: (Int) -> Unit,
    onOpenPoster: () -> Unit
) {
    val shape = LocalHeliumCorners.current.cardShape
    val accent = SaltTheme.colors.highlight

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = 10.dp,
            bottom = LocalPlayerInset.current
        ),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item(key = "annual_year_picker") {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(years) { year ->
                    FilterPill(
                        label = "$year 年",
                        selected = year == selectedYear,
                        onClick = { onSelectYear(year) }
                    )
                }
            }
        }

        if (report.totalPlays == 0) {
            item(key = "annual_empty") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(shape)
                        .background(SaltTheme.colors.subBackground)
                        .border(Dp.Hairline, SaltTheme.colors.stroke, shape)
                        .padding(horizontal = 20.dp, vertical = 36.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "$selectedYear 年暂无听歌记录",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "年度报告仅基于真实播放记录统计，听歌后这里会自动生成你的年度回顾",
                        fontSize = 13.sp,
                        color = SaltTheme.colors.subText,
                        textAlign = TextAlign.Center
                    )
                }
            }
        } else {
            // Hero annual summary card
            item(key = "annual_hero") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(shape)
                        .background(SaltTheme.colors.subBackground)
                        .border(Dp.Hairline, SaltTheme.colors.stroke, shape)
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        CoverArt(
                            url = report.heroCoverUrl,
                            cacheKey = report.heroCoverCacheKey,
                            contentDescription = report.heroTrackTitle,
                            cornerRadius = 12.dp,
                            modifier = Modifier.size(72.dp)
                        )
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "$selectedYear 年度最常听",
                                fontSize = 12.sp,
                                color = accent,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = report.heroTrackTitle.orEmpty(),
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = report.heroTrackArtist.orEmpty(),
                                fontSize = 13.sp,
                                color = SaltTheme.colors.subText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Text(
                        text = report.peakTimeSummary,
                        fontSize = 13.sp,
                        color = SaltTheme.colors.subText
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AnnualMetricTile(
                            label = "年度总时长",
                            value = formatMinutesReadable(report.totalMinutes),
                            modifier = Modifier.weight(1f)
                        )
                        AnnualMetricTile(
                            label = "累计播放",
                            value = "${report.totalPlays} 次",
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AnnualMetricTile(
                            label = "活跃天数 / 最长连续",
                            value = "${report.activeDays} 天 · ${report.longestStreakDays} 天",
                            modifier = Modifier.weight(1f)
                        )
                        AnnualMetricTile(
                            label = "歌手 / 专辑 / 歌曲",
                            value = "${report.uniqueArtists} / ${report.uniqueAlbums} / ${report.uniqueTracks}",
                            modifier = Modifier.weight(1f)
                        )
                    }

                    // Generate personalized annual poster CTA
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(accent)
                            .clickable(onClick = onOpenPoster)
                            .padding(vertical = 12.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Share,
                            contentDescription = null,
                            tint = SaltTheme.colors.onHighlight,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "生成 $selectedYear 年度分享海报",
                            color = SaltTheme.colors.onHighlight,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            // 12-month bar chart
            item(key = "annual_monthly_bars") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(shape)
                        .background(SaltTheme.colors.subBackground)
                        .border(Dp.Hairline, SaltTheme.colors.stroke, shape)
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(text = "月度听歌分布", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    val muted = SaltTheme.colors.stroke
                    Canvas(modifier = Modifier.fillMaxWidth().height(92.dp)) {
                        val maxVal = (report.monthlyPlays.maxOrNull() ?: 1).coerceAtLeast(1)
                        val slotW = size.width / 12f
                        val barW = (slotW * 0.50f).coerceIn(6.dp.toPx(), 14.dp.toPx())
                        for (m in 0 until 12) {
                            val v = report.monthlyPlays.getOrElse(m) { 0 }
                            val h = if (v > 0) (size.height * v / maxVal).coerceAtLeast(8.dp.toPx()) else 4.dp.toPx()
                            val left = m * slotW + (slotW - barW) / 2f
                            drawRoundRect(
                                color = if (v > 0) accent else muted,
                                topLeft = Offset(left, size.height - h),
                                size = Size(barW, h),
                                cornerRadius = CornerRadius(barW / 2f, barW / 2f)
                            )
                        }
                    }
                    Row(modifier = Modifier.fillMaxWidth()) {
                        for (m in 1..12) {
                            Text(
                                text = "$m",
                                fontSize = 10.sp,
                                color = SaltTheme.colors.subText,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            if (report.topTracks.isNotEmpty()) {
                item(key = "annual_top_tracks") {
                    AnnualSimpleRankCard(title = "年度最常听歌曲", rows = report.topTracks.take(5))
                }
            }
            if (report.topArtists.isNotEmpty()) {
                item(key = "annual_top_artists") {
                    AnnualSimpleRankCard(title = "年度最常听歌手", rows = report.topArtists.take(5))
                }
            }
            if (report.topAlbums.isNotEmpty()) {
                item(key = "annual_top_albums") {
                    AnnualSimpleRankCard(title = "年度最常听专辑", rows = report.topAlbums.take(5))
                }
            }
        }
    }
}

@Composable
private fun AnnualMetricTile(label: String, value: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(SaltTheme.colors.background)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Text(text = label, fontSize = 11.sp, color = SaltTheme.colors.subText, maxLines = 1)
        Text(text = value, fontSize = 14.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun AnnualSimpleRankCard(title: String, rows: List<Pair<String, Int>>) {
    val shape = LocalHeliumCorners.current.cardShape
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(SaltTheme.colors.subBackground)
            .border(Dp.Hairline, SaltTheme.colors.stroke, shape)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(text = title, fontSize = 16.sp, fontWeight = FontWeight.Bold)
        rows.forEachIndexed { idx, (label, count) ->
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "0${idx + 1}",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (idx == 0) SaltTheme.colors.highlight else SaltTheme.colors.subText,
                    modifier = Modifier.width(28.dp)
                )
                Text(
                    text = label,
                    fontSize = 14.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(text = "$count 次", fontSize = 12.sp, color = SaltTheme.colors.subText)
            }
            if (idx < rows.lastIndex) {
                ItemDivider(startIndent = 28.dp)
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
                Text("听歌趋势", fontWeight = FontWeight.Bold, fontSize = 15.sp)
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
                Box(modifier = Modifier.width(12.dp).height(2.5.dp).background(accent))
                Spacer(modifier = Modifier.width(4.dp))
                Text(text = "近${windowDays}天", fontSize = 10.sp, color = SaltTheme.colors.subText)
                Spacer(modifier = Modifier.width(10.dp))
                Box(modifier = Modifier.width(12.dp).height(2.dp).background(mutedLine))
                Spacer(modifier = Modifier.width(4.dp))
                Text(text = "前${windowDays}天", fontSize = 10.sp, color = SaltTheme.colors.subText)
            }

            Spacer(modifier = Modifier.height(6.dp))

            val curData = stats.currentDailyCounts.ifEmpty { List(7) { 0 } }
            val prevData = stats.previousDailyCounts.ifEmpty { List(curData.size) { 0 } }
            val maxVal = maxOf(curData.maxOrNull() ?: 0, prevData.maxOrNull() ?: 0, 4).toFloat()

            var selectedDay by remember(stats.dateLabels, curData.size) { mutableIntStateOf(curData.lastIndex) }
            Text(
                "${stats.dateLabels.getOrNull(selectedDay).orEmpty()}  ·  ${curData[selectedDay]} 次播放   /   纵轴 0–${maxVal.toInt()} 次",
                fontSize = 12.sp,
                color = SaltTheme.colors.text
            )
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

                for (i in 0..2) {
                    val y = topPad + usableH * (i / 2f)
                    drawLine(color = gridColor, start = Offset(0f, y), end = Offset(w, y), strokeWidth = 1.dp.toPx())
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
                drawPath(
                    path = smoothPath(prevPts),
                    color = mutedLine,
                    style = Stroke(width = 1.5.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f))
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
                drawPath(path = curPath, color = accent, style = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Round))
                curPts.getOrNull(selectedDay)?.let { endPt ->
                    drawLine(accent.copy(alpha = 0.35f), Offset(endPt.x, topPad), Offset(endPt.x, h - bottomPad), 1.dp.toPx())
                    drawCircle(color = accent, radius = 3.5.dp.toPx(), center = endPt)
                }
            }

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
                    modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    labelsToShow.forEach { label ->
                        Text(text = label, color = SaltTheme.colors.subText, fontSize = 10.sp)
                    }
                }
            }
        }

        // 6 stat tiles (3x2 grid)
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StatsMetricTile(Icons.Rounded.PlayArrow, "播放", "${stats.totalPlays}", "次", highlighted = true, modifier = Modifier.weight(1f))
                StatsMetricTile(Icons.Rounded.Schedule, "时长", "%.1f".format(stats.totalHours), "小时", modifier = Modifier.weight(1f))
                StatsMetricTile(Icons.Rounded.Mic, "歌手", "${stats.uniqueArtists}", "位", modifier = Modifier.weight(1f))
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StatsMetricTile(Icons.Rounded.Album, "专辑", "${stats.uniqueAlbums}", "张", modifier = Modifier.weight(1f))
                StatsMetricTile(Icons.Rounded.Favorite, "收藏", "${stats.starredCount}", "首", modifier = Modifier.weight(1f))
                StatsMetricTile(Icons.Rounded.LocalFireDepartment, "连续", "${stats.streakDays}", "天", modifier = Modifier.weight(1f))
            }
        }

        // Bottom insight bar + monthly report + AI commentary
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
                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = accent, modifier = Modifier.size(15.dp))
                Text(text = stats.peakInsight, color = SaltTheme.colors.text, fontSize = 12.sp, modifier = Modifier.weight(1f))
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
                    Text(text = "周报 · 月报海报", color = SaltTheme.colors.text, fontSize = 11.sp, fontWeight = FontWeight.Medium)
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
                Text(text = err, color = Color(0xFFD32F2F), fontSize = 11.sp)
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
                    Text(text = "DeepSeek 画像 · ${insight.personaTag}", color = accent, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    Text(text = insight.summary, color = SaltTheme.colors.text, fontSize = 12.sp)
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
            .background(if (highlighted) accent.copy(alpha = 0.08f) else SaltTheme.colors.background)
            .border(
                width = if (highlighted) 1.dp else Dp.Hairline,
                color = if (highlighted) accent.copy(alpha = 0.55f) else SaltTheme.colors.stroke,
                shape = shape
            )
            .padding(horizontal = 10.dp, vertical = 8.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            Icon(imageVector = icon, contentDescription = null, tint = if (highlighted) accent else SaltTheme.colors.subText, modifier = Modifier.size(13.dp))
            Text(text = label, color = SaltTheme.colors.subText, fontSize = 11.sp)
        }
        Spacer(modifier = Modifier.height(4.dp))
        Row(verticalAlignment = Alignment.Bottom) {
            Text(text = value, fontSize = 17.sp, fontWeight = FontWeight.Bold, color = SaltTheme.colors.text, maxLines = 1)
            Spacer(modifier = Modifier.width(3.dp))
            Text(text = unit, color = SaltTheme.colors.subText, fontSize = 10.sp)
        }
    }
}

internal fun chartIndex(x: Float, width: Int, count: Int): Int =
    (x / width.coerceAtLeast(1) * (count - 1)).roundToInt().coerceIn(0, (count - 1).coerceAtLeast(0))
