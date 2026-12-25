package com.helium.musicplayer.player

import android.content.Context
import android.net.Uri
import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.util.UnstableApi
import androidx.media3.database.StandaloneDatabaseProvider
import androidx.media3.datasource.DataSpec
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.cache.Cache
import androidx.media3.datasource.cache.CacheDataSource
import androidx.media3.datasource.cache.CacheEvictor
import androidx.media3.datasource.cache.CacheSpan
import androidx.media3.datasource.cache.CacheWriter
import androidx.media3.datasource.cache.SimpleCache
import androidx.media3.datasource.okhttp.OkHttpDataSource
import coil.Coil
import coil.request.ImageRequest
import com.helium.musicplayer.core.model.SourceType
import com.helium.musicplayer.core.model.Track
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import java.io.File
import java.util.Collections
import java.util.TreeSet

@OptIn(UnstableApi::class)
internal class DynamicLruCacheEvictor(initialMaxBytes: Long) : CacheEvictor {

    @Volatile
    var maxBytes: Long = initialMaxBytes
        private set

    private val leastRecentlyUsed: TreeSet<CacheSpan> = TreeSet { lhs, rhs ->
        val d = lhs.lastTouchTimestamp - rhs.lastTouchTimestamp
        if (d == 0L) lhs.compareTo(rhs) else if (d < 0L) -1 else 1
    }

    private var currentSize: Long = 0L

    override fun requiresCacheSpanTouches(): Boolean = true

    override fun onCacheInitialized() = Unit

    @Synchronized
    override fun onStartFile(cache: Cache, key: String, position: Long, length: Long) {
        if (length != C.LENGTH_UNSET.toLong()) {
            evictCache(cache, length)
        }
    }

    @Synchronized
    override fun onSpanAdded(cache: Cache, span: CacheSpan) {
        leastRecentlyUsed.add(span)
        currentSize += span.length
        evictCache(cache, 0L)
    }

    @Synchronized
    override fun onSpanRemoved(cache: Cache, span: CacheSpan) {
        if (leastRecentlyUsed.remove(span)) {
            currentSize -= span.length
        }
    }

    @Synchronized
    override fun onSpanTouched(cache: Cache, oldSpan: CacheSpan, newSpan: CacheSpan) {
        onSpanRemoved(cache, oldSpan)
        onSpanAdded(cache, newSpan)
    }

    @Synchronized
    fun updateMaxBytes(newMaxBytes: Long, cache: Cache?) {
        maxBytes = newMaxBytes.coerceAtLeast(128L * 1024L * 1024L)
        if (cache != null) {
            evictCache(cache, 0L)
        }
    }

    private fun evictCache(cache: Cache, requiredSpace: Long) {
        val limit = maxBytes
        while (currentSize + requiredSpace > limit && leastRecentlyUsed.isNotEmpty()) {
            val oldest = leastRecentlyUsed.first()
            cache.removeSpan(oldest)
        }
    }
}

