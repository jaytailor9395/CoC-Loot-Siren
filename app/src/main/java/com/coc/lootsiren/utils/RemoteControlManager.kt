package com.coc.lootsiren.utils

import android.os.SystemClock
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.util.TimeZone

data class RemoteServerState(
    val isReachable: Boolean = true,
    val maintenanceActive: Boolean = false,
    val maintenanceBadge: String = "🔧 SERVER MAINTENANCE",
    val maintenanceTitle: String = "Server Maintenance",
    val maintenanceMessage: String = "App is currently under scheduled maintenance.",
    val startTimeEpochMs: Long = 0L,
    val endTimeEpochMs: Long = 0L,
    val endTimeIstFormatted: String = "",
    val maintenanceFixes: List<String> = emptyList(),
    val adminBypassPin: String = "9395",
    val postMaintenanceId: String = "",
    val postMaintenanceTitle: String = "What's New After Maintenance",
    val postMaintenanceChanges: List<String> = emptyList(),
    val forceTourTab: Int = 0,
    val baseServerEpochMs: Long = 0L,
    val baseElapsedRealtimeMs: Long = 0L,
    val forceUpdateRequired: Boolean = false,
    val announcementBanner: String = "",
    val remoteCropOverride: Boolean = false,
    val cropX: Float = 0.04f,
    val cropY: Float = 0.11f,
    val cropW: Float = 0.24f,
    val cropH: Float = 0.22f
) {
    fun currentTrustedServerEpochMs(): Long {
        if (baseServerEpochMs <= 0L) return System.currentTimeMillis()
        return baseServerEpochMs + (SystemClock.elapsedRealtime() - baseElapsedRealtimeMs)
    }

    fun remainingSeconds(): Long {
        if (endTimeEpochMs <= 0L) return 0L
        return ((endTimeEpochMs - currentTrustedServerEpochMs()) / 1000L).coerceAtLeast(0L)
    }

    fun progressFraction(): Float {
        if (startTimeEpochMs <= 0L || endTimeEpochMs <= startTimeEpochMs) return 0.5f
        val now = currentTrustedServerEpochMs()
        val total = (endTimeEpochMs - startTimeEpochMs).toFloat()
        val done = (now - startTimeEpochMs).toFloat()
        return (done / total).coerceIn(0.05f, 0.99f)
    }
}

object RemoteControlManager {
    private const val RAW_CONFIG_URL =
        "https://raw.githubusercontent.com/jaytailor9395/CoC-Loot-Siren/main/remote_config.json"

    suspend fun fetchServerState(): RemoteServerState = withContext(Dispatchers.IO) {
        try {
            val nonce = "${System.currentTimeMillis()}_${SystemClock.elapsedRealtimeNanos()}"
            val conn = (URL("$RAW_CONFIG_URL?nocache=$nonce").openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                useCaches = false
                defaultUseCaches = false
                setRequestProperty("Cache-Control", "no-cache, no-store, must-revalidate, max-age=0")
                setRequestProperty("Pragma", "no-cache")
                connectTimeout = 4000
                readTimeout = 4000
            }

            if (conn.responseCode != 200) {
                return@withContext RemoteServerState(isReachable = false)
            }

            val httpDateStr = conn.getHeaderField("Date")
            val serverEpoch = parseHttpDate(httpDateStr) ?: System.currentTimeMillis()
            val elapsedNow = SystemClock.elapsedRealtime()

            val body = conn.inputStream.bufferedReader().use { it.readText() }
            val json = JSONObject(body)

            val (startEpoch, _) = parseIstIsoTime(json.optString("start_time_ist", ""))
            val (endEpoch, istLabel) = parseIstIsoTime(json.optString("end_time_ist", ""))
            val minVer = json.optString("min_supported_version", "1.0")

            RemoteServerState(
                isReachable = true,
                maintenanceActive = json.optBoolean("maintenance_active", false),
                maintenanceBadge = json.optString("maintenance_badge", "🔧 SERVER UPGRADE"),
                maintenanceTitle = json.optString("maintenance_title", "Scheduled Maintenance"),
                maintenanceMessage = json.optString("maintenance_message", "App is temporarily offline for maintenance."),
                startTimeEpochMs = startEpoch,
                endTimeEpochMs = endEpoch,
                endTimeIstFormatted = istLabel,
                maintenanceFixes = jsonArrayToList(json.optJSONArray("maintenance_fixes")),
                adminBypassPin = json.optString("admin_bypass_pin", "9395"),
                postMaintenanceId = json.optString("post_maintenance_id", ""),
                postMaintenanceTitle = json.optString("post_maintenance_title", "Maintenance Complete! What's New"),
                postMaintenanceChanges = jsonArrayToList(json.optJSONArray("post_maintenance_changes")),
                forceTourTab = json.optInt("force_tour_tab", 0),
                baseServerEpochMs = serverEpoch,
                baseElapsedRealtimeMs = elapsedNow,
                forceUpdateRequired = isVersionOlder(AppUpdater.CURRENT_VERSION, minVer),
                announcementBanner = json.optString("announcement_banner", ""),
                remoteCropOverride = json.optBoolean("remote_crop_override", false),
                cropX = json.optDouble("crop_x", 0.04).toFloat(),
                cropY = json.optDouble("crop_y", 0.11).toFloat(),
                cropW = json.optDouble("crop_w", 0.24).toFloat(),
                cropH = json.optDouble("crop_h", 0.22).toFloat()
            )
        } catch (_: Exception) {
            RemoteServerState(isReachable = false)
        }
    }

    private fun jsonArrayToList(arr: JSONArray?): List<String> {
        if (arr == null) return emptyList()
        val list = mutableListOf<String>()
        for (i in 0 until arr.length()) {
            val item = arr.optString(i)
            if (item.isNotBlank()) list.add(item)
        }
        return list
    }

    private fun parseHttpDate(header: String?): Long? {
        if (header.isNullOrBlank()) return null
        return try {
            SimpleDateFormat("EEE, dd MMM yyyy HH:mm:ss zzz", Locale.US).apply {
                timeZone = TimeZone.getTimeZone("GMT")
            }.parse(header)?.time
        } catch (_: Exception) {
            null
        }
    }

    private fun parseIstIsoTime(iso: String): Pair<Long, String> {
        if (iso.isBlank()) return Pair(0L, "Until Admin Re-enables")
        return try {
            val zdt = ZonedDateTime.parse(iso)
            val istZdt = zdt.withZoneSameInstant(ZoneId.of("Asia/Kolkata"))
            val formatted = istZdt.format(DateTimeFormatter.ofPattern("dd MMM yyyy, hh:mm:ss a 'IST'"))
            Pair(istZdt.toInstant().toEpochMilli(), formatted)
        } catch (_: Exception) {
            Pair(0L, iso)
        }
    }

    private fun isVersionOlder(current: String, minimum: String): Boolean {
        return try {
            val cParts = current.split(".").map { it.toIntOrNull() ?: 0 }
            val mParts = minimum.split(".").map { it.toIntOrNull() ?: 0 }
            for (i in 0 until maxOf(cParts.size, mParts.size)) {
                val c = cParts.getOrElse(i) { 0 }
                val m = mParts.getOrElse(i) { 0 }
                if (c < m) return true
                if (c > m) return false
            }
            false
        } catch (_: Exception) {
            false
        }
    }
}
