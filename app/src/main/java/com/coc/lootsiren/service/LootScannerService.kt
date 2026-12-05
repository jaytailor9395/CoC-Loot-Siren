package com.coc.lootsiren.service

import android.app.*
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.PixelFormat
import android.hardware.camera2.CameraManager
import android.hardware.display.DisplayManager
import android.hardware.display.VirtualDisplay
import android.media.ImageReader
import android.media.projection.MediaProjection
import android.media.projection.MediaProjectionManager
import android.os.*
import android.speech.tts.TextToSpeech
import androidx.core.app.NotificationCompat
import com.coc.lootsiren.MainActivity
import com.coc.lootsiren.data.LootConfig
import com.coc.lootsiren.data.LootHistoryStore
import com.coc.lootsiren.data.PrefsManager
import com.coc.lootsiren.ocr.LootOcrEngine
import com.coc.lootsiren.ocr.ParsedLoot
import com.coc.lootsiren.ui.overlay.FloatingHudManager
import com.coc.lootsiren.utils.AppUtils
import com.coc.lootsiren.utils.SirenAudioEngine
import kotlinx.coroutines.*
import java.util.Locale

class LootScannerService : Service(), TextToSpeech.OnInitListener {

    companion object {
        const val ACTION_START = "ACTION_START"
        const val ACTION_STOP = "ACTION_STOP"
        const val ACTION_SHOW_HUD = "ACTION_SHOW_HUD"
        const val EXTRA_RESULT_CODE = "RESULT_CODE"
        const val EXTRA_DATA = "DATA"
        var isRunning = false
    }

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private lateinit var prefs: PrefsManager
    private lateinit var hud: FloatingHudManager
    private lateinit var sirenEngine: SirenAudioEngine
    private val ocrEngine = LootOcrEngine()

    private var config = LootConfig()
    private var isPaused = false
    private var consecutiveHits = 0
    private var lastWidth = 0
    private var lastHeight = 0

    private var mediaProjection: MediaProjection? = null
    private var virtualDisplay: VirtualDisplay? = null
    private var imageReader: ImageReader? = null

    private var tts: TextToSpeech? = null
    private var ttsReady = false

    override fun onCreate() {
        super.onCreate()
        isRunning = true
        prefs = PrefsManager(this)
        sirenEngine = SirenAudioEngine(this)
        tts = TextToSpeech(this, this)
        LootHistoryStore.resetSession()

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

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        // Re-bind VirtualDisplay when switching Portrait -> Landscape (CoC)
        rebuildVirtualDisplayIfSizeChanged()
        hud.destroyAll()
        hud.showBubble()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopSelf()
            return START_NOT_STICKY
        }

        startForegroundNotification()
        hud.showBubble()

        if (intent?.action == ACTION_SHOW_HUD) {
            return START_STICKY
        }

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

        val showHudIntent = PendingIntent.getService(
            this, 1,
            Intent(this, LootScannerService::class.java).apply { action = ACTION_SHOW_HUD },
            PendingIntent.FLAG_IMMUTABLE
        )
        val openAppIntent = PendingIntent.getActivity(
            this, 2,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE
        )

        val notif = NotificationCompat.Builder(this, channelId)
            .setContentTitle("🎯 CoC Loot Siren Active")
            .setContentText("Tap 'Show Overlay' if floating icon is hidden")
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentIntent(openAppIntent)
            .addAction(android.R.drawable.ic_menu_view, "Show Overlay", showHudIntent)
            .setOngoing(true)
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
        rebuildVirtualDisplayIfSizeChanged()
    }

    private fun rebuildVirtualDisplayIfSizeChanged() {
        val mp = mediaProjection ?: return
        val metrics = resources.displayMetrics
        val width = metrics.widthPixels
        val height = metrics.heightPixels
        if (width == lastWidth && height == lastHeight && virtualDisplay != null) return

        lastWidth = width
        lastHeight = height
        virtualDisplay?.release()
        imageReader?.close()

        imageReader = ImageReader.newInstance(width, height, PixelFormat.RGBA_8888, 2)
        virtualDisplay = mp.createVirtualDisplay(
            "CoCLootCapture",
            width,
            height,
            metrics.densityDpi,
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

                withContext(Dispatchers.Main) {
                    rebuildVirtualDisplayIfSizeChanged()
                    hud.showBubble()
                }

                val frame = captureCroppedFrame() ?: continue
                val loot = ocrEngine.analyzeBitmap(frame)
                frame.recycle()

                LootHistoryStore.recordScan(loot.gold, loot.elixir)

                withContext(Dispatchers.Main) {
                    hud.updateLiveLoot(loot, isPaused)
                }

                if (matchesTarget(loot)) {
                    consecutiveHits++
                    if (consecutiveHits >= 2) {
                        consecutiveHits = 0
                        LootHistoryStore.addJackpot(loot.gold, loot.elixir, loot.darkElixir)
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
        sirenEngine.startSiren(1, config.headphoneOnly)

        if (config.ttsEnabled && ttsReady) {
            val msg = "Jackpot loot! ${AppUtils.formatCompact(loot.gold)} Gold, ${AppUtils.formatCompact(loot.elixir)} Elixir"
            tts?.speak(msg, TextToSpeech.QUEUE_FLUSH, null, "LOOT_TTS")
        }

        if (config.vibrateEnabled) {
            val vib = getSystemService(Vibrator::class.java)
            vib?.vibrate(VibrationEffect.createWaveform(longArrayOf(0, 400, 200, 400), 0))
        }

        if (config.flashEnabled) {
            try {
                val cam = getSystemService(CameraManager::class.java)
                val id = cam.cameraIdList.firstOrNull()
                if (id != null) cam.setTorchMode(id, true)
            } catch (_: Exception) {}
        }
    }

    private fun stopAlerts() {
        sirenEngine.stopSiren()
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
