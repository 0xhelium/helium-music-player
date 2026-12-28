package com.helium.musicplayer.ui.components

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.drawable.BitmapDrawable
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckBox
import androidx.compose.material.icons.rounded.CheckBoxOutlineBlank
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import coil.imageLoader
import coil.request.ImageRequest
import coil.request.SuccessResult
import com.helium.musicplayer.core.model.LyricLine
import com.helium.musicplayer.core.model.Track
import com.moriafly.salt.ui.SaltTheme
import com.moriafly.salt.ui.Text
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.time.LocalDate
import java.time.format.DateTimeFormatter

enum class LyricPosterStyle(val key: String, val label: String) {
    CLASSIC_LYRIC("classic", "经典歌词"),
    ALBUM_COVER("cover", "专辑封面");

    companion object {
        fun fromKey(key: String?): LyricPosterStyle =
            entries.firstOrNull { it.key == key } ?: CLASSIC_LYRIC
    }
}

private data class PosterPalette(
    val outerBgInt: Int,
    val cardBgInt: Int,
    val primaryTextInt: Int,
    val subTextInt: Int,
    val decorInt: Int,
    val brandInt: Int,
    val dividerInt: Int,
    val tileBgInt: Int,
    val fallbackCoverBgInt: Int,
    val outerBg: Color,
    val cardBg: Color,
    val primaryText: Color,
    val subText: Color,
    val decor: Color,
    val brand: Color,
    val divider: Color,
    val tileBg: Color
)

private fun posterPalette(darkStyle: Boolean): PosterPalette = if (darkStyle) {
    PosterPalette(
        outerBgInt = 0xFF161614.toInt(),
        cardBgInt = 0xFF21201C.toInt(),
        primaryTextInt = 0xFFF2EFE6.toInt(),
        subTextInt = 0xFFB8B4AA.toInt(),
        decorInt = 0xFFD8D4C9.toInt(),
        brandInt = 0xFFD8D4C9.toInt(),
        dividerInt = 0x33D8D4C9,
        tileBgInt = 0xFF191815.toInt(),
        fallbackCoverBgInt = 0xFF2C2B26.toInt(),
        outerBg = Color(0xFF161614),
        cardBg = Color(0xFF21201C),
        primaryText = Color(0xFFF2EFE6),
        subText = Color(0xFFB8B4AA),
        decor = Color(0xFFD8D4C9),
        brand = Color(0xFFD8D4C9),
        divider = Color(0xFFD8D4C9).copy(alpha = 0.20f),
        tileBg = Color(0xFF191815)
    )
} else {
    PosterPalette(
        outerBgInt = 0xFFF5F2EA.toInt(),
        cardBgInt = 0xFFFFFEFB.toInt(),
        primaryTextInt = 0xFF22211D.toInt(),
        subTextInt = 0xFF6E6A5E.toInt(),
        decorInt = 0xFF4A473E.toInt(),
        brandInt = 0xFF4A473E.toInt(),
        dividerInt = 0x2E4A473E,
        tileBgInt = 0xFFF5F2EA.toInt(),
        fallbackCoverBgInt = 0xFFEAE5D9.toInt(),
        outerBg = Color(0xFFF5F2EA),
        cardBg = Color(0xFFFFFEFB),
        primaryText = Color(0xFF22211D),
        subText = Color(0xFF6E6A5E),
        decor = Color(0xFF4A473E),
        brand = Color(0xFF4A473E),
        divider = Color(0xFF4A473E).copy(alpha = 0.18f),
        tileBg = Color(0xFFF5F2EA)
    )
}

data class MonthlyReportData(
    val days: Int = 30,
    val totalPlays: Int = 0,
    val totalHours: Float = 0f,
    val uniqueArtists: Int = 0,
    val streakDays: Int = 0,
    val peakInsight: String = "",
    val topArtists: List<Pair<String, Int>> = emptyList(),
    val topTracks: List<Pair<String, Int>> = emptyList(),
    val personaTag: String? = null,
    val aiSummary: String? = null
)

data class AnnualReportData(
    val year: Int,
    val totalPlays: Int,
    val totalMinutes: Long,
    val activeDays: Int,
    val longestStreakDays: Int,
    val uniqueTracks: Int,
    val uniqueArtists: Int,
    val uniqueAlbums: Int,
    val monthlyPlays: List<Int>, // 12 entries for Jan..Dec
    val peakTimeSummary: String,
    val topArtists: List<Pair<String, Int>>,
    val topTracks: List<Pair<String, Int>>,
    val topAlbums: List<Pair<String, Int>>,
    val heroCoverUrl: String? = null,
    val heroCoverCacheKey: String? = null,
    val heroTrackTitle: String? = null,
    val heroTrackArtist: String? = null
)

object ShareCardGenerator {

    private const val PREFS_NAME = "poster_prefs"
    private const val KEY_POSTER_STYLE = "lyric_poster_style"
    private const val KEY_POSTER_DARK = "poster_dark_mode"

