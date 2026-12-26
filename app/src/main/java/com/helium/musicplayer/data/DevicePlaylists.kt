package com.helium.musicplayer.data

import androidx.room.*
import com.helium.musicplayer.core.model.*
import kotlinx.coroutines.flow.Flow
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.util.UUID

const val DEVICE = "local"
val Playlist.onDevice get() = sourceType == SourceType.LOCAL

fun preferredDestination(filter: String, sources: List<String>, songs: List<Track>, last: String = DEVICE): String {
    val preferred = if (songs.isEmpty()) {
        if (filter == "all") last else filter
    } else songs.first().sourceId.takeIf { id -> songs.all { it.sourceId == id } }
    return preferred?.takeIf { it in sources } ?: DEVICE
}

fun List<Track>.forDestination(id: String) = filter { id == DEVICE || it.sourceId == id }.distinctBy { it.id }

private val codec = Json { ignoreUnknownKeys = true }

@Entity(tableName = "collections")
data class CollectionRow(
    @PrimaryKey val id: String, val local: Boolean, val summary: String,
    val songs: String, val position: Long, val pinned: Boolean = false, val artwork: String? = null
) {
    fun playlist() = codec.decodeFromString<Playlist>(summary)
    fun tracks(): List<Track> {
        val compressed = java.util.Base64.getDecoder().decode(songs)
        val json = java.util.zip.GZIPInputStream(compressed.inputStream()).bufferedReader().use { it.readText() }
        return codec.decodeFromString(json)
    }
}

// Compress repeated metadata to keep large playlist rows inside Android's cursor window.
internal fun packSongs(songs: List<Track>): String {
    val bytes = java.io.ByteArrayOutputStream()
    java.util.zip.GZIPOutputStream(bytes).bufferedWriter().use { it.write(codec.encodeToString(songs)) }
    return java.util.Base64.getEncoder().encodeToString(bytes.toByteArray()).also {
        require(it.length < 1800000) { "歌单过大，请分成多个歌单" }
    }
}

fun CollectionRow.updated(list: List<Track>, name: String = playlist().name): CollectionRow {
    val songs = list.distinctBy { it.id }
    val cover = songs.firstOrNull { it.id == artwork } ?: songs.firstOrNull()
    val header = playlist().copy(name = name, songCount = songs.size, durationMs = songs.sumOf { it.durationMs },
        coverArtUrl = cover?.coverArtUrl, coverArtKey = null,
        comment = if (songs.any { it.sourceId != cover?.sourceId }) "混合来源" else cover?.sourceName)
    return copy(summary = codec.encodeToString(header), songs = packSongs(songs))
}

// Kept outside the disposable library cache. Refreshing or deleting a server must not erase user lists.
@Database(entities = [CollectionRow::class], version = 1, exportSchema = false)
abstract class CollectionDatabase : RoomDatabase() {
    abstract fun lists(): CollectionDao
}

@Dao
abstract class CollectionDao {
    @Query("SELECT * FROM collections WHERE local = 1 ORDER BY pinned DESC, position DESC, id")
    abstract fun observe(): Flow<List<CollectionRow>>

    @Query("SELECT * FROM collections WHERE id = :id")
    abstract suspend fun get(id: String): CollectionRow?

    @Query("DELETE FROM collections WHERE id = :id")
    abstract suspend fun remove(id: String)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract suspend fun put(row: CollectionRow)

    @Transaction
    open suspend fun edit(id: String, change: (CollectionRow) -> CollectionRow) {
        val row = get(id) ?: error("歌单已删除")
        check(row.local)
        put(change(row))
    }

    @Transaction
    open suspend fun swap(first: String, second: String) {
        val a = get(first) ?: return
        val b = get(second) ?: return
        if (!a.local || !b.local || a.pinned != b.pinned) return
        put(a.copy(position = b.position))
        put(b.copy(position = a.position))
    }

    @Transaction
    open suspend fun restore(lists: List<ListBackup>) {
        lists.asReversed().forEachIndexed { index, list ->
            val p = create(list.name, list.songs)
            val row = checkNotNull(get(p.id))
            put(row.copy(position = System.currentTimeMillis() + index, pinned = list.pinned, artwork = list.artwork).updated(list.songs))
        }
    }

    suspend fun create(name: String, tracks: List<Track>): Playlist {
        val uid = UUID.randomUUID().toString()
        val p = Playlist("local:$uid", DEVICE, SourceType.LOCAL, "本地歌单", uid, name)
        val row = CollectionRow(p.id, true, codec.encodeToString(p), "", System.currentTimeMillis()).updated(tracks)
        put(row)
        return row.playlist()
    }

    suspend fun snapshot(p: Playlist, tracks: List<Track>) {
        check(!p.onDevice)
        put(CollectionRow(p.id, false, codec.encodeToString(p), packSongs(tracks), 0))
    }
}

@kotlinx.serialization.Serializable
data class ListBackup(val name: String, val songs: List<Track>, val pinned: Boolean, val artwork: String?)

internal fun Track.referenceOnly(): Track = copy(
    streamUrl = "", coverArtUrl = null, localFilePath = null, offlineFilePath = null, coverArtKey = null
)

internal fun encodeLists(rows: List<CollectionRow>): String = codec.encodeToString(rows.filter { it.local }.map {
    ListBackup(it.playlist().name, it.tracks().map(Track::referenceOnly), it.pinned, it.artwork)
})

internal fun decodeLists(text: String): List<ListBackup> {
    val lists = codec.decodeFromString<List<ListBackup>>(text)
    require(lists.size <= 1000 && lists.sumOf { it.songs.size } <= 100000)
    return lists.map { list ->
        require(list.name.isNotBlank())
        list.copy(songs = list.songs.map { t ->
            require(t.sourceId.isNotBlank() && t.id.isNotBlank() && (t.sourceId == DEVICE) == (t.sourceType == SourceType.LOCAL))
            t.referenceOnly()
        })
    }
}

// Never export signed remote addresses. A downloaded copy can be referenced by its device path.
internal fun m3u(tracks: List<Track>): String = buildString {
    appendLine("#EXTM3U")
    tracks.forEach { t ->
        val path = t.offlineFilePath ?: t.localFilePath ?: t.streamUrl.takeIf { t.sourceType == SourceType.LOCAL }
        if (!path.isNullOrBlank() && !path.contains('\n') && !path.contains('\r')) {
            appendLine("#EXTINF:${t.durationMs / 1000},${t.artist} - ${t.title}".replace('\n', ' ').replace('\r', ' '))
            appendLine(path)
        }
    }
}
