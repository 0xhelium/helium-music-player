package com.helium.musicplayer.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.PersonSearch
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.QueuePlayNext
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.helium.musicplayer.core.model.LyricLine
import com.helium.musicplayer.core.model.SourceType
import com.helium.musicplayer.core.model.Track
import com.helium.musicplayer.ui.theme.LocalHeliumCorners
import com.helium.musicplayer.ui.theme.MotionTokens
import com.helium.musicplayer.ui.theme.bouncyClickable
import com.helium.musicplayer.ui.theme.rememberReducedMotionEnabled
import com.moriafly.salt.ui.ItemDivider
import com.moriafly.salt.ui.SaltTheme
import com.moriafly.salt.ui.Text
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Spring-animated segmented pill control with optional leading icons.
 */
@Composable
fun ElasticSegmentedControl(
    options: List<Pair<String, ImageVector?>>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    height: Dp = 42.dp
) {
    val corners = LocalHeliumCorners.current
    val reducedMotion = rememberReducedMotionEnabled()
    val outerShape = corners.pillShape
    val innerShape = corners.pillShape
    val count = options.size.coerceAtLeast(1)
    val safeIndex = selectedIndex.coerceIn(0, count - 1)

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(outerShape)
            .background(SaltTheme.colors.subBackground)
            .border(Dp.Hairline, SaltTheme.colors.stroke, outerShape)
            .padding(3.dp)
    ) {
        val segWidth = maxWidth / count
        val targetX by animateDpAsState(
            targetValue = segWidth * safeIndex,
            animationSpec = if (reducedMotion) tween(0) else MotionTokens.standardSpring(),
            label = "segmentedIndicatorX"
        )

        Box(
            modifier = Modifier
                .offset(x = targetX)
                .width(segWidth)
                .height(height - 6.dp)
                .clip(innerShape)
                .background(SaltTheme.colors.highlight)
        )

        Row(modifier = Modifier.fillMaxWidth()) {
            options.forEachIndexed { idx, (label, icon) ->
                val selected = idx == safeIndex
                val fg by animateColorAsState(
                    targetValue = if (selected) SaltTheme.colors.onHighlight else SaltTheme.colors.subText,
                    animationSpec = tween(160),
                    label = "segmentedFg"
                )
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .height(height - 6.dp)
                        .clip(innerShape)
                        .clickable { onSelect(idx) },
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (icon != null) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = fg,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                    }
                    Text(
                        text = label,
                        color = fg,
                        fontSize = 13.sp,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

/**
 * Interactive waveform progress bar with floating lyric-preview bubble and slide-up-to-cancel gesture.
 * Drag horizontally to scrub; drag upward past cancel threshold to preview lyrics without seeking.
 */
@Composable
fun WaveformSeekBar(
    style: Int = 1,
    playing: Boolean = false,
    trackId: String,
    positionMs: Long,
    durationMs: Long,
    syncedLines: List<LyricLine>,
    lyricOffsetMs: Long,
    activeColor: Color,
    inactiveColor: Color,
    bubbleBgColor: Color,
    bubbleFgColor: Color,
    bilingualMode: Int = LYRIC_BILINGUAL_BOTH,
    onSeekTo: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val reducedMotion = rememberReducedMotionEnabled()
    val safeDuration = durationMs.coerceAtLeast(1L)
    val liveFraction = (positionMs.toFloat() / safeDuration.toFloat()).coerceIn(0f, 1f)

    var isScrubbing by remember(trackId) { mutableStateOf(false) }
    var scrubFraction by remember(trackId) { mutableFloatStateOf(liveFraction) }
    var isCancelPreview by remember(trackId) { mutableStateOf(false) }
    var barWidthPx by remember { mutableFloatStateOf(1f) }

    val pulse = if (style == 3 && playing && !reducedMotion) {
        val loop = androidx.compose.animation.core.rememberInfiniteTransition(label = "segment")
        loop.animateFloat(initialValue = .7f, targetValue = .98f,
            animationSpec = androidx.compose.animation.core.infiniteRepeatable(
                androidx.compose.animation.core.tween(650), androidx.compose.animation.core.RepeatMode.Reverse), label="now")
    } else null
    // Deterministic organic waveform bars for the track (56 bars)
    val barHeights = remember(trackId) {
        val seed = trackId.hashCode()
        List(56) { idx ->
            val phase = (idx * 0.42f) + ((seed and 0xFF) * 0.05f)
            val wave1 = abs(sin(phase))
            val wave2 = abs(sin(idx * 1.13f + ((seed ushr 8) and 0xFF) * 0.07f))
            val pseudo = (((seed * 31 + idx * 17) ushr 4) and 0x1F) / 31f
            (0.24f + wave1 * 0.36f + wave2 * 0.24f + pseudo * 0.16f).coerceIn(0.18f, 1.0f)
        }
    }

    val displayFraction = if (isScrubbing) scrubFraction else liveFraction
    val previewPosMs = (displayFraction * safeDuration).toLong()
    val previewLyric = remember(isScrubbing, previewPosMs, syncedLines, lyricOffsetMs) {
        if (!isScrubbing || syncedLines.isEmpty()) return@remember null
        val adjusted = previewPosMs + lyricOffsetMs
        syncedLines.lastOrNull { it.timestampMs <= adjusted + 120L }
    }

    val cancelThresholdPx = with(density) { 44.dp.toPx() }
    val activeScaleY by animateFloatAsState(
        targetValue = if (isScrubbing && !isCancelPreview) 1.18f else 1f,
        animationSpec = if (reducedMotion) tween(0) else MotionTokens.tactileSpring(),
        label = "waveformScrubScale"
    )

    Column(modifier = modifier.fillMaxWidth()) {
        // Floating preview pill (time + lyric + slide-up cancel indicator)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(if (isScrubbing) 56.dp else 0.dp),
            contentAlignment = Alignment.BottomCenter
        ) {
            androidx.compose.animation.AnimatedVisibility(
                visible = isScrubbing,
                enter = fadeIn(tween(110)) + scaleIn(MotionTokens.tactileSpring(), initialScale = 0.88f),
                exit = fadeOut(tween(100)) + scaleOut(tween(100), targetScale = 0.92f)
            ) {
                val pillBg by animateColorAsState(
                    targetValue = if (isCancelPreview) Color(0xFF424242) else bubbleBgColor,
                    animationSpec = tween(140),
                    label = "scrubBubbleBg"
                )
                val pillFg = if (isCancelPreview) Color.White else bubbleFgColor
                Column(
                    modifier = Modifier
                        .padding(bottom = 6.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(pillBg)
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = if (isCancelPreview) "松手不跳转" else formatDuration(previewPosMs),
                            color = pillFg,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                        if (!isCancelPreview && syncedLines.isNotEmpty()) {
                            Text(
                                text = "上滑取消",
                                color = pillFg.copy(alpha = 0.65f),
                                fontSize = 10.sp
                            )
                        }
                    }
                    if (previewLyric != null && previewLyric.text.isNotBlank()) {
                        Text(
                            text = previewLyric.primaryTextForMode(bilingualMode),
                            color = pillFg.copy(alpha = 0.92f),
                            fontSize = 11.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center
                        )
                        previewLyric.secondaryTextForMode(bilingualMode)?.let { trans ->
                            Text(
                                text = trans,
                                color = pillFg.copy(alpha = 0.72f),
                                fontSize = 10.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }
        }

        // Waveform bar canvas with horizontal scrub + upward-cancel gesture
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(40.dp)
                .onSizeChanged { barWidthPx = it.width.toFloat().coerceAtLeast(1f) }
                .pointerInput(trackId, safeDuration) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        val startY = down.position.y
                        isScrubbing = true
                        isCancelPreview = false
                        scrubFraction = (down.position.x / barWidthPx).coerceIn(0f, 1f)
                        down.consume()

                        var pointerId = down.id
                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == pointerId }
                                ?: event.changes.firstOrNull()
                                ?: break
                            if (!change.pressed) {
                                val cancelled = isCancelPreview
                                val finalFrac = scrubFraction
                                isScrubbing = false
                                isCancelPreview = false
                                if (!cancelled) {
                                    onSeekTo((finalFrac * safeDuration).toLong())
                                }
                                change.consume()
                                break
                            }
                            scrubFraction = (change.position.x / barWidthPx).coerceIn(0f, 1f)
                            val upwardDelta = startY - change.position.y
                            val nowCancel = upwardDelta >= cancelThresholdPx
                            if (nowCancel != isCancelPreview) {
                                isCancelPreview = nowCancel
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }
                            change.consume()
                        }
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(30.dp)
            ) {
                val count = barHeights.size
                val slotW = size.width / count
                val barW = (slotW * 0.56f).coerceIn(2.dp.toPx(), 4.5.dp.toPx())
                val centerY = size.height / 2f
                val activeEdgeX = displayFraction * size.width
                val maxBarH = size.height * 0.92f
                if (style == 0 || style == 2) {
                    val stroke = (if (style == 0) 3.dp else if (isScrubbing) 12.dp else 8.dp).toPx()
                    val start = Offset(stroke / 2, centerY)
                    val end = Offset(size.width - stroke / 2, centerY)
                    val thumb = Offset(activeEdgeX.coerceIn(start.x, end.x), centerY)
                    drawLine(inactiveColor, start, end, stroke, androidx.compose.ui.graphics.StrokeCap.Round)
                    if (displayFraction > 0f) drawLine(if (isCancelPreview) inactiveColor else activeColor,
                        start, thumb, stroke, androidx.compose.ui.graphics.StrokeCap.Round)
                    if (style == 0) drawCircle(activeColor, (if (isScrubbing) 7.dp else 5.dp).toPx(), thumb)
                    return@Canvas
                }

                for (i in 0 until count) {
                    val x = i * slotW + (slotW - barW) / 2f
                    val barCenterX = x + barW / 2f
                    val isPlayed = barCenterX <= activeEdgeX
                    val distToThumb = abs(barCenterX - activeEdgeX)
                    val thumbBoost = if (isScrubbing && distToThumb < slotW * 3f) {
                        1f + (1f - distToThumb / (slotW * 3f)) * 0.25f
                    } else 1f
                    val h = ((if (style == 3) (if (distToThumb <= slotW / 2) (pulse?.value ?: .88f) else .5f) else barHeights[i]) * maxBarH * (if (isPlayed) activeScaleY else 1f) * thumbBoost)
                        .coerceIn(4.dp.toPx(), size.height)
                    val color = when {
                        isCancelPreview && isPlayed -> activeColor.copy(alpha = 0.45f)
                        isPlayed -> activeColor
                        else -> inactiveColor
                    }
                    drawRoundRect(
                        color = color,
                        topLeft = Offset(x, centerY - h / 2f),
                        size = Size(barW, h),
                        cornerRadius = CornerRadius(barW / 2f, barW / 2f)
                    )
                }

                // Crisp indicator cursor while scrubbing
                if (isScrubbing) {
                    drawCircle(
                        color = if (isCancelPreview) Color(0xFF9E9E9E) else activeColor,
                        radius = 5.5.dp.toPx(),
                        center = Offset(activeEdgeX.coerceIn(5.dp.toPx(), size.width - 5.dp.toPx()), centerY)
                    )
                }
            }
        }
    }
}

/**
 * Feature #7 & #8: Unified bottom action sheet for any track (triggered by long press or trailing menu).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TrackActionSheet(
    track: Track,
    isStreamCached: Boolean = false,
    onDismiss: () -> Unit,
    onPlayNow: (() -> Unit)? = null,
    onPlayNext: (() -> Unit)? = null,
    onAddToQueue: (() -> Unit)? = null,
    onAddToPlaylist: (() -> Unit)? = null,
    onStartTrackMix: (() -> Unit)? = null,
    onStartArtistMix: (() -> Unit)? = null,
    onToggleStar: (() -> Unit)? = null,
    onDownloadOffline: (() -> Unit)? = null,
    onDeleteOffline: (() -> Unit)? = null,
    onShowSpecs: (() -> Unit)? = null,
    onRemoveFromPlaylist: (() -> Unit)? = null
) {
    val corners = LocalHeliumCorners.current
    val (pending, cancel) = com.helium.musicplayer.ui.LocalMixAction.current
    var waiting by remember { mutableStateOf(false) }
    androidx.compose.runtime.LaunchedEffect(pending) {
        if (pending != null) waiting = true else if (waiting) onDismiss()
    }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = SaltTheme.colors.subBackground,
        shape = corners.sheetShape
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 26.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header: Cover + Track Info + Cache/Offline status
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                CoverArt(
                    url = track.coverArtUrl,
                    cacheKey = track.coverArtKey?.let { "cover:${track.sourceId}:$it" },
                    contentDescription = track.title,
                    cornerRadius = corners.small + 2.dp,
                    modifier = Modifier.size(52.dp)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = track.title,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = buildString {
                            append(track.artist)
                            if (track.album.isNotBlank()) append(" · ${track.album}")
                        },
                        color = SaltTheme.colors.subText,
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    val metaTag = buildList {
                        track.qualityBadge?.let { add(it) }
                        if (track.isDownloadedOffline) add("已离线下载")
                        else if (isStreamCached) add("已本机缓存")
                    }.joinToString(" · ")
                    if (metaTag.isNotBlank()) {
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = metaTag,
                            color = SaltTheme.colors.highlight,
                            fontSize = 11.sp,
                            maxLines = 1
                        )
                    }
                }
            }

            // Primary 4-column quick actions
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (onPlayNext != null) {
                    SheetActionTile(
                        icon = Icons.Rounded.QueuePlayNext,
                        label = "下一首",
                        onClick = { onDismiss(); onPlayNext() },
                        modifier = Modifier.weight(1f)
                    )
                }
                if (onAddToQueue != null) {
                    SheetActionTile(
                        icon = Icons.AutoMirrored.Rounded.QueueMusic,
                        label = "加队列",
                        onClick = { onDismiss(); onAddToQueue() },
                        modifier = Modifier.weight(1f)
                    )
                }
                if (onToggleStar != null) {
                    SheetActionTile(
                        icon = if (track.isStarred) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                        label = if (track.isStarred) "已收藏" else "收藏",
                        tint = if (track.isStarred) Color(0xFFE53935) else SaltTheme.colors.text,
                        onClick = { onDismiss(); onToggleStar() },
                        modifier = Modifier.weight(1f)
                    )
                }
                if (onAddToPlaylist != null) {
                    SheetActionTile(
                        icon = Icons.AutoMirrored.Rounded.PlaylistAdd,
                        label = "加歌单",
                        onClick = { onDismiss(); onAddToPlaylist() },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Secondary list actions (Mixes, Offline, Specs, Remove)
            val rows = buildList {
                if (onPlayNow != null) {
                    add(SheetActionRowModel(Icons.Rounded.PlayArrow, "立即播放", null, null, onPlayNow))
                }
                if (pending != null) add(SheetActionRowModel(Icons.Rounded.Radio,
                    "生成混音中 · 取消", pending, null, cancel))
                if (pending == null && onStartTrackMix != null) {
                    add(
                        SheetActionRowModel(
                            Icons.Rounded.AutoAwesome,
                            "以这首开混音",
                            "基于当前曲目相似风格即时采样连播",
                            null,
                            onStartTrackMix
                        )
                    )
                }
                if (pending == null && onStartArtistMix != null && track.artist.isNotBlank()) {
                    add(
                        SheetActionRowModel(
                            Icons.Rounded.Radio,
                            "开「${track.artist}」的混音",
                            "以该歌手曲目为主并混入相似作品",
                            null,
                            onStartArtistMix
                        )
                    )
                }
                if (track.sourceType != SourceType.LOCAL) {
                    if (track.isDownloadedOffline && onDeleteOffline != null) {
                        add(
                            SheetActionRowModel(
                                Icons.Rounded.DeleteOutline,
                                "删除本地离线文件",
                                null,
                                Color(0xFFE53935),
                                onDeleteOffline
                            )
                        )
                    } else if (onDownloadOffline != null) {
                        add(
                            SheetActionRowModel(
                                Icons.Rounded.Download,
                                "离线下载到本地",
                                null,
                                null,
                                onDownloadOffline
                            )
                        )
                    }
                }
                if (onShowSpecs != null) {
                    add(SheetActionRowModel(Icons.Rounded.Info, "音频规格详情", null, null, onShowSpecs))
                }
                if (onRemoveFromPlaylist != null) {
                    add(
                        SheetActionRowModel(
                            Icons.Rounded.DeleteOutline,
                            "从当前歌单移除",
                            null,
                            Color(0xFFE53935),
                            onRemoveFromPlaylist
                        )
                    )
                }
            }
            if (rows.isNotEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(corners.cardShape)
                        .background(SaltTheme.colors.background)
                ) {
                    rows.forEachIndexed { idx, row ->
                        if (idx > 0) ItemDivider(startIndent = 46.dp)
                        val fg = row.tint ?: SaltTheme.colors.text
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    if (row.action !== onStartTrackMix && row.action !== onStartArtistMix) onDismiss()
                                    row.action()
                                }
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = row.icon,
                                contentDescription = null,
                                tint = fg,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(text = row.title, color = fg, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                                if (!row.subtitle.isNullOrBlank()) {
                                    Text(text = row.subtitle, color = SaltTheme.colors.subText, fontSize = 11.sp)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private data class SheetActionRowModel(
    val icon: ImageVector,
    val title: String,
    val subtitle: String?,
    val tint: Color?,
    val action: () -> Unit
)

@Composable
private fun SheetActionTile(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color = SaltTheme.colors.text
) {
    val corners = LocalHeliumCorners.current
    Column(
        modifier = modifier
            .bouncyClickable(onClick = onClick)
            .clip(corners.cardShape)
            .background(SaltTheme.colors.background)
            .padding(vertical = 12.dp, horizontal = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = tint,
            modifier = Modifier.size(21.dp)
        )
        Text(
            text = label,
            color = tint,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1
        )
    }
}
