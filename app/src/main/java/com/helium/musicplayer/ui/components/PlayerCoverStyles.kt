package com.helium.musicplayer.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.RadioButtonChecked
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.runtime.Composable
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.runtime.withFrameNanos
import com.helium.musicplayer.ui.theme.LocalHeliumCorners
import com.helium.musicplayer.data.LyricAppearance
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.helium.musicplayer.core.model.LyricLine
import com.helium.musicplayer.core.model.PlayerCoverStyle
import com.helium.musicplayer.core.model.Track
import com.moriafly.salt.ui.SaltTheme
import com.moriafly.salt.ui.Text

val PLAYBACK_SPEED_PRESETS = listOf(0.5f, 0.75f, 1.0f, 1.25f, 1.5f)

fun formatSpeedLabel(speed: Float): String {
    return when {
        kotlin.math.abs(speed - 1.0f) < 0.01f -> "1.0x"
        kotlin.math.abs(speed - 0.5f) < 0.01f -> "0.5x"
        kotlin.math.abs(speed - 0.75f) < 0.01f -> "0.75x"
        kotlin.math.abs(speed - 1.25f) < 0.01f -> "1.25x"
        kotlin.math.abs(speed - 1.5f) < 0.01f -> "1.5x"
        else -> "${"%.2f".format(speed)}x"
    }
}

const val LYRIC_BILINGUAL_BOTH = 0
const val LYRIC_BILINGUAL_ORIGINAL_ONLY = 1
const val LYRIC_BILINGUAL_TRANSLATION_ONLY = 2

fun LyricLine.primaryTextForMode(bilingualMode: Int): String = when (bilingualMode) {
    LYRIC_BILINGUAL_TRANSLATION_ONLY -> secondaryText?.takeIf { it.isNotBlank() } ?: text
    else -> text
}

fun LyricLine.secondaryTextForMode(bilingualMode: Int): String? = when (bilingualMode) {
    LYRIC_BILINGUAL_BOTH -> secondaryText?.takeIf { it.isNotBlank() }
    else -> null
}

