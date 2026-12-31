@file:OptIn(androidx.compose.animation.ExperimentalSharedTransitionApi::class)
package com.helium.musicplayer.ui

import com.helium.musicplayer.ui.theme.musicSurface

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.PersonOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.helium.musicplayer.core.model.ServerConfig
import com.helium.musicplayer.core.model.Track
import com.helium.musicplayer.ui.components.AddToPlaylistSheet
import com.helium.musicplayer.ui.components.SaveList
import com.helium.musicplayer.ui.components.SaveListDialog
import com.helium.musicplayer.data.updated
import com.helium.musicplayer.ui.components.AiPlaylistSheet
import com.helium.musicplayer.ui.components.AudioSpecsDialog
import com.helium.musicplayer.ui.components.MiniPlayerBar
import com.helium.musicplayer.ui.components.MonthlyReportSheet
import com.helium.musicplayer.ui.components.formatFileSize
import com.helium.musicplayer.ui.screens.AlbumDetailScreen
import com.helium.musicplayer.ui.screens.ArtistDetailScreen
import com.helium.musicplayer.ui.screens.FavoriteAlbumsScreen
import com.helium.musicplayer.ui.screens.FavoriteArtistsScreen
import com.helium.musicplayer.ui.screens.FavoriteTracksScreen
import com.helium.musicplayer.ui.screens.HomeScreen
import com.helium.musicplayer.ui.screens.Rediscovery
import com.helium.musicplayer.ui.screens.RediscoveryScreen
import com.helium.musicplayer.ui.screens.LibraryScreen
import com.helium.musicplayer.ui.screens.NowPlayingScreen
import com.helium.musicplayer.ui.screens.OfflineCenterScreen
import com.helium.musicplayer.ui.screens.PlaylistDetailScreen
import com.helium.musicplayer.ui.screens.PlaylistsTabScreen
import com.helium.musicplayer.ui.screens.RecentPlaysScreen
import com.helium.musicplayer.ui.screens.SearchScreen
import com.helium.musicplayer.ui.screens.ServerEditorScreen
import com.helium.musicplayer.ui.screens.SettingsScreen
import com.helium.musicplayer.ui.theme.HeliumTheme
import com.helium.musicplayer.ui.theme.LocalHeliumCorners
import com.helium.musicplayer.ui.theme.MotionTokens
import com.helium.musicplayer.ui.theme.rememberReducedMotionEnabled
import com.moriafly.salt.ui.SaltTheme
import com.moriafly.salt.ui.Text
import com.moriafly.salt.ui.UnstableSaltUiApi
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

private enum class MainTab(val label: String, val icon: ImageVector) {
    HOME("首页", Icons.Rounded.Home),
    LIBRARY("曲库", Icons.Rounded.LibraryMusic),
    PLAYLISTS("我的", Icons.Rounded.PersonOutline)
}

internal val LocalMixAction = androidx.compose.runtime.compositionLocalOf<Pair<String?, () -> Unit>> { null to {} }
internal val LocalPlayerInset = androidx.compose.runtime.compositionLocalOf { 16.dp }

private sealed interface SubRoute {
    data object Search : SubRoute
    data object Settings : SubRoute
    data object OfflineCenter : SubRoute
    data object FavoriteTracks : SubRoute
    data object FavoriteAlbums : SubRoute
    data object FavoriteArtists : SubRoute
    data object RecentPlays : SubRoute
    data object Stats : SubRoute
    data class Tools(val backup: Boolean, val startNewRule: Boolean = false, val showTemplates: Boolean = false) : SubRoute
    class Bucket(val kind: Rediscovery, val songs: List<com.helium.musicplayer.core.model.Track>) : SubRoute
    data class AlbumDetail(val album: com.helium.musicplayer.core.model.Album) : SubRoute
    data class ArtistDetail(val artist: com.helium.musicplayer.core.model.Artist) : SubRoute
    data class PlaylistDetail(val playlist: com.helium.musicplayer.core.model.Playlist) : SubRoute
    data class ServerEditor(val server: ServerConfig?) : SubRoute
}

