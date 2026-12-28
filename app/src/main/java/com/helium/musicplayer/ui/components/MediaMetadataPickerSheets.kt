package com.helium.musicplayer.ui.components

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.helium.musicplayer.core.model.Track
import com.helium.musicplayer.data.metadata.CoverCandidate
import com.helium.musicplayer.data.metadata.LyricsCandidate
import com.moriafly.salt.ui.Button
import com.moriafly.salt.ui.ButtonType
import com.moriafly.salt.ui.ItemDivider
import com.moriafly.salt.ui.ItemEdit
import com.moriafly.salt.ui.SaltTheme
import com.moriafly.salt.ui.Text
import com.moriafly.salt.ui.UnstableSaltUiApi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.nio.charset.Charset
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.text.TextLayoutResult
import com.helium.musicplayer.core.model.LyricLine

/**
 * Vsync-locked real-time playback position clock.
 *
 * Advances smoothly at display refresh rate (60/90/120Hz) using [withFrameNanos] anchored
 * to Media3's latest [positionMs] and [playbackSpeed], immediately halts when paused or
 * buffering, and resyncs instantaneously on seek, speed change, or track switch.
 *
 * Read `.value` inside a draw phase (`drawWithContent`) or `derivedStateOf` to avoid
 * recomposing parent screens on every frame.
 */
@Composable
fun rememberSmoothPlaybackPositionMs(
    positionMs: Long,
    isPlaying: Boolean,
    isBuffering: Boolean,
    playbackSpeed: Float,
    durationMs: Long,
    trackKey: Any?
): State<Long> {
    val smoothPos = remember(trackKey) { mutableLongStateOf(positionMs) }

    LaunchedEffect(trackKey, positionMs, isPlaying, isBuffering, playbackSpeed, durationMs) {
        val clampedBase = if (durationMs > 0L) positionMs.coerceIn(0L, durationMs) else positionMs.coerceAtLeast(0L)
        smoothPos.longValue = clampedBase
        if (!isPlaying || isBuffering) return@LaunchedEffect

        val safeSpeed = playbackSpeed.coerceIn(0.25f, 3.0f).toDouble()
        var anchorNanos = 0L
        while (true) {
            withFrameNanos { frameNanos ->
                if (anchorNanos == 0L) {
                    anchorNanos = frameNanos
                }
                val elapsedMs = ((frameNanos - anchorNanos) / 1_000_000.0 * safeSpeed).toLong()
                val next = clampedBase + elapsedMs
                smoothPos.longValue = if (durationMs > 0L) next.coerceIn(0L, durationMs) else next.coerceAtLeast(0L)
            }
        }
    }
    return smoothPos
}

/**
 * Computes normalized karaoke progress in `[0f, 1f]` for [line] at [lyricTimeMs].
 * Uses real word-level timestamps (`LyricLine.words`) when available, and falls back to
 * smooth line-duration estimation for standard LRC files.
 */
fun computeLyricLineProgress(
    line: LyricLine,
    nextTimestampMs: Long?,
    durationMs: Long,
    lyricTimeMs: Long
): Float {
    val words = line.words
    if (words.isNotEmpty() && line.text.isNotEmpty()) {
        val totalChars = words.sumOf { it.text.length }.coerceAtLeast(1)
        var consumedChars = 0
        for (i in words.indices) {
            val w = words[i]
            val wStart = w.startMs
            val wEnd = (words.getOrNull(i + 1)?.startMs?.takeIf { it > wStart } ?: w.endMs)
                .coerceAtLeast(wStart + 40L)
            if (lyricTimeMs < wStart) {
                return (consumedChars.toFloat() / totalChars).coerceIn(0f, 1f)
            }
            if (lyricTimeMs <= wEnd) {
                val frac = ((lyricTimeMs - wStart).toFloat() / (wEnd - wStart)).coerceIn(0f, 1f)
                return ((consumedChars + w.text.length * frac) / totalChars).coerceIn(0f, 1f)
            }
            consumedChars += w.text.length
        }
        return 1f
    }

    val startMs = line.timestampMs
    val fallbackEnd = durationMs.takeIf { it > startMs } ?: (startMs + 4200L)
    val endMs = nextTimestampMs?.takeIf { it > startMs } ?: fallbackEnd
    val spanMs = (endMs - startMs).coerceIn(300L, 15_000L)
    return ((lyricTimeMs - startMs).toFloat() / spanMs.toFloat()).coerceIn(0f, 1f)
}

