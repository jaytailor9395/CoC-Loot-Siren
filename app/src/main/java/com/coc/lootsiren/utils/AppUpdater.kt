package com.coc.lootsiren.utils

import android.content.Context
import android.content.Intent
import android.os.Environment
import android.os.SystemClock
import android.widget.Toast
import androidx.core.content.FileProvider
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale

data class UpdateInfo(
    val hasUpdate: Boolean,
    val latestVersion: String,
    val releaseNotes: String,
    val apkDownloadUrl: String
)

data class DownloadProgressState(
    val isDownloading: Boolean = false,
    val progress: Float = 0f,
    val percent: Int = 0,
    val speedText: String = "0 KB/s",
    val sizeText: String = "Connecting...",
    val errorText: String? = null
)

object AppUpdater {
    const val CURRENT_VERSION = "1.6"
    private const val GITHUB_API_LATEST =
        "https://api.github.com/repos/jaytailor9395/CoC-Loot-Siren/releases/latest"
    private const val RAW_CONFIG_URL =
        "https://raw.githubusercontent.com/jaytailor9395/CoC-Loot-Siren/main/remote_config.json"
    const val DIRECT_APK_FALLBACK =
        "https://github.com/jaytailor9395/CoC-Loot-Siren/releases/latest/download/LootSiren-CoC-Release.apk"

    private val updaterScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val _downloadState = MutableStateFlow(DownloadProgressState())
    val downloadState: StateFlow<DownloadProgressState> = _downloadState.asStateFlow()

    suspend fun checkForUpdate(): UpdateInfo = withContext(Dispatchers.IO) {
        try {
            val nonce = System.currentTimeMillis()
            val cfgConn = (URL("$RAW_CONFIG_URL?nocache=$nonce").openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                useCaches = false
                setRequestProperty("Cache-Control", "no-cache")
                connectTimeout = 5000
                readTimeout = 5000
            }
            if (cfgConn.responseCode == 200) {
                val json = JSONObject(cfgConn.inputStream.bufferedReader().use { it.readText() })
                val latest = json.optString("latest_version", CURRENT_VERSION).removePrefix("v").trim()
                val directApk = json.optString("update_apk_url", DIRECT_APK_FALLBACK)
                val arr = json.optJSONArray("update_changelog")
                val notesBuilder = StringBuilder()
                if (arr != null) {
                    for (i in 0 until arr.length()) {
                        notesBuilder.append(arr.optString(i)).append("\n")
                    }
                }
                val notes = notesBuilder.toString().trim().ifBlank { "Latest LootSiren CoC v$latest upgrades." }
                return@withContext UpdateInfo(
                    hasUpdate = isNewerVersion(latest, CURRENT_VERSION),
                    latestVersion = latest,
                    releaseNotes = notes,
                    apkDownloadUrl = directApk
                )
            }
        } catch (_: Exception) {}

        try {
            val conn = (URL(GITHUB_API_LATEST).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                setRequestProperty("Accept", "application/vnd.github+json")
                connectTimeout = 5000
                readTimeout = 5000
            }
            if (conn.responseCode == 200) {
                val json = JSONObject(conn.inputStream.bufferedReader().use { it.readText() })
                val tag = json.optString("tag_name", CURRENT_VERSION).removePrefix("v").trim()
                val notes = json.optString("body", "Latest LootSiren CoC release.")
                var directApk = DIRECT_APK_FALLBACK
                val assets = json.optJSONArray("assets")
                if (assets != null) {
                    for (i in 0 until assets.length()) {
                        val asset = assets.getJSONObject(i)
                        val name = asset.optString("name", "")
                        if (name.endsWith(".apk")) {
                            directApk = asset.optString("browser_download_url", directApk)
                            if (name.contains("Release", ignoreCase = true)) break
                        }
                    }
                }
                return@withContext UpdateInfo(
                    hasUpdate = isNewerVersion(tag, CURRENT_VERSION),
                    latestVersion = tag,
                    releaseNotes = notes,
                    apkDownloadUrl = directApk
                )
            }
        } catch (_: Exception) {}

        UpdateInfo(
            hasUpdate = false,
            latestVersion = CURRENT_VERSION,
            releaseNotes = "You are running the latest version (v$CURRENT_VERSION).",
            apkDownloadUrl = DIRECT_APK_FALLBACK
        )
    }

    private fun isNewerVersion(remote: String, local: String): Boolean {
        return try {
            val rParts = remote.split(".").map { it.toIntOrNull() ?: 0 }
            val lParts = local.split(".").map { it.toIntOrNull() ?: 0 }
            for (i in 0 until maxOf(rParts.size, lParts.size)) {
                val r = rParts.getOrElse(i) { 0 }
                val l = lParts.getOrElse(i) { 0 }
                if (r > l) return true
                if (r < l) return false
            }
            false
        } catch (_: Exception) {
            false
        }
    }

