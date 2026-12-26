package com.helium.musicplayer.data

import android.content.Context
import com.helium.musicplayer.core.model.SourceType
import com.helium.musicplayer.core.model.Track
import com.helium.musicplayer.data.db.LibraryCacheDao
import com.helium.musicplayer.data.db.OfflineTrackEntity
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.Call
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.security.MessageDigest
import java.util.concurrent.ConcurrentHashMap

enum class OfflineDownloadStatus(val label: String) {
    QUEUED("等待下载"),
    DOWNLOADING("下载中"),
    PAUSED("已暂停"),
    FAILED("下载失败"),
    COMPLETED("已完成")
}

data class OfflineDownloadTask(
    val track: Track,
    val status: OfflineDownloadStatus,
    val progress: Float = 0f,
    val bytesDownloaded: Long = 0L,
    val totalBytes: Long = -1L,
    val errorMessage: String? = null,
    val updatedAtMs: Long = System.currentTimeMillis()
)

class OfflineDownloadManager(
    private val context: Context,
    private val httpClient: OkHttpClient,
    private val cacheDao: LibraryCacheDao,
    private val audioCache: com.helium.musicplayer.player.AudioCacheManager? = null,
    private val networkMonitor: NetworkQualityMonitor? = null
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val offlineDir: File
        get() = File(context.filesDir, "offline_tracks").apply { mkdirs() }

    private val _activeDownloads = MutableStateFlow<Map<String, Float>>(emptyMap())
    val activeDownloads: StateFlow<Map<String, Float>> = _activeDownloads.asStateFlow()

    private val _downloadTasks = MutableStateFlow<Map<String, OfflineDownloadTask>>(emptyMap())
    val downloadTasks: StateFlow<Map<String, OfflineDownloadTask>> = _downloadTasks.asStateFlow()

    val offlineTracksFlow: Flow<List<OfflineTrackEntity>> = cacheDao.observeOfflineTracks()

    @Volatile
    var wifiOnlyEnabled: Boolean = false

    private val runningJobs = ConcurrentHashMap<String, Job>()
    private val activeCalls = ConcurrentHashMap<String, Call>()

    fun enqueueDownload(track: Track, onCompleted: (() -> Unit)? = null) {
        if (track.sourceType == SourceType.LOCAL) return
        if (runningJobs[track.id]?.isActive == true) return

        updateTask(
            OfflineDownloadTask(
                track = track,
                status = OfflineDownloadStatus.QUEUED,
                progress = _downloadTasks.value[track.id]?.progress ?: 0f,
                bytesDownloaded = _downloadTasks.value[track.id]?.bytesDownloaded ?: 0L,
                totalBytes = _downloadTasks.value[track.id]?.totalBytes ?: -1L
            )
        )
        val job = scope.launch {
            try {
                val succeeded = downloadTrackWithResume(track)
                if (succeeded) {
                    onCompleted?.invoke()
                }
            } finally {
                runningJobs.remove(track.id)
                activeCalls.remove(track.id)
            }
        }
        runningJobs[track.id] = job
    }

    fun enqueueBatchDownload(tracks: List<Track>, onCompleted: (() -> Unit)? = null) {
        val remoteTracks = tracks.filter { it.sourceType != SourceType.LOCAL }
        if (remoteTracks.isEmpty()) return
        remoteTracks.forEach { t ->
            if (runningJobs[t.id]?.isActive != true) {
                updateTask(
                    OfflineDownloadTask(
                        track = t,
                        status = OfflineDownloadStatus.QUEUED
                    )
                )
            }
        }
        scope.launch {
            for (track in remoteTracks) {
                if (cacheDao.getOfflineTrack(track.id) == null) {
                    if (runningJobs[track.id]?.isActive == true) continue
                    val currentStatus = _downloadTasks.value[track.id]?.status
                    if (!canStartQueued(currentStatus)) continue
                    val job = launch {
                        try {
                            downloadTrackWithResume(track)
                        } finally {
                            runningJobs.remove(track.id)
                            activeCalls.remove(track.id)
                        }
                    }
                    runningJobs[track.id] = job
                    job.join()
                } else {
                    _downloadTasks.update { it - track.id }
                }
            }
            onCompleted?.invoke()
        }
    }

    fun pauseDownload(trackId: String) {
        activeCalls.remove(trackId)?.cancel()
        runningJobs.remove(trackId)?.cancel()
        _activeDownloads.update { it - trackId }
        _downloadTasks.update { map ->
            val existing = map[trackId] ?: return@update map
            map + (trackId to existing.copy(
                status = OfflineDownloadStatus.PAUSED,
                errorMessage = "已暂停（保留已下载进度，可断点续传）",
                updatedAtMs = System.currentTimeMillis()
            ))
        }
    }

    fun resumeOrRetryDownload(trackId: String, onCompleted: (() -> Unit)? = null) {
        val task = _downloadTasks.value[trackId] ?: return
        enqueueDownload(task.track, onCompleted)
    }

    fun retryAllFailedOrPaused(onCompleted: (() -> Unit)? = null) {
        val retryable = _downloadTasks.value.values
            .filter {
                it.status == OfflineDownloadStatus.FAILED || it.status == OfflineDownloadStatus.PAUSED
            }
            .map { it.track }
        if (retryable.isNotEmpty()) {
            enqueueBatchDownload(retryable, onCompleted)
        }
    }

    fun cancelDownload(trackId: String) {
        activeCalls.remove(trackId)?.cancel()
        runningJobs.remove(trackId)?.cancel()
        _activeDownloads.update { it - trackId }
        val task = _downloadTasks.value[trackId]
        _downloadTasks.update { it - trackId }
        if (task != null) {
            scope.launch {
                runCatching { partFileFor(task.track).delete() }
            }
        }
    }

    suspend fun deleteDownload(trackId: String) = withContext(Dispatchers.IO) {
        activeCalls.remove(trackId)?.cancel()
        runningJobs.remove(trackId)?.cancel()
        _activeDownloads.update { it - trackId }
        _downloadTasks.update { it - trackId }
        val entry = cacheDao.getOfflineTrack(trackId)
        if (entry != null) {
            runCatching { File(entry.localPath).delete() }
            cacheDao.deleteOfflineTrack(trackId)
        }
    }

    suspend fun clearAllDownloads() = withContext(Dispatchers.IO) {
        activeCalls.values.forEach { runCatching { it.cancel() } }
        activeCalls.clear()
        runningJobs.values.forEach { it.cancel() }
        runningJobs.clear()
        _activeDownloads.value = emptyMap()
        _downloadTasks.value = emptyMap()
        runCatching { offlineDir.listFiles()?.forEach { it.delete() } }
        cacheDao.clearAllOfflineTracks()
    }

    suspend fun getOfflinePathMap(): Map<String, String> = withContext(Dispatchers.IO) {
        cacheDao.getAllOfflineTracks()
            .filter { File(it.localPath).length() == it.fileSizeBytes && it.fileSizeBytes > 0 }
            .associate { it.trackId to it.localPath }
    }

    private fun partFileFor(track: Track): File {
        val ext = track.suffix?.lowercase()?.takeIf { it.length in 2..5 } ?: "audio"
        val safeName = sha256Short(track.id) + "." + ext
        return File(offlineDir, "$safeName.part")
    }

    private fun targetFileFor(track: Track): File {
        val ext = track.suffix?.lowercase()?.takeIf { it.length in 2..5 } ?: "audio"
        val safeName = sha256Short(track.id) + "." + ext
        return File(offlineDir, safeName)
    }

    private suspend fun downloadTrackWithResume(track: Track): Boolean = withContext(Dispatchers.IO) {
        if (!canStartQueued(_downloadTasks.value[track.id]?.status)) return@withContext false
        if (wifiOnlyEnabled && networkMonitor != null && !networkMonitor.isWifiConnected()) {
            updateTask(
                OfflineDownloadTask(
                    track = track,
                    status = OfflineDownloadStatus.PAUSED,
                    progress = _downloadTasks.value[track.id]?.progress ?: 0f,
                    bytesDownloaded = _downloadTasks.value[track.id]?.bytesDownloaded ?: 0L,
                    totalBytes = _downloadTasks.value[track.id]?.totalBytes ?: -1L,
                    errorMessage = "等待 Wi-Fi 连接（已开启仅 Wi-Fi 下载）"
                )
            )
            return@withContext false
        }

        val targetFile = targetFileFor(track)
        val tmpFile = partFileFor(track)
        val existingBytes = if (tmpFile.exists()) tmpFile.length().coerceAtLeast(0L) else 0L

        _activeDownloads.update { it + (track.id to 0f) }
        updateTask(
            OfflineDownloadTask(
                track = track,
                status = OfflineDownloadStatus.DOWNLOADING,
                bytesDownloaded = existingBytes
            )
        )

        val result = runCatching {
            val cached = File(tmpFile.parentFile, tmpFile.name + ".cached")
            val copied = try {
                if (audioCache?.copyComplete(track, cached) == true) {
                    if (!isActive) throw CancellationException("Download cancelled")
                    cached.renameTo(tmpFile)
                } else false
            } finally { cached.delete() }
            if (!copied) {
                val reqBuilder = Request.Builder().url(track.streamUrl).get()
                if (existingBytes > 0L) {
                    reqBuilder.header("Range", "bytes=$existingBytes-")
                }
                val call = httpClient.newCall(reqBuilder.build())
                activeCalls[track.id] = call

                call.execute().use { resp ->
                    if (!resp.isSuccessful && resp.code != 206) {
                        // If Range was not satisfiable (416), delete corrupt partial file so retry starts fresh
                        if (resp.code == 416) runCatching { tmpFile.delete() }
                        error("HTTP ${resp.code} ${resp.message}")
                    }
                    val isPartialAppend = resp.code == 206 && existingBytes > 0L
                    val rangedSize = if (resp.code == 206) {
                        val range = resp.header("Content-Range").orEmpty()
                        val total = range.substringAfterLast('/').toLongOrNull()
                        if (total == null || !range.startsWith("bytes $existingBytes-")) {
                            tmpFile.delete()
                            error("服务器返回的断点不匹配，请重新下载")
                        }
                        total
                    } else null
                    val body = resp.body ?: error("响应体为空")
                    val contentLen = body.contentLength()
                    val totalBytes = when {
                        rangedSize != null -> rangedSize
                        contentLen <= 0L -> -1L
                        isPartialAppend -> existingBytes + contentLen
                        else -> contentLen
                    }
                    var written = if (isPartialAppend) existingBytes else 0L

                    body.byteStream().use { input ->
                        FileOutputStream(tmpFile, isPartialAppend).use { out ->
                            val buf = ByteArray(16 * 1024)
                            var lastUiUpdateMs = 0L
                            while (isActive) {
                                val read = input.read(buf)
                                if (read <= 0) break
                                out.write(buf, 0, read)
                                written += read
                                val now = System.currentTimeMillis()
                                if (now - lastUiUpdateMs >= 120L) {
                                    lastUiUpdateMs = now
                                    val fraction = if (totalBytes > 0L) {
                                        (written.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f)
                                    } else 0f
                                    _activeDownloads.update { it + (track.id to fraction) }
                                    updateTask(
                                        OfflineDownloadTask(
                                            track = track,
                                            status = OfflineDownloadStatus.DOWNLOADING,
                                            progress = fraction,
                                            bytesDownloaded = written,
                                            totalBytes = totalBytes
                                        )
                                    )
                                }
                            }
                        }
                    }
                    if (!isActive) throw CancellationException("Download paused or cancelled")
                    check(written > 0 && (totalBytes < 0 || written == totalBytes)) { "文件不完整，请继续下载" }
                }
            }
            if (!isActive) throw CancellationException()
            if (targetFile.exists()) targetFile.delete()
            if (!tmpFile.renameTo(targetFile)) {
                tmpFile.copyTo(targetFile, overwrite = true)
                tmpFile.delete()
            }
            cacheDao.upsertOfflineTrack(
                OfflineTrackEntity(
                    trackId = track.id,
                    sourceId = track.sourceId,
                    title = track.title,
                    artist = track.artist,
                    album = track.album,
                    localPath = targetFile.absolutePath,
                    fileSizeBytes = targetFile.length(),
                    downloadedAt = System.currentTimeMillis()
                )
            )
        }

        _activeDownloads.update { it - track.id }
        result.fold(
            onSuccess = {
                _downloadTasks.update { it - track.id }
                true
            },
            onFailure = { err ->
                if (err is CancellationException || !kotlinx.coroutines.currentCoroutineContext().isActive) {
                    // Keep PAUSED state set by pauseDownload() or removed by cancelDownload()
                    false
                } else {
                    val currentPartial = if (tmpFile.exists()) tmpFile.length() else 0L
                    val existingTask = _downloadTasks.value[track.id]
                    updateTask(
                        OfflineDownloadTask(
                            track = track,
                            status = OfflineDownloadStatus.FAILED,
                            progress = existingTask?.progress ?: 0f,
                            bytesDownloaded = currentPartial,
                            totalBytes = existingTask?.totalBytes ?: -1L,
                            errorMessage = err.message ?: "网络连接中断"
                        )
                    )
                    false
                }
            }
        )
    }

    private fun updateTask(task: OfflineDownloadTask) {
        _downloadTasks.update { tasks ->
            val old = tasks[task.track.id]
            if (task.status != OfflineDownloadStatus.QUEUED &&
                (old == null || old.status == OfflineDownloadStatus.PAUSED)) tasks
            else tasks + (task.track.id to task)
        }
    }

    private fun sha256Short(text: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(text.toByteArray(Charsets.UTF_8))
        return digest.take(12).joinToString("") { "%02x".format(it) }
    }
}

internal fun canStartQueued(status: OfflineDownloadStatus?) = status == OfflineDownloadStatus.QUEUED
