package com.helium.musicplayer.data

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import com.helium.musicplayer.core.model.ServerConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import java.net.InetSocketAddress
import java.net.Socket
import java.net.URI
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicLong

enum class NetworkTransportKind(val label: String) {
    WIFI("Wi-Fi / 内网优先"),
    CELLULAR("移动网络"),
    OFFLINE("当前离线")
}

data class NetworkStatus(
    val transport: NetworkTransportKind = NetworkTransportKind.WIFI,
    val generation: Long = 0L
) {
    val isOnline: Boolean get() = transport != NetworkTransportKind.OFFLINE
}

/**
 * Monitors Wi-Fi vs Cellular vs Offline network state in real time and resolves LAN vs WAN
 * server addresses so home Wi-Fi automatically prefers localBaseUrl and lossless streaming.
 */
class NetworkQualityMonitor(private val context: Context) {

    private data class ReachabilityEntry(val reachable: Boolean, val checkedAtMs: Long)

    private val lanCache = ConcurrentHashMap<String, ReachabilityEntry>()
    private val generationCounter = AtomicLong(0L)

    private val _networkStatusFlow = MutableStateFlow(
        NetworkStatus(transport = currentTransportKind(), generation = 0L)
    )
    val networkStatusFlow: StateFlow<NetworkStatus> = _networkStatusFlow.asStateFlow()

    init {
        registerCallbackSafely()
    }

    private fun registerCallbackSafely() {
        runCatching {
            val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
                ?: return
            cm.registerDefaultNetworkCallback(object : ConnectivityManager.NetworkCallback() {
                override fun onAvailable(network: Network) = notifyNetworkChanged()
                override fun onLost(network: Network) = notifyNetworkChanged()
                override fun onCapabilitiesChanged(network: Network, caps: NetworkCapabilities) {
                    notifyNetworkChanged()
                }
            })
        }
    }

    private fun notifyNetworkChanged() {
        val kind = currentTransportKind()
        val prev = _networkStatusFlow.value
        if (kind != prev.transport) {
            clearLanCache()
            _networkStatusFlow.value = NetworkStatus(
                transport = kind,
                generation = generationCounter.incrementAndGet()
            )
        }
    }

    fun currentTransportKind(): NetworkTransportKind {
        return runCatching {
            val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
                ?: return NetworkTransportKind.WIFI
            val network = cm.activeNetwork ?: return NetworkTransportKind.OFFLINE
            val caps = cm.getNetworkCapabilities(network) ?: return NetworkTransportKind.OFFLINE
            when {
                caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) ||
                    caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> NetworkTransportKind.WIFI
                caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> NetworkTransportKind.CELLULAR
                caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) -> NetworkTransportKind.WIFI
                else -> NetworkTransportKind.OFFLINE
            }
        }.getOrDefault(NetworkTransportKind.WIFI)
    }

    fun isOnline(): Boolean = currentTransportKind() != NetworkTransportKind.OFFLINE

    fun isWifiConnected(): Boolean = currentTransportKind() == NetworkTransportKind.WIFI

    fun resolveBitrateAndFormat(config: ServerConfig): Pair<Int, String> {
        return if (isWifiConnected()) {
            config.maxBitRateKbps to config.preferredFormat
        } else {
            config.cellularMaxBitRateKbps to config.cellularFormat
        }
    }

    suspend fun resolvePreferredBaseUrl(config: ServerConfig): String {
        val local = config.localBaseUrl.trim()
        if (local.isEmpty() || !isWifiConnected()) {
            return config.baseUrl
        }
        val now = System.currentTimeMillis()
        val cached = lanCache[local]
        if (cached != null && now - cached.checkedAtMs < 60_000L) {
            return if (cached.reachable) local else config.baseUrl
        }
        val reachable = probeHostReachable(local)
        lanCache[local] = ReachabilityEntry(reachable, now)
        return if (reachable) local else config.baseUrl
    }

    fun clearLanCache() {
        lanCache.clear()
    }

    private suspend fun probeHostReachable(url: String): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            val normalized = if (url.startsWith("http://") || url.startsWith("https://")) url else "http://$url"
            val uri = URI(normalized)
            val host = uri.host ?: return@runCatching false
            val port = when {
                uri.port > 0 -> uri.port
                uri.scheme.equals("https", ignoreCase = true) -> 443
                else -> 80
            }
            Socket().use { socket ->
                socket.connect(InetSocketAddress(host, port), 800)
            }
            true
        }.getOrDefault(false)
    }
}
