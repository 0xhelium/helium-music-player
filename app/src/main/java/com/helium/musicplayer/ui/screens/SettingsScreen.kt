package com.helium.musicplayer.ui.screens

import com.helium.musicplayer.ui.theme.musicSurface

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckBox
import androidx.compose.material.icons.rounded.CheckBoxOutlineBlank
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Dns
import androidx.compose.material.icons.rounded.DownloadDone
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PlayCircleOutline
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.helium.musicplayer.BuildConfig
import com.helium.musicplayer.core.model.AppColorTheme
import com.helium.musicplayer.core.model.CornerStyle
import com.helium.musicplayer.core.model.HomeSectionKind
import com.helium.musicplayer.core.model.LocalScanMode
import com.helium.musicplayer.core.model.MiniPlayerStyle
import com.helium.musicplayer.core.model.PlayerCoverStyle
import com.helium.musicplayer.core.model.ReplayGainMode
import com.helium.musicplayer.core.model.ServerConfig
import com.helium.musicplayer.core.model.ServerHealthInfo
import com.helium.musicplayer.core.model.ThemeMode
import com.helium.musicplayer.core.util.PinyinMatcher
import com.helium.musicplayer.data.AppPreferences
import com.helium.musicplayer.data.db.OfflineTrackEntity
import com.helium.musicplayer.source.local.LocalAudioFolderInfo
import com.helium.musicplayer.source.local.LocalMusicSource
import com.helium.musicplayer.ui.components.FilterPill
import com.helium.musicplayer.ui.components.extractServerHost
import com.helium.musicplayer.ui.components.formatFileSize
import com.helium.musicplayer.ui.components.formatSyncTimeFriendly
import com.helium.musicplayer.ui.theme.LocalHeliumCorners
import com.helium.musicplayer.ui.theme.MotionTokens
import com.helium.musicplayer.ui.theme.bouncyClickable
import com.helium.musicplayer.ui.theme.rememberReducedMotionEnabled
import com.moriafly.salt.ui.Button
import com.moriafly.salt.ui.ButtonType
import com.moriafly.salt.ui.Item
import com.moriafly.salt.ui.ItemArrowType
import com.moriafly.salt.ui.ItemDivider
import com.moriafly.salt.ui.ItemEdit
import com.moriafly.salt.ui.ItemEditPassword
import com.moriafly.salt.ui.ItemInfo
import com.moriafly.salt.ui.ItemInfoType
import com.moriafly.salt.ui.ItemOuterTitle
import com.moriafly.salt.ui.ItemSwitcher
import com.moriafly.salt.ui.ItemValue
import com.moriafly.salt.ui.RoundedColumn
import com.moriafly.salt.ui.SaltTheme
import com.moriafly.salt.ui.Text
import com.moriafly.salt.ui.UnstableSaltUiApi
import kotlinx.coroutines.launch

private enum class SettingsSubPage(val title: String) {
    LOCAL_LIBRARY("本地音乐库"),
    PLAYBACK("播放"),
    SOUND("声音"),
    OFFLINE_CACHE("下载与离线"),
    APPEARANCE("外观"),
    NOW_PLAYING("播放页"),
    HOME_LAYOUT("首页与底栏"),
    AI_CONFIG("AI 智能歌单与翻译"),
    METADATA("元数据自动补全"),
    GUIDE("应用说明"),
    ABOUT("关于")
}

private data class SettingsSearchEntry(
    val title: String,
    val subtitle: String,
    val keywords: String,
    val page: SettingsSubPage
)

