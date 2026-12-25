package com.helium.musicplayer.update

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okhttp3.Call
import okhttp3.Callback
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import java.io.File
import java.io.IOException
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

@Serializable
data class GitHubReleaseDto(
    @SerialName("tag_name") val tagName: String = "",
    val name: String = "",
    val body: String = "",
    @SerialName("html_url") val htmlUrl: String = "",
    @SerialName("published_at") val publishedAt: String = "",
    val assets: List<GitHubAssetDto> = emptyList()
)

@Serializable
data class GitHubAssetDto(
    val name: String = "",
    @SerialName("browser_download_url") val browserDownloadUrl: String = "",
    val size: Long = 0L
)

data class UpdateInfo(
    val currentVersion: String,
    val latestVersion: String,
    val releaseTitle: String,
    val releaseNotes: String,
    val releaseUrl: String,
    val apkDownloadUrl: String?,
    val apkFileName: String?,
    val apkSizeBytes: Long,
    val hasUpdate: Boolean
)

object SemVerComparator {
    fun normalize(version: String): List<Int> {
        val clean = version.trim()
            .removePrefix("v")
            .removePrefix("V")
            .substringBefore('-')
            .substringBefore('+')
        if (clean.isBlank()) return listOf(0)
        return clean.split('.').map { part -> part.toIntOrNull() ?: 0 }
    }

    fun isNewer(remoteVersion: String, currentVersion: String): Boolean {
        val remote = normalize(remoteVersion)
        val current = normalize(currentVersion)
        val maxLen = maxOf(remote.size, current.size)
        for (i in 0 until maxLen) {
            val r = remote.getOrElse(i) { 0 }
            val c = current.getOrElse(i) { 0 }
            if (r != c) return r > c
        }
        return false
    }
}

