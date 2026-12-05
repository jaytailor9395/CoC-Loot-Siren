package com.coc.lootsiren.utils

import android.app.DownloadManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.widget.Toast
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

data class UpdateInfo(
    val hasUpdate: Boolean,
    val latestVersion: String,
    val releaseNotes: String,
    val apkDownloadUrl: String
)

object AppUpdater {
    const val CURRENT_VERSION = "1.5"
    private const val GITHUB_API_LATEST =
        "https://api.github.com/repos/jaytailor9395/CoC-Loot-Siren/releases/latest"
    private const val RAW_CONFIG_URL =
        "https://raw.githubusercontent.com/jaytailor9395/CoC-Loot-Siren/main/remote_config.json"
    const val DIRECT_APK_FALLBACK =
        "https://github.com/jaytailor9395/CoC-Loot-Siren/releases/latest/download/LootSiren-CoC-Release.apk"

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
                val notes = notesBuilder.toString().trim().ifBlank { "Latest LootSiren CoC v$latest performance & radar upgrades." }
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

    // Downloads APK directly via Android DownloadManager & opens Package Installer immediately (No Browser/GitHub Page!)
    fun downloadAndInstallDirect(context: Context, rawApkUrl: String = DIRECT_APK_FALLBACK) {
        val appCtx = context.applicationContext
        val cleanUrl = if (rawApkUrl.endsWith(".apk", ignoreCase = true)) rawApkUrl else DIRECT_APK_FALLBACK
        try {
            val fileName = "LootSiren-CoC-Update.apk"
            val destFile = File(appCtx.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS), fileName)
            if (destFile.exists()) destFile.delete()

            val dm = appCtx.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
            val request = DownloadManager.Request(Uri.parse(cleanUrl)).apply {
                setTitle("LootSiren CoC Update")
                setDescription("Downloading direct APK update...")
                setMimeType("application/vnd.android.package-archive")
                setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                setDestinationInExternalFilesDir(appCtx, Environment.DIRECTORY_DOWNLOADS, fileName)
                setAllowedOverMetered(true)
                setAllowedOverRoaming(true)
            }

            val downloadId = dm.enqueue(request)
            Toast.makeText(appCtx, "Downloading APK directly... Installer will open automatically!", Toast.LENGTH_LONG).show()

            val receiver = object : BroadcastReceiver() {
                override fun onReceive(ctx: Context, intent: Intent) {
                    val id = intent.getLongExtra(DownloadManager.EXTRA_DOWNLOAD_ID, -1L)
                    if (id == downloadId) {
                        try { appCtx.unregisterReceiver(this) } catch (_: Exception) {}
                        installDownloadedApk(appCtx, destFile)
                    }
                }
            }

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                appCtx.registerReceiver(receiver, IntentFilter(DownloadManager.ACTION_DOWNLOAD_COMPLETE), Context.RECEIVER_EXPORTED)
            } else {
                @Suppress("UnspecifiedRegisterReceiverFlag")
                appCtx.registerReceiver(receiver, IntentFilter(DownloadManager.ACTION_DOWNLOAD_COMPLETE))
            }
        } catch (e: Exception) {
            Toast.makeText(appCtx, "Download failed: ${e.message}", Toast.LENGTH_LONG).show()
        }
    }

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
            Toast.makeText(context, "Tap notification to install downloaded APK.", Toast.LENGTH_LONG).show()
        }
    }

    fun openWebsite(context: Context) {
        downloadAndInstallDirect(context, DIRECT_APK_FALLBACK)
    }
}
