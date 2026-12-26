package com.helium.musicplayer.ui.components

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import com.helium.musicplayer.core.model.*
import com.helium.musicplayer.data.*
import com.helium.musicplayer.ui.theme.LocalHeliumCorners
import com.moriafly.salt.ui.SaltTheme
import com.moriafly.salt.ui.Text
import com.moriafly.salt.ui.ItemEdit
import com.moriafly.salt.ui.UnstableSaltUiApi

data class SaveList(val name: String = "", val songs: List<Track> = emptyList(), val ai: Boolean = false, val copy: Boolean = false)

@OptIn(UnstableSaltUiApi::class)
@Composable
fun SaveListDialog(request: SaveList, sources: List<Pair<String,String>>, filter: String, dismiss: () -> Unit,
                   save: (String, String) -> Unit) {
    val prefs = androidx.compose.ui.platform.LocalContext.current.getSharedPreferences("playlist_ui", 0)
    val songs = request.songs
    var name by remember(request) { mutableStateOf(request.name) }
    var target by remember(request, sources) { mutableStateOf(preferredDestination(filter, sources.map { it.first }, songs,
        prefs.getString("last", DEVICE) ?: DEVICE).let { if (request.copy) DEVICE else it }) }
    val selected = remember(songs, target) { songs.forDestination(target) }
    val skip = songs.size - selected.size
    val valid = name.isNotBlank() && (songs.isEmpty() || selected.isNotEmpty())
    AlertDialog(onDismissRequest = dismiss, containerColor = SaltTheme.colors.subBackground,
        shape = LocalHeliumCorners.current.cardShape,
        title = { Text(if (request.copy) "复制歌单" else "新建歌单", fontWeight = FontWeight.Bold, fontSize = 20.sp) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                ItemEdit(text = name, onChange = { name = it }, hint = "输入歌单名称")
                Text("保存位置", fontSize = 13.sp, color = SaltTheme.colors.subText)
                sources.forEach { (id,label) ->
                    val checked = id == target
                    Row(Modifier.fillMaxWidth().clip(LocalHeliumCorners.current.cardShape)
                        .background(if (checked) SaltTheme.colors.highlight.copy(alpha = .11f) else SaltTheme.colors.background)
                        .clickable { target = id }.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(label, fontWeight = FontWeight.SemiBold)
                            Text(if (id == DEVICE) "仅此设备 · 支持混合来源" else "同步到服务器 · 仅限本站歌曲",
                                color = SaltTheme.colors.subText, fontSize = 12.sp)
                        }
                        RadioButton(checked, null, colors = RadioButtonDefaults.colors(selectedColor = SaltTheme.colors.highlight))
                    }
                }
                if (songs.isNotEmpty()) Text("共 ${songs.size} 首，可保存 ${selected.size} 首" +
                    if (skip > 0) "，将跳过 $skip 首其他来源或重复歌曲" else "", color = SaltTheme.colors.text)
            }
        }, confirmButton = {
            TextButton(enabled = valid, onClick = {
                if (filter == "all" && songs.isEmpty()) prefs.edit().putString("last", target).apply()
                save(target, name.trim())
                dismiss()
            }) { Text(if (skip > 0) "只保存 ${selected.size} 首" else "保存",
                color = if (valid) SaltTheme.colors.highlight else SaltTheme.colors.subText) }
        }, dismissButton = { TextButton(dismiss) { Text("取消") } })
}

@OptIn(UnstableSaltUiApi::class, ExperimentalMaterial3Api::class)
@Composable
fun AddToPlaylistSheet(tracks: List<Track>, playlists: List<Playlist>, rows: List<CollectionRow>,
    onAdd: (List<Playlist>) -> Unit, create: () -> Unit, dismiss: () -> Unit) {
    var selected by remember { mutableStateOf(emptySet<String>()) }
    val existing by produceState(emptySet<String>(), tracks, rows) {
        value = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) {
            val ids = tracks.map { it.id }.toSet()
            rows.filter { row -> row.tracks().map { it.id }.toSet().containsAll(ids) }.map { it.id }.toSet()
        }
    }
    val targets = playlists.filter { it.id in selected && it.id !in existing }
    ModalBottomSheet(onDismissRequest = dismiss, containerColor = SaltTheme.colors.subBackground) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("添加到歌单 · ${tracks.size} 首", Modifier.weight(1f), fontWeight = FontWeight.Bold)
                TextButton({ onAdd(targets); dismiss() }, enabled = targets.isNotEmpty()) {
                    Text("添加 (${targets.size})", color = if (targets.isEmpty()) SaltTheme.colors.subText else SaltTheme.colors.highlight)
                }
            }
            Text("＋  新建歌单", Modifier.fillMaxWidth().clickable { dismiss(); create() }.padding(vertical = 16.dp),
                color = SaltTheme.colors.highlight)
            LazyColumn(Modifier.heightIn(max = 390.dp), contentPadding = PaddingValues(bottom = 24.dp)) {
                playlists.groupBy { it.sourceId }.values.forEach { group ->
                    item { Text(group.first().sourceName, fontSize = 13.sp, color = SaltTheme.colors.subText) }
                    items(group, key = { it.id }) { p ->
                        val exists = p.id in existing
                        Row(Modifier.fillMaxWidth().clickable(!exists) {
                            selected = if (p.id in selected) selected - p.id else selected + p.id
                        }.padding(vertical = 13.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(p.name, Modifier.weight(1f), maxLines = 1)
                            Text(if (exists) "已添加  ✓" else if (p.id in selected) "✓" else "${p.songCount} 首",
                                color = if (p.id in selected) SaltTheme.colors.highlight else SaltTheme.colors.subText)
                        }
                    }
                }
            }
        }
    }
}