class GitHubUpdateChecker(
    private val httpClient: OkHttpClient,
    private val repoOwner: String = "0xhelium",
    private val repoName: String = "helium-music-player",
    private val apiBaseUrl: String = "https://api.github.com",
    private val webBaseUrl: String = "https://github.com"
) {
    private class GitHubApiHttpException(
        val code: Int,
        val rateLimited: Boolean,
        message: String
    ) : IOException(message)

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    suspend fun checkLatestRelease(currentVersion: String): Result<UpdateInfo> = runCatching {
        val base = apiBaseUrl.trimEnd('/')
        val latestUrl = "$base/repos/$repoOwner/$repoName/releases/latest"
        val dto = try {
            fetchReleaseOrNull(latestUrl, currentVersion)
                ?: fetchFirstReleaseOrNull("$base/repos/$repoOwner/$repoName/releases?per_page=1", currentVersion)
        } catch (e: GitHubApiHttpException) {
            if (e.code == 403 || e.code == 429) {
                return@runCatching fetchLatestViaWebRedirect(currentVersion)
                    ?: throw IOException(
                        if (e.rateLimited) {
                            "GitHub API 触发每小时匿名限流 (HTTP ${e.code})，请稍后或切换网络/代理节点重试"
                        } else {
                            e.message ?: "GitHub API HTTP ${e.code}"
                        }
                    )
            }
            throw e
        }

        if (dto == null) {
            return@runCatching UpdateInfo(
                currentVersion = currentVersion,
                latestVersion = currentVersion,
                releaseTitle = "v$currentVersion",
                releaseNotes = "仓库暂无已发布的 Release 版本",
                releaseUrl = "${webBaseUrl.trimEnd('/')}/$repoOwner/$repoName/releases",
                apkDownloadUrl = null,
                apkFileName = null,
                apkSizeBytes = 0L,
                hasUpdate = false
            )
        }

        val latestTag = dto.tagName.ifBlank { dto.name }
        val apkAssets = dto.assets.filter { it.name.endsWith(".apk", ignoreCase = true) }
        val apkAsset = apkAssets.firstOrNull {
            it.name.contains("release", ignoreCase = true) && !it.name.contains("unsigned", ignoreCase = true)
        } ?: apkAssets.firstOrNull {
            !it.name.contains("debug", ignoreCase = true) && !it.name.contains("unsigned", ignoreCase = true)
        } ?: apkAssets.firstOrNull()
        val hasUpdate = latestTag.isNotBlank() && SemVerComparator.isNewer(latestTag, currentVersion)

        UpdateInfo(
            currentVersion = currentVersion,
            latestVersion = latestTag.ifBlank { currentVersion },
            releaseTitle = dto.name.ifBlank { latestTag },
            releaseNotes = dto.body.ifBlank { "暂无更新说明" },
            releaseUrl = dto.htmlUrl.ifBlank { "${webBaseUrl.trimEnd('/')}/$repoOwner/$repoName/releases" },
            apkDownloadUrl = apkAsset?.browserDownloadUrl?.takeIf { it.isNotBlank() },
            apkFileName = apkAsset?.name,
            apkSizeBytes = apkAsset?.size ?: 0L,
            hasUpdate = hasUpdate
        )
    }

    /**
     * Fallback when `api.github.com` returns HTTP 403/429 (unauthenticated 60 req/hr IP rate limit):
     * requests `github.com/<owner>/<repo>/releases/latest` without following redirects and extracts
     * the latest tag from the 302 Location header (`.../releases/tag/vX.Y.Z`).
     */
    private suspend fun fetchLatestViaWebRedirect(currentVersion: String): UpdateInfo? =
        withContext(Dispatchers.IO) {
            runCatching {
                val webBase = webBaseUrl.trimEnd('/')
                val latestWebUrl = "$webBase/$repoOwner/$repoName/releases/latest"
                val noRedirectClient = httpClient.newBuilder()
                    .followRedirects(false)
                    .followSslRedirects(false)
                    .build()
                val req = Request.Builder()
                    .url(latestWebUrl)
                    .header("User-Agent", "HeliumMusicPlayer/$currentVersion")
                    .get()
                    .build()
                val location = noRedirectClient.newCall(req).awaitRedirectLocation()
                    ?: return@runCatching null
                val latestTag = location
                    .substringAfter("/releases/tag/", "")
                    .substringBefore('?')
                    .substringBefore('#')
                    .trim()
                if (latestTag.isBlank()) return@runCatching null

                val apkFileName = "HeliumMusicPlayer-$latestTag-release.apk"
                val downloadUrl = "$webBase/$repoOwner/$repoName/releases/download/$latestTag/$apkFileName"
                val hasUpdate = SemVerComparator.isNewer(latestTag, currentVersion)
                UpdateInfo(
                    currentVersion = currentVersion,
                    latestVersion = latestTag,
                    releaseTitle = "Helium Music Player $latestTag",
                    releaseNotes = "当前网络触发 GitHub API 匿名限流，已自动通过网页通道检测到最新版本。",
                    releaseUrl = if (location.startsWith("http", ignoreCase = true)) location else "$webBase$location",
                    apkDownloadUrl = downloadUrl,
                    apkFileName = apkFileName,
                    apkSizeBytes = 0L,
                    hasUpdate = hasUpdate
                )
            }.getOrNull()
        }

    private suspend fun fetchReleaseOrNull(url: String, currentVersion: String): GitHubReleaseDto? {
        val request = Request.Builder()
            .url(url)
            .header("Accept", "application/vnd.github+json")
            .header("User-Agent", "HeliumMusicPlayer/$currentVersion")
            .get()
            .build()
        val body = httpClient.newCall(request).awaitBodyOrNullOn404() ?: return null
        return json.decodeFromString(GitHubReleaseDto.serializer(), body)
    }

    private suspend fun fetchFirstReleaseOrNull(url: String, currentVersion: String): GitHubReleaseDto? {
        val request = Request.Builder()
            .url(url)
            .header("Accept", "application/vnd.github+json")
            .header("User-Agent", "HeliumMusicPlayer/$currentVersion")
            .get()
            .build()
        val body = httpClient.newCall(request).awaitBodyOrNullOn404() ?: return null
        return json.decodeFromString(
            kotlinx.serialization.builtins.ListSerializer(GitHubReleaseDto.serializer()),
            body
        ).firstOrNull()
    }

    suspend fun downloadApk(
        context: Context,
        downloadUrl: String,
        fileName: String,
        onProgress: (Float) -> Unit
    ): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            val updatesDir = File(context.cacheDir, "updates").apply { mkdirs() }
            val safeName = fileName.ifBlank { "HeliumMusicPlayer-update.apk" }
            val targetFile = File(updatesDir, safeName)
            val tmpFile = File(updatesDir, "$safeName.part")

            val req = Request.Builder()
                .url(downloadUrl)
                .header("User-Agent", "HeliumMusicPlayer")
                .get()
                .build()

            httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) throw IOException("下载失败 HTTP ${resp.code}")
                val body = resp.body ?: throw IOException("响应体为空")
                val total = body.contentLength()
                var downloaded = 0L
                body.byteStream().use { input ->
                    tmpFile.outputStream().use { out ->
                        val buf = ByteArray(16 * 1024)
                        while (true) {
                            val read = input.read(buf)
                            if (read <= 0) break
                            out.write(buf, 0, read)
                            downloaded += read
                            if (total > 0L) {
                                onProgress((downloaded.toFloat() / total.toFloat()).coerceIn(0f, 1f))
                            }
                        }
                    }
                }
            }
            if (targetFile.exists()) targetFile.delete()
            tmpFile.renameTo(targetFile)
            onProgress(1f)
            targetFile
        }
    }

    fun buildInstallIntent(context: Context, apkFile: File): Intent {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            apkFile
        )
        return Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }

    private suspend fun Call.awaitBodyOrNullOn404(): String? = suspendCancellableCoroutine { cont ->
        cont.invokeOnCancellation { cancel() }
        enqueue(object : Callback {
            override fun onFailure(call: Call, e: IOException) {
                if (cont.isActive) cont.resumeWithException(e)
            }

            override fun onResponse(call: Call, response: Response) {
                response.use { resp ->
                    if (resp.code == 404) {
                        cont.resume(null)
                        return
                    }
                    if (!resp.isSuccessful) {
                        val remaining = resp.header("X-RateLimit-Remaining")
                        val rateLimited = resp.code == 429 || (resp.code == 403 && remaining == "0")
                        cont.resumeWithException(
                            GitHubApiHttpException(
                                code = resp.code,
                                rateLimited = rateLimited,
                                message = "GitHub API HTTP ${resp.code}"
                            )
                        )
                        return
                    }
                    cont.resume(resp.body?.string().orEmpty())
                }
            }
        })
    }

    private suspend fun Call.awaitRedirectLocation(): String? = suspendCancellableCoroutine { cont ->
        cont.invokeOnCancellation { cancel() }
        enqueue(object : Callback {
            override fun onFailure(call: Call, e: IOException) {
                if (cont.isActive) cont.resumeWithException(e)
            }

            override fun onResponse(call: Call, response: Response) {
                response.use { resp ->
                    val loc = resp.header("Location")?.takeIf { it.isNotBlank() }
                    cont.resume(loc)
                }
            }
        })
    }
}