@OptIn(UnstableApi::class)
class AudioCacheManager(
    private val context: Context,
    maxCacheMb: Int = 1024
) {
    companion object {
        private const val PREFS_NAME = "helium_audio_cache_prefs"
        private const val KEY_LIMIT_MB = "stream_cache_limit_mb"

        private fun queryParam(uriStr: String, key: String): String? {
            val query = uriStr.substringAfter('?', "").substringBefore('#')
            if (query.isEmpty()) return null
            for (pair in query.split('&')) {
                val eq = pair.indexOf('=')
                if (eq > 0 && pair.substring(0, eq) == key) {
                    return pair.substring(eq + 1)
                }
            }
            return null
        }

        /**
         * Builds a format-and-bitrate-scoped cache key so Wi-Fi lossless (raw) and Cellular
         * transcoded streams for the same track never collide inside SimpleCache.
         */
        fun buildCacheKey(track: Track): String {
            if (track.sourceType == SourceType.LOCAL || track.isDownloadedOffline) {
                return track.id
            }
            val uriStr = track.effectivePlaybackUri
            val maxBr = queryParam(uriStr, "maxBitRate")
                ?: queryParam(uriStr, "audioBitRate")
                ?: "0"
            val fmt = queryParam(uriStr, "format")
                ?: queryParam(uriStr, "container")
                ?: "raw"
            return "${track.id}:${fmt.lowercase()}:$maxBr"
        }

        /**
         * Returns true when the stream URL requests on-the-fly server transcoding, which often
         * lacks Content-Length or HTTP Range support and breaks partial byte-range prefetches.
         */
        fun isTranscodedStream(uriStr: String): Boolean {
            if (uriStr.isBlank()) return false
            val maxBr = queryParam(uriStr, "maxBitRate")?.toIntOrNull()
                ?: queryParam(uriStr, "audioBitRate")?.toIntOrNull()
                ?: 0
            val fmt = queryParam(uriStr, "format")?.lowercase().orEmpty()
            return maxBr > 0 || (fmt.isNotBlank() && fmt != "raw")
        }
    }

    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val cacheDir: File = File(context.cacheDir, "media_stream_cache").apply { mkdirs() }
    private val dbProvider = StandaloneDatabaseProvider(context.applicationContext)
    private val inFlightPrefetches = Collections.synchronizedSet(HashSet<String>())

    @Volatile
    private var cache: SimpleCache? = null

    @Volatile
    private var currentLimitBytes: Long =
        prefs.getInt(KEY_LIMIT_MB, maxCacheMb).coerceAtLeast(128).toLong() * 1024L * 1024L

    private val evictor = DynamicLruCacheEvictor(currentLimitBytes)

    fun getCurrentLimitMb(): Int = (currentLimitBytes / (1024L * 1024L)).toInt()

    @Synchronized
    fun updateCacheLimitMb(limitMb: Int) {
        val clampedMb = limitMb.coerceAtLeast(128)
        val newBytes = clampedMb.toLong() * 1024L * 1024L
        currentLimitBytes = newBytes
        prefs.edit().putInt(KEY_LIMIT_MB, clampedMb).apply()
        evictor.updateMaxBytes(newBytes, cache)
    }

    @Synchronized
    fun getOrCreateCache(): SimpleCache {
        cache?.let { return it }
        evictor.updateMaxBytes(currentLimitBytes, null)
        return SimpleCache(cacheDir, evictor, dbProvider).also { cache = it }
    }

    fun isTrackCached(trackId: String): Boolean {
        val active = cache ?: getOrCreateCache()
        return runCatching {
            val prefix = "$trackId:"
            active.keys.any { key ->
                (key == trackId || key.startsWith(prefix)) &&
                    active.getCachedBytes(key, 0L, 128L * 1024L) >= 64L * 1024L
            }
        }.getOrDefault(false)
    }

    /**
     * Returns the set of Track IDs that currently have at least 64 KB cached on disk.
     */
    fun getCachedTrackIds(): Set<String> {
        val active = cache ?: getOrCreateCache()
        return runCatching {
            val result = HashSet<String>()
            for (key in active.keys.toList()) {
                if (active.getCachedBytes(key, 0L, 128L * 1024L) >= 64L * 1024L) {
                    // Key format is either legacy "<trackId>" or "<trackId>:<fmt>:<br>"
                    val parts = key.split(':')
                    val trackId = if (parts.size >= 4) {
                        parts.dropLast(2).joinToString(":")
                    } else if (parts.size == 3 && parts[2].all { it.isDigit() }) {
                        parts[0]
                    } else {
                        key
                    }
                    result.add(trackId)
                }
            }
            result
        }.getOrDefault(emptySet())
    }

    /**
     * Removes any cached spans associated with [trackId] (both legacy and format-scoped keys),
     * used to self-heal mid-song stalls caused by truncated/corrupted cache spans.
     */
    @Synchronized
    fun evictTrackCache(trackId: String, explicitKey: String? = null) {
        val active = cache ?: return
        runCatching {
            val prefix = "$trackId:"
            val keysToRemove = active.keys.toList().filter { key ->
                key == trackId || key == explicitKey || key.startsWith(prefix)
            }
            keysToRemove.forEach { key ->
                runCatching { active.removeResource(key) }
            }
        }
    }

    /**
     * Silently pre-fetches upcoming raw remote track into SimpleCache under the exact same
     * format-scoped customCacheKey used by ExoPlayer, plus pre-warms its cover art.
     * Skips partial prefetch for server-transcoded streams to prevent Range mismatch stalls.
     */
    suspend fun prefetchTrack(
        track: Track,
        httpClient: OkHttpClient,
        prefetchBytes: Long = 2_500_000L
    ) = withContext(Dispatchers.IO) {
        // Pre-warm cover art into Coil memory/disk cache regardless of local/remote
        track.coverArtUrl?.takeIf { it.isNotBlank() }?.let { url ->
            val key = track.coverArtKey?.let { "cover:${track.sourceId}:$it" }
            val req = ImageRequest.Builder(context.applicationContext)
                .data(url)
                .apply {
                    if (!key.isNullOrBlank()) {
                        memoryCacheKey(key)
                        diskCacheKey(key)
                    }
                }
                .size(512)
                .build()
            Coil.imageLoader(context.applicationContext).enqueue(req)
        }

        if (track.sourceType == SourceType.LOCAL || track.isDownloadedOffline) return@withContext
        val uriStr = track.effectivePlaybackUri
        if (uriStr.isBlank()) return@withContext
        // Do NOT partially prefetch transcoded streams — servers often reject Range requests
        // past the prefetched byte offset, causing playback to stall halfway through the song.
        if (isTranscodedStream(uriStr)) return@withContext
        val cacheKey = buildCacheKey(track)
        if (!inFlightPrefetches.add(cacheKey)) return@withContext

        try {
            val simpleCache = getOrCreateCache()
            val alreadyCached = runCatching {
                simpleCache.getCachedBytes(cacheKey, 0L, prefetchBytes)
            }.getOrDefault(0L)
            if (alreadyCached >= prefetchBytes / 2L) return@withContext

            val okHttpFactory = OkHttpDataSource.Factory(httpClient)
                .setUserAgent("HeliumMusicPlayer/0.9.2")
            val upstreamFactory = DefaultDataSource.Factory(context.applicationContext, okHttpFactory)
            val cacheDataSource = CacheDataSource.Factory()
                .setCache(simpleCache)
                .setUpstreamDataSourceFactory(upstreamFactory)
                .setFlags(CacheDataSource.FLAG_IGNORE_CACHE_ON_ERROR)
                .createDataSourceForDownloading()

            val dataSpec = DataSpec.Builder()
                .setUri(Uri.parse(uriStr))
                .setKey(cacheKey)
                .setPosition(0L)
                .setLength(prefetchBytes)
                .build()

            runCatching {
                CacheWriter(cacheDataSource, dataSpec, null, null).cache()
            }
        } finally {
            inFlightPrefetches.remove(cacheKey)
        }
    }

    fun getCacheSizeBytes(): Long {
        return cache?.cacheSpace ?: runCatching {
            cacheDir.walkTopDown().filter { it.isFile }.sumOf { it.length() }
        }.getOrDefault(0L)
    }

    @Synchronized
    fun clearCache() {
        runCatching {
            val active = cache
            if (active != null) {
                active.keys.toList().forEach { key ->
                    runCatching { active.removeResource(key) }
                }
            } else {
                cacheDir.listFiles()?.forEach { it.deleteRecursively() }
            }
        }
    }

    @Synchronized
    fun release() {
        runCatching { cache?.release() }
        cache = null
    }
}
