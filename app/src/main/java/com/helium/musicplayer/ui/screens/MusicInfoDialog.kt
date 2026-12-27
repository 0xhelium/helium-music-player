package com.helium.musicplayer.ui.screens

import android.content.Context
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.graphics.drawable.toBitmap
import coil.imageLoader
import coil.request.ImageRequest
import coil.request.SuccessResult
import com.helium.musicplayer.core.model.Album
import com.helium.musicplayer.ui.components.CoverArt
import com.helium.musicplayer.ui.theme.LocalHeliumCorners
import java.io.File
import kotlinx.coroutines.*

internal class AlbumArtwork(context: Context) {
    private val prefs = context.getSharedPreferences("album_artwork", 0)
    private val overrides = mutableStateMapOf<String, String>().apply {
        prefs.all.forEach { (key, value) -> if (value is String) put(key, value) }
    }
    private val Album.key get() = "$sourceId:$id"
    operator fun get(album: Album) = overrides[album.key]
    operator fun set(album: Album, url: String?) {
        prefs.edit().putString(album.key, url).apply()
        if (url == null) overrides.remove(album.key) else overrides[album.key] = url
    }
}

internal val LocalAlbumArtwork = compositionLocalOf<AlbumArtwork?> { null }

@Composable
internal fun Album.displayCover() = LocalAlbumArtwork.current?.get(this) ?: coverArtUrl

@Composable
internal fun PhoneImageButton(onSelected: (String) -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var busy by remember { mutableStateOf(false) }
    val launcher = rememberLauncherForActivityResult(PickVisualMedia()) { uri ->
        if (uri != null) scope.launch {
            busy = true
            try {
                onSelected(importImage(context, uri))
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                android.widget.Toast.makeText(context, "无法读取图片，请换一张试试", android.widget.Toast.LENGTH_SHORT).show()
            } finally {
                busy = false
            }
        }
    }
    TextButton({ launcher.launch(PickVisualMediaRequest(PickVisualMedia.ImageOnly)) },
        enabled = !busy, modifier = Modifier.fillMaxWidth()) {
        Text(if (busy) "正在保存…" else "从手机选择图片", color = com.moriafly.salt.ui.SaltTheme.colors.highlight)
    }
}

private suspend fun importImage(context: Context, uri: Uri): String = withContext(Dispatchers.IO) {
    val request = ImageRequest.Builder(context).data(uri).size(1600, 1600).allowHardware(false).build()
    val bitmap = (context.imageLoader.execute(request) as SuccessResult).drawable.toBitmap()
    val dir = File(context.filesDir, "custom_artwork").apply { mkdirs() }
    val temp = File.createTempFile("art", ".tmp", dir)
    try {
        val digest = java.security.MessageDigest.getInstance("SHA-256")
        java.security.DigestOutputStream(temp.outputStream(), digest).use {
            check(bitmap.compress(android.graphics.Bitmap.CompressFormat.JPEG, 94, it))
        }
        val target = File(dir, digest.digest().joinToString("") { "%02x".format(it) } + ".jpg")
        check(target.exists() || temp.renameTo(target))
        Uri.fromFile(target).toString()
    } finally {
        temp.delete()
    }
}

