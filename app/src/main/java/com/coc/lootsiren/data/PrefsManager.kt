package com.coc.lootsiren.data

import android.content.Context
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

val Context.dataStore by preferencesDataStore(name = "coc_loot_prefs")

data class LootConfig(
    val onboardingDone: Boolean = false,
    val lastSeenMaintenanceId: String = "",
    val minGold: Int = 800000,
    val minElixir: Int = 800000,
    val minDark: Int = 6000,
    val minTrophies: Int = 25,
    val useOrLogic: Boolean = false,
    val sirenMode: Int = 1,
    val customSirenUri: String = "",
    val ttsEnabled: Boolean = true,
    val flashEnabled: Boolean = true,
    val vibrateEnabled: Boolean = true,
    val vibePattern: Int = 0,
    val headphoneOnly: Boolean = false,
    val scanIntervalMs: Long = 1500L,
    val thLevel: Int = 14,
    val autoScreenshot: Boolean = true,
    val afkTimeoutMin: Int = 5,
    val bubbleAlpha: Float = 0.92f,
    val cropX: Float = 0.04f,
    val cropY: Float = 0.11f,
    val cropW: Float = 0.24f,
    val cropH: Float = 0.22f
) {
    fun toShareCode(): String = "COC#$minGold#$minElixir#$minDark#$minTrophies#${if (useOrLogic) 1 else 0}"
}

class PrefsManager(private val context: Context) {
    companion object {
        val ONBOARDING_DONE = booleanPreferencesKey("onboarding_done")
        val LAST_MAINT_ID = stringPreferencesKey("last_maint_id")
        val MIN_GOLD = intPreferencesKey("min_gold")
        val MIN_ELIXIR = intPreferencesKey("min_elixir")
        val MIN_DARK = intPreferencesKey("min_dark")
        val MIN_TROPHIES = intPreferencesKey("min_trophies")
        val USE_OR_LOGIC = booleanPreferencesKey("use_or_logic")
        val SIREN_MODE = intPreferencesKey("siren_mode")
        val CUSTOM_SIREN_URI = stringPreferencesKey("custom_siren_uri")
        val TTS_ENABLED = booleanPreferencesKey("tts_enabled")
        val FLASH_ENABLED = booleanPreferencesKey("flash_enabled")
        val VIBRATE_ENABLED = booleanPreferencesKey("vibrate_enabled")
        val VIBE_PATTERN = intPreferencesKey("vibe_pattern")
        val HEADPHONE_ONLY = booleanPreferencesKey("headphone_only")
        val SCAN_INTERVAL = longPreferencesKey("scan_interval")
        val TH_LEVEL = intPreferencesKey("th_level")
        val AUTO_SCREENSHOT = booleanPreferencesKey("auto_screenshot")
        val AFK_TIMEOUT = intPreferencesKey("afk_timeout")
        val BUBBLE_ALPHA = floatPreferencesKey("bubble_alpha")
        val CROP_X = floatPreferencesKey("crop_x")
        val CROP_Y = floatPreferencesKey("crop_y")
        val CROP_W = floatPreferencesKey("crop_w")
        val CROP_H = floatPreferencesKey("crop_h")
    }

