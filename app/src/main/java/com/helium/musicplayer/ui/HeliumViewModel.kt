package com.helium.musicplayer.ui

import androidx.lifecycle.ViewModel
import com.helium.musicplayer.data.*
import com.helium.musicplayer.data.db.toCachedEntity
import com.helium.musicplayer.data.db.toDomain
import kotlinx.coroutines.withContext
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.helium.musicplayer.AppContainer
import com.helium.musicplayer.core.model.Album
import com.helium.musicplayer.core.model.AlbumListType
import com.helium.musicplayer.core.model.AppColorTheme
import com.helium.musicplayer.core.model.Artist
import com.helium.musicplayer.core.model.PlaybackUiState
import com.helium.musicplayer.core.model.Playlist
import com.helium.musicplayer.core.model.ReplayGainMode
import com.helium.musicplayer.core.model.SearchResult
import com.helium.musicplayer.core.model.ServerConfig
import com.helium.musicplayer.core.model.ThemeMode
import com.helium.musicplayer.core.model.Track
import com.helium.musicplayer.core.model.SourceType
import com.helium.musicplayer.data.AppPreferences
import com.helium.musicplayer.data.LibraryRepository
import com.helium.musicplayer.data.NetworkQualityMonitor
import com.helium.musicplayer.data.OfflineDownloadManager
import com.helium.musicplayer.data.ServerConfigStore
import com.helium.musicplayer.data.db.OfflineTrackEntity
import com.helium.musicplayer.player.AudioCacheManager
import com.helium.musicplayer.player.PlaybackController
import com.helium.musicplayer.source.local.LocalMusicSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChangedBy
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class LibraryTab(val label: String) {
    TRACKS("歌曲"),
    ALBUMS("专辑"),
    ARTISTS("歌手"),
    PLAYLISTS("歌单"),
    STARRED("收藏")
}

private const val MIN_PULL_REFRESH_MS = 800L

data class LibraryUiState(
    val selectedTab: LibraryTab = LibraryTab.TRACKS,
    val albumListType: AlbumListType = AlbumListType.RECENT,
    val tracks: List<Track> = emptyList(),
    val albums: List<Album> = emptyList(),
    val artists: List<Artist> = emptyList(),
    val playlists: List<Playlist> = emptyList(),
    val starredTracks: List<Track> = emptyList(),
    val starredAlbums: List<Album> = emptyList(),
    val starredArtists: List<Artist> = emptyList(),
    val totalTrackCount: Int = 0,
    val totalAlbumCount: Int = 0,
    val totalArtistCount: Int = 0,
    val totalPlaylistCount: Int = 0,
    val isLoading: Boolean = false,
    val isRefreshing: Boolean = false,
    val isLoadingMoreTracks: Boolean = false,
    val isLoadingMoreAlbums: Boolean = false,
    val hasMoreTracks: Boolean = false,
    val hasMoreAlbums: Boolean = false,
    val tracksOffset: Int = 0,
    val albumsOffset: Int = 0,
    val trackTotalsBySource: Map<String, Int> = emptyMap(),
    val trackOffsetsBySource: Map<String, Int> = emptyMap(),
    val albumOffsetsBySource: Map<String, Int> = emptyMap(),
    val errors: List<String> = emptyList()
) {
    val displayTrackCount: Int get() = maxOf(totalTrackCount, tracks.size)
    val displayAlbumCount: Int get() = maxOf(totalAlbumCount, albums.size)
    val displayArtistCount: Int get() = maxOf(totalArtistCount, artists.size)
    val displayPlaylistCount: Int get() = maxOf(totalPlaylistCount, playlists.size)
}

data class SearchUiState(
    val query: String = "",
    val result: SearchResult = SearchResult(),
    val isSearching: Boolean = false
)

data class AlbumDetailUiState(
    val album: Album? = null,
    val tracks: List<Track> = emptyList(),
    val isLoading: Boolean = false,
    val error: String? = null
)

data class ArtistDetailUiState(
    val artist: Artist? = null,
    val albums: List<Album> = emptyList(),
    val selectedAlbum: Album? = null,
    val albumTracks: List<Track> = emptyList(),
    val loadingSongs: Boolean = false,
    val enrichment: com.helium.musicplayer.core.model.ArtistEnrichment? = null,
    val isLoadingEnrichment: Boolean = false,
    val isLoading: Boolean = false,
    val error: String? = null
)

data class PlaylistDetailUiState(
    val cached: Set<String> = emptySet(),
    val unavailable: Set<String> = emptySet(),
    val playlist: Playlist? = null,
    val tracks: List<Track> = emptyList(),
    val isLoading: Boolean = false,
    val canEdit: Boolean = false,
    val error: String? = null
)

data class UpdateUiState(
    val isChecking: Boolean = false,
    val updateInfo: com.helium.musicplayer.update.UpdateInfo? = null,
    val showDialog: Boolean = false,
    val isDownloading: Boolean = false,
    val downloadProgress: Float = 0f,
    val statusText: String? = null
)

data class AiPlaylistUiState(
    val isGenerating: Boolean = false,
    val isSavingToServer: Boolean = false,
    val candidatePoolSizeHint: Int = 0,
    val playlist: com.helium.musicplayer.data.ai.AiGeneratedPlaylist? = null,
    val error: String? = null,
    val savedBanner: String? = null
)

data class AiInsightUiState(
    val isGenerating: Boolean = false,
    val insight: com.helium.musicplayer.data.ai.AiListeningInsight? = null,
    val error: String? = null
)