/**
 * Smooth frame-synced karaoke lyric text renderer.
 *
 * Reads [progressProvider] inside `drawWithContent` so per-frame animation requires zero
 * Compose recomposition, and lights up wrapped multi-line lyrics sequentially in reading
 * order (line by line, left to right) with a soft feathered gradient edge.
 */
@Composable
fun KaraokeLyricText(
    text: String,
    progressProvider: () -> Float,
    filledColor: Color,
    unfilledColor: Color,
    fontSize: TextUnit,
    fontWeight: FontWeight = FontWeight.Bold,
    textAlign: TextAlign = TextAlign.Center,
    maxLines: Int = Int.MAX_VALUE,
    modifier: Modifier = Modifier
) {
    var layoutResult by remember(text, fontSize, fontWeight, textAlign, maxLines) {
        mutableStateOf<TextLayoutResult?>(null)
    }

    Text(
        text = text,
        color = Color.White,
        fontSize = fontSize,
        fontWeight = fontWeight,
        textAlign = textAlign,
        maxLines = maxLines,
        overflow = TextOverflow.Ellipsis,
        onTextLayout = { layoutResult = it },
        modifier = modifier
            .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
            .drawWithContent {
                drawContent()
                val clamped = progressProvider().coerceIn(0f, 1f)
                val layout = layoutResult
                if (layout == null || layout.lineCount <= 1) {
                    val lineLeft = layout?.getLineLeft(0) ?: 0f
                    val lineRight = layout?.getLineRight(0) ?: size.width
                    val lineWidth = (lineRight - lineLeft).coerceAtLeast(1f)
                    val brush = when {
                        clamped <= 0.0005f -> Brush.horizontalGradient(listOf(unfilledColor, unfilledColor))
                        clamped >= 0.9995f -> Brush.horizontalGradient(listOf(filledColor, filledColor))
                        else -> {
                            val featherPx = (lineWidth * 0.09f).coerceIn(10f, 44f)
                            val sweepX = lineLeft + lineWidth * clamped
                            val startX = (sweepX - featherPx * 0.45f).coerceAtLeast(0f)
                            val endX = (sweepX + featherPx * 0.75f).coerceAtLeast(startX + 1f)
                            Brush.horizontalGradient(
                                colors = listOf(filledColor, unfilledColor),
                                startX = startX,
                                endX = endX
                            )
                        }
                    }
                    drawRect(brush = brush, blendMode = BlendMode.SrcIn)
                } else {
                    // Multi-line reading-order sweep weighted by each visual line's rendered width
                    val lineCount = layout.lineCount
                    val lineWidths = FloatArray(lineCount) { idx ->
                        (layout.getLineRight(idx) - layout.getLineLeft(idx)).coerceAtLeast(1f)
                    }
                    val totalWidth = lineWidths.sum().coerceAtLeast(1f)
                    val targetDistance = totalWidth * clamped
                    var accumulated = 0f

                    for (idx in 0 until lineCount) {
                        val top = layout.getLineTop(idx)
                        val bottom = layout.getLineBottom(idx)
                        val rectHeight = (bottom - top).coerceAtLeast(1f)
                        val left = layout.getLineLeft(idx)
                        val right = layout.getLineRight(idx)
                        val width = lineWidths[idx]

                        val lineProgress = ((targetDistance - accumulated) / width).coerceIn(0f, 1f)
                        accumulated += width

                        when {
                            lineProgress <= 0.0005f -> {
                                drawRect(
                                    color = unfilledColor,
                                    topLeft = Offset(0f, top),
                                    size = Size(size.width, rectHeight),
                                    blendMode = BlendMode.SrcIn
                                )
                            }
                            lineProgress >= 0.9995f -> {
                                drawRect(
                                    color = filledColor,
                                    topLeft = Offset(0f, top),
                                    size = Size(size.width, rectHeight),
                                    blendMode = BlendMode.SrcIn
                                )
                            }
                            else -> {
                                val featherPx = (width * 0.11f).coerceIn(10f, 44f)
                                val sweepX = left + width * lineProgress
                                val startX = (sweepX - featherPx * 0.45f).coerceAtLeast(0f)
                                val endX = (sweepX + featherPx * 0.75f).coerceAtLeast(startX + 1f)
                                drawRect(
                                    brush = Brush.horizontalGradient(
                                        colors = listOf(filledColor, unfilledColor),
                                        startX = startX,
                                        endX = endX
                                    ),
                                    topLeft = Offset(0f, top),
                                    size = Size(size.width, rectHeight),
                                    blendMode = BlendMode.SrcIn
                                )
                            }
                        }
                    }
                }
            }
    )
}

