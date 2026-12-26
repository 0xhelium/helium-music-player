package com.helium.musicplayer.ui.screens

import androidx.compose.animation.*
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.helium.musicplayer.core.model.PlaybackUiState
import com.helium.musicplayer.ui.components.AnimatedPlayingIndicator
import com.helium.musicplayer.ui.components.CoverArt
import com.helium.musicplayer.ui.components.formatDuration
import com.helium.musicplayer.ui.theme.LocalHeliumCorners
import com.helium.musicplayer.ui.theme.rememberReducedMotionEnabled
import com.moriafly.salt.ui.SaltTheme
import com.moriafly.salt.ui.Text

@Composable
internal fun HomePlayerCard(
    state: PlaybackUiState, accent: Color, open: () -> Unit, favorite: () -> Unit,
    previous: () -> Unit, toggle: () -> Unit, next: () -> Unit, queue: () -> Unit
) {
    val track = state.currentTrack ?: return
    val corners = LocalHeliumCorners.current
    val colors = SaltTheme.colors
    val reduced = rememberReducedMotionEnabled()
    val tint by animateColorAsState(accent, tween(if (reduced) 0 else 460), label = "homeTint")
    val duration = state.durationMs.takeIf { it > 0 } ?: track.durationMs
    val fraction = (state.positionMs.toFloat() / duration.coerceAtLeast(1)).coerceIn(0f, 1f)
    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp)
        .clip(androidx.compose.foundation.shape.RoundedCornerShape(corners.large))
        .background(Brush.linearGradient(listOf(
            tint.copy(alpha = 0.29f).compositeOver(colors.subBackground),
            tint.copy(alpha = 0.06f).compositeOver(colors.subBackground)
        ))).padding(horizontal = 16.dp, vertical = 12.dp)) {
        Row(Modifier.fillMaxWidth().clickable(onClick = open), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            AnimatedContent(track, transitionSpec = {
                if (reduced) EnterTransition.None togetherWith ExitTransition.None
                else (fadeIn(tween(300)) + scaleIn(initialScale = 0.94f)) togetherWith fadeOut(tween(150))
            }, contentKey = { it.id to it.coverArtKey }, label = "homeCover") { song ->
                CoverArt(url = song.coverArtUrl, cacheKey = song.coverArtKey?.let { "cover:${song.sourceId}:$it" },
                    contentDescription = song.displayTitle, cornerRadius = corners.medium,
                    modifier = Modifier.size(84.dp).shadow(4.dp, corners.cardShape))
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (state.isPlaying) AnimatedPlayingIndicator(!reduced, colors.text, Modifier.size(16.dp).padding(end = 3.dp))
                    Text(if (state.isPlaying) "正在播放" else "继续聆听", fontSize = 12.sp, color = colors.text)
                }
                Text(track.displayTitle, fontSize = 21.sp, fontWeight = FontWeight.Bold,
                    modifier = if (reduced) Modifier else Modifier.basicMarquee(), maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(listOf(track.artist, track.album).filter { it.isNotBlank() }.joinToString(" · "),
                    fontSize = 13.sp, color = colors.text.copy(alpha = 0.76f), maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        Row(Modifier.fillMaxWidth().padding(vertical = 5.dp), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(formatDuration(state.positionMs), fontSize = 11.sp)
            Box(Modifier.weight(1f).height(3.dp).clip(corners.smallShape).background(colors.text.copy(alpha = 0.14f))) {
                Box(Modifier.fillMaxWidth(fraction).fillMaxHeight().background(colors.highlight))
            }
            Text(if (duration > 0) formatDuration(duration) else "--:--", fontSize = 11.sp)
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            IconButton(favorite) {
                Icon(if (track.isStarred) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                    if (track.isStarred) "取消收藏" else "收藏", tint = if (track.isStarred) colors.highlight else colors.text)
            }
            IconButton(previous) { Icon(Icons.Rounded.SkipPrevious, "上一首", tint = colors.text) }
            IconButton(toggle, Modifier.background(colors.highlight, CircleShape)) {
                Icon(if (state.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    if (state.isPlaying) "暂停" else "播放", tint = colors.onHighlight, modifier = Modifier.size(30.dp))
            }
            IconButton(next) { Icon(Icons.Rounded.SkipNext, "下一首", tint = colors.text) }
            IconButton(queue) { Icon(Icons.AutoMirrored.Rounded.QueueMusic, "播放队列", tint = colors.text) }
        }
    }
}
