package com.example.data

import com.example.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

data class AppUpdateInfo(
    val currentVersion: String,
    val latestVersion: String,
    val title: String,
    val releaseNotes: String,
    val downloadUrl: String,
    val releasePageUrl: String,
    val hasDirectApk: Boolean,
)

sealed interface UpdateCheckResult {
    data class UpdateAvailable(val info: AppUpdateInfo) : UpdateCheckResult
    data class UpToDate(val currentVersion: String) : UpdateCheckResult
    data object Unavailable : UpdateCheckResult
}

/**
 * Checks GitHub Releases for a newer version of AMOLED Voice Studio using only
 * standard zero-permission HTTPS networking and hands off downloads to the browser
 * via Intent.ACTION_VIEW (no REQUEST_INSTALL_PACKAGES permission required).
 */
object AppUpdateChecker {

    private const val LATEST_RELEASE_API =
        "https://api.github.com/repos/SudoIMATO/AMOLED-Voice-Studio/releases/latest"
    private const val RELEASES_PAGE_FALLBACK =
        "https://github.com/SudoIMATO/AMOLED-Voice-Studio/releases"
    private const val CONNECT_TIMEOUT_MS = 7_000
    private const val READ_TIMEOUT_MS = 7_000

    suspend fun checkLatestRelease(): UpdateCheckResult = withContext(Dispatchers.IO) {
        var connection: HttpURLConnection? = null
        try {
            connection = (URL(LATEST_RELEASE_API).openConnection() as HttpURLConnection).apply {
                instanceFollowRedirects = true
                connectTimeout = CONNECT_TIMEOUT_MS
                readTimeout = READ_TIMEOUT_MS
                requestMethod = "GET"
                setRequestProperty("Accept", "application/vnd.github+json")
                setRequestProperty("User-Agent", "AMOLED-Voice-Studio/${BuildConfig.VERSION_NAME}")
            }

            if (connection.responseCode == 404) {
                return@withContext UpdateCheckResult.UpToDate(BuildConfig.VERSION_NAME)
            }
            if (connection.responseCode !in 200..299) {
                return@withContext UpdateCheckResult.Unavailable
            }

            val body = connection.inputStream.bufferedReader().use { it.readText() }
            val json = JSONObject(body)
            val tagName = json.optString("tag_name").trim()
            if (tagName.isBlank()) {
                return@withContext UpdateCheckResult.Unavailable
            }

            val currentVersion = BuildConfig.VERSION_NAME
            if (!isNewerVersion(latestRaw = tagName, currentRaw = currentVersion)) {
                return@withContext UpdateCheckResult.UpToDate(currentVersion)
            }

            val releasePageUrl = json.optString("html_url").ifBlank { RELEASES_PAGE_FALLBACK }
            val assets = json.optJSONArray("assets")
            var apkDownloadUrl: String? = null
            if (assets != null) {
                for (i in 0 until assets.length()) {
                    val asset = assets.optJSONObject(i) ?: continue
                    val name = asset.optString("name").lowercase()
                    val url = asset.optString("browser_download_url")
                    if (name.endsWith(".apk") && url.startsWith("https://")) {
                        apkDownloadUrl = url
                        break
                    }
                }
            }

            val cleanLatest = tagName.removePrefix("v").removePrefix("V")
            val title = json.optString("name").ifBlank { "AMOLED Voice Studio v$cleanLatest" }
            val notes = json.optString("body").trim()

            UpdateCheckResult.UpdateAvailable(
                AppUpdateInfo(
                    currentVersion = currentVersion,
                    latestVersion = cleanLatest,
                    title = title,
                    releaseNotes = notes,
                    downloadUrl = apkDownloadUrl ?: releasePageUrl,
                    releasePageUrl = releasePageUrl,
                    hasDirectApk = apkDownloadUrl != null,
                ),
            )
        } catch (_: Exception) {
            UpdateCheckResult.Unavailable
        } finally {
            connection?.disconnect()
        }
    }

    internal fun isNewerVersion(latestRaw: String, currentRaw: String): Boolean {
        val latestParts = parseVersionParts(latestRaw)
        val currentParts = parseVersionParts(currentRaw)
        if (latestParts.isEmpty() || currentParts.isEmpty()) return false

        val maxLen = maxOf(latestParts.size, currentParts.size)
        for (i in 0 until maxLen) {
            val l = latestParts.getOrElse(i) { 0 }
            val c = currentParts.getOrElse(i) { 0 }
            if (l != c) return l > c
        }
        return false
    }

    private fun parseVersionParts(raw: String): List<Int> {
        val cleaned = raw.trim()
            .removePrefix("v")
            .removePrefix("V")
            .substringBefore('-')
            .substringBefore('+')
            .trim()
        if (cleaned.isEmpty()) return emptyList()
        return cleaned.split('.').mapNotNull { it.toIntOrNull() }
    }
}
