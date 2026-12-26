package com.helium.musicplayer.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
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
    tracks: List<com.helium.musicplayer.core.model.Track>,
) {
    val tiles = buildList {
        fun mix(kind: MixKind, icon: ImageVector, color: Color) {
            add(MixTile(kind.title, icon, color, kind == active) { onMix(kind) })
        }
        mix(MixKind.FREQUENT_HITS, Icons.Rounded.LocalFireDepartment, Color(0xFFB47023))
        mix(MixKind.FAVORITE_MIX, Icons.Rounded.Favorite, Color(0xFFB82B54))
        mix(MixKind.RECENT_MIX, Icons.Rounded.History, Color(0xFF327A61))
        mix(MixKind.RANDOM_ROAM, Icons.Rounded.Shuffle, Color(0xFF536FAD))
    }
    val artwork = androidx.compose.runtime.remember(tracks) {
        val covers = tracks.filter { !it.coverArtUrl.isNullOrBlank() }.distinctBy { it.coverArtKey ?: it.coverArtUrl }
        val options = listOf(covers.sortedByDescending { it.playCount }, covers.sortedByDescending { it.isStarred },
            covers.sortedByDescending { it.lastPlayedMs }, covers.shuffled(kotlin.random.Random(System.currentTimeMillis()/86400000)))
        val used = mutableSetOf<String?>()
        options.map { list -> list.firstOrNull { used.add(it.coverArtUrl) } ?: list.firstOrNull() }
    }
    val shape = LocalHeliumCorners.current.cardShape
    Box(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
        val columns = 2
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            tiles.chunked(columns).forEach { group ->
                Row(Modifier.fillMaxWidth().height(IntrinsicSize.Max), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    group.forEach { tile ->
                        val selected = tile.selected
                        val idx = tiles.indexOf(tile)
                        val song = artwork.getOrNull(idx)
                        Box(Modifier.weight(1f).height(124.dp).clip(shape).background(tile.tint)
                            .bouncyClickable(onClick = tile.onClick)) {
                            if (song != null) com.helium.musicplayer.ui.components.CoverArt(song.coverArtUrl, tile.title,
                                Modifier.matchParentSize(), cornerRadius = 0.dp)
                            Box(Modifier.matchParentSize().background(androidx.compose.ui.graphics.Brush.verticalGradient(
                                listOf(Color.Black.copy(alpha = .65f), tile.tint.copy(alpha = .32f), Color.Black.copy(alpha = .78f)))))
                            Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(tile.icon, null, tint = Color.White, modifier = Modifier.size(18.dp))
                                Text(tile.title, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                            }
                            Row(Modifier.align(Alignment.BottomStart).padding(12.dp),verticalAlignment = Alignment.CenterVertically) {
                                Text(listOf("熟悉的旋律","收藏的好歌","最近在听","随心发现")[idx], modifier = Modifier.weight(1f),
                                    color = Color.White, fontSize = 12.sp, maxLines = 1)
                                if (selected) AnimatedPlayingIndicator(playing, Color.White, Modifier.size(16.dp))
                                else Text("▶", color = Color.White)
                            }
                        }
                    }
                }
            }
        }
    }
}