@Composable
fun KaraokeLyricText(
    text: String,
    progress: Float,
    filledColor: Color,
    unfilledColor: Color,
    fontSize: TextUnit,
    fontWeight: FontWeight = FontWeight.Bold,
    textAlign: TextAlign = TextAlign.Center,
    maxLines: Int = Int.MAX_VALUE,
    modifier: Modifier = Modifier
) {
    KaraokeLyricText(
        text = text,
        progressProvider = { progress },
        filledColor = filledColor,
        unfilledColor = unfilledColor,
        fontSize = fontSize,
        fontWeight = fontWeight,
        textAlign = textAlign,
        maxLines = maxLines,
        modifier = modifier
    )
}

@OptIn(ExperimentalMaterial3Api::class, UnstableSaltUiApi::class)
@Composable
fun CoverPickerSheet(
    track: Track,
    apiEnabled: Boolean,
    onSearchCovers: suspend (title: String, artist: String) -> List<CoverCandidate>,
    onSelectCover: (coverUrl: String, sourceName: String) -> Unit,
    albumCount: Int = 0,
    onAlbumCover: (String,String) -> Unit = { _,_ -> },
    restoreCover: (() -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var titleQuery by remember(track.id) { mutableStateOf(track.title) }
    var artistQuery by remember(track.id) {
        mutableStateOf(
            track.artist.takeUnless { it == "未知艺术家" || it.equals("Unknown Artist", true) }.orEmpty()
        )
    }
    var candidates by remember(track.id) { mutableStateOf<List<CoverCandidate>>(emptyList()) }
    var isSearching by remember { mutableStateOf(false) }
    var statusText by remember { mutableStateOf<String?>(null) }

    var preview by remember(track.id) { mutableStateOf<CoverCandidate?>(null) }
    var filter by remember(candidates) { mutableStateOf<String?>(null) }
    preview?.let { item ->
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { preview = null },
            containerColor = SaltTheme.colors.subBackground,
            titleContentColor = SaltTheme.colors.text,
            textContentColor = SaltTheme.colors.text,
            shape = com.helium.musicplayer.ui.theme.LocalHeliumCorners.current.cardShape,
            title = {
                Text(
                    text = item.title,
                    color = SaltTheme.colors.text,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    CoverArt(
                        url = item.url,
                        contentDescription = item.title,
                        cornerRadius = 8.dp,
                        modifier = Modifier.fillMaxWidth().aspectRatio(1f)
                    )
                    Text(
                        text = listOf(item.subtitle, item.sourceName).filter { it.isNotBlank() }.joinToString(" · "),
                        color = SaltTheme.colors.subText,
                        fontSize = 12.sp
                    )
                    if (albumCount > 1) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(SaltTheme.colors.highlight.copy(alpha = 0.14f))
                                .clickable {
                                    onAlbumCover(item.url, item.sourceName)
                                    onDismiss()
                                }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "替换同专辑已加载的 $albumCount 首封面",
                                color = SaltTheme.colors.highlight,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            },
            confirmButton = {
                androidx.compose.material3.TextButton(
                    onClick = { onSelectCover(item.url, item.sourceName); onDismiss() }
                ) {
                    Text(
                        text = "仅此歌曲",
                        color = SaltTheme.colors.highlight,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            },
            dismissButton = {
                androidx.compose.material3.TextButton(onClick = { preview = null }) {
                    Text(
                        text = "返回",
                        color = SaltTheme.colors.subText,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        )
    }
    val localImageLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val savedPath = withContext(Dispatchers.IO) {
                runCatching {
                    val dir = File(context.filesDir, "custom_covers").apply { mkdirs() }
                    val file = File(dir, "cover_${track.id.hashCode().toUInt()}_${System.currentTimeMillis()}.jpg")
                    context.contentResolver.openInputStream(uri)?.use { input ->
                        file.outputStream().use { out -> input.copyTo(out) }
                    }
                    if (file.exists() && file.length() > 0L) Uri.fromFile(file).toString() else null
                }.getOrNull()
            }
            if (savedPath != null) {
                preview = CoverCandidate(savedPath,track.title,track.album,"本地图片")
            } else {
                statusText = "读取本地图片失败，请重试"
            }
        }
    }

    fun triggerSearch() {
        if (!apiEnabled || isSearching) return
        scope.launch {
            isSearching = true
            statusText = null
            candidates = try {
                onSearchCovers(titleQuery, artistQuery)
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                candidates = emptyList()
                statusText = "封面搜索失败，请检查接口设置或稍后重试"
                return@launch
            } finally {
                isSearching = false
            }
            if (candidates.isEmpty()) {
                statusText = "暂未在公开接口搜索到匹配封面，可修改歌名/歌手重试或直接选本地图片"
            }
        }
    }

    LaunchedEffect(track.id, apiEnabled) {
        if (apiEnabled) triggerSearch()
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = SaltTheme.colors.subBackground,
        shape = com.helium.musicplayer.ui.theme.LocalHeliumCorners.current.sheetShape
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Image,
                        contentDescription = null,
                        tint = SaltTheme.colors.highlight,
                        modifier = Modifier.size(20.dp)
                    )
                    Text("更换封面", fontWeight = FontWeight.Bold, fontSize = 17.sp)
                    if (restoreCover != null) Text("恢复原图",Modifier.clickable { restoreCover(); onDismiss() }.padding(6.dp),
                        color=SaltTheme.colors.highlight,fontSize=12.sp)
                }
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(SaltTheme.colors.highlight.copy(alpha = 0.14f))
                        .clickable { localImageLauncher.launch("image/*") }
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.FolderOpen,
                        contentDescription = null,
                        tint = SaltTheme.colors.highlight,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = "从相册替换",
                        color = SaltTheme.colors.highlight,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            if (apiEnabled) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(6.dp))
                            .background(SaltTheme.colors.background)
                            .border(Dp.Hairline, SaltTheme.colors.stroke, RoundedCornerShape(6.dp))
                    ) {
                        ItemEdit(text = titleQuery, onChange = { titleQuery = it }, hint = "歌名")
                    }
                    Box(
                        modifier = Modifier
                            .weight(0.85f)
                            .clip(RoundedCornerShape(6.dp))
                            .background(SaltTheme.colors.background)
                            .border(Dp.Hairline, SaltTheme.colors.stroke, RoundedCornerShape(6.dp))
                    ) {
                        ItemEdit(text = artistQuery, onChange = { artistQuery = it }, hint = "歌手")
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(SaltTheme.colors.highlight)
                            .clickable(enabled = !isSearching) { triggerSearch() }
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = "搜索封面",
                            tint = SaltTheme.colors.onHighlight,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                when {
                    isSearching -> {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(160.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(color = SaltTheme.colors.highlight)
                        }
                    }

                    candidates.isNotEmpty() -> {
                        androidx.compose.foundation.lazy.LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            val sources = listOf<String?>(null) + candidates.map { it.sourceName }.distinct()
                            items(sources.size) { i ->
                                val selected = filter == sources[i]
                                FilterPill(
                                    label = sources[i] ?: "全部",
                                    selected = selected,
                                    onClick = { filter = sources[i] }
                                )
                            }
                        }
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(3),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 320.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            contentPadding = PaddingValues(vertical = 4.dp)
                        ) {
                            items(candidates.filter { filter == null || filter == it.sourceName }, key = { it.url }) { item ->
                                Column(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(SaltTheme.colors.background)
                                        .border(Dp.Hairline, SaltTheme.colors.stroke, RoundedCornerShape(6.dp))
                                        .clickable {
                                            preview = item
                                        }
                                        .padding(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    CoverArt(
                                        url = item.url,
                                        contentDescription = item.title,
                                        cornerRadius = 4.dp,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .aspectRatio(1f)
                                    )
                                    Text(
                                        text = item.title,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Medium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = item.sourceName,
                                        color = SaltTheme.colors.subText,
                                        fontSize = 9.sp,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }

                    else -> {
                        Text(
                            text = statusText ?: "点击搜索从已启用的来源获取候选封面，或右上角直接从相册替换。",
                            color = SaltTheme.colors.subText,
                            fontSize = 12.sp,
                            modifier = Modifier.padding(vertical = 8.dp)
                        )
                    }
                }
            } else {
                Text(
                    text = "公开元数据补全接口未开启（可在「设置 → 公开元数据补全接口」开启在线搜索候选封面）。你仍可直接点击右上角「从相册替换」使用本地图片。",
                    color = SaltTheme.colors.subText,
                    fontSize = 12.sp
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, UnstableSaltUiApi::class)
@Composable
fun LyricsPickerSheet(
    track: Track,
    apiEnabled: Boolean,
    onSearchLyrics: suspend (title: String, artist: String) -> List<LyricsCandidate>,
    onSelectLyrics: (syncedLrc: String?, plainText: String?, sourceName: String) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var titleQuery by remember(track.id) { mutableStateOf(track.title) }
    var artistQuery by remember(track.id) {
        mutableStateOf(
            track.artist.takeUnless { it == "未知艺术家" || it.equals("Unknown Artist", true) }.orEmpty()
        )
    }
    var candidates by remember(track.id) { mutableStateOf<List<LyricsCandidate>>(emptyList()) }
    var lyricsPreview by remember(track.id) { mutableStateOf<LyricsCandidate?>(null) }
    lyricsPreview?.let { item ->
        val contextForLyrics = androidx.compose.ui.platform.LocalContext.current
        val mode = com.helium.musicplayer.ui.theme.LocalVisuals.current.script
        val raw = item.syncedLyrics ?: item.plainLyrics.orEmpty()
        val display by androidx.compose.runtime.produceState(raw,raw,mode) {
            value = withContext(Dispatchers.Default) {
                com.helium.musicplayer.data.metadata.ChineseDisplay.lyrics(contextForLyrics,
                    com.helium.musicplayer.core.model.Lyrics(plainText = raw),mode)?.plainText ?: raw
            }
        }
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { lyricsPreview = null },
            containerColor = SaltTheme.colors.subBackground,
            titleContentColor = SaltTheme.colors.text,
            textContentColor = SaltTheme.colors.text,
            shape = com.helium.musicplayer.ui.theme.LocalHeliumCorners.current.cardShape,
            title = {
                Text(
                    text = item.title + " · " + item.sourceName,
                    color = SaltTheme.colors.text,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = display,
                    color = SaltTheme.colors.text,
                    modifier = Modifier.heightIn(max = 360.dp).verticalScroll(rememberScrollState())
                )
            },
            confirmButton = {
                androidx.compose.material3.TextButton(
                    onClick = {
                        onSelectLyrics(item.syncedLyrics, item.plainLyrics, item.sourceName)
                        onDismiss()
                    }
                ) {
                    Text(
                        text = "使用歌词",
                        color = SaltTheme.colors.highlight,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            },
            dismissButton = {
                androidx.compose.material3.TextButton(onClick = { lyricsPreview = null }) {
                    Text(
                        text = "返回",
                        color = SaltTheme.colors.subText,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        )
    }
    var isSearching by remember { mutableStateOf(false) }
    var statusText by remember { mutableStateOf<String?>(null) }

    val localLrcLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val content = withContext(Dispatchers.IO) {
                runCatching {
                    val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                        ?: return@runCatching null
                    val utf8 = String(bytes, Charsets.UTF_8)
                    // Fallback to GBK if UTF-8 contains replacement characters
                    if (utf8.contains('\uFFFD')) {
                        runCatching { String(bytes, Charset.forName("GBK")) }.getOrDefault(utf8)
                    } else utf8
                }.getOrNull()?.trim()
            }
            if (!content.isNullOrBlank()) {
                val hasTimestamp = content.contains(Regex("\\[\\d{1,2}:\\d{2}"))
                onSelectLyrics(
                    if (hasTimestamp) content else null,
                    if (hasTimestamp) null else content,
                    "本地歌词文件"
                )
                onDismiss()
            } else {
                statusText = "读取本地歌词文件失败或文件内容为空"
            }
        }
    }

    fun triggerSearch() {
        if (!apiEnabled || isSearching) return
        scope.launch {
            isSearching = true
            statusText = null
            candidates = try {
                onSearchLyrics(titleQuery, artistQuery)
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                candidates = emptyList()
                statusText = "歌词搜索失败，请检查接口设置或稍后重试"
                return@launch
            } finally {
                isSearching = false
            }
            if (candidates.isEmpty()) {
                statusText = "暂未搜索到在线候选歌词，可精简歌名/歌手重试或导入本地 .lrc 文件"
            }
        }
    }

    LaunchedEffect(track.id, apiEnabled) {
        if (apiEnabled) triggerSearch()
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = SaltTheme.colors.subBackground,
        shape = com.helium.musicplayer.ui.theme.LocalHeliumCorners.current.sheetShape
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Lyrics,
                        contentDescription = null,
                        tint = SaltTheme.colors.highlight,
                        modifier = Modifier.size(20.dp)
                    )
                    Text("更换歌词", fontWeight = FontWeight.Bold, fontSize = 17.sp)
                }
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(SaltTheme.colors.highlight.copy(alpha = 0.14f))
                        .clickable { localLrcLauncher.launch(arrayOf("text/*", "application/octet-stream", "*/*")) }
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.FolderOpen,
                        contentDescription = null,
                        tint = SaltTheme.colors.highlight,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = "导入本地 .lrc",
                        color = SaltTheme.colors.highlight,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            if (apiEnabled) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(6.dp))
                            .background(SaltTheme.colors.background)
                            .border(Dp.Hairline, SaltTheme.colors.stroke, RoundedCornerShape(6.dp))
                    ) {
                        ItemEdit(text = titleQuery, onChange = { titleQuery = it }, hint = "歌名")
                    }
                    Box(
                        modifier = Modifier
                            .weight(0.85f)
                            .clip(RoundedCornerShape(6.dp))
                            .background(SaltTheme.colors.background)
                            .border(Dp.Hairline, SaltTheme.colors.stroke, RoundedCornerShape(6.dp))
                    ) {
                        ItemEdit(text = artistQuery, onChange = { artistQuery = it }, hint = "歌手")
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(SaltTheme.colors.highlight)
                            .clickable(enabled = !isSearching) { triggerSearch() }
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = "搜索歌词",
                            tint = SaltTheme.colors.onHighlight,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                when {
                    isSearching -> {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(160.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(color = SaltTheme.colors.highlight)
                        }
                    }

                    candidates.isNotEmpty() -> {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 320.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(SaltTheme.colors.background)
                                .border(Dp.Hairline, SaltTheme.colors.stroke, RoundedCornerShape(8.dp))
                        ) {
                            items(candidates, key = { it.id }) { item ->
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            lyricsPreview = item
                                        }
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = item.title,
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 13.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Text(
                                            text = if (item.isSynced) "同步 LRC" else "纯文本",
                                            color = if (item.isSynced) SaltTheme.colors.highlight else SaltTheme.colors.subText,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(4.dp))
                                                .background(
                                                    if (item.isSynced) SaltTheme.colors.highlight.copy(alpha = 0.14f)
                                                    else SaltTheme.colors.subBackground
                                                )
                                                .padding(horizontal = 5.dp, vertical = 2.dp)
                                        )
                                    }
                                    Text(
                                        text = buildString {
                                            append(item.artist)
                                            item.album?.let { append(" · $it") }
                                            item.durationSec?.let { sec ->
                                                append(" · %d:%02d".format(sec / 60, sec % 60))
                                            }
                                            append(" · ${item.sourceName}")
                                        },
                                        color = SaltTheme.colors.subText,
                                        fontSize = 11.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (item.previewSnippet.isNotBlank()) {
                                        Text(
                                            text = item.previewSnippet,
                                            color = SaltTheme.colors.subText.copy(alpha = 0.85f),
                                            fontSize = 11.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                ItemDivider(startIndent = 12.dp)
                            }
                        }
                    }

                    else -> {
                        Text(
                            text = statusText ?: "点击搜索从 LRCLIB 获取多版本候选歌词，或右上角导入本地 .lrc 文件。",
                            color = SaltTheme.colors.subText,
                            fontSize = 12.sp,
                            modifier = Modifier.padding(vertical = 8.dp)
                        )
                    }
                }
            } else {
                Text(
                    text = "公开元数据补全接口未开启（可在「设置 → 公开元数据补全接口」开启在线候选歌词搜索）。你仍可直接点击右上角「导入本地 .lrc」替换本地歌词文件。",
                    color = SaltTheme.colors.subText,
                    fontSize = 12.sp
                )
            }
        }
    }
}
