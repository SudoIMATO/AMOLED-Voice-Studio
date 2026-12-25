package com.example.data

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

sealed interface UpdateDownloadState {
    data object Idle : UpdateDownloadState
    data class Downloading(
        val progress: Float, // 0f..1f or -1f when indeterminate
        val downloadedBytes: Long,
        val totalBytes: Long,
    ) : UpdateDownloadState
    data class ReadyToInstall(val apkFile: File) : UpdateDownloadState
    data class Failed(val reason: String) : UpdateDownloadState
}

/**
 * Downloads a release APK directly into app-private cache storage over HTTPS and launches
 * the Android package installer using a scoped FileProvider URI.
 */
object AppUpdateDownloader {

    private const val CONNECT_TIMEOUT_MS = 15_000
    private const val READ_TIMEOUT_MS = 30_000
    private const val MAX_APK_BYTES = 250L * 1024L * 1024L
    private const val MIN_APK_BYTES = 100L * 1024L

    fun downloadApk(
        context: Context,
        downloadUrl: String,
    ): Flow<UpdateDownloadState> = flow {
        if (!downloadUrl.startsWith("https://")) {
            emit(UpdateDownloadState.Failed("Invalid download URL."))
            return@flow
        }

        emit(UpdateDownloadState.Downloading(progress = -1f, downloadedBytes = 0L, totalBytes = -1L))

        val updatesDir = File(context.cacheDir, "updates").apply { mkdirs() }
        val tempFile = File(updatesDir, "amoled_voice_studio_update.tmp")
        val targetFile = File(updatesDir, "amoled_voice_studio_update.apk")
        if (tempFile.exists()) tempFile.delete()
        if (targetFile.exists()) targetFile.delete()

        var connection: HttpURLConnection? = null
        try {
            connection = openFollowingRedirects(downloadUrl)
            if (connection.responseCode !in 200..299) {
                emit(UpdateDownloadState.Failed("Download failed (HTTP ${connection.responseCode})."))
                return@flow
            }

            val totalBytes = connection.contentLengthLong
            if (totalBytes > MAX_APK_BYTES) {
                emit(UpdateDownloadState.Failed("Update file is too large."))
                return@flow
            }

            var downloaded = 0L
            var lastEmitMs = 0L
            connection.inputStream.use { input ->
                tempFile.outputStream().use { output ->
                    val buffer = ByteArray(16 * 1024)
                    while (true) {
                        currentCoroutineContext().ensureActive()
                        val read = input.read(buffer)
                        if (read <= 0) break
                        downloaded += read
                        if (downloaded > MAX_APK_BYTES) {
                            tempFile.delete()
                            emit(UpdateDownloadState.Failed("Update file exceeded size limit."))
                            return@flow
                        }
                        output.write(buffer, 0, read)

                        val now = System.currentTimeMillis()
                        if (now - lastEmitMs >= 80L) {
                            lastEmitMs = now
                            val pct = if (totalBytes > 0L) {
                                (downloaded.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f)
                            } else {
                                -1f
                            }
                            emit(
                                UpdateDownloadState.Downloading(
                                    progress = pct,
                                    downloadedBytes = downloaded,
                                    totalBytes = totalBytes,
                                ),
                            )
                        }
                    }
                }
            }

            if (downloaded < MIN_APK_BYTES) {
                tempFile.delete()
                emit(UpdateDownloadState.Failed("Downloaded file looks incomplete."))
                return@flow
            }

            if (!tempFile.renameTo(targetFile)) {
                tempFile.copyTo(targetFile, overwrite = true)
                tempFile.delete()
            }

            emit(UpdateDownloadState.ReadyToInstall(targetFile))
        } catch (e: kotlinx.coroutines.CancellationException) {
            tempFile.delete()
            throw e
        } catch (_: Exception) {
            tempFile.delete()
            emit(UpdateDownloadState.Failed("Could not download the update. Check your connection."))
        } finally {
            connection?.disconnect()
        }
    }.flowOn(Dispatchers.IO)

    private fun openFollowingRedirects(startUrl: String): HttpURLConnection {
        var currentUrl = startUrl
        repeat(6) {
            val conn = (URL(currentUrl).openConnection() as HttpURLConnection).apply {
                instanceFollowRedirects = false
                connectTimeout = CONNECT_TIMEOUT_MS
                readTimeout = READ_TIMEOUT_MS
                requestMethod = "GET"
                setRequestProperty("User-Agent", "AMOLED-Voice-Studio")
            }
            val code = conn.responseCode
            if (code in setOf(301, 302, 303, 307, 308)) {
                val next = conn.getHeaderField("Location")
                conn.disconnect()
                if (next.isNullOrBlank() || !next.startsWith("https://")) {
                    error("Unsafe redirect URL")
                }
                currentUrl = next
            } else {
                return conn
            }
        }
        error("Too many redirects")
    }

    /**
     * Checks unknown-source install permission (API 26+) and opens the Android installer
     * for the downloaded APK. Returns false if the user was sent to Settings to grant access.
     */
    fun launchInstaller(context: Context, apkFile: File): Boolean {
        if (!apkFile.exists()) return false

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && !context.packageManager.canRequestPackageInstalls()) {
            val settingsIntent = Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:${context.packageName}"),
            ).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            runCatching { context.startActivity(settingsIntent) }
            return false
        }

        val apkUri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            apkFile,
        )
        val installIntent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(apkUri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(installIntent)
        return true
    }
}
