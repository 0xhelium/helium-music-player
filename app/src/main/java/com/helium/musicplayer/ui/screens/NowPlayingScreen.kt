package com.helium.musicplayer.ui.screens

import android.content.res.Configuration
import android.graphics.drawable.BitmapDrawable
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import com.helium.musicplayer.ui.theme.LocalHeliumCorners
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import com.helium.musicplayer.ui.components.computeLyricLineProgress
import com.helium.musicplayer.ui.components.rememberSmoothPlaybackPositionMs
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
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
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.palette.graphics.Palette
import coil.imageLoader
import coil.request.ImageRequest
import coil.request.SuccessResult
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Style
import com.helium.musicplayer.core.model.EqualizerUiState
import com.helium.musicplayer.core.model.PlaybackUiState
import com.helium.musicplayer.core.model.PlayerCoverStyle
import com.helium.musicplayer.core.model.QueueItemOrigin
import com.helium.musicplayer.core.model.RepeatMode
import com.helium.musicplayer.core.model.SourceType
import com.helium.musicplayer.core.model.Track
import com.helium.musicplayer.ui.theme.ColorContrastUtils
import com.helium.musicplayer.ui.theme.MotionTokens
import com.helium.musicplayer.ui.theme.rememberReducedMotionEnabled
import com.helium.musicplayer.ui.components.AnimatedPlayingIndicator
import com.helium.musicplayer.ui.components.AudioSpecsDialog
import com.helium.musicplayer.ui.components.CoverArt
import com.helium.musicplayer.ui.components.CoverStylePickerSheet
import com.helium.musicplayer.ui.components.FilterPill
import com.helium.musicplayer.ui.components.LyricPosterSheet
import com.helium.musicplayer.ui.components.PlaybackSpeedSheet
import com.helium.musicplayer.ui.components.SourceChipBadge
import com.helium.musicplayer.ui.components.StyledCoverArtView
import com.helium.musicplayer.ui.components.formatDuration
import com.helium.musicplayer.ui.components.formatSpeedLabel
import com.helium.musicplayer.ui.components.LYRIC_BILINGUAL_BOTH
import com.helium.musicplayer.ui.components.primaryTextForMode
import com.helium.musicplayer.ui.components.secondaryTextForMode
import com.moriafly.salt.ui.Button
import com.moriafly.salt.ui.ButtonType
import com.moriafly.salt.ui.ItemDivider
import com.moriafly.salt.ui.ItemSwitcher
import com.moriafly.salt.ui.SaltTheme
import com.moriafly.salt.ui.Text
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

