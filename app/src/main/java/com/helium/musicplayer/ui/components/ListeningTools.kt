package com.helium.musicplayer.ui.components

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.background
import androidx.activity.compose.BackHandler
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import com.helium.musicplayer.ui.theme.LocalHeliumCorners
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.style.TextOverflow
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.helium.musicplayer.core.model.Track
import com.helium.musicplayer.data.SmartOrder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.helium.musicplayer.data.SmartRule
import com.helium.musicplayer.ui.HeliumViewModel
import com.moriafly.salt.ui.SaltTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ListeningTools(
    viewModel: HeliumViewModel,
    rules: List<SmartRule>,
    backup: Boolean,
    onPrompt: () -> Unit,
    close: () -> Unit,
    startNewRule: Boolean = false,
    showTemplates: Boolean = false
) {
    val resolver = LocalContext.current.contentResolver
    val saveLists = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) {
        if (it != null) { viewModel.transferLists(resolver, it, false); close() }
    }
    val readLists = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) {
        if (it != null) { viewModel.transferLists(resolver, it, true); close() }
    }
    val export = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/octet-stream")) {
        if (it != null) { viewModel.transferHistory(resolver, it, false); close() }
    }
    val restore = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) {
        if (it != null) { viewModel.transferHistory(resolver, it, true); close() }
    }
    var editing by remember(startNewRule) { mutableStateOf<SmartRule?>(if (!backup && startNewRule) SmartRule("") else null) }
    var deleting by remember { mutableStateOf<SmartRule?>(null) }
    val colors = SaltTheme.colors
    val corners = LocalHeliumCorners.current
    BackHandler(enabled = editing != null) { editing = null }
    Box(Modifier.fillMaxSize().background(colors.background)) {
        val palette = if (SaltTheme.configs.isDarkTheme) darkColorScheme() else lightColorScheme()
        MaterialTheme(colorScheme = palette.copy(primary = colors.highlight, onPrimary = colors.onHighlight,
            surface = colors.subBackground, onSurface = colors.text),
            shapes = Shapes(small = corners.smallShape, medium = corners.cardShape, large = corners.cardShape)) {
            Column(Modifier.fillMaxSize().imePadding().padding(horizontal = 16.dp, vertical = 8.dp)) {
                val original = editing
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    IconButton({ if (original == null) close() else editing = null }) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, "返回", tint = colors.text)
                    }
                    Text(when {
                        backup -> "歌单与听歌记录备份"
                        original == null -> "智能歌单"
                        original.name.isBlank() || original !in rules -> "新建规则"
                        else -> "编辑规则"
                    }, Modifier.weight(1f), style = MaterialTheme.typography.titleLarge, color = colors.text)
                }
                if (original != null) {
                    RuleEditor(original, rules, viewModel, onSaved = { editing = null }, close = close)
                } else {
                    Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        if (backup) {
                            Text("本地歌单", style = MaterialTheme.typography.titleMedium)
                            Text("仅备份曲目信息与顺序，不含音频文件。恢复会新建副本，未匹配的歌曲可手动关联。", color = colors.subText)
                            Button({ saveLists.launch("Helium-playlists.json") }, Modifier.fillMaxWidth()) { Text("导出本地歌单") }
                            OutlinedButton({ readLists.launch(arrayOf("*/*")) }, Modifier.fillMaxWidth()) { Text("恢复为新歌单") }
                            HorizontalDivider()
                            Text("听歌记录", style = MaterialTheme.typography.titleMedium)
                            Text("导入时合并去重，保留已有记录。文件含歌曲、来源、播放时间和时长，请妥善保管。", color = colors.subText)
                            Button({ export.launch("Helium-history.helium") }, Modifier.fillMaxWidth()) { Text("导出听歌记录") }
                            OutlinedButton({ restore.launch(arrayOf("*/*")) }, Modifier.fillMaxWidth()) { Text("合并已有备份") }
                        } else {
                            Button({ editing = SmartRule("") }, Modifier.fillMaxWidth()) { Text("新建本地规则") }
                            OutlinedButton(onPrompt, Modifier.fillMaxWidth()) { Text("用自己的提示词生成 · DeepSeek") }
                            Text("本地规则会随曲库更新。输入提示词生成歌单需要配置 DeepSeek。", color = colors.subText,
                                style = MaterialTheme.typography.bodySmall)
                            HorizontalDivider()
                            Text("已保存 · ${rules.size}", style = MaterialTheme.typography.titleMedium)
                            if (rules.isEmpty() || showTemplates) {
                                Text("从模板开始", color = colors.subText)
                                listOf(
                                    SmartRule("千禧年代", yearFrom = 2000, yearTo = 2009),
                                    SmartRule("离线收藏", favorites = true, offlineOnly = true),
                                    SmartRule("新入库未听", unheard = true, order = SmartOrder.NEWEST, limit = 30),
                                    SmartRule("无损精选", lossless = true, order = SmartOrder.PLAYS, limit = 50)
                                ).forEach { preset ->
                                    OutlinedButton({ editing = preset }, Modifier.fillMaxWidth()) { Text(preset.name) }
                                }
                            }
                            rules.forEach { saved ->
                                Surface(shape = corners.cardShape, color = colors.subBackground) {
                                    Column(Modifier.fillMaxWidth().padding(12.dp)) {
                                        Text(saved.name, style = MaterialTheme.typography.titleMedium)
                                        Text("${saved.order.label} · ${if (saved.limit == 0) "不限数量" else "最多 ${saved.limit} 首"}",
                                            color = colors.subText, style = MaterialTheme.typography.bodySmall)
                                        Row {
                                            TextButton({ viewModel.playRule(saved); close() }) { Text("播放") }
                                            TextButton({ editing = saved }) { Text("编辑") }
                                            TextButton({ deleting = saved }) { Text("删除", color = MaterialTheme.colorScheme.error) }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
            deleting?.let { saved ->
                AlertDialog(onDismissRequest = { deleting = null },
                    title = { Text("删除「${saved.name}」？") }, text = { Text("只删除规则，歌曲会保留。") },
                    confirmButton = { TextButton({ viewModel.updateRule(saved, true); deleting = null }) { Text("删除") } },
                    dismissButton = { TextButton({ deleting = null }) { Text("取消") } })
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ColumnScope.RuleEditor(
    original: SmartRule, rules: List<SmartRule>, model: HeliumViewModel, onSaved: () -> Unit, close: () -> Unit
) {
    var processing by remember { mutableStateOf(false) }
    var rule by remember(original) { mutableStateOf(original) }
    val library by model.libraryState.collectAsStateWithLifecycle()
    val tracks = library.tracks
    val history by produceState<List<com.helium.musicplayer.data.db.PlayHistoryEntity>?>(null, rule.needsHistory) {
        if (rule.needsHistory && value == null) value = model.ruleHistory()
    }
    val filter = rule.copy(name = "")
    val matches by key(remember(filter, tracks, history) { Any() }) {
        produceState<List<Track>?>(null) {
            if (!filter.rangeValid || (filter.needsHistory && history == null)) return@produceState
            delay(180)
            value = withContext(Dispatchers.Default) { filter.select(tracks, if (filter.needsHistory) history.orEmpty() else emptyList()) }
        }
    }
    val duplicate = rule.name.trim() != original.name && rules.any { it.name == rule.name.trim() }
    val error = when {
        duplicate -> "已有同名规则，请更换名称"
        !rule.rangeValid -> "起始年份不能晚于结束年份"
        else -> null
    }
    Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedTextField(rule.name, { rule = rule.copy(name = it) }, Modifier.fillMaxWidth(),
            singleLine = true, label = { Text("歌单名称") }, isError = duplicate)
        var prompt by remember { mutableStateOf("") }
        var hint by remember { mutableStateOf("") }
        val scope = rememberCoroutineScope()
        OutlinedTextField(prompt, { prompt = it.take(1000) }, Modifier.fillMaxWidth(),
            label = { Text("用一句话描述条件（可选）") }, placeholder = { Text("2000 到 2010 年间，近 60 天没听的歌") })
        if (prompt.isNotBlank()) {
            OutlinedButton({
                processing = true
                scope.launch {
                    model.draftRule(prompt).onSuccess {
                        rule = it.copy(name = rule.name.ifBlank { it.name })
                        hint = "已填入条件，请核对后保存"
                    }.onFailure { hint = it.message?.take(80) ?: "生成失败" }
                    processing = false
                }
            }, enabled = !processing) { Text(if (processing) "生成中…" else "发送描述给 DeepSeek 并填入条件") }
            Text(hint.ifBlank { "将替换下方编辑中的条件，保存前不影响原规则" }, style = MaterialTheme.typography.bodySmall)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(!rule.matchAny, { rule = rule.copy(matchAny = false) }, { Text("全部满足") })
            FilterChip(rule.matchAny, { rule = rule.copy(matchAny = true) }, { Text("任一满足") })
        }
        val sources = remember(tracks) { tracks.distinctBy { it.sourceId } }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            FilterChip(rule.source.isEmpty(), { rule = rule.copy(source = "") }, { Text("当前曲库") })
            sources.forEach { song ->
                FilterChip(rule.source == song.sourceId, { rule = rule.copy(source = song.sourceId) }, { Text(song.sourceName) })
            }
        }
        if (rule.source.isNotBlank() && sources.none { it.sourceId == rule.source }) Text("所选来源不在当前曲库中")
        Text("歌曲条件", style = MaterialTheme.typography.titleMedium)
        Text("来源和排除条件始终生效。同一栏的多个选项用逗号分隔。",
            style = MaterialTheme.typography.bodySmall, color = SaltTheme.colors.subText)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            RuleText("歌手", rule.artist) { rule = rule.copy(artist = it) }
            RuleText("流派", rule.genre) { rule = rule.copy(genre = it) }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            RuleText("歌名", rule.title) { rule = rule.copy(title = it) }
            RuleText("专辑", rule.album) { rule = rule.copy(album = it) }
        }
        OutlinedTextField(rule.exclude, { rule = rule.copy(exclude = it) }, Modifier.fillMaxWidth(),
            singleLine = true, label = { Text("排除关键词，例如 Live，伴奏") })
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            RuleNumber("起始年份", rule.yearFrom) { rule = rule.copy(yearFrom = it) }
            RuleNumber("结束年份", rule.yearTo) { rule = rule.copy(yearTo = it) }
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            FilterChip(rule.favorites, { rule = rule.copy(favorites = !rule.favorites) }, { Text("只选收藏") })
            FilterChip(rule.offlineOnly, { rule = rule.copy(offlineOnly = !rule.offlineOnly) }, { Text("本地或已下载") })
            FilterChip(rule.lossless, { rule = rule.copy(lossless = !rule.lossless) }, { Text("无损格式") })
        }
        Text("收听历史", style = MaterialTheme.typography.titleMedium)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            FilterChip(rule.unheard, { rule = rule.copy(unheard = !rule.unheard, dormantDays = 0, minPlays = 0) }, { Text("从未听过") })
            listOf(30, 60, 90).forEach { days ->
                FilterChip(rule.dormantDays == days, {
                    rule = rule.copy(unheard = false, dormantDays = if (rule.dormantDays == days) 0 else days)
                }, { Text("${days} 天没听") })
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            RuleNumber("至少播放次数", rule.minPlays) { rule = rule.copy(minPlays = it, unheard = false) }
            RuleNumber("最多首数", rule.limit) { rule = rule.copy(limit = it) }
        }
        Text("播放顺序", style = MaterialTheme.typography.titleMedium)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            SmartOrder.entries.forEach { order ->
                FilterChip(rule.order == order, { rule = rule.copy(order = order) }, { Text(order.label) })
            }
        }
        matches.orEmpty().take(5).forEachIndexed { i, song ->
            Text("${i + 1}   ${song.title} · ${song.artist}", maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
    HorizontalDivider()
    Text(error ?: matches?.let { "当前曲库匹配 ${it.size} 首" } ?: "正在筛选…",
        Modifier.padding(vertical = 8.dp), color = if (error != null) MaterialTheme.colorScheme.error else SaltTheme.colors.subText)
    Row(Modifier.fillMaxWidth().padding(bottom = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedButton({
            matches?.takeIf { it.isNotEmpty() }?.let { model.playTracks(it); close() }
        }, Modifier.weight(1f), enabled = !matches.isNullOrEmpty()) { Text("播放匹配歌曲") }
        Button({
            model.updateRule(rule.copy(name = rule.name.trim()), false, original.name)
            onSaved()
        }, Modifier.weight(1f), enabled = !processing && rule.name.isNotBlank() && error == null) { Text("保存规则") }
    }
}

@Composable
private fun RowScope.RuleText(label: String, value: String, change: (String) -> Unit) {
    OutlinedTextField(value, change, Modifier.weight(1f), singleLine = true, label = { Text(label) })
}

@Composable
private fun RowScope.RuleNumber(label: String, value: Int, change: (Int) -> Unit) {
    OutlinedTextField(if (value == 0) "" else value.toString(), {
        if (it.length <= 4 && it.all(Char::isDigit)) change(it.toIntOrNull() ?: 0)
    }, Modifier.weight(1f), singleLine = true, label = { Text(label) }, placeholder = { Text("不限") },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
}
