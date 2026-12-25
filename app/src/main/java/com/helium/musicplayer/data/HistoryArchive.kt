package com.helium.musicplayer.data

import com.helium.musicplayer.data.db.PlayHistoryEntity
import kotlinx.serialization.json.Json
import java.io.InputStream
import java.io.OutputStream

object HistoryArchive {
    private const val HEADER = "HELIUM-HISTORY-1"

    fun write(output: OutputStream, rows: List<PlayHistoryEntity>) {
        output.bufferedWriter().use { writer ->
            writer.appendLine(HEADER)
            rows.forEach { row ->
                // Cover URLs may contain server access tokens.
                writer.appendLine(Json.encodeToString(PlayHistoryEntity.serializer(),
                    row.copy(id = 0, coverArtUrl = null, coverArtKey = null)))
            }
            writer.appendLine("END ${rows.size}")
        }
    }

    fun read(input: InputStream): List<PlayHistoryEntity> = input.bufferedReader().use { reader ->
        require(reader.readLine() == HEADER) { "不支持的听歌记录格式" }
        val rows = mutableListOf<PlayHistoryEntity>()
        while (true) {
            val line = reader.readLine() ?: error("备份不完整")
            if (line == "END ${rows.size}") break
            val row = Json.decodeFromString(PlayHistoryEntity.serializer(), line)
            require(row.trackId.isNotBlank() && row.playedAtMs > 0 && row.listenedMs >= 0)
            rows.add(row.copy(id = 0, coverArtUrl = null, coverArtKey = null))
        }
        require(reader.readLine() == null)
        rows
    }
}
