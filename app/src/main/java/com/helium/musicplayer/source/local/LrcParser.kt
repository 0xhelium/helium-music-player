package com.helium.musicplayer.source.local

import com.helium.musicplayer.core.model.LyricLine
import com.helium.musicplayer.core.model.LyricWord
import com.helium.musicplayer.core.model.Lyrics
import java.nio.ByteBuffer
import java.nio.charset.Charset
import java.nio.charset.CodingErrorAction
import kotlin.math.abs

/**
 * Parses standard, bilingual, and enhanced word-timed LRC files (multi-timestamp lines,
 * inline `<mm:ss.xx>` karaoke word tags, `[offset:ms]`, and same-timestamp translation lines
 * merged into [LyricLine.secondaryText]).
 */
object LrcParser {
    private val timeTagRegex = Regex("""\[(\d{1,2}):(\d{2})(?:[.:](\d{1,3}))?]""")
    private val wordTagRegex = Regex("""<(\d{1,2}):(\d{2})(?:[.:](\d{1,3}))?>""")
    private val offsetRegex = Regex("""\[offset:\s*(-?\d+)\s*]""", RegexOption.IGNORE_CASE)
    private val metadataTagRegex = Regex("""^\[[a-zA-Z]+:.*]$""")

    private fun parseTimestamp(minutesRaw: String, secondsRaw: String, fractionRaw: String, offsetMs: Long): Long? {
        val minutes = minutesRaw.toLongOrNull() ?: return null
        val seconds = secondsRaw.toLongOrNull() ?: return null
        val millis = when (fractionRaw.length) {
            0 -> 0L
            1 -> (fractionRaw.toLongOrNull() ?: 0L) * 100L
            2 -> (fractionRaw.toLongOrNull() ?: 0L) * 10L
            else -> fractionRaw.take(3).toLongOrNull() ?: 0L
        }
        return ((minutes * 60L + seconds) * 1000L + millis - offsetMs).coerceAtLeast(0L)
    }

    private fun parseEnhancedWords(rawContent: String, lineTimestampMs: Long, offsetMs: Long): Pair<String, List<LyricWord>> {
        val tagMatches = wordTagRegex.findAll(rawContent).toList()
        if (tagMatches.isEmpty()) {
            return rawContent.trim() to emptyList()
        }
        val segments = mutableListOf<Pair<Long, String>>()
        val leading = rawContent.substring(0, tagMatches.first().range.first)
        if (leading.isNotEmpty()) {
            segments += lineTimestampMs to leading
        }
        for (i in tagMatches.indices) {
            val match = tagMatches[i]
            val startMs = parseTimestamp(
                match.groupValues[1],
                match.groupValues[2],
                match.groupValues[3],
                offsetMs
            ) ?: lineTimestampMs
            val textStart = match.range.last + 1
            val textEnd = tagMatches.getOrNull(i + 1)?.range?.first ?: rawContent.length
            val chunk = rawContent.substring(textStart, textEnd)
            segments += startMs to chunk
        }
        val cleanText = segments.joinToString(separator = "") { it.second }.trim()
        if (cleanText.isEmpty()) return "" to emptyList()

        // Trim leading/trailing whitespace from outer segments so words align cleanly with cleanText
        val trimmedSegments = mutableListOf<Pair<Long, String>>()
        var remainingLeadingTrim = true
        for ((startMs, chunk) in segments) {
            val value = if (remainingLeadingTrim) {
                val t = chunk.trimStart()
                if (t.isNotEmpty()) remainingLeadingTrim = false
                t
            } else {
                chunk
            }
            if (value.isNotEmpty() || trimmedSegments.isNotEmpty()) {
                trimmedSegments += startMs to value
            }
        }
        while (trimmedSegments.isNotEmpty() && trimmedSegments.last().second.isBlank()) {
            val lastStart = trimmedSegments.removeAt(trimmedSegments.lastIndex).first
            if (trimmedSegments.isNotEmpty()) {
                // Keep trailing timestamp as end marker by recording empty sentinel
                trimmedSegments += lastStart to ""
                break
            }
        }
        if (trimmedSegments.isNotEmpty() && trimmedSegments.last().second.isNotEmpty()) {
            val last = trimmedSegments.last()
            trimmedSegments[trimmedSegments.lastIndex] = last.first to last.second.trimEnd()
        }

        val words = mutableListOf<LyricWord>()
        for (i in trimmedSegments.indices) {
            val (startMs, chunk) = trimmedSegments[i]
            if (chunk.isEmpty()) continue
            val nextStart = trimmedSegments.getOrNull(i + 1)?.first
            val endMs = if (nextStart != null && nextStart > startMs) nextStart else startMs + 320L
            words += LyricWord(startMs = startMs, endMs = endMs, text = chunk)
        }
        return cleanText to words
    }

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
        val rawSynced = mutableListOf<LyricLine>()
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
                val rawLyricContent = timeTagRegex.replace(trimmed, "")
                for (match in matches) {
                    val timestamp = parseTimestamp(
                        match.groupValues[1],
                        match.groupValues[2],
                        match.groupValues[3],
                        offsetMs
                    ) ?: continue
                    val (lyricText, words) = parseEnhancedWords(rawLyricContent, timestamp, offsetMs)
                    if (lyricText.isNotEmpty()) {
                        rawSynced += LyricLine(timestampMs = timestamp, text = lyricText, words = words)
                    }
                }
            } else if (!metadataTagRegex.matches(trimmed)) {
                plainLines += trimmed
            }
        }

        val sorted = rawSynced.sortedBy { it.timestampMs }
        val merged = mutableListOf<LyricLine>()
        for (candidate in sorted) {
            val prev = merged.lastOrNull()
            if (prev != null && abs(prev.timestampMs - candidate.timestampMs) <= 30L && prev.secondaryText == null && prev.text != candidate.text) {
                val mergedWords = if (prev.words.isNotEmpty()) prev.words else candidate.words
                merged[merged.lastIndex] = prev.copy(secondaryText = candidate.text, words = mergedWords)
            } else {
                merged += candidate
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
