package com.helium.musicplayer.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.onClick
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.Dns
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.OfflinePin
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import coil.compose.SubcomposeAsyncImage
import coil.compose.SubcomposeAsyncImageContent
import com.helium.musicplayer.core.model.PlaybackUiState
import com.helium.musicplayer.core.model.Playlist
import com.helium.musicplayer.core.model.SourceType
import com.helium.musicplayer.core.model.Track
import com.moriafly.salt.ui.Button
import com.moriafly.salt.ui.ButtonType
import com.moriafly.salt.ui.ItemDivider
import com.moriafly.salt.ui.ItemEdit
import com.moriafly.salt.ui.SaltTheme
import com.moriafly.salt.ui.Text
import com.moriafly.salt.ui.UnstableSaltUiApi

private val MonogramPalettes = listOf(
    Color(0xFF4A6FA5) to Color(0xFF284B7A),
    Color(0xFFB84A7A) to Color(0xFF832D58),
    Color(0xFF3E7B67) to Color(0xFF225444),
    Color(0xFF8A731F) to Color(0xFF5D4C12),
    Color(0xFF6B5B95) to Color(0xFF45366B),
    Color(0xFFAD5D3B) to Color(0xFF7B3B21)
)

/**
 * Unified large-title top navigation bar shared across 首页 / 曲库 / 我的.
 * Spec: 64dp height, 26sp Bold title, 20dp left padding, 12dp right padding, 22dp icons in 48dp targets.
 */
@Composable
fun UnifiedPageTopBar(
    title: String,
    modifier: Modifier = Modifier,
    showDivider: Boolean = false,
    actions: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit = {}
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp)
                .padding(start = 20.dp, end = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title,
                fontSize = 26.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                content = actions
            )
        }
        if (showDivider) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(Dp.Hairline)
                    .background(SaltTheme.colors.stroke.copy(alpha = 0.65f))
            )
        }
    }
}

@Composable
fun TopBarActionIconButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    tint: Color = SaltTheme.colors.text,
    enabled: Boolean = true,
    modifier: Modifier = Modifier
) {
    IconButton(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.size(48.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = if (enabled) tint else tint.copy(alpha = 0.35f),
            modifier = Modifier.size(22.dp)
        )
    }
}

@Composable
fun CoverArt(
    url: String?,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    cacheKey: String? = null,
    cornerRadius: Dp = 6.dp,
    isAlbumPlaceholder: Boolean = false,
    isArtistAvatar: Boolean = false,
    imageAlignment: Alignment = Alignment.Center,
    scale: ContentScale = ContentScale.Crop
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val isDark = SaltTheme.configs.isDarkTheme
    val shape = RoundedCornerShape(cornerRadius)
    val label = contentDescription.orEmpty().trim()
    val monogram = label.firstOrNull()?.uppercaseChar()?.toString()
    val paletteIndex = remember(label) {
        if (label.isEmpty()) 0 else kotlin.math.abs(label.hashCode()) % MonogramPalettes.size
    }
    val (rawStart, rawEnd) = MonogramPalettes[paletteIndex]
    val cStart = if (isArtistAvatar && isDark) androidx.compose.ui.graphics.lerp(rawStart, Color(0xFF1F2229), 0.45f) else rawStart
    val cEnd = if (isArtistAvatar && isDark) androidx.compose.ui.graphics.lerp(rawEnd, Color(0xFF15171C), 0.45f) else rawEnd

    @Composable
    fun FallbackArtwork() {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    androidx.compose.ui.graphics.Brush.linearGradient(listOf(cStart, cEnd))
                ),
            contentAlignment = Alignment.Center
        ) {
            if (!monogram.isNullOrBlank()) {
                Text(
                    text = monogram,
                    color = Color.White.copy(alpha = 0.90f),
                    fontSize = if (isArtistAvatar) 16.sp else 18.sp,
                    fontWeight = FontWeight.SemiBold
                )
            } else {
                Icon(
                    imageVector = if (isAlbumPlaceholder) Icons.Rounded.Album else Icons.Rounded.MusicNote,
                    contentDescription = contentDescription,
                    tint = Color.White.copy(alpha = 0.85f),
                    modifier = Modifier.size(24.dp)
                )
            }
        }
    }

    Box(
        modifier = modifier
            .clip(shape)
            .background(SaltTheme.colors.highlight.copy(alpha = 0.08f)),
        contentAlignment = Alignment.Center
    ) {
        if (url.isNullOrBlank()) {
            FallbackArtwork()
        } else {
            val request = remember(url, cacheKey, isArtistAvatar, isDark) {
                coil.request.ImageRequest.Builder(context)
                    .data(url)
                    .apply {
                        if (!cacheKey.isNullOrBlank()) {
                            memoryCacheKey(cacheKey)
                            diskCacheKey(cacheKey)
                        }
                        if (isArtistAvatar && isDark) {
                            allowHardware(false)
                        }
                    }
                    .diskCachePolicy(coil.request.CachePolicy.ENABLED)
                    .memoryCachePolicy(coil.request.CachePolicy.ENABLED)
                    .build()
            }
            SubcomposeAsyncImage(
                model = request,
                contentDescription = contentDescription,
                contentScale = scale,
                alignment = imageAlignment,
                modifier = Modifier.fillMaxSize(),
                loading = { FallbackArtwork() },
                error = { FallbackArtwork() },
                success = { state ->
                    val bitmap = (state.result.drawable as? android.graphics.drawable.BitmapDrawable)?.bitmap
                    val useFallback = isArtistAvatar && isDark && bitmap != null &&
                        remember(url, bitmap) { isBrightMonochromePlaceholder(bitmap) }
                    if (useFallback) {
                        FallbackArtwork()
                    } else {
                        SubcomposeAsyncImageContent()
                    }
                }
            )
        }
    }
}

/**
 * Detects Navidrome/Subsonic's built-in bright light-gray artist placeholder image
 * (zero color saturation, predominantly >0.82 luminance, almost no dark shadows)
 * so dark mode never renders a harsh white circle patch.
 */