@OptIn(UnstableSaltUiApi::class)
@Composable
fun HeliumApp(viewModel: HeliumViewModel) {
    val context = LocalContext.current
    val albumArtwork = remember(context) {
        com.helium.musicplayer.ui.screens.AlbumArtwork(context.applicationContext)
    }
    val appScope = rememberCoroutineScope()
    val preferences by viewModel.preferences.collectAsStateWithLifecycle()
    val libraryState by viewModel.libraryState.collectAsStateWithLifecycle()
    val homeDashboardState by viewModel.homeDashboardState.collectAsStateWithLifecycle()
    val pendingMix by viewModel.mixStatus.collectAsStateWithLifecycle()
    val playbackState by viewModel.playbackState.collectAsStateWithLifecycle()
    val searchState by viewModel.searchState.collectAsStateWithLifecycle()
    val albumDetail by viewModel.albumDetail.collectAsStateWithLifecycle()
    val artistDetail by viewModel.artistDetail.collectAsStateWithLifecycle()
    val playlistDetail by viewModel.playlistDetail.collectAsStateWithLifecycle()
    val offlineTracks by viewModel.offlineTracks.collectAsStateWithLifecycle()
    val activeDownloads by viewModel.activeDownloads.collectAsStateWithLifecycle()
    val downloadTasks by viewModel.downloadTasks.collectAsStateWithLifecycle()
    val networkStatus by viewModel.networkStatus.collectAsStateWithLifecycle()
    val reducedMotion = rememberReducedMotionEnabled()
    val streamCacheSizeBytes by viewModel.streamCacheSizeBytes.collectAsStateWithLifecycle()
    val coverCacheSizeBytes by viewModel.coverCacheSizeBytes.collectAsStateWithLifecycle()
    val updateState by viewModel.updateState.collectAsStateWithLifecycle()
    val aiPlaylistState by viewModel.aiPlaylistState.collectAsStateWithLifecycle()
    val aiInsightState by viewModel.aiInsightState.collectAsStateWithLifecycle()
    val artistAvatarMap by viewModel.artistAvatarMap.collectAsStateWithLifecycle()
    val statusBanner by viewModel.statusBanner.collectAsStateWithLifecycle()
    val serverHealthMap by viewModel.serverHealthMap.collectAsStateWithLifecycle()
    val cachedTrackIds by viewModel.cachedTrackIds.collectAsStateWithLifecycle()
    val recentPlaySources by viewModel.recentPlaySources.collectAsStateWithLifecycle()
    val recentPlayHistory by viewModel.recentPlayHistory.collectAsStateWithLifecycle()
    val allPlayHistory by viewModel.allPlayHistory.collectAsStateWithLifecycle()
    val activeMixKind by viewModel.activeMixKind.collectAsStateWithLifecycle()
    val isOfflineOrDisconnected = preferences.offlineModeEnabled || !networkStatus.isOnline

    val homeListState = androidx.compose.foundation.lazy.rememberLazyListState()
    val mainPagerState = rememberPagerState(initialPage = 0, pageCount = { MainTab.entries.size })
    var subRouteStack by remember { mutableStateOf<List<SubRoute>>(emptyList()) }
    var locateRequest by remember { mutableStateOf(0) }
    var currentSongVisible by remember { mutableStateOf(false) }
    var libraryTrackListScrolling by remember { mutableStateOf(false) }
    var showLocateFabByScroll by remember { mutableStateOf(false) }
    LaunchedEffect(libraryTrackListScrolling) {
        if (libraryTrackListScrolling) {
            showLocateFabByScroll = true
        } else if (showLocateFabByScroll) {
            kotlinx.coroutines.delay(2500L)
            showLocateFabByScroll = false
        }
    }
    val homePlayerCardVisible by remember(homeListState, playbackState.currentTrack?.id) {
        androidx.compose.runtime.derivedStateOf {
            playbackState.currentTrack != null &&
                homeListState.layoutInfo.visibleItemsInfo.any { it.key == "home_feature" }
        }
    }
    val hideMiniPlayerForHomeCard = subRouteStack.isEmpty() &&
        mainPagerState.currentPage == MainTab.HOME.ordinal &&
        homePlayerCardVisible
    var openingDrag by remember { mutableFloatStateOf(0f) }
    var requestQueue by remember { mutableStateOf(false) }
    var showNowPlaying by rememberSaveable { mutableStateOf(false) }
    var lyricsKeepScreenOnRequested by remember { mutableStateOf(false) }
    var dismissedNowPlayingByGesture by remember { mutableStateOf(false) }
    var nowPlayingDismissFraction by remember { mutableFloatStateOf(0f) }
    var showAiPlaylistSheet by remember { mutableStateOf(false) }
    var showMonthlyReport by remember { mutableStateOf(false) }
    var specsDialogTrack by remember { mutableStateOf<Track?>(null) }
    val lists by viewModel.allLists.collectAsStateWithLifecycle()
    val rows by viewModel.deviceRows.collectAsStateWithLifecycle()
    var saveList by remember { mutableStateOf<SaveList?>(null) }
    var picker by remember { mutableStateOf<List<Track>?>(null) }

    val audioPermission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        Manifest.permission.READ_MEDIA_AUDIO
    } else {
        Manifest.permission.READ_EXTERNAL_STORAGE
    }

    var hasLocalAudioPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, audioPermission) ==
                PackageManager.PERMISSION_GRANTED
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        val granted = results[audioPermission] == true ||
            ContextCompat.checkSelfPermission(context, audioPermission) ==
            PackageManager.PERMISSION_GRANTED
        hasLocalAudioPermission = granted
        if (granted) {
            viewModel.refreshLibrary(clearLocalCache = true)
        }
    }

    // Proactively request POST_NOTIFICATIONS on Android 13+ so Media3's MediaStyle notification
    // is active for system media controls & vivo OriginOS Atomic Player recognition.
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { /* Media3 updates notification automatically once granted */ }

    var hasPromptedNotificationPermission by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        if (
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !hasPromptedNotificationPermission &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            hasPromptedNotificationPermission = true
            runCatching {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    fun requestPermissions() {
        val toRequest = buildList {
            add(audioPermission)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                add(Manifest.permission.POST_NOTIFICATIONS)
            }
        }.toTypedArray()
        permissionLauncher.launch(toRequest)
    }

    LaunchedEffect(hasLocalAudioPermission) {
        if (hasLocalAudioPermission) {
            viewModel.refreshLibrary(clearLocalCache = true)
        }
    }

    LaunchedEffect(isOfflineOrDisconnected) {
        val route = subRouteStack.lastOrNull() as? SubRoute.PlaylistDetail
        if (route != null) viewModel.openPlaylist(playlistDetail.playlist ?: route.playlist)
    }
    LaunchedEffect(subRouteStack) {
        when (val top = subRouteStack.lastOrNull()) {
            SubRoute.Settings -> {
                viewModel.refreshCacheSize()
                viewModel.probeServerLatencies()
            }
            is SubRoute.AlbumDetail -> {
                if (albumDetail.album?.id != top.album.id) {
                    viewModel.openAlbum(top.album)
                }
            }
            is SubRoute.ArtistDetail -> {
                if (artistDetail.artist?.id != top.artist.id) {
                    viewModel.openArtist(top.artist)
                }
            }
            is SubRoute.PlaylistDetail -> {
                if (playlistDetail.playlist?.id != top.playlist.id) {
                    viewModel.openPlaylist(top.playlist)
                }
            }
            else -> Unit
        }
    }

    LaunchedEffect(showNowPlaying) {
        if (!showNowPlaying) {
            nowPlayingDismissFraction = 0f
            lyricsKeepScreenOnRequested = false
        }
    }

    fun pushRoute(route: SubRoute) {
        subRouteStack = subRouteStack + route
    }

    fun openSearch() {
        viewModel.clearSearchState()
        pushRoute(SubRoute.Search)
    }

    fun navigateToMainTab(tab: MainTab) {
        appScope.launch {
            mainPagerState.animateScrollToPage(tab.ordinal)
        }
    }

    fun popRoute() {
        if (subRouteStack.isNotEmpty()) {
            subRouteStack = subRouteStack.dropLast(1)
        }
    }

    BackHandler(enabled = showNowPlaying || subRouteStack.isNotEmpty()) {
        if (showNowPlaying) {
            dismissedNowPlayingByGesture = false
            showNowPlaying = false
        } else {
            popRoute()
        }
    }

    val targetBackdropScale = if (showNowPlaying) {
        0.965f + (1f - 0.965f) * nowPlayingDismissFraction.coerceIn(0f, 1f)
    } else {
        1f
    }
    val backdropScale by animateFloatAsState(
        targetValue = targetBackdropScale,
        animationSpec = tween(durationMillis = if (nowPlayingDismissFraction > 0f) 40 else 240, easing = FastOutSlowInEasing),
        label = "backdropScale"
    )
    val backdropAlpha by animateFloatAsState(
        targetValue = if (showNowPlaying) {
            0.86f + 0.14f * nowPlayingDismissFraction.coerceIn(0f, 1f)
        } else 1f,
        animationSpec = tween(durationMillis = 200),
        label = "backdropAlpha"
    )

    val song = playbackState.currentTrack
    val songColor = com.helium.musicplayer.ui.components.artworkAccent(song?.coverArtUrl,
        song?.coverArtKey?.let { "cover:${song.sourceId}:$it" })
    val art = if (preferences.visuals.mode == 0) null else when (val route = subRouteStack.lastOrNull()) {
        is SubRoute.AlbumDetail -> albumArtwork[route.album] ?: route.album.coverArtUrl
        is SubRoute.ArtistDetail -> artistDetail.enrichment?.avatarUrl ?: route.artist.coverArtUrl
        is SubRoute.PlaylistDetail -> route.playlist.coverArtUrl
        else -> null
    }
    val detailColor = com.helium.musicplayer.ui.components.artworkAccent(art, null)
    val fused = preferences.visuals.fused
    HeliumTheme(
        visuals = preferences.visuals, tint = detailColor ?: songColor,
        themeMode = preferences.themeMode,
        colorTheme = preferences.colorTheme,
        cornerStyle = preferences.cornerStyle
    ) {
        val playbackAccent = songColor ?: SaltTheme.colors.highlight
        val darkPage = SaltTheme.configs.isDarkTheme
        val photoHeader = subRouteStack.lastOrNull() is SubRoute.ArtistDetail
        LaunchedEffect(darkPage, showNowPlaying, photoHeader) {
            val win = (context as? android.app.Activity)?.window
            if (win != null && !showNowPlaying) {
                androidx.core.view.WindowCompat.getInsetsController(win, win.decorView).apply {
                    isAppearanceLightStatusBars = !darkPage && !photoHeader
                    isAppearanceLightNavigationBars = !darkPage
                }
            }
        }
        val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
        var isAppResumed by remember(lifecycleOwner) {
            mutableStateOf(
                lifecycleOwner.lifecycle.currentState.isAtLeast(androidx.lifecycle.Lifecycle.State.RESUMED)
            )
        }
        androidx.compose.runtime.DisposableEffect(lifecycleOwner) {
            val observer = androidx.lifecycle.LifecycleEventObserver { _, _ ->
                isAppResumed = lifecycleOwner.lifecycle.currentState.isAtLeast(
                    androidx.lifecycle.Lifecycle.State.RESUMED
                )
            }
            lifecycleOwner.lifecycle.addObserver(observer)
            onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
        }
        val hasGlobalOverlay = requestQueue ||
            specsDialogTrack != null ||
            picker != null ||
            showAiPlaylistSheet ||
            saveList != null ||
            showMonthlyReport ||
            (updateState.showDialog && updateState.updateInfo != null)
        val shouldKeepScreenOn = isAppResumed &&
            showNowPlaying &&
            playbackState.isPlaying &&
            lyricsKeepScreenOnRequested &&
            !hasGlobalOverlay
        val rootView = androidx.compose.ui.platform.LocalView.current
        androidx.compose.runtime.DisposableEffect(rootView, shouldKeepScreenOn) {
            val win = (context as? android.app.Activity)?.window
            rootView.keepScreenOn = false
            if (shouldKeepScreenOn) {
                win?.addFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            } else {
                win?.clearFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            }
            onDispose {
                rootView.keepScreenOn = false
                win?.clearFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            }
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(SaltTheme.colors.background)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        scaleX = backdropScale
                        scaleY = backdropScale
                        alpha = backdropAlpha
                    }
                    .background(if (fused && (song != null || subRouteStack.isEmpty())) SaltTheme.colors.subBackground else SaltTheme.colors.background)
                    .navigationBarsPadding()
                    .musicSurface()
            ) {
                Box(modifier = Modifier.weight(1f)) {
                    val activeSubRoute = subRouteStack.lastOrNull()
                    val density = androidx.compose.ui.platform.LocalDensity.current
                    var barHeight by remember { mutableStateOf(0.dp) }
                    val inset = if (playbackState.currentTrack != null) barHeight + 16.dp else 16.dp
                    val backdrop = if (!fused && android.os.Build.VERSION.SDK_INT >= 31 && playbackState.currentTrack != null &&
                        preferences.miniPlayerStyle == com.helium.musicplayer.core.model.MiniPlayerStyle.FROSTED_GLASS &&
                        activeSubRoute !is SubRoute.Tools && activeSubRoute !is SubRoute.ServerEditor
                    ) rememberGraphicsLayer() else null
                    androidx.compose.runtime.CompositionLocalProvider(LocalPlayerInset provides inset,
                        com.helium.musicplayer.ui.screens.LocalAlbumArtwork provides albumArtwork,
                        LocalMixAction provides (pendingMix to viewModel::cancelMix)) {
                    androidx.compose.animation.SharedTransitionLayout(Modifier.fillMaxSize()) {
                    val shared = this
                    AnimatedContent(
                        modifier = if (backdrop == null) Modifier else Modifier.drawWithContent {
                            backdrop.record { this@drawWithContent.drawContent() }
                            drawLayer(backdrop)
                        },
                        targetState = activeSubRoute,
                        transitionSpec = {
                            val enteringSub = targetState != null && initialState == null
                            val exitingSub = targetState == null && initialState != null
                            if (reducedMotion) {
                                fadeIn(tween(110)) togetherWith fadeOut(tween(90))
                            } else if (enteringSub || (targetState != null && initialState != null)) {
                                (slideInHorizontally(
                                    animationSpec = MotionTokens.pageOffsetSpring,
                                    initialOffsetX = { it }
                                ) + fadeIn(tween(180))) togetherWith
                                    (slideOutHorizontally(
                                        animationSpec = MotionTokens.pageOffsetSpring,
                                        targetOffsetX = { -it / 5 }
                                    ) + fadeOut(tween(150)))
                            } else if (exitingSub) {
                                (slideInHorizontally(
                                    animationSpec = MotionTokens.pageOffsetSpring,
                                    initialOffsetX = { -it / 5 }
                                ) + fadeIn(tween(180))) togetherWith
                                    (slideOutHorizontally(
                                        animationSpec = MotionTokens.pageOffsetSpring,
                                        targetOffsetX = { it }
                                    ) + fadeOut(tween(160)))
                            } else {
                                fadeIn(tween(150)) togetherWith fadeOut(tween(120))
                            }
                        },
                        label = "subRouteTransition"
                    ) { route ->
                        val routeScope = this
                        Box(if (route is SubRoute.ArtistDetail) Modifier.fillMaxSize() else Modifier.fillMaxSize().statusBarsPadding()) {
                        androidx.compose.runtime.CompositionLocalProvider(com.helium.musicplayer.ui.theme.LocalArtwork provides
                            if (reducedMotion) null else (shared to routeScope)) {
                        if (route != null) {
                            when (route) {
                                is SubRoute.Bucket -> {
                                    // Keep the chosen list stable as listening history changes.
                                    val songs = remember(route, libraryState.tracks) {
                                        val latest = libraryState.tracks.associateBy { it.id }
                                        route.songs.map { latest[it.id] ?: it }
                                    }
                                    RediscoveryScreen(
                                        bucket = route.kind, tracks = songs,
                                        currentId = playbackState.currentTrack?.id, playing = playbackState.isPlaying,
                                        onBack = { popRoute() },
                                        onSave = { saveList = SaveList(route.kind.title, songs) },
                                        onPlay = { queue, index ->
                                            viewModel.recordRediscoveryPlayed(route.kind.key, route.kind.title, songs.size)
                                            viewModel.playTracks(queue, index)
                                        },
                                        onStar = viewModel::toggleStarred, onNext = viewModel::playNext,
                                        onQueue = viewModel::addToQueue, onPlaylist = { picker = listOf(it) }
                                    )
                                }
                                SubRoute.Search -> SearchScreen(
                                    plays = recentPlayHistory,
                                    state = searchState,
                                    searchHistory = preferences.searchHistory,
                                    pinnedHistory = preferences.pinnedSearchHistory,
                                    isOffline = isOfflineOrDisconnected,
                                    artistAvatarMap = artistAvatarMap,
                                    cachedTrackIds = cachedTrackIds,
                                    showCacheBadges = preferences.showCacheBadgesOnline || isOfflineOrDisconnected,
                                    currentTrackId = playbackState.currentTrack?.id,
                                    isPlaying = playbackState.isPlaying,
                                    activeDownloads = activeDownloads,
                                    onBack = { popRoute() },
                                    onQueryChange = { viewModel.updateSearchQuery(it) },
                                    onTogglePinHistory = { viewModel.togglePinSearchQuery(it) },
                                    onRemoveHistory = { viewModel.removeSearchHistoryItem(it) },
                                    onClearHistory = { viewModel.clearSearchHistory() },
                                    onPlayTracks = { tracks, idx -> viewModel.playTracks(tracks, idx) },
                                    onPlayNext = { viewModel.playNext(it) },
                                    onAddToQueue = { viewModel.addToQueue(it) },
                                    onAddToPlaylist = { picker = listOf(it) },
                                    onDownloadOffline = { viewModel.downloadTrack(it) },
                                    onDeleteOffline = { viewModel.deleteOfflineTrack(it) },
                                    onShowSpecs = { specsDialogTrack = it },
                                    onToggleStar = { viewModel.toggleStarred(it) },
                                    onStartTrackMix = { viewModel.startMixFromTrack(it) },
                                    onStartArtistMix = { viewModel.startMixFromArtist(it) },
                                    onOpenAlbum = { album ->
                                        viewModel.openAlbum(album)
                                        pushRoute(SubRoute.AlbumDetail(album))
                                    },
                                    onOpenArtist = { artist ->
                                        viewModel.openArtist(artist)
                                        pushRoute(SubRoute.ArtistDetail(artist))
                                    },
                                    onOpenPlaylist = { playlist ->
                                        viewModel.openPlaylist(playlist)
                                        pushRoute(SubRoute.PlaylistDetail(playlist))
                                    }
                                )

                                is SubRoute.Tools -> com.helium.musicplayer.ui.components.ListeningTools(
                                    viewModel = viewModel,
                                    rules = preferences.smartRules,
                                    backup = route.backup,
                                    onPrompt = { showAiPlaylistSheet = true },
                                    close = { popRoute() },
                                    startNewRule = route.startNewRule,
                                    showTemplates = route.showTemplates
                                )
                                SubRoute.FavoriteTracks -> FavoriteTracksScreen(
                                    tracks = libraryState.starredTracks,
                                    currentTrackId = playbackState.currentTrack?.id,
                                    isPlaying = playbackState.isPlaying,
                                    activeDownloads = activeDownloads,
                                    cachedTrackIds = cachedTrackIds,
                                    showCacheBadges = preferences.showCacheBadgesOnline || isOfflineOrDisconnected,
                                    isOfflineOrDisconnected = isOfflineOrDisconnected,
                                    onBack = { popRoute() },
                                    onPlayTracks = { tracks, idx ->
                                        viewModel.recordFavoritesPlayed(tracks.size, tracks.firstOrNull()?.coverArtUrl)
                                        viewModel.playTracks(tracks, idx)
                                    },
                                    onPlayNext = { viewModel.playNext(it) },
                                    onAddToQueue = { viewModel.addToQueue(it) },
                                    onAddToPlaylist = { picker = listOf(it) },
                                    onDownloadTrack = { viewModel.downloadTrack(it) },
                                    onDeleteOffline = { viewModel.deleteOfflineTrack(it) },
                                    onShowSpecs = { specsDialogTrack = it },
                                    onToggleStar = { viewModel.toggleStarred(it) },
                                    onStartTrackMix = { viewModel.startMixFromTrack(it) },
                                    onStartArtistMix = { viewModel.startMixFromArtist(it) }
                                )
                                SubRoute.FavoriteAlbums -> FavoriteAlbumsScreen(
                                    albums = libraryState.starredAlbums,
                                    onBack = { popRoute() },
                                    onOpenAlbum = { album ->
                                        viewModel.openAlbum(album)
                                        pushRoute(SubRoute.AlbumDetail(album))
                                    },
                                    onToggleAlbumStar = { viewModel.toggleAlbumStarred(it) }
                                )
                                SubRoute.FavoriteArtists -> FavoriteArtistsScreen(
                                    artists = libraryState.starredArtists,
                                    artistAvatarMap = artistAvatarMap,
                                    onBack = { popRoute() },
                                    onOpenArtist = { artist ->
                                        viewModel.openArtist(artist)
                                        pushRoute(SubRoute.ArtistDetail(artist))
                                    },
                                    onToggleArtistStar = { viewModel.toggleArtistStarred(it) }
                                )
                                SubRoute.Stats -> com.helium.musicplayer.ui.screens.ListeningStatsScreen(
                                    plays = allPlayHistory.ifEmpty { recentPlayHistory },
                                    libraryTracks = libraryState.tracks,
                                    dashboard = homeDashboardState,
                                    aiInsightState = aiInsightState,
                                    hasDeepSeekConfigured = preferences.hasDeepSeekConfigured,
                                    onSelectWindow = { viewModel.setStatsWindowDays(it) },
                                    onGenerateAiInsight = { viewModel.generateAiListeningInsight() },
                                    onOpenMonthlyReport = { showMonthlyReport = true },
                                    onPlayTrack = { track -> viewModel.playTracks(listOf(track), 0) },
                                    onFeedback = { viewModel.showBanner(it) },
                                    onOpenSettings = { pushRoute(SubRoute.Settings) },
                                    onBack = { popRoute() }
                                )
                                SubRoute.RecentPlays -> RecentPlaysScreen(
                                    recentSources = recentPlaySources,
                                    playHistory = recentPlayHistory,
                                    dashboardState = homeDashboardState,
                                    libraryState = libraryState,
                                    artistAvatarMap = artistAvatarMap,
                                    cachedTrackIds = cachedTrackIds,
                                    currentTrackId = playbackState.currentTrack?.id,
                                    onBack = { popRoute() },
                                    onPlayMix = { viewModel.playMix(it) },
                                    onStartTrackMix = { viewModel.startMixFromTrack(it) },
                                    onStartArtistMix = { viewModel.startMixFromArtist(it) },
                                    onPlayTracks = { tracks, idx -> viewModel.playTracks(tracks, idx) },
                                    onPlayNext = { viewModel.playNext(it) },
                                    onAddToQueue = { viewModel.addToQueue(it) },
                                    onAddToPlaylist = { picker = listOf(it) },
                                    onDownloadOffline = { viewModel.downloadTrack(it) },
                                    onDeleteOffline = { viewModel.deleteOfflineTrack(it) },
                                    onShowSpecs = { specsDialogTrack = it },
                                    onToggleStar = { viewModel.toggleStarred(it) },
                                    onOpenAlbum = { album ->
                                        viewModel.openAlbum(album)
                                        pushRoute(SubRoute.AlbumDetail(album))
                                    },
                                    onOpenArtist = { artist ->
                                        viewModel.openArtist(artist)
                                        pushRoute(SubRoute.ArtistDetail(artist))
                                    },
                                    onOpenPlaylist = { playlist ->
                                        viewModel.openPlaylist(playlist)
                                        pushRoute(SubRoute.PlaylistDetail(playlist))
                                    },
                                    onClearSources = { viewModel.clearRecentPlaySources() },
                                    onClearHistory = { viewModel.clearPlayHistory() }
                                )

                                SubRoute.OfflineCenter -> OfflineCenterScreen(
                                    offlineTracks = offlineTracks,
                                    downloadTasks = downloadTasks,
                                    libraryTracks = libraryState.tracks,
                                    currentTrackId = playbackState.currentTrack?.id,
                                    wifiOnlyEnabled = preferences.offlineWifiOnly,
                                    onBack = { popRoute() },
                                    onToggleWifiOnly = { viewModel.setOfflineWifiOnly(it) },
                                    onPlayTracks = { tracks, idx -> viewModel.playTracks(tracks, idx) },
                                    onDeleteOffline = { viewModel.deleteOfflineTrack(it) },
                                    onClearAllOffline = { viewModel.clearAllOfflineDownloads() },
                                    onPauseTask = { viewModel.pauseOfflineTask(it) },
                                    onResumeOrRetryTask = { viewModel.resumeOrRetryOfflineTask(it) },
                                    onRetryAllFailed = { viewModel.retryAllFailedOfflineTasks() },
                                    onCancelTask = { viewModel.cancelOfflineTask(it) }
                                )

                                SubRoute.Settings -> SettingsScreen(
                                    preferences = preferences,
                                    hasLocalAudioPermission = hasLocalAudioPermission,
                                    streamCacheSizeBytes = streamCacheSizeBytes,
                                    coverCacheSizeBytes = coverCacheSizeBytes,
                                    offlineTracks = offlineTracks,
                                    serverHealthMap = serverHealthMap,
                                    totalTrackCount = libraryState.displayTrackCount,
                                    onBack = { popRoute() },
                                    onAddServer = { pushRoute(SubRoute.ServerEditor(null)) },
                                    onEditServer = { server -> pushRoute(SubRoute.ServerEditor(server)) },
                                    onToggleLocalEnabled = { viewModel.setLocalEnabled(it) },
                                    onRequestLocalPermission = { requestPermissions() },
                                    onRescanLocal = { viewModel.refreshLibrary(clearLocalCache = true) },
                                    onDiscoverLocalFolders = { viewModel.discoverLocalAudioFolders() },
                                    onSelectLocalScanMode = { viewModel.setLocalScanMode(it) },
                                    onUpdateLocalIncludedFolders = { viewModel.setLocalIncludedFolders(it) },
                                    onUpdateLocalExcludedFolders = { viewModel.setLocalExcludedFolders(it) },
                                    onSelectLocalMinDurationSec = { viewModel.setLocalMinDurationSec(it) },
                                    onSelectThemeMode = { viewModel.setThemeMode(it) },
                                    onSelectColorTheme = { viewModel.setColorTheme(it) },
                                    onVisuals = viewModel::setVisuals,
                                    onSelectCornerStyle = { viewModel.setCornerStyle(it) },
                                    onSelectCoverStyle = { viewModel.setPlayerCoverStyle(it) },
                                    onSelectMiniPlayerStyle = { viewModel.setMiniPlayerStyle(it) },
                                    onToggleDynamicPlayerBg = { viewModel.setDynamicPlayerBackground(it) },
                                    onSelectReplayGainMode = { viewModel.setReplayGainMode(it) },
                                    onToggleBluetoothLyrics = { viewModel.setBluetoothLyricsEnabled(it) },
                                    onToggleOfflineMode = { viewModel.setOfflineModeEnabled(it) },
                                    onToggleAutoplay = { viewModel.setAutoplayEnabled(it) },
                                    onToggleStartupAutoResume = { viewModel.setStartupAutoResume(it) },
                                    onSelectCrossfadeSec = { viewModel.setCrossfadeDurationSec(it) },
                                    onToggleCrossfadeSkipSameAlbum = { viewModel.setCrossfadeSkipSameAlbum(it) },
                                    onToggleShowCacheBadgesOnline = { viewModel.setShowCacheBadgesOnline(it) },
                                    onMoveHomeSection = { from, to -> viewModel.moveHomeSection(from, to) },
                                    onToggleHomeSectionVisible = { viewModel.toggleHomeSectionVisible(it) },
                                    onResetHomeLayout = { viewModel.resetHomeLayout() },
                                    onLyricAppearance = viewModel::setLyricAppearance,
                                    onDetailedRows = viewModel::setDetailedRows,
                                    onToggleLyricAlignmentLeft = { viewModel.setLyricAlignmentLeft(it) },
                                    onToggleMiniPlayerLyrics = { viewModel.setMiniPlayerLyricsEnabled(it) },
                                    onUpdateMetadataEnrich = { en, cov, lyr, art, lrc, itu, mb, dz, wk, customLrc, lfm ->
                                        viewModel.updateMetadataEnrichConfig(
                                            enabled = en,
                                            covers = cov,
                                            lyrics = lyr,
                                            artistInfo = art,
                                            useLrclib = lrc,
                                            useItunes = itu,
                                            useMusicBrainz = mb,
                                            useDeezer = dz,
                                            useWikipedia = wk,
                                            customLyricsApiUrl = customLrc,
                                            lastFmApiKey = lfm
                                        )
                                    },
                                    maintenance = viewModel.maintenance.collectAsStateWithLifecycle().value,
                                    onCheckMetadata = viewModel::checkMetadata,
                                    onStopMaintenance = viewModel::stopMaintenance,
                                    onClearMetadataEnrichCache = { viewModel.clearMetadataEnrichCache() },
                                    onSelectCacheLimitMb = { viewModel.setStreamCacheLimitMb(it) },
                                    onClearStreamCache = { viewModel.clearStreamCache() },
                                    onClearCoverCache = { viewModel.clearCoverCache() },
                                    onClearAllOffline = { viewModel.clearAllOfflineDownloads() },
                                    onOpenOfflineCenter = { pushRoute(SubRoute.OfflineCenter) },
                                    onToggleAutoCheckUpdates = { viewModel.setAutoCheckUpdates(it) },
                                    networkStatusLabel = networkStatus.transport.label,
                                    activeOfflineTaskCount = downloadTasks.size,
                                    onSaveDeepSeekConfig = { apiKey, baseUrl, model, limit ->
                                        viewModel.updateDeepSeekConfig(apiKey, baseUrl, model, limit)
                                    },
                                    onTestDeepSeekConnection = { apiKey, baseUrl, model ->
                                        viewModel.testDeepSeekConnection(apiKey, baseUrl, model)
                                    },
                                    updateState = updateState,
                                    onCheckForUpdates = { viewModel.checkForUpdates(manual = true) }
                                )

                                is SubRoute.AlbumDetail -> AlbumDetailScreen(
                                    listened = remember(recentPlayHistory) { recentPlayHistory.map { it.trackId }.toSet() },
                                    onArtist = { pushRoute(SubRoute.ArtistDetail(viewModel.openArtistForTrack(it))) },
                                    state = albumDetail,
                                    loadInfo = viewModel::albumInfo,
                                    enrichEnabled = preferences.metadataEnrichEnabled && (preferences.enrichUseMusicBrainz || preferences.enrichUseWikipedia),
                                    searchCover = viewModel::searchCoverCandidates,
                                    otherAlbums = libraryState.albums,
                                    onAlbum = { album -> viewModel.openAlbum(album); pushRoute(SubRoute.AlbumDetail(album)) },
                                    currentTrackId = playbackState.currentTrack?.id,
                                    isPlaying = playbackState.isPlaying,
                                    activeDownloads = activeDownloads,
                                    cachedTrackIds = cachedTrackIds,
                                    showCacheBadges = preferences.showCacheBadgesOnline || isOfflineOrDisconnected,
                                    isOfflineOrDisconnected = isOfflineOrDisconnected,
                                    onBack = { popRoute() },
                                    onPlayTracks = { tracks, idx ->
                                        albumDetail.album?.let { viewModel.recordAlbumPlayed(it) }
                                        viewModel.playTracks(tracks, idx)
                                    },
                                    onPlayNext = { viewModel.playNext(it) },
                                    onAddToQueue = { viewModel.addToQueue(it) },
                                    onAddToPlaylist = { picker = listOf(it) },
                                    onDownloadTrack = { viewModel.downloadTrack(it) },
                                    onDownloadAll = { tracks, label -> viewModel.downloadTracksBatch(tracks, label) },
                                    onDeleteOffline = { viewModel.deleteOfflineTrack(it) },
                                    onShowSpecs = { specsDialogTrack = it },
                                    onToggleStar = { viewModel.toggleStarred(it) },
                                    onToggleAlbumStar = { viewModel.toggleAlbumStarred(it) },
                                    onStartTrackMix = { viewModel.startMixFromTrack(it) },
                                    onStartArtistMix = { viewModel.startMixFromArtist(it) }
                                )

                                is SubRoute.ArtistDetail -> ArtistDetailScreen(
                                    state = artistDetail,
                                    offline = isOfflineOrDisconnected,
                                    historyCounts = remember(recentPlayHistory) { recentPlayHistory.groupingBy { it.trackId }.eachCount() },
                                    onMix = viewModel::startMixFromArtist,
                                    libraryTracks = libraryState.tracks,
                                    currentId = playbackState.currentTrack?.id,
                                    isPlaying = playbackState.isPlaying,
                                    onSelectAlbum = viewModel::selectArtistAlbum,
                                    onPlay = { songs, index ->
                                        artistDetail.artist?.let { viewModel.recordArtistPlayed(it, songs.size) }
                                        viewModel.playTracks(songs, index)
                                    },
                                    onQueue = viewModel::addToQueue,
                                    onNext = viewModel::playNext,
                                    onStar = viewModel::toggleStarred,
                                    onToggleArtistStar = viewModel::toggleArtistStarred,
                                    onBack = { popRoute() },
                                    onOpenAlbum = { album ->
                                        artistDetail.artist?.let { viewModel.recordArtistPlayed(it) }
                                        viewModel.openAlbum(album)
                                        pushRoute(SubRoute.AlbumDetail(album))
                                    },
                                    onRefreshArtistInfo = { viewModel.refreshCurrentArtistInfo() },
                                    onSearchAvatarCandidates = { q -> viewModel.searchArtistAvatarCandidates(q) },
                                    onApplyManualAvatar = { name, url, label ->
                                        viewModel.applyManualArtistAvatar(name, url, label)
                                    },
                                    onResetAvatar = { name -> viewModel.resetArtistAvatar(name) }
                                )

                                is SubRoute.PlaylistDetail -> PlaylistDetailScreen(
                                    pureOffline = preferences.offlineModeEnabled,
                                    candidates = libraryState.tracks,
                                    onExport = { uri, songs -> viewModel.transferLists(context.contentResolver, uri, false, songs) },
                                    onCopy = { p, tracks -> saveList = SaveList(p.name + " 副本", tracks, copy = true) },
                                    onAdd = { picker = listOf(it) },
                                    onArrange = { p, tracks, cover -> viewModel.changeLocal(p) { row ->
                                        row.copy(artwork = cover ?: row.artwork).updated(tracks)
                                    } },
                                    wifiOnly = preferences.offlineWifiOnly,
                                    onWifi = viewModel::setOfflineWifiOnly,
                                    autoOffline = playlistDetail.playlist?.id in preferences.autoOfflinePlaylists,
                                    onAutoOffline = { playlistDetail.playlist?.let(viewModel::toggleAutoOffline) },
                                    state = playlistDetail,
                                    currentTrackId = playbackState.currentTrack?.id,
                                    isPlaying = playbackState.isPlaying,
                                    activeDownloads = activeDownloads,
                                    cachedTrackIds = cachedTrackIds,
                                    showCacheBadges = preferences.showCacheBadgesOnline || isOfflineOrDisconnected,
                                    isOfflineOrDisconnected = isOfflineOrDisconnected,
                                    onBack = { popRoute() },
                                    onPlayTracks = { tracks, idx ->
                                        playlistDetail.playlist?.let { viewModel.recordPlaylistPlayed(it) }
                                        viewModel.playTracks(tracks, idx)
                                    },
                                    onPlayNext = { viewModel.playNext(it) },
                                    onAddToQueue = { viewModel.addToQueue(it) },
                                    onDownloadTrack = { viewModel.downloadTrack(it) },
                                    onDownloadAll = { tracks, label -> viewModel.downloadTracksBatch(tracks, label) },
                                    onDeleteOffline = { viewModel.deleteOfflineTrack(it) },
                                    onShowSpecs = { specsDialogTrack = it },
                                    onToggleStar = { viewModel.toggleStarred(it) },
                                    onStartTrackMix = { viewModel.startMixFromTrack(it) },
                                    onStartArtistMix = { viewModel.startMixFromArtist(it) },
                                    onRenamePlaylist = { pl, newName -> viewModel.renamePlaylist(pl, newName) },
                                    onDeletePlaylist = { pl -> viewModel.deletePlaylist(pl) { popRoute() } },
                                    onRemoveTrackAt = { pl, idx -> viewModel.removeTrackFromPlaylist(pl, idx) }
                                )

                                is SubRoute.ServerEditor -> ServerEditorScreen(
                                    existingServer = route.server,
                                    onBack = { popRoute() },
                                    onTestConnection = { cfg -> viewModel.testServerConnection(cfg) },
                                    onSave = { cfg -> viewModel.saveServer(cfg) },
                                    onDelete = route.server?.let { srv ->
                                        { viewModel.deleteServer(srv.id) }
                                    }
                                )
                            }
                        } else {
                            // Horizontal swipeable main pages (首页 / 曲库 / 歌单) with smooth pager physics
                            HorizontalPager(
                                state = mainPagerState,
                                beyondViewportPageCount = 1,
                                modifier = Modifier.fillMaxSize()
                            ) { page ->
                                when (MainTab.entries[page]) {
                                    MainTab.HOME -> HomeScreen(
                                        history = recentPlayHistory, cachedIds = cachedTrackIds,
                                        playerCard = {
                                            com.helium.musicplayer.ui.screens.HomePlayerCard(
                                                state = playbackState, accent = playbackAccent,
                                                open = { dismissedNowPlayingByGesture = false; showNowPlaying = true },
                                                favorite = { playbackState.currentTrack?.let { viewModel.toggleStarred(it) } },
                                                previous = { viewModel.playbackController.skipPrevious() },
                                                toggle = { viewModel.playbackController.togglePlayPause() },
                                                next = { viewModel.playbackController.skipNext() },
                                                queue = { requestQueue = true }
                                            )
                                        },
                                        listState = homeListState,
                                        onBucket = { kind, songs -> pushRoute(SubRoute.Bucket(kind, songs)) },
                                        preferences = preferences,
                                        libraryState = libraryState,
                                        dashboardState = homeDashboardState,
                                        artistAvatarMap = artistAvatarMap,
                                        serverHealthMap = serverHealthMap,
                                        isNetworkOnline = networkStatus.isOnline,
                                        activeMixKind = activeMixKind,
                                        currentTrackId = playbackState.currentTrack?.id,
                                        isPlaying = playbackState.isPlaying,
                                        onOpenSearch = { openSearch() },
                                        onOpenSettings = { pushRoute(SubRoute.Settings) },
                                        onOpenRecentPlays = { pushRoute(SubRoute.RecentPlays) },
                                        onRefresh = { viewModel.refreshLibrary(clearLocalCache = true, userInitiated = true) },
                                        onProbeLatency = { viewModel.probeServerLatencies() },
                                        onToggleOfflineMode = { viewModel.setOfflineModeEnabled(it) },
                                        onNavigateLibraryTab = { libTab ->
                                            viewModel.selectLibraryTab(libTab)
                                            navigateToMainTab(MainTab.LIBRARY)
                                        },
                                        onNavigatePlaylistsTab = { navigateToMainTab(MainTab.PLAYLISTS) },
                                        onPlayMix = { viewModel.playMix(it) },
                                        onRecordRediscoveryPlayed = { key, title, count ->
                                            viewModel.recordRediscoveryPlayed(key, title, count)
                                        },
                                        onRecordFavoritesPlayed = { count, coverUrl ->
                                            viewModel.recordFavoritesPlayed(count, coverUrl)
                                        },
                                        onOpenAiPlaylist = { showAiPlaylistSheet = true },
                                        onPlayTracks = { tracks, idx -> viewModel.playTracks(tracks, idx) },
                                        onOpenAlbum = { album ->
                                            viewModel.openAlbum(album)
                                            pushRoute(SubRoute.AlbumDetail(album))
                                        },
                                        onOpenArtist = { artist ->
                                            viewModel.openArtist(artist)
                                            pushRoute(SubRoute.ArtistDetail(artist))
                                        },
                                        onOpenPlaylist = { playlist ->
                                            viewModel.openPlaylist(playlist)
                                            pushRoute(SubRoute.PlaylistDetail(playlist))
                                        },
                                        onOpenStats = { pushRoute(SubRoute.Stats) }
                                    )

                                    MainTab.LIBRARY -> LibraryScreen(
                                        locateRequest = locateRequest,
                                        onVisibleSong = { currentSongVisible = it },
                                        onTrackListScrolling = { libraryTrackListScrolling = it },
                                        preferences = preferences,
                                        libraryState = libraryState,
                                        artistAvatarMap = artistAvatarMap,
                                        cachedTrackIds = cachedTrackIds,
                                        isOfflineOrDisconnected = isOfflineOrDisconnected,
                                        currentTrackId = playbackState.currentTrack?.id,
                                        isPlaying = playbackState.isPlaying,
                                        activeDownloads = activeDownloads,
                                        writablePlaylistSources = viewModel.getWritablePlaylistSources(),
                                        hasLocalAudioPermission = hasLocalAudioPermission,
                                        onOpenSearch = { openSearch() },
                                        onEnsureArtistAvatar = { viewModel.ensureArtistAvatarEnriched(it) },
                                        onRequestLocalPermission = { requestPermissions() },
                                        onRefresh = { viewModel.refreshLibrary(clearLocalCache = true, userInitiated = true) },
                                        onLoadMoreTracks = { viewModel.loadMoreTracks() },
                                        onLoadMoreAlbums = { viewModel.loadMoreAlbums() },
                                        onSelectSourceFilter = { viewModel.selectSourceFilter(it) },
                                        onSelectTab = { viewModel.selectLibraryTab(it) },
                                        onSelectAlbumListType = { viewModel.selectAlbumListType(it) },
                                        onPlayTracks = { tracks, idx -> viewModel.playTracks(tracks, idx) },
                                        onPlayNext = { viewModel.playNext(it) },
                                        onAddToQueue = { viewModel.addToQueue(it) },
                                        onPlayNextBatch = { viewModel.playNextBatch(it) },
                                        onAddMany = { picker = it },
                                        onAddToQueueBatch = { viewModel.addTracksToQueueBatch(it) },
                                        onDownloadBatch = { tracks, label -> viewModel.downloadTracksBatch(tracks, label) },
                                        onAddToPlaylist = { picker = listOf(it) },
                                        onDownloadOffline = { viewModel.downloadTrack(it) },
                                        onStartTrackMix = { viewModel.startMixFromTrack(it) },
                                        onStartArtistMix = { viewModel.startMixFromArtist(it) },
                                        onDeleteOffline = { viewModel.deleteOfflineTrack(it) },
                                        onShowSpecs = { specsDialogTrack = it },
                                        onToggleStar = { viewModel.toggleStarred(it) },
                                        onOpenAlbum = { album ->
                                            viewModel.openAlbum(album)
                                            pushRoute(SubRoute.AlbumDetail(album))
                                        },
                                        onOpenArtist = { artist ->
                                            viewModel.openArtist(artist)
                                            pushRoute(SubRoute.ArtistDetail(artist))
                                        },
                                        onOpenPlaylist = { playlist ->
                                            viewModel.openPlaylist(playlist)
                                            pushRoute(SubRoute.PlaylistDetail(playlist))
                                        },
                                        onCreatePlaylist = { saveList = SaveList() },
                                        onAddServer = { pushRoute(SubRoute.ServerEditor(null)) }
                                    )

                                    MainTab.PLAYLISTS -> PlaylistsTabScreen(
                                        rows = rows,
                                        playlists = lists,
                                        starredTrackCount = libraryState.starredTracks.size,
                                        starredAlbumCount = libraryState.starredAlbums.size,
                                        starredArtistCount = libraryState.starredArtists.size,
                                        offlineDownloadCount = offlineTracks.size,
                                        playHistory = recentPlayHistory,
                                        onOpenFavoriteTracks = { pushRoute(SubRoute.FavoriteTracks) },
                                        onOpenFavoriteAlbums = { pushRoute(SubRoute.FavoriteAlbums) },
                                        onOpenFavoriteArtists = { pushRoute(SubRoute.FavoriteArtists) },
                                        onOpenOfflineCenter = { pushRoute(SubRoute.OfflineCenter) },
                                        onOpenFootprint = { pushRoute(SubRoute.Stats) },
                                        pinned = rows.filter { it.pinned }.map { it.id }.toSet(),
                                        pin = { p -> viewModel.changeLocal(p) { it.copy(pinned = !it.pinned) } },
                                        swap = viewModel::swapLists,
                                        onSaveRule = { rule -> appScope.launch {
                                            val songs = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) {
                                                rule.select(libraryState.tracks, if (rule.needsHistory) viewModel.ruleHistory() else emptyList())
                                            }
                                            if (songs.isNotEmpty()) saveList = SaveList(rule.name, songs)
                                            else android.widget.Toast.makeText(context, "没有匹配的歌曲", android.widget.Toast.LENGTH_SHORT).show()
                                        } },
                                        onTools = { pushRoute(SubRoute.Tools(backup = false)) },
                                        onCreateSmartRule = { pushRoute(SubRoute.Tools(backup = false, startNewRule = true)) },
                                        onCreateFromTemplate = { pushRoute(SubRoute.Tools(backup = false, showTemplates = true)) },
                                        onBackup = { pushRoute(SubRoute.Tools(backup = true)) },
                                        rules = preferences.smartRules,
                                        onRule = { viewModel.playRule(it) },
                                        onOpenSearch = { openSearch() },
                                        onOpenPlaylist = { playlist ->
                                            viewModel.openPlaylist(playlist)
                                            pushRoute(SubRoute.PlaylistDetail(playlist))
                                        },
                                        onCreatePlaylist = { saveList = SaveList() },
                                        onOpenAiPlaylist = { showAiPlaylistSheet = true },
                                        onRefresh = viewModel::refreshPlaylists
                                    )
                                }
                            }
                        }
                        }
                        }
                    }
                    }
                    }
                    // Floating MiniPlayerBar + Actionable Playback Error / Recovery Strip
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .padding(bottom = if (fused) 0.dp else 2.dp)
                    ) {
                        // Option A: show locate FAB only during/briefly after scrolling (auto-fades after 2.5s)
                        val shouldShowLocateFab = showLocateFabByScroll &&
                            !currentSongVisible &&
                            subRouteStack.isEmpty() &&
                            mainPagerState.currentPage == MainTab.LIBRARY.ordinal &&
                            playbackState.currentTrack != null &&
                            (libraryState.selectedTab == LibraryTab.TRACKS || libraryState.selectedTab == LibraryTab.STARRED)
                        AnimatedVisibility(
                            visible = shouldShowLocateFab,
                            enter = fadeIn(tween(150)) + androidx.compose.animation.scaleIn(tween(150), initialScale = 0.85f),
                            exit = fadeOut(tween(260)) + androidx.compose.animation.scaleOut(tween(220), targetScale = 0.85f),
                            modifier = Modifier.align(Alignment.End).padding(end = 14.dp, bottom = 8.dp)
                        ) {
                            androidx.compose.material3.SmallFloatingActionButton(
                                onClick = {
                                    locateRequest++
                                    showLocateFabByScroll = false
                                },
                                modifier = Modifier.size(40.dp).graphicsLayer { alpha = 0.92f },
                                shape = androidx.compose.foundation.shape.CircleShape,
                                containerColor = SaltTheme.colors.highlight,
                                contentColor = SaltTheme.colors.onHighlight
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.MyLocation,
                                    contentDescription = "定位到正在播放",
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                        androidx.compose.animation.AnimatedVisibility(
                            visible = !playbackState.errorMessage.isNullOrBlank() && !showNowPlaying,
                            enter = slideInVertically(MotionTokens.pageOffsetSpring) { it / 2 } + fadeIn(tween(150)),
                            exit = slideOutVertically(tween(160)) { it / 2 } + fadeOut(tween(120))
                        ) {
                            val corners = LocalHeliumCorners.current
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 4.dp)
                                    .clip(corners.smallShape)
                                    .background(
                                        if (playbackState.isRecovering) SaltTheme.colors.highlight
                                        else Color(0xFFD32F2F)
                                    )
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = playbackState.errorMessage.orEmpty(),
                                    color = Color.White,
                                    fontSize = 12.sp,
                                    maxLines = 2,
                                    modifier = Modifier.weight(1f)
                                )
                                if (!playbackState.isRecovering) {
                                    Text(
                                        text = "重试",
                                        color = Color.White,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier
                                            .clip(corners.smallShape)
                                            .background(Color.White.copy(alpha = 0.22f))
                                            .clickable { viewModel.playbackController.retryCurrentPlayback() }
                                            .padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                                Text(
                                    text = "✕",
                                    color = Color.White.copy(alpha = 0.8f),
                                    fontSize = 12.sp,
                                    modifier = Modifier
                                        .clickable { viewModel.playbackController.clearError() }
                                        .padding(horizontal = 4.dp, vertical = 2.dp)
                                )
                            }
                        }

                        androidx.compose.animation.AnimatedVisibility(
                            visible = playbackState.currentTrack != null && !hideMiniPlayerForHomeCard && subRouteStack.lastOrNull() !is SubRoute.ServerEditor && subRouteStack.lastOrNull() !is SubRoute.Tools,
                            enter = slideInVertically(
                                animationSpec = MotionTokens.pageOffsetSpring,
                                initialOffsetY = { it / 2 }
                            ) + fadeIn(tween(180)),
                            exit = slideOutVertically(
                                animationSpec = tween(180, easing = FastOutSlowInEasing),
                                targetOffsetY = { it / 2 }
                            ) + fadeOut(tween(140))
                        ) {
                            MiniPlayerBar(
                                fused = fused,
                                openQueue = { requestQueue = true },
                                backdrop = backdrop,
                                modifier = Modifier.onSizeChanged { barHeight = with(density) { it.height.toDp() } },
                                accent = playbackAccent,
                                onDragProgress = { openingDrag = if (reducedMotion) 0f else it },
                                playbackState = playbackState,
                                style = preferences.miniPlayerStyle,
                                showLyrics = preferences.miniPlayerLyricsEnabled,
                                onOpenNowPlaying = {
                                    dismissedNowPlayingByGesture = false
                                    showNowPlaying = true
                                },
                                onTogglePlayPause = { viewModel.playbackController.togglePlayPause() },
                                onToggleStar = { viewModel.toggleStarred(it) },
                                onSkipNext = { viewModel.playbackController.skipNext() },
                                onSkipPrevious = { viewModel.playbackController.skipPrevious() }
                            )
                        }
                    }
                }

                // Bottom Navigation Dock honoring CornerStyle with real-time sliding pill synced to HorizontalPager
                AnimatedVisibility(
                    visible = subRouteStack.isEmpty(),
                    enter = fadeIn(tween(160)),
                    exit = fadeOut(tween(120))
                ) {
                    val corners = LocalHeliumCorners.current
                    val dockShape = if (fused) RoundedCornerShape(0.dp) else when (corners.style) {
                        com.helium.musicplayer.core.model.CornerStyle.SOFT_PILL -> RoundedCornerShape(28.dp)
                        com.helium.musicplayer.core.model.CornerStyle.STANDARD -> RoundedCornerShape(16.dp)
                        com.helium.musicplayer.core.model.CornerStyle.SUBTLE -> RoundedCornerShape(8.dp)
                    }
                    val tabShape = when (corners.style) {
                        com.helium.musicplayer.core.model.CornerStyle.SOFT_PILL -> RoundedCornerShape(24.dp)
                        com.helium.musicplayer.core.model.CornerStyle.STANDARD -> RoundedCornerShape(12.dp)
                        com.helium.musicplayer.core.model.CornerStyle.SUBTLE -> RoundedCornerShape(6.dp)
                    }
                    val tabCount = MainTab.entries.size
                    val pagerPosition = (mainPagerState.currentPage + mainPagerState.currentPageOffsetFraction)
                        .coerceIn(0f, (tabCount - 1).toFloat())

                    BoxWithConstraints(
                        modifier = Modifier
                            .fillMaxWidth()
                            .then(if (fused) Modifier else Modifier.padding(start = 12.dp, end = 12.dp, bottom = 8.dp, top = 2.dp))
                            .clip(dockShape)
                            .background(SaltTheme.colors.subBackground)
                            .then(if (fused) Modifier else Modifier.border(Dp.Hairline, SaltTheme.colors.stroke, dockShape))
                            .padding(4.dp)
                    ) {
                        val gap = 4.dp
                        val tabWidth = (maxWidth - gap * (tabCount - 1)) / tabCount
                        val stepPx = with(androidx.compose.ui.platform.LocalDensity.current) {
                            (tabWidth + gap).toPx()
                        }

                        // Sliding highlight pill synchronized 1:1 with finger drag
                        Box(
                            modifier = Modifier
                                .offset { IntOffset((pagerPosition * stepPx).roundToInt(), 0) }
                                .width(tabWidth)
                                .padding(horizontal = 6.dp, vertical = 4.dp)
                                .height(40.dp)
                                .clip(tabShape)
                                .background(SaltTheme.colors.highlight.copy(alpha = 0.14f))
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(gap)
                        ) {
                            MainTab.entries.forEachIndexed { idx, tab ->
                                val selected = mainPagerState.currentPage == idx
                                val tabFg by animateColorAsState(
                                    targetValue = if (selected) SaltTheme.colors.highlight else SaltTheme.colors.subText,
                                    animationSpec = tween(160),
                                    label = "dockTabFg"
                                )
                                Row(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .clip(tabShape)
                                        .clickable { navigateToMainTab(tab) },
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = tab.icon,
                                        contentDescription = tab.label,
                                        tint = tabFg,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = tab.label,
                                        color = tabFg,
                                        fontSize = 13.sp,
                                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                                    )
                                }
                            }
                        }
                    }
                }
            }

            val expansion by animateFloatAsState(
                targetValue = when {
                    showNowPlaying -> 1f
                    openingDrag > 0f -> openingDrag
                    else -> 0f
                },
                animationSpec = if (openingDrag > 0f || dismissedNowPlayingByGesture || reducedMotion) tween(0)
                    else MotionTokens.standardSpring(),
                label = "playerExpansion"
            )
            if (showNowPlaying || expansion > 0.001f) {
                Box(Modifier.fillMaxSize().graphicsLayer {
                    val fraction = expansion.coerceIn(0f, 1f)
                    translationY = size.height * (1f - fraction)
                    scaleX = 0.94f + 0.06f * fraction
                    alpha = (fraction * 6).coerceIn(0f, 1f)
                }) {
                val siblings = remember(song?.id, libraryState.tracks) {
                    if (song?.albumId.isNullOrBlank()) emptyList() else
                        libraryState.tracks.filter { it.sourceId == song?.sourceId && it.albumId == song?.albumId }
                            .distinctBy { it.id }.takeIf { group -> group.any { it.id == song?.id } }.orEmpty()
                }
                NowPlayingScreen(
                    albumCount = siblings.size,
                    restoreCover = if (song?.coverArtKey?.startsWith("enriched:") == true) ({
                        viewModel.restoreTrackCover(song.id)
                    }) else null,
                    onAlbumCover = { url, source ->
                        siblings.forEach { viewModel.playbackController.applyManualCover(it.id,url,source) }
                        viewModel.showBanner("已选择同专辑 ${siblings.size} 首歌曲")
                    },
                    onAddToPlaylist = { picker = listOf(it) },
                    onDownload = viewModel::downloadTrack,

                    playbackState = playbackState,
                    dynamicBackgroundEnabled = preferences.dynamicPlayerBackground,
                    coverStyle = preferences.playerCoverStyle,
                    pendingMix = pendingMix, cancelMix = viewModel::cancelMix,
                    lyricAppearance = preferences.lyricAppearance,
                    lyricAlignmentLeft = preferences.lyricAlignmentLeft,
                    lyricBilingualMode = preferences.lyricBilingualMode,
                    metadataEnrichEnabled = preferences.metadataEnrichEnabled,
                    onSelectCoverStyle = { viewModel.setPlayerCoverStyle(it) },
                    onSelectPlaybackSpeed = { viewModel.setPlaybackSpeed(it) },
                    onRematchMetadata = { viewModel.rematchCurrentTrackMetadata() },
                    onRetryPlayback = { viewModel.playbackController.retryCurrentPlayback() },
                    onStartTrackMix = { viewModel.startMixFromTrack(it) },
                    onStartArtistMix = { viewModel.startMixFromArtist(it) },
                    onOpenArtistByTrack = { track ->
                        dismissedNowPlayingByGesture = false
                        nowPlayingDismissFraction = 0f
                        showNowPlaying = false
                        val artist = viewModel.openArtistForTrack(track)
                        pushRoute(SubRoute.ArtistDetail(artist))
                    },
                    onOpenAlbumByTrack = { track ->
                        dismissedNowPlayingByGesture = false
                        nowPlayingDismissFraction = 0f
                        showNowPlaying = false
                        val album = viewModel.openAlbumForTrack(track)
                        pushRoute(SubRoute.AlbumDetail(album))
                    },
                    onSearchCoverCandidates = { title, artist ->
                        viewModel.searchCoverCandidates(title, artist)
                    },
                    onApplyManualCover = { trackId, coverUrl, sourceName ->
                        viewModel.applyManualCover(trackId, coverUrl, sourceName)
                    },
                    onSearchLyricsCandidates = { title, artist ->
                        viewModel.searchLyricsCandidates(title, artist)
                    },
                    onApplyManualLyrics = { trackId, syncedLrc, plainText, sourceName ->
                        viewModel.applyManualLyrics(trackId, syncedLrc, plainText, sourceName)
                    },
                    onToggleLyricAlignment = {
                        viewModel.setLyricAlignmentLeft(!preferences.lyricAlignmentLeft)
                    },
                    onSelectLyricBilingualMode = { viewModel.setLyricBilingualMode(it) },
                    onTranslateLyrics = { viewModel.translateCurrentLyrics() },
                    onToggleAutoplay = { viewModel.setAutoplayEnabled(it) },
                    onKeepScreenOnChanged = { lyricsKeepScreenOnRequested = it },
                    onFeedback = { viewModel.showBanner(it) },
                    onDismissDragFraction = { nowPlayingDismissFraction = it },
                    onGestureDismiss = {
                        dismissedNowPlayingByGesture = true
                        nowPlayingDismissFraction = 0f
                        showNowPlaying = false
                    },
                    onDismiss = {
                        dismissedNowPlayingByGesture = false
                        nowPlayingDismissFraction = 0f
                        showNowPlaying = false
                    },
                    onTogglePlayPause = { viewModel.playbackController.togglePlayPause() },
                    onSkipNext = { viewModel.playbackController.skipNext() },
                    onSkipPrevious = { viewModel.playbackController.skipPrevious() },
                    onSeekTo = { viewModel.playbackController.seekTo(it) },
                    onToggleShuffle = { viewModel.playbackController.toggleShuffle() },
                    onCycleRepeat = { viewModel.playbackController.cycleRepeatMode() },
                    onToggleStar = { viewModel.toggleStarred(it) },
                    onAdjustLyricOffset = { viewModel.playbackController.adjustLyricOffset(it) },
                    onResetLyricOffset = { viewModel.playbackController.resetLyricOffset() },
                    onSelectQueueIndex = { viewModel.playbackController.skipToQueueIndex(it) },
                    onMoveQueueItem = { from, to -> viewModel.playbackController.moveQueueItem(from, to) },
                    onRemoveQueueItem = { idx -> viewModel.playbackController.removeFromQueue(idx) },
                    onRestoreQueueItem = { idx, track, origin ->
                        viewModel.playbackController.insertTrackAt(idx, track, origin)
                    },
                    onClearUpcomingQueue = { viewModel.playbackController.clearUpcomingQueue() },
                    onSaveQueueAsPlaylist = { tracks -> saveList = SaveList("播放队列", tracks) },
                    onClearQueue = {
                        viewModel.clearActiveMixState()
                        viewModel.playbackController.clearQueue()
                    },
                    onSetSleepTimerMinutes = { mins -> viewModel.playbackController.setSleepTimerMinutes(mins) },
                    onSetSleepAfterCurrentTrack = { viewModel.playbackController.setSleepAfterCurrentTrack() },
                    onSetSleepAfterTracks = { count -> viewModel.playbackController.setSleepAfterTracks(count) },
                    onCancelSleepTimer = { viewModel.playbackController.cancelSleepTimer() },
                    onSetEqualizerEnabled = { viewModel.playbackController.equalizerController.setEnabled(it) },
                    onSelectEqualizerPreset = { viewModel.playbackController.equalizerController.selectPreset(it) },
                    onSetEqualizerBandLevel = { band, lvl ->
                        viewModel.playbackController.equalizerController.setBandLevel(band, lvl)
                    }
                )
                }
            }

            if (requestQueue) {
                val controller = viewModel.playbackController
                com.helium.musicplayer.ui.screens.PlaybackQueue(playbackState, false,
                    { requestQueue = false }, controller::skipToQueueIndex, controller::moveQueueItem,
                    controller::removeFromQueue, { i, t, origin -> controller.insertTrackAt(i, t, origin) },
                    controller::clearUpcomingQueue, { viewModel.clearActiveMixState(); controller.clearQueue() },
                    { tracks -> requestQueue = false; saveList = SaveList("播放队列", tracks) },
                    { viewModel.setAutoplayEnabled(it) })
            }
            if (pendingMix != null && !showNowPlaying) {
                Text("正在生成 $pendingMix 混音  ·  取消", Modifier.align(Alignment.TopCenter).statusBarsPadding()
                    .background(SaltTheme.colors.subBackground).clickable { viewModel.cancelMix() }.padding(14.dp),
                    color = SaltTheme.colors.text)
            }
            // Crisp subtle-corner floating toast banner
            AnimatedVisibility(
                visible = statusBanner != null,
                enter = fadeIn(tween(150)),
                exit = fadeOut(tween(150)),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .statusBarsPadding()
                    .padding(top = 12.dp, start = 24.dp, end = 24.dp)
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(SaltTheme.colors.highlight)
                        .padding(horizontal = 14.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = statusBanner.orEmpty(),
                        color = SaltTheme.colors.onHighlight,
                        style = SaltTheme.textStyles.sub
                    )
                }
            }
        }

        specsDialogTrack?.let { track ->
            AudioSpecsDialog(
                track = track,
                activeReplayGainDb = if (track.id == playbackState.currentTrack?.id) {
                    playbackState.activeReplayGainDb
                } else null,
                onDismiss = { specsDialogTrack = null }
            )
        }

        picker?.let { tracks ->
            val writable = viewModel.getWritablePlaylistSources().map { it.first }
            AddToPlaylistSheet(tracks, lists.filter { p -> p.sourceId in writable &&
                (p.sourceId == "local" || tracks.all { it.sourceId == p.sourceId }) }, rows,
                { viewModel.addToLists(it, tracks) }, { saveList = SaveList(songs = tracks) }, { picker = null })
        }

        if (showAiPlaylistSheet) {
            AiPlaylistSheet(
                state = aiPlaylistState,
                isConfigured = preferences.hasDeepSeekConfigured,
                candidateLimit = preferences.deepSeekCandidateLimit,
                writableSources = viewModel.getWritablePlaylistSources(),
                onDismiss = { showAiPlaylistSheet = false },
                onOpenSettings = { pushRoute(SubRoute.Settings) },
                onGenerate = { scenePrompt, targetCount ->
                    viewModel.generateAiPlaylist(scenePrompt = scenePrompt, targetCount = targetCount)
                },
                onRefine = { instruction -> viewModel.refineAiPlaylist(instruction) },
                onRemovePick = { trackId -> viewModel.removeAiPlaylistPick(trackId) },
                onPlayTracks = { tracks, idx -> viewModel.playTracks(tracks, idx) },
                onSaveToServer = { _, title ->
                    aiPlaylistState.playlist?.let { saveList = SaveList(title, it.picks.map { pick -> pick.track }, ai = true) }
                }
            )
        }

        saveList?.let { request ->
            SaveListDialog(request, viewModel.getWritablePlaylistSources(), preferences.selectedSourceFilter, { saveList = null }) { id, title ->
                viewModel.createPlaylist(id, title, request.songs, request.ai)
            }
        }

        if (showMonthlyReport) {
            var days by remember { mutableStateOf(30) }
            val reportData by androidx.compose.runtime.produceState<com.helium.musicplayer.ui.components.MonthlyReportData?>(null, days) {
                value = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) {
                    viewModel.buildMonthlyReportData(days)
                }
            }
            reportData?.let { report -> MonthlyReportSheet(
                onSelectDays = { days = it },
                report = report,
                onDismiss = { showMonthlyReport = false },
                onFeedback = { viewModel.showBanner(it) }
            ) }
        }

        val pendingUpdate = updateState.updateInfo
        if (updateState.showDialog && pendingUpdate != null) {
            AlertDialog(
                onDismissRequest = { if (!updateState.isDownloading) viewModel.dismissUpdateDialog() },
                containerColor = SaltTheme.colors.subBackground,
                shape = RoundedCornerShape(8.dp),
                title = {
                    Text(
                        text = "发现新版本 ${pendingUpdate.latestVersion}",
                        fontWeight = FontWeight.Bold
                    )
                },
                text = {
                    Column {
                        Text(
                            text = "当前版本：v${pendingUpdate.currentVersion}",
                            color = SaltTheme.colors.subText,
                            style = SaltTheme.textStyles.sub
                        )
                        if (pendingUpdate.apkSizeBytes > 0L) {
                            Text(
                                text = "安装包大小：${formatFileSize(pendingUpdate.apkSizeBytes)}",
                                color = SaltTheme.colors.subText,
                                style = SaltTheme.textStyles.sub
                            )
                        }
                        Spacer(modifier = Modifier.padding(top = 8.dp))
                        Text(
                            text = pendingUpdate.releaseNotes.take(600),
                            color = SaltTheme.colors.text,
                            style = SaltTheme.textStyles.sub
                        )
                        if (updateState.isDownloading) {
                            Spacer(modifier = Modifier.padding(top = 12.dp))
                            LinearProgressIndicator(
                                progress = { updateState.downloadProgress.coerceIn(0f, 1f) },
                                color = SaltTheme.colors.highlight,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Text(
                                text = "正在下载安装包 ${(updateState.downloadProgress * 100).toInt()}%...",
                                color = SaltTheme.colors.subText,
                                style = SaltTheme.textStyles.sub
                            )
                        }
                    }
                },
                confirmButton = {
                    TextButton(
                        enabled = !updateState.isDownloading,
                        onClick = {
                            if (pendingUpdate.apkDownloadUrl != null) {
                                viewModel.downloadAndInstallUpdate(context)
                            } else {
                                runCatching {
                                    context.startActivity(
                                        Intent(Intent.ACTION_VIEW, Uri.parse(pendingUpdate.releaseUrl))
                                    )
                                }
                                viewModel.dismissUpdateDialog()
                            }
                        }
                    ) {
                        Text(
                            text = if (pendingUpdate.apkDownloadUrl != null) "直接下载安装" else "前往 GitHub",
                            color = SaltTheme.colors.highlight
                        )
                    }
                },
                dismissButton = {
                    TextButton(
                        enabled = !updateState.isDownloading,
                        onClick = { viewModel.dismissUpdateDialog() }
                    ) {
                        Text("稍后再说", color = SaltTheme.colors.subText)
                    }
                }
            )
        }
    }
}