    val configFlow: Flow<LootConfig> = context.dataStore.data.map { p ->
        LootConfig(
            onboardingDone = p[ONBOARDING_DONE] ?: false,
            lastSeenMaintenanceId = p[LAST_MAINT_ID] ?: "",
            minGold = p[MIN_GOLD] ?: 800000,
            minElixir = p[MIN_ELIXIR] ?: 800000,
            minDark = p[MIN_DARK] ?: 6000,
            minTrophies = p[MIN_TROPHIES] ?: 25,
            useOrLogic = p[USE_OR_LOGIC] ?: false,
            sirenMode = p[SIREN_MODE] ?: 1,
            customSirenUri = p[CUSTOM_SIREN_URI] ?: "",
            ttsEnabled = p[TTS_ENABLED] ?: true,
            flashEnabled = p[FLASH_ENABLED] ?: true,
            vibrateEnabled = p[VIBRATE_ENABLED] ?: true,
            vibePattern = p[VIBE_PATTERN] ?: 0,
            headphoneOnly = p[HEADPHONE_ONLY] ?: false,
            scanIntervalMs = p[SCAN_INTERVAL] ?: 1500L,
            thLevel = p[TH_LEVEL] ?: 14,
            autoScreenshot = p[AUTO_SCREENSHOT] ?: true,
            afkTimeoutMin = p[AFK_TIMEOUT] ?: 5,
            bubbleAlpha = p[BUBBLE_ALPHA] ?: 0.92f,
            cropX = p[CROP_X] ?: 0.04f,
            cropY = p[CROP_Y] ?: 0.11f,
            cropW = p[CROP_W] ?: 0.24f,
            cropH = p[CROP_H] ?: 0.22f
        )
    }

    suspend fun setLastSeenMaintenanceId(id: String) { context.dataStore.edit { it[LAST_MAINT_ID] = id } }
    suspend fun setOnboardingDone(done: Boolean) {
        context.dataStore.edit { it[ONBOARDING_DONE] = done }
    }

    suspend fun updateTargets(gold: Int, elixir: Int, dark: Int, trophies: Int, orLogic: Boolean) {
        context.dataStore.edit {
            it[MIN_GOLD] = gold
            it[MIN_ELIXIR] = elixir
            it[MIN_DARK] = dark
            it[MIN_TROPHIES] = trophies
            it[USE_OR_LOGIC] = orLogic
        }
    }

    suspend fun importShareCode(code: String): Boolean {
        val parts = code.trim().split("#")
        if (parts.size < 6 || parts[0] != "COC") return false
        val g = parts[1].toIntOrNull() ?: return false
        val e = parts[2].toIntOrNull() ?: return false
        val d = parts[3].toIntOrNull() ?: return false
        val t = parts[4].toIntOrNull() ?: return false
        val orMode = parts[5] == "1"
        updateTargets(g, e, d, t, orMode)
        return true
    }

    suspend fun updateAlerts(sirenMode: Int, tts: Boolean, flash: Boolean, vibrate: Boolean, vibePattern: Int, headphone: Boolean) {
        context.dataStore.edit {
            it[SIREN_MODE] = sirenMode
            it[TTS_ENABLED] = tts
            it[FLASH_ENABLED] = flash
            it[VIBRATE_ENABLED] = vibrate
            it[VIBE_PATTERN] = vibePattern
            it[HEADPHONE_ONLY] = headphone
        }
    }

    suspend fun setCustomSiren(uri: String) {
        context.dataStore.edit { it[CUSTOM_SIREN_URI] = uri }
    }

    suspend fun updateProSettings(interval: Long, th: Int, screenshot: Boolean, afkMin: Int, alpha: Float) {
        context.dataStore.edit {
            it[SCAN_INTERVAL] = interval
            it[TH_LEVEL] = th
            it[AUTO_SCREENSHOT] = screenshot
            it[AFK_TIMEOUT] = afkMin
            it[BUBBLE_ALPHA] = alpha
        }
    }

    suspend fun updateCrop(x: Float, y: Float, w: Float, h: Float) {
        context.dataStore.edit {
            it[CROP_X] = x.coerceIn(0f, 0.9f)
            it[CROP_Y] = y.coerceIn(0f, 0.9f)
            it[CROP_W] = w.coerceIn(0.08f, 1f - it[CROP_X]!!)
            it[CROP_H] = h.coerceIn(0.08f, 1f - it[CROP_Y]!!)
        }
    }

    suspend fun resetCropDefault() {
        updateCrop(0.04f, 0.11f, 0.24f, 0.22f)
    }
}