@OptIn(UnstableSaltUiApi::class, ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    preferences: AppPreferences,
    hasLocalAudioPermission: Boolean,
    streamCacheSizeBytes: Long,
    coverCacheSizeBytes: Long,
    offlineTracks: List<OfflineTrackEntity>,
    serverHealthMap: Map<String, ServerHealthInfo> = emptyMap(),
    totalTrackCount: Int = 0,
    onBack: () -> Unit = {},
    onAddServer: () -> Unit,
    onEditServer: (ServerConfig) -> Unit,
    onToggleLocalEnabled: (Boolean) -> Unit,
    onRequestLocalPermission: () -> Unit,
    onRescanLocal: () -> Unit,
    onDiscoverLocalFolders: suspend () -> List<LocalAudioFolderInfo> = { emptyList() },
    onSelectLocalScanMode: (LocalScanMode) -> Unit = {},
    onUpdateLocalIncludedFolders: (List<String>) -> Unit = {},
    onUpdateLocalExcludedFolders: (List<String>) -> Unit = {},
    onSelectLocalMinDurationSec: (Int) -> Unit = {},
    onSelectThemeMode: (ThemeMode) -> Unit,
    onVisuals: (com.helium.musicplayer.data.Visuals) -> Unit,
    onSelectColorTheme: (AppColorTheme) -> Unit,
    onSelectCornerStyle: (CornerStyle) -> Unit = {},
    onSelectCoverStyle: (PlayerCoverStyle) -> Unit = {},
    onSelectMiniPlayerStyle: (MiniPlayerStyle) -> Unit = {},
    onToggleDynamicPlayerBg: (Boolean) -> Unit,
    onSelectReplayGainMode: (ReplayGainMode) -> Unit,
    onToggleBluetoothLyrics: (Boolean) -> Unit,
    onToggleVivoOriginOsCard: (Boolean) -> Unit = {},
    onToggleOfflineMode: (Boolean) -> Unit,
    onToggleAutoplay: (Boolean) -> Unit,
    onToggleStartupAutoResume: (Boolean) -> Unit = {},
    onSelectCrossfadeSec: (Int) -> Unit,
    onToggleCrossfadeSkipSameAlbum: (Boolean) -> Unit = {},
    onToggleShowCacheBadgesOnline: (Boolean) -> Unit = {},
    onMoveHomeSection: (fromIndex: Int, toIndex: Int) -> Unit = { _, _ -> },
    onToggleHomeSectionVisible: (HomeSectionKind) -> Unit = {},
    onResetHomeLayout: () -> Unit = {},
    onLyricAppearance: (com.helium.musicplayer.data.LyricAppearance) -> Unit,
    onDetailedRows: (Boolean) -> Unit,
    onToggleLyricAlignmentLeft: (Boolean) -> Unit,
    onToggleMiniPlayerLyrics: (Boolean) -> Unit = {},
    onUpdateMetadataEnrich: (
        enabled: Boolean?,
        covers: Boolean?,
        lyrics: Boolean?,
        artistInfo: Boolean?,
        useLrclib: Boolean?,
        useItunes: Boolean?,
        useMusicBrainz: Boolean?,
        useDeezer: Boolean?,
        useWikipedia: Boolean?,
        customLyricsApiUrl: String?,
        lastFmApiKey: String?
    ) -> Unit = { _, _, _, _, _, _, _, _, _, _, _ -> },
    maintenance: String = "",
    onCheckMetadata: (Boolean) -> Unit = {},
    onStopMaintenance: () -> Unit = {},
    onClearMetadataEnrichCache: () -> Unit = {},
    onSelectCacheLimitMb: (Int) -> Unit,
    onClearStreamCache: () -> Unit,
    onClearCoverCache: () -> Unit,
    onClearAllOffline: () -> Unit,
    onOpenOfflineCenter: () -> Unit = {},
    onToggleAutoCheckUpdates: (Boolean) -> Unit = {},
    networkStatusLabel: String = "",
    activeOfflineTaskCount: Int = 0,
    onSaveDeepSeekConfig: (apiKey: String, baseUrl: String, model: String, candidateLimit: Int) -> Unit,
    onTestDeepSeekConnection: suspend (apiKey: String, baseUrl: String, model: String) -> Result<String>,
    updateState: com.helium.musicplayer.ui.UpdateUiState,
    onCheckForUpdates: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val corners = LocalHeliumCorners.current
    val reducedMotion = rememberReducedMotionEnabled()

    var activeSubPage by remember { mutableStateOf<SettingsSubPage?>(null) }
    var searchQuery by remember { mutableStateOf("") }

    BackHandler(enabled = activeSubPage != null) {
        activeSubPage = null
    }

    var dsApiKey by remember(preferences.deepSeekApiKey) { mutableStateOf(preferences.deepSeekApiKey) }
    var dsBaseUrl by remember(preferences.deepSeekBaseUrl) { mutableStateOf(preferences.deepSeekBaseUrl) }
    var dsModel by remember(preferences.deepSeekModel) { mutableStateOf(preferences.deepSeekModel) }
    var dsCandidateLimit by remember(preferences.deepSeekCandidateLimit) {
        mutableIntStateOf(preferences.deepSeekCandidateLimit)
    }
    var showAdvancedAi by remember { mutableStateOf(false) }
    var isTestingAi by remember { mutableStateOf(false) }
    var aiTestMessage by remember { mutableStateOf<Pair<Boolean, String>?>(null) }

    var showAdvancedMetadata by remember { mutableStateOf(false) }
    var customLyricsUrlInput by remember(preferences.customLyricsApiUrl) {
        mutableStateOf(preferences.customLyricsApiUrl)
    }
    var lastFmKeyInput by remember(preferences.lastFmApiKey) {
        mutableStateOf(preferences.lastFmApiKey)
    }

    var showLocalFolderSheet by remember { mutableStateOf(false) }
    var discoveredFolders by remember { mutableStateOf<List<LocalAudioFolderInfo>>(emptyList()) }

    val safFolderLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { treeUri ->
        if (treeUri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    treeUri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            val uriStr = treeUri.toString()
            if (preferences.localScanMode == LocalScanMode.EXCLUDE) {
                val rel = LocalMusicSource.extractRelativePathFromTreeUri(uriStr) ?: uriStr
                onUpdateLocalExcludedFolders((preferences.localExcludedFolders + rel).distinct())
            } else {
                if (preferences.localScanMode != LocalScanMode.INCLUDE_ONLY) {
                    onSelectLocalScanMode(LocalScanMode.INCLUDE_ONLY)
                }
                onUpdateLocalIncludedFolders((preferences.localIncludedFolders + uriStr).distinct())
            }
        }
    }

    LaunchedEffect(showLocalFolderSheet) {
        if (showLocalFolderSheet) {
            discoveredFolders = onDiscoverLocalFolders()
        }
    }

    val searchIndex = remember {
        listOf(
            SettingsSearchEntry("本地音乐库与扫描目录", "权限、白名单/黑名单目录、过滤短音频", "本地 扫描 文件夹 目录 权限 bendimulu bdyy", SettingsSubPage.LOCAL_LIBRARY),
            SettingsSearchEntry("播完自动续播 (Autoplay ∞)", "队列播完自动衔接相似歌曲", "播放 续播 自动续播 autoplay xubo", SettingsSubPage.PLAYBACK),
            SettingsSearchEntry("打开应用时播放策略", "打开时摆好暂停或直接接着放", "启动 恢复 摆好暂停 接着放 qidong", SettingsSubPage.PLAYBACK),
            SettingsSearchEntry("蓝牙 / 车载歌词与原子随身听", "蓝牙歌词推送、vivo OriginOS 适配", "蓝牙 车载 vivo 原子随身听 原子岛 ly gc", SettingsSubPage.PLAYBACK),
            SettingsSearchEntry("切歌淡入淡出 与同专辑跳过", "切歌淡入淡出秒数与同专辑无缝", "声音 淡入淡出 淡入淡出 切歌 crossfade jcdh", SettingsSubPage.SOUND),
            SettingsSearchEntry("ReplayGain 音量均衡与均衡器", "单曲/专辑响度均衡、频段均衡器", "声音 均衡器 音量均衡 replaygain eq jhq yljh", SettingsSubPage.SOUND),
            SettingsSearchEntry("离线模式与离线下载中心", "纯离线零请求、已下载管理、缓存标记", "离线 下载 缓存 标记 空间 lixian hc xz", SettingsSubPage.OFFLINE_CACHE),
            SettingsSearchEntry("流媒体与封面缓存上限", "清理缓存、设置 512MB~4GB 上限", "缓存 清理 空间 cache hc ql", SettingsSubPage.OFFLINE_CACHE),
            SettingsSearchEntry("明暗模式与主题配色", "浅色、深色、纯黑 OLED、7 套主题色", "外观 深色 浅色 暗黑 主题 配色 amoled shense zt", SettingsSubPage.APPEARANCE),
            SettingsSearchEntry("界面圆角风格", "微圆角、标准圆角、柔和胶囊", "外观 圆角 胶囊 风格 yuanjiao yj", SettingsSubPage.APPEARANCE),
            SettingsSearchEntry("悬浮播放条样式与实时歌词", "毛玻璃、半透明、封面流光、经典实体", "外观 悬浮 播放条 迷你播放器 歌词 bar", SettingsSubPage.APPEARANCE),
            SettingsSearchEntry("播放页封面样式与流光背景", "经典方封、黑胶唱片、沉浸全屏、CD 盒、歌词优先", "播放页 封面 黑胶 唱片 流光 歌词对齐 bfy hj", SettingsSubPage.NOW_PLAYING),
            SettingsSearchEntry("首页板块顺序与显隐", "自定义推荐、混音、拾遗、最近播放、统计", "首页 底栏 排序 隐藏 布局 推荐 混音 拾遗 sy", SettingsSubPage.HOME_LAYOUT),
            SettingsSearchEntry("AI 智能歌单与歌词翻译 (DeepSeek)", "API Key、模型、候选池、调用日志", "ai deepseek 歌单 翻译 诊断", SettingsSubPage.AI_CONFIG),
            SettingsSearchEntry("元数据自动补全", "封面来源、歌词简繁转换、歌手写真、批量补全", "元数据 封面 歌词 补全 lrclib itunes ysj", SettingsSubPage.METADATA),
            SettingsSearchEntry("应用说明与常见疑问", "在线/中断/离线区别、手势与波形浮签、快捷磁贴", "说明 帮助 区别 磁贴 波形 手势 sm bz", SettingsSubPage.GUIDE),
            SettingsSearchEntry("检查更新与关于", "版本号、GitHub Release 自动检测", "关于 更新 版本 github gy gx", SettingsSubPage.ABOUT)
        )
    }

    val searchResults = remember(searchQuery) {
        val q = searchQuery.trim()
        if (q.isEmpty()) emptyList()
        else searchIndex.filter { entry ->
            PinyinMatcher.matches("${entry.title} ${entry.subtitle} ${entry.keywords}", q)
        }
    }

    val overviewScroll = rememberScrollState()
    AnimatedContent(
        targetState = activeSubPage,
        transitionSpec = {
            if (reducedMotion) {
                fadeIn(tween(100)) togetherWith fadeOut(tween(80))
            } else if (targetState != null) {
                (slideInHorizontally(MotionTokens.pageOffsetSpring) { it } + fadeIn(tween(180))) togetherWith
                    (slideOutHorizontally(MotionTokens.pageOffsetSpring) { -it / 5 } + fadeOut(tween(160)))
            } else {
                (slideInHorizontally(MotionTokens.pageOffsetSpring) { -it / 5 } + fadeIn(tween(180))) togetherWith
                    (slideOutHorizontally(MotionTokens.pageOffsetSpring) { it } + fadeOut(tween(160)))
            }
        },
        modifier = modifier
            .fillMaxSize()
            .musicSurface(),
        label = "settingsLevelTransition"
    ) { page ->
        if (page == null) {
            // ================= LEVEL 1: CATEGORIZED SETTINGS OVERVIEW =================
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(overviewScroll)
                    .padding(bottom = 96.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 6.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "返回",
                            tint = SaltTheme.colors.text
                        )
                    }
                    Text(
                        text = "设置",
                        fontSize = 21.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                // Search bar (supports Chinese + Pinyin initials like "jhq")
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 6.dp)
                        .clip(corners.pillShape)
                        .background(SaltTheme.colors.subBackground)
                        .border(Dp.Hairline, SaltTheme.colors.stroke, corners.pillShape)
                        .padding(horizontal = 14.dp, vertical = 11.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = null,
                        tint = SaltTheme.colors.subText,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Box(modifier = Modifier.weight(1f)) {
                        if (searchQuery.isEmpty()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "搜索设置",
                                    color = SaltTheme.colors.subText,
                                    fontSize = 14.sp
                                )
                                Text(
                                    text = "深色、缓存、jhq...",
                                    color = SaltTheme.colors.subText.copy(alpha = 0.55f),
                                    fontSize = 12.sp
                                )
                            }
                        }
                        BasicTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            singleLine = true,
                            textStyle = TextStyle(
                                color = SaltTheme.colors.text,
                                fontSize = 14.sp
                            ),
                            cursorBrush = SolidColor(SaltTheme.colors.highlight),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    if (searchQuery.isNotEmpty()) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "清空",
                            tint = SaltTheme.colors.subText,
                            modifier = Modifier
                                .size(18.dp)
                                .clickable { searchQuery = "" }
                        )
                    }
                }

                if (searchQuery.isNotBlank()) {
                    // Instant Search Results
                    SettingsGroupLabel("搜索结果 (${searchResults.size})")
                    if (searchResults.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 28.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "未找到匹配的设置项，试试「深色」「缓存」「圆角」「jhq」",
                                color = SaltTheme.colors.subText,
                                fontSize = 13.sp
                            )
                        }
                    } else {
                        SettingsCardGroup {
                            searchResults.forEachIndexed { idx, entry ->
                                SettingsOverviewRow(
                                    icon = Icons.Rounded.Search,
                                    iconBg = SaltTheme.colors.highlight.copy(alpha = 0.14f),
                                    iconTint = SaltTheme.colors.highlight,
                                    title = entry.title,
                                    subtitle = "${entry.page.title} · ${entry.subtitle}",
                                    onClick = {
                                        activeSubPage = entry.page
                                    }
                                )
                                if (idx < searchResults.lastIndex) ItemDivider(startIndent = 64.dp)
                            }
                        }
                    }
                } else {
                    // ---- Group 1: 来源 ----
                    val sourceSectionLabel = if (networkStatusLabel.isNotBlank()) {
                        "来源 · $networkStatusLabel"
                    } else "来源"
                    SettingsGroupLabel(sourceSectionLabel)
                    SettingsCardGroup {
                        preferences.servers.forEachIndexed { idx, server ->
                            val health = serverHealthMap[server.id]
                            val host = extractServerHost(server.baseUrl)
                            val subtitle = buildString {
                                if (totalTrackCount > 0 && server.enabled) {
                                    append("$totalTrackCount 首")
                                    if (preferences.lastLibrarySyncMs > 0L) {
                                        append(" · ${formatSyncTimeFriendly(preferences.lastLibrarySyncMs)}")
                                    }
                                } else {
                                    append(if (server.enabled) server.baseUrl else "已停用")
                                }
                            }
                            SettingsOverviewRow(
                                icon = Icons.Rounded.Dns,
                                iconBg = Color(0xFF3E6B52).copy(alpha = 0.16f),
                                iconTint = Color(0xFF3E6B52),
                                title = "$host · ${server.type.displayLabel}",
                                subtitle = subtitle,
                                badgeText = when {
                                    !server.enabled -> "停用"
                                    preferences.offlineModeEnabled -> "离线"
                                    health?.latencyMs != null -> "${health.latencyMs} ms"
                                    health != null && !health.isReachable -> "异常"
                                    else -> null
                                },
                                badgeColor = when {
                                    !server.enabled || preferences.offlineModeEnabled -> SaltTheme.colors.subText
                                    health?.latencyMs != null && health.latencyMs < 350L -> Color(0xFF2E7D32)
                                    health?.latencyMs != null -> Color(0xFFD97706)
                                    else -> Color(0xFFE53935)
                                },
                                onClick = { onEditServer(server) }
                            )
                            ItemDivider(startIndent = 64.dp)
                        }
                        SettingsOverviewRow(
                            icon = Icons.Rounded.Add,
                            iconBg = Color(0xFF4A6B5D).copy(alpha = 0.14f),
                            iconTint = Color(0xFF4A6B5D),
                            title = if (preferences.servers.isEmpty()) "添加音乐服务器" else "添加更多远程音乐源",
                            subtitle = "Navidrome · Jellyfin · WebDAV",
                            onClick = onAddServer
                        )
                        ItemDivider(startIndent = 64.dp)
                        SettingsOverviewRow(
                            icon = Icons.Rounded.Smartphone,
                            iconBg = Color(0xFF5D6B9E).copy(alpha = 0.15f),
                            iconTint = Color(0xFF5D6B9E),
                            title = "本地音乐库",
                            subtitle = if (!preferences.localEnabled) {
                                "已关闭"
                            } else {
                                "${preferences.localScanMode.label} · 过滤 ${preferences.localMinDurationSec} 秒以下"
                            },
                            onClick = { activeSubPage = SettingsSubPage.LOCAL_LIBRARY }
                        )
                    }

                    // ---- Group 2: 怎么听 ----
                    SettingsGroupLabel("怎么听")
                    SettingsCardGroup {
                        val playbackSub = buildString {
                            append(if (preferences.startupAutoResume) "打开时接着放" else "打开时摆好暂停")
                            append(" · ")
                            append(if (preferences.autoplayEnabled) "续播 ∞ 开" else "续播 关")
                            if (preferences.vivoOriginOsCardEnabled) append(" · 原子随身听")
                        }
                        SettingsOverviewRow(
                            icon = Icons.Rounded.PlayCircleOutline,
                            iconBg = Color(0xFFB59425).copy(alpha = 0.18f),
                            iconTint = Color(0xFF8A731F),
                            title = "播放",
                            subtitle = playbackSub,
                            onClick = { activeSubPage = SettingsSubPage.PLAYBACK }
                        )
                        ItemDivider(startIndent = 64.dp)
                        val soundSub = buildString {
                            append(
                                if (preferences.crossfadeDurationSec > 0) {
                                    "淡入淡出 ${preferences.crossfadeDurationSec} 秒"
                                } else "淡入淡出 关"
                            )
                            append(" · 音量均衡 ${preferences.replayGainMode.label}")
                        }
                        SettingsOverviewRow(
                            icon = Icons.Rounded.GraphicEq,
                            iconBg = Color(0xFFD99B26).copy(alpha = 0.18f),
                            iconTint = Color(0xFF9E6B0C),
                            title = "声音",
                            subtitle = soundSub,
                            onClick = { activeSubPage = SettingsSubPage.SOUND }
                        )
                        ItemDivider(startIndent = 64.dp)
                        val offlineBytes = offlineTracks.sumOf { it.fileSizeBytes }
                        val limitText = if (preferences.streamCacheLimitMb >= 1024) {
                            "${preferences.streamCacheLimitMb / 1024} GB"
                        } else "${preferences.streamCacheLimitMb} MB"
                        val offlineSub = buildString {
                            append(if (preferences.offlineModeEnabled) "离线" else "在线")
                            append(" · 下载 ${formatFileSize(offlineBytes)}")
                            append(" · 缓存 ${formatFileSize(streamCacheSizeBytes)} / $limitText")
                        }
                        SettingsOverviewRow(
                            icon = Icons.Rounded.DownloadDone,
                            iconBg = Color(0xFF2E6B4F).copy(alpha = 0.16f),
                            iconTint = Color(0xFF2E6B4F),
                            title = "下载与离线",
                            subtitle = offlineSub,
                            onClick = { activeSubPage = SettingsSubPage.OFFLINE_CACHE }
                        )
                    }

                    // ---- Group 3: 样子与页面 ----
                    SettingsGroupLabel("样子与页面")
                    SettingsCardGroup {
                        SettingsOverviewRow(
                            icon = Icons.Rounded.Palette,
                            iconBg = Color(0xFF7A6838).copy(alpha = 0.16f),
                            iconTint = Color(0xFF7A6838),
                            title = "外观",
                            subtitle = "${preferences.themeMode.label} · ${preferences.colorTheme.label} · ${preferences.cornerStyle.label}",
                            onClick = { activeSubPage = SettingsSubPage.APPEARANCE }
                        )
                        ItemDivider(startIndent = 64.dp)
                        SettingsOverviewRow(
                            icon = Icons.Rounded.Smartphone,
                            iconBg = Color(0xFF5A5243).copy(alpha = 0.16f),
                            iconTint = Color(0xFF5A5243),
                            title = "播放页",
                            subtitle = "${preferences.playerCoverStyle.label} · ${if (preferences.dynamicPlayerBackground) "封面流光" else "纯色"} · ${if (preferences.lyricAlignmentLeft) "居左歌词" else "居中歌词"}",
                            onClick = { activeSubPage = SettingsSubPage.NOW_PLAYING }
                        )
                        ItemDivider(startIndent = 64.dp)
                        val visibleHomeCount = HomeSectionKind.entries.size - preferences.hiddenHomeSections.size
                        SettingsOverviewRow(
                            icon = Icons.Rounded.Dashboard,
                            iconBg = Color(0xFF8A731F).copy(alpha = 0.16f),
                            iconTint = Color(0xFF8A731F),
                            title = "首页与底栏",
                            subtitle = "首页 $visibleHomeCount 块 · 支持排序与显隐 · 悬浮条 ${preferences.miniPlayerStyle.label}",
                            onClick = { activeSubPage = SettingsSubPage.HOME_LAYOUT }
                        )
                    }

                    // ---- Group 4: 智能与元数据 ----
                    SettingsGroupLabel("智能与元数据")
                    SettingsCardGroup {
                        SettingsOverviewRow(
                            icon = Icons.Rounded.AutoAwesome,
                            iconBg = Color(0xFF7C3AED).copy(alpha = 0.15f),
                            iconTint = Color(0xFF7C3AED),
                            title = "AI 智能歌单与翻译",
                            subtitle = if (preferences.hasDeepSeekConfigured) {
                                "DeepSeek 已配置 · ${preferences.deepSeekModel}"
                            } else "配置 DeepSeek Key 开启 AI 选曲与双语歌词",
                            onClick = { activeSubPage = SettingsSubPage.AI_CONFIG }
                        )
                        ItemDivider(startIndent = 64.dp)
                        SettingsOverviewRow(
                            icon = Icons.Rounded.Public,
                            iconBg = Color(0xFF00897B).copy(alpha = 0.15f),
                            iconTint = Color(0xFF00897B),
                            title = "元数据自动补全",
                            subtitle = if (preferences.metadataEnrichEnabled) {
                                "已开启 · 封面 / 歌词 / 歌手简介公开接口"
                            } else "已关闭",
                            onClick = { activeSubPage = SettingsSubPage.METADATA }
                        )
                    }

                    // ---- Group 5: 帮助与关于 ----
                    SettingsGroupLabel("帮助与关于")
                    SettingsCardGroup {
                        SettingsOverviewRow(
                            icon = Icons.AutoMirrored.Rounded.HelpOutline,
                            iconBg = Color(0xFF2E7D32).copy(alpha = 0.14f),
                            iconTint = Color(0xFF2E7D32),
                            title = "应用说明",
                            subtitle = "离线可看 · 在线/离线区别、手势与波形浮签、快捷磁贴",
                            onClick = { activeSubPage = SettingsSubPage.GUIDE }
                        )
                        ItemDivider(startIndent = 64.dp)
                        SettingsOverviewRow(
                            icon = Icons.Rounded.Info,
                            iconBg = Color(0xFF3E6B52).copy(alpha = 0.14f),
                            iconTint = Color(0xFF3E6B52),
                            title = "关于",
                            subtitle = "Helium Music v${BuildConfig.VERSION_NAME}",
                            badgeText = if (updateState.updateInfo?.hasUpdate == true) "新版本" else null,
                            badgeColor = SaltTheme.colors.highlight,
                            onClick = { activeSubPage = SettingsSubPage.ABOUT }
                        )
                    }
                }
            }
        } else {
            // ================= LEVEL 2: DEDICATED SUB-PAGES =================
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(bottom = 96.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 6.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = { activeSubPage = null }) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "返回设置",
                            tint = SaltTheme.colors.text
                        )
                    }
                    Text(
                        text = page.title,
                        fontSize = 19.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                when (page) {
                    SettingsSubPage.LOCAL_LIBRARY -> {
                        ItemOuterTitle(text = "本地曲库与扫描规则")
                        RoundedColumn {
                            ItemSwitcher(
                                state = preferences.localEnabled,
                                onChange = onToggleLocalEnabled,
                                text = "启用本地音乐库",
                                sub = "扫描本地音频并自动读取同目录 .lrc 及 FLAC/MP3 内嵌歌词"
                            )
                            if (preferences.localEnabled) {
                                ItemDivider()
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 10.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = "目录扫描模式",
                                        color = SaltTheme.colors.subText,
                                        style = SaltTheme.textStyles.sub
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        LocalScanMode.entries.forEach { mode ->
                                            FilterPill(
                                                label = mode.label,
                                                selected = preferences.localScanMode == mode,
                                                onClick = { onSelectLocalScanMode(mode) },
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                    }
                                    Text(
                                        text = "过滤短音频（屏蔽微信语音、铃声与提示音）",
                                        color = SaltTheme.colors.subText,
                                        style = SaltTheme.textStyles.sub
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        listOf(0 to "不限", 15 to "15秒+", 30 to "30秒+", 60 to "60秒+").forEach { (sec, label) ->
                                            FilterPill(
                                                label = label,
                                                selected = preferences.localMinDurationSec == sec,
                                                onClick = { onSelectLocalMinDurationSec(sec) },
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                    }
                                }
                                ItemDivider()
                                val activeList = when (preferences.localScanMode) {
                                    LocalScanMode.INCLUDE_ONLY -> preferences.localIncludedFolders
                                    LocalScanMode.EXCLUDE -> preferences.localExcludedFolders
                                    LocalScanMode.ALL -> emptyList()
                                }
                                Item(
                                    onClick = { showLocalFolderSheet = true },
                                    text = "管理本地扫描目录",
                                    sub = when (preferences.localScanMode) {
                                        LocalScanMode.ALL -> "当前扫描全部目录 · 点击可快速勾选指定或排除目录"
                                        LocalScanMode.INCLUDE_ONLY -> if (activeList.isEmpty()) "白名单未选目录（暂按全部扫描）" else "仅扫描已选的 ${activeList.size} 个目录"
                                        LocalScanMode.EXCLUDE -> if (activeList.isEmpty()) "尚未排除任何目录" else "已排除 ${activeList.size} 个目录"
                                    },
                                    iconPainter = rememberVectorPainter(Icons.Rounded.CreateNewFolder)
                                )
                            }
                            ItemDivider()
                            if (!hasLocalAudioPermission) {
                                Item(
                                    onClick = onRequestLocalPermission,
                                    text = "授予本地音频读取权限",
                                    sub = "尚未获取存储权限，点击授权",
                                    iconPainter = rememberVectorPainter(Icons.Rounded.FolderOpen)
                                )
                            } else {
                                Item(
                                    onClick = onRescanLocal,
                                    text = "重新扫描本地曲库",
                                    sub = "已授权，点击按当前目录规则刷新本地索引",
                                    iconPainter = rememberVectorPainter(Icons.Rounded.Refresh),
                                    arrowType = ItemArrowType.None
                                )
                            }
                        }
                    }

                    SettingsSubPage.PLAYBACK -> {
                        ItemOuterTitle(text = "启动与队列行为")
                        RoundedColumn {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "打开应用时恢复上次播放",
                                    color = SaltTheme.colors.subText,
                                    style = SaltTheme.textStyles.sub
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    FilterPill(
                                        label = "摆好暂停（默认）",
                                        selected = !preferences.startupAutoResume,
                                        onClick = { onToggleStartupAutoResume(false) },
                                        modifier = Modifier.weight(1f)
                                    )
                                    FilterPill(
                                        label = "直接接着放",
                                        selected = preferences.startupAutoResume,
                                        onClick = { onToggleStartupAutoResume(true) },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                            ItemDivider()
                            ItemSwitcher(
                                state = preferences.autoplayEnabled,
                                onChange = onToggleAutoplay,
                                text = "播完自动续播 (Autoplay ∞)",
                                sub = "队列即将播完时自动衔接 Navidrome / 曲库相似歌曲，音乐不断档"
                            )
                        }

                        ItemOuterTitle(text = "系统与外设协作")
                        RoundedColumn {
                            ItemSwitcher(
                                state = preferences.bluetoothLyricsEnabled,
                                onChange = onToggleBluetoothLyrics,
                                text = "蓝牙 / 车载歌词推送",
                                sub = "播放同步歌词时通过媒体元数据向蓝牙耳机或车机推送实时歌词"
                            )
                            ItemDivider()
                            ItemSwitcher(
                                state = preferences.vivoOriginOsCardEnabled,
                                onChange = onToggleVivoOriginOsCard,
                                text = "vivo 原子随身听 / 原子岛适配",
                                sub = "通过 vivo 私有协作协议同步歌词、当前队列、收藏与循环模式（vivo/iQOO 推荐开启）"
                            )
                            ItemDivider()
                            ItemInfo(
                                text = "提示：可在手机下拉控制中心编辑添加「Helium 恢复播放」快捷磁贴，不进 App 也能一键续播。",
                                infoType = ItemInfoType.Success
                            )
                        }
                    }

                    SettingsSubPage.SOUND -> {
                        ItemOuterTitle(text = "切歌过渡")
                        RoundedColumn {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "切歌淡入淡出",
                                    color = SaltTheme.colors.subText,
                                    style = SaltTheme.textStyles.sub
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    listOf(0 to "关闭", 2 to "2 秒", 4 to "4 秒", 6 to "6 秒").forEach { (sec, label) ->
                                        FilterPill(
                                            label = label,
                                            selected = preferences.crossfadeDurationSec == sec,
                                            onClick = { onSelectCrossfadeSec(sec) },
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                            }
                            if (preferences.crossfadeDurationSec > 0) {
                                ItemDivider()
                                ItemSwitcher(
                                    state = preferences.crossfadeSkipSameAlbum,
                                    onChange = onToggleCrossfadeSkipSameAlbum,
                                    text = "同专辑连播自动跳过淡入淡出",
                                    sub = "顺序听整张专辑或现场 Live 时保持曲目间原本衔接，不强行淡入淡出"
                                )
                            }
                        }

                        ItemOuterTitle(text = "响度与均衡")
                        RoundedColumn {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "ReplayGain 音量均衡",
                                    color = SaltTheme.colors.subText,
                                    style = SaltTheme.textStyles.sub
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    ReplayGainMode.entries.forEach { mode ->
                                        FilterPill(
                                            label = mode.label,
                                            selected = preferences.replayGainMode == mode,
                                            onClick = { onSelectReplayGainMode(mode) },
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                            }
                            ItemDivider()
                            ItemInfo(
                                text = "多频段硬件均衡器（EQ）可在播放页点击「⋯ → 均衡器」实时调节并试听。",
                                infoType = ItemInfoType.Success
                            )
                        }
                    }

                    SettingsSubPage.OFFLINE_CACHE -> {
                        val offlineBytes = offlineTracks.sumOf { it.fileSizeBytes }
                        ItemOuterTitle(text = "离线模式与曲库角标")
                        RoundedColumn {
                            ItemSwitcher(
                                state = preferences.offlineModeEnabled,
                                onChange = onToggleOfflineMode,
                                text = "纯离线模式",
                                sub = "不发任何网络请求，仅播放本地歌曲、已下载及已缓存的远程曲目"
                            )
                            ItemDivider()
                            ItemSwitcher(
                                state = preferences.showCacheBadgesOnline,
                                onChange = onToggleShowCacheBadgesOnline,
                                text = "在线时显示缓存与离线标记",
                                sub = "曲目旁区分展示「已下载」实心标与「已流缓存」空心圈标；离线/断网时不可播曲目自动置灰"
                            )
                        }

                        ItemOuterTitle(text = "离线下载与本机缓存")
                        RoundedColumn {
                            Item(
                                onClick = onOpenOfflineCenter,
                                text = "离线下载中心",
                                sub = buildString {
                                    append("已离线保存 ${offlineTracks.size} 首歌曲 · 共 ${formatFileSize(offlineBytes)}")
                                    if (activeOfflineTaskCount > 0) append(" · 队列 $activeOfflineTaskCount 项")
                                },
                                iconPainter = rememberVectorPainter(Icons.Rounded.DownloadDone)
                            )
                            ItemDivider()
                            Item(
                                onClick = onClearStreamCache,
                                text = "清理流媒体播放缓存",
                                sub = "当前已缓存 ${formatFileSize(streamCacheSizeBytes)}（按音质规格隔离缓存，上限 ${preferences.streamCacheLimitMb} MB）",
                                iconPainter = rememberVectorPainter(Icons.Rounded.DeleteSweep),
                                arrowType = ItemArrowType.None
                            )
                            ItemDivider()
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                listOf(512, 1024, 2048, 4096).forEach { mb ->
                                    val label = if (mb >= 1024) "${mb / 1024} GB" else "$mb MB"
                                    FilterPill(
                                        label = label,
                                        selected = preferences.streamCacheLimitMb == mb,
                                        onClick = { onSelectCacheLimitMb(mb) },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                            ItemDivider()
                            Item(
                                onClick = onClearCoverCache,
                                text = "清理封面图片缓存",
                                sub = "当前已缓存 ${formatFileSize(coverCacheSizeBytes)}（内存 + 256 MB 磁盘持久缓存）",
                                iconPainter = rememberVectorPainter(Icons.Rounded.DeleteSweep),
                                arrowType = ItemArrowType.None
                            )
                        }
                    }

                    SettingsSubPage.APPEARANCE -> {
                        ItemOuterTitle(text = "音乐氛围")
                        val v = preferences.visuals
                        RoundedColumn {
                            Column(Modifier.fillMaxWidth().musicSurface().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text("Helium Music", fontSize = 20.sp, fontWeight = FontWeight.Bold)
                                Text(if (v.fused) "融合底栏 · 播放与队列" else "悬浮播放栏 · " + preferences.miniPlayerStyle.label,
                                    color = SaltTheme.colors.highlight)
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    listOf("经典", "柔和取色", "沉浸取色").forEachIndexed { i,label ->
                                        com.helium.musicplayer.ui.components.FilterPill(label, v.mode == i, { onVisuals(v.copy(mode = i)) },Modifier.weight(1f))
                                    }
                                }
                                if (v.mode != 0) {
                                    Text("跟随封面取色，柔和使用浅色，沉浸使用深色。经典模式使用下方明暗设置。", color = SaltTheme.colors.subText, fontSize = 12.sp)
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        listOf("轻染", "适中", "浓郁").forEachIndexed { i,label ->
                                            com.helium.musicplayer.ui.components.FilterPill(label, v.strength == i+1, { onVisuals(v.copy(strength = i+1)) },Modifier.weight(1f))
                                        }
                                    }
                                }
                            }
                            if (v.mode != 0) ItemSwitcher(state = v.gradient, onChange = { onVisuals(v.copy(gradient = it)) }, text = "渐变背景")
                            ItemSwitcher(state = v.fused, onChange = { onVisuals(v.copy(fused = it)) }, text = "融合式底栏")
                            ItemSwitcher(state = v.swipe, onChange = { onVisuals(v.copy(swipe = it)) }, text = "曲库左滑加入歌单")
                        }
                        ItemOuterTitle(text = "圆角与形态风格")
                        RoundedColumn {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "卡片、按钮与悬浮条圆角程度",
                                    color = SaltTheme.colors.subText,
                                    style = SaltTheme.textStyles.sub
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    CornerStyle.entries.forEach { style ->
                                        FilterPill(
                                            label = style.label,
                                            selected = preferences.cornerStyle == style,
                                            onClick = { onSelectCornerStyle(style) },
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                                Text(
                                    text = preferences.cornerStyle.subtitle,
                                    color = SaltTheme.colors.subText,
                                    fontSize = 11.sp
                                )
                            }
                        }

                        ItemOuterTitle(text = "明暗模式与主题色")
                        RoundedColumn {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = "明暗模式",
                                    color = SaltTheme.colors.subText,
                                    style = SaltTheme.textStyles.sub
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    ThemeMode.entries.forEach { mode ->
                                        FilterPill(
                                            label = mode.label,
                                            selected = preferences.themeMode == mode,
                                            onClick = { onSelectThemeMode(mode) }
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "主题配色",
                                    color = SaltTheme.colors.subText,
                                    style = SaltTheme.textStyles.sub
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    AppColorTheme.entries.forEach { palette ->
                                        val selected = preferences.colorTheme == palette
                                        val swatchColor = Color(
                                            if (SaltTheme.configs.isDarkTheme) palette.darkAccentHex
                                            else palette.lightAccentHex
                                        )
                                        val swatchShape = corners.smallShape
                                        Row(
                                            modifier = Modifier
                                                .bouncyClickable { onSelectColorTheme(palette) }
                                                .clip(swatchShape)
                                                .background(
                                                    if (selected) swatchColor.copy(alpha = 0.16f)
                                                    else SaltTheme.colors.background
                                                )
                                                .border(
                                                    width = if (selected) 1.5.dp else Dp.Hairline,
                                                    color = if (selected) swatchColor else SaltTheme.colors.stroke,
                                                    shape = swatchShape
                                                )
                                                .padding(horizontal = 10.dp, vertical = 7.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(14.dp)
                                                    .clip(CircleShape)
                                                    .background(swatchColor)
                                            )
                                            Text(
                                                text = palette.label,
                                                fontSize = 12.sp,
                                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                                color = if (selected) swatchColor else SaltTheme.colors.text
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    SettingsSubPage.NOW_PLAYING -> {
                        ItemOuterTitle(text = "封面风格与背景")
                        RoundedColumn {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = "播放页封面样式（也可在播放页右上角实时切换）",
                                    color = SaltTheme.colors.subText,
                                    style = SaltTheme.textStyles.sub
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    PlayerCoverStyle.entries.forEach { style ->
                                        FilterPill(
                                            label = style.label,
                                            selected = preferences.playerCoverStyle == style,
                                            onClick = { onSelectCoverStyle(style) }
                                        )
                                    }
                                }
                            }
                            ItemDivider()
                            Column(Modifier.fillMaxWidth().padding(14.dp)) {
                                Text("播放进度条", fontWeight = FontWeight.SemiBold)
                                val choice = preferences.visuals.seekStyle.takeIf { it >= 0 }
                                    ?: if (preferences.playerCoverStyle == PlayerCoverStyle.MINIMAL) 0 else 1
                                repeat(2) { row ->
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        repeat(2) { col ->
                                            val style = 2 * row + col
                                            val selected = choice == style
                                            val ink = SaltTheme.colors.highlight
                                            Column(Modifier.weight(1f).padding(top = 8.dp)
                                                .clip(com.helium.musicplayer.ui.theme.LocalHeliumCorners.current.smallShape)
                                                .background(ink.copy(alpha = if (selected) .14f else .04f))
                                                .clickable { onVisuals(preferences.visuals.copy(seekStyle = style)) }.padding(12.dp)) {
                                                androidx.compose.foundation.Canvas(Modifier.fillMaxWidth().height(28.dp)) {
                                                    val cap = androidx.compose.ui.graphics.StrokeCap.Round
                                                    if (style == 1 || style == 3) repeat(24) { i ->
                                                        val h = if (style == 3) 6.dp.toPx() else (2 + (i*7)%9).dp.toPx()
                                                        val x = size.width * (i+.5f)/24
                                                        drawLine(ink.copy(alpha = if (i < 10) 1f else .28f), center.copy(x=x,y=center.y-h), center.copy(x=x,y=center.y+h), 2.dp.toPx(),cap)
                                                    } else {
                                                        val width = (if (style == 0) 3.dp else 8.dp).toPx()
                                                        drawLine(ink.copy(alpha=.28f),center.copy(x=0f),center.copy(x=size.width),width,cap)
                                                        drawLine(ink,center.copy(x=0f),center.copy(x=size.width*.4f),width,cap)
                                                        if (style == 0) drawCircle(ink,5.dp.toPx(),center.copy(x=size.width*.4f))
                                                    }
                                                }
                                                Text(listOf("默认","波形","胶囊","分段律动")[style] + if (selected) "  ✓" else "",color=if (selected) ink else SaltTheme.colors.text)
                                            }
                                        }
                                    }
                                }
                            }
                            ItemDivider()
                            ItemSwitcher(
                                state = preferences.dynamicPlayerBackground,
                                onChange = onToggleDynamicPlayerBg,
                                text = "播放页封面取色流光背景",
                                sub = "根据当前专辑封面主色调动态渲染柔和渐变背景"
                            )
                            ItemDivider()
                            ItemSwitcher(
                                state = preferences.lyricAlignmentLeft,
                                onChange = onToggleLyricAlignmentLeft,
                                text = "歌词居左大字呼吸排版",
                                sub = "关闭后居中显示"
                            )
                            val appearance = preferences.lyricAppearance
                            Column(Modifier.fillMaxWidth().musicSurface().padding(16.dp),
                                horizontalAlignment = if (preferences.lyricAlignmentLeft) Alignment.Start else Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(appearance.gap.dp)) {
                                Text("歌词预览", fontSize = 12.sp, color = SaltTheme.colors.subText)
                                Text("听见此刻", fontSize = appearance.size.sp,
                                    fontWeight = if (appearance.bold) FontWeight.Bold else FontWeight.Normal, color = SaltTheme.colors.highlight)
                                Text("下一行歌词", fontSize = (appearance.size - 3).sp, color = SaltTheme.colors.subText)
                            }
                            ItemSwitcher(state = appearance.bold, onChange = { onLyricAppearance(appearance.copy(bold = it)) },
                                text = "当前歌词加粗", sub = "适用于歌词聚焦和完整歌词")
                            ItemSwitcher(state = appearance.preview, onChange = { onLyricAppearance(appearance.copy(preview = it)) },
                                text = "封面下方显示歌词", sub = "经典、黑胶与 CD 模式显示当前行")
                            ItemSwitcher(state = preferences.detailedRows, onChange = onDetailedRows,
                                text = "详细歌曲列表", sub = "曲库中显示来源、音频格式和码率")
                            listOf("歌词字号" to appearance.size, "歌词间距" to appearance.gap).forEachIndexed { i, (label, value) ->
                                Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Text(label, modifier = Modifier.weight(1f))
                                    listOf(-2, 2).forEach { offset ->
                                        if (offset > 0) Text(value.toString())
                                        androidx.compose.material3.TextButton({
                                            onLyricAppearance(if (i == 0) appearance.copy(size = value + offset)
                                                else appearance.copy(gap = value + offset))
                                        }, enabled = value + offset in (if (i == 0) 14..28 else 8..24)) {
                                            Text(if (offset > 0) "＋" else "－")
                                        }
                                    }
                                }
                            }
                        }
                    }

                    SettingsSubPage.HOME_LAYOUT -> {
                        ItemOuterTitle(text = "长按拖动调整顺序")
                        RoundedColumn {
                            preferences.homeSectionOrder.forEachIndexed { idx, section ->
                                val isVisible = section !in preferences.hiddenHomeSections
                                var drag by remember(section) { mutableStateOf(0f) }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .graphicsLayer { translationY = drag; alpha = if (drag == 0f) 1f else .8f }
                                        .pointerInput(section,idx,preferences.homeSectionOrder) {
                                            detectDragGesturesAfterLongPress(
                                                onDragCancel = { drag = 0f },
                                                onDragEnd = {
                                                    val offset = kotlin.math.round(drag / size.height.coerceAtLeast(1)).toInt()
                                                    onMoveHomeSection(idx, (idx + offset).coerceIn(0,preferences.homeSectionOrder.lastIndex))
                                                    drag = 0f
                                                }) { change, amount -> change.consume(); drag += amount.y }
                                        }
                                        .padding(horizontal = 14.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    IconButton(
                                        onClick = { onToggleHomeSectionVisible(section) },
                                        modifier = Modifier.size(34.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (isVisible) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff,
                                            contentDescription = if (isVisible) "隐藏" else "显示",
                                            tint = if (isVisible) SaltTheme.colors.highlight else SaltTheme.colors.subText,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = section.label,
                                            fontWeight = FontWeight.Medium,
                                            color = if (isVisible) SaltTheme.colors.text else SaltTheme.colors.subText
                                        )
                                        Text(
                                            text = section.subtitle,
                                            color = SaltTheme.colors.subText,
                                            fontSize = 11.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    IconButton(
                                        enabled = idx > 0,
                                        onClick = { onMoveHomeSection(idx, idx - 1) },
                                        modifier = Modifier.size(32.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.ArrowUpward,
                                            contentDescription = "上移",
                                            tint = if (idx > 0) SaltTheme.colors.text else SaltTheme.colors.subText.copy(alpha = 0.25f),
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    IconButton(
                                        enabled = idx < preferences.homeSectionOrder.lastIndex,
                                        onClick = { onMoveHomeSection(idx, idx + 1) },
                                        modifier = Modifier.size(32.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.ArrowDownward,
                                            contentDescription = "下移",
                                            tint = if (idx < preferences.homeSectionOrder.lastIndex) SaltTheme.colors.text else SaltTheme.colors.subText.copy(alpha = 0.25f),
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                                if (idx < preferences.homeSectionOrder.lastIndex) {
                                    ItemDivider(startIndent = 54.dp)
                                }
                            }
                            ItemDivider()
                            Item(
                                onClick = onResetHomeLayout,
                                text = "恢复默认首页布局",
                                sub = "显示全部板块并重置默认顺序",
                                iconPainter = rememberVectorPainter(Icons.Rounded.Refresh),
                                arrowType = ItemArrowType.None
                            )
                        }

                        ItemOuterTitle(text = "底部悬浮播放条")
                        RoundedColumn {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "悬浮播放条（Music Bar）样式",
                                    color = SaltTheme.colors.subText,
                                    style = SaltTheme.textStyles.sub
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    MiniPlayerStyle.entries.forEach { style ->
                                        FilterPill(
                                            label = style.label,
                                            selected = preferences.miniPlayerStyle == style,
                                            onClick = { onSelectMiniPlayerStyle(style) }
                                        )
                                    }
                                }
                                Text(
                                    text = preferences.miniPlayerStyle.subtitle,
                                    color = SaltTheme.colors.subText,
                                    fontSize = 11.sp
                                )
                            }
                            ItemDivider()
                            ItemSwitcher(
                                state = preferences.miniPlayerLyricsEnabled,
                                onChange = onToggleMiniPlayerLyrics,
                                text = "底部播控栏显示实时歌词",
                                sub = "播放含同步歌词的歌曲时，在底部音乐条中实时展示当前歌词"
                            )
                        }
                    }

                    SettingsSubPage.AI_CONFIG -> {
                        ItemOuterTitle(text = "DeepSeek 接口配置")
                        RoundedColumn {
                            Item(
                                onClick = { showAdvancedAi = !showAdvancedAi },
                                text = if (preferences.hasDeepSeekConfigured) "DeepSeek 已配置" else "配置 DeepSeek API",
                                sub = if (preferences.hasDeepSeekConfigured) {
                                    "模型：${preferences.deepSeekModel} · 候选池上限 ${preferences.deepSeekCandidateLimit} 首（点击展开高级选项）"
                                } else {
                                    "填写 API Key 后可根据常听曲目或场景自动策划歌单、翻译歌词与听歌点评"
                                },
                                iconPainter = rememberVectorPainter(Icons.Rounded.AutoAwesome),
                                tag = if (preferences.hasDeepSeekConfigured) "已启用" else null
                            )
                            ItemDivider()
                            ItemEditPassword(
                                text = dsApiKey,
                                onChange = { dsApiKey = it },
                                hint = "DeepSeek API Key（sk-...）"
                            )
                            if (showAdvancedAi) {
                                ItemDivider()
                                ItemEdit(
                                    text = dsBaseUrl,
                                    onChange = { dsBaseUrl = it },
                                    hint = "接口地址（默认 https://api.deepseek.com）"
                                )
                                ItemDivider()
                                ItemEdit(
                                    text = dsModel,
                                    onChange = { dsModel = it },
                                    hint = "模型名称（如 deepseek-chat / deepseek-reasoner）"
                                )
                            }
                            ItemDivider()
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "AI 选曲候选池上限（越大覆盖越全）",
                                    color = SaltTheme.colors.subText,
                                    style = SaltTheme.textStyles.sub
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    listOf(300, 450, 500).forEach { limit ->
                                        FilterPill(
                                            label = "$limit 首",
                                            selected = dsCandidateLimit == limit,
                                            onClick = { dsCandidateLimit = limit },
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Button(
                                        onClick = {
                                            if (!isTestingAi) {
                                                scope.launch {
                                                    isTestingAi = true
                                                    aiTestMessage = null
                                                    val res = onTestDeepSeekConnection(dsApiKey, dsBaseUrl, dsModel)
                                                    isTestingAi = false
                                                    aiTestMessage = res.fold(
                                                        onSuccess = { true to it },
                                                        onFailure = { false to (it.message ?: "连接失败") }
                                                    )
                                                }
                                            }
                                        },
                                        text = if (isTestingAi) "测试中..." else "测试连接",
                                        type = ButtonType.Sub,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Button(
                                        onClick = {
                                            onSaveDeepSeekConfig(dsApiKey, dsBaseUrl, dsModel, dsCandidateLimit)
                                        },
                                        text = "保存配置",
                                        type = ButtonType.Highlight,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                aiTestMessage?.let { (ok, msg) ->
                                    ItemInfo(
                                        text = msg,
                                        infoType = if (ok) ItemInfoType.Success else ItemInfoType.Warning
                                    )
                                }
                            }
                            ItemDivider()
                            var showAiLogsDialog by remember { mutableStateOf(false) }
                            Item(
                                onClick = { showAiLogsDialog = true },
                                text = "查看 AI 调用诊断日志",
                                sub = "排查 DeepSeek 歌单生成报错、查看原始返回与复制日志",
                                iconPainter = rememberVectorPainter(Icons.Rounded.AutoAwesome)
                            )
                            if (showAiLogsDialog) {
                                com.helium.musicplayer.ui.components.AiDiagnosticsLogDialog(
                                    onDismiss = { showAiLogsDialog = false }
                                )
                            }
                        }
                    }

                    SettingsSubPage.METADATA -> {
                        val v = preferences.visuals
                        var coverTemplate by remember(v.coverTemplate) { mutableStateOf(v.coverTemplate) }
                        var extras by remember(v.extraLyrics) { mutableStateOf(v.extraLyrics) }
                        var audioKey by remember(v.audioDbKey) { mutableStateOf(v.audioDbKey) }
                        ItemOuterTitle(text = "中文歌词显示 · 本地转换，不改原文")
                        RoundedColumn {
                            Row(Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                                listOf("原文","简体","繁体").forEachIndexed { i, label ->
                                    FilterPill(label, i == v.script, { onVisuals(v.copy(script=i)) }, Modifier.weight(1f))
                                }
                            }
                            ItemSwitcher(state=v.bioSimplified,onChange={ onVisuals(v.copy(bioSimplified=it)) },text="歌手简介优先简体")
                        }
                        ItemOuterTitle(text = "封面来源 · 按选中顺序查询 iTunes")
                        RoundedColumn {
                            val regions = v.regions.split(",").filter { it.isNotEmpty() }
                            FlowRow(Modifier.fillMaxWidth().padding(12.dp),horizontalArrangement=Arrangement.spacedBy(6.dp)) {
                                listOf("cn" to "中国","tw" to "台湾","hk" to "香港","us" to "美国","jp" to "日本").forEach { (code,label) ->
                                    val selected = code in regions
                                    FilterPill(if (selected) "${regions.indexOf(code)+1} $label" else label, selected, {
                                        val next = if (selected) regions-code else regions+code
                                        onVisuals(v.copy(regions=next.joinToString(",")))
                                    })
                                }
                            }
                            ItemSwitcher(state=v.deezerCover,onChange={ onVisuals(v.copy(deezerCover=it)) },text="Deezer 封面候选")
                        }
                        ItemOuterTitle(text = "曲库维护")
                        RoundedColumn {
                            ItemSwitcher(state=v.wifiOnly,onChange={ onVisuals(v.copy(wifiOnly=it)) },text="仅在 Wi-Fi 下批量补全")
                            Column(Modifier.fillMaxWidth().padding(horizontal=14.dp)) {
                                Text(maintenance.ifBlank { "仅扫描当前曲库。补全时先检查原有歌词，再向已启用的来源查询缺失项。" },fontSize=13.sp,color=SaltTheme.colors.subText)
                                Row {
                                    androidx.compose.material3.TextButton({ onCheckMetadata(false) }) { Text("本地扫描") }
                                    androidx.compose.material3.TextButton({ onCheckMetadata(true) }) { Text("批量补全") }
                                    if (maintenance.startsWith("补全中")) androidx.compose.material3.TextButton(onStopMaintenance) { Text("取消") }
                                }
                            }
                        }
                        ItemOuterTitle(text = "元数据补全")
                        RoundedColumn {
                            ItemSwitcher(
                                state = preferences.metadataEnrichEnabled,
                                onChange = {
                                    onUpdateMetadataEnrich(it, null, null, null, null, null, null, null, null, null, null)
                                },
                                text = "缺失元数据自动补全",
                                sub = "仅在曲库原数据缺失时按需查询公开接口并缓存到本地，不覆盖已有数据"
                            )
                            if (preferences.metadataEnrichEnabled) {
                                ItemDivider()
                                ItemSwitcher(
                                    state = preferences.enrichCoversEnabled,
                                    onChange = {
                                        onUpdateMetadataEnrich(null, it, null, null, null, null, null, null, null, null, null)
                                    },
                                    text = "补全缺失专辑封面",
                                    sub = "iTunes Search 高清封面 + MusicBrainz / Cover Art Archive"
                                )
                                ItemDivider()
                                ItemSwitcher(
                                    state = preferences.enrichLyricsEnabled,
                                    onChange = {
                                        onUpdateMetadataEnrich(null, null, it, null, null, null, null, null, null, null, null)
                                    },
                                    text = "补全缺失同步歌词",
                                    sub = "LRCLIB 免费开源 LRC 歌词库（支持自定义接口优先）"
                                )
                                ItemDivider()
                                ItemSwitcher(
                                    state = preferences.enrichArtistInfoEnabled,
                                    onChange = {
                                        onUpdateMetadataEnrich(null, null, null, it, null, null, null, null, null, null, null)
                                    },
                                    text = "补全歌手头像与简介",
                                    sub = "Deezer 公开头像 + 维基百科中文/英文歌手简介"
                                )
                                ItemDivider()
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 10.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = "启用的公开接口（点击切换）",
                                        color = SaltTheme.colors.subText,
                                        style = SaltTheme.textStyles.sub
                                    )
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        FilterPill(
                                            label = "LRCLIB 歌词",
                                            selected = preferences.enrichUseLrclib,
                                            onClick = {
                                                onUpdateMetadataEnrich(null, null, null, null, !preferences.enrichUseLrclib, null, null, null, null, null, null)
                                            }
                                        )
                                        FilterPill(
                                            label = "iTunes 封面",
                                            selected = preferences.enrichUseItunes,
                                            onClick = {
                                                onUpdateMetadataEnrich(null, null, null, null, null, !preferences.enrichUseItunes, null, null, null, null, null)
                                            }
                                        )
                                        FilterPill(
                                            label = "MusicBrainz",
                                            selected = preferences.enrichUseMusicBrainz,
                                            onClick = {
                                                onUpdateMetadataEnrich(null, null, null, null, null, null, !preferences.enrichUseMusicBrainz, null, null, null, null)
                                            }
                                        )
                                        FilterPill(
                                            label = "Deezer 头像",
                                            selected = preferences.enrichUseDeezer,
                                            onClick = {
                                                onUpdateMetadataEnrich(null, null, null, null, null, null, null, !preferences.enrichUseDeezer, null, null, null)
                                            }
                                        )
                                        FilterPill(
                                            label = "维基百科简介",
                                            selected = preferences.enrichUseWikipedia,
                                            onClick = {
                                                onUpdateMetadataEnrich(null, null, null, null, null, null, null, null, !preferences.enrichUseWikipedia, null, null)
                                            }
                                        )
                                    }
                                }
                                ItemDivider()
                                Item(
                                    onClick = { showAdvancedMetadata = !showAdvancedMetadata },
                                    text = "自定义接口 / Last.fm Key（可选）",
                                    sub = if (preferences.customLyricsApiUrl.isNotBlank() || preferences.lastFmApiKey.isNotBlank()) {
                                        "已配置扩展元数据接口（点击展开编辑）"
                                    } else {
                                        "选填自定义 LRC 歌词网关或 Last.fm API Key"
                                    },
                                    iconPainter = rememberVectorPainter(Icons.Rounded.Public)
                                )
                                if (showAdvancedMetadata) {
                                    ItemDivider()
                                    ItemEdit(
                                        text = customLyricsUrlInput,
                                        onChange = { customLyricsUrlInput = it },
                                        hint = "自定义歌词 URL（支持 {title} {artist} {album}）"
                                    )
                                    ItemDivider()
                                    ItemEditPassword(
                                        text = audioKey, onChange = { audioKey = it }, hint = "TheAudioDB v1 Key · 歌手写真与专辑封面")
                                    ItemEdit(text = coverTemplate, onChange = { coverTemplate = it },
                                        hint = "封面 HTTPS 接口 · {title} {artist}")
                                    ItemEdit(text = extras, onChange = { extras = it },
                                        hint = "更多歌词接口 · 用英文分号分隔")
                                    ItemEditPassword(
                                        text = lastFmKeyInput,
                                        onChange = { lastFmKeyInput = it },
                                        hint = "可选 Last.fm API Key"
                                    )
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 14.dp, vertical = 8.dp),
                                        horizontalArrangement = Arrangement.End
                                    ) {
                                        Button(
                                            onClick = {
                                                onVisuals(v.copy(coverTemplate=coverTemplate.trim(),audioDbKey=audioKey.trim(),extraLyrics=extras.trim()))
                                                onUpdateMetadataEnrich(
                                                    null, null, null, null, null, null, null, null, null,
                                                    customLyricsUrlInput,
                                                    lastFmKeyInput
                                                )
                                            },
                                            text = "保存接口配置",
                                            type = ButtonType.Highlight
                                        )
                                    }
                                }
                                ItemDivider()
                                Item(
                                    onClick = onClearMetadataEnrichCache,
                                    text = "清空已补全元数据缓存",
                                    sub = "清空本地缓存的公开接口封面、歌词与歌手简介",
                                    iconPainter = rememberVectorPainter(Icons.Rounded.DeleteSweep),
                                    arrowType = ItemArrowType.None
                                )
                            }
                        }
                    }

                    SettingsSubPage.GUIDE -> {
                        ItemOuterTitle(text = "核心功能与手势指南（断网也能看）")
                        RoundedColumn {
                            GuideArticleItem(
                                title = "在线、连接中断、离线模式的区别",
                                body = "点首页左上角状态胶囊可随时打开状态卡片：\n• 已连接：正常联网播放并自动缓存听过的歌；\n• 连接中断：网络异常时自动切换，已下载/缓存的歌照常播，恢复后自动续连；\n• 离线模式：由你手动开启，零网络请求，适合飞行或省流量。"
                            )
                            ItemDivider()
                            GuideArticleItem(
                                title = "波形进度条拖动看歌词与「上滑取消」",
                                body = "在播放页按住波形横向拖动，上方会浮现当前时间戳和对应歌词（含译文）。如果只想预览后面的歌词而不跳转播放进度，拖动时手指往上滑一点，气泡变为「松手不跳转」后松手即可留在原处。"
                            )
                            ItemDivider()
                            GuideArticleItem(
                                title = "长按曲目面板与即时开混音",
                                body = "在曲库、歌单、专辑或最近播放中长按任意歌曲（或点击右侧更多按钮）可唤出统一底部操作面板，支持一键「以这首开混音」或「开这位歌手的混音」。"
                            )
                            ItemDivider()
                            GuideArticleItem(
                                title = "手机下拉快捷磁贴「恢复播放」",
                                body = "在系统快捷设置面板点编辑，将「Helium 恢复播放」拖入常用区，不打开 App 也能直接从上次听的地方接着播。"
                            )
                        }
                    }

                    SettingsSubPage.ABOUT -> {
                        ItemOuterTitle(text = "版本与更新")
                        RoundedColumn {
                            ItemSwitcher(
                                state = preferences.autoCheckUpdates,
                                onChange = onToggleAutoCheckUpdates,
                                text = "启动时自动检测更新",
                                sub = "开启后应用启动时自动检查 GitHub Release 新版本，关闭后仅在手动点击时检查"
                            )
                            ItemDivider()
                            Item(
                                onClick = onCheckForUpdates,
                                text = if (updateState.isChecking) "正在检查更新..." else "检查更新（GitHub Release）",
                                sub = updateState.statusText
                                    ?: "当前版本 v${BuildConfig.VERSION_NAME}，点击检查最新版本",
                                tag = if (updateState.updateInfo?.hasUpdate == true) {
                                    updateState.updateInfo.latestVersion
                                } else null,
                                iconPainter = rememberVectorPainter(Icons.Rounded.Refresh)
                            )
                            ItemDivider()
                            ItemValue(
                                text = "版本",
                                sub = "v${BuildConfig.VERSION_NAME} (Android · 含桌面小组件、快捷磁贴与 Android Auto)"
                            )
                            ItemDivider()
                            ItemValue(
                                text = "支持协议",
                                sub = "本地指定目录 · Navidrome · Jellyfin · WebDAV"
                            )
                            ItemDivider()
                            ItemValue(
                                text = "技术栈",
                                sub = "Kotlin · Jetpack Compose · Salt UI · Media3 · Room"
                            )
                        }
                    }
                }
            }
        }
    }

    if (showLocalFolderSheet) {
        ModalBottomSheet(
            onDismissRequest = { showLocalFolderSheet = false },
            containerColor = SaltTheme.colors.subBackground,
            shape = corners.sheetShape
        ) {
            val isExcludeMode = preferences.localScanMode == LocalScanMode.EXCLUDE
            val selectedFolders = if (isExcludeMode) preferences.localExcludedFolders else preferences.localIncludedFolders

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Column {
                    Text(
                        text = if (isExcludeMode) "排除以下目录（黑名单）" else "仅扫描以下目录（白名单）",
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp
                    )
                    Text(
                        text = "勾选已有音频文件夹，或从系统文件管理器添加任意目录",
                        color = SaltTheme.colors.subText,
                        fontSize = 11.sp
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterPill(
                        label = "白名单（仅扫描）",
                        selected = !isExcludeMode,
                        onClick = { onSelectLocalScanMode(LocalScanMode.INCLUDE_ONLY) },
                        modifier = Modifier.weight(1f)
                    )
                    FilterPill(
                        label = "黑名单（排除）",
                        selected = isExcludeMode,
                        onClick = { onSelectLocalScanMode(LocalScanMode.EXCLUDE) },
                        modifier = Modifier.weight(1f)
                    )
                }

                val safEntries = selectedFolders.filter { it.startsWith("content://") }
                if (safEntries.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "已添加的自定义 SAF 目录（支持 .nomedia 与 SD 卡）",
                            color = SaltTheme.colors.subText,
                            fontSize = 11.sp
                        )
                        safEntries.forEach { uriStr ->
                            val label = LocalMusicSource.extractRelativePathFromTreeUri(uriStr)
                                ?: uriStr.substringAfterLast("%3A").ifBlank { "自定义目录" }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(corners.smallShape)
                                    .background(SaltTheme.colors.highlight.copy(alpha = 0.12f))
                                    .clickable {
                                        val next = selectedFolders.filterNot { it == uriStr }
                                        if (isExcludeMode) onUpdateLocalExcludedFolders(next)
                                        else onUpdateLocalIncludedFolders(next)
                                    }
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckBox,
                                    contentDescription = null,
                                    tint = SaltTheme.colors.highlight,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "📁 $label（点击移除）",
                                    fontSize = 12.sp,
                                    color = SaltTheme.colors.text,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 280.dp)
                        .clip(corners.cardShape)
                        .musicSurface()
                        .border(Dp.Hairline, SaltTheme.colors.stroke, corners.cardShape)
                ) {
                    if (discoveredFolders.isEmpty()) {
                        item {
                            Text(
                                text = "暂未发现包含音频的本地文件夹，请点击下方通过系统选择器添加目录",
                                color = SaltTheme.colors.subText,
                                fontSize = 12.sp,
                                modifier = Modifier.padding(14.dp)
                            )
                        }
                    } else {
                        items(discoveredFolders, key = { it.path }) { folder ->
                            val checked = selectedFolders.any { it.equals(folder.path, ignoreCase = true) }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        val next = if (checked) {
                                            selectedFolders.filterNot { it.equals(folder.path, ignoreCase = true) }
                                        } else {
                                            if (!isExcludeMode && preferences.localScanMode == LocalScanMode.ALL) {
                                                onSelectLocalScanMode(LocalScanMode.INCLUDE_ONLY)
                                            }
                                            selectedFolders + folder.path
                                        }
                                        if (isExcludeMode) onUpdateLocalExcludedFolders(next)
                                        else onUpdateLocalIncludedFolders(next)
                                    }
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = if (checked) Icons.Rounded.CheckBox else Icons.Rounded.CheckBoxOutlineBlank,
                                    contentDescription = null,
                                    tint = if (checked) SaltTheme.colors.highlight else SaltTheme.colors.subText,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = folder.displayName,
                                        fontSize = 13.sp,
                                        fontWeight = if (checked) FontWeight.SemiBold else FontWeight.Normal,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${folder.trackCount} 个音频文件",
                                        color = SaltTheme.colors.subText,
                                        fontSize = 11.sp
                                    )
                                }
                            }
                            ItemDivider(startIndent = 40.dp)
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = { safFolderLauncher.launch(null) },
                        text = "系统选择自定义目录",
                        type = ButtonType.Sub,
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        onClick = {
                            showLocalFolderSheet = false
                            onRescanLocal()
                        },
                        text = "完成并扫描",
                        type = ButtonType.Highlight,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun SettingsGroupLabel(text: String) {
    Text(
        text = text,
        color = SaltTheme.colors.subText,
        fontSize = 12.sp,
        fontWeight = FontWeight.Medium,
        modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 6.dp)
    )
}

@Composable
private fun SettingsCardGroup(content: @Composable () -> Unit) {
    val corners = LocalHeliumCorners.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp)
            .clip(corners.cardShape)
            .background(SaltTheme.colors.subBackground)
            .border(Dp.Hairline, SaltTheme.colors.stroke, corners.cardShape)
    ) {
        content()
    }
}

@Composable
private fun SettingsOverviewRow(
    icon: ImageVector,
    iconBg: Color,
    iconTint: Color,
    title: String,
    subtitle: String,
    badgeText: String? = null,
    badgeColor: Color = Color(0xFF2E7D32),
    onClick: () -> Unit
) {
    val corners = LocalHeliumCorners.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(CircleShape)
                .background(iconBg),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(20.dp)
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (subtitle.isNotBlank()) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    color = SaltTheme.colors.subText,
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        if (!badgeText.isNullOrBlank()) {
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = badgeText,
                color = badgeColor,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier
                    .clip(corners.pillShape)
                    .background(badgeColor.copy(alpha = 0.13f))
                    .padding(horizontal = 8.dp, vertical = 3.dp)
            )
        }
        Spacer(modifier = Modifier.width(4.dp))
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = null,
            tint = SaltTheme.colors.subText.copy(alpha = 0.6f),
            modifier = Modifier.size(18.dp)
        )
    }
}

@Composable
private fun GuideArticleItem(title: String, body: String) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            text = title,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = body,
            color = SaltTheme.colors.subText,
            fontSize = 12.5.sp,
            lineHeight = 19.sp
        )
    }
}
