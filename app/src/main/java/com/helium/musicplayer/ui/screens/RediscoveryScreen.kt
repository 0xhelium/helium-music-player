package com.helium.musicplayer.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.helium.musicplayer.core.model.Track
import com.helium.musicplayer.data.SmartRediscoveryBuckets
import com.helium.musicplayer.ui.components.TrackRow
import com.moriafly.salt.ui.SaltTheme
import com.moriafly.salt.ui.Text

enum class Rediscovery(
    val key: String, val title: String, val description: String,
    val icon: ImageVector, val tint: Color,
    val tracks: (SmartRediscoveryBuckets) -> List<Track>
) {
    NEW("unheard", "没听过的新歌", "近 30 天入库、一次没放", Icons.Rounded.NewReleases,
        Color(0xFF4A6B5D), SmartRediscoveryBuckets::unheardNew),
    FAVORITES("forgotten", "冷落的收藏", "收藏了、60 天没放", Icons.Rounded.HeartBroken,
        Color(0xFFB54E5A), SmartRediscoveryBuckets::forgottenFavorites),
    OLD("oldies", "久违的老歌", "放过至少 5 次、60 天没放", Icons.Rounded.History,
        Color(0xFFAA8120), SmartRediscoveryBuckets::nostalgicOldies),
    FREQUENT("frequent", "常听但没收藏", "累计至少 5 次，近期听过", Icons.Rounded.Favorite,
        Color(0xFF896254), SmartRediscoveryBuckets::frequentUnstarred),
    MISSED("missed", "专辑遗珠", "听过这张专辑，还有几首没放过", Icons.Rounded.Album,
        Color(0xFF566FA7), SmartRediscoveryBuckets::missedAlbums)
}

@Composable
fun RediscoveryScreen(
    bucket: Rediscovery, tracks: List<Track>, currentId: String?, playing: Boolean,
    onBack: () -> Unit, onSave: () -> Unit, onPlay: (List<Track>, Int) -> Unit,
    onStar: (Track) -> Unit, onNext: (Track) -> Unit, onQueue: (Track) -> Unit, onPlaylist: (Track) -> Unit
) {
    Column(Modifier.fillMaxSize().background(SaltTheme.colors.background)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, "返回首页", tint = SaltTheme.colors.text) }
            Text(bucket.title, fontWeight = FontWeight.Bold, fontSize = 19.sp, modifier = Modifier.weight(1f))
            Text("${tracks.size} 首", modifier = Modifier.padding(end = 16.dp), color = SaltTheme.colors.subText)
        }
        if (tracks.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("暂时没有符合条件的歌曲", color = SaltTheme.colors.subText)
            }
        } else {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                TextButton({ onPlay(tracks, 0) }) { Text("全部播放", color = SaltTheme.colors.highlight) }
                TextButton({ onPlay(tracks.shuffled(), 0) }) { Text("随机连播", color = SaltTheme.colors.highlight) }
                TextButton(onSave) { Text("存为歌单", color = SaltTheme.colors.highlight) }
            }
            LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(bottom = com.helium.musicplayer.ui.LocalPlayerInset.current)) {
                itemsIndexed(tracks, key = { _, song -> song.id }) { index, song ->
                    TrackRow(
                        track = song, isCurrent = currentId == song.id, isPlaying = playing,
                        onClick = { onPlay(tracks, index) }, onToggleStar = { onStar(song) },
                        onPlayNext = { onNext(song) }, onAddToQueue = { onQueue(song) },
                        onAddToPlaylist = { onPlaylist(song) }
                    )
                }
            }
        }
    }
}
