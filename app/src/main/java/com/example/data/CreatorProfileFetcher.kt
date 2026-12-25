package com.example.data

import android.content.Context
import android.text.Html
import com.example.model.CreatorProfileInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

/**
 * Safely refreshes the developer's public Instagram profile info (avatar + display name + bio)
 * directly from https://www.instagram.com/imato_san/ OpenGraph metadata and caches it locally
 * so the showcase animation stays current when online while remaining fully reliable offline.
 */
object CreatorProfileFetcher {

    private const val PROFILE_URL = "https://www.instagram.com/imato_san/"
    private const val CONNECT_TIMEOUT_MS = 8_000
    private const val READ_TIMEOUT_MS = 8_000
    private const val MAX_HTML_BYTES = 512 * 1024
    private const val MAX_IMAGE_BYTES = 4 * 1024 * 1024

    suspend fun fetchLatest(
        context: Context,
        current: CreatorProfileInfo,
    ): CreatorProfileInfo? = withContext(Dispatchers.IO) {
        val html = downloadText(PROFILE_URL) ?: return@withContext null

        val ogImage = extractMetaContent(html, "og:image")
        val ogTitle = extractMetaContent(html, "og:title")
        val ogDesc = extractMetaContent(html, "og:description")

        var newAvatarPath = current.localAvatarPath
        if (!ogImage.isNullOrBlank() && (ogImage.startsWith("https://") || ogImage.startsWith("http://"))) {
            val savedFile = downloadImage(context, ogImage)
            if (savedFile != null) {
                newAvatarPath = savedFile.absolutePath
            }
        }

        val parsedName = ogTitle
            ?.substringBefore("(@")
            ?.substringBefore("•")
            ?.trim()
            ?.takeIf { it.isNotBlank() && !it.equals("Instagram", ignoreCase = true) }

        val parsedBio = ogDesc
            ?.substringAfter("on Instagram:")
            ?.trim()
            ?.trim('"', '“', '”', ' ')
            ?.takeIf { it.isNotBlank() && !it.contains("Create an account or log in", ignoreCase = true) }

        // Only update if Instagram returned at least one meaningful profile field
        if (newAvatarPath == current.localAvatarPath && parsedName == null && parsedBio == null) {
            return@withContext null
        }

        CreatorProfileInfo(
            username = "imato_san",
            displayName = parsedName ?: current.displayName,
            bio = parsedBio ?: current.bio,
            localAvatarPath = newAvatarPath,
            lastSyncedMs = System.currentTimeMillis(),
        )
    }

    private fun downloadText(urlString: String): String? {
        var connection: HttpURLConnection? = null
        return try {
            connection = (URL(urlString).openConnection() as HttpURLConnection).apply {
                instanceFollowRedirects = true
                connectTimeout = CONNECT_TIMEOUT_MS
                readTimeout = READ_TIMEOUT_MS
                requestMethod = "GET"
                setRequestProperty(
                    "User-Agent",
                    "Mozilla/5.0 (compatible; Googlebot/2.1; +http://www.google.com/bot.html)",
                )
                setRequestProperty("Accept", "text/html,application/xhtml+xml")
                setRequestProperty("Accept-Language", "en-US,en;q=0.9")
            }
            if (connection.responseCode !in 200..299) return null
            connection.inputStream.use { input ->
                val buffer = ByteArray(8192)
                val out = StringBuilder()
                var total = 0
                while (total < MAX_HTML_BYTES) {
                    val read = input.read(buffer)
                    if (read <= 0) break
                    out.append(String(buffer, 0, read, Charsets.UTF_8))
                    total += read
                }
                out.toString()
            }
        } catch (_: Exception) {
            null
        } finally {
            connection?.disconnect()
        }
    }

    private fun downloadImage(context: Context, imageUrl: String): File? {
        var connection: HttpURLConnection? = null
        return try {
            connection = (URL(imageUrl).openConnection() as HttpURLConnection).apply {
                instanceFollowRedirects = true
                connectTimeout = CONNECT_TIMEOUT_MS
                readTimeout = READ_TIMEOUT_MS
                requestMethod = "GET"
                setRequestProperty("User-Agent", "Mozilla/5.0")
            }
            if (connection.responseCode !in 200..299) return null

            val avatarsDir = File(context.filesDir, "avatars").apply { mkdirs() }
            val tempFile = File(avatarsDir, "creator_imato_san.tmp")
            val targetFile = File(avatarsDir, "creator_imato_san.jpg")

            var totalBytes = 0
            connection.inputStream.use { input ->
                tempFile.outputStream().use { output ->
                    val buffer = ByteArray(8192)
                    while (true) {
                        val read = input.read(buffer)
                        if (read <= 0) break
                        totalBytes += read
                        if (totalBytes > MAX_IMAGE_BYTES) {
                            tempFile.delete()
                            return null
                        }
                        output.write(buffer, 0, read)
                    }
                }
            }

            if (totalBytes < 512) {
                tempFile.delete()
                return null
            }

            if (targetFile.exists()) targetFile.delete()
            if (tempFile.renameTo(targetFile)) targetFile else null
        } catch (_: Exception) {
            null
        } finally {
            connection?.disconnect()
        }
    }

    private fun extractMetaContent(html: String, propertyName: String): String? {
        val patterns = listOf(
            Regex("""<meta[^>]+property=["']$propertyName["'][^>]+content=["']([^"']+)["']""", RegexOption.IGNORE_CASE),
            Regex("""<meta[^>]+content=["']([^"']+)["'][^>]+property=["']$propertyName["']""", RegexOption.IGNORE_CASE),
        )
        for (regex in patterns) {
            val match = regex.find(html)
            if (match != null) {
                val decoded = Html.fromHtml(match.groupValues[1], Html.FROM_HTML_MODE_LEGACY).toString().trim()
                if (decoded.isNotEmpty()) return decoded
            }
        }
        return null
    }
}
