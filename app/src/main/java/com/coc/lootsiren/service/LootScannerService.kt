package com.coc.lootsiren.service

import android.app.*
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.Bitmap
import android.graphics.PixelFormat
import android.hardware.camera2.CameraManager
import android.hardware.display.DisplayManager
import android.hardware.display.VirtualDisplay
import android.media.*
import android.media.projection.MediaProjection
import android.media.projection.MediaProjectionManager
import android.os.*
import android.speech.tts.TextToSpeech
import androidx.core.app.NotificationCompat
import com.coc.lootsiren.data.LootConfig
import com.coc.lootsiren.data.PrefsManager
import com.coc.lootsiren.ocr.LootOcrEngine
import com.coc.lootsiren.ocr.ParsedLoot
import com.coc.lootsiren.ui.overlay.FloatingHudManager
import com.coc.lootsiren.utils.AppUtils
import kotlinx.coroutines.*
import java.util.Locale

class LootScannerService : Service(), TextToSpeech.OnInitListener {

    companion object {
        const val ACTION_START = "ACTION_START"
        const val ACTION_STOP = "ACTION_STOP"
        const val EXTRA_RESULT_CODE = "RESULT_CODE"
        const val EXTRA_DATA = "DATA"
        var isRunning = false
    }

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private lateinit var prefs: PrefsManager
    private lateinit var hud: FloatingHudManager
    private val ocrEngine = LootOcrEngine()

    private var config = LootConfig()
    private var isPaused = false
    private var consecutiveHits = 0

    private var mediaProjection: MediaProjection? = null
    private var virtualDisplay: VirtualDisplay? = null
    private var imageReader: ImageReader? = null

    private var ringtone: Ringtone? = null
    private var tts: TextToSpeech? = null
    private var ttsReady = false

    override fun onCreate() {
        super.onCreate()
        isRunning = true
        prefs = PrefsManager(this)
        tts = TextToSpeech(this, this)

        hud = FloatingHudManager(
            context = this,
            prefs = prefs,
            onTogglePause = {
                isPaused = !isPaused
                isPaused
            },
            onStopSiren = { stopAlerts() },
            onStopService = { stopSelf() }
        )

        serviceScope.launch {
            prefs.configFlow.collect {
                config = it
                withContext(Dispatchers.Main) { hud.updateConfig(it) }
            }
        }
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            tts?.language = Locale.US
            ttsReady = true
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopSelf()
            return START_NOT_STICKY
        }

        startForegroundNotification()
        hud.showBubble()

