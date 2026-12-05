package com.coc.lootsiren.utils

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.Ringtone
import android.media.RingtoneManager
import android.media.ToneGenerator
import android.net.Uri
import kotlinx.coroutines.*

class SirenAudioEngine(private val context: Context) {
    private var toneGen: ToneGenerator? = null
    private var ringtone: Ringtone? = null
    private var sirenJob: Job? = null

    fun startSiren(mode: Int, headphoneOnly: Boolean, customUriStr: String = "") {
        stopSiren()
        val am = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        if (headphoneOnly && !am.isWiredHeadsetOn && !am.isBluetoothA2dpOn) return

        val stream = if (headphoneOnly) AudioManager.STREAM_MUSIC else AudioManager.STREAM_ALARM
        toneGen = ToneGenerator(stream, 100)

        sirenJob = CoroutineScope(Dispatchers.Default).launch {
            while (isActive) {
                when (mode) {
                    1 -> {
                        toneGen?.startTone(ToneGenerator.TONE_CDMA_EMERGENCY_RINGBACK, 350)
                        delay(380)
                        toneGen?.startTone(ToneGenerator.TONE_CDMA_HIGH_L, 350)
                        delay(380)
                    }
                    2 -> {
                        toneGen?.startTone(ToneGenerator.TONE_SUP_ERROR, 200)
                        delay(250)
                    }
                    else -> {
                        withContext(Dispatchers.Main) {
                            if (ringtone == null) {
                                val uri = if (mode == 3 && customUriStr.isNotBlank()) {
                                    Uri.parse(customUriStr)
                                } else {
                                    RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                                }
                                ringtone = RingtoneManager.getRingtone(context, uri)?.apply {
                                    audioAttributes = AudioAttributes.Builder()
                                        .setUsage(if (headphoneOnly) AudioAttributes.USAGE_MEDIA else AudioAttributes.USAGE_ALARM)
                                        .build()
                                    play()
                                }
                            }
                        }
                        delay(1000)
                    }
                }
            }
        }
    }

    fun stopSiren() {
        sirenJob?.cancel()
        sirenJob = null
        try { toneGen?.release() } catch (_: Exception) {}
        toneGen = null
        try { ringtone?.stop() } catch (_: Exception) {}
        ringtone = null
    }
}
