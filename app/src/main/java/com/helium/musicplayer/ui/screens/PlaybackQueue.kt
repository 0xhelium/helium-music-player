package com.helium.musicplayer.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.zIndex
import com.helium.musicplayer.core.model.*
import com.helium.musicplayer.ui.components.CoverArt
import com.helium.musicplayer.ui.components.AnimatedPlayingIndicator
import com.helium.musicplayer.ui.theme.LocalHeliumCorners
import com.moriafly.salt.ui.SaltTheme
import kotlin.math.roundToInt
import kotlinx.coroutines.launch

internal fun queueDropIndex(from: Int, offset: Float, rowHeight: Int, count: Int): Int =
    (from + (offset / rowHeight.coerceAtLeast(1)).roundToInt()).coerceIn(0, (count - 1).coerceAtLeast(0))

@Composable
@OptIn(ExperimentalMaterial3Api::class)
internal fun PlaybackQueue(
    state: PlaybackUiState, dark: Boolean, close: () -> Unit, select: (Int) -> Unit,
    move: (Int, Int) -> Unit, remove: (Int) -> Unit, restore: (Int, Track, QueueItemOrigin) -> Unit,
    clearNext: () -> Unit, clearAll: () -> Unit, save: (List<Track>) -> Unit, autoplay: (Boolean) -> Unit
) {
    val colors = SaltTheme.colors
    val bg = if (dark) Color(0xFF17191C) else colors.subBackground
    val fg = if (dark) Color.White else colors.text
    val accent = if (dark) androidx.compose.ui.graphics.lerp(colors.highlight, Color.White, 0.44f) else colors.highlight
    val corners = LocalHeliumCorners.current
    val songs = state.queue
    val current = state.currentIndex
    val list = rememberLazyListState(initialFirstVisibleItemIndex = current.coerceAtLeast(0))
    val scope = rememberCoroutineScope()
    var menu by remember { mutableStateOf(false) }
    var clear by remember { mutableStateOf<Boolean?>(null) }
    var undo by remember { mutableStateOf<Triple<Int, Track, QueueItemOrigin>?>(null) }
    var dragging by remember(songs) { mutableIntStateOf(-1) }
    var drop by remember(songs) { mutableIntStateOf(-1) }
    var dy by remember(songs) { mutableFloatStateOf(0f) }
    var step by remember { mutableIntStateOf(1) }
    ModalBottomSheet(onDismissRequest = close, containerColor = bg, shape = corners.sheetShape,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        var expanded by remember { mutableStateOf(false) }
        Column(Modifier.fillMaxWidth().fillMaxHeight(if (expanded) .92f else .68f).background(bg)) {

            Row(Modifier.fillMaxWidth().pointerInput(expanded) {
                var distance = 0f
                detectVerticalDragGestures(onDragStart = { distance = 0f }, onDragEnd = {
                    if (distance < -28.dp.toPx()) expanded = true
                    if (distance > 28.dp.toPx()) { if (expanded) expanded = false else close() }
                }) { change, delta -> change.consume(); distance += delta }
            }.padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(close) { Icon(Icons.Rounded.KeyboardArrowDown, "关闭", tint = fg) }
                Text(if (expanded) "收起" else "展开", Modifier.clickable { expanded = !expanded }.padding(6.dp), color = accent)
                Text("队列 · ${songs.size}", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = fg,
                    modifier = Modifier.weight(1f))
                IconButton({ scope.launch { if (current in songs.indices) list.animateScrollToItem(current) } }) {
                    Icon(Icons.Rounded.MyLocation, "定位正在播放", tint = fg)
                }
                Box {
                    IconButton({ menu = true }) { Icon(Icons.Rounded.MoreVert, "管理队列", tint = fg) }
                    DropdownMenu(menu, { menu = false }, containerColor = bg) {
                        DropdownMenuItem({ Text("存为歌单", color = fg) }, { menu = false; save(songs) }, enabled = songs.isNotEmpty())
                        DropdownMenuItem({ Text("清空待播", color = fg) }, { menu = false; clear = false }, enabled = current in 0 until songs.lastIndex)
                        DropdownMenuItem({ Text("清空全部", color = Color(0xFFE45151)) }, { menu = false; clear = true }, enabled = songs.isNotEmpty())
                    }
                }
            }
            Text("长按右侧拖动排序 · 左滑移除", fontSize = 12.sp, color = fg.copy(alpha = 0.70f),
                modifier = Modifier.padding(start = 18.dp, bottom = 8.dp))
            LazyColumn(Modifier.weight(1f), state = list) {
                itemsIndexed(songs, key = { i, t -> "$i:${t.id}" }) { i, song ->
                    val active = i == current
                    var dx by remember { mutableFloatStateOf(0f) }
                    val shift by animateFloatAsState(when {
                        dragging < 0 -> 0f
                        i > dragging && i <= drop -> -step.toFloat()
                        i < dragging && i >= drop -> step.toFloat()
                        else -> 0f
                    }, label = "queueMove")
                    fun dismiss() {
                        undo = Triple(i, song, state.queueOrigins[song.id] ?: QueueItemOrigin.USER_PLAY)
                        remove(i)
                    }
                    Box(Modifier.fillMaxWidth().zIndex(if (dragging == i) 1f else 0f)) {
                        if (dx < 0) Text("移除", color = Color(0xFFE45151), modifier = Modifier.align(Alignment.CenterEnd).padding(end = 16.dp))
                        Row(Modifier.fillMaxWidth().graphicsLayer {
                            translationX = dx
                            translationY = if (dragging == i) dy else shift
                            shadowElevation = if (dragging == i) 8.dp.toPx() else 0f
                        }.background(bg).background(if (active) accent.copy(alpha = 0.12f) else Color.Transparent)
                            .pointerInput(songs, i) {
                                detectHorizontalDragGestures(onDragCancel = { dx = 0f }, onDragEnd = {
                                    if (dx < -size.width * 0.28f) dismiss()
                                    dx = 0f
                                }) { change, amount -> change.consume(); dx = (dx + amount).coerceIn(-size.width.toFloat(), 0f) }
                            }.clickable { select(i) }.semantics {
                                customActions = buildList {
                                    if (i > 0) add(CustomAccessibilityAction("上移") { move(i, i - 1); true })
                                    if (i < songs.lastIndex) add(CustomAccessibilityAction("下移") { move(i, i + 1); true })
                                    add(CustomAccessibilityAction("移除") { dismiss(); true })
                                }
                            }.padding(start = 16.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
                            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            CoverArt(song.coverArtUrl, song.displayTitle, Modifier.size(42.dp),
                                song.coverArtKey?.let { "cover:${song.sourceId}:$it" }, corners.small)
                            Column(Modifier.weight(1f)) {
                                Text(song.displayTitle, color = if (active) accent else fg, maxLines = 1,
                                    fontWeight = FontWeight.SemiBold, overflow = TextOverflow.Ellipsis)
                                val section = when {
                                    active -> "当前"
                                    state.shuffleEnabled -> "随机队列"
                                    i < current -> "已播"
                                    i == current + 1 -> "下一首"
                                    else -> "待播"
                                }
                                val origin = state.queueOrigins[song.id]?.label.orEmpty()
                                Text(listOf(section, song.artist, origin).filter { it.isNotBlank() }.joinToString(" · "), color = fg.copy(alpha = 0.70f), fontSize = 12.sp,
                                    maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            if (active) AnimatedPlayingIndicator(state.isPlaying, accent, Modifier.size(16.dp))
                            Icon(Icons.Rounded.DragHandle, "长按拖动排序", tint = fg.copy(alpha = 0.6f),
                                modifier = Modifier.size(48.dp).pointerInput(songs, i) {
                                    detectDragGesturesAfterLongPress(
                                        onDragStart = {
                                            step = list.layoutInfo.visibleItemsInfo.firstOrNull { it.index == i }?.size ?: size.height
                                            dragging = i; drop = i; dy = 0f
                                        },
                                        onDragCancel = { dragging = -1; dy = 0f },
                                        onDragEnd = {
                                            val destination = drop
                                            dragging = -1; dy = 0f
                                            if (destination in songs.indices && destination != i) move(i, destination)
                                        }
                                    ) { change, amount ->
                                        change.consume()
                                        dy = (dy + amount.y).coerceIn(-i * step.toFloat(), (songs.lastIndex - i) * step.toFloat())
                                        drop = queueDropIndex(i, dy, step, songs.size)
                                    }
                                }.padding(12.dp))
                        }
                    }
                }
            }
            undo?.let { (index, song, origin) ->
                Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("已移除 ${song.displayTitle}", color = fg, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    TextButton({ restore(index, song, origin); undo = null }) { Text("撤销", color = accent) }
                }
            }
            Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(if (state.isAppendingAutoplay) "正在添加相似歌曲…" else "队列结束后自动续播", color = fg, modifier = Modifier.weight(1f))
                Switch(state.autoplayEnabled, autoplay, colors = SwitchDefaults.colors(checkedTrackColor = accent))
            }
        }
        clear?.let { all ->
            AlertDialog(onDismissRequest = { clear = null }, containerColor = bg,
                title = { Text(if (all) "停止播放并清空队列？" else "清空待播歌曲？", color = fg) },
                confirmButton = { TextButton({ clear = null; undo = null; if (all) { clearAll(); close() } else clearNext() }) { Text("清空", color = Color(0xFFE45151)) } },
                dismissButton = { TextButton({ clear = null }) { Text("取消", color = fg) } })
        }
    }
}