@Composable
fun StyledCoverArtView(
    appearance: LyricAppearance, left: Boolean, seek: (Long) -> Unit,
    style: PlayerCoverStyle,
    track: Track,
    isPlaying: Boolean,
    coverScale: Float,
    syncedLines: List<LyricLine>,
    positionMs: Long,
    positionMsProvider: () -> Long = { positionMs },
    durationMs: Long = track.durationMs,
    lyricOffsetMs: Long,
    bilingualMode: Int = LYRIC_BILINGUAL_BOTH,
    accentColor: Color,
    textColor: Color,
    subTextColor: Color,
    onTapCover: () -> Unit,
    modifier: Modifier = Modifier
) {
    when (style) {
        PlayerCoverStyle.MINIMAL, PlayerCoverStyle.CLASSIC -> {
            Box(
                modifier = modifier
                    .fillMaxWidth(if (style == PlayerCoverStyle.MINIMAL) 0.82f else 0.96f)
                    .aspectRatio(1f)
                    .graphicsLayer {
                        scaleX = coverScale
                        scaleY = coverScale
                    }
                    .shadow(if (isPlaying) 20.dp else 8.dp, LocalHeliumCorners.current.cardShape)
                    .clickable(onClick = onTapCover)
            ) {
                CoverArt(
                    url = track.coverArtUrl,
                    cacheKey = track.coverArtKey?.let { "cover:${track.sourceId}:$it" },
                    contentDescription = track.title,
                    cornerRadius = LocalHeliumCorners.current.medium,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }

        PlayerCoverStyle.VINYL -> {
            VinylCoverView(
                progress = (positionMs.toFloat() / track.durationMs.coerceAtLeast(1L)).coerceIn(0f, 1f),
                track = track,
                isPlaying = isPlaying,
                accentColor = accentColor,
                onTapCover = onTapCover,
                modifier = modifier
            )
        }

        PlayerCoverStyle.IMMERSIVE -> {
            ImmersiveCoverView(
                track = track,
                isPlaying = isPlaying,
                coverScale = coverScale,
                syncedLines = syncedLines,
                positionMsProvider = positionMsProvider,
                durationMs = durationMs,
                lyricOffsetMs = lyricOffsetMs,
                bilingualMode = bilingualMode,
                onTapCover = onTapCover,
                modifier = modifier
            )
        }

        PlayerCoverStyle.CD_CASE -> {
            CdJewelCaseCoverView(
                track = track,
                isPlaying = isPlaying,
                accentColor = accentColor,
                onTapCover = onTapCover,
                modifier = modifier
            )
        }

        PlayerCoverStyle.LYRICS_FIRST -> {
            LyricsFirstStageCard(
                appearance, left, seek,
                track = track,
                syncedLines = syncedLines,
                positionMsProvider = positionMsProvider,
                durationMs = durationMs,
                lyricOffsetMs = lyricOffsetMs,
                bilingualMode = bilingualMode,
                textColor = textColor,
                subTextColor = subTextColor,
                accentColor = accentColor,
                onTapCover = onTapCover,
                modifier = modifier
            )
        }
    }
}

@Composable
private fun rememberDiscRotation(playing: Boolean, seconds: Float): androidx.compose.runtime.State<Float> {
    val angle = remember { androidx.compose.runtime.mutableFloatStateOf(0f) }
    val speed = remember { androidx.compose.runtime.mutableFloatStateOf(0f) }
    val reduced = com.helium.musicplayer.ui.theme.rememberReducedMotionEnabled()
    LaunchedEffect(playing, reduced, seconds) {
        if (reduced) { speed.floatValue = 0f; return@LaunchedEffect }
        var previous = withFrameNanos { it }
        while (playing || speed.floatValue > 0f) {
            withFrameNanos { now ->
                val dt = ((now - previous) / 1_000_000_000f).coerceIn(0f, 0.08f)
                previous = now
                speed.floatValue = (speed.floatValue + dt * if (playing) 2f else -1.6f).coerceIn(0f, 1f)
                angle.floatValue = (angle.floatValue + dt * speed.floatValue * 360f / seconds) % 360f
            }
        }
    }
    return angle
}

@Composable
private fun VinylCoverView(
    progress: Float,
    track: Track,
    isPlaying: Boolean,
    accentColor: Color,
    onTapCover: () -> Unit,
    modifier: Modifier = Modifier
) {
    val reducedMotion = com.helium.musicplayer.ui.theme.rememberReducedMotionEnabled()
    val rotation = rememberDiscRotation(isPlaying, 22f)
    val tonearmAngle by animateFloatAsState(
        targetValue = if (isPlaying) 16f + progress * 16f else -12f,
        animationSpec = if (reducedMotion) tween(0) else tween(480),
        label = "tonearmAngle"
    )

    Box(
        modifier = modifier
            .fillMaxWidth(0.90f)
            .aspectRatio(1f)
            .clickable(onClick = onTapCover),
        contentAlignment = Alignment.Center
    ) {
        // Spinning Vinyl Disc
        Box(
            modifier = Modifier
                .fillMaxSize(0.92f)
                .graphicsLayer { rotationZ = rotation.value }
                .shadow(18.dp, CircleShape)
                .clip(CircleShape)
                .background(Color(0xFF141518)),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val radius = size.minDimension / 2f
                val center = Offset(size.width / 2f, size.height / 2f)

                // Subtle outer rim & metallic sheen sweep
                drawCircle(
                    brush = Brush.sweepGradient(
                        colors = listOf(
                            Color(0xFF191B20),
                            Color(0xFF2E323A),
                            Color(0xFF141518),
                            Color(0xFF282B33),
                            Color(0xFF191B20)
                        ),
                        center = center
                    ),
                    radius = radius,
                    center = center
                )

                // Concentric micro-grooves
                val grooveRatios = listOf(0.94f, 0.89f, 0.84f, 0.79f, 0.74f, 0.69f, 0.64f)
                grooveRatios.forEachIndexed { idx, ratio ->
                    drawCircle(
                        color = if (idx % 2 == 0) Color.White.copy(alpha = 0.06f) else Color.Black.copy(alpha = 0.35f),
                        radius = radius * ratio,
                        center = center,
                        style = Stroke(width = 1.dp.toPx())
                    )
                }

                // Accent thin ring around label
                drawCircle(
                    color = accentColor.copy(alpha = 0.45f),
                    radius = radius * 0.56f,
                    center = center,
                    style = Stroke(width = 1.5.dp.toPx())
                )
            }

            // Center album art label
            CoverArt(
                url = track.coverArtUrl,
                cacheKey = track.coverArtKey?.let { "cover:${track.sourceId}:$it" },
                contentDescription = track.title,
                cornerRadius = 180.dp,
                modifier = Modifier
                    .fillMaxSize(0.55f)
                    .clip(CircleShape)
            )

            // Center spindle hole
            Box(
                modifier = Modifier
                    .size(16.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF111215))
                    .border(2.dp, Color(0xFFB8BCC6), CircleShape)
            )
        }

        // Animated Metallic Tonearm (top-right pivot)
        Canvas(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .size(width = 88.dp, height = 152.dp)
                .offset(x = 4.dp, y = (-6).dp)
                .graphicsLayer {
                    transformOrigin = TransformOrigin(0.78f, 0.14f)
                    rotationZ = tonearmAngle
                }
        ) {
            val pivot = Offset(size.width * 0.78f, size.height * 0.14f)
            val elbow = Offset(size.width * 0.64f, size.height * 0.68f)
            val head = Offset(size.width * 0.36f, size.height * 0.86f)

            val metal = Brush.radialGradient(listOf(Color.White, Color(0xFF818A98), Color(0xFF292F38)), pivot, 16.dp.toPx())
            drawLine(Color.Black.copy(alpha = 0.28f), pivot, elbow + Offset(3f, 4f), 6.dp.toPx(), StrokeCap.Round)
            drawLine(Color.Black.copy(alpha = 0.28f), elbow, head + Offset(3f, 4f), 6.dp.toPx(), StrokeCap.Round)
            // Pivot base
            drawCircle(brush = metal, radius = 15.dp.toPx(), center = pivot)
            drawCircle(color = Color(0xFFD6DAE2), radius = 7.dp.toPx(), center = pivot)
            // Arm shaft
            drawLine(
                color = Color(0xFFD0D4DC),
                start = pivot,
                end = elbow,
                strokeWidth = 4.dp.toPx(),
                cap = StrokeCap.Round
            )
            drawLine(
                color = Color(0xFFC4C8D0),
                start = elbow,
                end = head,
                strokeWidth = 4.dp.toPx(),
                cap = StrokeCap.Round
            )
            // Cartridge headshell
            drawLine(
                color = Color(0xFF23262C),
                start = Offset(head.x + 8.dp.toPx(), head.y - 5.dp.toPx()),
                end = Offset(head.x - 6.dp.toPx(), head.y + 4.dp.toPx()),
                strokeWidth = 8.dp.toPx(),
                cap = StrokeCap.Butt
            )
        }
    }
}