internal fun shouldKeepScreenOnForLyrics(
    isNowPlayingOpen: Boolean,
    isLandscape: Boolean,
    isOnLyricsPage: Boolean,
    isPlaying: Boolean,
    hasLyrics: Boolean,
    hasOverlayOpen: Boolean
): Boolean =
    isNowPlayingOpen &&
        !isLandscape &&
        isOnLyricsPage &&
        isPlaying &&
        hasLyrics &&
        !hasOverlayOpen

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NowPlayingScreen(
    onAddToPlaylist: (Track) -> Unit,
    onDownload: (Track) -> Unit,
    pendingMix: String? = null,
    cancelMix: () -> Unit = {},
    playbackState: PlaybackUiState,
    dynamicBackgroundEnabled: Boolean,
    coverStyle: PlayerCoverStyle = PlayerCoverStyle.CLASSIC,
    lyricAppearance: com.helium.musicplayer.data.LyricAppearance,
    lyricAlignmentLeft: Boolean = false,
    lyricBilingualMode: Int = LYRIC_BILINGUAL_BOTH,
    metadataEnrichEnabled: Boolean = true,
    onSelectCoverStyle: (PlayerCoverStyle) -> Unit = {},
    onSelectPlaybackSpeed: (Float) -> Unit = {},
    onRematchMetadata: () -> Unit = {},
    onRetryPlayback: () -> Unit = {},
    onStartTrackMix: (Track) -> Unit = {},
    onStartArtistMix: (String) -> Unit = {},
    onOpenArtistByTrack: (Track) -> Unit = {},
    onOpenAlbumByTrack: (Track) -> Unit = {},
    onSearchCoverCandidates: suspend (title: String, artist: String) -> List<com.helium.musicplayer.data.metadata.CoverCandidate> = { _, _ -> emptyList() },
    albumCount: Int = 0,
    onAlbumCover: (String,String) -> Unit = { _,_ -> },
    restoreCover: (() -> Unit)? = null,
    onApplyManualCover: (trackId: String, coverUrl: String, sourceName: String) -> Unit = { _, _, _ -> },
    onSearchLyricsCandidates: suspend (title: String, artist: String) -> List<com.helium.musicplayer.data.metadata.LyricsCandidate> = { _, _ -> emptyList() },
    onApplyManualLyrics: (trackId: String, syncedLrc: String?, plainText: String?, sourceName: String) -> Unit = { _, _, _, _ -> },
    onToggleLyricAlignment: () -> Unit = {},
    onSelectLyricBilingualMode: (Int) -> Unit = {},
    onTranslateLyrics: () -> Unit = {},
    onToggleAutoplay: (Boolean) -> Unit = {},
    onKeepScreenOnChanged: (Boolean) -> Unit = {},
    onFeedback: (String) -> Unit = {},
    onDismissDragFraction: (Float) -> Unit = {},
    onGestureDismiss: (() -> Unit)? = null,
    onDismiss: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onSkipNext: () -> Unit,
    onSkipPrevious: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onToggleStar: (Track) -> Unit,
    onAdjustLyricOffset: (Long) -> Unit,
    onResetLyricOffset: () -> Unit,
    onSelectQueueIndex: (Int) -> Unit,
    onMoveQueueItem: (Int, Int) -> Unit,
    onRemoveQueueItem: (Int) -> Unit,
    onRestoreQueueItem: (Int, Track, QueueItemOrigin) -> Unit = { _, _, _ -> },
    onClearUpcomingQueue: () -> Unit = {},
    onSaveQueueAsPlaylist: (List<Track>) -> Unit = {},
    onClearQueue: () -> Unit,
    onSetSleepTimerMinutes: (Int) -> Unit,
    onSetSleepAfterCurrentTrack: () -> Unit,
    onSetSleepAfterTracks: (Int) -> Unit = {},
    onCancelSleepTimer: () -> Unit,
    onSetEqualizerEnabled: (Boolean) -> Unit,
    onSelectEqualizerPreset: (Int) -> Unit,
    onSetEqualizerBandLevel: (Int, Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val configuration = LocalConfiguration.current
    val density = androidx.compose.ui.platform.LocalDensity.current
    val isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE ||
        configuration.screenWidthDp > configuration.screenHeightDp + 100
    var containerHeightPx by remember(configuration.screenHeightDp) {
        mutableFloatStateOf(with(density) { configuration.screenHeightDp.dp.toPx() }.coerceAtLeast(1200f))
    }

    val compact = configuration.screenHeightDp < 700 || configuration.fontScale >= 1.3f
    val track = playbackState.currentTrack
    val pagerState = rememberPagerState(initialPage = 0, pageCount = { 2 })
    val coroutineScope = rememberCoroutineScope()
    val showLyrics = pagerState.currentPage == 1
    var showQueueSheet by remember { mutableStateOf(false) }
    var showMoreSheet by remember { mutableStateOf(false) }
    var mixing by remember { mutableStateOf(false) }
    LaunchedEffect(pendingMix) {
        if (pendingMix != null) mixing = true
        else if (mixing) { showMoreSheet = false; mixing = false }
    }
    var showSleepSheet by remember { mutableStateOf(false) }
    var showEqSheet by remember { mutableStateOf(false) }
    var showSpecsDialog by remember { mutableStateOf(false) }
    var showPosterSheet by remember { mutableStateOf(false) }
    var showStyleSheet by remember { mutableStateOf(false) }
    var showSpeedSheet by remember { mutableStateOf(false) }
    var showCoverPickerSheet by remember { mutableStateOf(false) }
    var showLyricsPickerSheet by remember { mutableStateOf(false) }
    var showLyricOptionsSheet by remember { mutableStateOf(false) }

    val reducedMotion = rememberReducedMotionEnabled()

    var isDraggingSlider by remember { mutableStateOf(false) }
    var sliderDragFraction by remember { mutableFloatStateOf(0f) }

    // Interactive follow-finger swipe-down dismiss state
    val dismissOffsetY = remember { Animatable(0f) }
    var isDismissingByGesture by remember { mutableStateOf(false) }
    val playBtnScale = remember { Animatable(1f) }
    val heartBtnScale = remember { Animatable(1f) }

    // Apple Music signature cover breathing (1.0x playing -> 0.88x paused); disabled when reduced motion is active
    val coverBreathingScale by animateFloatAsState(
        targetValue = if (reducedMotion || playbackState.isPlaying) 1.0f else 0.94f,
        animationSpec = if (reducedMotion) tween(0) else spring(dampingRatio = 0.82f, stiffness = Spring.StiffnessMediumLow),
        label = "coverBreathingScale"
    )

    // Dynamic palette extraction from current cover art for Salt-style flowing backdrop
    val baseBg = SaltTheme.colors.background
    val defaultAccent = SaltTheme.colors.highlight
    var extractedTop by remember { mutableStateOf<Color?>(null) }
    var extractedMid by remember { mutableStateOf<Color?>(null) }
    var coverLuminance by remember { mutableFloatStateOf(0.45f) }

    val coverCacheKey = track?.coverArtKey?.let { "cover:${track.sourceId}:$it" }

    val syncedLines = playbackState.lyrics?.syncedLines.orEmpty()
    val keepScreenOnForLyrics = shouldKeepScreenOnForLyrics(
        isNowPlayingOpen = true,
        isLandscape = isLandscape,
        isOnLyricsPage = showLyrics,
        isPlaying = playbackState.isPlaying,
        hasLyrics = playbackState.lyrics?.isEmpty == false,
        hasOverlayOpen = showQueueSheet || showMoreSheet || showSleepSheet || showEqSheet ||
            showSpecsDialog || showPosterSheet || showStyleSheet || showSpeedSheet ||
            showCoverPickerSheet || showLyricsPickerSheet || showLyricOptionsSheet
    )
    androidx.compose.runtime.DisposableEffect(keepScreenOnForLyrics) {
        onKeepScreenOnChanged(keepScreenOnForLyrics)
        onDispose { onKeepScreenOnChanged(false) }
    }
    val smoothPositionState = rememberSmoothPlaybackPositionMs(
        positionMs = playbackState.positionMs,
        isPlaying = playbackState.isPlaying,
        isBuffering = playbackState.isBuffering,
        playbackSpeed = playbackState.playbackSpeed,
        durationMs = playbackState.durationMs,
        trackKey = track?.id
    )
    val lyricOffsetMs = playbackState.lyricOffsetMs
    val activeLyricIndex by remember(syncedLines, lyricOffsetMs) {
        derivedStateOf {
            if (syncedLines.isEmpty()) 0
            else {
                val lyricTime = smoothPositionState.value + lyricOffsetMs
                syncedLines.binarySearch { it.timestampMs.compareTo(lyricTime + 120L) }
                    .let { if (it >= 0) it else (-it - 2).coerceAtLeast(0) }
            }
        }
    }

    val isImmersivePortrait = !isLandscape && coverStyle == PlayerCoverStyle.IMMERSIVE && track != null

    LaunchedEffect(track?.id, coverCacheKey, dynamicBackgroundEnabled, isImmersivePortrait) {
        if ((!dynamicBackgroundEnabled && !isImmersivePortrait) || track?.coverArtUrl.isNullOrBlank()) {
            extractedTop = null
            extractedMid = null
            coverLuminance = 0.45f
            return@LaunchedEffect
        }
        val result = withContext(Dispatchers.IO) {
            runCatching {
                val request = ImageRequest.Builder(context)
                    .data(track.coverArtUrl)
                    .apply {
                        if (!coverCacheKey.isNullOrBlank()) {
                            memoryCacheKey(coverCacheKey)
                            diskCacheKey(coverCacheKey)
                        }
                    }
                    .allowHardware(false)
                    .size(200)
                    .build()
                val res = context.imageLoader.execute(request)
                val bitmap = ((res as? SuccessResult)?.drawable as? BitmapDrawable)?.bitmap
                    ?: return@runCatching null
                // Sample bitmap luminance (weighted toward lower-middle & top edges for adaptive scrim)
                val w = bitmap.width.coerceAtLeast(1)
                val h = bitmap.height.coerceAtLeast(1)
                val stepX = (w / 16).coerceAtLeast(1)
                val stepY = (h / 16).coerceAtLeast(1)
                var lumSum = 0.0
                var samples = 0
                var y = 0
                while (y < h) {
                    var x = 0
                    while (x < w) {
                        val px = bitmap.getPixel(x, y)
                        val r = ((px shr 16) and 0xFF) / 255.0
                        val g = ((px shr 8) and 0xFF) / 255.0
                        val b = (px and 0xFF) / 255.0
                        lumSum += 0.2126 * r + 0.7152 * g + 0.0722 * b
                        samples++
                        x += stepX
                    }
                    y += stepY
                }
                val avgLum = if (samples > 0) (lumSum / samples).toFloat().coerceIn(0f, 1f) else 0.45f

                val palette = Palette.from(bitmap).generate()
                val c1 = palette.getVibrantColor(
                    palette.getMutedColor(palette.getDominantColor(0))
                )
                val c2 = palette.getDarkVibrantColor(
                    palette.getDarkMutedColor(c1)
                )
                Triple(if (c1 == 0) null else Color(c1), if (c1 == 0) null else Color(c2), avgLum)
            }.getOrNull()
        }
        extractedTop = if (dynamicBackgroundEnabled) result?.first else null
        extractedMid = if (dynamicBackgroundEnabled) result?.second else null
        coverLuminance = result?.third ?: 0.45f
    }

    val isDarkBackdrop = SaltTheme.configs.isDarkTheme
    val topGlowColor by animateColorAsState(
        targetValue = if (dynamicBackgroundEnabled && extractedTop != null) {
            val safe = ColorContrastUtils.adaptDynamicBackdropColor(extractedTop!!, isDarkBackdrop)
            safe.copy(alpha = if (isDarkBackdrop) 0.56f else 0.36f)
        } else {
            defaultAccent.copy(alpha = if (dynamicBackgroundEnabled) 0.14f else 0f)
        },
        animationSpec = tween(if (reducedMotion) 0 else MotionTokens.EMPHASIS_MS + 220),
        label = "topGlow"
    )
    val midGlowColor by animateColorAsState(
        targetValue = if (dynamicBackgroundEnabled && extractedMid != null) {
            val safe = ColorContrastUtils.adaptDynamicBackdropColor(extractedMid!!, isDarkBackdrop)
            safe.copy(alpha = if (isDarkBackdrop) 0.42f else 0.22f)
        } else {
            baseBg
        },
        animationSpec = tween(if (reducedMotion) 0 else MotionTokens.EMPHASIS_MS + 220),
        label = "midGlow"
    )

    val bgBrush = Brush.verticalGradient(
        colorStops = arrayOf(
            0.0f to topGlowColor,
            0.48f to midGlowColor,
            1.0f to baseBg
        )
    )

    fun finishDismissDrag() {
        if (isDismissingByGesture) return
        val currentY = dismissOffsetY.value
        val fullHeight = containerHeightPx.coerceAtLeast(1f)
        val dismissThreshold = (fullHeight * 0.15f).coerceIn(with(density) { 48.dp.toPx() }, with(density) { 120.dp.toPx() })
        if (currentY > dismissThreshold) {
            isDismissingByGesture = true
            coroutineScope.launch {
                val remainingFraction = ((fullHeight - currentY) / fullHeight).coerceIn(0f, 1f)
                val durationMs = (remainingFraction * 220f).toInt().coerceIn(75, 220)
                dismissOffsetY.animateTo(
                    targetValue = fullHeight,
                    animationSpec = tween(
                        durationMillis = durationMs,
                        easing = androidx.compose.animation.core.FastOutSlowInEasing
                    )
                ) {
                    onDismissDragFraction((value / fullHeight).coerceIn(0f, 1f))
                }
                (onGestureDismiss ?: onDismiss).invoke()
            }
        } else {
            coroutineScope.launch {
                dismissOffsetY.animateTo(
                    targetValue = 0f,
                    animationSpec = spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessMedium)
                ) {
                    onDismissDragFraction((value / fullHeight).coerceIn(0f, 1f))
                }
                onDismissDragFraction(0f)
            }
        }
    }

    val minimal = coverStyle == PlayerCoverStyle.MINIMAL
    val immersiveCanvas by animateColorAsState(
        if (dynamicBackgroundEnabled) {
            // Keep immersive base dark even for bright covers so white controls always stay crisp
            val baseTint = extractedMid ?: defaultAccent
            val safeTint = ColorContrastUtils.adaptDynamicBackdropColor(baseTint, isDarkBackdrop = true)
            androidx.compose.ui.graphics.lerp(Color(0xFF090A0D), safeTint, 0.18f)
        } else Color(0xFF0A0A0C),
        tween(if (reducedMotion) 0 else 500),
        label = "immersiveTint"
    )
    val animatedLuminance by animateFloatAsState(
        targetValue = coverLuminance,
        animationSpec = tween(if (reducedMotion) 0 else 380),
        label = "immersiveCoverLuminance"
    )
    val corners = LocalHeliumCorners.current
    val view = androidx.compose.ui.platform.LocalView.current
    androidx.compose.runtime.DisposableEffect(isImmersivePortrait, view) {
        val window = (view.context as? android.app.Activity)?.window
        val controller = window?.let { androidx.core.view.WindowCompat.getInsetsController(it, view) }
        val original = controller?.isAppearanceLightStatusBars
        if (isImmersivePortrait) controller?.isAppearanceLightStatusBars = false
        onDispose { if (isImmersivePortrait && original != null) controller.isAppearanceLightStatusBars = original }
    }
    val fgPrimary = if (isImmersivePortrait) Color.White else SaltTheme.colors.text
    val fgSecondary = if (isImmersivePortrait) Color.White.copy(alpha = 0.70f) else SaltTheme.colors.subText

    Box(
        modifier = modifier
            .fillMaxSize()
            .then(
                Modifier.onSizeChanged { size ->
                    if (size.height > 0) containerHeightPx = size.height.toFloat()
                }
            )
            .graphicsLayer {
                translationY = dismissOffsetY.value
            }
            .background(if (isImmersivePortrait) immersiveCanvas else baseBg)
            .then(if (isImmersivePortrait) Modifier else Modifier.background(bgBrush))
    ) {
        // True full-bleed edge-to-edge top cover art for Immersive style (inspired by reference screenshot)
        if (isImmersivePortrait) {
            val currentTrack = track
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(0.58f)
                    .align(Alignment.TopCenter)
            ) {
                CoverArt(
                    url = currentTrack.coverArtUrl,
                    cacheKey = coverCacheKey,
                    contentDescription = currentTrack.title,
                    cornerRadius = 0.dp,
                    modifier = Modifier.fillMaxSize()
                )
                // Adaptive top & bottom scrim based on cover luminance (legible on pure white & pure black covers)
                val topAlpha = (0.48f + animatedLuminance * 0.28f).coerceIn(0.45f, 0.78f)
                val midBottomAlpha = (0.36f + animatedLuminance * 0.42f).coerceIn(0.32f, 0.80f)
                val lowerBottomAlpha = (0.74f + animatedLuminance * 0.22f).coerceIn(0.72f, 0.96f)
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colorStops = arrayOf(
                                    0.0f to Color.Black.copy(alpha = topAlpha),
                                    0.18f to Color.Black.copy(alpha = topAlpha * 0.72f),
                                    0.34f to Color.Transparent,
                                    0.50f to Color.Black.copy(alpha = (animatedLuminance - 0.5f).coerceAtLeast(0f) * 0.35f),
                                    0.74f to immersiveCanvas.copy(alpha = midBottomAlpha),
                                    0.91f to immersiveCanvas.copy(alpha = lowerBottomAlpha),
                                    1.0f to immersiveCanvas
                                )
                            )
                        )
                )
            }
            // Extra gentle darken overlay when swiped to full lyrics page so lyrics stay razor-sharp
            if (showLyrics) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(immersiveCanvas.copy(alpha = 0.76f))
                )
            }
        }

        if (isLandscape && track != null) {
            // Landscape Immersive Desk-Frame Mode (Left: Breathing Cover + Controls, Right: Edge-Faded Lyrics)
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(24.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier
                        .weight(0.45f)
                        .fillMaxHeight(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = onDismiss) {
                            Icon(
                                imageVector = Icons.Rounded.KeyboardArrowDown,
                                contentDescription = "收起播放页",
                                tint = SaltTheme.colors.text
                            )
                        }
                        Spacer(modifier = Modifier.weight(1f))
                        IconButton(onClick = { showQueueSheet = true }) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.QueueMusic,
                                contentDescription = "播放队列",
                                tint = SaltTheme.colors.text
                            )
                        }
                    }

                    CoverArt(
                        url = track.coverArtUrl,
                        cacheKey = coverCacheKey,
                        contentDescription = track.title,
                        cornerRadius = 8.dp,
                        modifier = Modifier
                            .weight(1f, fill = false)
                            .fillMaxWidth(0.68f)
                            .aspectRatio(1f)
                            .graphicsLayer {
                                scaleX = coverBreathingScale
                                scaleY = coverBreathingScale
                            }
                    )

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = track.displayTitle,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${track.artist} · ${track.album}",
                            color = SaltTheme.colors.subText,
                            fontSize = 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(18.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(onClick = onSkipPrevious) {
                                Icon(Icons.Rounded.SkipPrevious, "上一曲", tint = SaltTheme.colors.text)
                            }
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .background(SaltTheme.colors.highlight)
                                    .clickable {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onTogglePlayPause()
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (playbackState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                    contentDescription = if (playbackState.isPlaying) "暂停" else "播放",
                                    tint = SaltTheme.colors.onHighlight,
                                    modifier = Modifier.size(28.dp)
                                )
                            }
                            IconButton(onClick = onSkipNext) {
                                Icon(Icons.Rounded.SkipNext, "下一曲", tint = SaltTheme.colors.text)
                            }
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(0.55f)
                        .fillMaxHeight()
                ) {
                    LyricsPanel(
                        trackId = track.id,
                        lyrics = playbackState.lyrics,
                        isLoadingLyrics = playbackState.isLoadingLyrics,
                        isTranslatingLyrics = playbackState.isTranslatingLyrics,
                        hasAiTranslation = playbackState.hasAiTranslation,
                        activeIndex = activeLyricIndex,
                        positionMsProvider = { smoothPositionState.value },
                        durationMs = playbackState.durationMs,
                        lyricOffsetMs = playbackState.lyricOffsetMs,
                        appearance = lyricAppearance, leftAligned = lyricAlignmentLeft,
                        bilingualMode = lyricBilingualMode,
                        immersiveDark = false,
                        onSeekTo = onSeekTo,
                        onAdjustOffset = onAdjustLyricOffset,
                        onResetOffset = onResetLyricOffset,
                        onToggleAlignment = onToggleLyricAlignment,
                        onSelectBilingualMode = onSelectLyricBilingualMode,
                        onTranslateLyrics = onTranslateLyrics,
                        onOpenPoster = { showPosterSheet = true },
                        onOpenLyricsPicker = { showLyricsPickerSheet = true },
                        onOpenCoverPicker = { showCoverPickerSheet = true },
                        onLyricOptionsOpenChanged = { showLyricOptionsSheet = it },
                        onSwitchToCover = {}
                    )
                }
            }
        } else {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = if (compact) 12.dp else 20.dp)
        ) {
            // Top Bar with live follow-finger swipe-down-to-dismiss
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .pointerInput(Unit) {
                        detectVerticalDragGestures(
                            onVerticalDrag = { _, delta ->
                                val next = (dismissOffsetY.value + delta).coerceAtLeast(0f)
                                coroutineScope.launch { dismissOffsetY.snapTo(next) }
                                onDismissDragFraction((next / containerHeightPx).coerceIn(0f, 1f))
                            },
                            onDragEnd = { finishDismissDrag() },
                            onDragCancel = { finishDismissDrag() }
                        )
                    }
                    .padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Rounded.KeyboardArrowDown,
                        contentDescription = "收起播放页",
                        tint = fgPrimary,
                        modifier = Modifier.size(30.dp)
                    )
                }
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    if (track != null && isImmersivePortrait) {
                        Text("正在播放", color = Color.White, fontSize = 13.sp)
                    } else if (track != null && !minimal) {
                        SourceChipBadge(
                            sourceType = track.sourceType,
                            label = if (track.isDownloadedOffline) "${track.sourceName} · 离线"
                            else if (track.sourceType == SourceType.LOCAL) "本地播放"
                            else track.sourceName
                        )
                        track.qualityBadge?.let { badge ->
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = badge,
                                modifier = Modifier.clickable { showSpecsDialog = true },
                                color = fgSecondary,
                                fontSize = 11.sp
                            )
                        }
                    }
                }
                IconButton(onClick = { showStyleSheet = true }) {
                    Icon(
                        imageVector = Icons.Rounded.Style,
                        contentDescription = "封面样式与替换",
                        tint = if (coverStyle != PlayerCoverStyle.CLASSIC && !isImmersivePortrait) {
                            SaltTheme.colors.highlight
                        } else fgPrimary.copy(alpha = 0.85f)
                    )
                }
            }

            if (track == null) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "当前没有正在播放的曲目",
                        color = fgSecondary
                    )
                }
                return@Column
            }

            // Center stage: HorizontalPager (Left = Styled Artwork / Full-Bleed Immersive Lyrics, Right = Full Synced Lyrics)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                ) { page ->
                    if (page == 0) {
                        var coverDragUpY by remember { mutableFloatStateOf(0f) }
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .pointerInput(Unit) {
                                    detectVerticalDragGestures(
                                        onDragStart = { coverDragUpY = 0f },
                                        onVerticalDrag = { _, dragAmount ->
                                            coverDragUpY += dragAmount
                                            if (coverDragUpY > 0f) {
                                                val next = (dismissOffsetY.value + dragAmount).coerceAtLeast(0f)
                                                coroutineScope.launch { dismissOffsetY.snapTo(next) }
                                                onDismissDragFraction((next / containerHeightPx).coerceIn(0f, 1f))
                                            }
                                        },
                                        onDragEnd = {
                                            if (dismissOffsetY.value > 0f) {
                                                finishDismissDrag()
                                            } else if (coverDragUpY < -75f) {
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                showQueueSheet = true
                                            }
                                            coverDragUpY = 0f
                                        },
                                        onDragCancel = {
                                            if (dismissOffsetY.value > 0f) finishDismissDrag()
                                            coverDragUpY = 0f
                                        }
                                    )
                                },
                            contentAlignment = if (isImmersivePortrait) Alignment.BottomCenter else Alignment.Center
                        ) {
                            if (isImmersivePortrait) {
                                // Pure full-bleed stage: upper half shows unobstructed cover, lower-middle floats 2-line karaoke lyrics
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            coroutineScope.launch { pagerState.animateScrollToPage(1) }
                                        }
                                        .padding(horizontal = 8.dp, vertical = 22.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    if (syncedLines.isNotEmpty()) {
                                        val curLine = syncedLines.getOrNull(activeLyricIndex)
                                        val nextLine = syncedLines.getOrNull(activeLyricIndex + 1)
                                        if (curLine != null) {
                                            com.helium.musicplayer.ui.components.KaraokeLyricText(
                                                text = curLine.primaryTextForMode(lyricBilingualMode),
                                                progressProvider = {
                                                    computeLyricLineProgress(
                                                        line = curLine,
                                                        nextTimestampMs = nextLine?.timestampMs,
                                                        durationMs = playbackState.durationMs,
                                                        lyricTimeMs = smoothPositionState.value + lyricOffsetMs
                                                    )
                                                },
                                                filledColor = Color.White,
                                                unfilledColor = Color.White.copy(alpha = 0.44f),
                                                fontSize = 23.sp,
                                                fontWeight = FontWeight.Bold,
                                                textAlign = TextAlign.Center,
                                                maxLines = 2
                                            )
                                            curLine.secondaryTextForMode(lyricBilingualMode)?.let { zh ->
                                                Text(
                                                    text = zh,
                                                    color = Color.White.copy(alpha = 0.72f),
                                                    fontSize = 14.sp,
                                                    textAlign = TextAlign.Center,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                        if (nextLine != null) {
                                            Text(
                                                text = nextLine.primaryTextForMode(lyricBilingualMode),
                                                color = Color.White.copy(alpha = 0.42f),
                                                fontSize = 21.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                textAlign = TextAlign.Center,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    } else {
                                        Text(
                                            text = "轻触进入歌词页",
                                            color = Color.White.copy(alpha = 0.42f),
                                            fontSize = 13.sp
                                        )
                                    }
                                }
                            } else {
                                val preview = if (lyricAppearance.preview && coverStyle != PlayerCoverStyle.LYRICS_FIRST)
                                    com.helium.musicplayer.ui.components.miniLyric(
                                        syncedLines.getOrNull(activeLyricIndex)?.primaryTextForMode(lyricBilingualMode)
                                    ) else null
                                AnimatedContent(
                                    modifier = Modifier.padding(bottom = if (lyricAppearance.preview && coverStyle != PlayerCoverStyle.LYRICS_FIRST) 32.dp else 0.dp),
                                    targetState = track to coverStyle,
                                    contentKey = { it.first.id to it.second },
                                    transitionSpec = {
                                        val dir = if (playbackState.lastSkipDirection >= 0) 1 else -1
                                        if (reducedMotion) {
                                            fadeIn(tween(120)) togetherWith fadeOut(tween(100))
                                        } else {
                                            (slideInHorizontally(MotionTokens.standardSpring()) { dir * (it / 3) } +
                                                androidx.compose.animation.scaleIn(MotionTokens.standardSpring(), initialScale = 0.92f) +
                                                fadeIn(tween(200)))
                                                .togetherWith(
                                                    slideOutHorizontally(MotionTokens.standardSpring()) { -dir * (it / 3) } +
                                                        androidx.compose.animation.scaleOut(tween(180), targetScale = 0.92f) +
                                                        fadeOut(tween(150))
                                                )
                                        }
                                    },
                                    label = "coverArtTransition"
                                ) { (animTrack, activeStyle) ->
                                    StyledCoverArtView(
                                        appearance = lyricAppearance, left = lyricAlignmentLeft, seek = onSeekTo,
                                        style = activeStyle,
                                        track = animTrack,
                                        isPlaying = playbackState.isPlaying,
                                        coverScale = coverBreathingScale,
                                        syncedLines = syncedLines,
                                        positionMs = playbackState.positionMs,
                                        positionMsProvider = { smoothPositionState.value },
                                        durationMs = playbackState.durationMs,
                                        lyricOffsetMs = playbackState.lyricOffsetMs,
                                        bilingualMode = lyricBilingualMode,
                                        accentColor = SaltTheme.colors.highlight,
                                        textColor = SaltTheme.colors.text,
                                        subTextColor = SaltTheme.colors.subText,
                                        onTapCover = {
                                            coroutineScope.launch { pagerState.animateScrollToPage(1) }
                                        }
                                    )
                                }
                                if (preview != null) Text(preview, modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 6.dp),
                                    fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, color = fgPrimary)
                            }
                        }
                    } else {
                        LyricsPanel(
                            trackId = track.id,
                            lyrics = playbackState.lyrics,
                            isLoadingLyrics = playbackState.isLoadingLyrics,
                            isTranslatingLyrics = playbackState.isTranslatingLyrics,
                            hasAiTranslation = playbackState.hasAiTranslation,
                            activeIndex = activeLyricIndex,
                            positionMsProvider = { smoothPositionState.value },
                            durationMs = playbackState.durationMs,
                            lyricOffsetMs = playbackState.lyricOffsetMs,
                            appearance = lyricAppearance, leftAligned = lyricAlignmentLeft,
                            bilingualMode = lyricBilingualMode,
                            immersiveDark = isImmersivePortrait,
                            onSeekTo = onSeekTo,
                            onAdjustOffset = onAdjustLyricOffset,
                            onResetOffset = onResetLyricOffset,
                            onToggleAlignment = onToggleLyricAlignment,
                            onSelectBilingualMode = onSelectLyricBilingualMode,
                            onTranslateLyrics = onTranslateLyrics,
                            onOpenPoster = { showPosterSheet = true },
                            onOpenLyricsPicker = { showLyricsPickerSheet = true },
                            onOpenCoverPicker = { showCoverPickerSheet = true },
                            onLyricOptionsOpenChanged = { showLyricOptionsSheet = it },
                            onSwitchToCover = {
                                coroutineScope.launch { pagerState.animateScrollToPage(0) }
                            }
                        )
                    }
                }

                // Subtle 2-page indicator (Cover / Lyrics)
                Row(
                    modifier = Modifier.padding(top = 4.dp, bottom = 2.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    repeat(2) { idx ->
                        val active = pagerState.currentPage == idx
                        Box(
                            modifier = Modifier
                                .width(if (active) 16.dp else 5.dp)
                                .height(3.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(
                                    if (active) {
                                        if (isImmersivePortrait) Color.White else SaltTheme.colors.highlight
                                    } else {
                                        fgSecondary.copy(alpha = 0.35f)
                                    }
                                )
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Track metadata (clickable Artist & Album) + favorite
            var bottomDragY by remember { mutableFloatStateOf(0f) }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .pointerInput(Unit) {
                        detectVerticalDragGestures(
                            onDragStart = { bottomDragY = 0f },
                            onVerticalDrag = { _, dragAmount -> bottomDragY += dragAmount },
                            onDragEnd = {
                                if (bottomDragY < -65f) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    showQueueSheet = true
                                }
                                bottomDragY = 0f
                            },
                            onDragCancel = { bottomDragY = 0f }
                        )
                    },
                verticalAlignment = Alignment.CenterVertically
            ) {
                AnimatedContent(
                    targetState = track,
                    transitionSpec = {
                        fadeIn(tween(200)) togetherWith fadeOut(tween(150))
                    },
                    modifier = Modifier.weight(1f),
                    label = "nowPlayingMetaFade"
                ) { metaTrack ->
                    Column {
                        Text(
                            text = metaTrack.displayTitle,
                            color = fgPrimary,
                            fontSize = if (compact) 18.sp else 22.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = if (compact) 1 else 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = metaTrack.artist.ifBlank { "未知艺术家" },
                                color = fgSecondary,
                                fontSize = 13.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(4.dp))
                                    .clickable { onOpenArtistByTrack(metaTrack) }
                                    .padding(vertical = 2.dp)
                                    .weight(1f, fill = false)
                            )
                            if (metaTrack.album.isNotBlank()) {
                                Text(
                                    text = " · ",
                                    color = fgSecondary.copy(alpha = 0.65f),
                                    fontSize = 13.sp
                                )
                                Text(
                                    text = metaTrack.album,
                                    color = fgSecondary,
                                    fontSize = 13.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(4.dp))
                                        .clickable { onOpenAlbumByTrack(metaTrack) }
                                        .padding(vertical = 2.dp)
                                        .weight(1f, fill = false)
                                )
                            }
                        }
                    }
                }
                IconButton(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        if (!reducedMotion) coroutineScope.launch {
                            heartBtnScale.snapTo(1f)
                            heartBtnScale.animateTo(1.26f, tween(90))
                            heartBtnScale.animateTo(1f, spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessMedium))
                        }
                        onToggleStar(track)
                    }
                ) {
                    Icon(
                        imageVector = if (track.isStarred) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                        contentDescription = if (track.isStarred) "取消收藏" else "收藏",
                        tint = if (track.isStarred) Color(0xFFE53935) else fgSecondary,
                        modifier = Modifier.graphicsLayer {
                            scaleX = heartBtnScale.value
                            scaleY = heartBtnScale.value
                        }
                    )
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            // Actionable inline error / auto-recovery strip (never silently fail!)
            AnimatedVisibility(visible = !playbackState.errorMessage.isNullOrBlank()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 6.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(
                            if (playbackState.isRecovering) SaltTheme.colors.highlight.copy(alpha = 0.16f)
                            else Color(0xFFE53935).copy(alpha = 0.16f)
                        )
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = playbackState.errorMessage.orEmpty(),
                        color = if (isImmersivePortrait) Color.White else fgPrimary,
                        fontSize = 12.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    if (!playbackState.isRecovering) {
                        Text(
                            text = "重试",
                            color = if (isImmersivePortrait) Color.White else SaltTheme.colors.highlight,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(
                                    if (isImmersivePortrait) Color.White.copy(alpha = 0.22f)
                                    else SaltTheme.colors.highlight.copy(alpha = 0.16f)
                                )
                                .clickable { onRetryPlayback() }
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            com.helium.musicplayer.ui.components.WaveformSeekBar(
                playing = playbackState.isPlaying,
                style = com.helium.musicplayer.ui.theme.LocalVisuals.current.seekStyle.takeIf { it >= 0 } ?: if (minimal) 0 else 1,
                trackId = track.id,
                positionMs = playbackState.positionMs,
                durationMs = playbackState.durationMs,
                syncedLines = syncedLines,
                lyricOffsetMs = playbackState.lyricOffsetMs,
                activeColor = if (isImmersivePortrait) Color.White else SaltTheme.colors.highlight,
                inactiveColor = if (isImmersivePortrait) Color.White.copy(alpha = 0.24f) else SaltTheme.colors.text.copy(alpha = .21f),
                bubbleBgColor = if (isImmersivePortrait) Color.Black.copy(alpha = 0.82f) else SaltTheme.colors.highlight,
                bubbleFgColor = if (isImmersivePortrait) Color.White else SaltTheme.colors.onHighlight,
                bilingualMode = lyricBilingualMode,
                onSeekTo = onSeekTo,
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = formatDuration(playbackState.positionMs),
                    color = fgSecondary,
                    fontSize = 12.sp
                )
                Text(
                    text = formatDuration(playbackState.durationMs),
                    color = fgSecondary,
                    fontSize = 12.sp
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Transport controls with morphing squircle-to-circle Play/Pause & micro-spring
            val playCornerDp by animateDpAsState(
                targetValue = if (playbackState.isPlaying) 20.dp else 33.dp,
                animationSpec = if (reducedMotion) tween(0) else MotionTokens.expressiveSpring(),
                label = "playButtonMorphCorner"
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                PlayerToggleIconButton(
                    icon = Icons.Rounded.Shuffle,
                    contentDescription = "随机播放",
                    selected = playbackState.shuffleEnabled,
                    immersive = isImmersivePortrait,
                    showIndicatorDot = true,
                    normalInactiveTint = fgSecondary,
                    onClick = onToggleShuffle
                )
                IconButton(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onSkipPrevious()
                    },
                    modifier = Modifier.size(52.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SkipPrevious,
                        contentDescription = "上一曲",
                        tint = fgPrimary,
                        modifier = Modifier.size(36.dp)
                    )
                }
                Box(
                    modifier = Modifier
                        .size(if (compact) 52.dp else 60.dp)
                        .graphicsLayer {
                            scaleX = playBtnScale.value
                            scaleY = playBtnScale.value
                        }
                        .clip(RoundedCornerShape(playCornerDp))
                        .background(if (isImmersivePortrait) Color.White else SaltTheme.colors.highlight)
                        .clickable {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            if (!reducedMotion) coroutineScope.launch {
                                playBtnScale.animateTo(0.90f, tween(70))
                                playBtnScale.animateTo(1f, spring(dampingRatio = 0.6f, stiffness = Spring.StiffnessMedium))
                            }
                            onTogglePlayPause()
                        },
                    contentAlignment = Alignment.Center
                ) {
                    val playFg = if (isImmersivePortrait) Color(0xFF0A0A0C) else SaltTheme.colors.onHighlight
                    if (playbackState.isBuffering) {
                        CircularProgressIndicator(
                            color = playFg,
                            strokeWidth = 3.dp,
                            modifier = Modifier.size(26.dp)
                        )
                    } else {
                        Icon(
                            imageVector = if (playbackState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = if (playbackState.isPlaying) "暂停" else "播放",
                            tint = playFg,
                            modifier = Modifier.size(36.dp)
                        )
                    }
                }
                IconButton(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onSkipNext()
                    },
                    modifier = Modifier.size(52.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SkipNext,
                        contentDescription = "下一曲",
                        tint = fgPrimary,
                        modifier = Modifier.size(36.dp)
                    )
                }
                PlayerToggleIconButton(
                    icon = when (playbackState.repeatMode) {
                        RepeatMode.ONE -> Icons.Rounded.RepeatOne
                        else -> Icons.Rounded.Repeat
                    },
                    contentDescription = "循环模式",
                    selected = playbackState.repeatMode != RepeatMode.OFF,
                    immersive = isImmersivePortrait,
                    showIndicatorDot = true,
                    normalInactiveTint = fgSecondary,
                    onClick = onCycleRepeat
                )
            }

            // Focused bottom utility bar: Lyrics, Queue, More (48dp touch targets; advanced tools live inside More sheet)
            var footerDragY by remember { mutableFloatStateOf(0f) }
            val speedActive = kotlin.math.abs(playbackState.playbackSpeed - 1.0f) > 0.02f
            val hasActiveMoreFeature = speedActive || playbackState.equalizer.enabled || playbackState.sleepTimer.active
            val moreSummary = buildList {
                if (speedActive) add(formatSpeedLabel(playbackState.playbackSpeed))
                if (playbackState.equalizer.enabled) add("EQ")
                if (playbackState.sleepTimer.active) {
                    val tLabel = when {
                        playbackState.sleepTimer.stopAfterCurrentTrack -> "本曲后停"
                        playbackState.sleepTimer.stopAfterTracksRemaining > 0 -> "余${playbackState.sleepTimer.stopAfterTracksRemaining}首"
                        else -> formatDuration(playbackState.sleepTimer.remainingMs)
                    }
                    add(tLabel)
                }
            }.joinToString("·")

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .pointerInput(Unit) {
                        detectVerticalDragGestures(
                            onDragStart = { footerDragY = 0f },
                            onVerticalDrag = { _, dragAmount -> footerDragY += dragAmount },
                            onDragEnd = {
                                if (footerDragY < -55f) showQueueSheet = true
                                footerDragY = 0f
                            },
                            onDragCancel = { footerDragY = 0f }
                        )
                    },
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp, bottom = 4.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    PlayerUtilityChipButton(
                        icon = Icons.Rounded.Lyrics,
                        label = if (showLyrics) "封面" else "歌词",
                        contentDescription = if (showLyrics) "切回封面" else "查看歌词",
                        selected = showLyrics,
                        immersive = isImmersivePortrait,
                        normalInactiveTint = fgSecondary,
                        onClick = {
                            coroutineScope.launch {
                                pagerState.animateScrollToPage(if (showLyrics) 0 else 1)
                            }
                        }
                    )

                    PlayerUtilityChipButton(
                        icon = Icons.AutoMirrored.Rounded.QueueMusic,
                        label = if (playbackState.queue.isNotEmpty()) "队列 ${playbackState.queue.size}" else "队列",
                        contentDescription = "播放队列",
                        selected = false,
                        immersive = isImmersivePortrait,
                        normalInactiveTint = fgSecondary,
                        onClick = { showQueueSheet = true }
                    )

                    PlayerUtilityChipButton(
                        icon = Icons.Rounded.MoreHoriz,
                        label = if (moreSummary.isNotBlank()) moreSummary else "更多",
                        contentDescription = "更多控制",
                        selected = hasActiveMoreFeature,
                        immersive = isImmersivePortrait,
                        normalInactiveTint = fgSecondary,
                        onClick = { showMoreSheet = true }
                    )
                }

            }
        }
        }
    }

    if (pendingMix != null && !showMoreSheet) {
        androidx.compose.ui.window.Popup(alignment = Alignment.TopCenter) {
            Text("正在生成 $pendingMix 混音 · 取消",Modifier.statusBarsPadding().background(SaltTheme.colors.subBackground)
                .clickable { cancelMix() }.padding(14.dp),color=SaltTheme.colors.text)
        }
    }
    if (showMoreSheet) {
        val bg = if (isImmersivePortrait) Color(0xFF191B20) else SaltTheme.colors.subBackground
        val fg = if (isImmersivePortrait) Color.White else SaltTheme.colors.text
        var metadata by remember { mutableStateOf(false) }
        ModalBottomSheet(onDismissRequest = { showMoreSheet = false }, containerColor = bg,
            sheetState = androidx.compose.material3.rememberModalBottomSheetState(skipPartiallyExpanded = true),
            shape = corners.sheetShape) {
            Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 18.dp)
                .padding(bottom = 18.dp)) {
                @Composable
                fun Action(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, dismiss: Boolean = true, action: () -> Unit) {
                    Row(Modifier.fillMaxWidth().clickable { if (dismiss) showMoreSheet = false; action() }.padding(vertical = 13.dp),
                        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        Icon(icon, null, tint = fg, modifier = Modifier.size(22.dp))
                        Text(label, color = fg, modifier = Modifier.weight(1f))
                        Text("›", color = fg.copy(alpha = 0.58f))
                    }
                }
                if (track != null) Row(verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    CoverArt(track.coverArtUrl, track.displayTitle, Modifier.size(52.dp), coverCacheKey, corners.small)
                    Column(Modifier.weight(1f)) {
                        Text(track.displayTitle, color = fg, fontWeight = FontWeight.Bold, fontSize = 18.sp,
                            maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text("${track.artist} · ${track.album}", color = fg.copy(alpha = 0.7f), fontSize = 13.sp,
                            maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    IconButton({ onToggleStar(track) }) {
                        Icon(if (track.isStarred) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder, "收藏", tint = fg)
                    }
                }
                Row(Modifier.fillMaxWidth().padding(vertical = 14.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    @Composable
                    fun Quick(icon: androidx.compose.ui.graphics.vector.ImageVector, title: String, action: () -> Unit) {
                        Column(Modifier.weight(1f).clip(corners.cardShape).background(fg.copy(alpha = 0.07f))
                            .clickable { showMoreSheet = false; action() }.padding(vertical = 12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            Icon(icon, null, tint = fg)
                            Text(title, fontSize = 12.sp, color = fg)
                        }
                    }
                    Quick(Icons.Rounded.Speed, "倍速 " + formatSpeedLabel(playbackState.playbackSpeed)) { showSpeedSheet = true }
                    Quick(Icons.Rounded.Equalizer, if (playbackState.equalizer.enabled) "均衡器 · 开" else "均衡器") { showEqSheet = true }
                    Quick(Icons.Rounded.Bedtime, when {
                        playbackState.sleepTimer.stopAfterCurrentTrack -> "本首结束"
                        playbackState.sleepTimer.stopAfterTracksRemaining > 0 -> "剩 ${playbackState.sleepTimer.stopAfterTracksRemaining} 首"
                        playbackState.sleepTimer.active -> formatDuration(playbackState.sleepTimer.remainingMs)
                        else -> "睡眠定时"
                    }) { showSleepSheet = true }
                }
                if (track != null) {
                    Action(Icons.Rounded.Add, "添加到歌单") { onAddToPlaylist(track) }
                    if (track.sourceType != SourceType.LOCAL && !track.isDownloadedOffline)
                        Action(Icons.Rounded.Download, "离线下载") { onDownload(track) }
                    if (pendingMix == null) {
                        Action(Icons.Rounded.Shuffle, "歌曲混音", dismiss = false) { onStartTrackMix(track) }
                        Action(Icons.Rounded.GraphicEq, "歌手混音", dismiss = false) { onStartArtistMix(track.artist) }
                    } else Text("正在生成 $pendingMix 混音 · 取消", Modifier.clickable { cancelMix() }.padding(14.dp), color = fgPrimary)
                    androidx.compose.material3.HorizontalDivider(color = fg.copy(alpha = 0.1f))
                    Action(Icons.Rounded.Person, "查看歌手") { onOpenArtistByTrack(track) }
                    Action(Icons.Rounded.Album, "查看专辑") { onOpenAlbumByTrack(track) }
                    Action(Icons.Rounded.Info, "音频规格") { showSpecsDialog = true }
                    if (playbackState.lyrics?.isSynced == true) Action(Icons.Rounded.Share, "分享歌词海报") { showPosterSheet = true }
                    androidx.compose.material3.HorizontalDivider(color = fg.copy(alpha = 0.1f))
                    Text(if (metadata) "歌曲信息与匹配  ↑" else "歌曲信息与匹配  ↓", color = fg,
                        modifier = Modifier.fillMaxWidth().clickable { metadata = !metadata }.padding(vertical = 16.dp))
                    if (metadata) {
                        Action(Icons.Rounded.Image, "更换封面") { showCoverPickerSheet = true }
                        Action(Icons.Rounded.Lyrics, "更换歌词") { showLyricsPickerSheet = true }
                        Action(Icons.Rounded.Refresh, "重新匹配") { onRematchMetadata() }
                    }
                }
            }
        }
    }

    if (showSpecsDialog && track != null) {
        AudioSpecsDialog(
            track = track,
            activeReplayGainDb = playbackState.activeReplayGainDb,
            onDismiss = { showSpecsDialog = false }
        )
    }

    if (showPosterSheet && track != null && playbackState.lyrics?.isSynced == true) {
        LyricPosterSheet(
            track = track,
            lines = playbackState.lyrics.syncedLines,
            initialActiveIndex = activeLyricIndex,
            onDismiss = { showPosterSheet = false },
            onFeedback = onFeedback
        )
    }

    if (showQueueSheet) {
        PlaybackQueue(playbackState, isImmersivePortrait, { showQueueSheet = false }, onSelectQueueIndex,
            onMoveQueueItem, onRemoveQueueItem, onRestoreQueueItem, onClearUpcomingQueue, onClearQueue,
            onSaveQueueAsPlaylist, onToggleAutoplay)
    }

    if (showSleepSheet) {
        ModalBottomSheet(
            onDismissRequest = { showSleepSheet = false },
            containerColor = SaltTheme.colors.subBackground
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("睡眠定时器", fontWeight = FontWeight.Bold, fontSize = 17.sp)
                val presets = listOf(15, 30, 45, 60)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    presets.forEach { mins ->
                        FilterPill(
                            label = "${mins}分钟",
                            selected = false,
                            onClick = {
                                onSetSleepTimerMinutes(mins)
                                showSleepSheet = false
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                Button(
                    onClick = {
                        onSetSleepAfterCurrentTrack()
                        showSleepSheet = false
                    },
                    text = "播完当前曲目后停止",
                    type = ButtonType.Highlight,
                    modifier = Modifier.fillMaxWidth()
                )
                Text("或按曲目数停止", color = SaltTheme.colors.subText, fontSize = 12.sp)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(1, 2, 3, 5).forEach { count ->
                        FilterPill(
                            label = "再播 $count 首",
                            selected = playbackState.sleepTimer.stopAfterTracksRemaining == count,
                            onClick = {
                                onSetSleepAfterTracks(count)
                                showSleepSheet = false
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                if (playbackState.sleepTimer.active) {
                    Button(
                        onClick = {
                            onCancelSleepTimer()
                            showSleepSheet = false
                        },
                        text = "取消定时",
                        type = ButtonType.Sub,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }

    if (showEqSheet) {
        ModalBottomSheet(
            onDismissRequest = { showEqSheet = false },
            containerColor = SaltTheme.colors.subBackground
        ) {
            EqualizerSheetContent(
                eq = playbackState.equalizer,
                onSetEnabled = onSetEqualizerEnabled,
                onSelectPreset = onSelectEqualizerPreset,
                onSetBandLevel = onSetEqualizerBandLevel
            )
        }
    }

    if (showStyleSheet) {
        CoverStylePickerSheet(
            currentStyle = coverStyle,
            onSelectStyle = onSelectCoverStyle,
            onOpenCoverPicker = if (track != null) { { showCoverPickerSheet = true } } else null,
            onOpenLyricsPicker = if (track != null) { { showLyricsPickerSheet = true } } else null,
            onDismiss = { showStyleSheet = false }
        )
    }

    if (showSpeedSheet) {
        PlaybackSpeedSheet(
            currentSpeed = playbackState.playbackSpeed,
            onSelectSpeed = onSelectPlaybackSpeed,
            onDismiss = { showSpeedSheet = false }
        )
    }

    if (showCoverPickerSheet && track != null) {
        com.helium.musicplayer.ui.components.CoverPickerSheet(
            track = track,
            apiEnabled = metadataEnrichEnabled,
            albumCount = albumCount,
            onAlbumCover = onAlbumCover,
            restoreCover = restoreCover,
            onSearchCovers = onSearchCoverCandidates,
            onSelectCover = { url, src ->
                onApplyManualCover(track.id, url, src)
                onFeedback("已更换封面（$src）")
            },
            onDismiss = { showCoverPickerSheet = false }
        )
    }

    if (showLyricsPickerSheet && track != null) {
        com.helium.musicplayer.ui.components.LyricsPickerSheet(
            track = track,
            apiEnabled = metadataEnrichEnabled,
            onSearchLyrics = onSearchLyricsCandidates,
            onSelectLyrics = { lrc, plain, src ->
                onApplyManualLyrics(track.id, lrc, plain, src)
                onFeedback("已更换歌词（$src）")
            },
            onDismiss = { showLyricsPickerSheet = false }
        )
    }
}

@Composable
private fun EqualizerSheetContent(
    eq: EqualizerUiState,
    onSetEnabled: (Boolean) -> Unit,
    onSelectPreset: (Int) -> Unit,
    onSetBandLevel: (Int, Int) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
    ) {
        Text("多段均衡器 (Equalizer)", fontWeight = FontWeight.Bold, fontSize = 17.sp)
        Spacer(modifier = Modifier.height(6.dp))
        if (!eq.available) {
            Text(
                text = "请先开始播放音频，或在支持系统音频音效的设备上使用均衡器。",
                color = SaltTheme.colors.subText,
                style = SaltTheme.textStyles.sub,
                modifier = Modifier.padding(vertical = 18.dp)
            )
            return
        }

        ItemSwitcher(
            state = eq.enabled,
            onChange = onSetEnabled,
            text = "启用均衡器",
            sub = "实时作用于当前播放音频会话"
        )

        if (eq.presets.isNotEmpty()) {
            Spacer(modifier = Modifier.height(8.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                itemsIndexed(eq.presets) { idx, presetName ->
                    FilterPill(
                        label = presetName.ifBlank { "预设 ${idx + 1}" },
                        selected = eq.presetIndex == idx,
                        onClick = { onSelectPreset(idx) }
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
        eq.bands.forEach { band ->
            val freqLabel = if (band.centerFreqHz >= 1000) {
                "${band.centerFreqHz / 1000} kHz"
            } else {
                "${band.centerFreqHz} Hz"
            }
            val dbValue = band.currentLevelMb / 100f
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = freqLabel,
                    color = SaltTheme.colors.subText,
                    fontSize = 12.sp,
                    modifier = Modifier.width(56.dp)
                )
                Slider(
                    value = band.currentLevelMb.toFloat(),
                    onValueChange = { onSetBandLevel(band.bandIndex, it.toInt()) },
                    valueRange = band.minLevelMb.toFloat()..band.maxLevelMb.toFloat(),
                    enabled = eq.enabled,
                    colors = SliderDefaults.colors(
                        thumbColor = SaltTheme.colors.highlight,
                        activeTrackColor = SaltTheme.colors.highlight
                    ),
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = "%+.1f".format(dbValue),
                    color = SaltTheme.colors.subText,
                    fontSize = 11.sp,
                    modifier = Modifier.width(40.dp),
                    textAlign = TextAlign.End
                )
            }
        }
        Spacer(modifier = Modifier.height(20.dp))
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PlayerToggleIconButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    selected: Boolean,
    immersive: Boolean,
    showIndicatorDot: Boolean,
    normalInactiveTint: Color,
    enabled: Boolean = true,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()

    val iconTint = if (immersive) {
        when {
            !enabled -> Color.White.copy(alpha = 0.35f)
            pressed || selected -> Color.White
            else -> Color.White.copy(alpha = 0.70f)
        }
    } else {
        when {
            !enabled -> normalInactiveTint.copy(alpha = 0.40f)
            selected -> SaltTheme.colors.highlight
            else -> normalInactiveTint
        }
    }
    val containerBg = if (immersive) {
        when {
            !enabled -> Color.Transparent
            pressed -> Color.White.copy(alpha = 0.24f)
            selected -> Color.White.copy(alpha = 0.16f)
            else -> Color.Transparent
        }
    } else {
        when {
            !enabled -> Color.Transparent
            pressed -> SaltTheme.colors.highlight.copy(alpha = 0.14f)
            else -> Color.Transparent
        }
    }

    Box(
        modifier = Modifier
            .size(48.dp)
            .clip(CircleShape)
            .background(containerBg)
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = iconTint,
            modifier = Modifier.size(24.dp)
        )
        if (showIndicatorDot && selected && enabled) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 5.dp)
                    .size(4.dp)
                    .clip(CircleShape)
                    .background(iconTint)
            )
        }
    }
}

@Composable
private fun PlayerUtilityChipButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    contentDescription: String,
    selected: Boolean,
    immersive: Boolean,
    normalInactiveTint: Color,
    enabled: Boolean = true,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()

    val contentTint = if (immersive) {
        when {
            !enabled -> Color.White.copy(alpha = 0.35f)
            pressed || selected -> Color.White
            else -> Color.White.copy(alpha = 0.70f)
        }
    } else {
        when {
            !enabled -> normalInactiveTint.copy(alpha = 0.40f)
            selected -> SaltTheme.colors.highlight
            else -> normalInactiveTint
        }
    }
    val containerBg = if (immersive) {
        when {
            !enabled -> Color.Transparent
            pressed -> Color.White.copy(alpha = 0.24f)
            selected -> Color.White.copy(alpha = 0.16f)
            else -> Color.Transparent
        }
    } else {
        when {
            !enabled -> Color.Transparent
            pressed -> SaltTheme.colors.highlight.copy(alpha = 0.12f)
            else -> Color.Transparent
        }
    }

    Row(
        modifier = Modifier
            .height(44.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(containerBg)
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = contentTint,
            modifier = Modifier.size(19.dp)
        )
        Text(
            text = label,
            color = contentTint,
            fontSize = 12.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LyricsPanel(
    trackId: String,
    lyrics: com.helium.musicplayer.core.model.Lyrics?,
    isLoadingLyrics: Boolean,
    isTranslatingLyrics: Boolean,
    hasAiTranslation: Boolean,
    activeIndex: Int,
    positionMsProvider: () -> Long,
    durationMs: Long,
    lyricOffsetMs: Long,
    appearance: com.helium.musicplayer.data.LyricAppearance,
    leftAligned: Boolean,
    bilingualMode: Int = LYRIC_BILINGUAL_BOTH,
    immersiveDark: Boolean = false,
    onSeekTo: (Long) -> Unit,
    onAdjustOffset: (Long) -> Unit,
    onResetOffset: () -> Unit,
    onToggleAlignment: () -> Unit,
    onSelectBilingualMode: (Int) -> Unit = {},
    onTranslateLyrics: () -> Unit,
    onOpenPoster: () -> Unit,
    onOpenLyricsPicker: () -> Unit = {},
    onOpenCoverPicker: () -> Unit = {},
    onLyricOptionsOpenChanged: (Boolean) -> Unit = {},
    onSwitchToCover: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val coroutineScope = rememberCoroutineScope()
    var showLyricOptionsSheet by remember { mutableStateOf(false) }
    androidx.compose.runtime.DisposableEffect(showLyricOptionsSheet) {
        onLyricOptionsOpenChanged(showLyricOptionsSheet)
        onDispose { onLyricOptionsOpenChanged(false) }
    }
    val hasBilingual = remember(lyrics) {
        lyrics?.syncedLines?.any { !it.secondaryText.isNullOrBlank() } == true
    }

    val primaryFg = if (immersiveDark) Color.White else SaltTheme.colors.text
    val secondaryFg = if (immersiveDark) Color.White.copy(alpha = 0.62f) else SaltTheme.colors.subText
    val activeFillColor = if (immersiveDark) Color.White else SaltTheme.colors.highlight
    val activeUnfilledColor = if (immersiveDark) {
        Color.White.copy(alpha = 0.38f)
    } else {
        SaltTheme.colors.text.copy(alpha = 0.34f)
    }
    val dockBg = if (immersiveDark) {
        Color.White.copy(alpha = 0.12f)
    } else {
        SaltTheme.colors.subBackground.copy(alpha = 0.88f)
    }
    val dockStroke = if (immersiveDark) {
        Color.White.copy(alpha = 0.16f)
    } else {
        SaltTheme.colors.stroke
    }

    val isChineseLyrics = remember(lyrics) {
        val synced = lyrics?.syncedLines.orEmpty()
        synced.isNotEmpty() &&
            com.helium.musicplayer.data.metadata.MetadataEnrichmentService.isPredominantlyChineseLyrics(synced)
    }

    Box(modifier = Modifier.fillMaxSize()) {
        when {
            isLoadingLyrics -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = activeFillColor)
                }
            }

            lyrics == null || lyrics.isEmpty -> {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .fillMaxSize()
                        .clickable(onClick = onSwitchToCover)
                        .padding(24.dp),
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = "暂无歌词",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = secondaryFg
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "向右滑动或轻触空白处切回专辑封面",
                        color = secondaryFg.copy(alpha = 0.8f),
                        style = SaltTheme.textStyles.sub
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    FilterPill(
                        label = "导入本地 .lrc / 在线搜索歌词",
                        selected = true,
                        onClick = onOpenLyricsPicker
                    )
                }
            }

            lyrics.isSynced -> {
                val listState = remember(trackId) { androidx.compose.foundation.lazy.LazyListState() }
                var selectedLineIndex by remember(trackId) { mutableStateOf<Int?>(null) }
                var manualScrollHold by remember(trackId) { mutableStateOf(false) }

                val dragging by listState.interactionSource.collectIsDraggedAsState()
                LaunchedEffect(dragging) {
                    if (dragging) {
                        manualScrollHold = true
                    } else if (manualScrollHold) {
                        delay(5000L)
                        manualScrollHold = false
                    }
                }

                LaunchedEffect(selectedLineIndex) {
                    if (selectedLineIndex != null) {
                        delay(4500L)
                        selectedLineIndex = null
                    }
                }

                LaunchedEffect(trackId, activeIndex, selectedLineIndex, manualScrollHold) {
                    if (selectedLineIndex != null || manualScrollHold) return@LaunchedEffect
                    val target = (activeIndex - 2).coerceAtLeast(0)
                    if (target < lyrics.syncedLines.size) {
                        listState.animateScrollToItem(target)
                    }
                }

                val edgeFadeBrush = remember {
                    Brush.verticalGradient(
                        0.0f to Color.Transparent,
                        0.10f to Color.Black,
                        0.86f to Color.Black,
                        1.0f to Color.Transparent
                    )
                }

                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
                        .drawWithContent {
                            drawContent()
                            drawRect(brush = edgeFadeBrush, blendMode = BlendMode.DstIn)
                        },
                    contentPadding = PaddingValues(top = 48.dp, bottom = 76.dp),
                    verticalArrangement = Arrangement.spacedBy(appearance.gap.dp)
                ) {
                    itemsIndexed(
                        items = lyrics.syncedLines,
                        key = { idx, line -> "${idx}_${line.timestampMs}" }
                    ) { index, line ->
                        val isActive = index == activeIndex
                        val nextLineTimestamp = lyrics.syncedLines.getOrNull(index + 1)?.timestampMs
                        val isSelected = index == selectedLineIndex
                        val lineScale by animateFloatAsState(
                            targetValue = if (isActive) 1.07f else 1.0f,
                            animationSpec = spring(dampingRatio = 0.84f, stiffness = Spring.StiffnessMediumLow),
                            label = "lyricScale"
                        )
                        val lineAlpha by animateFloatAsState(
                            targetValue = when {
                                isActive || isSelected -> 1.0f
                                kotlin.math.abs(index - activeIndex) == 1 -> 0.68f
                                kotlin.math.abs(index - activeIndex) == 2 -> 0.50f
                                else -> 0.35f
                            },
                            animationSpec = tween(220),
                            label = "lyricAlpha"
                        )
                        val rowShape = RoundedCornerShape(8.dp)
                        val alignStart = leftAligned || isSelected
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(rowShape)
                                .then(
                                    if (isSelected) {
                                        Modifier
                                            .background(activeFillColor.copy(alpha = 0.12f))
                                            .border(
                                                width = Dp.Hairline,
                                                color = activeFillColor.copy(alpha = 0.35f),
                                                shape = rowShape
                                            )
                                    } else {
                                        Modifier
                                    }
                                )
                                .clickable {
                                    selectedLineIndex = if (isSelected) null else index
                                }
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            AnimatedVisibility(
                                visible = isSelected,
                                enter = expandHorizontally(tween(170)) + fadeIn(tween(150)),
                                exit = shrinkHorizontally(tween(150)) + fadeOut(tween(120))
                            ) {
                                Row(
                                    modifier = Modifier
                                        .padding(end = 8.dp)
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(SaltTheme.colors.highlight)
                                        .clickable {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onSeekTo(line.timestampMs)
                                            selectedLineIndex = null
                                        }
                                        .padding(horizontal = 7.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.PlayArrow,
                                        contentDescription = "跳转到此句",
                                        tint = SaltTheme.colors.onHighlight,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = formatDuration(line.timestampMs),
                                        color = SaltTheme.colors.onHighlight,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }

                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .graphicsLayer {
                                        scaleX = lineScale
                                        scaleY = lineScale
                                        alpha = lineAlpha
                                        transformOrigin = TransformOrigin(
                                            pivotFractionX = if (alignStart) 0f else 0.5f,
                                            pivotFractionY = 0.5f
                                        )
                                    },
                                horizontalAlignment = if (alignStart) Alignment.Start else Alignment.CenterHorizontally
                            ) {
                                val showPrimary = !(hasBilingual && bilingualMode == 2 && !line.secondaryText.isNullOrBlank())
                                val showSecondary = !line.secondaryText.isNullOrBlank() && (!hasBilingual || bilingualMode != 1)
                                if (showPrimary) {
                                    if (isActive) {
                                        com.helium.musicplayer.ui.components.KaraokeLyricText(
                                            text = line.text,
                                            progressProvider = {
                                                computeLyricLineProgress(
                                                    line = line,
                                                    nextTimestampMs = nextLineTimestamp,
                                                    durationMs = durationMs,
                                                    lyricTimeMs = positionMsProvider() + lyricOffsetMs
                                                )
                                            },
                                            filledColor = activeFillColor,
                                            unfilledColor = activeUnfilledColor,
                                            fontSize = (appearance.size + if (leftAligned) 2 else 0).sp,
                                            fontWeight = if (appearance.bold) FontWeight.Bold else FontWeight.Medium,
                                            textAlign = if (alignStart) TextAlign.Start else TextAlign.Center
                                        )
                                    } else {
                                        Text(
                                            text = line.text,
                                            color = if (isSelected) activeFillColor else primaryFg,
                                            fontSize = (appearance.size + if (leftAligned) 1 else -1).sp,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                            textAlign = if (alignStart) TextAlign.Start else TextAlign.Center
                                        )
                                    }
                                }
                                if (showSecondary) {
                                    val subLine = line.secondaryText.orEmpty()
                                    if (showPrimary) Spacer(modifier = Modifier.height(3.dp))
                                    Text(
                                        text = subLine,
                                        color = if (isActive || isSelected) {
                                            if (!showPrimary) activeFillColor else primaryFg.copy(alpha = 0.86f)
                                        } else {
                                            secondaryFg.copy(alpha = 0.80f)
                                        },
                                        fontSize = if (!showPrimary) 18.sp else if (leftAligned) 14.sp else 13.sp,
                                        fontWeight = if (!showPrimary && isActive) FontWeight.Bold else FontWeight.Normal,
                                        textAlign = if (alignStart) TextAlign.Start else TextAlign.Center
                                    )
                                }
                            }
                        }
                    }
                }

                // Floating "Return to current lyric" pill when user scrolled manually
                AnimatedVisibility(
                    visible = manualScrollHold,
                    enter = fadeIn(tween(MotionTokens.FAST_MS)),
                    exit = fadeOut(tween(MotionTokens.FAST_MS)),
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(bottom = 10.dp, start = 4.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(16.dp))
                            .background(SaltTheme.colors.highlight)
                            .clickable {
                                manualScrollHold = false
                                selectedLineIndex = null
                                coroutineScope.launch {
                                    val target = (activeIndex - 2).coerceAtLeast(0)
                                    if (target < lyrics.syncedLines.size) {
                                        listState.animateScrollToItem(target)
                                    }
                                }
                            }
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = "回到当前歌词",
                            color = SaltTheme.colors.onHighlight,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            else -> {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .clickable(onClick = onSwitchToCover),
                    contentPadding = PaddingValues(top = 24.dp, bottom = 72.dp)
                ) {
                    item {
                        Text(
                            text = lyrics.plainText.orEmpty(),
                            color = primaryFg,
                            fontSize = 16.sp,
                            textAlign = if (leftAligned) TextAlign.Start else TextAlign.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp)
                        )
                    }
                }
            }
        }

        // Apple Music / NetEase-inspired minimalist floating bottom capsule toolbar (clean, unobtrusive)
        if (!isLoadingLyrics && lyrics != null && !lyrics.isEmpty) {
            Row(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(bottom = 8.dp, end = 2.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(dockBg)
                    .border(Dp.Hairline, dockStroke, RoundedCornerShape(18.dp))
                    .padding(horizontal = 6.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                // Only show Translate button for non-Chinese synced lyrics
                if (lyrics.isSynced && !isChineseLyrics) {
                    val activePillBg = if (immersiveDark) Color.White.copy(alpha = 0.16f) else SaltTheme.colors.highlight.copy(alpha = 0.2f)
                    val activePillFg = if (immersiveDark) Color.White else SaltTheme.colors.highlight
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(
                                if (hasAiTranslation || isTranslatingLyrics) activePillBg else Color.Transparent
                            )
                            .clickable(enabled = !isTranslatingLyrics, onClick = onTranslateLyrics)
                            .padding(horizontal = 9.dp, vertical = 5.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (isTranslatingLyrics) "译..." else "译",
                            color = if (hasAiTranslation || isTranslatingLyrics) activePillFg else primaryFg.copy(alpha = 0.70f),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                if (hasBilingual) {
                    val modeLabel = when (bilingualMode) {
                        1 -> "原"
                        2 -> "译"
                        else -> "双"
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (immersiveDark) Color.White.copy(alpha = 0.16f) else SaltTheme.colors.highlight.copy(alpha = 0.16f))
                            .clickable { onSelectBilingualMode((bilingualMode + 1) % 3) }
                            .padding(horizontal = 9.dp, vertical = 5.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = modeLabel,
                            color = if (immersiveDark) Color.White else SaltTheme.colors.highlight,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                if (lyrics.isSynced) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .clickable(onClick = onOpenPoster)
                            .padding(horizontal = 9.dp, vertical = 5.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "海报",
                            color = primaryFg.copy(alpha = 0.78f),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(
                            if (lyricOffsetMs != 0L && immersiveDark) Color.White.copy(alpha = 0.16f) else Color.Transparent
                        )
                        .clickable { showLyricOptionsSheet = true }
                        .padding(horizontal = 9.dp, vertical = 5.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (lyricOffsetMs != 0L) "%+.1fs ···".format(lyricOffsetMs / 1000f) else "···",
                        color = if (lyricOffsetMs != 0L) {
                            if (immersiveDark) Color.White else SaltTheme.colors.highlight
                        } else {
                            primaryFg.copy(alpha = 0.78f)
                        },
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }

    if (showLyricOptionsSheet) {
        ModalBottomSheet(
            onDismissRequest = { showLyricOptionsSheet = false },
            containerColor = SaltTheme.colors.subBackground,
            shape = RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 26.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("歌词与封面设置", fontWeight = FontWeight.Bold, fontSize = 17.sp)

                if (lyrics?.isSynced == true) {
                    Text("歌词时间轴微调", color = SaltTheme.colors.subText, fontSize = 12.sp)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterPill(
                            label = "提前 0.5s",
                            selected = false,
                            onClick = { onAdjustOffset(-500L) },
                            modifier = Modifier.weight(1f)
                        )
                        FilterPill(
                            label = if (lyricOffsetMs == 0L) "标准 0.0s" else "%+.1fs (重置)".format(lyricOffsetMs / 1000f),
                            selected = lyricOffsetMs != 0L,
                            onClick = onResetOffset,
                            modifier = Modifier.weight(1.1f)
                        )
                        FilterPill(
                            label = "延后 0.5s",
                            selected = false,
                            onClick = { onAdjustOffset(500L) },
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Text("排版对齐", color = SaltTheme.colors.subText, fontSize = 12.sp)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterPill(
                            label = "居中排版",
                            selected = !leftAligned,
                            onClick = { if (leftAligned) onToggleAlignment() },
                            modifier = Modifier.weight(1f)
                        )
                        FilterPill(
                            label = "居左呼吸排版",
                            selected = leftAligned,
                            onClick = { if (!leftAligned) onToggleAlignment() },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                Text("手动替换（支持本地文件或公开接口自选）", color = SaltTheme.colors.subText, fontSize = 12.sp)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = {
                            showLyricOptionsSheet = false
                            onOpenLyricsPicker()
                        },
                        text = "更换歌词",
                        type = ButtonType.Highlight,
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        onClick = {
                            showLyricOptionsSheet = false
                            onOpenCoverPicker()
                        },
                        text = "更换封面",
                        type = ButtonType.Sub,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