@Composable
internal fun MusicInfoDialog(
    title: String, image: String?, artist: Boolean, subtitle: String,
    onClose: () -> Unit, onChange: () -> Unit,
    content: @Composable ColumnScope.() -> Unit
) {
    var enlarged by remember { mutableStateOf(false) }
    val close = { if (enlarged) enlarged = false else onClose() }
    Dialog(close, properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        Box(Modifier.fillMaxSize().background(Color(0xff15181d))) {
            if (image != null) CoverArt(image, null, Modifier.fillMaxSize().blur(46.dp), cornerRadius = 0.dp)
            Box(Modifier.matchParentSize().background(Brush.verticalGradient(
                listOf(Color.Black.copy(alpha = .57f), Color(0xe6111317)))))
            CompositionLocalProvider(LocalContentColor provides Color.White) {
                Column(Modifier.fillMaxSize().safeDrawingPadding(), horizontalAlignment = Alignment.CenterHorizontally) {
                    Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp), horizontalArrangement = Arrangement.End) {
                        TextButton(onChange) { Text(if (artist) "更换写真" else "更换封面", color = Color.White) }
                    }
                    Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState())
                        .padding(horizontal = 26.dp, vertical = 16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        CoverArt(image, title, Modifier.widthIn(max = 320.dp).fillMaxWidth(if (artist) .48f else .72f)
                            .aspectRatio(1f).clip(if (artist) CircleShape else LocalHeliumCorners.current.cardShape)
                            .clickable(enabled = image != null) { enlarged = true }, cornerRadius = 0.dp)
                        Text(title, fontSize = 24.sp, lineHeight = 31.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                        Text(subtitle, fontSize = 14.sp, color = Color.White.copy(alpha = .74f), textAlign = TextAlign.Center)
                        content()
                    }
                    IconButton(close, Modifier.size(64.dp)) { Icon(Icons.Rounded.Close, "关闭资料", Modifier.size(32.dp)) }
                }
                if (enlarged) Box(Modifier.fillMaxSize().background(Color.Black).clickable(onClick = close)) {
                    CoverArt(image, title, Modifier.fillMaxSize(), cornerRadius = 0.dp, scale = ContentScale.Fit)
                }
            }
        }
    }
}

@Composable
internal fun AlbumInfoDialog(
    album: Album, count: Int, offline: Boolean, enabled: Boolean,
    load: suspend (Album, Boolean) -> com.helium.musicplayer.data.metadata.AlbumInfo?,
    onClose: () -> Unit, onChange: () -> Unit
) {
    var refresh by remember(album) { mutableIntStateOf(0) }
    var loading by remember(album) { mutableStateOf(true) }
    var info by remember(album) { mutableStateOf<com.helium.musicplayer.data.metadata.AlbumInfo?>(null) }
    LaunchedEffect(album, refresh, offline, enabled) {
        loading = true
        try {
            info = load(album, refresh > 0)
        } finally {
            loading = false
        }
    }
    MusicInfoDialog(album.title, album.coverArtUrl, false, "${album.artist}  ·  $count 首", onClose, onChange) {
        val data = info
        val date = data?.date?.takeIf(String::isNotBlank) ?: album.year?.takeIf { it > 0 }?.toString()
        listOf("发行日期" to date, "唱片公司" to data?.label, "专辑类型" to data?.type,
            "音乐来源" to album.sourceName).forEach { (label, value) ->
            if (!value.isNullOrBlank()) Row(Modifier.fillMaxWidth()) {
                Text(label, Modifier.width(90.dp), color = Color.White.copy(alpha = .68f))
                Text(value, Modifier.weight(1f))
            }
        }
        if (!data?.description.isNullOrBlank()) Text(data.description, fontSize = 16.sp, lineHeight = 27.sp,
            color = Color.White.copy(alpha = .85f))
        val links = buildList {
            if (!data?.releaseId.isNullOrBlank()) add("MusicBrainz" to "https://musicbrainz.org/release/${Uri.encode(data.releaseId)}")
            if (!data?.wikiTitle.isNullOrBlank()) add("维基百科 · CC BY-SA" to "https://zh.wikipedia.org/wiki/${Uri.encode(data.wikiTitle)}")
        }
        val handler = androidx.compose.ui.platform.LocalUriHandler.current
        if (links.isNotEmpty()) Row {
            links.forEach { (label, url) ->
                TextButton({ runCatching { handler.openUri(url) } }, enabled = !offline) {
                    Text(label, color = Color.White.copy(alpha = .7f), fontSize = 12.sp)
                }
            }
        }
        val status = when {
            loading -> "正在查询专辑资料…"
            data != null -> null
            offline -> "离线模式下仅显示曲库资料"
            !enabled -> "未开启专辑资料来源"
            else -> "暂未匹配到更多资料"
        }
        if (status != null) Text(status, fontSize = 14.sp, color = Color.White.copy(alpha = .7f))
        if (!offline && enabled && !loading) TextButton({ refresh++ }) {
            Text("重新匹配资料", color = Color.White)
        }
    }
}