private fun isBrightMonochromePlaceholder(bitmap: android.graphics.Bitmap): Boolean {
    if (bitmap.isRecycled || bitmap.width < 8 || bitmap.height < 8) return false
    return runCatching {
        val w = bitmap.width
        val h = bitmap.height
        val stepX = (w / 14).coerceAtLeast(1)
        val stepY = (h / 14).coerceAtLeast(1)
        var total = 0
        var bright = 0
        var dark = 0
        var colorful = 0
        var y = 0
        while (y < h) {
            var x = 0
            while (x < w) {
                val px = bitmap.getPixel(x, y)
                val r = (px shr 16) and 0xFF
                val g = (px shr 8) and 0xFF
                val b = px and 0xFF
                val maxC = maxOf(r, g, b)
                val minC = minOf(r, g, b)
                if (maxC - minC > 18) colorful++
                val lum = (0.2126 * r + 0.7152 * g + 0.0722 * b) / 255.0
                if (lum > 0.80) bright++
                if (lum < 0.38) dark++
                total++
                x += stepX
            }
            y += stepY
        }
        total > 0 &&
            colorful.toFloat() / total < 0.03f &&
            bright.toFloat() / total > 0.72f &&
            dark.toFloat() / total < 0.05f
    }.getOrDefault(false)
}