    fun downloadAndInstallDirect(context: Context, rawApkUrl: String = DIRECT_APK_FALLBACK) {
        if (_downloadState.value.isDownloading) return
        val appCtx = context.applicationContext
        val cleanUrl = if (rawApkUrl.endsWith(".apk", ignoreCase = true)) rawApkUrl else DIRECT_APK_FALLBACK

        _downloadState.value = DownloadProgressState(
            isDownloading = true,
            progress = 0.02f,
            percent = 0,
            speedText = "Starting...",
            sizeText = "Connecting to server...",
            errorText = null
        )

        updaterScope.launch {
            try {
                val destDir = appCtx.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS) ?: appCtx.cacheDir
                val destFile = File(destDir, "LootSiren-CoC-Update.apk")
                if (destFile.exists()) destFile.delete()

                var currentUrl = cleanUrl
                var conn: HttpURLConnection
                var redirects = 0
                while (true) {
                    conn = (URL(currentUrl).openConnection() as HttpURLConnection).apply {
                        instanceFollowRedirects = false
                        connectTimeout = 10000
                        readTimeout = 15000
                        setRequestProperty("User-Agent", "LootSiren-Updater")
                    }
                    val code = conn.responseCode
                    if (code in 301..308 && redirects < 6) {
                        val loc = conn.getHeaderField("Location") ?: break
                        currentUrl = URL(URL(currentUrl), loc).toString()
                        redirects++
                    } else {
                        break
                    }
                }

                if (conn.responseCode !in 200..299) {
                    _downloadState.value = DownloadProgressState(
                        isDownloading = false,
                        errorText = "Server returned HTTP ${conn.responseCode}"
                    )
                    return@launch
                }

                val totalBytes = conn.contentLengthLong
                var downloadedBytes = 0L
                var lastTickMs = SystemClock.elapsedRealtime()
                var lastTickBytes = 0L
                var currentSpeed = "0 KB/s"

                conn.inputStream.use { input ->
                    FileOutputStream(destFile).use { output ->
                        val buffer = ByteArray(16 * 1024)
                        while (true) {
                            val read = input.read(buffer)
                            if (read == -1) break
                            output.write(buffer, 0, read)
                            downloadedBytes += read

                            val now = SystemClock.elapsedRealtime()
                            val elapsed = now - lastTickMs
                            if (elapsed >= 250L) {
                                val bytesPerSec = ((downloadedBytes - lastTickBytes) * 1000.0) / elapsed
                                currentSpeed = formatSpeed(bytesPerSec)
                                lastTickMs = now
                                lastTickBytes = downloadedBytes

                                val frac = if (totalBytes > 0L) {
                                    (downloadedBytes.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f)
                                } else 0.5f
                                val pct = (frac * 100).toInt()
                                val sizeLabel = if (totalBytes > 0L) {
                                    "${formatMb(downloadedBytes)} / ${formatMb(totalBytes)}"
                                } else {
                                    formatMb(downloadedBytes)
                                }

                                _downloadState.value = DownloadProgressState(
                                    isDownloading = true,
                                    progress = frac,
                                    percent = pct,
                                    speedText = currentSpeed,
                                    sizeText = sizeLabel,
                                    errorText = null
                                )
                            }
                        }
                        output.flush()
                    }
                }

                _downloadState.value = DownloadProgressState(
                    isDownloading = false,
                    progress = 1f,
                    percent = 100,
                    speedText = "Completed",
                    sizeText = formatMb(downloadedBytes),
                    errorText = null
                )

                withContext(Dispatchers.Main) {
                    installDownloadedApk(appCtx, destFile)
                }
            } catch (e: Exception) {
                _downloadState.value = DownloadProgressState(
                    isDownloading = false,
                    errorText = "Download error: ${e.localizedMessage ?: "Network interrupted"}"
                )
            }
        }
    }

    private fun formatSpeed(bytesPerSec: Double): String {
        return when {
            bytesPerSec >= 1024.0 * 1024.0 -> String.format(Locale.US, "%.2f MB/s", bytesPerSec / (1024.0 * 1024.0))
            bytesPerSec >= 1024.0 -> String.format(Locale.US, "%.0f KB/s", bytesPerSec / 1024.0)
            else -> "${bytesPerSec.toInt()} B/s"
        }
    }

    private fun formatMb(bytes: Long): String =
        String.format(Locale.US, "%.1f MB", bytes / (1024.0 * 1024.0))

    private fun installDownloadedApk(context: Context, apkFile: File) {
        try {
            if (!apkFile.exists()) return
            val apkUri = FileProvider.getUriForFile(context, "${context.packageName}.provider", apkFile)
            val installIntent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(apkUri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(installIntent)
        } catch (e: Exception) {
            Toast.makeText(context, "Installer error: ${e.message}", Toast.LENGTH_LONG).show()
        }
    }

    fun openWebsite(context: Context) {
        downloadAndInstallDirect(context, DIRECT_APK_FALLBACK)
    }
}
