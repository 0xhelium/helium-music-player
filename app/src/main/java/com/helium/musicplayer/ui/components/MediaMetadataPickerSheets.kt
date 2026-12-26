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

/**
 * Smooth left-to-right karaoke fill text effect using a soft-edge horizontal gradient mask.
 * Renders the completed portion in [filledColor] and the upcoming portion in [unfilledColor].
 */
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
    val clamped = progress.coerceIn(0f, 1f)
    val feather = 0.08f
    val stopA = (clamped - feather * 0.35f).coerceIn(0f, 1f)
    val stopB = (clamped + feather).coerceIn(stopA + 0.001f, 1.001f).coerceAtMost(1f)

    Text(
        text = text,
        color = Color.White,
        fontSize = fontSize,
        fontWeight = fontWeight,
        textAlign = textAlign,
        maxLines = maxLines,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier
            .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
            .drawWithContent {
                drawContent()
                val brush = when {
                    clamped <= 0.001f -> Brush.horizontalGradient(listOf(unfilledColor, unfilledColor))
                    clamped >= 0.999f -> Brush.horizontalGradient(listOf(filledColor, filledColor))
                    else -> Brush.horizontalGradient(
                        colorStops = arrayOf(
                            0f to filledColor,
                            stopA to filledColor,
                            stopB to unfilledColor,
                            1f to unfilledColor
                        )
                    )
                }
                drawRect(brush = brush, blendMode = BlendMode.SrcIn)
            }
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
        androidx.compose.material3.AlertDialog(onDismissRequest = { preview = null },
            title = { Text(item.title) },
            text = { Column {
                CoverArt(item.url, item.title, Modifier.fillMaxWidth().aspectRatio(1f))
                Text(item.subtitle + " · " + item.sourceName)
                if (albumCount > 1) androidx.compose.material3.TextButton({
                    onAlbumCover(item.url,item.sourceName); onDismiss()
                }) { Text("替换同专辑已加载的 $albumCount 首封面") }
            } },
            confirmButton = { androidx.compose.material3.TextButton({ onSelectCover(item.url, item.sourceName); onDismiss() }) { Text("仅此歌曲") } },
            dismissButton = { androidx.compose.material3.TextButton({ preview = null }) { Text("返回") } })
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
                        androidx.compose.foundation.lazy.LazyRow {
                            val sources = listOf<String?>(null) + candidates.map { it.sourceName }.distinct()
                            items(sources.size) { i ->
                                androidx.compose.material3.TextButton({ filter = sources[i] }) {
                                    Text((if (filter == sources[i]) "✓ " else "") + (sources[i] ?: "全部"))
                                }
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
        androidx.compose.material3.AlertDialog(onDismissRequest = { lyricsPreview = null },
            title = { Text(item.title + " · " + item.sourceName) },
            text = { Text(display, Modifier.heightIn(max = 360.dp).verticalScroll(rememberScrollState())) },
            confirmButton = { androidx.compose.material3.TextButton({
                onSelectLyrics(item.syncedLyrics,item.plainLyrics,item.sourceName); onDismiss()
            }) { Text("使用歌词") } },
            dismissButton = { androidx.compose.material3.TextButton({ lyricsPreview = null }) { Text("返回") } })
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
