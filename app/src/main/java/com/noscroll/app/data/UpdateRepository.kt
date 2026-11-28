package com.noscroll.app.data

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

data class AppUpdate(
    val versionName: String,
    val apkUrl: String,
    val sizeBytes: Long
)

sealed interface UpdateCheck {
    data class Available(val update: AppUpdate) : UpdateCheck
    data object UpToDate : UpdateCheck
    data object NoReleases : UpdateCheck
    data object NoApk : UpdateCheck
    data object NetworkError : UpdateCheck
    data class Failed(val detail: String) : UpdateCheck
}

/**
 * Reads the latest public GitHub release and downloads its APK.
 * Only the release API and the APK asset are contacted.
 */
object UpdateRepository {

    private const val OWNER = "Roberto9116"
    private const val REPO = "NoScroll"
    private const val API_URL = "https://api.github.com/repos/$OWNER/$REPO/releases/latest"
    private const val USER_AGENT = "NoScroll-Updater"
    const val APK_MIME = "application/vnd.android.package-archive"

    suspend fun check(currentVersion: String): UpdateCheck = withContext(Dispatchers.IO) {
        var connection: HttpURLConnection? = null
        try {
            connection = (URL(API_URL).openConnection() as HttpURLConnection).apply {
                connectTimeout = 10_000
                readTimeout = 15_000
                setRequestProperty("Accept", "application/vnd.github+json")
                setRequestProperty("User-Agent", USER_AGENT)
            }
            when (connection.responseCode) {
                404 -> return@withContext UpdateCheck.NoReleases
                !in 200..299 -> return@withContext UpdateCheck.Failed("HTTP ${connection.responseCode}")
            }
            val json = JSONObject(connection.inputStream.bufferedReader().use { it.readText() })
            val tag = json.optString("tag_name").removePrefix("v").ifBlank {
                return@withContext UpdateCheck.Failed("tag_name")
            }
            val assets = json.optJSONArray("assets")
            var apkUrl: String? = null
            var apkSize = 0L
            if (assets != null) {
                for (i in 0 until assets.length()) {
                    val asset = assets.getJSONObject(i)
                    if (asset.optString("name").endsWith(".apk", ignoreCase = true)) {
                        apkUrl = asset.optString("browser_download_url")
                        apkSize = asset.optLong("size")
                        break
                    }
                }
            }
            val url = apkUrl
            if (url.isNullOrBlank()) return@withContext UpdateCheck.NoApk
            if (isNewer(tag, currentVersion)) {
                UpdateCheck.Available(AppUpdate(tag, url, apkSize))
            } else {
                UpdateCheck.UpToDate
            }
        } catch (e: IOException) {
            UpdateCheck.NetworkError
        } catch (e: Exception) {
            UpdateCheck.Failed(e.message ?: "unknown")
        } finally {
            connection?.disconnect()
        }
    }

    suspend fun download(
        context: Context,
        update: AppUpdate,
        onProgress: (Int) -> Unit
    ): File = withContext(Dispatchers.IO) {
        val dir = File(context.cacheDir, "updates").apply { mkdirs() }
        dir.listFiles()?.forEach { it.delete() }
        val target = File(dir, "NoScroll-${update.versionName}.apk")
        var connection: HttpURLConnection? = null
        try {
            connection = (URL(update.apkUrl).openConnection() as HttpURLConnection).apply {
                connectTimeout = 15_000
                readTimeout = 30_000
                setRequestProperty("User-Agent", USER_AGENT)
            }
            if (connection.responseCode !in 200..299) {
                throw IOException("HTTP ${connection.responseCode}")
            }
            val total = connection.contentLengthLong.takeIf { it > 0 } ?: update.sizeBytes
            var lastPercent = -1
            connection.inputStream.use { input ->
                target.outputStream().use { output ->
                    val buffer = ByteArray(64 * 1024)
                    var copied = 0L
                    while (true) {
                        val read = input.read(buffer)
                        if (read < 0) break
                        output.write(buffer, 0, read)
                        copied += read
                        if (total > 0) {
                            val percent = (copied * 100 / total).toInt().coerceIn(0, 100)
                            if (percent != lastPercent) {
                                lastPercent = percent
                                withContext(Dispatchers.Main) { onProgress(percent) }
                            }
                        }
                    }
                }
            }
            if (total > 0 && target.length() < total) {
                throw IOException("Incomplete download")
            }
            withContext(Dispatchers.Main) { onProgress(100) }
            target
        } catch (e: Exception) {
            target.delete()
            throw e
        } finally {
            connection?.disconnect()
        }
    }

    fun canInstall(context: Context): Boolean =
        context.packageManager.canRequestPackageInstalls()

    fun openInstallPermission(context: Context) {
        val intent = Intent(
            Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
            Uri.parse("package:${context.packageName}")
        )
        runCatching { context.startActivity(intent) }
    }

    fun install(context: Context, apk: File) {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            apk
        )
        val intent = Intent(Intent.ACTION_VIEW)
            .setDataAndType(uri, APK_MIME)
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        intent.clipData = ClipData.newRawUri(null, uri)
        context.startActivity(intent)
    }

    internal fun isNewer(latest: String, current: String): Boolean {
        val latestParts = latest.split('.', '-', '+').mapNotNull { it.toIntOrNull() }
        val currentParts = current.split('.', '-', '+').mapNotNull { it.toIntOrNull() }
        for (i in 0 until maxOf(latestParts.size, currentParts.size)) {
            val a = latestParts.getOrElse(i) { 0 }
            val b = currentParts.getOrElse(i) { 0 }
            if (a != b) return a > b
        }
        return false
    }
}
