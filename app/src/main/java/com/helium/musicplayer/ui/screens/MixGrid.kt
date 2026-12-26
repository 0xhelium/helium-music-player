package com.helium.musicplayer.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.helium.musicplayer.data.MixKind
import com.helium.musicplayer.ui.components.AnimatedPlayingIndicator
import com.helium.musicplayer.ui.theme.LocalHeliumCorners
import com.helium.musicplayer.ui.theme.bouncyClickable
import com.moriafly.salt.ui.SaltTheme
import com.moriafly.salt.ui.Text

private data class MixTile(
    val title: String,
    val icon: ImageVector,
    val tint: Color,
    val selected: Boolean = false,
    val onClick: () -> Unit
)

@Composable
internal fun MixGrid(
    active: MixKind?,
    playing: Boolean,
    onMix: (MixKind) -> Unit,
    onAi: (() -> Unit)? = null,
    onTools: (() -> Unit)? = null
) {
    val tiles = buildList {
        fun mix(kind: MixKind, icon: ImageVector, color: Color) {
            add(MixTile(kind.title, icon, color, kind == active) { onMix(kind) })
        }
        if (onAi != null) add(MixTile("AI 歌单", Icons.Rounded.AutoAwesome, Color(0xFF7858AF), onClick = onAi))
        mix(MixKind.FREQUENT_HITS, Icons.Rounded.LocalFireDepartment, Color(0xFFB47023))
        mix(MixKind.FAVORITE_MIX, Icons.Rounded.Favorite, Color(0xFFB82B54))
        mix(MixKind.RECENT_MIX, Icons.Rounded.History, Color(0xFF327A61))
        mix(MixKind.RANDOM_ROAM, Icons.Rounded.Shuffle, Color(0xFF536FAD))
        if (onTools != null) add(MixTile("智能歌单与备份", Icons.Rounded.LibraryMusic, SaltTheme.colors.highlight, onClick = onTools))
    }
    val shape = LocalHeliumCorners.current.cardShape
    BoxWithConstraints(Modifier.fillMaxWidth().padding(horizontal = 14.dp)) {
        val columns = if (tiles.size == 4) 2 else if (maxWidth >= (tiles.size * 112).dp) tiles.size else 3
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            tiles.chunked(columns).forEach { group ->
                Row(Modifier.fillMaxWidth().height(IntrinsicSize.Max), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    group.forEach { tile ->
                        val selected = tile.selected
                        if (onAi == null) {
                            Row(Modifier.weight(1f).fillMaxHeight().clip(shape)
                                .background(SaltTheme.colors.subBackground)
                                .background(tile.tint.copy(alpha = if (selected) 0.16f else 0.08f))
                                .bouncyClickable(onClick = tile.onClick)
                                .padding(horizontal = 12.dp, vertical = 15.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(tile.icon, null, tint = if (SaltTheme.configs.isDarkTheme)
                                    androidx.compose.ui.graphics.lerp(tile.tint, Color.White, 0.38f) else tile.tint,
                                    modifier = Modifier.size(22.dp))
                                Text(tile.title, modifier = Modifier.weight(1f), fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold)
                                if (selected) AnimatedPlayingIndicator(playing, SaltTheme.colors.highlight, Modifier.size(15.dp))
                            }
                        } else Column(
                            Modifier.weight(1f).fillMaxHeight().clip(shape)
                                .background(if (selected) SaltTheme.colors.highlight.copy(alpha = 0.12f) else SaltTheme.colors.subBackground)
                                .border(1.dp, if (selected) SaltTheme.colors.highlight else SaltTheme.colors.stroke, shape)
                                .bouncyClickable(onClick = tile.onClick)
                                .padding(horizontal = 8.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween) {
                                Box(Modifier.size(28.dp).clip(CircleShape).background(tile.tint.copy(alpha = 0.15f)),
                                    contentAlignment = Alignment.Center) {
                                    Icon(tile.icon, null, tint = tile.tint, modifier = Modifier.size(17.dp))
                                }
                                if (selected) AnimatedPlayingIndicator(isPlaying = playing,
                                    tint = SaltTheme.colors.highlight, modifier = Modifier.size(16.dp))
                            }
                            Text(tile.title, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }
    }
}