        val resultCode = intent?.getIntExtra(EXTRA_RESULT_CODE, Activity.RESULT_CANCELED) ?: Activity.RESULT_CANCELED
        val data: Intent? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            intent?.getParcelableExtra(EXTRA_DATA, Intent::class.java)
        } else {
            @Suppress("DEPRECATION")
            intent?.getParcelableExtra(EXTRA_DATA)
        }

        if (resultCode == Activity.RESULT_OK && data != null) {
            setupScreenCapture(resultCode, data)
            startScanLoop()
        }

        return START_STICKY
    }

    private fun startForegroundNotification() {
        val channelId = "coc_loot_scanner_channel"
        val nm = getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(
            NotificationChannel(channelId, "CoC Live Loot Scanner", NotificationManager.IMPORTANCE_LOW)
        )
        val notif = NotificationCompat.Builder(this, channelId)
            .setContentTitle("CoC Loot Siren Active")
            .setContentText("Scanning live loot via Floating HUD")
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .build()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(101, notif, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION)
        } else {
            startForeground(101, notif)
        }
    }

    private fun setupScreenCapture(resultCode: Int, data: Intent) {
        val mpm = getSystemService(Context.MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
        mediaProjection = mpm.getMediaProjection(resultCode, data)

        val metrics = resources.displayMetrics
        val width = metrics.widthPixels
        val height = metrics.heightPixels
        val density = metrics.densityDpi

        imageReader = ImageReader.newInstance(width, height, PixelFormat.RGBA_8888, 2)
        virtualDisplay = mediaProjection?.createVirtualDisplay(
            "CoCLootCapture",
            width,
            height,
            density,
            DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,
            imageReader?.surface,
            null,
            null
        )
    }

    private fun startScanLoop() {
        serviceScope.launch {
            while (isActive) {
                delay(config.scanIntervalMs)
                if (isPaused) continue

                val frame = captureCroppedFrame() ?: continue
                val loot = ocrEngine.analyzeBitmap(frame)
                frame.recycle()

                withContext(Dispatchers.Main) {
                    hud.updateLiveLoot(loot, isPaused)
                }

                if (matchesTarget(loot)) {
                    consecutiveHits++
                    if (consecutiveHits >= 2) {
                        consecutiveHits = 0
                        withContext(Dispatchers.Main) { triggerAlerts(loot) }
                        delay(8000)
                        withContext(Dispatchers.Main) { stopAlerts() }
                    }
                } else {
                    consecutiveHits = 0
                }
            }
        }
    }

    private fun captureCroppedFrame(): Bitmap? {
        val image = imageReader?.acquireLatestImage() ?: return null
        return try {
            val plane = image.planes[0]
            val buffer = plane.buffer
            val pixelStride = plane.pixelStride
            val rowStride = plane.rowStride
            val rowPadding = rowStride - pixelStride * image.width

            val fullBitmap = Bitmap.createBitmap(
                image.width + rowPadding / pixelStride,
                image.height,
                Bitmap.Config.ARGB_8888
            )
            fullBitmap.copyPixelsFromBuffer(buffer)

            val cx = (image.width * config.cropX).toInt().coerceIn(0, image.width - 10)
            val cy = (image.height * config.cropY).toInt().coerceIn(0, image.height - 10)
            val cw = (image.width * config.cropW).toInt().coerceIn(10, image.width - cx)
            val ch = (image.height * config.cropH).toInt().coerceIn(10, image.height - cy)

            val cropped = Bitmap.createBitmap(fullBitmap, cx, cy, cw, ch)
            fullBitmap.recycle()
            cropped
        } catch (e: Exception) {
            null
        } finally {
            image.close()
        }
    }

    private fun matchesTarget(loot: ParsedLoot): Boolean {
        val gOk = loot.gold >= config.minGold
        val eOk = loot.elixir >= config.minElixir
        val dOk = loot.darkElixir >= config.minDark
        return if (config.useOrLogic) (gOk || eOk || dOk) else (gOk && eOk)
    }

    private fun triggerAlerts(loot: ParsedLoot) {
        hud.showJackpotBanner(loot)

        // 1. Siren Audio (Bypass silent mode via STREAM_ALARM)
        try {
            val alarmUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
            ringtone = RingtoneManager.getRingtone(applicationContext, alarmUri)?.apply {
                audioAttributes = AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ALARM)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
                play()
            }
        } catch (_: Exception) {}

        // 2. Voice TTS Announcer
        if (config.ttsEnabled && ttsReady) {
            val msg = "Jackpot loot! ${AppUtils.formatCompact(loot.gold)} Gold, ${AppUtils.formatCompact(loot.elixir)} Elixir"
            tts?.speak(msg, TextToSpeech.QUEUE_FLUSH, null, "LOOT_TTS")
        }

        // 3. Vibration
        if (config.vibrateEnabled) {
            val vib = getSystemService(Vibrator::class.java)
            vib?.vibrate(VibrationEffect.createWaveform(longArrayOf(0, 400, 200, 400), 0))
        }

        // 4. Flashlight Blink
        if (config.flashEnabled) {
            try {
                val cam = getSystemService(CameraManager::class.java)
                val id = cam.cameraIdList.firstOrNull()
                if (id != null) cam.setTorchMode(id, true)
            } catch (_: Exception) {}
        }
    }

    private fun stopAlerts() {
        try { ringtone?.stop() } catch (_: Exception) {}
        try { getSystemService(Vibrator::class.java)?.cancel() } catch (_: Exception) {}
        try {
            val cam = getSystemService(CameraManager::class.java)
            val id = cam.cameraIdList.firstOrNull()
            if (id != null) cam.setTorchMode(id, false)
        } catch (_: Exception) {}
        hud.dismissJackpotBanner()
    }

    override fun onDestroy() {
        isRunning = false
        stopAlerts()
        hud.destroyAll()
        serviceScope.cancel()
        virtualDisplay?.release()
        imageReader?.close()
        mediaProjection?.stop()
        tts?.shutdown()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