@Composable
private fun ImmersiveCoverView(
    track: Track,
    isPlaying: Boolean,
    coverScale: Float,
    syncedLines: List<LyricLine>,
    positionMsProvider: () -> Long,
    durationMs: Long,
    lyricOffsetMs: Long,
    bilingualMode: Int = LYRIC_BILINGUAL_BOTH,
    onTapCover: () -> Unit,
    modifier: Modifier = Modifier
) {
    val activeIdx by remember(syncedLines, lyricOffsetMs) {
        androidx.compose.runtime.derivedStateOf {
            if (syncedLines.isEmpty()) -1
            else {
                val adj = positionMsProvider() + lyricOffsetMs
                syncedLines.indexOfLast { it.timestampMs <= adj + 120L }
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxWidth(0.95f)
            .aspectRatio(0.92f)
            .graphicsLayer {
                val subtle = 0.96f + (coverScale - 0.88f) * 0.33f
                scaleX = subtle.coerceIn(0.95f, 1.0f)
                scaleY = subtle.coerceIn(0.95f, 1.0f)
            }
            .shadow(if (isPlaying) 22.dp else 10.dp, LocalHeliumCorners.current.cardShape)
            .clip(LocalHeliumCorners.current.cardShape)
            .clickable(onClick = onTapCover)
    ) {
        CoverArt(
            url = track.coverArtUrl,
            cacheKey = track.coverArtKey?.let { "cover:${track.sourceId}:$it" },
            contentDescription = track.title,
            cornerRadius = LocalHeliumCorners.current.medium,
            modifier = Modifier.fillMaxSize()
        )
        // Rich bottom gradient vignette for legible floating mini-lyrics
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.46f)
                .align(Alignment.BottomCenter)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.Transparent,
                            Color.Black.copy(alpha = 0.55f),
                            Color.Black.copy(alpha = 0.86f)
                        )
                    )
                )
        )
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (activeIdx >= 0 && syncedLines.isNotEmpty()) {
                val cur = syncedLines[activeIdx]
                val next = syncedLines.getOrNull(activeIdx + 1)
                KaraokeLyricText(
                    text = cur.primaryTextForMode(bilingualMode),
                    progressProvider = {
                        computeLyricLineProgress(
                            line = cur,
                            nextTimestampMs = next?.timestampMs,
                            durationMs = durationMs,
                            lyricTimeMs = positionMsProvider() + lyricOffsetMs
                        )
                    },
                    filledColor = Color.White,
                    unfilledColor = Color.White.copy(alpha = 0.48f),
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Start,
                    maxLines = 2
                )
                val secondLine = cur.secondaryTextForMode(bilingualMode)
                    ?: next?.primaryTextForMode(bilingualMode)
                if (!secondLine.isNullOrBlank()) {
                    Text(
                        text = secondLine,
                        color = Color.White.copy(alpha = 0.72f),
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            } else {
                Text(
                    text = track.album.ifBlank { track.artist },
                    color = Color.White.copy(alpha = 0.82f),
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun CdJewelCaseCoverView(
    track: Track,
    isPlaying: Boolean,
    accentColor: Color,
    onTapCover: () -> Unit,
    modifier: Modifier = Modifier
) {
    val discRotation = rememberDiscRotation(isPlaying, 16f)
    val reduced = com.helium.musicplayer.ui.theme.rememberReducedMotionEnabled()
    val peek = remember(track.id) { Animatable(if (reduced) 1f else 0f) }
    LaunchedEffect(track.id, reduced, isPlaying) {
        peek.animateTo(if (isPlaying) 1f else 0.64f, tween(if (reduced) 0 else 540))
    }
    BoxWithConstraints(
        modifier = modifier.fillMaxWidth(0.96f).aspectRatio(1.42f).clickable(onClick = onTapCover),
        contentAlignment = Alignment.CenterStart
    ) {
        val side = maxWidth * 0.685f
        val extension = maxWidth * 0.26f * peek.value
        val inset = (maxWidth - side * 1.07f - extension) / 2f
        // Spinning metallic CD peeking out of the right side of the jewel case
        Box(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .offset(x = inset + side * 0.1f + extension)
                .size(side * 0.97f)
                .graphicsLayer { rotationZ = discRotation.value }
                .shadow(12.dp, CircleShape)
                .clip(CircleShape)
                .background(Color(0xFFD8DCE4)),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val r = size.minDimension / 2f
                val c = Offset(size.width / 2f, size.height / 2f)
                drawCircle(
                    brush = Brush.sweepGradient(
                        colors = listOf(
                            Color(0xFFE6EAF2),
                            Color(0xFFB5C4E0),
                            Color(0xFFF3ECE2),
                            Color(0xFFC0D4D8),
                            Color(0xFFE6EAF2)
                        ),
                        center = c
                    ),
                    radius = r,
                    center = c
                )
                drawCircle(
                    color = accentColor.copy(alpha = 0.25f),
                    radius = r * 0.62f,
                    center = c,
                    style = Stroke(width = 1.5.dp.toPx())
                )
                drawCircle(
                    color = Color(0xFF9EA4B0),
                    radius = r * 0.26f,
                    center = c
                )
                drawCircle(
                    color = Color(0xFF181A1F),
                    radius = r * 0.14f,
                    center = c
                )
            }
        }

        // Physical Jewel Case body (left clear ribbed spine + crisp square art)
        Row(
            modifier = Modifier
                .offset(x = inset).size(width = side * 1.07f, height = side)
                .shadow(18.dp, LocalHeliumCorners.current.smallShape)
                .clip(LocalHeliumCorners.current.smallShape)
                .background(Color(0xFF1C1E24))
                .border(1.dp, Color.White.copy(alpha = 0.22f), LocalHeliumCorners.current.smallShape)
        ) {
            // Clear plastic ribbed spine
            Box(
                modifier = Modifier
                    .width(side * 0.07f)
                    .fillMaxHeight()
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                Color.White.copy(alpha = 0.24f),
                                Color.White.copy(alpha = 0.08f),
                                Color.Black.copy(alpha = 0.35f)
                            )
                        )
                    )
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val step = 6.dp.toPx()
                    var y = step
                    while (y < size.height) {
                        drawLine(
                            color = Color.White.copy(alpha = 0.14f),
                            start = Offset(2.dp.toPx(), y),
                            end = Offset(size.width - 2.dp.toPx(), y),
                            strokeWidth = 1.dp.toPx()
                        )
                        y += step
                    }
                }
            }
            CoverArt(
                url = track.coverArtUrl,
                cacheKey = track.coverArtKey?.let { "cover:${track.sourceId}:$it" },
                contentDescription = track.title,
                cornerRadius = 0.dp,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            )
        }
    }
}