    fun loadSavedStyle(context: Context): LyricPosterStyle {
        val raw = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_POSTER_STYLE, null)
        return LyricPosterStyle.fromKey(raw)
    }

    fun saveStyle(context: Context, style: LyricPosterStyle) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit().putString(KEY_POSTER_STYLE, style.key).apply()
    }

    fun loadSavedDarkMode(context: Context): Boolean =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getBoolean(KEY_POSTER_DARK, false)

    fun saveDarkMode(context: Context, dark: Boolean) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit().putBoolean(KEY_POSTER_DARK, dark).apply()
    }

    suspend fun loadCoverBitmap(
        context: Context,
        coverUrl: String?,
        cacheKey: String?,
        targetSizePx: Int = 900
    ): Bitmap? = withContext(Dispatchers.IO) {
        if (coverUrl.isNullOrBlank()) return@withContext null
        runCatching {
            val req = ImageRequest.Builder(context)
                .data(coverUrl)
                .apply {
                    if (!cacheKey.isNullOrBlank()) {
                        memoryCacheKey(cacheKey)
                        diskCacheKey(cacheKey)
                    }
                }
                .allowHardware(false)
                .size(targetSizePx)
                .build()
            val result = context.imageLoader.execute(req)
            val bmp = ((result as? SuccessResult)?.drawable as? BitmapDrawable)?.bitmap
            bmp?.copy(Bitmap.Config.ARGB_8888, false) ?: bmp
        }.getOrNull()
    }

    private fun drawRoundedCover(
        canvas: Canvas,
        coverBitmap: Bitmap?,
        rect: RectF,
        cornerRadius: Float,
        palette: PosterPalette
    ) {
        val clipPath = Path().apply {
            addRoundRect(rect, cornerRadius, cornerRadius, Path.Direction.CW)
        }
        canvas.save()
        canvas.clipPath(clipPath)
        if (coverBitmap != null && !coverBitmap.isRecycled && coverBitmap.width > 0 && coverBitmap.height > 0) {
            val srcSize = minOf(coverBitmap.width, coverBitmap.height)
            val left = (coverBitmap.width - srcSize) / 2
            val top = (coverBitmap.height - srcSize) / 2
            val srcRect = Rect(left, top, left + srcSize, top + srcSize)
            val bmpPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
            canvas.drawBitmap(coverBitmap, srcRect, rect, bmpPaint)
        } else {
            val fallbackBg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = palette.fallbackCoverBgInt }
            canvas.drawRect(rect, fallbackBg)
            val notePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = palette.subTextInt
                textSize = rect.width() * 0.34f
                textAlign = Paint.Align.CENTER
                typeface = Typeface.DEFAULT_BOLD
            }
            val fm = notePaint.fontMetrics
            val cy = rect.centerY() - (fm.ascent + fm.descent) / 2f
            canvas.drawText("♪", rect.centerX(), cy, notePaint)
        }
        canvas.restore()

        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.dividerInt
            style = Paint.Style.STROKE
            strokeWidth = 2f
        }
        canvas.drawRoundRect(rect, cornerRadius, cornerRadius, strokePaint)
    }

    fun renderLyricPosterBitmap(
        title: String,
        artist: String,
        album: String,
        lines: List<LyricLine>,
        darkStyle: Boolean,
        style: LyricPosterStyle = LyricPosterStyle.CLASSIC_LYRIC,
        coverBitmap: Bitmap? = null
    ): Bitmap {
        val palette = posterPalette(darkStyle)
        val width = 1080
        val pad = 80f
        val innerPad = 48f
        val contentWidth = (width - (pad + innerPad) * 2).toInt()

        val mainLyricPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.primaryTextInt
            textSize = if (style == LyricPosterStyle.ALBUM_COVER) 46f else 52f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val subLyricPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.subTextInt
            textSize = if (style == LyricPosterStyle.ALBUM_COVER) 30f else 34f
        }

        var lyricsHeight = 0f
        val layouts = lines.map { line ->
            val mainLayout = StaticLayout.Builder
                .obtain(line.text, 0, line.text.length, mainLyricPaint, contentWidth)
                .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                .setLineSpacing(12f, 1.0f)
                .build()
            val subLayout = line.secondaryText?.takeIf { it.isNotBlank() }?.let { zh ->
                StaticLayout.Builder
                    .obtain(zh, 0, zh.length, subLyricPaint, contentWidth)
                    .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                    .setLineSpacing(8f, 1.0f)
                    .build()
            }
            lyricsHeight += mainLayout.height + (subLayout?.height?.plus(12f) ?: 0f) + 34f
            mainLayout to subLayout
        }

        val largeCoverSize = contentWidth.toFloat()
        val headerHeight = if (style == LyricPosterStyle.ALBUM_COVER) {
            innerPad + largeCoverSize + 44f
        } else {
            196f
        }
        val footerHeight = if (style == LyricPosterStyle.ALBUM_COVER) 196f else 212f
        val height = (pad * 2 + headerHeight + lyricsHeight + footerHeight).toInt().coerceIn(1040, 2600)

        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.drawColor(palette.outerBgInt)

        val cardRect = RectF(pad, pad, width - pad, height - pad)
        val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = palette.cardBgInt }
        canvas.drawRoundRect(cardRect, 28f, 28f, cardPaint)

        val left = pad + innerPad
        val right = width - pad - innerPad
        var cursorY: Float

        if (style == LyricPosterStyle.ALBUM_COVER) {
            val coverRect = RectF(left, pad + innerPad, left + largeCoverSize, pad + innerPad + largeCoverSize)
            drawRoundedCover(canvas, coverBitmap, coverRect, 24f, palette)
            cursorY = coverRect.bottom + 44f
        } else {
            val decorPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = palette.decorInt }
            canvas.drawRoundRect(RectF(left, pad + 56f, left + 88f, pad + 65f), 4.5f, 4.5f, decorPaint)

            val quotePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = palette.decorInt
                textSize = 84f
                typeface = Typeface.SERIF
            }
            canvas.drawText("“", left - 4f, pad + 158f, quotePaint)
            cursorY = pad + 188f
        }

        // Lyrics body
        layouts.forEach { (mainL, subL) ->
            canvas.save()
            canvas.translate(left, cursorY)
            mainL.draw(canvas)
            canvas.restore()
            cursorY += mainL.height + 10f
            if (subL != null) {
                canvas.save()
                canvas.translate(left, cursorY)
                subL.draw(canvas)
                canvas.restore()
                cursorY += subL.height + 8f
            }
            cursorY += 22f
        }

        // Divider + footer
        val footerTop = height - pad - footerHeight + 36f
        val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.dividerInt
            strokeWidth = 2f
        }
        canvas.drawLine(left, footerTop, right, footerTop, linePaint)

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.primaryTextInt
            textSize = 36f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val metaPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.subTextInt
            textSize = 26f
        }
        val brandPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.brandInt
            textSize = 22f
            textAlign = Paint.Align.RIGHT
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }

        val metaLine = buildString {
            append(artist.ifBlank { "未知艺术家" })
            if (album.isNotBlank()) {
                append(" · ")
                append(album)
            }
        }

        if (style == LyricPosterStyle.CLASSIC_LYRIC) {
            val thumbSize = 96f
            val thumbTop = footerTop + 28f
            val thumbRect = RectF(left, thumbTop, left + thumbSize, thumbTop + thumbSize)
            drawRoundedCover(canvas, coverBitmap, thumbRect, 16f, palette)

            val textX = thumbRect.right + 26f
            canvas.drawText(title.take(18), textX, thumbTop + 42f, titlePaint)
            canvas.drawText(metaLine.take(26), textX, thumbTop + 82f, metaPaint)
            canvas.drawText("HELIUM MUSIC", right, thumbTop + 82f, brandPaint)
        } else {
            val textY = footerTop + 54f
            canvas.drawText(title.take(22), left, textY, titlePaint)
            canvas.drawText(metaLine.take(30), left, textY + 42f, metaPaint)
            canvas.drawText("HELIUM MUSIC", right, textY + 42f, brandPaint)
        }

        return bitmap
    }

    fun renderMonthlyReportBitmap(
        data: MonthlyReportData,
        darkStyle: Boolean
    ): Bitmap {
        val palette = posterPalette(darkStyle)
        val width = 1080
        val height = 1620
        val pad = 76f

        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.drawColor(palette.outerBgInt)

        val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = palette.cardBgInt }
        canvas.drawRoundRect(RectF(pad, pad, width - pad, height - pad), 28f, 28f, cardPaint)

        val decorPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = palette.decorInt }
        val monthStr = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyy.MM"))
        val headerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.brandInt
            textSize = 28f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val bigTitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.primaryTextInt
            textSize = 56f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.subTextInt
            textSize = 28f
        }
        val sectionPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.decorInt
            textSize = 30f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val rowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.primaryTextInt
            textSize = 32f
        }

        val left = pad + 48f
        var y = pad + 88f
        canvas.drawText("HELIUM MUSIC · $monthStr", left, y, headerPaint)
        y += 72f
        canvas.drawText("近 ${data.days} 天听歌小报", left, y, bigTitlePaint)
        y += 46f
        canvas.drawText(data.peakInsight.take(32), left, y, subPaint)
        y += 56f

        val tileW = (width - pad * 2 - 96f - 24f) / 2f
        val tileH = 148f
        val tileBg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = palette.tileBgInt }
        val metrics = listOf(
            Triple("${data.totalPlays}", "播放次数", "次"),
            Triple("%.1f".format(data.totalHours), "听歌时长", "小时"),
            Triple("${data.uniqueArtists}", "听过歌手", "位"),
            Triple("${data.streakDays}", "连续听歌", "天")
        )
        metrics.forEachIndexed { idx, (value, label, unit) ->
            val col = idx % 2
            val row = idx / 2
            val tx = left + col * (tileW + 24f)
            val ty = y + row * (tileH + 20f)
            canvas.drawRoundRect(RectF(tx, ty, tx + tileW, ty + tileH), 18f, 18f, tileBg)
            canvas.drawText(label, tx + 28f, ty + 48f, subPaint)
            canvas.drawText("$value $unit", tx + 28f, ty + 114f, bigTitlePaint.apply { textSize = 46f })
        }
        bigTitlePaint.textSize = 56f
        y += tileH * 2 + 68f

        if (data.topArtists.isNotEmpty()) {
            canvas.drawText("最常听的歌手", left, y, sectionPaint)
            y += 46f
            data.topArtists.take(4).forEachIndexed { i, (artist, cnt) ->
                canvas.drawText("${i + 1}. $artist  ·  $cnt 次", left, y, rowPaint)
                y += 46f
            }
            y += 22f
        }

        if (data.topTracks.isNotEmpty()) {
            canvas.drawText("单曲循环榜", left, y, sectionPaint)
            y += 46f
            data.topTracks.take(4).forEachIndexed { i, (label, cnt) ->
                canvas.drawText("${i + 1}. ${label.take(26)} ($cnt)", left, y, rowPaint)
                y += 46f
            }
            y += 22f
        }

        if (!data.aiSummary.isNullOrBlank()) {
            val tag = data.personaTag?.takeIf { it.isNotBlank() } ?: "DeepSeek 乐评"
            canvas.drawText("AI 听歌画像 · $tag", left, y, sectionPaint)
            y += 20f
            val summaryPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = palette.primaryTextInt
                textSize = 30f
            }
            val layout = StaticLayout.Builder
                .obtain(data.aiSummary, 0, data.aiSummary.length, summaryPaint, (width - pad * 2 - 96f).toInt())
                .setLineSpacing(10f, 1f)
                .build()
            canvas.save()
            canvas.translate(left, y)
            layout.draw(canvas)
            canvas.restore()
        }

        canvas.drawRoundRect(
            RectF(left, height - pad - 44f, left + 120f, height - pad - 36f),
            4f,
            4f,
            decorPaint
        )
        return bitmap
    }

    fun renderAnnualReportBitmap(
        data: AnnualReportData,
        darkStyle: Boolean,
        heroCoverBitmap: Bitmap? = null
    ): Bitmap {
        val palette = posterPalette(darkStyle)
        val width = 1080
        val height = 1920
        val pad = 72f
        val left = pad + 48f
        val right = width - pad - 48f
        val contentW = right - left

        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.drawColor(palette.outerBgInt)

        val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = palette.cardBgInt }
        canvas.drawRoundRect(RectF(pad, pad, width - pad, height - pad), 30f, 30f, cardPaint)

        val brandPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.brandInt
            textSize = 26f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.primaryTextInt
            textSize = 58f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.subTextInt
            textSize = 27f
        }
        val sectionPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.decorInt
            textSize = 28f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val rowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.primaryTextInt
            textSize = 30f
        }

        var y = pad + 82f
        canvas.drawText("HELIUM MUSIC · ${data.year} ANNUAL REPORT", left, y, brandPaint)
        y += 74f
        canvas.drawText("${data.year} 年度音乐足迹", left, y, titlePaint)
        y += 42f
        canvas.drawText(data.peakTimeSummary.take(36), left, y, subPaint)
        y += 44f

        // Hero cover + top track highlight banner
        if (heroCoverBitmap != null || !data.heroTrackTitle.isNullOrBlank()) {
            val bannerH = 176f
            val tileBg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = palette.tileBgInt }
            canvas.drawRoundRect(RectF(left, y, right, y + bannerH), 22f, 22f, tileBg)
            val coverSize = 128f
            val coverRect = RectF(left + 24f, y + 24f, left + 24f + coverSize, y + 24f + coverSize)
            drawRoundedCover(canvas, heroCoverBitmap, coverRect, 18f, palette)

            val tx = coverRect.right + 26f
            canvas.drawText("年度最常听", tx, y + 54f, subPaint)
            canvas.drawText(
                (data.heroTrackTitle ?: "你的音乐记忆").take(18),
                tx,
                y + 104f,
                Paint(titlePaint).apply { textSize = 36f }
            )
            canvas.drawText(
                (data.heroTrackArtist ?: "").take(24),
                tx,
                y + 144f,
                subPaint
            )
            y += bannerH + 30f
        }

        // 4 annual metric cards
        val hours = data.totalMinutes / 60
        val mins = data.totalMinutes % 60
        val durationText = if (hours > 0) "${hours}h ${mins}m" else "${mins} 分钟"
        val tileW = (contentW - 22f) / 2f
        val tileH = 136f
        val tileBg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = palette.tileBgInt }
        val metrics = listOf(
            "年度听歌时长" to durationText,
            "累计播放次数" to "${data.totalPlays} 次",
            "活跃听歌天数" to "${data.activeDays} 天",
            "探索歌手 / 专辑" to "${data.uniqueArtists} / ${data.uniqueAlbums}"
        )
        metrics.forEachIndexed { idx, (label, value) ->
            val col = idx % 2
            val row = idx / 2
            val tx = left + col * (tileW + 22f)
            val ty = y + row * (tileH + 18f)
            canvas.drawRoundRect(RectF(tx, ty, tx + tileW, ty + tileH), 18f, 18f, tileBg)
            canvas.drawText(label, tx + 24f, ty + 44f, subPaint)
            canvas.drawText(value, tx + 24f, ty + 102f, Paint(titlePaint).apply { textSize = 40f })
        }
        y += tileH * 2 + 54f

        // 12-month bar chart
        canvas.drawText("12 个月听歌节奏", left, y, sectionPaint)
        y += 24f
        val chartH = 170f
        val chartBgRect = RectF(left, y, right, y + chartH)
        canvas.drawRoundRect(chartBgRect, 18f, 18f, tileBg)
        val maxMonth = (data.monthlyPlays.maxOrNull() ?: 0).coerceAtLeast(1)
        val barAreaLeft = left + 26f
        val barAreaW = contentW - 52f
        val slotW = barAreaW / 12f
        val barActivePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = palette.decorInt }
        val barMutedPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = palette.dividerInt }
        val monthLabelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.subTextInt
            textSize = 20f
            textAlign = Paint.Align.CENTER
        }
        val barBottom = y + chartH - 42f
        val maxBarH = chartH - 70f
        for (m in 0 until 12) {
            val count = data.monthlyPlays.getOrElse(m) { 0 }
            val cx = barAreaLeft + (m + 0.5f) * slotW
            val bw = (slotW * 0.48f).coerceIn(14f, 28f)
            val bh = if (count > 0) (maxBarH * count / maxMonth).coerceAtLeast(10f) else 6f
            canvas.drawRoundRect(
                RectF(cx - bw / 2f, barBottom - bh, cx + bw / 2f, barBottom),
                bw / 2f,
                bw / 2f,
                if (count > 0) barActivePaint else barMutedPaint
            )
            canvas.drawText("${m + 1}", cx, y + chartH - 14f, monthLabelPaint)
        }
        y += chartH + 46f

        if (data.topArtists.isNotEmpty()) {
            canvas.drawText("年度最爱歌手", left, y, sectionPaint)
            y += 42f
            data.topArtists.take(4).forEachIndexed { idx, (name, cnt) ->
                canvas.drawText("0${idx + 1}  ${name.take(22)}  ·  $cnt 次", left, y, rowPaint)
                y += 42f
            }
            y += 18f
        }

        if (data.topTracks.isNotEmpty()) {
            canvas.drawText("年度单曲榜", left, y, sectionPaint)
            y += 42f
            data.topTracks.take(4).forEachIndexed { idx, (label, cnt) ->
                canvas.drawText("0${idx + 1}  ${label.take(24)}  ·  $cnt 次", left, y, rowPaint)
                y += 42f
            }
        }

        // Footer brand
        val footerY = height - pad - 42f
        canvas.drawLine(left, footerY - 34f, right, footerY - 34f, Paint().apply {
            color = palette.dividerInt
            strokeWidth = 2f
        })
        canvas.drawText("真实听歌记录生成 · 连续最长 ${data.longestStreakDays} 天", left, footerY, subPaint)
        canvas.drawText(
            "HELIUM PLAYER",
            right,
            footerY,
            Paint(brandPaint).apply { textAlign = Paint.Align.RIGHT }
        )

        return bitmap
    }

    suspend fun saveBitmapToGallery(context: Context, bitmap: Bitmap, fileName: String): Result<String> =
        withContext(Dispatchers.IO) {
            runCatching {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    val values = ContentValues().apply {
                        put(MediaStore.Images.Media.DISPLAY_NAME, "$fileName.png")
                        put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                        put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/HeliumMusic")
                    }
                    val uri = context.contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                        ?: error("无法写入系统相册")
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
                    } ?: error("无法打开输出流")
                    "已保存至相册 Pictures/HeliumMusic"
                } else {
                    val dir = File(context.cacheDir, "share_cards").apply { mkdirs() }
                    val file = File(dir, "$fileName.png")
                    FileOutputStream(file).use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
                    "已保存：${file.name}"
                }
            }
        }

    suspend fun shareBitmap(context: Context, bitmap: Bitmap, fileName: String, shareTitle: String): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                val dir = File(context.cacheDir, "share_cards").apply { mkdirs() }
                val file = File(dir, "$fileName.png")
                FileOutputStream(file).use { out ->
                    bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
                }
                val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
                val intent = Intent(Intent.ACTION_SEND).apply {
                    type = "image/png"
                    putExtra(Intent.EXTRA_STREAM, uri)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                val chooser = Intent.createChooser(intent, shareTitle).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                withContext(Dispatchers.Main) {
                    context.startActivity(chooser)
                }
            }
        }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LyricPosterSheet(
    track: Track,
    lines: List<LyricLine>,
    initialActiveIndex: Int,
    onDismiss: () -> Unit,
    onFeedback: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val initialActiveSnapshot = remember(track.id) {
        initialActiveIndex.coerceIn(0, (lines.size - 1).coerceAtLeast(0))
    }
    var selectedIndices by remember(track.id) {
        mutableStateOf(if (lines.isNotEmpty()) setOf(initialActiveSnapshot) else emptySet())
    }
    var darkCard by remember { mutableStateOf(ShareCardGenerator.loadSavedDarkMode(context)) }
    var posterStyle by remember { mutableStateOf(ShareCardGenerator.loadSavedStyle(context)) }
    val coverCacheKey = track.coverArtKey?.let { "cover:${track.sourceId}:$it" }
    var loadedCoverBitmap by remember(track.id, track.coverArtUrl) { mutableStateOf<Bitmap?>(null) }

    LaunchedEffect(track.id, track.coverArtUrl, coverCacheKey) {
        loadedCoverBitmap = ShareCardGenerator.loadCoverBitmap(context, track.coverArtUrl, coverCacheKey)
    }

    val palette = posterPalette(darkCard)
    val listState = androidx.compose.foundation.lazy.rememberLazyListState(
        initialFirstVisibleItemIndex = (initialActiveSnapshot - 1).coerceAtLeast(0)
    )

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = SaltTheme.colors.subBackground,
        shape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("歌词海报预览", fontWeight = FontWeight.Bold, fontSize = 17.sp)
                    Text(
                        "已选 ${selectedIndices.size} 句（最多 6 句）",
                        color = SaltTheme.colors.subText,
                        fontSize = 11.sp
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterPill(
                        label = "米白",
                        selected = !darkCard,
                        onClick = {
                            darkCard = false
                            ShareCardGenerator.saveDarkMode(context, false)
                        }
                    )
                    FilterPill(
                        label = "炭黑",
                        selected = darkCard,
                        onClick = {
                            darkCard = true
                            ShareCardGenerator.saveDarkMode(context, true)
                        }
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                LyricPosterStyle.entries.forEach { style ->
                    FilterPill(
                        label = style.label,
                        selected = posterStyle == style,
                        onClick = {
                            posterStyle = style
                            ShareCardGenerator.saveStyle(context, style)
                        }
                    )
                }
            }

            // Live WYSIWYG Poster Preview Card (strictly uses independent palette)
            val previewLines = selectedIndices.sorted().mapNotNull { lines.getOrNull(it) }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(palette.outerBg)
                    .border(Dp.Hairline, palette.divider, RoundedCornerShape(12.dp))
                    .padding(12.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(palette.cardBg)
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (posterStyle == LyricPosterStyle.ALBUM_COVER) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(0.56f)
                                .aspectRatio(1f)
                                .align(Alignment.CenterHorizontally)
                                .clip(RoundedCornerShape(10.dp))
                                .background(palette.tileBg),
                            contentAlignment = Alignment.Center
                        ) {
                            if (!track.coverArtUrl.isNullOrBlank()) {
                                CoverArt(
                                    url = track.coverArtUrl,
                                    cacheKey = coverCacheKey,
                                    contentDescription = track.title,
                                    cornerRadius = 10.dp,
                                    modifier = Modifier.fillMaxWidth().aspectRatio(1f)
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.MusicNote,
                                    contentDescription = null,
                                    tint = palette.subText,
                                    modifier = Modifier.size(34.dp)
                                )
                            }
                        }
                    } else {
                        Box(
                            modifier = Modifier
                                .width(28.dp)
                                .height(3.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(palette.decor)
                        )
                        Text(
                            text = "“",
                            color = palette.decor,
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    if (previewLines.isEmpty()) {
                        Text(
                            text = "请在下方勾选至少一句歌词",
                            color = palette.subText,
                            fontSize = 13.sp
                        )
                    } else {
                        previewLines.forEach { pLine ->
                            Text(
                                text = pLine.text,
                                color = palette.primaryText,
                                fontSize = if (posterStyle == LyricPosterStyle.ALBUM_COVER) 13.sp else 14.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            pLine.secondaryText?.takeIf { it.isNotBlank() }?.let { zh ->
                                Text(
                                    text = zh,
                                    color = palette.subText,
                                    fontSize = 11.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp)
                            .height(1.dp)
                            .background(palette.divider)
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (posterStyle == LyricPosterStyle.CLASSIC_LYRIC) {
                            CoverArt(
                                url = track.coverArtUrl,
                                cacheKey = coverCacheKey,
                                contentDescription = track.title,
                                cornerRadius = 8.dp,
                                modifier = Modifier.size(36.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = track.displayTitle,
                                color = palette.primaryText,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = listOf(track.artist, track.album).filter { it.isNotBlank() }.joinToString(" · "),
                                color = palette.subText,
                                fontSize = 10.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Text(
                            text = "HELIUM MUSIC",
                            color = palette.brand,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 170.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(SaltTheme.colors.background)
                    .border(Dp.Hairline, SaltTheme.colors.stroke, RoundedCornerShape(10.dp))
                    .padding(vertical = 4.dp)
            ) {
                itemsIndexed(lines) { idx, line ->
                    val checked = idx in selectedIndices
                    val isCurrentLine = idx == initialActiveSnapshot
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(if (isCurrentLine) SaltTheme.colors.highlight.copy(alpha = 0.08f) else Color.Transparent)
                            .clickable {
                                selectedIndices = if (checked) {
                                    selectedIndices - idx
                                } else if (selectedIndices.size < 6) {
                                    selectedIndices + idx
                                } else selectedIndices
                            }
                            .padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (checked) Icons.Rounded.CheckBox else Icons.Rounded.CheckBoxOutlineBlank,
                            contentDescription = null,
                            tint = if (checked) SaltTheme.colors.highlight else SaltTheme.colors.subText,
                            modifier = Modifier.size(19.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isCurrentLine) "▶ ${line.text}" else line.text,
                                color = if (isCurrentLine) SaltTheme.colors.highlight else SaltTheme.colors.text,
                                fontSize = 13.sp,
                                fontWeight = if (checked || isCurrentLine) FontWeight.SemiBold else FontWeight.Normal,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            line.secondaryText?.takeIf { it.isNotBlank() }?.let { zh ->
                                Text(
                                    text = zh,
                                    color = SaltTheme.colors.subText,
                                    fontSize = 11.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val chosenLines = selectedIndices.sorted().mapNotNull { lines.getOrNull(it) }
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(SaltTheme.colors.background)
                        .border(Dp.Hairline, SaltTheme.colors.highlight, RoundedCornerShape(10.dp))
                        .clickable(enabled = chosenLines.isNotEmpty()) {
                            scope.launch {
                                val cover = loadedCoverBitmap
                                    ?: ShareCardGenerator.loadCoverBitmap(context, track.coverArtUrl, coverCacheKey)
                                val bmp = withContext(Dispatchers.Default) {
                                    ShareCardGenerator.renderLyricPosterBitmap(
                                        title = track.displayTitle,
                                        artist = track.artist,
                                        album = track.album,
                                        lines = chosenLines,
                                        darkStyle = darkCard,
                                        style = posterStyle,
                                        coverBitmap = cover
                                    )
                                }
                                val res = ShareCardGenerator.saveBitmapToGallery(
                                    context,
                                    bmp,
                                    "helium_lyric_${System.currentTimeMillis()}"
                                )
                                onFeedback(res.fold({ it }, { "保存失败：${it.message}" }))
                                onDismiss()
                            }
                        }
                        .padding(vertical = 11.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Download,
                        contentDescription = null,
                        tint = SaltTheme.colors.highlight,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("保存到相册", color = SaltTheme.colors.highlight, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                }

                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(SaltTheme.colors.highlight)
                        .clickable(enabled = chosenLines.isNotEmpty()) {
                            scope.launch {
                                val cover = loadedCoverBitmap
                                    ?: ShareCardGenerator.loadCoverBitmap(context, track.coverArtUrl, coverCacheKey)
                                val bmp = withContext(Dispatchers.Default) {
                                    ShareCardGenerator.renderLyricPosterBitmap(
                                        title = track.displayTitle,
                                        artist = track.artist,
                                        album = track.album,
                                        lines = chosenLines,
                                        darkStyle = darkCard,
                                        style = posterStyle,
                                        coverBitmap = cover
                                    )
                                }
                                ShareCardGenerator.shareBitmap(
                                    context,
                                    bmp,
                                    "helium_lyric_share",
                                    "分享歌词海报"
                                )
                                onDismiss()
                            }
                        }
                        .padding(vertical = 11.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Share,
                        contentDescription = null,
                        tint = SaltTheme.colors.onHighlight,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("分享海报", color = SaltTheme.colors.onHighlight, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MonthlyReportSheet(
    onSelectDays: (Int) -> Unit,
    report: MonthlyReportData,
    onDismiss: () -> Unit,
    onFeedback: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var darkCard by remember { mutableStateOf(ShareCardGenerator.loadSavedDarkMode(context)) }
    val palette = posterPalette(darkCard)
    val cardShape = RoundedCornerShape(12.dp)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = SaltTheme.colors.subBackground,
        shape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterPill(label = "近 7 天", selected = report.days == 7, onClick = { onSelectDays(7) })
                    FilterPill(label = "近 30 天", selected = report.days == 30, onClick = { onSelectDays(30) })
                    FilterPill(label = "近一年", selected = report.days == 365, onClick = { onSelectDays(365) })
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterPill(
                        label = "米白",
                        selected = !darkCard,
                        onClick = {
                            darkCard = false
                            ShareCardGenerator.saveDarkMode(context, false)
                        }
                    )
                    FilterPill(
                        label = "炭黑",
                        selected = darkCard,
                        onClick = {
                            darkCard = true
                            ShareCardGenerator.saveDarkMode(context, true)
                        }
                    )
                }
            }

            // Crisp live preview card using independent high-contrast palette
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(cardShape)
                    .background(palette.outerBg)
                    .border(Dp.Hairline, palette.divider, cardShape)
                    .padding(12.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(palette.cardBg)
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "HELIUM MUSIC · 近 ${report.days} 天",
                        color = palette.brand,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "共播放 ${report.totalPlays} 次 · ${"%.1f".format(report.totalHours)} 小时 · 连续 ${report.streakDays} 天",
                        color = palette.primaryText,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    if (report.topArtists.isNotEmpty()) {
                        Text(
                            text = "最常听歌手：${report.topArtists.take(3).joinToString(" / ") { it.first }}",
                            color = palette.subText,
                            fontSize = 12.sp
                        )
                    }
                    if (report.topTracks.isNotEmpty()) {
                        Text(
                            text = "循环单曲：${report.topTracks.first().first}",
                            color = palette.subText,
                            fontSize = 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (!report.aiSummary.isNullOrBlank()) {
                        Text(
                            text = "「${report.personaTag ?: "AI 点评"}」${report.aiSummary}",
                            color = palette.primaryText,
                            fontSize = 12.sp
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(SaltTheme.colors.background)
                        .border(Dp.Hairline, SaltTheme.colors.highlight, RoundedCornerShape(10.dp))
                        .clickable {
                            scope.launch {
                                val bmp = withContext(Dispatchers.Default) {
                                    ShareCardGenerator.renderMonthlyReportBitmap(report, darkCard)
                                }
                                val res = ShareCardGenerator.saveBitmapToGallery(
                                    context,
                                    bmp,
                                    "helium_monthly_${System.currentTimeMillis()}"
                                )
                                onFeedback(res.fold({ it }, { "保存失败：${it.message}" }))
                                onDismiss()
                            }
                        }
                        .padding(vertical = 11.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Download,
                        contentDescription = null,
                        tint = SaltTheme.colors.highlight,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("保存报告图", color = SaltTheme.colors.highlight, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                }
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(SaltTheme.colors.highlight)
                        .clickable {
                            scope.launch {
                                val bmp = withContext(Dispatchers.Default) {
                                    ShareCardGenerator.renderMonthlyReportBitmap(report, darkCard)
                                }
                                ShareCardGenerator.shareBitmap(context, bmp, "helium_monthly_share", "分享听歌报告")
                                onDismiss()
                            }
                        }
                        .padding(vertical = 11.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Share,
                        contentDescription = null,
                        tint = SaltTheme.colors.onHighlight,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("分享报告", color = SaltTheme.colors.onHighlight, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AnnualReportPosterSheet(
    report: AnnualReportData,
    onDismiss: () -> Unit,
    onFeedback: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var darkCard by remember { mutableStateOf(ShareCardGenerator.loadSavedDarkMode(context)) }
    val palette = posterPalette(darkCard)
    var heroBitmap by remember(report.year, report.heroCoverUrl) { mutableStateOf<Bitmap?>(null) }

    LaunchedEffect(report.year, report.heroCoverUrl, report.heroCoverCacheKey) {
        heroBitmap = ShareCardGenerator.loadCoverBitmap(context, report.heroCoverUrl, report.heroCoverCacheKey)
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = SaltTheme.colors.subBackground,
        shape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("${report.year} 年度报告海报", fontWeight = FontWeight.Bold, fontSize = 17.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterPill(
                        label = "米白",
                        selected = !darkCard,
                        onClick = {
                            darkCard = false
                            ShareCardGenerator.saveDarkMode(context, false)
                        }
                    )
                    FilterPill(
                        label = "炭黑",
                        selected = darkCard,
                        onClick = {
                            darkCard = true
                            ShareCardGenerator.saveDarkMode(context, true)
                        }
                    )
                }
            }

            // Live preview card
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(palette.outerBg)
                    .border(Dp.Hairline, palette.divider, RoundedCornerShape(12.dp))
                    .padding(12.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(palette.cardBg)
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "HELIUM MUSIC · ${report.year} ANNUAL REPORT",
                        color = palette.brand,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        CoverArt(
                            url = report.heroCoverUrl,
                            cacheKey = report.heroCoverCacheKey,
                            contentDescription = report.heroTrackTitle,
                            cornerRadius = 8.dp,
                            modifier = Modifier.size(48.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            val h = report.totalMinutes / 60
                            val m = report.totalMinutes % 60
                            val dur = if (h > 0) "${h} 小时 ${m} 分钟" else "${m} 分钟"
                            Text(
                                text = "$dur · ${report.totalPlays} 次播放",
                                color = palette.primaryText,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "活跃 ${report.activeDays} 天 · ${report.uniqueArtists} 位歌手 · ${report.uniqueAlbums} 张专辑",
                                color = palette.subText,
                                fontSize = 11.sp
                            )
                        }
                    }
                    if (report.topArtists.isNotEmpty()) {
                        Text(
                            text = "年度歌手：${report.topArtists.take(3).joinToString(" / ") { it.first }}",
                            color = palette.subText,
                            fontSize = 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (report.topTracks.isNotEmpty()) {
                        Text(
                            text = "年度单曲：${report.topTracks.first().first}",
                            color = palette.primaryText,
                            fontSize = 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(SaltTheme.colors.background)
                        .border(Dp.Hairline, SaltTheme.colors.highlight, RoundedCornerShape(10.dp))
                        .clickable {
                            scope.launch {
                                val cover = heroBitmap ?: ShareCardGenerator.loadCoverBitmap(
                                    context,
                                    report.heroCoverUrl,
                                    report.heroCoverCacheKey
                                )
                                val bmp = withContext(Dispatchers.Default) {
                                    ShareCardGenerator.renderAnnualReportBitmap(report, darkCard, cover)
                                }
                                val res = ShareCardGenerator.saveBitmapToGallery(
                                    context,
                                    bmp,
                                    "helium_annual_${report.year}_${System.currentTimeMillis()}"
                                )
                                onFeedback(res.fold({ it }, { "保存失败：${it.message}" }))
                                onDismiss()
                            }
                        }
                        .padding(vertical = 11.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Download,
                        contentDescription = null,
                        tint = SaltTheme.colors.highlight,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("保存年度海报", color = SaltTheme.colors.highlight, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                }
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(SaltTheme.colors.highlight)
                        .clickable {
                            scope.launch {
                                val cover = heroBitmap ?: ShareCardGenerator.loadCoverBitmap(
                                    context,
                                    report.heroCoverUrl,
                                    report.heroCoverCacheKey
                                )
                                val bmp = withContext(Dispatchers.Default) {
                                    ShareCardGenerator.renderAnnualReportBitmap(report, darkCard, cover)
                                }
                                ShareCardGenerator.shareBitmap(
                                    context,
                                    bmp,
                                    "helium_annual_${report.year}_share",
                                    "分享 ${report.year} 年度听歌报告"
                                )
                                onDismiss()
                            }
                        }
                        .padding(vertical = 11.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Share,
                        contentDescription = null,
                        tint = SaltTheme.colors.onHighlight,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("分享年度海报", color = SaltTheme.colors.onHighlight, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                }
            }
        }
    }
}
