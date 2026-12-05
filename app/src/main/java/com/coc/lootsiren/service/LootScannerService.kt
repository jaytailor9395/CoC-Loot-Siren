package com.coc.lootsiren.service

import android.app.*
import android.content.ContentValues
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
import android.provider.MediaStore
import android.speech.tts.TextToSpeech
import androidx.core.app.NotificationCompat
import com.coc.lootsiren.MainActivity
import com.coc.lootsiren.data.LootConfig
import com.coc.lootsiren.data.LootHistoryStore
import com.coc.lootsiren.data.PrefsManager
import com.coc.lootsiren.ocr.LootOcrEngine
import com.coc.lootsiren.ocr.ParsedLoot
import com.coc.lootsiren.ui.overlay.FloatingHudManager
import com.coc.lootsiren.ui.overlay.GlobalHudHolder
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
        @Volatile var isRunning = false
    }

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private lateinit var prefs: PrefsManager
    private lateinit var hud: FloatingHudManager
    private lateinit var sirenEngine: SirenAudioEngine
    private val ocrEngine = LootOcrEngine()

    private var config = LootConfig()
    private var isPaused = false
    private var lastWidth = 0
    private var lastHeight = 0
    private var lastFrameSig = ""
    private var lastAlertedSig = ""

    private var mediaProjection: MediaProjection? = null
    private var virtualDisplay: VirtualDisplay? = null
    private var imageReader: ImageReader? = null

    private var tts: TextToSpeech? = null
    private var ttsReady = false

    private val projectionCallback = object : MediaProjection.Callback() {
        override fun onStop() {
            stopSelf()
        }
    }

    override fun onCreate() {
        super.onCreate()
        isRunning = true
        prefs = PrefsManager(applicationContext)
        sirenEngine = SirenAudioEngine(applicationContext)
        tts = TextToSpeech(applicationContext, this)

        GlobalHudHolder.destroy()
        hud = GlobalHudHolder.getOrCreate(
            context = applicationContext,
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
                hud.updateConfig(it)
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
        rebuildVirtualDisplayIfSizeChanged()
        hud.showBubble(forceRecreate = true)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        startForegroundNotification()

        if (intent?.action == ACTION_STOP) {
            stopSelf()
            return START_NOT_STICKY
        }

        hud.showBubble(forceRecreate = true)

        if (intent?.action == ACTION_SHOW_HUD) return START_STICKY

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
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            nm.createNotificationChannel(
                NotificationChannel(channelId, "CoC Live Loot Scanner", NotificationManager.IMPORTANCE_LOW)
            )
        }

        val showHudIntent = PendingIntent.getService(
            this, 101,
            Intent(this, LootScannerService::class.java).apply { action = ACTION_SHOW_HUD },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val stopIntent = PendingIntent.getService(
            this, 102,
            Intent(this, LootScannerService::class.java).apply { action = ACTION_STOP },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val openAppIntent = PendingIntent.getActivity(
            this, 103,
            Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notif = NotificationCompat.Builder(this, channelId)
            .setContentTitle("🎯 LootSiren CoC Active")
            .setContentText("Tap 'Show Overlay' to bring floating pill on top")
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentIntent(openAppIntent)
            .addAction(android.R.drawable.ic_menu_view, "Show Overlay", showHudIntent)
            .addAction(android.R.drawable.ic_menu_close_clear_cancel, "Stop Radar", stopIntent)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .build()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(101, notif, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION)
        } else {
            startForeground(101, notif)
        }
    }

    private fun setupScreenCapture(resultCode: Int, data: Intent) {
        try {
            val mpm = getSystemService(Context.MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
            mediaProjection?.stop()
            mediaProjection = mpm.getMediaProjection(resultCode, data)?.apply {
                registerCallback(projectionCallback, Handler(Looper.getMainLooper()))
            }
            rebuildVirtualDisplayIfSizeChanged()
        } catch (_: Exception) {
            stopSelf()
        }
    }

    private fun rebuildVirtualDisplayIfSizeChanged() {
        val mp = mediaProjection ?: return
        val metrics = resources.displayMetrics
        val width = metrics.widthPixels.coerceAtLeast(100)
        val height = metrics.heightPixels.coerceAtLeast(100)
        if (width == lastWidth && height == lastHeight && virtualDisplay != null) return

        lastWidth = width
        lastHeight = height
        try {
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
                Handler(Looper.getMainLooper())
            )
        } catch (_: Exception) {}
    }

    private fun startScanLoop() {
        serviceScope.launch {
            while (isActive) {
                delay(config.scanIntervalMs.coerceAtLeast(400L))
                if (isPaused) continue

                withContext(Dispatchers.Main) {
                    rebuildVirtualDisplayIfSizeChanged()
                    hud.showBubble(forceRecreate = false)
                }

                val pair = captureFullAndCroppedFrame() ?: continue
                val fullBmp = pair.first
                val cropBmp = pair.second

                try {
                    val loot = ocrEngine.analyzeBitmap(cropBmp)
                    val sig = "${loot.gold}-${loot.elixir}"
                    if (sig != lastFrameSig && (loot.gold > 0 || loot.elixir > 0)) {
                        lastFrameSig = sig
                    }

                    LootHistoryStore.recordScan(loot.gold, loot.elixir)
                    hud.updateLiveLoot(loot, isPaused)

                    if (matchesTarget(loot) && sig != lastAlertedSig) {
                        lastAlertedSig = sig
                        LootHistoryStore.addJackpot(loot.gold, loot.elixir, loot.darkElixir)
                        if (config.autoScreenshot && !fullBmp.isRecycled) {
                            saveJackpotScreenshot(fullBmp)
                        }
                        triggerAlerts(loot)
                        delay(7000)
                        stopAlerts()
                    }
                } catch (_: Exception) {
                } finally {
                    if (!cropBmp.isRecycled) cropBmp.recycle()
                    if (!fullBmp.isRecycled) fullBmp.recycle()
                }
            }
        }
    }

    private fun captureFullAndCroppedFrame(): Pair<Bitmap, Bitmap>? {
        val image = try { imageReader?.acquireLatestImage() } catch (_: Exception) { null } ?: return null
        return try {
            if (image.width <= 20 || image.height <= 20) return null
            val plane = image.planes[0]
            val buffer = plane.buffer
            val pixelStride = plane.pixelStride
            val rowStride = plane.rowStride
            val rowPadding = rowStride - pixelStride * image.width

            val fullBitmap = Bitmap.createBitmap(
                (image.width + rowPadding / pixelStride).coerceAtLeast(image.width),
                image.height,
                Bitmap.Config.ARGB_8888
            )
            fullBitmap.copyPixelsFromBuffer(buffer)

            val cx = (image.width * config.cropX).toInt().coerceIn(0, (image.width - 20).coerceAtLeast(0))
            val cy = (image.height * config.cropY).toInt().coerceIn(0, (image.height - 20).coerceAtLeast(0))
            val cw = (image.width * config.cropW).toInt().coerceIn(10, (image.width - cx).coerceAtLeast(10))
            val ch = (image.height * config.cropH).toInt().coerceIn(10, (image.height - cy).coerceAtLeast(10))

            val cropped = Bitmap.createBitmap(fullBitmap, cx, cy, cw, ch)
            Pair(fullBitmap, cropped)
        } catch (_: Exception) {
            null
        } finally {
            try { image.close() } catch (_: Exception) {}
        }
    }

    private fun saveJackpotScreenshot(bitmap: Bitmap) {
        try {
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, "CoC_Jackpot_${System.currentTimeMillis()}.jpg")
                put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/CoCLootSiren")
                }
            }
            val uri = contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
            uri?.let {
                contentResolver.openOutputStream(it)?.use { out ->
                    bitmap.compress(Bitmap.CompressFormat.JPEG, 85, out)
                }
            }
        } catch (_: Exception) {}
    }

    private fun matchesTarget(loot: ParsedLoot): Boolean {
        if (loot.gold < 10000 && loot.elixir < 10000) return false
        val gOk = loot.gold >= config.minGold
        val eOk = loot.elixir >= config.minElixir
        val dOk = loot.darkElixir >= config.minDark
        return if (config.useOrLogic) (gOk || eOk || dOk) else (gOk && eOk)
    }

    private fun triggerAlerts(loot: ParsedLoot) {
        hud.showJackpotBanner(loot)
        sirenEngine.startSiren(config.sirenMode, config.headphoneOnly, config.customSirenUri)

        if (config.ttsEnabled && ttsReady) {
            val msg = "Jackpot loot! ${AppUtils.formatCompact(loot.gold)} Gold, ${AppUtils.formatCompact(loot.elixir)} Elixir"
            tts?.speak(msg, TextToSpeech.QUEUE_FLUSH, null, "LOOT_TTS")
        }

        if (config.vibrateEnabled) {
            val vib = getSystemService(Vibrator::class.java)
            val pattern = when (config.vibePattern) {
                1 -> longArrayOf(0, 150, 100, 150, 500)
                2 -> longArrayOf(0, 800, 200)
                else -> longArrayOf(0, 400, 200, 400)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vib?.vibrate(VibrationEffect.createWaveform(pattern, 0))
            } else {
                @Suppress("DEPRECATION")
                vib?.vibrate(pattern, 0)
            }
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
        GlobalHudHolder.destroy()
        serviceScope.cancel()
        try { virtualDisplay?.release() } catch (_: Exception) {}
        try { imageReader?.close() } catch (_: Exception) {}
        try { mediaProjection?.unregisterCallback(projectionCallback) } catch (_: Exception) {}
        try { mediaProjection?.stop() } catch (_: Exception) {}
        try { tts?.shutdown() } catch (_: Exception) {}
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
