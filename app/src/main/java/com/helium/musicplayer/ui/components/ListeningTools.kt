package com.helium.musicplayer.ui.components

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.helium.musicplayer.data.SmartRule
import com.helium.musicplayer.ui.HeliumViewModel
import com.moriafly.salt.ui.SaltTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ListeningTools(viewModel: HeliumViewModel, rules: List<SmartRule>, close: () -> Unit) {
    val resolver = LocalContext.current.contentResolver
    val export = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/octet-stream")) {
        if (it != null) { viewModel.transferHistory(resolver, it, false); close() }
    }
    val restore = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) {
        if (it != null) { viewModel.transferHistory(resolver, it, true); close() }
    }
    var rule by remember { mutableStateOf(SmartRule("")) }
    val colors = SaltTheme.colors
    ModalBottomSheet(
        onDismissRequest = close,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = colors.subBackground,
        contentColor = colors.text
    ) {
        val palette = if (SaltTheme.configs.isDarkTheme) darkColorScheme() else lightColorScheme()
        MaterialTheme(colorScheme = palette.copy(primary = colors.highlight, surface = colors.subBackground, onSurface = colors.text)) {
            Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).imePadding().padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("智能歌单", style = MaterialTheme.typography.titleLarge)
                Text("播放时按当前曲库重新筛选，多项条件同时生效。", color = colors.subText)
                rules.forEach { saved ->
                    Row {
                        TextButton({ viewModel.playRule(saved); close() }, Modifier.weight(1f)) { Text("播放 · ${saved.name}") }
                        TextButton({ rule = saved }) { Text("编辑") }
                        TextButton({ viewModel.updateRule(saved, true) }) { Text("删除") }
                    }
                }
                OutlinedTextField(rule.name, { rule = rule.copy(name = it) }, Modifier.fillMaxWidth(),
                    singleLine = true, label = { Text("歌单名称") })
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(rule.artist, { rule = rule.copy(artist = it) }, Modifier.weight(1f),
                        singleLine = true, label = { Text("歌手") })
                    OutlinedTextField(rule.genre, { rule = rule.copy(genre = it) }, Modifier.weight(1f),
                        singleLine = true, label = { Text("流派") })
                }
                FilterChip(rule.favorites, { rule = rule.copy(favorites = !rule.favorites) }, { Text("只选收藏") })
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(rule.unheard, { rule = rule.copy(unheard = !rule.unheard, dormantDays = 0) }, { Text("从未播放") })
                    FilterChip(rule.dormantDays > 0, {
                        rule = rule.copy(unheard = false, dormantDays = if (rule.dormantDays == 0) 60 else 0)
                    }, { Text("听过但已冷落 60 天") })
                }
                Button({
                    viewModel.updateRule(rule.copy(name = rule.name.trim(), artist = rule.artist.trim(), genre = rule.genre.trim()), false)
                    rule = SmartRule("")
                }, enabled = rule.name.isNotBlank()) {
                    Text(if (rules.any { it.name == rule.name.trim() }) "更新同名规则" else "保存规则")
                }
                HorizontalDivider()
                Text("听歌记录", style = MaterialTheme.typography.titleMedium)
                Text("备份包含歌曲信息、来源、播放时间和时长，请妥善保管。导入时合并去重，保留原记录。", color = colors.subText)
                Row {
                    TextButton({ export.launch("Helium-history.helium") }) { Text("导出备份") }
                    TextButton({ restore.launch(arrayOf("*/*")) }) { Text("合并备份") }
                }
            }
        }
    }
}