@Composable
fun SourceChipBadge(
    sourceType: SourceType,
    label: String,
    modifier: Modifier = Modifier
) {
    val (bgColor, fgColor, icon) = when (sourceType) {
        SourceType.LOCAL -> Triple(
            SaltTheme.colors.subText.copy(alpha = 0.12f),
            SaltTheme.colors.subText,
            Icons.Rounded.Smartphone
        )

        SourceType.NAVIDROME -> Triple(
            SaltTheme.colors.highlight.copy(alpha = 0.14f),
            SaltTheme.colors.highlight,
            Icons.Rounded.Cloud
        )

        SourceType.JELLYFIN -> Triple(
            Color(0xFF7C3AED).copy(alpha = 0.14f),
            Color(0xFF9F67FF),
            Icons.Rounded.Dns
        )

        SourceType.WEBDAV -> Triple(
            Color(0xFF00897B).copy(alpha = 0.14f),
            Color(0xFF26A69A),
            Icons.Rounded.Folder
        )

        SourceType.GOOGLE_DRIVE -> Triple(
            Color(0xFF0F9D58).copy(alpha = 0.14f),
            Color(0xFF0F9D58),
            Icons.Rounded.Cloud
        )
    }
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .background(bgColor)
            .padding(horizontal = 6.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = fgColor,
            modifier = Modifier.size(11.dp)
        )
        Text(
            text = label,
            color = fgColor,
            fontSize = 10.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun AnimatedPlayingIndicator(
    isPlaying: Boolean,
    tint: Color,
    modifier: Modifier = Modifier
) {
    val barHeights = if (isPlaying) {
        val transition = androidx.compose.animation.core.rememberInfiniteTransition(label = "playingEqBars")
        val b1 by transition.animateFloat(
            initialValue = 0.25f,
            targetValue = 1.0f,
            animationSpec = androidx.compose.animation.core.infiniteRepeatable(
                animation = tween(360, easing = androidx.compose.animation.core.FastOutSlowInEasing),
                repeatMode = androidx.compose.animation.core.RepeatMode.Reverse
            ),
            label = "eqBar1"
        )
        val b2 by transition.animateFloat(
            initialValue = 0.95f,
            targetValue = 0.28f,
            animationSpec = androidx.compose.animation.core.infiniteRepeatable(
                animation = tween(440, easing = androidx.compose.animation.core.FastOutSlowInEasing),
                repeatMode = androidx.compose.animation.core.RepeatMode.Reverse
            ),
            label = "eqBar2"
        )
        val b3 by transition.animateFloat(
            initialValue = 0.35f,
            targetValue = 0.92f,
            animationSpec = androidx.compose.animation.core.infiniteRepeatable(
                animation = tween(310, easing = androidx.compose.animation.core.FastOutSlowInEasing),
                repeatMode = androidx.compose.animation.core.RepeatMode.Reverse
            ),
            label = "eqBar3"
        )
        listOf(b1, b2, b3)
    } else {
        listOf(0.32f, 0.55f, 0.32f)
    }

    Row(
        modifier = modifier.size(18.dp),
        horizontalArrangement = Arrangement.spacedBy(2.5.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.Bottom
    ) {
        barHeights.forEach { frac ->
            Box(
                modifier = Modifier
                    .width(3.dp)
                    .height((16f * frac).dp.coerceAtLeast(3.dp))
                    .clip(RoundedCornerShape(1.5.dp))
                    .background(tint)
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun TrackRow(
    track: Track,
    isCurrent: Boolean,
    onClick: () -> Unit,
    isPlaying: Boolean = false,
    onToggleStar: (() -> Unit)? = null,
    onPlayNext: (() -> Unit)? = null,
    onAddToQueue: (() -> Unit)? = null,
    onAddToPlaylist: (() -> Unit)? = null,
    onDownloadOffline: (() -> Unit)? = null,
    onDeleteOffline: (() -> Unit)? = null,
    onShowSpecs: (() -> Unit)? = null,
    onRemoveFromPlaylist: (() -> Unit)? = null,
    onStartTrackMix: (() -> Unit)? = null,
    onStartArtistMix: (() -> Unit)? = null,
    isStreamCached: Boolean = false,
    showCacheBadge: Boolean = true,
    isDimmedOffline: Boolean = false,
    downloadProgress: Float? = null,
    trackNumberPrefix: Int? = null,
    compact: Boolean = false,
    subtitle: String? = null,
    detailed: Boolean = false,
    showSourceBadge: Boolean = true,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val corners = com.helium.musicplayer.ui.theme.LocalHeliumCorners.current
    var showActionSheet by remember { mutableStateOf(false) }
    val hasMenu = onPlayNext != null || onAddToQueue != null || onAddToPlaylist != null ||
        onDownloadOffline != null || onShowSpecs != null || onRemoveFromPlaylist != null ||
        onStartTrackMix != null || onStartArtistMix != null

    Row(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer { alpha = if (isDimmedOffline) 0.42f else 1f }
            .combinedClickable(
                onClick = onClick,
                enabled = !isDimmedOffline,
                onLongClick = if (hasMenu) {
                    {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        showActionSheet = true
                    }
                } else null
            )
            .padding(start = 14.dp, end = 6.dp, top = 10.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (trackNumberPrefix != null) {
            Box(
                modifier = Modifier.width(28.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                if (isCurrent) {
                    AnimatedPlayingIndicator(
                        isPlaying = isPlaying,
                        tint = SaltTheme.colors.highlight
                    )
                } else {
                    Text(
                        text = trackNumberPrefix.toString(),
                        color = SaltTheme.colors.subText,
                        style = SaltTheme.textStyles.sub
                    )
                }
            }
        } else {
            Box(modifier = Modifier.size(46.dp)) {
                CoverArt(
                    url = track.coverArtUrl,
                    cacheKey = track.coverArtKey?.let { "cover:${track.sourceId}:$it" },
                    contentDescription = track.title,
                    cornerRadius = corners.small,
                    modifier = Modifier.fillMaxSize()
                )
                if (isCurrent) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color.Black.copy(alpha = 0.48f)),
                        contentAlignment = Alignment.Center
                    ) {
                        AnimatedPlayingIndicator(
                            isPlaying = isPlaying,
                            tint = Color.White
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.width(12.dp))
        }

        Column(modifier = Modifier.weight(1f)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = track.displayTitle,
                    fontSize = if (compact) 14.sp else androidx.compose.ui.unit.TextUnit.Unspecified,
                    color = if (isCurrent) SaltTheme.colors.highlight else SaltTheme.colors.text,
                    fontWeight = if (isCurrent) FontWeight.SemiBold else FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                if (showCacheBadge && track.isDownloadedOffline) {
                    Icon(
                        imageVector = Icons.Rounded.OfflinePin,
                        contentDescription = "已离线下载",
                        tint = SaltTheme.colors.highlight,
                        modifier = Modifier.size(14.dp)
                    )
                } else if (downloadProgress != null) {
                    CircularProgressIndicator(
                        progress = { downloadProgress.coerceIn(0.05f, 1f) },
                        modifier = Modifier.size(14.dp),
                        strokeWidth = 2.dp,
                        color = SaltTheme.colors.highlight
                    )
                } else if (showCacheBadge && isStreamCached && track.sourceType != SourceType.LOCAL) {
                    Icon(
                        imageVector = Icons.Rounded.RadioButtonUnchecked,
                        contentDescription = "已本机缓存",
                        tint = SaltTheme.colors.highlight.copy(alpha = 0.72f),
                        modifier = Modifier.size(13.dp)
                    )
                }
            }
            if (subtitle != "") Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (showSourceBadge) {
                    SourceChipBadge(
                        sourceType = track.sourceType,
                        label = if (track.sourceType == SourceType.LOCAL) "本地" else track.sourceName
                    )
                }
                Text(
                    text = subtitle ?: buildString {
                        append(track.artist)
                        if (track.album.isNotBlank()) {
                            append(" · ")
                            append(track.album)
                        }
                    },
                    color = SaltTheme.colors.subText,
                    style = SaltTheme.textStyles.sub,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
            }
        }

        Spacer(modifier = Modifier.width(6.dp))

        if (!compact) Column(horizontalAlignment = Alignment.End) {
            if (track.isLosslessFormat || (detailed && track.qualityBadge != null)) {
                val badge = if (detailed) track.qualityBadge.orEmpty() else if ((track.bitDepth ?: 0) >= 24 && (track.sampleRateHz ?: 0) > 48000) "Hi-Res" else "无损"
                Text(
                    text = badge,
                    color = SaltTheme.colors.subText,
                    fontSize = 10.sp,
                    maxLines = 1
                )
            }
            if (track.durationMs > 0L) {
                Text(
                    text = formatDuration(track.durationMs),
                    color = SaltTheme.colors.subText,
                    fontSize = 11.sp
                )
            }
        }

        if (onToggleStar != null) {
            val pulse = remember { Animatable(1f) }
            val scope = rememberCoroutineScope()
            val reduced = com.helium.musicplayer.ui.theme.rememberReducedMotionEnabled()
            IconButton(
                onClick = {
                    if (!reduced) scope.launch {
                        pulse.animateTo(1.24f, tween(90))
                        pulse.animateTo(1f, spring(dampingRatio = 0.56f))
                    }
                    onToggleStar()
                },
                modifier = Modifier.size(32.dp)
            ) {
                Icon(
                    imageVector = if (track.isStarred) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                    contentDescription = if (track.isStarred) "取消收藏" else "收藏",
                    tint = if (track.isStarred) Color(0xFFE53935) else SaltTheme.colors.subText.copy(alpha = 0.6f),
                    modifier = Modifier.size(17.dp).graphicsLayer { scaleX = pulse.value; scaleY = pulse.value }
                )
            }
        }

        if (hasMenu) {
            IconButton(
                onClick = { showActionSheet = true },
                modifier = Modifier.size(32.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.MoreVert,
                    contentDescription = "更多操作",
                    tint = SaltTheme.colors.subText,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }

    if (showActionSheet && hasMenu) {
        TrackActionSheet(
            track = track,
            isStreamCached = isStreamCached,
            onDismiss = { showActionSheet = false },
            onPlayNow = onClick,
            onPlayNext = onPlayNext,
            onAddToQueue = onAddToQueue,
            onAddToPlaylist = if (track.sourceType == SourceType.NAVIDROME) onAddToPlaylist else null,
            onStartTrackMix = onStartTrackMix,
            onStartArtistMix = onStartArtistMix,
            onToggleStar = onToggleStar,
            onDownloadOffline = onDownloadOffline,
            onDeleteOffline = onDeleteOffline,
            onShowSpecs = onShowSpecs,
            onRemoveFromPlaylist = onRemoveFromPlaylist
        )
    }
}

@Composable
internal fun rememberPlaybackAccent(track: Track?): Color {
    return artworkAccent(track?.coverArtUrl, track?.coverArtKey?.let { "cover:${track.sourceId}:$it" }) ?: SaltTheme.colors.highlight
}

private val paletteCache = android.util.LruCache<String, Color>(64)

@Composable
internal fun artworkAccent(url: String?, coverCacheKey: String?): Color? {
    val context = androidx.compose.ui.platform.LocalContext.current
    var extractedAccent by remember { mutableStateOf<Color?>(null) }
    LaunchedEffect(url, coverCacheKey) {
        if (url.isNullOrBlank()) {
            extractedAccent = null
            return@LaunchedEffect
        }
        val key = coverCacheKey ?: url
        paletteCache.get(key)?.let { extractedAccent = it; return@LaunchedEffect }
        extractedAccent = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            runCatching {
                val req = coil.request.ImageRequest.Builder(context)
                    .data(url)
                    .apply {
                        if (!coverCacheKey.isNullOrBlank()) {
                            memoryCacheKey(coverCacheKey)
                            diskCacheKey(coverCacheKey)
                        }
                    }
                    .size(96)
                    .allowHardware(false)
                    .build()
                val res = coil.Coil.imageLoader(context).execute(req)
                val bmp = ((res as? coil.request.SuccessResult)?.drawable as? android.graphics.drawable.BitmapDrawable)?.bitmap
                    ?: return@runCatching null
                val palette = androidx.palette.graphics.Palette.from(bmp).generate()
                val c = palette.getVibrantColor(
                    palette.getMutedColor(palette.getDominantColor(0))
                )
                if (c == 0) null else Color(c).also { paletteCache.put(key, it) }
            }.getOrNull()
        }
    }

    return extractedAccent
}

private val creditLine = Regex(
    """^\s*(?:(?:作词|作曲|编曲|制作人|词曲|作词人|作曲人|混音|录音|母带|监制|出品人|演唱|词|曲|lyrics by|music by|composed by|produced by|arranged by)\s*[:：].*|(?:作词|作曲|编曲|制作人|lyrics by|music by|composed by|produced by|arranged by)\s+.+)$""",
    RegexOption.IGNORE_CASE
)

internal fun miniLyric(text: String?) = text?.trim()?.takeUnless { it.isBlank() || creditLine.matches(it) }

@Composable
fun MiniPlayerBar(
    fused: Boolean = false,
    openQueue: () -> Unit = {},
    backdrop: androidx.compose.ui.graphics.layer.GraphicsLayer?,
    accent: Color,
    onDragProgress: (Float) -> Unit = {},
    playbackState: PlaybackUiState,
    style: com.helium.musicplayer.core.model.MiniPlayerStyle = com.helium.musicplayer.core.model.MiniPlayerStyle.FROSTED_GLASS,
    showLyrics: Boolean = false,
    onOpenNowPlaying: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onToggleStar: (Track) -> Unit,
    onSkipNext: () -> Unit,
    onSkipPrevious: () -> Unit,
    modifier: Modifier = Modifier
) {
    val track = playbackState.currentTrack ?: return
    val animatedGlowAccent by androidx.compose.animation.animateColorAsState(
        accent, tween(450), label = "miniBarGlowAccent"
    )
    val isDark = SaltTheme.configs.isDarkTheme
    val progress = if (playbackState.durationMs > 0L) {
        (playbackState.positionMs.toFloat() / playbackState.durationMs.toFloat()).coerceIn(0f, 1f)
    } else 0f

    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val reducedMotion = com.helium.musicplayer.ui.theme.rememberReducedMotionEnabled()
    val heightDp = androidx.compose.ui.platform.LocalConfiguration.current.screenHeightDp
    val openingHeight = with(androidx.compose.ui.platform.LocalDensity.current) { heightDp.dp.toPx().coerceAtLeast(1f) }
    val dragOffsetX = remember { Animatable(0f) }
    var thresholdHapticFired by remember { mutableStateOf(false) }
    var verticalDragTotal by remember { mutableFloatStateOf(0f) }
    val heartScale = remember { Animatable(1f) }
    val corners = com.helium.musicplayer.ui.theme.LocalHeliumCorners.current
    val shape = when (corners.style) {
        com.helium.musicplayer.core.model.CornerStyle.SOFT_PILL -> RoundedCornerShape(26.dp)
        com.helium.musicplayer.core.model.CornerStyle.STANDARD -> RoundedCornerShape(16.dp)
        com.helium.musicplayer.core.model.CornerStyle.SUBTLE -> RoundedCornerShape(10.dp)
    }

    val activeMiniLyric = remember(
        showLyrics,
        playbackState.lyrics,
        playbackState.positionMs,
        playbackState.lyricOffsetMs
    ) {
        if (!showLyrics) return@remember null
        val lines = playbackState.lyrics?.syncedLines
        if (lines.isNullOrEmpty()) return@remember null
        val adjustedPos = playbackState.positionMs + playbackState.lyricOffsetMs
        miniLyric(lines.lastOrNull { it.timestampMs <= adjustedPos + 150L }?.text)
    }

    if (fused) {
        val ink = SaltTheme.colors.text
        val line = SaltTheme.colors.highlight
        val bg = SaltTheme.colors.subBackground
        Column(modifier.fillMaxWidth().background(bg).clickable(onClick = onOpenNowPlaying)) {
            Row(Modifier.fillMaxWidth().background(androidx.compose.ui.graphics.Brush.verticalGradient(
                listOf(animatedGlowAccent.copy(alpha = .13f), Color.Transparent))).padding(start = 16.dp, end = 6.dp, top = 2.dp, bottom = 2.dp),
                verticalAlignment = Alignment.CenterVertically) {
                CoverArt(track.coverArtUrl, track.displayTitle, Modifier.size(39.dp), cornerRadius = corners.small)
                Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                    Text(track.displayTitle, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(activeMiniLyric ?: track.artist, fontSize = 12.sp, color = SaltTheme.colors.subText, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                androidx.compose.material3.IconButton(onTogglePlayPause) {
                    androidx.compose.foundation.Canvas(Modifier.size(34.dp)) {
                        val stroke = androidx.compose.ui.graphics.drawscope.Stroke(2.dp.toPx(), cap = androidx.compose.ui.graphics.StrokeCap.Round)
                        drawCircle(line.copy(alpha = .18f), style = stroke)
                        drawArc(line, -90f, progress * 360f, false, style = stroke)
                    }
                    Icon(if (playbackState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, "播放或暂停", tint = ink)
                }
                androidx.compose.material3.IconButton(openQueue) { Icon(Icons.AutoMirrored.Rounded.QueueMusic, "播放队列", tint = ink) }
            }
        }
        return
    }

    val useDarkGlowSurface = style == com.helium.musicplayer.core.model.MiniPlayerStyle.ADAPTIVE_GLOW
    val titleColor = if (useDarkGlowSurface) Color.White else SaltTheme.colors.text
    val subTextColor = if (useDarkGlowSurface) Color.White.copy(alpha = 0.76f) else SaltTheme.colors.subText
    val ringTrackColor = if (useDarkGlowSurface) Color.White.copy(alpha = 0.28f) else SaltTheme.colors.stroke
    val ringProgressColor = if (useDarkGlowSurface) Color.White else SaltTheme.colors.highlight
    val playCircleBg = if (useDarkGlowSurface) Color.White else SaltTheme.colors.highlight
    val playIconTint = if (useDarkGlowSurface) Color(0xFF141416) else SaltTheme.colors.onHighlight

    val containerBgBrush: androidx.compose.ui.graphics.Brush = when (style) {
        com.helium.musicplayer.core.model.MiniPlayerStyle.FROSTED_GLASS -> {
            val base = SaltTheme.colors.subBackground
            val tint = animatedGlowAccent
            androidx.compose.ui.graphics.Brush.verticalGradient(
                colors = if (isDark) {
                    listOf(
                        base,
                        tint.copy(alpha = 0.14f).compositeOver(base),
                        base
                    )
                } else {
                    listOf(
                        Color.White,
                        tint.copy(alpha = 0.06f).compositeOver(base)
                    )
                }
            )
        }

        com.helium.musicplayer.core.model.MiniPlayerStyle.TRANSLUCENT -> {
            val base = SaltTheme.colors.subBackground
            val alpha = if (isDark) 0.93f else 0.95f
            androidx.compose.ui.graphics.Brush.verticalGradient(
                listOf(base.copy(alpha = alpha), base.copy(alpha = alpha))
            )
        }

        com.helium.musicplayer.core.model.MiniPlayerStyle.ADAPTIVE_GLOW -> {
            val deepBase = Color(0xFF16161A)
            androidx.compose.ui.graphics.Brush.horizontalGradient(
                colors = listOf(
                    animatedGlowAccent.copy(alpha = 0.36f).compositeOver(Color(0xFF202328)),
                    deepBase.copy(alpha = 1f)
                )
            )
        }

        com.helium.musicplayer.core.model.MiniPlayerStyle.CLASSIC_SOLID -> {
            val solid = SaltTheme.colors.subBackground
            androidx.compose.ui.graphics.Brush.verticalGradient(listOf(solid, solid))
        }
    }

    val containerBorderColor = when (style) {
        com.helium.musicplayer.core.model.MiniPlayerStyle.FROSTED_GLASS -> {
            if (isDark) Color.White.copy(alpha = 0.18f) else Color.White.copy(alpha = 0.75f)
        }
        com.helium.musicplayer.core.model.MiniPlayerStyle.TRANSLUCENT -> {
            SaltTheme.colors.stroke.copy(alpha = 0.65f)
        }
        com.helium.musicplayer.core.model.MiniPlayerStyle.ADAPTIVE_GLOW -> {
            animatedGlowAccent.copy(alpha = 0.55f)
        }
        com.helium.musicplayer.core.model.MiniPlayerStyle.CLASSIC_SOLID -> {
            SaltTheme.colors.stroke
        }
    }

    val containerShadow = when (style) {
        com.helium.musicplayer.core.model.MiniPlayerStyle.CLASSIC_SOLID -> 6.dp
        com.helium.musicplayer.core.model.MiniPlayerStyle.TRANSLUCENT -> 8.dp
        com.helium.musicplayer.core.model.MiniPlayerStyle.FROSTED_GLASS -> 7.dp
        com.helium.musicplayer.core.model.MiniPlayerStyle.ADAPTIVE_GLOW -> 8.dp
    }

    LaunchedEffect(track.id) {
        dragOffsetX.snapTo(0f)
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp)
            .graphicsLayer {
                shadowElevation = containerShadow.toPx()
                this.shape = shape
                clip = true
                ambientShadowColor = if (useDarkGlowSurface) animatedGlowAccent else Color.Black
                spotShadowColor = if (useDarkGlowSurface) animatedGlowAccent else Color.Black
            }
            .clip(shape)
            .then(if (backdrop == null) Modifier.background(containerBgBrush) else Modifier)
            .border(
                width = if (style == com.helium.musicplayer.core.model.MiniPlayerStyle.FROSTED_GLASS) 0.8.dp else Dp.Hairline,
                color = containerBorderColor,
                shape = shape
            )
            .pointerInput(track.id, reducedMotion) {
                try {
                    detectVerticalDragGestures(
                        onDragStart = { verticalDragTotal = 0f },
                        onVerticalDrag = { change, delta ->
                            change.consume()
                            verticalDragTotal = (verticalDragTotal - delta).coerceAtLeast(0f)
                            onDragProgress((verticalDragTotal / openingHeight).coerceIn(0f, 1f))
                        },
                        onDragEnd = {
                            if (verticalDragTotal >= 56.dp.toPx()) {
                                haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress)
                                onOpenNowPlaying()
                            }
                            onDragProgress(0f)
                        },
                        onDragCancel = { onDragProgress(0f) }
                    )
                } finally {
                    onDragProgress(0f)
                }
            }
            .clickable(onClick = onOpenNowPlaying)
    ) {
        if (backdrop != null) {
            // The content and floating bar share a bottom edge except for the dock and bar padding.
            Box(Modifier.matchParentSize().blur(16.dp).drawBehind {
                translate((size.width - backdrop.size.width) / 2f, size.height - backdrop.size.height - 8.dp.toPx()) {
                    drawLayer(backdrop)
                }
            })
            Box(Modifier.matchParentSize().background(SaltTheme.colors.subBackground.copy(alpha = 0.81f)))
        }
        // Subtle frosted glass specular top highlight sheen
        if (style == com.helium.musicplayer.core.model.MiniPlayerStyle.FROSTED_GLASS) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        androidx.compose.ui.graphics.Brush.verticalGradient(
                            0.0f to Color.White.copy(alpha = if (isDark) 0.11f else 0.36f),
                            0.45f to Color.Transparent,
                            1.0f to Color.Black.copy(alpha = if (isDark) 0.10f else 0.03f)
                        )
                    )
            )
        }

        Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(horizontal = corners.medium)
            .height(2.dp).background(ringTrackColor)) {
            Box(Modifier.fillMaxWidth(progress).height(2.dp).background(ringProgressColor))
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Left + center area: follows finger horizontally with spring bounce & directional AnimatedContent
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(6.dp))
                    .pointerInput(track.id) {
                        val triggerPx = 85f
                        detectHorizontalDragGestures(
                            onDragStart = { thresholdHapticFired = false },
                            onHorizontalDrag = { _, delta ->
                                val next = (dragOffsetX.value + delta).coerceIn(-170f, 170f)
                                scope.launch { dragOffsetX.snapTo(next) }
                                if (!thresholdHapticFired && kotlin.math.abs(next) >= triggerPx) {
                                    thresholdHapticFired = true
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                }
                            },
                            onDragCancel = {
                                scope.launch {
                                    dragOffsetX.animateTo(
                                        0f,
                                        spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMedium)
                                    )
                                }
                            },
                            onDragEnd = {
                                val currentOffset = dragOffsetX.value
                                when {
                                    currentOffset <= -triggerPx -> {
                                        scope.launch {
                                            dragOffsetX.animateTo(-220f, tween(110))
                                            onSkipNext()
                                            dragOffsetX.snapTo(0f)
                                        }
                                    }
                                    currentOffset >= triggerPx -> {
                                        scope.launch {
                                            dragOffsetX.animateTo(220f, tween(110))
                                            onSkipPrevious()
                                            dragOffsetX.snapTo(0f)
                                        }
                                    }
                                    else -> {
                                        scope.launch {
                                            dragOffsetX.animateTo(
                                                0f,
                                                spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMedium)
                                            )
                                        }
                                    }
                                }
                            }
                        )
                    }
            ) {
                AnimatedContent(
                    targetState = track,
                    transitionSpec = {
                        val dir = if (playbackState.lastSkipDirection >= 0) 1 else -1
                        (slideInHorizontally(tween(220)) { width -> dir * (width / 3) } + fadeIn(tween(180)))
                            .togetherWith(
                                slideOutHorizontally(tween(180)) { width -> -dir * (width / 3) } + fadeOut(tween(140))
                            )
                    },
                    label = "miniPlayerTrackSlide"
                ) { displayTrack ->
                    val dragAlpha = (1f - (kotlin.math.abs(dragOffsetX.value) / 260f)).coerceIn(0.45f, 1f)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .graphicsLayer {
                                translationX = dragOffsetX.value
                                alpha = dragAlpha
                            },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CoverArt(
                            url = displayTrack.coverArtUrl,
                            cacheKey = displayTrack.coverArtKey?.let { "cover:${displayTrack.sourceId}:$it" },
                            contentDescription = displayTrack.title,
                            cornerRadius = corners.small,
                            modifier = Modifier.size(44.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = displayTrack.displayTitle,
                                color = titleColor,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            val fallbackSub = listOf(displayTrack.artist, displayTrack.album).filter { it.isNotBlank() }.joinToString(" · ")
                            val subtitleText = if (displayTrack.id == track.id && !activeMiniLyric.isNullOrBlank()) {
                                activeMiniLyric
                            } else {
                                fallbackSub
                            }
                            val isShowingLyricLine = displayTrack.id == track.id && !activeMiniLyric.isNullOrBlank()
                            AnimatedContent(
                                targetState = subtitleText,
                                transitionSpec = {
                                    if (reducedMotion) {
                                        fadeIn(tween(100)) togetherWith fadeOut(tween(80))
                                    } else {
                                        (androidx.compose.animation.slideInVertically(tween(180)) { it / 2 } + fadeIn(tween(160)))
                                            .togetherWith(
                                                androidx.compose.animation.slideOutVertically(tween(150)) { -it / 2 } + fadeOut(tween(120))
                                            )
                                    }
                                },
                                label = "miniBarSubtitle"
                            ) { lineText ->
                                Text(
                                    text = lineText,
                                    color = if (isShowingLyricLine) {
                                        if (useDarkGlowSurface) Color.White.copy(alpha = 0.90f)
                                        else SaltTheme.colors.highlight
                                    } else {
                                        subTextColor
                                    },
                                    style = SaltTheme.textStyles.sub,
                                    fontWeight = if (isShowingLyricLine) FontWeight.Medium else FontWeight.Normal,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            // Circular progress ring wrapping play/pause button with spring press & icon morph
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .let { base ->
                        with(com.helium.musicplayer.ui.theme.MotionTokens) {
                            base
                        }
                    }
                    .clickable {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onTogglePlayPause()
                    },
                contentAlignment = Alignment.Center
            ) {
                androidx.compose.foundation.Canvas(modifier = Modifier.fillMaxSize()) {
                    val strokePx = 2.5.dp.toPx()
                    drawArc(
                        color = ringTrackColor,
                        startAngle = 0f,
                        sweepAngle = 360f,
                        useCenter = false,
                        style = androidx.compose.ui.graphics.drawscope.Stroke(width = strokePx)
                    )
                    drawArc(
                        color = ringProgressColor,
                        startAngle = -90f,
                        sweepAngle = progress * 360f,
                        useCenter = false,
                        style = androidx.compose.ui.graphics.drawscope.Stroke(
                            width = strokePx,
                            cap = androidx.compose.ui.graphics.StrokeCap.Round
                        )
                    )
                }
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(playCircleBg),
                    contentAlignment = Alignment.Center
                ) {
                    if (playbackState.isBuffering) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = playIconTint
                        )
                    } else {
                        AnimatedContent(
                            targetState = playbackState.isPlaying,
                            transitionSpec = {
                                (androidx.compose.animation.scaleIn(
                                    animationSpec = com.helium.musicplayer.ui.theme.MotionTokens.tactileSpring(),
                                    initialScale = 0.65f
                                ) + fadeIn(tween(110))) togetherWith
                                    (androidx.compose.animation.scaleOut(
                                        animationSpec = tween(90),
                                        targetScale = 0.65f
                                    ) + fadeOut(tween(90)))
                            },
                            label = "miniPlayPauseMorph"
                        ) { playing ->
                            Icon(
                                imageVector = if (playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = if (playing) "暂停" else "播放",
                                tint = playIconTint,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }

            IconButton(
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    scope.launch {
                        heartScale.snapTo(1f)
                        heartScale.animateTo(1.25f, tween(90))
                        heartScale.animateTo(1f, spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessMedium))
                    }
                    onToggleStar(track)
                },
                modifier = Modifier.size(38.dp)
            ) {
                Icon(
                    imageVector = if (track.isStarred) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                    contentDescription = if (track.isStarred) "取消收藏" else "收藏",
                    tint = if (track.isStarred) {
                        Color(0xFFE53935)
                    } else if (useDarkGlowSurface) {
                        Color.White.copy(alpha = 0.85f)
                    } else {
                        SaltTheme.colors.text.copy(alpha = 0.8f)
                    },
                    modifier = Modifier
                        .size(21.dp)
                        .graphicsLayer {
                            scaleX = heartScale.value
                            scaleY = heartScale.value
                        }
                )
            }
        }
    }
}

@Composable
fun AlphabetIndexBar(
    letters: List<Char>,
    onSelectLetter: (Char) -> Unit,
    modifier: Modifier = Modifier
) {
    if (letters.isEmpty()) return
    var active by remember(letters) { mutableStateOf<Char?>(null) }
    val select by androidx.compose.runtime.rememberUpdatedState(onSelectLetter)
    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically) {
        active?.let { ch ->
            Box(Modifier.size(48.dp).clip(CircleShape).background(SaltTheme.colors.highlight),
                contentAlignment = Alignment.Center) {
                Text(ch.toString(), fontSize = 24.sp, color = SaltTheme.colors.onHighlight)
            }
        }
        Column(
            modifier = Modifier
                .width(32.dp)
                .height((letters.size * 19).dp)
                .clip(RoundedCornerShape(12.dp))
                .background(SaltTheme.colors.subBackground.copy(alpha = 0.92f))
                .pointerInput(letters) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        fun update(y: Float) {
                            val ch = letters[alphabetIndex(y, size.height, letters.size)]
                            if (active != ch) {
                                active = ch
                                select(ch)
                            }
                        }
                        down.consume()
                        try {
                            update(down.position.y)
                            while (true) {
                                val change = awaitPointerEvent().changes.firstOrNull { it.id == down.id } ?: break
                                change.consume()
                                if (!change.pressed) break
                                update(change.position.y)
                            }
                        } finally {
                            active = null
                        }
                    }
                }
        ) {
            letters.forEach { ch ->
                Box(Modifier.fillMaxWidth().weight(1f).semantics { onClick { select(ch); true } },
                    contentAlignment = Alignment.Center) {
                    Text(ch.toString(), color = SaltTheme.colors.highlight, fontSize = 10.sp,
                        lineHeight = 10.sp, fontWeight = if (ch == active) FontWeight.Bold else FontWeight.Medium)
                }
            }
        }
    }
}

internal fun alphabetIndex(y: Float, height: Int, count: Int): Int =
    (y * count / height.coerceAtLeast(1)).toInt().coerceIn(0, count - 1)

@Composable
fun AudioSpecsDialog(
    track: Track,
    activeReplayGainDb: Float?,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SaltTheme.colors.subBackground,
        title = { Text("音频规格详情", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                SpecLine("曲目", track.title)
                SpecLine("歌手", track.artist)
                SpecLine("专辑", track.album)
                SpecLine("来源", "${track.sourceName} (${track.sourceType.displayLabel})")
                SpecLine("格式", track.suffix?.uppercase() ?: "未知")
                SpecLine("码率", track.bitRateKbps?.let { "$it kbps" } ?: "未知")
                track.sampleRateHz?.let { SpecLine("采样率", "${it / 1000.0} kHz") }
                track.bitDepth?.let { SpecLine("位深", "$it bit") }
                SpecLine("时长", formatDuration(track.durationMs))
                SpecLine(
                    "播放方式",
                    when {
                        track.sourceType == SourceType.LOCAL -> "本地文件"
                        track.isDownloadedOffline -> "离线已下载副本"
                        else -> "流媒体（支持自动边听边缓存）"
                    }
                )
                activeReplayGainDb?.let {
                    SpecLine("ReplayGain", "%+.2f dB".format(it))
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("关闭", color = SaltTheme.colors.highlight)
            }
        }
    )
}

@Composable
private fun SpecLine(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, color = SaltTheme.colors.subText, style = SaltTheme.textStyles.sub)
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = value,
            color = SaltTheme.colors.text,
            style = SaltTheme.textStyles.sub,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun FilterPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val corners = com.helium.musicplayer.ui.theme.LocalHeliumCorners.current
    val isDark = SaltTheme.configs.isDarkTheme
    val bg = if (selected) {
        SaltTheme.colors.highlight.copy(alpha = if (isDark) 0.18f else 0.14f)
    } else {
        SaltTheme.colors.subBackground
    }
    val fg = if (selected) SaltTheme.colors.highlight else SaltTheme.colors.text.copy(alpha = 0.88f)
    val borderColor = if (selected) {
        SaltTheme.colors.highlight.copy(alpha = if (isDark) 0.62f else 0.52f)
    } else {
        SaltTheme.colors.stroke
    }
    val shape = corners.pillShape
    Box(
        modifier = modifier
            .clip(shape)
            .background(bg)
            .border(
                width = if (selected) 1.dp else Dp.Hairline,
                color = borderColor,
                shape = shape
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 7.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = fg,
            style = SaltTheme.textStyles.sub,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            maxLines = 1
        )
    }
}

fun formatDuration(durationMs: Long): String {
    val totalSeconds = (durationMs / 1000L).coerceAtLeast(0L)
    val hours = totalSeconds / 3600L
    val minutes = (totalSeconds % 3600L) / 60L
    val seconds = totalSeconds % 60L
    return if (hours > 0L) {
        "%d:%02d:%02d".format(hours, minutes, seconds)
    } else {
        "%02d:%02d".format(minutes, seconds)
    }
}

fun formatFileSize(bytes: Long): String {
    return when {
        bytes >= 1024L * 1024L * 1024L -> "%.2f GB".format(bytes / (1024.0 * 1024.0 * 1024.0))
        bytes >= 1024L * 1024L -> "%.1f MB".format(bytes / (1024.0 * 1024.0))
        bytes >= 1024L -> "%.1f KB".format(bytes / 1024.0)
        else -> "$bytes B"
    }
}

enum class UnifiedStateKind {
    EMPTY,
    ERROR,
    OFFLINE
}

@Composable
fun TrackListSkeleton(
    count: Int = 8,
    modifier: Modifier = Modifier
) {
    val reducedMotion = com.helium.musicplayer.ui.theme.rememberReducedMotionEnabled()
    val alpha = if (reducedMotion) {
        0.14f
    } else {
        val transition = androidx.compose.animation.core.rememberInfiniteTransition(label = "skeletonPulse")
        transition.animateFloat(
            initialValue = 0.08f,
            targetValue = 0.20f,
            animationSpec = androidx.compose.animation.core.infiniteRepeatable(
                animation = tween(durationMillis = 850),
                repeatMode = androidx.compose.animation.core.RepeatMode.Reverse
            ),
            label = "skeletonAlpha"
        ).value
    }
    val boneColor = SaltTheme.colors.subText.copy(alpha = alpha)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        repeat(count) { idx ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(boneColor)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(if (idx % 2 == 0) 0.68f else 0.54f)
                            .height(14.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(boneColor)
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(if (idx % 3 == 0) 0.44f else 0.36f)
                            .height(11.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(boneColor)
                    )
                }
            }
        }
    }
}

@Composable
fun UnifiedStateView(
    kind: UnifiedStateKind,
    title: String,
    subtitle: String? = null,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val icon = when (kind) {
        UnifiedStateKind.EMPTY -> Icons.Rounded.MusicNote
        UnifiedStateKind.ERROR -> Icons.Rounded.Cloud
        UnifiedStateKind.OFFLINE -> Icons.Rounded.OfflinePin
    }
    val iconTint = when (kind) {
        UnifiedStateKind.EMPTY -> SaltTheme.colors.subText
        UnifiedStateKind.ERROR -> Color(0xFFE53935)
        UnifiedStateKind.OFFLINE -> SaltTheme.colors.highlight
    }
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 28.dp, vertical = 36.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .size(54.dp)
                .clip(CircleShape)
                .background(iconTint.copy(alpha = 0.12f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(26.dp)
            )
        }
        Text(
            text = title,
            fontSize = 15.sp,
            fontWeight = FontWeight.SemiBold,
            color = SaltTheme.colors.text
        )
        if (!subtitle.isNullOrBlank()) {
            Text(
                text = subtitle,
                style = SaltTheme.textStyles.sub,
                color = SaltTheme.colors.subText,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )
        }
        if (!actionLabel.isNullOrBlank() && onAction != null) {
            Spacer(modifier = Modifier.height(4.dp))
            Button(
                onClick = onAction,
                text = actionLabel,
                type = if (kind == UnifiedStateKind.ERROR) ButtonType.Highlight else ButtonType.Sub
            )
        }
    }
}

fun buildHighlightedAnnotatedString(
    text: String,
    query: String,
    highlightColor: Color
): androidx.compose.ui.text.AnnotatedString {
    val q = query.trim()
    if (q.isEmpty()) return androidx.compose.ui.text.AnnotatedString(text)
    val startIdx = text.indexOf(q, ignoreCase = true)
    if (startIdx < 0) return androidx.compose.ui.text.AnnotatedString(text)
    return androidx.compose.ui.text.buildAnnotatedString {
        append(text.substring(0, startIdx))
        pushStyle(
            androidx.compose.ui.text.SpanStyle(
                color = highlightColor,
                fontWeight = FontWeight.Bold
            )
        )
        append(text.substring(startIdx, startIdx + q.length))
        pop()
        append(text.substring(startIdx + q.length))
    }
}

const val MIN_PULL_REFRESH_DISPLAY_MS = 800L

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun HeliumPullToRefreshBox(
    isRefreshing: Boolean,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier,
    minDisplayMs: Long = MIN_PULL_REFRESH_DISPLAY_MS,
    content: @Composable androidx.compose.foundation.layout.BoxScope.() -> Unit
) {
    var holdRefreshing by remember { mutableStateOf(false) }
    var triggerCount by remember { mutableStateOf(0) }

    LaunchedEffect(triggerCount) {
        if (triggerCount > 0) {
            kotlinx.coroutines.delay(minDisplayMs)
            holdRefreshing = false
        }
    }

    androidx.compose.material3.pulltorefresh.PullToRefreshBox(
        isRefreshing = isRefreshing || holdRefreshing,
        onRefresh = {
            holdRefreshing = true
            triggerCount++
            onRefresh()
        },
        modifier = modifier,
        content = content
    )
}