class HeliumViewModel(
    private val collections: CollectionDao,
    private val configStore: ServerConfigStore,
    private val localSource: LocalMusicSource,
    private val libraryRepository: LibraryRepository,
    val playbackController: PlaybackController,
    private val offlineDownloadManager: OfflineDownloadManager,
    private val audioCacheManager: AudioCacheManager,
    private val networkMonitor: NetworkQualityMonitor,
    val updateChecker: com.helium.musicplayer.update.GitHubUpdateChecker,
    private val deepSeekService: com.helium.musicplayer.data.ai.DeepSeekService,
    private val metadataEnrichmentService: com.helium.musicplayer.data.metadata.MetadataEnrichmentService,
    private val httpClient: okhttp3.OkHttpClient,
    private val cacheDao: com.helium.musicplayer.data.db.LibraryCacheDao,
    private val getCoverCacheBytes: () -> Long,
    private val clearCoverCacheAction: () -> Unit
) : ViewModel() {

    val preferences: StateFlow<AppPreferences> = configStore.preferencesFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = AppPreferences()
    )

    val playbackState: StateFlow<PlaybackUiState> = playbackController.state

    val offlineTracks: StateFlow<List<OfflineTrackEntity>> = offlineDownloadManager.offlineTracksFlow
        .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    val activeDownloads: StateFlow<Map<String, Float>> = offlineDownloadManager.activeDownloads

    val deviceRows = collections.observe().stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    private val deviceLists = deviceRows.map { rows -> rows.map { it.playlist() } }.flowOn(Dispatchers.Default)
    val allLists = combine(deviceLists, cacheDao.observePlaylists(), preferences) { local, cached, prefs ->
        val ids = prefs.servers.filter { it.enabled }.map { it.id }
        local + cached.filter { it.sourceId in ids }.map { it.toDomain() }
    }.flowOn(Dispatchers.Default).stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    private val _libraryState = MutableStateFlow(LibraryUiState())
    private val covers = cacheDao.observeTrackCovers()
        .map { rows -> rows.associate { it.trackId to it.coverUrl } }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyMap())

    private fun List<Track>.withCovers(urls: Map<String, String>): List<Track> =
        if (urls.isEmpty()) this else map { song -> urls[song.id]?.let(song::withCover) ?: song }

    val libraryState = combine(_libraryState, covers, allLists, preferences) { state, urls, lists, prefs ->
        state.copy(playlists = lists.filter { prefs.selectedSourceFilter == "all" || it.sourceId == prefs.selectedSourceFilter },
            tracks = state.tracks.withCovers(urls), starredTracks = state.starredTracks.withCovers(urls))
    }.flowOn(Dispatchers.Default).stateIn(viewModelScope, SharingStarted.Eagerly, LibraryUiState())

    private val _statsWindowDays = MutableStateFlow(7)
    val recentPlayHistory: StateFlow<List<com.helium.musicplayer.data.db.PlayHistoryEntity>> =
        cacheDao.observeRecentPlayHistory(2000)
            .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    val allPlayHistory: StateFlow<List<com.helium.musicplayer.data.db.PlayHistoryEntity>> =
        cacheDao.observeAllPlayHistory()
            .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    val recentPlaySources: StateFlow<List<com.helium.musicplayer.data.db.RecentPlaySourceEntity>> =
        cacheDao.observeRecentPlaySources(60)
            .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    private val _serverHealthMap = MutableStateFlow<Map<String, com.helium.musicplayer.core.model.ServerHealthInfo>>(emptyMap())
    val serverHealthMap: StateFlow<Map<String, com.helium.musicplayer.core.model.ServerHealthInfo>> =
        _serverHealthMap.asStateFlow()

    private val _cachedTrackIds = MutableStateFlow<Set<String>>(emptySet())
    val cachedTrackIds: StateFlow<Set<String>> = _cachedTrackIds.asStateFlow()

    private val _activeMixKind = MutableStateFlow<com.helium.musicplayer.data.MixKind?>(null)
    val activeMixKind: StateFlow<com.helium.musicplayer.data.MixKind?> = _activeMixKind.asStateFlow()

    private var latencyProbeJob: Job? = null

    val homeDashboardState: StateFlow<com.helium.musicplayer.ui.screens.HomeDashboardUiState> =
        kotlinx.coroutines.flow.combine(
            libraryState,
            recentPlayHistory,
            _statsWindowDays
        ) { lib, history, windowDays ->
            val buckets = com.helium.musicplayer.data.ListeningStatsEngine.computeRediscoveryBuckets(
                tracks = lib.tracks,
                history = history
            )
            val stats = com.helium.musicplayer.data.ListeningStatsEngine.computeStats(
                history = history,
                starredCount = lib.starredTracks.size,
                windowDays = windowDays
            )
            val recentShortcuts = com.helium.musicplayer.data.ListeningStatsEngine.buildRecentShortcuts(
                history = history,
                artists = lib.artists,
                albums = lib.albums,
                playlists = lib.playlists,
                buckets = buckets
            )
            com.helium.musicplayer.ui.screens.HomeDashboardUiState(
                buckets = buckets,
                stats = stats,
                recentShortcuts = recentShortcuts,
                arrivals = com.helium.musicplayer.data.groupArrivals(lib.tracks, lib.albums),
                statsWindowDays = windowDays
            )
        }.flowOn(Dispatchers.Default).stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = com.helium.musicplayer.ui.screens.HomeDashboardUiState()
        )

    private val _searchState = MutableStateFlow(SearchUiState())
    val searchState = combine(_searchState, covers) { state, urls ->
        state.copy(result = state.result.copy(tracks = state.result.tracks.withCovers(urls)))
    }.flowOn(Dispatchers.Default).stateIn(viewModelScope, SharingStarted.Eagerly, SearchUiState())

    val downloadTasks: StateFlow<Map<String, com.helium.musicplayer.data.OfflineDownloadTask>> =
        offlineDownloadManager.downloadTasks

    val networkStatus: StateFlow<com.helium.musicplayer.data.NetworkStatus> =
        networkMonitor.networkStatusFlow

    private val _albumDetail = MutableStateFlow(AlbumDetailUiState())
    val albumDetail = combine(_albumDetail, covers) { state, urls ->
        state.copy(tracks = state.tracks.withCovers(urls))
    }.flowOn(Dispatchers.Default).stateIn(viewModelScope, SharingStarted.Eagerly, AlbumDetailUiState())

    private val _artistDetail = MutableStateFlow(ArtistDetailUiState())
    val artistDetail = combine(_artistDetail, covers) { state, urls ->
        state.copy(albumTracks = state.albumTracks.withCovers(urls))
    }.flowOn(Dispatchers.Default).stateIn(viewModelScope, SharingStarted.Eagerly, ArtistDetailUiState())

    private val _playlistDetail = MutableStateFlow(PlaylistDetailUiState())
    val playlistDetail = combine(_playlistDetail, covers) { state, urls ->
        state.copy(tracks = state.tracks.withCovers(urls))
    }.flowOn(Dispatchers.Default).stateIn(viewModelScope, SharingStarted.Eagerly, PlaylistDetailUiState())

    private val _streamCacheSizeBytes = MutableStateFlow(0L)
    val streamCacheSizeBytes: StateFlow<Long> = _streamCacheSizeBytes.asStateFlow()

    private val _coverCacheSizeBytes = MutableStateFlow(0L)
    val coverCacheSizeBytes: StateFlow<Long> = _coverCacheSizeBytes.asStateFlow()

    private val _updateState = MutableStateFlow(UpdateUiState())
    val updateState: StateFlow<UpdateUiState> = _updateState.asStateFlow()

    private val _aiPlaylistState = MutableStateFlow(AiPlaylistUiState())
    val aiPlaylistState: StateFlow<AiPlaylistUiState> = _aiPlaylistState.asStateFlow()

    private val _aiInsightState = MutableStateFlow(AiInsightUiState())
    val aiInsightState: StateFlow<AiInsightUiState> = _aiInsightState.asStateFlow()

    private val allArtistMetadataEntities = cacheDao.observeAllArtistMetadata()
        .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    /**
     * Reactive map of lowercase artist name -> best available avatar URL.
     * Priority (highest wins):
     * 1) Manual user override (`sourceName == "手动替换"`),
     * 2) Artist's own server coverArtUrl (never overwritten by auto-fetched Deezer/Wiki photos!),
     * 3) Auto-enriched Room portrait (only when artist has no built-in cover),
     * 4) Artist's album cover fallback -> track cover fallback.
     */
    val artistAvatarMap: StateFlow<Map<String, String>> =
        kotlinx.coroutines.flow.combine(_libraryState, allArtistMetadataEntities) { lib, enrichedList ->
            val map = LinkedHashMap<String, String>()
            // 1. Track covers (lowest)
            lib.tracks.forEach { track ->
                val url = track.coverArtUrl?.takeIf { it.isNotBlank() } ?: return@forEach
                val key = track.artist.trim().lowercase()
                if (key.isNotBlank()) map.putIfAbsent(key, url)
            }
            // 2. Album covers
            lib.albums.forEach { album ->
                val url = album.coverArtUrl?.takeIf { it.isNotBlank() } ?: return@forEach
                val key = album.artist.trim().lowercase()
                if (key.isNotBlank()) map[key] = url
            }
            // 3. Auto-enriched portraits (only apply before artist's own server cover)
            enrichedList.forEach { entity ->
                if (entity.sourceName == com.helium.musicplayer.data.metadata.MetadataEnrichmentService.MANUAL_SOURCE_NAME) {
                    return@forEach
                }
                val url = entity.avatarUrl?.takeIf { it.isNotBlank() } ?: return@forEach
                map[entity.artistKey] = url
            }
            // 4. Artist's own built-in coverArtUrl (always beats auto-enriched network avatars)
            lib.artists.forEach { artist ->
                val url = artist.coverArtUrl?.takeIf { it.isNotBlank() } ?: return@forEach
                val key = artist.name.trim().lowercase()
                if (key.isNotBlank()) map[key] = url
            }
            // 5. Explicit manual user override (highest priority)
            enrichedList.forEach { entity ->
                if (entity.sourceName != com.helium.musicplayer.data.metadata.MetadataEnrichmentService.MANUAL_SOURCE_NAME) {
                    return@forEach
                }
                val url = entity.avatarUrl?.takeIf { it.isNotBlank() } ?: return@forEach
                map[entity.artistKey] = url
            }
            map
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyMap())

    private val requestedArtistAvatarKeys = java.util.concurrent.ConcurrentHashMap.newKeySet<String>()
    private val artistAvatarSemaphore = kotlinx.coroutines.sync.Semaphore(permits = 3)

    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

    private var libraryJob: Job? = null
    private var loadMoreTracksJob: Job? = null
    private var loadMoreAlbumsJob: Job? = null
    private var albumDetailJob: Job? = null
    private var artistDetailJob: Job? = null
    private var artistEnrichJob: Job? = null
    private var playlistDetailJob: Job? = null
    private var libraryLoadGeneration: Long = 0L
    private var lastLoadedSourceFilter: String? = null
    private var searchJob: Job? = null
    private var bannerJob: Job? = null
    private var aiPlaylistJob: Job? = null

    init {
        playbackController.connect()
        refreshCacheSize()
        // Respect user's autoCheckUpdates toggle on startup and sync Wi-Fi-only offline flag
        viewModelScope.launch {
            var checkedOnce = false
            configStore.preferencesFlow.collect { prefs ->
                offlineDownloadManager.wifiOnlyEnabled = prefs.offlineWifiOnly
                if (!checkedOnce) {
                    checkedOnce = true
                    if (prefs.autoCheckUpdates) {
                        checkForUpdates(manual = false)
                    }
                }
            }
        }
        viewModelScope.launch {
            configStore.preferencesFlow
                .distinctUntilChangedBy { it.streamCacheLimitMb }
                .collectLatest { prefs ->
                    audioCacheManager.updateCacheLimitMb(prefs.streamCacheLimitMb)
                    refreshCacheSize()
                }
        }
        // Automatically refresh remote queue stream URLs when network switches (Wi-Fi <-> Cellular / LAN <-> WAN)
        viewModelScope.launch {
            var initialGen = networkMonitor.networkStatusFlow.value.generation
            networkMonitor.networkStatusFlow.collect { status ->
                if (status.generation != initialGen) {
                    initialGen = status.generation
                    if (status.isOnline) {
                        playbackController.refreshStreamUrls { track ->
                            libraryRepository.resolveRefreshedStreamUrl(track)
                        }
                    }
                }
            }
        }
        viewModelScope.launch {
            configStore.preferencesFlow
                .distinctUntilChangedBy {
                    listOf(
                        it.servers,
                        it.localEnabled,
                        it.selectedSourceFilter,
                        it.offlineModeEnabled,
                        it.localScanMode,
                        it.localIncludedFolders,
                        it.localExcludedFolders,
                        it.localMinDurationSec
                    )
                }
                .collectLatest { prefs ->
                    localSource.updateScanConfig(
                        com.helium.musicplayer.source.local.LocalScanConfig(
                            mode = prefs.localScanMode,
                            includedFolders = prefs.localIncludedFolders,
                            excludedFolders = prefs.localExcludedFolders,
                            minDurationSec = prefs.localMinDurationSec
                        )
                    )
                    loadLibrary(prefs, _libraryState.value.albumListType)
                }
        }
    }

    fun setStatsWindowDays(days: Int) {
        _statsWindowDays.value = if (days == 30) 30 else 7
    }

    fun playMix(kind: com.helium.musicplayer.data.MixKind) {
        cancelMix()
        val lib = _libraryState.value
        val mixTracks = com.helium.musicplayer.data.ListeningStatsEngine.sampleMix(
            kind = kind,
            tracks = lib.tracks,
            starredTracks = lib.starredTracks,
            history = recentPlayHistory.value
        )
        if (mixTracks.isEmpty()) {
            showBanner("当前曲库暂无可采样的歌曲")
        } else {
            _activeMixKind.value = kind
            playbackController.playQueue(mixTracks, 0, privateRoam = kind == com.helium.musicplayer.data.MixKind.RANDOM_ROAM)
            recordRecentSource(
                sourceKey = "mix:${kind.name}",
                kind = com.helium.musicplayer.core.model.RecentSourceKind.MIX,
                targetId = kind.name,
                title = kind.title,
                subtitle = kind.subtitle,
                coverArtUrl = mixTracks.firstOrNull()?.coverArtUrl,
                coverArtKey = mixTracks.firstOrNull()?.let { t -> t.coverArtKey?.let { "cover:${t.sourceId}:$it" } }
            )
            showBanner("已重新采样「${kind.title}」(${mixTracks.size} 首)")
        }
    }

    /**
     * Feature #8: Start an instant mix seeded from a specific track ("以这首开混音").
     */
    private var mixJob: Job? = null
    private data class MixCache(val source: String, val pool: List<Track>, val at: Long, val songs: List<Track>)
    private var lastMix: MixCache? = null
    private val pendingMix = MutableStateFlow<String?>(null)
    val mixStatus = pendingMix.asStateFlow()

    fun cancelMix() {
        mixJob?.cancel()
        mixJob = null
        pendingMix.value = null
    }

    fun startMixFromTrack(seedTrack: Track) = generateMix(seedTrack, null)
    fun startMixFromArtist(artistName: String) {
        if (artistName.isNotBlank()) generateMix(null, artistName.trim())
    }

    private fun generateMix(track: Track?, artist: String?) {
        if (mixJob?.isActive == true) return
        val pool = _libraryState.value.tracks
        val offline = preferences.value.offlineModeEnabled
        val revision = playbackController.queueRevision
        val original = playbackState.value.currentTrack?.id
        val name = artist ?: track?.title ?: return
        val job = viewModelScope.launch(start = kotlinx.coroutines.CoroutineStart.LAZY) {
            try {
                val seeds = if (track != null) listOf(track) else withContext(Dispatchers.Default) {
                    pool.filter { it.artist.equals(artist, true) }.shuffled()
                }
                val seed = seeds.firstOrNull() ?: return@launch showBanner("当前曲库没有可用的歌手曲目")
                val exclude = seeds.map { it.id }.toSet()
                val count = if (artist == null) 25 else 10
                val local = async(Dispatchers.Default) {
                    libraryRepository.getSimilarTracks(seed, pool, exclude, count, true)
                }
                val cacheKey = if (artist == null) "track:${seed.id}" else "artist:${seed.sourceId}:$artist"
                val hit = lastMix?.takeIf { !offline && it.source == cacheKey && it.pool === pool &&
                    android.os.SystemClock.elapsedRealtime() - it.at < 120000L }
                val remote = if (offline || hit != null) null else viewModelScope.async(Dispatchers.IO) {
                    libraryRepository.getSimilarTracks(seed, emptyList(), exclude, count, false)
                }
                val suggestions = try {
                    if (remote == null) hit?.songs.orEmpty().shuffled() else kotlinx.coroutines.withTimeoutOrNull(3000) {
                        runCatching { remote.await() }.getOrNull()
                    }.orEmpty()
                } finally { remote?.cancel() }
                val similar = (suggestions + local.await()).distinctBy { it.id }.take(count)
                coroutineContext.ensureActive()
                if (revision != playbackController.queueRevision || original != playbackState.value.currentTrack?.id ||
                    offline != preferences.value.offlineModeEnabled) return@launch
                if (hit == null && suggestions.isNotEmpty()) lastMix = MixCache(cacheKey,pool,android.os.SystemClock.elapsedRealtime(),suggestions)
                val queue = (seeds.take(20) + similar).distinctBy { it.id }
                if (queue.size < 2) return@launch showBanner("没有找到可搭配的歌曲，已保留当前队列")
                _activeMixKind.value = null
                playbackController.playQueue(queue, preserveCurrent = track != null)
                val id = artist ?: seed.id
                recordRecentSource(if (artist == null) "mix_track:$id" else "mix_artist:$id",
                    com.helium.musicplayer.core.model.RecentSourceKind.MIX, id, "$name 混音", "${queue.size} 首",
                    artist?.let { artistAvatarMap.value[it.lowercase()] } ?: seed.coverArtUrl, seed.coverArtKey?.let { "cover:${seed.sourceId}:$it" })
                showBanner("已开启「$name」混音 · ${queue.size} 首")
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                showBanner("生成混音失败，请重试")
            } finally {
                if (mixJob === coroutineContext[Job]) pendingMix.value = null
            }
        }
        mixJob = job
        pendingMix.value = name
        job.start()
    }

    fun recordRecentSource(
        sourceKey: String,
        kind: com.helium.musicplayer.core.model.RecentSourceKind,
        targetId: String,
        title: String,
        subtitle: String,
        coverArtUrl: String? = null,
        coverArtKey: String? = null
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                cacheDao.upsertRecentPlaySource(
                    com.helium.musicplayer.data.db.RecentPlaySourceEntity(
                        sourceKey = sourceKey,
                        kind = kind.name,
                        targetId = targetId,
                        title = title,
                        subtitle = subtitle,
                        coverArtUrl = coverArtUrl,
                        coverArtKey = coverArtKey,
                        playedAtMs = System.currentTimeMillis()
                    )
                )
            }
        }
    }

    fun recordAlbumPlayed(album: Album) {
        recordRecentSource(
            sourceKey = "al:${album.id}",
            kind = com.helium.musicplayer.core.model.RecentSourceKind.ALBUM,
            targetId = album.id,
            title = album.title,
            subtitle = "${album.songCount.coerceAtLeast(1)} 首",
            coverArtUrl = album.coverArtUrl,
            coverArtKey = album.coverArtKey?.let { "cover:${album.sourceId}:$it" }
        )
    }

    fun recordPlaylistPlayed(playlist: Playlist) {
        recordRecentSource(
            sourceKey = "pl:${playlist.id}",
            kind = com.helium.musicplayer.core.model.RecentSourceKind.PLAYLIST,
            targetId = playlist.id,
            title = playlist.name,
            subtitle = "${playlist.songCount} 首",
            coverArtUrl = playlist.coverArtUrl,
            coverArtKey = playlist.coverArtKey?.let { "cover:${playlist.sourceId}:$it" }
        )
    }

    fun recordArtistPlayed(artist: Artist, trackCountHint: Int = 0) {
        recordRecentSource(
            sourceKey = "ar:${artist.id}",
            kind = com.helium.musicplayer.core.model.RecentSourceKind.ARTIST,
            targetId = artist.id,
            title = artist.name,
            subtitle = if (trackCountHint > 0) "歌手 · $trackCountHint 首" else "歌手 · ${artist.albumCount} 张专辑",
            coverArtUrl = artistAvatarMap.value[artist.name.trim().lowercase()] ?: artist.coverArtUrl,
            coverArtKey = artist.coverArtKey?.let { "cover:${artist.sourceId}:$it" }
        )
    }

    fun recordRediscoveryPlayed(bucketKey: String, title: String, count: Int) {
        recordRecentSource(
            sourceKey = "sb:$bucketKey",
            kind = com.helium.musicplayer.core.model.RecentSourceKind.REDISCOVERY,
            targetId = bucketKey,
            title = title,
            subtitle = "$count 首"
        )
    }

    fun recordFavoritesPlayed(count: Int, coverUrl: String? = null) {
        recordRecentSource(
            sourceKey = "fav:all",
            kind = com.helium.musicplayer.core.model.RecentSourceKind.FAVORITES,
            targetId = "all",
            title = "我的收藏",
            subtitle = "$count 首",
            coverArtUrl = coverUrl
        )
    }

    fun probeServerLatencies() {
        val prefs = preferences.value
        if (prefs.offlineModeEnabled) return
        val enabled = prefs.servers.filter { it.enabled && it.type != com.helium.musicplayer.core.model.SourceType.GOOGLE_DRIVE }
        if (enabled.isEmpty()) return
        latencyProbeJob?.cancel()
        latencyProbeJob = viewModelScope.launch(Dispatchers.IO) {
            enabled.forEach { srv ->
                launch {
                    val startNs = System.nanoTime()
                    val res = libraryRepository.testServerConfig(srv)
                    val elapsedMs = ((System.nanoTime() - startNs) / 1_000_000L).coerceAtLeast(1L)
                    val info = com.helium.musicplayer.core.model.ServerHealthInfo(
                        serverId = srv.id,
                        latencyMs = if (res.isSuccess) elapsedMs else null,
                        isReachable = res.isSuccess,
                        lastCheckedMs = System.currentTimeMillis(),
                        errorSummary = res.exceptionOrNull()?.message
                    )
                    _serverHealthMap.update { it + (srv.id to info) }
                }
            }
        }
    }

    fun showBanner(message: String) {
        bannerJob?.cancel()
        _statusBanner.value = message
        bannerJob = viewModelScope.launch {
            delay(2600L)
            _statusBanner.value = null
        }
    }

    fun selectLibraryTab(tab: LibraryTab) {
        _libraryState.update { it.copy(selectedTab = tab) }
    }

    fun selectAlbumListType(type: AlbumListType) {
        _libraryState.update { it.copy(albumListType = type) }
        loadLibrary(preferences.value, type)
    }

    fun selectSourceFilter(sourceId: String) {
        // Browsing a source never changes a mixed playback queue.
        viewModelScope.launch {
            configStore.setSelectedSourceFilter(sourceId)
        }
    }

    fun refreshLibrary(clearLocalCache: Boolean = true, userInitiated: Boolean = false) {
        if (clearLocalCache) {
            localSource.clearCache()
            networkMonitor.clearLanCache()
        }
        refreshCacheSize()
        loadLibrary(preferences.value, _libraryState.value.albumListType, isUserRefresh = userInitiated)
    }

    private fun loadLibrary(
        prefs: AppPreferences,
        albumListType: AlbumListType,
        isUserRefresh: Boolean = false
    ) {
        libraryJob?.cancel()
        loadMoreTracksJob?.cancel()
        loadMoreAlbumsJob?.cancel()
        val generation = ++libraryLoadGeneration
        val refreshStartNanos = System.nanoTime()
        _libraryState.update {
            it.copy(
                isRefreshing = isUserRefresh,
                hasMoreTracks = false,
                isLoadingMoreTracks = false,
                trackOffsetsBySource = emptyMap()
            )
        }
        val sourceChanged = lastLoadedSourceFilter != null && lastLoadedSourceFilter != prefs.selectedSourceFilter
        lastLoadedSourceFilter = prefs.selectedSourceFilter

        libraryJob = viewModelScope.launch {
            suspend fun finishRefreshIndicator() {
                if (!isUserRefresh) return
                val elapsedMs = (System.nanoTime() - refreshStartNanos) / 1_000_000L
                val remainingMs = MIN_PULL_REFRESH_MS - elapsedMs
                if (remainingMs > 0L) {
                    kotlinx.coroutines.delay(remainingMs)
                }
                if (generation == libraryLoadGeneration) {
                    _libraryState.update { it.copy(isRefreshing = false) }
                }
            }

            // Pure Offline Mode: zero remote requests, show only local + downloaded + stream-cached tracks
            if (prefs.offlineModeEnabled) {
                _libraryState.update {
                    it.copy(
                        isLoading = !isUserRefresh && it.tracks.isEmpty(),
                        isLoadingMoreTracks = false,
                        isLoadingMoreAlbums = false,
                        errors = emptyList()
                    )
                }
                val offlineSnap = kotlinx.coroutines.withContext(Dispatchers.IO) {
                    libraryRepository.loadOfflineOnlyLibrary(
                        servers = prefs.servers,
                        localEnabled = prefs.localEnabled,
                        sourceFilter = prefs.selectedSourceFilter,
                        isStreamCached = audioCacheManager::isComplete
                    )
                }
                if (generation != libraryLoadGeneration) return@launch
                _cachedTrackIds.value = offlineSnap.tracks.asSequence()
                    .filter { it.sourceType != SourceType.LOCAL && !it.isDownloadedOffline }
                    .mapTo(hashSetOf()) { it.id }
                playbackController.updateCatalogSnapshot(offlineSnap.tracks)
                _libraryState.update {
                    it.copy(
                        tracks = offlineSnap.tracks,
                        albums = offlineSnap.albums,
                        artists = offlineSnap.artists,
                        playlists = offlineSnap.playlists,
                        starredTracks = offlineSnap.starredTracks,
                        starredAlbums = offlineSnap.starredAlbums,
                        starredArtists = offlineSnap.starredArtists,
                        totalTrackCount = offlineSnap.totalTrackCount,
                        totalAlbumCount = offlineSnap.totalAlbumCount,
                        totalArtistCount = offlineSnap.totalArtistCount,
                        totalPlaylistCount = offlineSnap.totalPlaylistCount,
                        isLoading = false,
                        hasMoreTracks = false,
                        hasMoreAlbums = false,
                        errors = emptyList()
                    )
                }
                finishRefreshIndicator()
                return@launch
            }

            // When switching between sources (e.g. Navidrome A -> Navidrome B), immediately clear
            // previous source's lists & totals so old data never lingers while the new source loads.
            if (sourceChanged) {
                _libraryState.update {
                    it.copy(
                        tracks = emptyList(),
                        albums = emptyList(),
                        artists = emptyList(),
                        playlists = emptyList(),
                        starredTracks = emptyList(),
                        starredAlbums = emptyList(),
                        starredArtists = emptyList(),
                        totalTrackCount = 0,
                        totalAlbumCount = 0,
                        totalArtistCount = 0,
                        totalPlaylistCount = 0,
                        isLoading = true,
                        isLoadingMoreTracks = false,
                        isLoadingMoreAlbums = false,
                        hasMoreTracks = false,
                        hasMoreAlbums = false,
                        tracksOffset = 0,
                        albumsOffset = 0,
                        errors = emptyList()
                    )
                }
            }

            // 1. Instantly hydrate UI from Room cache for the active source filter
            val cached = libraryRepository.loadCachedLibrary(
                servers = prefs.servers,
                localEnabled = prefs.localEnabled,
                sourceFilter = prefs.selectedSourceFilter
            )
            if (generation != libraryLoadGeneration) return@launch
            if (cached != null && (sourceChanged || _libraryState.value.tracks.isEmpty())) {
                playbackController.updateCatalogSnapshot(cached.tracks)
                _libraryState.update {
                    it.copy(
                        tracks = cached.tracks,
                        albums = cached.albums,
                        artists = cached.artists,
                        playlists = cached.playlists,
                        starredTracks = cached.starredTracks,
                        starredAlbums = cached.starredAlbums,
                        starredArtists = cached.starredArtists,
                        totalTrackCount = if (sourceChanged) cached.totalTrackCount else maxOf(it.totalTrackCount, cached.totalTrackCount),
                        totalAlbumCount = if (sourceChanged) cached.totalAlbumCount else maxOf(it.totalAlbumCount, cached.totalAlbumCount),
                        totalArtistCount = if (sourceChanged) cached.totalArtistCount else maxOf(it.totalArtistCount, cached.totalArtistCount),
                        totalPlaylistCount = if (sourceChanged) cached.totalPlaylistCount else maxOf(it.totalPlaylistCount, cached.totalPlaylistCount),
                        isLoading = false
                    )
                }
            } else {
                _libraryState.update {
                    it.copy(
                        isLoading = cached == null && it.tracks.isEmpty(),
                        errors = emptyList()
                    )
                }
            }

            // 2. Refresh live from sources and update cache
            val snapshot = libraryRepository.loadLibrary(
                servers = prefs.servers,
                localEnabled = prefs.localEnabled,
                sourceFilter = prefs.selectedSourceFilter,
                albumListType = albumListType
            )
            if (generation != libraryLoadGeneration) return@launch
            val loadedTracks = snapshot.tracks.ifEmpty { cached?.tracks.orEmpty() }
            val loadedAlbums = snapshot.albums.ifEmpty { cached?.albums.orEmpty() }
            val loadedArtists = snapshot.artists.ifEmpty { cached?.artists.orEmpty() }
            val loadedPlaylists = snapshot.playlists.ifEmpty { cached?.playlists.orEmpty() }
            val loadedStarred = if (snapshot.starredTracks.isEmpty() && snapshot.errors.isNotEmpty()) {
                cached?.starredTracks.orEmpty()
            } else {
                snapshot.starredTracks
            }
            val loadedStarredAlbums = if (snapshot.starredAlbums.isEmpty() && snapshot.errors.isNotEmpty()) {
                cached?.starredAlbums.orEmpty()
            } else {
                snapshot.starredAlbums
            }
            val loadedStarredArtists = if (snapshot.starredArtists.isEmpty() && snapshot.errors.isNotEmpty()) {
                cached?.starredArtists.orEmpty()
            } else {
                snapshot.starredArtists
            }
            playbackController.updateCatalogSnapshot(loadedTracks)
            _libraryState.update {
                it.copy(
                    tracks = loadedTracks,
                    albums = loadedAlbums,
                    artists = loadedArtists,
                    playlists = loadedPlaylists,
                    starredTracks = loadedStarred,
                    starredAlbums = loadedStarredAlbums,
                    starredArtists = loadedStarredArtists,
                    totalTrackCount = maxOf(snapshot.totalTrackCount, loadedTracks.size),
                    totalAlbumCount = maxOf(snapshot.totalAlbumCount, loadedAlbums.size),
                    totalArtistCount = maxOf(snapshot.totalArtistCount, loadedArtists.size),
                    totalPlaylistCount = maxOf(snapshot.totalPlaylistCount, loadedPlaylists.size),
                    isLoading = false,
                    isLoadingMoreTracks = snapshot.hasMoreTracks,
                    isLoadingMoreAlbums = false,
                    hasMoreTracks = snapshot.hasMoreTracks,
                    hasMoreAlbums = snapshot.hasMoreAlbums,
                    tracksOffset = LibraryRepository.TRACK_PAGE_SIZE,
                    albumsOffset = LibraryRepository.ALBUM_PAGE_SIZE,
                    trackTotalsBySource = snapshot.trackTotalsBySource,
                    trackOffsetsBySource = snapshot.trackOffsetsBySource,
                    albumOffsetsBySource = snapshot.albumOffsetsBySource,
                    errors = snapshot.errors
                )
            }
            if (snapshot.errors.isEmpty()) {
                configStore.setLastLibrarySyncMs(System.currentTimeMillis())
            }
            if (isUserRefresh) {
                launch { finishRefreshIndicator() }
            }
            probeServerLatencies()
            refreshCacheSize()
            launch {
                for (playlist in loadedPlaylists + allLists.value.filter { it.onDevice }) {
                    if (playlist.id !in preferences.value.autoOfflinePlaylists) continue
                    val songs = readList(playlist).getOrNull() ?: continue
                    if (playlist.id in preferences.value.autoOfflinePlaylists) syncOfflinePlaylist(playlist, songs)
                }
            }
            if (snapshot.hasMoreTracks) fetchTrackPages(prefs, generation, automatic = true)
        }
    }

    fun loadMoreTracks() {
        val cur = _libraryState.value
        if (cur.isLoading || cur.isLoadingMoreTracks || !cur.hasMoreTracks) return
        val generation = libraryLoadGeneration
        _libraryState.update { it.copy(isLoadingMoreTracks = true) }
        loadMoreTracksJob = viewModelScope.launch {
            fetchTrackPages(preferences.value, generation, automatic = false)
        }
    }

    private suspend fun fetchTrackPages(prefs: AppPreferences, generation: Long, automatic: Boolean) {
        try {
            while (generation == libraryLoadGeneration) {
                val cur = _libraryState.value
                if (!cur.hasMoreTracks || cur.trackOffsetsBySource.isEmpty()) break
                val offsets = if (automatic) cur.trackOffsetsBySource.filterValues { it < 5000 }
                    else cur.trackOffsetsBySource
                if (offsets.isEmpty()) break
                val page = libraryRepository.loadMoreTracks(
                    servers = prefs.servers,
                    localEnabled = prefs.localEnabled,
                    sourceFilter = prefs.selectedSourceFilter,
                    offset = cur.tracksOffset,
                    offsetsBySource = offsets,
                    totalsBySource = cur.trackTotalsBySource,
                    loaded = cur.tracks
                )
                if (generation != libraryLoadGeneration) return
                val pending = (cur.trackOffsetsBySource - offsets.keys) + page.nextOffsetsBySource
                _libraryState.update { state ->
                    val merged = state.tracks + page.items
                    state.copy(
                        tracks = merged,
                        totalTrackCount = maxOf(state.totalTrackCount, merged.size),
                        hasMoreTracks = pending.isNotEmpty(),
                        tracksOffset = pending.values.minOrNull() ?: merged.size,
                        trackOffsetsBySource = pending
                    )
                }
                playbackController.updateCatalogSnapshot(_libraryState.value.tracks)
                if (page.errors.isNotEmpty()) {
                    showBanner(page.errors.first())
                    break
                }
                if (!automatic || page.items.isEmpty()) break
            }
        } finally {
            if (generation == libraryLoadGeneration) {
                _libraryState.update { it.copy(isLoadingMoreTracks = false) }
                refreshCacheSize()
            }
        }
    }

    fun loadMoreAlbums() {
        val cur = _libraryState.value
        if (cur.isLoadingMoreAlbums || !cur.hasMoreAlbums) return
        val generation = libraryLoadGeneration
        loadMoreAlbumsJob?.cancel()
        loadMoreAlbumsJob = viewModelScope.launch {
            _libraryState.update { it.copy(isLoadingMoreAlbums = true) }
            val prefs = preferences.value
            val pageResult = libraryRepository.loadMoreAlbums(
                servers = prefs.servers,
                localEnabled = prefs.localEnabled,
                sourceFilter = prefs.selectedSourceFilter,
                albumListType = cur.albumListType,
                offset = cur.albumsOffset,
                offsetsBySource = cur.albumOffsetsBySource
            )
            if (generation != libraryLoadGeneration) return@launch
            if (pageResult.items.isEmpty() && pageResult.errors.isNotEmpty()) {
                showBanner("加载更多专辑失败，可稍后重试：${pageResult.errors.first()}")
            }
            _libraryState.update { state ->
                val merged = (state.albums + pageResult.items).distinctBy { it.id }
                state.copy(
                    albums = merged,
                    totalAlbumCount = maxOf(state.totalAlbumCount, merged.size),
                    isLoadingMoreAlbums = false,
                    hasMoreAlbums = pageResult.hasMore,
                    albumsOffset = if (pageResult.items.isNotEmpty()) {
                        state.albumsOffset + LibraryRepository.ALBUM_PAGE_SIZE
                    } else state.albumsOffset,
                    albumOffsetsBySource = pageResult.nextOffsetsBySource
                )
            }
        }
    }

    fun openAlbum(album: Album) {
        albumDetailJob?.cancel()
        val resolvedStarred = album.isStarred || _libraryState.value.starredAlbums.any { it.id == album.id }
        val effectiveAlbum = if (album.isStarred == resolvedStarred) album else album.copy(isStarred = resolvedStarred)
        _albumDetail.value = AlbumDetailUiState(album = effectiveAlbum, isLoading = true)
        albumDetailJob = viewModelScope.launch {
            val res = libraryRepository.getAlbumTracks(album)
            val loaded = res.getOrDefault(emptyList()).ifEmpty {
                _libraryState.value.tracks.filter {
                    it.album.equals(album.title, ignoreCase = true) &&
                        (it.sourceId == album.sourceId || album.remoteId == album.title)
                }
            }
            _albumDetail.update { state ->
                if (state.album?.id != album.id) state
                else state.copy(
                    tracks = loaded,
                    isLoading = false,
                    error = if (loaded.isEmpty()) res.exceptionOrNull()?.message else null
                )
            }
        }
    }

    fun openAlbumForTrack(track: Track): Album {
        val albums = _libraryState.value.albums
        val matched = albums.firstOrNull {
            it.sourceId == track.sourceId && !track.albumId.isNullOrBlank() &&
                (it.remoteId == track.albumId || it.id == track.albumId)
        } ?: albums.firstOrNull {
            it.sourceId == track.sourceId && it.title.equals(track.album, ignoreCase = true)
        } ?: albums.firstOrNull {
            it.title.equals(track.album, ignoreCase = true)
        }
        val target = matched ?: Album(
            id = "${track.sourceId}:album:${track.albumId?.takeIf { it.isNotBlank() } ?: track.album}",
            sourceId = track.sourceId,
            sourceType = track.sourceType,
            sourceName = track.sourceName,
            remoteId = track.albumId?.takeIf { it.isNotBlank() } ?: track.album,
            title = track.album.ifBlank { "未知专辑" },
            artist = track.artist,
            artistId = track.artistId,
            year = track.year,
            coverArtUrl = track.coverArtUrl,
            coverArtKey = track.coverArtKey
        )
        openAlbum(target)
        return target
    }

    private var artistSongsJob: Job? = null

    fun selectArtistAlbum(album: Album?) {
        artistSongsJob?.cancel()
        _artistDetail.update {
            it.copy(selectedAlbum = album, albumTracks = emptyList(), loadingSongs = album != null, error = null)
        }
        if (album == null) return
        artistSongsJob = viewModelScope.launch {
            val result = libraryRepository.getAlbumTracks(album)
            _artistDetail.update { state ->
                if (state.selectedAlbum?.id != album.id) state
                else state.copy(albumTracks = result.getOrDefault(emptyList()),
                    loadingSongs = false, error = result.exceptionOrNull()?.message)
            }
        }
    }

    fun openArtist(artist: Artist) {
        artistSongsJob?.cancel()
        artistDetailJob?.cancel()
        artistEnrichJob?.cancel()
        val resolvedStarred = artist.isStarred || _libraryState.value.starredArtists.any { it.id == artist.id }
        val effectiveArtist = if (artist.isStarred == resolvedStarred) artist else artist.copy(isStarred = resolvedStarred)
        _artistDetail.value = ArtistDetailUiState(
            artist = effectiveArtist,
            isLoading = true,
            isLoadingEnrichment = preferences.value.metadataEnrichEnabled && preferences.value.enrichArtistInfoEnabled
        )
        artistDetailJob = viewModelScope.launch {
            val res = libraryRepository.getArtistAlbums(artist)
            val loaded = res.getOrDefault(emptyList()).ifEmpty {
                _libraryState.value.albums.filter {
                    it.sourceId == artist.sourceId && it.artist.equals(artist.name, ignoreCase = true)
                }
            }
            _artistDetail.update { state ->
                if (state.artist?.id != artist.id) state
                else state.copy(
                    albums = loaded.distinctBy { it.sourceId to it.remoteId.ifBlank { it.id } },
                    isLoading = false,
                    error = if (loaded.isEmpty()) res.exceptionOrNull()?.message else null
                )
            }
        }
        artistEnrichJob = viewModelScope.launch {
            val hasBuiltInCover = !artist.coverArtUrl.isNullOrBlank()
            val info = metadataEnrichmentService.fetchArtistInfo(
                artistName = artist.name,
                prefs = preferences.value,
                forceRefresh = false,
                skipAvatarFetch = hasBuiltInCover
            )
            _artistDetail.update { state ->
                if (state.artist?.id == artist.id) {
                    state.copy(enrichment = info, isLoadingEnrichment = false)
                } else state
            }
        }
    }

    fun openArtistForTrack(track: Track): Artist {
        val artists = _libraryState.value.artists
        val matched = artists.firstOrNull {
            it.sourceId == track.sourceId && !track.artistId.isNullOrBlank() &&
                (it.remoteId == track.artistId || it.id == track.artistId)
        } ?: artists.firstOrNull {
            it.sourceId == track.sourceId && it.name.equals(track.artist, ignoreCase = true)
        } ?: artists.firstOrNull {
            it.name.equals(track.artist, ignoreCase = true)
        }
        val target = matched ?: Artist(
            id = "${track.sourceId}:artist:${track.artistId?.takeIf { it.isNotBlank() } ?: track.artist}",
            sourceId = track.sourceId,
            sourceType = track.sourceType,
            sourceName = track.sourceName,
            remoteId = track.artistId?.takeIf { it.isNotBlank() } ?: track.artist,
            name = track.artist.ifBlank { "未知艺术家" },
            coverArtUrl = artistAvatarMap.value[track.artist.trim().lowercase()] ?: track.coverArtUrl,
            coverArtKey = track.coverArtKey
        )
        openArtist(target)
        return target
    }

    fun ensureArtistAvatarEnriched(artist: Artist) {
        // Never overwrite or hit the network for artists that already have their own cover image.
        if (!artist.coverArtUrl.isNullOrBlank()) return
        val prefs = preferences.value
        if (!prefs.metadataEnrichEnabled || !prefs.enrichArtistInfoEnabled || prefs.offlineModeEnabled) return
        val key = artist.name.trim().lowercase()
        if (key.isBlank() || key == "未知艺术家" || key == "unknown artist") return
        if (allArtistMetadataEntities.value.any { it.artistKey == key && !it.avatarUrl.isNullOrBlank() }) return
        if (!requestedArtistAvatarKeys.add(key)) return
        viewModelScope.launch(Dispatchers.IO) {
            artistAvatarSemaphore.acquire()
            try {
                metadataEnrichmentService.fetchArtistInfo(
                    artistName = artist.name,
                    prefs = prefs,
                    forceRefresh = false,
                    skipAvatarFetch = false
                )
            } finally {
                artistAvatarSemaphore.release()
            }
        }
    }

    fun refreshCurrentArtistInfo() {
        val artist = _artistDetail.value.artist ?: return
        val hasBuiltInCover = !artist.coverArtUrl.isNullOrBlank()
        viewModelScope.launch {
            _artistDetail.update { it.copy(isLoadingEnrichment = true) }
            val info = metadataEnrichmentService.fetchArtistInfo(
                artistName = artist.name,
                prefs = preferences.value,
                forceRefresh = true,
                skipAvatarFetch = hasBuiltInCover
            )
            _artistDetail.update { state ->
                if (state.artist?.id == artist.id) {
                    state.copy(enrichment = info, isLoadingEnrichment = false)
                } else state
            }
            showBanner(
                if (info != null) {
                    if (hasBuiltInCover) "已补全歌手简介（保留原有歌手封面）" else "已从公开接口补全歌手简介与头像"
                } else "暂未匹配到歌手公开资料"
            )
        }
    }

    suspend fun albumInfo(album: Album, refresh: Boolean) =
        metadataEnrichmentService.albumInfo(album, preferences.value.copy(offlineModeEnabled = disconnected()), refresh)

    suspend fun searchArtistAvatarCandidates(queryName: String): List<com.helium.musicplayer.data.metadata.CoverCandidate> {
        return metadataEnrichmentService.searchArtistAvatarCandidates(queryName, preferences.value)
    }

    fun applyManualArtistAvatar(artistName: String, avatarUrl: String, sourceLabel: String = "手动替换") {
        viewModelScope.launch {
            val updated = metadataEnrichmentService.saveManualArtistAvatar(artistName, avatarUrl)
            _artistDetail.update { state ->
                if (state.artist?.name.equals(artistName, ignoreCase = true)) {
                    state.copy(enrichment = updated)
                } else state
            }
            showBanner("已更换「$artistName」的头像（$sourceLabel）")
        }
    }

    fun resetArtistAvatar(artistName: String) {
        viewModelScope.launch {
            val updated = metadataEnrichmentService.clearArtistAvatar(artistName)
            _artistDetail.update { state ->
                if (state.artist?.name.equals(artistName, ignoreCase = true)) {
                    state.copy(enrichment = updated)
                } else state
            }
            showBanner("已恢复「$artistName」的默认封面")
        }
    }

    fun toggleAutoOffline(playlist: Playlist) {
        viewModelScope.launch {
            val enabled = playlist.id !in preferences.value.autoOfflinePlaylists
            configStore.setAutoOffline(playlist.id, enabled)
            if (enabled) syncOfflinePlaylist(playlist, playlistDetail.value.tracks)
            showBanner(if (enabled) "刷新曲库时自动补齐下载" else "已停止自动下载，保留已有文件")
        }
    }

    private suspend fun syncOfflinePlaylist(playlist: Playlist, tracks: List<Track>) {
        if (preferences.value.offlineModeEnabled || !networkMonitor.isOnline()) return
        val existing = offlineDownloadManager.getOfflinePathMap()
        val pending = tracks.distinctBy { it.id }.filter {
            it.sourceType != SourceType.LOCAL && it.id !in existing && it.streamUrl.isNotBlank() &&
                preferences.value.servers.any { cfg -> cfg.enabled && cfg.id == it.sourceId } &&
                offlineDownloadManager.downloadTasks.value[it.id] == null
        }
        if (pending.isNotEmpty()) downloadTracksBatch(pending, playlist.name)
    }

    private fun disconnected() = preferences.value.offlineModeEnabled || !networkMonitor.isOnline()

    private suspend fun readList(p: Playlist) = withContext(Dispatchers.IO) {
        runCatching {
            val raw = when {
                p.onDevice -> collections.get(p.id)?.tracks() ?: error("本地歌单已删除")
                disconnected() -> collections.get(p.id)?.tracks() ?: error("尚未缓存此歌单，联网后打开一次即可离线查看")
                else -> libraryRepository.getPlaylistTracks(p).getOrThrow().also { tracks ->
                    // A cache size limit must not prevent online playback.
                    try { collections.snapshot(p, tracks) } catch (_: IllegalArgumentException) { collections.remove(p.id) }
                }
            }
            val paths = offlineDownloadManager.getOfflinePathMap()
            val known = libraryState.value.tracks.associateBy { it.id }
            val missingIds = raw.filter { it.streamUrl.isBlank() && it.id !in known }.map { it.sourceId }.distinct()
            val restored = if (missingIds.isEmpty()) emptyMap() else cacheDao.getTracks(missingIds).associate { it.id to it.toDomain() }
            val offline = disconnected()
            val local = if (raw.any { it.sourceType == SourceType.LOCAL })
                runCatching { localSource.playlistIndex() }.getOrDefault(emptyMap()) else emptyMap()
            raw.map { saved ->
                if (saved.sourceType == SourceType.LOCAL) return@map local[saved.id] ?: saved.referenceOnly()
                val song = known[saved.id] ?: restored[saved.id] ?: saved
                val nav = libraryRepository.getSourceById(song.sourceId) as? com.helium.musicplayer.source.navidrome.NavidromeMusicSource
                val current = nav?.rebind(song) ?: song
                val playable = when {
                    paths[song.id] != null || !offline || nav == null -> current
                    audioCacheManager.isComplete(current) -> current
                    audioCacheManager.isComplete(song.copy(offlineFilePath = null)) -> song
                    saved.streamUrl.isNotEmpty() && audioCacheManager.isComplete(saved.copy(offlineFilePath = null)) -> saved
                    else -> current
                }
                playable.copy(offlineFilePath = paths[song.id])
            }
        }
    }

    fun openPlaylist(playlist: Playlist) {
        playlistDetailJob?.cancel()
        val editable = playlist.onDevice || (!disconnected() && libraryRepository.getSourceById(playlist.sourceId)?.supportsPlaylistWrite == true)
        _playlistDetail.value = PlaylistDetailUiState(playlist = playlist, isLoading = true, canEdit = editable)
        playlistDetailJob = viewModelScope.launch {
            val res = readList(playlist)
            val songs = res.getOrDefault(emptyList())
            val cached = withContext(Dispatchers.IO) {
                songs.filter { it.sourceType != SourceType.LOCAL && !it.isDownloadedOffline && audioCacheManager.isComplete(it) }
                    .map { it.id }.toSet()
            }
            val active = preferences.value.servers.filter { it.enabled }.map { it.id }
            val missing = songs.filter { it.streamUrl.isBlank() ||
                (it.sourceType != SourceType.LOCAL && it.sourceId !in active) }.map { it.id }.toSet()
            if (playlist.id in preferences.value.autoOfflinePlaylists) syncOfflinePlaylist(playlist, songs.filterNot { it.id in missing })
            _playlistDetail.value = PlaylistDetailUiState(cached, missing, playlist, songs, canEdit = editable, error = res.exceptionOrNull()?.message)
        }
    }

    fun getWritablePlaylistSources(): List<Pair<String, String>> = listOf(DEVICE to "本地歌单") +
        if (disconnected()) emptyList() else preferences.value.servers.filter {
            it.enabled && libraryRepository.getSourceById(it.id)?.supportsPlaylistWrite == true
        }.map { it.id to it.name.ifBlank { "Navidrome" } }

    fun createPlaylist(sourceId: String, name: String, songs: List<Track> = emptyList(), ai: Boolean = false) {
        if (name.isBlank()) return
        viewModelScope.launch {
            val tracks = songs.forDestination(sourceId)
            runCatching {
                require(tracks.isNotEmpty() || songs.isEmpty()) { "没有可保存的歌曲" }
                if (sourceId == DEVICE) withContext(Dispatchers.IO) { collections.create(name.trim(), tracks) }
                else {
                    check(!disconnected()) { "离线期间只能创建本地歌单" }
                    libraryRepository.createPlaylist(sourceId, name.trim(), tracks.map { it.remoteId }).getOrThrow()
                    refreshLists(sourceId)
                }
            }.onSuccess {
                val message = "已创建「$name」 · ${tracks.size} 首"
                if (ai) _aiPlaylistState.update { it.copy(savedBanner = message) }
                showBanner(message)
            }.onFailure { err ->
                if (ai) _aiPlaylistState.update { it.copy(error = err.message) }
                showBanner("创建失败：${err.message}")
            }
        }
    }

    fun refreshPlaylists() {
        if (disconnected()) return
        viewModelScope.launch {
            for (cfg in preferences.value.servers.filter { it.enabled }) refreshLists(cfg.id)
        }
    }

    private suspend fun refreshLists(id: String) {
        if (disconnected()) return
        val items = libraryRepository.getSourceById(id)?.getPlaylists()?.getOrNull() ?: return
        cacheDao.replacePlaylists(id, items.map { it.toCachedEntity() })
    }

    fun changeLocal(p: Playlist, change: (CollectionRow) -> CollectionRow) {
        viewModelScope.launch {
            runCatching {
                withContext(Dispatchers.IO) { collections.edit(p.id, change) }
                if (_playlistDetail.value.playlist?.id == p.id) collections.get(p.id)?.let { openPlaylist(it.playlist()) }
            }.onFailure { showBanner(it.message ?: "歌单保存失败") }
        }
    }

    fun swapLists(a: String, b: String) { viewModelScope.launch { collections.swap(a, b) } }

    fun addToLists(targets: List<Playlist>, tracks: List<Track>) {
        viewModelScope.launch {
            var added = 0
            var failed = 0
            for (p in targets) runCatching {
                if (p.onDevice) {
                    withContext(Dispatchers.IO) { collections.edit(p.id) { it.updated(it.tracks() + tracks) } }
                    val updated = collections.get(p.id)?.playlist() ?: return@runCatching
                    if (_playlistDetail.value.playlist?.id == p.id) openPlaylist(updated)
                    else if (p.id in preferences.value.autoOfflinePlaylists) syncOfflinePlaylist(updated, tracks)
                } else {
                    check(!disconnected() && tracks.all { it.sourceId == p.sourceId })
                    val existing = libraryRepository.getPlaylistTracks(p).getOrThrow()
                    val ids = existing.map { it.id }.toSet()
                    val fresh = tracks.filterNot { it.id in ids }.distinctBy { it.id }
                    if (fresh.isEmpty()) return@runCatching
                    check(!disconnected())
                    libraryRepository.addTracksToPlaylist(p, fresh).getOrThrow()
                    withContext(Dispatchers.IO) { collections.snapshot(p, existing + fresh) }
                    refreshLists(p.sourceId)
                    if (_playlistDetail.value.playlist?.id == p.id) openPlaylist(p)
                }
                added++
            }.onFailure { failed++ }
            showBanner("已更新 $added 个歌单" + if (failed > 0) " · $failed 个失败" else " · 重复歌曲已跳过")
        }
    }

    fun removeTrackFromPlaylist(playlist: Playlist, index: Int) {
        if (playlist.onDevice) {
            val id = playlistDetail.value.tracks.getOrNull(index)?.id ?: return
            return changeLocal(playlist) { it.updated(it.tracks().filterNot { t -> t.id == id }) }
        }
        if (disconnected()) return
        viewModelScope.launch {
            libraryRepository.removeTrackFromPlaylist(playlist, index).onSuccess {
                collections.remove(playlist.id)
                openPlaylist(playlist)
                refreshLists(playlist.sourceId)
            }.onFailure { showBanner("移除失败：${it.message}") }
        }
    }

    fun renamePlaylist(playlist: Playlist, newName: String) {
        if (newName.isBlank()) return
        if (playlist.onDevice) return changeLocal(playlist) { it.updated(it.tracks(), newName.trim()) }
        if (disconnected()) return
        viewModelScope.launch {
            libraryRepository.renamePlaylist(playlist, newName.trim()).onSuccess {
                _playlistDetail.update { it.copy(playlist = playlist.copy(name = newName.trim())) }
                refreshLists(playlist.sourceId)
            }.onFailure { showBanner("重命名失败：${it.message}") }
        }
    }

    fun deletePlaylist(playlist: Playlist, onDeleted: () -> Unit) {
        viewModelScope.launch {
            runCatching {
                if (!playlist.onDevice) {
                    check(!disconnected()) { "离线时不能删除服务器歌单" }
                    libraryRepository.deletePlaylist(playlist).getOrThrow()
                    refreshLists(playlist.sourceId)
                }
                collections.remove(playlist.id)
                configStore.setAutoOffline(playlist.id, false)
                onDeleted()
            }.onFailure { showBanner("删除失败：${it.message}") }
        }
    }

    fun downloadTrack(track: Track) {
        if (disconnected() || track.sourceType == SourceType.LOCAL) return
        showBanner("开始离线下载：${track.title}")
        offlineDownloadManager.enqueueDownload(track) {
            viewModelScope.launch {
                val map = offlineDownloadManager.getOfflinePathMap()
                val path = map[track.id]
                applyOfflinePathUpdate(track.id, path)
                if (path != null) showBanner("离线下载完成：${track.title}")
            }
        }
    }

    fun downloadTracksBatch(tracks: List<Track>, label: String) {
        if (tracks.isEmpty() || disconnected()) return
        showBanner("已加入离线下载队列：$label (${tracks.size} 首)")
        offlineDownloadManager.enqueueBatchDownload(tracks) {
            viewModelScope.launch {
                val map = offlineDownloadManager.getOfflinePathMap()
                tracks.forEach { t -> applyOfflinePathUpdate(t.id, map[t.id]) }
                val count = tracks.count { it.id in map }
                showBanner("离线下载 · $label 已完成 $count/${tracks.size}")
            }
        }
    }

    fun deleteOfflineTrack(trackId: String) {
        viewModelScope.launch {
            offlineDownloadManager.deleteDownload(trackId)
            applyOfflinePathUpdate(trackId, null)
            showBanner("已删除离线缓存文件")
        }
    }

    fun pauseOfflineTask(trackId: String) {
        offlineDownloadManager.pauseDownload(trackId)
    }

    fun resumeOrRetryOfflineTask(trackId: String) {
        offlineDownloadManager.resumeOrRetryDownload(trackId) {
            viewModelScope.launch {
                val map = offlineDownloadManager.getOfflinePathMap()
                applyOfflinePathUpdate(trackId, map[trackId])
            }
        }
    }

    fun retryAllFailedOfflineTasks() {
        offlineDownloadManager.retryAllFailedOrPaused {
            viewModelScope.launch {
                val map = offlineDownloadManager.getOfflinePathMap()
                map.forEach { (id, path) -> applyOfflinePathUpdate(id, path) }
                showBanner("离线下载任务已重试完成")
            }
        }
    }

    fun cancelOfflineTask(trackId: String) {
        offlineDownloadManager.cancelDownload(trackId)
    }

    fun setOfflineWifiOnly(enabled: Boolean) {
        offlineDownloadManager.wifiOnlyEnabled = enabled
        viewModelScope.launch {
            configStore.setOfflineWifiOnly(enabled)
            showBanner(if (enabled) "已开启仅 Wi-Fi 离线下载" else "已允许移动网络离线下载")
        }
    }

    fun setAutoCheckUpdates(enabled: Boolean) {
        viewModelScope.launch {
            configStore.setAutoCheckUpdates(enabled)
            showBanner(if (enabled) "已开启启动时自动检测更新" else "已关闭启动时自动检测更新")
        }
    }

    fun togglePinSearchQuery(query: String) {
        viewModelScope.launch { configStore.togglePinSearchQuery(query) }
    }

    fun clearAllOfflineDownloads() {
        viewModelScope.launch {
            offlineDownloadManager.clearAllDownloads()
            playbackController.clearAllOfflinePaths()
            _searchState.update { state ->
                state.copy(
                    result = state.result.copy(
                        tracks = state.result.tracks.map { it.copy(offlineFilePath = null) }
                    )
                )
            }
            refreshLibrary(clearLocalCache = false)
            showBanner("已清空全部离线下载")
        }
    }

    fun refreshCacheSize() {
        viewModelScope.launch(Dispatchers.IO) {
            _streamCacheSizeBytes.value = audioCacheManager.getCacheSizeBytes()
            _coverCacheSizeBytes.value = getCoverCacheBytes()
            val tracks = _libraryState.value.tracks
            val cached = tracks.asSequence()
                .filter { !it.isDownloadedOffline && it.sourceType != SourceType.LOCAL && audioCacheManager.isComplete(it) }
                .mapTo(hashSetOf()) { it.id }
            if (tracks === _libraryState.value.tracks) _cachedTrackIds.value = cached
        }
    }

    fun clearStreamCache() {
        viewModelScope.launch(Dispatchers.IO) {
            audioCacheManager.clearCache()
            _streamCacheSizeBytes.value = audioCacheManager.getCacheSizeBytes()
            _cachedTrackIds.value = emptySet()
            _playlistDetail.update { it.copy(cached = emptySet()) }
            showBanner("已清理流媒体播放缓存")
        }
    }

    fun clearCoverCache() {
        viewModelScope.launch(Dispatchers.IO) {
            clearCoverCacheAction()
            _coverCacheSizeBytes.value = getCoverCacheBytes()
            showBanner("已清理封面图片缓存")
        }
    }

    private fun applyOfflinePathUpdate(trackId: String, offlinePath: String?) {
        playbackController.updateTrackOfflinePath(trackId, offlinePath)
        _libraryState.update { state ->
            state.copy(
                tracks = state.tracks.map { if (it.id == trackId) it.copy(offlineFilePath = offlinePath) else it },
                starredTracks = state.starredTracks.map { if (it.id == trackId) it.copy(offlineFilePath = offlinePath) else it }
            )
        }
        _albumDetail.update { state ->
            state.copy(tracks = state.tracks.map { if (it.id == trackId) it.copy(offlineFilePath = offlinePath) else it })
        }
        _playlistDetail.update { state ->
            state.copy(tracks = state.tracks.map { if (it.id == trackId) it.copy(offlineFilePath = offlinePath) else it })
        }
        _searchState.update { state ->
            state.copy(
                result = state.result.copy(
                    tracks = state.result.tracks.map { if (it.id == trackId) it.copy(offlineFilePath = offlinePath) else it }
                )
            )
        }
    }

    fun updateSearchQuery(query: String) {
        _searchState.update { it.copy(query = query) }
        searchJob?.cancel()
        if (query.isBlank()) {
            _searchState.update { it.copy(result = SearchResult(), isSearching = false) }
            return
        }
        searchJob = viewModelScope.launch {
            val prefs = preferences.value
            val lib = libraryState.value
            // 1. Immediately display local + in-memory + Pinyin matches with zero wait
            val instant = libraryRepository.searchLocalInstant(
                query = query,
                inMemoryTracks = lib.tracks,
                inMemoryAlbums = lib.albums,
                inMemoryArtists = lib.artists,
                inMemoryPlaylists = lib.playlists
            )
            val isOfflineNow = prefs.offlineModeEnabled || !networkMonitor.isOnline()
            _searchState.update {
                it.copy(
                    result = instant,
                    isSearching = !isOfflineNow
                )
            }
            if (isOfflineNow) {
                if (instant.tracks.isNotEmpty() || instant.albums.isNotEmpty() || instant.artists.isNotEmpty() || instant.playlists.isNotEmpty()) {
                    configStore.recordSearchQuery(query)
                }
                return@launch
            }

            // 2. Debounce and merge remote server search results
            delay(200L)
            val result = libraryRepository.search(
                localResult = instant,
                query = query,
                servers = prefs.servers,
                localEnabled = prefs.localEnabled,
                sourceFilter = prefs.selectedSourceFilter,
                offlineModeEnabled = false,
                inMemoryTracks = lib.tracks,
                inMemoryAlbums = lib.albums,
                inMemoryArtists = lib.artists,
                inMemoryPlaylists = lib.playlists
            )
            _searchState.update { it.copy(result = result, isSearching = false) }
            if (result.tracks.isNotEmpty() || result.albums.isNotEmpty() || result.artists.isNotEmpty() || result.playlists.isNotEmpty()) {
                configStore.recordSearchQuery(query)
            }
        }
    }

    fun clearSearchState() {
        searchJob?.cancel()
        _searchState.value = SearchUiState()
    }

    fun removeSearchHistoryItem(query: String) {
        viewModelScope.launch { configStore.removeSearchQuery(query) }
    }

    fun clearSearchHistory() {
        viewModelScope.launch { configStore.clearSearchHistory() }
    }

    fun playTracks(tracks: List<Track>, startIndex: Int = 0) {
        cancelMix()
        _activeMixKind.value = null
        playbackController.playQueue(tracks, startIndex)
    }

    fun clearActiveMixState() {
        cancelMix()
        _activeMixKind.value = null
    }

    fun playNext(track: Track) {
        playbackController.playNext(track)
        showBanner("下一首播放：${track.title}")
    }

    fun playNextBatch(tracks: List<Track>) {
        if (tracks.isEmpty()) return
        playbackController.playNextBatch(tracks)
        showBanner("已将 ${tracks.size} 首加入下一首播放")
    }

    fun addToQueue(track: Track) {
        playbackController.addToQueue(track)
        showBanner("已加入播放队列：${track.title}")
    }

    fun addTracksToQueueBatch(tracks: List<Track>) {
        if (tracks.isEmpty()) return
        playbackController.addTracksToQueue(tracks)
        showBanner("已将 ${tracks.size} 首加入播放队列")
    }

    fun toggleStarred(track: Track) {
        val prevStarred = track.isStarred
        val nextStarred = !prevStarred
        fun applyTrackStarState(starred: Boolean) {
            playbackController.updateTrackStarred(track.id, starred)
            _libraryState.update { state ->
                val updatedTracks = state.tracks.map {
                    if (it.id == track.id) it.copy(isStarred = starred) else it
                }
                val updatedStarred = if (starred) {
                    (listOf(track.copy(isStarred = true)) + state.starredTracks).distinctBy { it.id }
                } else {
                    state.starredTracks.filterNot { it.id == track.id }
                }
                state.copy(tracks = updatedTracks, starredTracks = updatedStarred)
            }
            _albumDetail.update { state ->
                state.copy(tracks = state.tracks.map { if (it.id == track.id) it.copy(isStarred = starred) else it })
            }
            _playlistDetail.update { state ->
                state.copy(tracks = state.tracks.map { if (it.id == track.id) it.copy(isStarred = starred) else it })
            }
            _searchState.update { state ->
                state.copy(
                    result = state.result.copy(
                        tracks = state.result.tracks.map { if (it.id == track.id) it.copy(isStarred = starred) else it }
                    )
                )
            }
        }
        applyTrackStarState(nextStarred)
        viewModelScope.launch {
            val res = libraryRepository.setStarred(track, nextStarred)
            if (res.isFailure) {
                applyTrackStarState(prevStarred)
                showBanner("同步歌曲收藏失败：${res.exceptionOrNull()?.message ?: "请检查网络"}")
            }
        }
    }

    fun toggleAlbumStarred(album: Album) {
        val prevStarred = album.isStarred
        val nextStarred = !prevStarred
        fun applyAlbumStarState(starred: Boolean) {
            _libraryState.update { state ->
                val updatedAlbums = state.albums.map {
                    if (it.id == album.id) it.copy(isStarred = starred) else it
                }
                val updatedStarred = if (starred) {
                    (listOf(album.copy(isStarred = true)) + state.starredAlbums).distinctBy { it.id }
                } else {
                    state.starredAlbums.filterNot { it.id == album.id }
                }
                state.copy(albums = updatedAlbums, starredAlbums = updatedStarred)
            }
            _albumDetail.update { state ->
                if (state.album?.id == album.id) state.copy(album = state.album.copy(isStarred = starred)) else state
            }
            _artistDetail.update { state ->
                state.copy(
                    albums = state.albums.map { if (it.id == album.id) it.copy(isStarred = starred) else it },
                    selectedAlbum = state.selectedAlbum?.let { sel ->
                        if (sel.id == album.id) sel.copy(isStarred = starred) else sel
                    }
                )
            }
            _searchState.update { state ->
                state.copy(
                    result = state.result.copy(
                        albums = state.result.albums.map { if (it.id == album.id) it.copy(isStarred = starred) else it }
                    )
                )
            }
        }
        applyAlbumStarState(nextStarred)
        viewModelScope.launch {
            val res = libraryRepository.setAlbumStarred(album, nextStarred)
            if (res.isFailure) {
                applyAlbumStarState(prevStarred)
                showBanner("同步专辑收藏失败：${res.exceptionOrNull()?.message ?: "请检查网络"}")
            }
        }
    }

    fun toggleArtistStarred(artist: Artist) {
        val prevStarred = artist.isStarred
        val nextStarred = !prevStarred
        fun applyArtistStarState(starred: Boolean) {
            _libraryState.update { state ->
                val updatedArtists = state.artists.map {
                    if (it.id == artist.id) it.copy(isStarred = starred) else it
                }
                val updatedStarred = if (starred) {
                    (listOf(artist.copy(isStarred = true)) + state.starredArtists).distinctBy { it.id }
                } else {
                    state.starredArtists.filterNot { it.id == artist.id }
                }
                state.copy(artists = updatedArtists, starredArtists = updatedStarred)
            }
            _artistDetail.update { state ->
                if (state.artist?.id == artist.id) state.copy(artist = state.artist.copy(isStarred = starred)) else state
            }
            _searchState.update { state ->
                state.copy(
                    result = state.result.copy(
                        artists = state.result.artists.map { if (it.id == artist.id) it.copy(isStarred = starred) else it }
                    )
                )
            }
        }
        applyArtistStarState(nextStarred)
        viewModelScope.launch {
            val res = libraryRepository.setArtistStarred(artist, nextStarred)
            if (res.isFailure) {
                applyArtistStarState(prevStarred)
                showBanner("同步歌手收藏失败：${res.exceptionOrNull()?.message ?: "请检查网络"}")
            }
        }
    }

    suspend fun testServerConnection(config: ServerConfig): Result<String> {
        return libraryRepository.testServerConfig(config)
    }

    fun saveServer(config: ServerConfig) {
        viewModelScope.launch { configStore.upsertServer(config) }
    }

    fun deleteServer(serverId: String) {
        viewModelScope.launch { configStore.deleteServer(serverId) }
    }

    fun setLocalEnabled(enabled: Boolean) {
        viewModelScope.launch { configStore.setLocalEnabled(enabled) }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { configStore.setThemeMode(mode) }
    }

    fun setColorTheme(colorTheme: AppColorTheme) {
        viewModelScope.launch { configStore.setColorTheme(colorTheme) }
    }

    fun setDynamicPlayerBackground(enabled: Boolean) {
        viewModelScope.launch { configStore.setDynamicPlayerBackground(enabled) }
    }

    fun setReplayGainMode(mode: ReplayGainMode) {
        viewModelScope.launch { configStore.setReplayGainMode(mode) }
    }

    fun setBluetoothLyricsEnabled(enabled: Boolean) {
        viewModelScope.launch { configStore.setBluetoothLyricsEnabled(enabled) }
    }

    fun setStreamCacheLimitMb(limitMb: Int) {
        viewModelScope.launch {
            configStore.setStreamCacheLimitMb(limitMb)
            audioCacheManager.updateCacheLimitMb(limitMb)
            refreshCacheSize()
        }
    }

    fun checkForUpdates(manual: Boolean) {
        if (_updateState.value.isChecking) return
        viewModelScope.launch {
            _updateState.update { it.copy(isChecking = true, statusText = if (manual) "正在从 GitHub Release 检查更新..." else it.statusText) }
            val result = updateChecker.checkLatestRelease(com.helium.musicplayer.BuildConfig.VERSION_NAME)
            result.onSuccess { info ->
                _updateState.update {
                    it.copy(
                        isChecking = false,
                        updateInfo = info,
                        showDialog = info.hasUpdate,
                        statusText = if (info.hasUpdate) {
                            "发现新版本 ${info.latestVersion}"
                        } else {
                            "当前已是最新版本 (${info.currentVersion})"
                        }
                    )
                }
                if (manual && !info.hasUpdate) {
                    showBanner("当前已是最新版本 v${info.currentVersion}")
                }
            }.onFailure { err ->
                _updateState.update {
                    it.copy(
                        isChecking = false,
                        statusText = if (manual) "检查失败：${err.message}" else it.statusText
                    )
                }
                if (manual) {
                    showBanner("检查更新失败：${err.message ?: "请检查网络"}")
                }
            }
        }
    }

    fun dismissUpdateDialog() {
        _updateState.update { it.copy(showDialog = false) }
    }

    fun downloadAndInstallUpdate(context: android.content.Context) {
        val info = _updateState.value.updateInfo ?: return
        val apkUrl = info.apkDownloadUrl ?: return
        if (_updateState.value.isDownloading) return
        viewModelScope.launch {
            _updateState.update { it.copy(isDownloading = true, downloadProgress = 0f) }
            val res = updateChecker.downloadApk(
                context = context,
                downloadUrl = apkUrl,
                fileName = info.apkFileName ?: "HeliumMusicPlayer-${info.latestVersion}.apk",
                onProgress = { progress ->
                    _updateState.update { it.copy(downloadProgress = progress) }
                }
            )
            _updateState.update { it.copy(isDownloading = false) }
            res.onSuccess { file ->
                _updateState.update { it.copy(showDialog = false) }
                runCatching {
                    context.startActivity(updateChecker.buildInstallIntent(context, file))
                }.onFailure { err ->
                    showBanner("无法拉起安装器：${err.message}")
                }
            }.onFailure { err ->
                showBanner("安装包下载失败：${err.message}")
            }
        }
    }

    fun updateDeepSeekConfig(
        apiKey: String,
        baseUrl: String,
        model: String,
        candidateLimit: Int
    ) {
        viewModelScope.launch {
            configStore.updateDeepSeekConfig(
                apiKey = apiKey,
                baseUrl = baseUrl,
                model = model,
                candidateLimit = candidateLimit
            )
            showBanner("已保存 DeepSeek 配置")
        }
    }

    suspend fun testDeepSeekConnection(
        apiKey: String,
        baseUrl: String,
        model: String
    ): Result<String> {
        return deepSeekService.testConnection(
            apiKey = apiKey,
            baseUrl = baseUrl,
            model = model
        )
    }

    fun generateAiPlaylist(
        scenePrompt: String? = null,
        targetCount: Int = 25
    ) {
        val prefs = preferences.value
        if (!prefs.hasDeepSeekConfigured) {
            _aiPlaylistState.update {
                it.copy(error = "请先在「设置 → AI 智能歌单 (DeepSeek)」中填写 API Key")
            }
            return
        }
        val lib = _libraryState.value
        val totalAvailable = (lib.tracks + lib.starredTracks).distinctBy { it.id }.size
        val poolHint = minOf(totalAvailable, prefs.deepSeekCandidateLimit)

        aiPlaylistJob?.cancel()
        aiPlaylistJob = viewModelScope.launch {
            _aiPlaylistState.update {
                it.copy(
                    isGenerating = true,
                    candidatePoolSizeHint = poolHint,
                    error = null,
                    savedBanner = null
                )
            }
            val result = deepSeekService.generatePlaylist(
                apiKey = prefs.deepSeekApiKey,
                baseUrl = prefs.deepSeekBaseUrl,
                model = prefs.deepSeekModel,
                tracks = lib.tracks,
                starredTracks = lib.starredTracks,
                history = recentPlayHistory.value,
                scenePrompt = scenePrompt,
                targetCount = targetCount,
                candidateLimit = prefs.deepSeekCandidateLimit
            )
            result.onSuccess { generated ->
                _aiPlaylistState.update {
                    it.copy(
                        isGenerating = false,
                        playlist = generated,
                        error = null
                    )
                }
            }.onFailure { err ->
                _aiPlaylistState.update {
                    it.copy(
                        isGenerating = false,
                        error = err.message ?: "生成歌单失败，请稍后重试"
                    )
                }
            }
        }
    }

    fun generateAiListeningInsight() {
        val prefs = preferences.value
        if (!prefs.hasDeepSeekConfigured) {
            showBanner("请先在设置中填写 DeepSeek API Key")
            return
        }
        if (_aiInsightState.value.isGenerating) return
        val stats = homeDashboardState.value.stats
        val tracks = _libraryState.value.tracks
        val history = recentPlayHistory.value
        viewModelScope.launch {
            _aiInsightState.update { it.copy(isGenerating = true, error = null) }
            val res = deepSeekService.generateListeningInsight(
                apiKey = prefs.deepSeekApiKey,
                baseUrl = prefs.deepSeekBaseUrl,
                model = prefs.deepSeekModel,
                stats = stats,
                tracks = tracks,
                history = history
            )
            res.onSuccess { insight ->
                _aiInsightState.update { it.copy(isGenerating = false, insight = insight, error = null) }
            }.onFailure { err ->
                _aiInsightState.update {
                    it.copy(isGenerating = false, error = err.message ?: "AI 点评生成失败")
                }
            }
        }
    }

    fun setOfflineModeEnabled(enabled: Boolean) {
        viewModelScope.launch {
            configStore.setOfflineModeEnabled(enabled)
            showBanner(if (enabled) "已开启纯离线模式（仅展示本地与已缓存曲目）" else "已关闭纯离线模式")
        }
    }

    fun setAutoplayEnabled(enabled: Boolean) {
        viewModelScope.launch {
            configStore.setAutoplayEnabled(enabled)
            showBanner(if (enabled) "已开启播完自动续播 ∞" else "已关闭播完自动续播")
        }
    }

    fun setCrossfadeDurationSec(seconds: Int) {
        viewModelScope.launch {
            configStore.setCrossfadeDurationSec(seconds)
        }
    }

    fun setLyricAppearance(style: com.helium.musicplayer.data.LyricAppearance) {
        viewModelScope.launch { configStore.setLyricAppearance(style) }
    }

    fun setDetailedRows(show: Boolean) {
        viewModelScope.launch { configStore.setDetailedRows(show) }
    }

    fun setLyricAlignmentLeft(leftAligned: Boolean) {
        viewModelScope.launch {
            configStore.setLyricAlignmentLeft(leftAligned)
        }
    }

    fun setLyricBilingualMode(mode: Int) {
        viewModelScope.launch {
            configStore.setLyricBilingualMode(mode)
        }
    }

    fun setMiniPlayerLyricsEnabled(enabled: Boolean) {
        viewModelScope.launch {
            configStore.setMiniPlayerLyricsEnabled(enabled)
        }
    }

    fun setVisuals(value: Visuals) { viewModelScope.launch { configStore.setVisuals(value) } }

    fun setCornerStyle(style: com.helium.musicplayer.core.model.CornerStyle) {
        viewModelScope.launch {
            configStore.setCornerStyle(style)
        }
    }

    fun setStartupAutoResume(enabled: Boolean) {
        viewModelScope.launch {
            configStore.setStartupAutoResume(enabled)
            showBanner(if (enabled) "启动时将自动接着播放上次曲目" else "启动时将摆好暂停，等待手动播放")
        }
    }

    fun setCrossfadeSkipSameAlbum(enabled: Boolean) {
        viewModelScope.launch {
            configStore.setCrossfadeSkipSameAlbum(enabled)
        }
    }

    fun setShowCacheBadgesOnline(enabled: Boolean) {
        viewModelScope.launch {
            configStore.setShowCacheBadgesOnline(enabled)
        }
    }

    fun moveHomeSection(fromIndex: Int, toIndex: Int) {
        val current = preferences.value.homeSectionOrder.toMutableList()
        if (fromIndex !in current.indices || toIndex !in current.indices || fromIndex == toIndex) return
        val item = current.removeAt(fromIndex)
        current.add(toIndex, item)
        viewModelScope.launch { configStore.setHomeSectionOrder(current) }
    }

    fun toggleHomeSectionVisible(section: com.helium.musicplayer.core.model.HomeSectionKind) {
        val hidden = preferences.value.hiddenHomeSections.toMutableSet()
        if (section in hidden) hidden.remove(section) else hidden.add(section)
        viewModelScope.launch { configStore.setHiddenHomeSections(hidden) }
    }

    fun resetHomeLayout() {
        viewModelScope.launch {
            configStore.setHomeSectionOrder(com.helium.musicplayer.core.model.HomeSectionKind.entries)
            configStore.setHiddenHomeSections(emptySet())
            showBanner("已恢复默认首页布局")
        }
    }

    fun transferLists(resolver: android.content.ContentResolver, uri: android.net.Uri, restore: Boolean, export: List<Track>? = null) {
        viewModelScope.launch {
            val result = runCatching {
                withContext(Dispatchers.IO) {
                    if (restore) {
                        val lists = checkNotNull(resolver.openInputStream(uri)).bufferedReader().use { reader ->
                            val buffer = CharArray(8192)
                            val text = StringBuilder()
                            while (true) {
                                val count = reader.read(buffer)
                                if (count < 0) break
                                require(text.length + count <= 32 * 1024 * 1024)
                                text.append(buffer, 0, count)
                            }
                            decodeLists(text.toString())
                        }
                        collections.restore(lists)
                        "已恢复 ${lists.size} 个本地歌单，原有歌单已保留"
                    } else {
                        val data = if (export != null) m3u(export) else encodeLists(deviceRows.value)
                        checkNotNull(resolver.openOutputStream(uri, "wt")).bufferedWriter().use { it.write(data) }
                        "导出成功"
                    }
                }
            }
            showBanner(result.getOrElse { "操作失败，请检查文件格式和读写权限" })
        }
    }

    fun transferHistory(resolver: android.content.ContentResolver, uri: android.net.Uri, restore: Boolean) {
        viewModelScope.launch {
            val result = runCatching {
                kotlinx.coroutines.withContext(Dispatchers.IO) {
                    if (restore) {
                        val rows = com.helium.musicplayer.data.HistoryArchive.read(checkNotNull(resolver.openInputStream(uri)))
                        "已合并 ${cacheDao.mergeHistory(rows)} 条新记录"
                    } else {
                        val rows = cacheDao.getPlayHistorySince(0)
                        com.helium.musicplayer.data.HistoryArchive.write(checkNotNull(resolver.openOutputStream(uri, "wt")), rows)
                        "已备份 ${rows.size} 条听歌记录"
                    }
                }
            }
            showBanner(result.getOrElse { "操作失败，请检查文件格式及读写权限" })
        }
    }

    fun updateRule(rule: com.helium.musicplayer.data.SmartRule, remove: Boolean, originalName: String? = null) {
        viewModelScope.launch { configStore.updateRule(rule, remove, originalName) }
    }

    suspend fun draftRule(prompt: String): Result<com.helium.musicplayer.data.SmartRule> {
        val prefs = preferences.value
        if (disconnected() || !prefs.hasDeepSeekConfigured) return Result.failure(IllegalStateException("请联网并配置 DeepSeek"))
        return deepSeekService.draftRule(prefs.deepSeekApiKey, prefs.deepSeekBaseUrl, prefs.deepSeekModel, prompt)
    }

    suspend fun ruleHistory() = cacheDao.getPlayHistorySince(0)

    fun playRule(rule: com.helium.musicplayer.data.SmartRule) {
        viewModelScope.launch {
            val matches = kotlinx.coroutines.withContext(Dispatchers.Default) {
                rule.select(libraryState.value.tracks, if (rule.needsHistory) ruleHistory() else emptyList())
            }
            if (matches.isEmpty()) showBanner("当前曲库没有符合条件的歌曲") else playTracks(matches)
        }
    }

    fun clearPlayHistory() {
        viewModelScope.launch(Dispatchers.IO) {
            cacheDao.clearPlayHistory()
            showBanner("已清空单曲播放记录")
        }
    }

    fun clearRecentPlaySources() {
        viewModelScope.launch(Dispatchers.IO) {
            cacheDao.clearRecentPlaySources()
            showBanner("已清空最近播放来源")
        }
    }

    fun translateCurrentLyrics() {
        val prefs = preferences.value
        if (!prefs.hasDeepSeekConfigured) {
            showBanner("请先在设置中填写 DeepSeek API Key 才能翻译歌词")
            return
        }
        playbackController.translateCurrentLyrics(
            apiKey = prefs.deepSeekApiKey,
            baseUrl = prefs.deepSeekBaseUrl,
            model = prefs.deepSeekModel,
            onFeedback = { msg -> showBanner(msg) }
        )
    }

    fun removeAiPlaylistPick(trackId: String) {
        _aiPlaylistState.update { state ->
            val current = state.playlist ?: return@update state
            val remaining = current.picks.filterNot { it.track.id == trackId }
            state.copy(playlist = current.copy(picks = remaining))
        }
    }

    fun refineAiPlaylist(instruction: String) {
        val prefs = preferences.value
        val current = _aiPlaylistState.value.playlist ?: return
        if (instruction.isBlank()) return
        if (!prefs.hasDeepSeekConfigured) {
            _aiPlaylistState.update { it.copy(error = "请先配置 DeepSeek API Key") }
            return
        }
        val lib = _libraryState.value
        aiPlaylistJob?.cancel()
        aiPlaylistJob = viewModelScope.launch {
            _aiPlaylistState.update { it.copy(isGenerating = true, error = null, savedBanner = null) }
            val res = deepSeekService.refinePlaylist(
                apiKey = prefs.deepSeekApiKey,
                baseUrl = prefs.deepSeekBaseUrl,
                model = prefs.deepSeekModel,
                currentPlaylist = current,
                refinementInstruction = instruction,
                tracks = lib.tracks,
                starredTracks = lib.starredTracks,
                history = recentPlayHistory.value,
                candidateLimit = prefs.deepSeekCandidateLimit
            )
            res.onSuccess { refined ->
                _aiPlaylistState.update { it.copy(isGenerating = false, playlist = refined, error = null) }
            }.onFailure { err ->
                _aiPlaylistState.update { it.copy(isGenerating = false, error = err.message ?: "微调失败") }
            }
        }
    }

    suspend fun buildMonthlyReportData(days: Int): com.helium.musicplayer.ui.components.MonthlyReportData {
        val start = java.time.LocalDate.now().minusDays(days - 1L)
            .atStartOfDay(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli()
        val entries = cacheDao.getPlayHistorySince(start)
        val summary = com.helium.musicplayer.data.ListeningStatsEngine.computeStats(
            history = entries,
            starredCount = _libraryState.value.starredTracks.size,
            windowDays = days
        )
        val topArtists = entries
            .filter { it.artist.isNotBlank() }
            .groupingBy { it.artist }
            .eachCount()
            .entries
            .sortedByDescending { it.value }
            .take(5)
            .map { it.key to it.value }
        val topTracks = entries
            .groupBy { it.trackId }
            .entries
            .sortedByDescending { it.value.size }
            .take(5)
            .map { (_, list) ->
                val first = list.first()
                "${first.title} - ${first.artist}" to list.size
            }
        val aiInsight = _aiInsightState.value.insight.takeIf { days == 30 }
        return com.helium.musicplayer.ui.components.MonthlyReportData(
            days = days,
            totalPlays = summary.totalPlays,
            totalHours = summary.totalHours,
            uniqueArtists = summary.uniqueArtists,
            streakDays = summary.streakDays,
            peakInsight = summary.peakInsight,
            topArtists = topArtists,
            topTracks = topTracks,
            personaTag = aiInsight?.personaTag,
            aiSummary = aiInsight?.summary
        )
    }

    fun setPlayerCoverStyle(style: com.helium.musicplayer.core.model.PlayerCoverStyle) {
        viewModelScope.launch {
            configStore.setPlayerCoverStyle(style)
        }
    }

    fun setMiniPlayerStyle(style: com.helium.musicplayer.core.model.MiniPlayerStyle) {
        viewModelScope.launch {
            configStore.setMiniPlayerStyle(style)
        }
    }

    fun setPlaybackSpeed(speed: Float) {
        playbackController.setPlaybackSpeed(speed)
        showBanner("播放速度已调整为 ${com.helium.musicplayer.ui.components.formatSpeedLabel(speed)}")
    }

    fun rematchCurrentTrackMetadata() {
        playbackController.rematchCurrentTrackMetadata { msg -> showBanner(msg) }
    }

    private val _maintenance = MutableStateFlow("")
    val maintenance = _maintenance.asStateFlow()
    private var maintenanceJob: Job? = null

    fun checkMetadata(fill: Boolean) {
        if (maintenanceJob?.isCompleted == false) return
        val tracks = libraryState.value.tracks.distinctBy { it.id }
        val prefs = preferences.value
        val wifi = com.helium.musicplayer.data.NetworkTransportKind.WIFI
        fun permitted() = !preferences.value.offlineModeEnabled && networkStatus.value.isOnline &&
            (!preferences.value.visuals.wifiOnly || networkStatus.value.transport == wifi)
        if (fill && (!permitted() || !prefs.metadataEnrichEnabled)) {
            _maintenance.value = "请开启自动补全并检查网络、离线模式和 Wi-Fi 限制"
            return
        }
        _maintenance.value = if (fill) "补全中 · 正在检查" else "扫描中…"
        maintenanceJob = viewModelScope.launch(Dispatchers.IO) {
            try {
                val rows = cacheDao.getAllTrackMetadata().associateBy { it.trackId }
                var coversMissing = 0
                var lyricsUnverified = 0
                var added = 0
                var failed = 0
                for ((index, song) in tracks.withIndex()) {
                    coroutineContext.ensureActive()
                    val row = rows[song.id]
                    val cover = song.coverArtUrl.isNullOrBlank() && row?.coverUrl.isNullOrBlank()
                    val lyrics = row?.lyricsPlain.isNullOrBlank() && row?.lyricsLrc.isNullOrBlank()
                    if (cover) coversMissing++
                    if (lyrics) lyricsUnverified++
                    if (!fill || (!cover && !lyrics)) continue
                    _maintenance.value = "补全中 · ${index+1}/${tracks.size} · 新增 $added 项"
                    if (!permitted()) { _maintenance.value = "网络条件变化，已停止 · 新增 $added 项"; return@launch }
                    try {
                        if (cover && prefs.enrichCoversEnabled && metadataEnrichmentService.fetchMissingCoverUrl(song,prefs) != null) added++
                        coroutineContext.ensureActive()
                        if (lyrics && prefs.enrichLyricsEnabled && permitted()) {
                            val original = libraryRepository.getLyrics(song)
                            if (original.isFailure) failed++
                            else if (original.getOrNull()?.isEmpty != false && permitted() &&
                                metadataEnrichmentService.fetchMissingLyrics(song,prefs) != null) added++
                        }
                    } catch (e: kotlinx.coroutines.CancellationException) { throw e }
                    catch (_: Exception) { failed++ }
                    delay(1200)
                }
                coroutineContext.ensureActive()
                _maintenance.value = if (fill) "处理完成 · 新增 $added 项 · 读取失败 $failed 首" else
                    "当前 ${tracks.size} 首 · 缺封面 $coversMissing 首 · 未缓存外部歌词 $lyricsUnverified 首"
            } catch (e: kotlinx.coroutines.CancellationException) { throw e }
            catch (_: Exception) { _maintenance.value = "扫描失败，请重试" }
        }
    }

    fun stopMaintenance() {
        maintenanceJob?.cancel()
        _maintenance.value = "已取消，已补全的资料保留"
    }

    suspend fun searchCoverCandidates(
        title: String,
        artist: String
    ): List<com.helium.musicplayer.data.metadata.CoverCandidate> {
        return metadataEnrichmentService.searchCoverCandidates(title, artist, preferences.value)
    }

    suspend fun searchLyricsCandidates(
        title: String,
        artist: String
    ): List<com.helium.musicplayer.data.metadata.LyricsCandidate> {
        return metadataEnrichmentService.searchLyricsCandidates(title, artist, preferences.value)
    }

    fun restoreTrackCover(id: String) {
        val original = _libraryState.value.tracks.firstOrNull { it.id == id }
        if (original == null || original.coverArtKey?.startsWith("enriched:") == true) {
            showBanner("请先在曲库中加载这首歌曲的原始信息")
            return
        }
        playbackController.restoreTrackCover(original)
    }

    fun applyManualCover(trackId: String, coverUrl: String, sourceName: String) {
        playbackController.applyManualCover(trackId, coverUrl, sourceName)
        showBanner("已替换封面（$sourceName）")
    }

    fun applyManualLyrics(trackId: String, syncedLrc: String?, plainText: String?, sourceName: String) {
        playbackController.applyManualLyrics(trackId, syncedLrc, plainText, sourceName)
        showBanner("已替换歌词（$sourceName）")
    }

    fun updateMetadataEnrichConfig(
        enabled: Boolean? = null,
        covers: Boolean? = null,
        lyrics: Boolean? = null,
        artistInfo: Boolean? = null,
        useLrclib: Boolean? = null,
        useItunes: Boolean? = null,
        useMusicBrainz: Boolean? = null,
        useDeezer: Boolean? = null,
        useWikipedia: Boolean? = null,
        customLyricsApiUrl: String? = null,
        lastFmApiKey: String? = null
    ) {
        viewModelScope.launch {
            configStore.updateMetadataEnrichConfig(
                enabled = enabled,
                covers = covers,
                lyrics = lyrics,
                artistInfo = artistInfo,
                useLrclib = useLrclib,
                useItunes = useItunes,
                useMusicBrainz = useMusicBrainz,
                useDeezer = useDeezer,
                useWikipedia = useWikipedia,
                customLyricsApiUrl = customLyricsApiUrl,
                lastFmApiKey = lastFmApiKey
            )
            if (customLyricsApiUrl != null || lastFmApiKey != null) {
                showBanner("公开元数据接口配置已保存")
            }
        }
    }

    fun clearMetadataEnrichCache() {
        viewModelScope.launch {
            requestedArtistAvatarKeys.clear()
            metadataEnrichmentService.clearAllEnrichedCache()
            playbackController.clearEnrichedCache()
            showBanner("已清空公开接口补全的封面、歌词与歌手简介缓存")
        }
    }

    suspend fun discoverLocalAudioFolders(): List<com.helium.musicplayer.source.local.LocalAudioFolderInfo> {
        return localSource.discoverAudioFolders()
    }

    fun setLocalScanMode(mode: com.helium.musicplayer.core.model.LocalScanMode) {
        viewModelScope.launch { configStore.setLocalScanMode(mode) }
    }

    fun setLocalIncludedFolders(folders: List<String>) {
        viewModelScope.launch { configStore.setLocalIncludedFolders(folders) }
    }

    fun setLocalExcludedFolders(folders: List<String>) {
        viewModelScope.launch { configStore.setLocalExcludedFolders(folders) }
    }

    fun setLocalMinDurationSec(seconds: Int) {
        viewModelScope.launch { configStore.setLocalMinDurationSec(seconds) }
    }

    class Factory(private val container: AppContainer) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return HeliumViewModel(
                collections = container.collections,
                configStore = container.serverConfigStore,
                localSource = container.localMusicSource,
                libraryRepository = container.libraryRepository,
                playbackController = container.playbackController,
                offlineDownloadManager = container.offlineDownloadManager,
                audioCacheManager = container.audioCacheManager,
                networkMonitor = container.networkMonitor,
                updateChecker = container.updateChecker,
                deepSeekService = container.deepSeekService,
                metadataEnrichmentService = container.metadataEnrichmentService,
                httpClient = container.httpClient,
                cacheDao = container.database.libraryCacheDao(),
                getCoverCacheBytes = { container.getCoverCacheSizeBytes() },
                clearCoverCacheAction = { container.clearCoverCache() }
            ) as T
        }
    }
}
