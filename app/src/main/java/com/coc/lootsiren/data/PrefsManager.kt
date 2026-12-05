package com.coc.lootsiren.data

import android.content.Context
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

val Context.dataStore by preferencesDataStore(name = "coc_loot_prefs")

data class LootConfig(
    val onboardingDone: Boolean = false,
    val minGold: Int = 800000,
    val minElixir: Int = 800000,
    val minDark: Int = 6000,
    val minTrophies: Int = 25,
    val useOrLogic: Boolean = false,
    val ttsEnabled: Boolean = true,
    val flashEnabled: Boolean = true,
    val vibrateEnabled: Boolean = true,
    val headphoneOnly: Boolean = false,
    val scanIntervalMs: Long = 1500L,
    val customSirenUri: String = "",
    val cropX: Float = 0.04f,
    val cropY: Float = 0.11f,
    val cropW: Float = 0.24f,
    val cropH: Float = 0.22f
)

class PrefsManager(private val context: Context) {
    companion object {
        val ONBOARDING_DONE = booleanPreferencesKey("onboarding_done")
        val MIN_GOLD = intPreferencesKey("min_gold")
        val MIN_ELIXIR = intPreferencesKey("min_elixir")
        val MIN_DARK = intPreferencesKey("min_dark")
        val MIN_TROPHIES = intPreferencesKey("min_trophies")
        val USE_OR_LOGIC = booleanPreferencesKey("use_or_logic")
        val TTS_ENABLED = booleanPreferencesKey("tts_enabled")
        val FLASH_ENABLED = booleanPreferencesKey("flash_enabled")
        val VIBRATE_ENABLED = booleanPreferencesKey("vibrate_enabled")
        val HEADPHONE_ONLY = booleanPreferencesKey("headphone_only")
        val SCAN_INTERVAL = longPreferencesKey("scan_interval")
        val CUSTOM_SIREN_URI = stringPreferencesKey("custom_siren_uri")
        val CROP_X = floatPreferencesKey("crop_x")
        val CROP_Y = floatPreferencesKey("crop_y")
        val CROP_W = floatPreferencesKey("crop_w")
        val CROP_H = floatPreferencesKey("crop_h")
    }

    val configFlow: Flow<LootConfig> = context.dataStore.data.map { p ->
        LootConfig(
            onboardingDone = p[ONBOARDING_DONE] ?: false,
            minGold = p[MIN_GOLD] ?: 800000,
            minElixir = p[MIN_ELIXIR] ?: 800000,
            minDark = p[MIN_DARK] ?: 6000,
            minTrophies = p[MIN_TROPHIES] ?: 25,
            useOrLogic = p[USE_OR_LOGIC] ?: false,
            ttsEnabled = p[TTS_ENABLED] ?: true,
            flashEnabled = p[FLASH_ENABLED] ?: true,
            vibrateEnabled = p[VIBRATE_ENABLED] ?: true,
            headphoneOnly = p[HEADPHONE_ONLY] ?: false,
            scanIntervalMs = p[SCAN_INTERVAL] ?: 1500L,
            customSirenUri = p[CUSTOM_SIREN_URI] ?: "",
            cropX = p[CROP_X] ?: 0.04f,
            cropY = p[CROP_Y] ?: 0.11f,
            cropW = p[CROP_W] ?: 0.24f,
            cropH = p[CROP_H] ?: 0.22f
        )
    }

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

    suspend fun updateAlerts(tts: Boolean, flash: Boolean, vibrate: Boolean, headphone: Boolean, interval: Long) {
        context.dataStore.edit {
            it[TTS_ENABLED] = tts
            it[FLASH_ENABLED] = flash
            it[VIBRATE_ENABLED] = vibrate
            it[HEADPHONE_ONLY] = headphone
            it[SCAN_INTERVAL] = interval
        }
    }

    suspend fun setCustomSiren(uri: String) {
        context.dataStore.edit { it[CUSTOM_SIREN_URI] = uri }
    }

    suspend fun updateCrop(x: Float, y: Float, w: Float, h: Float) {
        context.dataStore.edit {
            it[CROP_X] = x.coerceIn(0f, 0.9f)
            it[CROP_Y] = y.coerceIn(0f, 0.9f)
            it[CROP_W] = w.coerceIn(0.08f, 1f - it[CROP_X]!!)
            it[CROP_H] = h.coerceIn(0.08f, 1f - it[CROP_Y]!!)
        }
    }
}