@Composable
private fun LyricsFirstStageCard(
    appearance: LyricAppearance, left: Boolean, seek: (Long) -> Unit,
    track: Track, syncedLines: List<LyricLine>, positionMsProvider: () -> Long, durationMs: Long, lyricOffsetMs: Long,
    bilingualMode: Int = LYRIC_BILINGUAL_BOTH,
    textColor: Color, subTextColor: Color, accentColor: Color,
    onTapCover: () -> Unit, modifier: Modifier = Modifier
) {
    val active by remember(syncedLines, lyricOffsetMs) {
        androidx.compose.runtime.derivedStateOf {
            if (syncedLines.isEmpty()) -1
            else {
                val now = positionMsProvider() + lyricOffsetMs
                syncedLines.indexOfLast { it.timestampMs <= now + 120L }
            }
        }
    }
    BoxWithConstraints(modifier.fillMaxSize().padding(horizontal = 12.dp)) {
        val scale = androidx.compose.ui.platform.LocalDensity.current.fontScale
        val rowHeight = (appearance.size + 3) * 1.35f * scale + appearance.gap
        val half = ((maxHeight.value - 68 - rowHeight) / rowHeight / 2).toInt().coerceIn(0, 4)
        Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.Center,
            horizontalAlignment = if (left) Alignment.Start else Alignment.CenterHorizontally) {
            CoverArt(track.coverArtUrl, "查看完整歌词", Modifier.size(54.dp).clickable(onClick = onTapCover),
                track.coverArtKey?.let { "cover:${track.sourceId}:$it" }, LocalHeliumCorners.current.medium)
            Spacer(Modifier.height(14.dp))
            if (syncedLines.isEmpty()) {
                Text("暂无同步歌词 · 点击查看歌词选项", color = subTextColor, modifier = Modifier.clickable(onClick = onTapCover))
            } else {
                val center = active.coerceAtLeast(0)
                val align = if (left) TextAlign.Start else TextAlign.Center
                for (i in center - half..center + half) {
                    val line = syncedLines.getOrNull(i)
                    val row = Modifier.fillMaxWidth().height(rowHeight.dp)
                    if (line == null) Spacer(row) else Box(row.clickable {
                        seek((line.timestampMs - lyricOffsetMs).coerceAtLeast(0L))
                    }, contentAlignment = if (left) Alignment.CenterStart else Alignment.Center) {
                        if (i == active) {
                            val nextTs = syncedLines.getOrNull(i + 1)?.timestampMs
                            KaraokeLyricText(
                                text = line.primaryTextForMode(bilingualMode),
                                progressProvider = {
                                    computeLyricLineProgress(
                                        line = line,
                                        nextTimestampMs = nextTs,
                                        durationMs = durationMs,
                                        lyricTimeMs = positionMsProvider() + lyricOffsetMs
                                    )
                                },
                                filledColor = accentColor,
                                unfilledColor = textColor.copy(alpha = 0.70f),
                                fontSize = (appearance.size + 3).sp,
                                fontWeight = if (appearance.bold) FontWeight.Bold else FontWeight.Medium,
                                textAlign = align,
                                maxLines = 1
                            )
                        } else Text(line.primaryTextForMode(bilingualMode), fontSize = appearance.size.sp, textAlign = align, maxLines = 1,
                            overflow = TextOverflow.Ellipsis, color = textColor.copy(alpha = if (kotlin.math.abs(center - i) <= 1) 0.76f else 0.48f))
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CoverStylePickerSheet(
    currentStyle: PlayerCoverStyle,
    onSelectStyle: (PlayerCoverStyle) -> Unit,
    onOpenCoverPicker: (() -> Unit)? = null,
    onOpenLyricsPicker: (() -> Unit)? = null,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = SaltTheme.colors.subBackground,
        shape = RoundedCornerShape(topStart = 10.dp, topEnd = 10.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 26.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "播放页封面样式",
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "实时生效并自动记住你的偏好",
                color = SaltTheme.colors.subText,
                fontSize = 12.sp
            )
            Spacer(modifier = Modifier.height(4.dp))
            PlayerCoverStyle.entries.forEach { style ->
                val selected = style == currentStyle
                val icon = when (style) {
                    PlayerCoverStyle.MINIMAL, PlayerCoverStyle.CLASSIC -> Icons.Rounded.Image
                    PlayerCoverStyle.VINYL -> Icons.Rounded.RadioButtonChecked
                    PlayerCoverStyle.IMMERSIVE -> Icons.Rounded.Fullscreen
                    PlayerCoverStyle.CD_CASE -> Icons.Rounded.Album
                    PlayerCoverStyle.LYRICS_FIRST -> Icons.Rounded.Lyrics
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(LocalHeliumCorners.current.cardShape)
                        .background(
                            if (selected) SaltTheme.colors.highlight.copy(alpha = 0.14f)
                            else SaltTheme.colors.background
                        )
                        .border(
                            width = if (selected) 1.dp else Dp.Hairline,
                            color = if (selected) SaltTheme.colors.highlight else SaltTheme.colors.stroke,
                            shape = LocalHeliumCorners.current.cardShape
                        )
                        .clickable {
                            onSelectStyle(style)
                            onDismiss()
                        }
                        .padding(horizontal = 12.dp, vertical = 11.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = if (selected) SaltTheme.colors.highlight else SaltTheme.colors.subText,
                        modifier = Modifier.size(20.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = style.label,
                            fontSize = 14.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            color = if (selected) SaltTheme.colors.highlight else SaltTheme.colors.text
                        )
                        Text(
                            text = style.subtitle,
                            fontSize = 11.sp,
                            color = SaltTheme.colors.subText
                        )
                    }
                    if (selected) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = null,
                            tint = SaltTheme.colors.highlight,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            if (onOpenCoverPicker != null || onOpenLyricsPicker != null) {
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (onOpenCoverPicker != null) {
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .clip(LocalHeliumCorners.current.cardShape)
                                .background(SaltTheme.colors.background)
                                .border(Dp.Hairline, SaltTheme.colors.stroke, LocalHeliumCorners.current.cardShape)
                                .clickable {
                                    onDismiss()
                                    onOpenCoverPicker()
                                }
                                .padding(vertical = 10.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Image,
                                contentDescription = null,
                                tint = SaltTheme.colors.highlight,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("更换封面", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                    if (onOpenLyricsPicker != null) {
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .clip(LocalHeliumCorners.current.cardShape)
                                .background(SaltTheme.colors.background)
                                .border(Dp.Hairline, SaltTheme.colors.stroke, LocalHeliumCorners.current.cardShape)
                                .clickable {
                                    onDismiss()
                                    onOpenLyricsPicker()
                                }
                                .padding(vertical = 10.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Lyrics,
                                contentDescription = null,
                                tint = SaltTheme.colors.highlight,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("更换歌词", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlaybackSpeedSheet(
    currentSpeed: Float,
    onSelectSpeed: (Float) -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = SaltTheme.colors.subBackground,
        shape = RoundedCornerShape(topStart = 10.dp, topEnd = 10.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 26.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Speed,
                    contentDescription = null,
                    tint = SaltTheme.colors.highlight,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = "倍速播放（当前 ${formatSpeedLabel(currentSpeed)}）",
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            Text(
                text = "适合练耳扒谱、播客或慢速跟唱，切换后实时生效",
                color = SaltTheme.colors.subText,
                fontSize = 12.sp
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                PLAYBACK_SPEED_PRESETS.forEach { preset ->
                    val selected = kotlin.math.abs(currentSpeed - preset) < 0.02f
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(LocalHeliumCorners.current.smallShape)
                            .background(
                                if (selected) SaltTheme.colors.highlight
                                else SaltTheme.colors.background
                            )
                            .border(
                                width = Dp.Hairline,
                                color = if (selected) SaltTheme.colors.highlight else SaltTheme.colors.stroke,
                                shape = LocalHeliumCorners.current.smallShape
                            )
                            .clickable {
                                onSelectSpeed(preset)
                                onDismiss()
                            }
                            .padding(vertical = 12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = formatSpeedLabel(preset),
                            color = if (selected) SaltTheme.colors.onHighlight else SaltTheme.colors.text,
                            fontSize = 13.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                        )
                        if (kotlin.math.abs(preset - 1.0f) < 0.01f) {
                            Text(
                                text = "原速",
                                color = if (selected) SaltTheme.colors.onHighlight.copy(alpha = 0.85f) else SaltTheme.colors.subText,
                                fontSize = 10.sp
                            )
                        }
                    }
                }
            }
        }
    }
}
