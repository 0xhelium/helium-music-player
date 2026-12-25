package com.helium.musicplayer.source.local

import com.helium.musicplayer.core.model.LyricLine
import com.helium.musicplayer.core.model.Lyrics
import java.nio.ByteBuffer
import java.nio.charset.Charset
import java.nio.charset.CodingErrorAction
import kotlin.math.abs

/**
 * Parses standard & bilingual LRC files (multi-timestamp lines, [offset:ms], and
 * same-timestamp translation lines merged into [LyricLine.secondaryText]).
 */
object LrcParser {
    private val timeTagRegex = Regex("""\[(\d{1,2}):(\d{2})(?:[.:](\d{1,3}))?]""")
    private val offsetRegex = Regex("""\[offset:\s*(-?\d+)\s*]""", RegexOption.IGNORE_CASE)
    private val metadataTagRegex = Regex("""^\[[a-zA-Z]+:.*]$""")

    /**
     * Automatically detects UTF-8 BOM, UTF-16 LE/BE BOM, valid UTF-8, or falls back to GB18030/GBK
     * so legacy Chinese LRC files never render as mojibake.
     */
    fun decodeBytes(bytes: ByteArray): String {
        if (bytes.isEmpty()) return ""
        // 1. UTF-8 BOM
        if (bytes.size >= 3 &&
            bytes[0] == 0xEF.toByte() &&
            bytes[1] == 0xBB.toByte() &&
            bytes[2] == 0xBF.toByte()
        ) {
            return String(bytes, 3, bytes.size - 3, Charsets.UTF_8)
        }
        // 2. UTF-16 LE / BE BOM
        if (bytes.size >= 2) {
            if (bytes[0] == 0xFF.toByte() && bytes[1] == 0xFE.toByte()) {
                return String(bytes, 2, bytes.size - 2, Charsets.UTF_16LE)
            }
            if (bytes[0] == 0xFE.toByte() && bytes[1] == 0xFF.toByte()) {
                return String(bytes, 2, bytes.size - 2, Charsets.UTF_16BE)
            }
        }
        // 3. Strict UTF-8 check
        val utf8Result = runCatching {
            val decoder = Charsets.UTF_8.newDecoder()
                .onMalformedInput(CodingErrorAction.REPORT)
                .onUnmappableCharacter(CodingErrorAction.REPORT)
            decoder.decode(ByteBuffer.wrap(bytes)).toString()
        }.getOrNull()
        if (utf8Result != null) return utf8Result

        // 4. Fallback to GB18030 / GBK for legacy Chinese .lrc files
        val gbCharset = runCatching { Charset.forName("GB18030") }.getOrNull()
            ?: runCatching { Charset.forName("GBK") }.getOrNull()
            ?: Charsets.UTF_8
        return String(bytes, gbCharset)
    }

    fun parse(rawText: String?): Lyrics? {
        if (rawText.isNullOrBlank()) return null
        val cleanedRaw = rawText.removePrefix("\uFEFF")

        var offsetMs = 0L
        val rawSynced = mutableListOf<Pair<Long, String>>()
        val plainLines = mutableListOf<String>()

        cleanedRaw.lineSequence().forEach { originalLine ->
            val trimmed = originalLine.trim()
            if (trimmed.isEmpty()) return@forEach

            val offsetMatch = offsetRegex.matchEntire(trimmed)
            if (offsetMatch != null) {
                offsetMs = offsetMatch.groupValues[1].toLongOrNull() ?: 0L
                return@forEach
            }

            val matches = timeTagRegex.findAll(trimmed).toList()
            if (matches.isNotEmpty()) {
                val lyricText = timeTagRegex.replace(trimmed, "").trim()
                for (match in matches) {
                    val minutes = match.groupValues[1].toLongOrNull() ?: continue
                    val seconds = match.groupValues[2].toLongOrNull() ?: continue
                    val fractionRaw = match.groupValues[3]
                    val millis = when (fractionRaw.length) {
                        0 -> 0L
                        1 -> (fractionRaw.toLongOrNull() ?: 0L) * 100L
                        2 -> (fractionRaw.toLongOrNull() ?: 0L) * 10L
                        else -> fractionRaw.take(3).toLongOrNull() ?: 0L
                    }
                    val timestamp = ((minutes * 60L + seconds) * 1000L + millis - offsetMs)
                        .coerceAtLeast(0L)
                    if (lyricText.isNotEmpty()) {
                        rawSynced += timestamp to lyricText
                    }
                }
            } else if (!metadataTagRegex.matches(trimmed)) {
                plainLines += trimmed
            }
        }

        val sorted = rawSynced.sortedBy { it.first }
        val merged = mutableListOf<LyricLine>()
        for ((ts, text) in sorted) {
            val prev = merged.lastOrNull()
            if (prev != null && abs(prev.timestampMs - ts) <= 30L && prev.secondaryText == null && prev.text != text) {
                merged[merged.lastIndex] = prev.copy(secondaryText = text)
            } else {
                merged += LyricLine(timestampMs = ts, text = text)
            }
        }

        val plain = plainLines.joinToString("\n").takeIf { it.isNotBlank() }
        return if (merged.isEmpty() && plain == null) {
            null
        } else {
            Lyrics(syncedLines = merged, plainText = plain)
        }
    }
}
