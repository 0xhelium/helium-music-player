package com.helium.musicplayer.data.metadata

import android.content.Context
import com.helium.musicplayer.core.model.Lyrics
import java.io.FileNotFoundException
import java.io.IOException
import java.io.InputStream
import java.util.zip.GZIPInputStream

/** Longest dictionary match. Never alters source files or the original lyrics cache. */
internal class ChineseDisplay(lines: Sequence<String>) {
    private val replacements = HashMap<String, String>()
    private var longest = 1
    init {
        for (line in lines) {
            if (line.startsWith("#") || !line.contains('\t')) continue
            val word = line.substringBefore('\t')
            if (word.isEmpty()) continue
            replacements[word] = line.substringAfter('\t').substringBefore(' ')
            longest = maxOf(longest, word.length)
        }
    }
    fun convert(text: String): String = if (replacements.isEmpty()) text else buildString {
        var i = 0
        while (i < text.length) {
            if (text[i].code < 0x3400) { append(text[i++]); continue }
            var end = minOf(text.length, i + longest)
            while (end > i) {
                val mapped = replacements[text.substring(i, end)]
                if (mapped != null) { append(mapped); break }
                end--
            }
            if (end == i) append(text[i++]) else i = end
        }
    }

    companion object {
        private val tables = mutableMapOf<Int, ChineseDisplay>()
        @Synchronized fun table(context: Context, mode: Int): ChineseDisplay = tables.getOrPut(mode) {
            load(mode) { path -> context.assets.open(path) }
        }

        internal fun load(mode: Int, open: (String) -> InputStream): ChineseDisplay {
            val direction = if (mode == 1) "TS" else "ST"
            return try {
                ChineseDisplay(sequence {
                    for (part in listOf("Characters", "Phrases")) {
                        val path = "opencc/$direction$part"
                        // Android's asset merger expands .gz files and strips the suffix.
                        val plain = try { open(path) } catch (_: FileNotFoundException) { null }
                        if (plain != null) {
                            plain.bufferedReader().use { yieldAll(it.lineSequence()) }
                        } else {
                            open("$path.gz").use { compressed ->
                                GZIPInputStream(compressed).bufferedReader().use { yieldAll(it.lineSequence()) }
                            }
                        }
                    }
                })
            } catch (_: IOException) {
                // Conversion is optional. Never use a partially loaded dictionary.
                ChineseDisplay(emptySequence())
            }
        }

        fun lyrics(context: Context, raw: Lyrics?, mode: Int): Lyrics? {
            if (raw == null || mode == 0) return raw
            val words = raw.plainText.orEmpty() + raw.syncedLines.joinToString("") { it.text }
            val japanese = words.any { it.code in 0x3040..0x30ff }
            val dict by lazy { table(context,mode) }
            fun display(s: String) = if (s.any { it.code in 0x3400..0x9fff } &&
                s.none { it.code in 0x3040..0x30ff }) dict.convert(s) else s
            return raw.copy(plainText = if (japanese) raw.plainText else raw.plainText?.let(::display),
                syncedLines = raw.syncedLines.map { line ->
                    line.copy(text = if (japanese) line.text else display(line.text),
                        secondaryText = line.secondaryText?.let(::display))
                })
        }
    }
}
