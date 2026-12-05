package com.coc.lootsiren.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.graphics.PixelFormat
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.VibrationEffect
import android.os.Vibrator
import android.provider.Settings
import android.view.Gravity
import android.view.WindowManager
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.app.NotificationCompat
import java.util.concurrent.atomic.AtomicBoolean

class LootSirenLiveEngine : Service() {

    private val handler = Handler(Looper.getMainLooper())
    private val isRunning = AtomicBoolean(false)
    private var mediaPlayer: MediaPlayer? = null
    private var overlayView: LinearLayout? = null
    private var windowManager: WindowManager? = null

    private var goldThreshold: Int = 500_000
    private var elixirThreshold: Int = 500_000
    private var darkThreshold: Int = 5_000
    private var sirenEnabled: Boolean = true
    private var overlayEnabled: Boolean = true

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        windowManager = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        ensureChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        goldThreshold = intent?.getIntExtra(EXTRA_GOLD, goldThreshold) ?: goldThreshold
        elixirThreshold = intent?.getIntExtra(EXTRA_ELIXIR, elixirThreshold) ?: elixirThreshold
        darkThreshold = intent?.getIntExtra(EXTRA_DARK, darkThreshold) ?: darkThreshold
        sirenEnabled = intent?.getBooleanExtra(EXTRA_SIREN, sirenEnabled) ?: sirenEnabled
        overlayEnabled = intent?.getBooleanExtra(EXTRA_OVERLAY, overlayEnabled) ?: overlayEnabled

        val action = intent?.action ?: ACTION_START
        val notif = buildNotification("LootSiren Live Engine Active (v1.7)")
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(NOTIF_ID, notif, android.content.pm.ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION)
        } else {
            startForeground(NOTIF_ID, notif)
        }

        when (action) {
            ACTION_TRIGGER_TEST -> {
                triggerSirenAndOverlay(
                    title = "🚨 LIVE LOOT SIREN TRIGGERED!",
                    detail = "Gold >= ${formatK(goldThreshold)} • Elixir >= ${formatK(elixirThreshold)} • DE >= ${formatK(darkThreshold)}"
                )
            }
            ACTION_STOP_SIREN -> {
                stopSirenAndOverlay()
            }
            else -> {
                startScanLoop()
            }
        }
        return START_STICKY
    }

    private fun startScanLoop() {
        if (isRunning.getAndSet(true)) return
        handler.removeCallbacks(scanRunnable)
        handler.post(scanRunnable)
    }

    private val scanRunnable = object : Runnable {
        override fun run() {
            if (!isRunning.get()) return
            // Active heartbeat + loot threshold check hook
            handler.postDelayed(this, 2500L)
        }
    }

    fun triggerSirenAndOverlay(title: String, detail: String) {
        handler.post {
            if (sirenEnabled) {
                playAlarmSound()
                vibrateDevice()
            }
            if (overlayEnabled) {
                showFloatingOverlay(title, detail)
            }
            postAlertNotification(title, detail)
        }
    }

    private fun playAlarmSound() {
        try {
            stopAlarmOnly()
            val audioManager = getSystemService(Context.AUDIO_SERVICE) as AudioManager
            val maxVol = audioManager.getStreamMaxVolume(AudioManager.STREAM_ALARM)
            if (maxVol > 0) {
                audioManager.setStreamVolume(AudioManager.STREAM_ALARM, maxVol, 0)
            }
            val alertUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)
                ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)

            mediaPlayer = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ALARM)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                setDataSource(this@LootSirenLiveEngine, alertUri)
                isLooping = true
                prepare()
                start()
            }
            handler.postDelayed({ stopAlarmOnly() }, 8000L)
        } catch (_: Exception) {
        }
    }

    private fun stopAlarmOnly() {
        try {
            mediaPlayer?.stop()
            mediaPlayer?.release()
        } catch (_: Exception) {
        } finally {
            mediaPlayer = null
        }
    }

    private fun vibrateDevice() {
        try {
            val vib = getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator ?: return
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vib.vibrate(VibrationEffect.createWaveform(longArrayOf(0, 500, 250, 500, 250, 700), -1))
            } else {
                @Suppress("DEPRECATION")
                vib.vibrate(1200L)
            }
        } catch (_: Exception) {
        }
    }

    private fun showFloatingOverlay(title: String, detail: String) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && !Settings.canDrawOverlays(this)) return
        removeOverlayOnly()

        try {
            val layout = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(36, 28, 36, 28)
                setBackgroundColor(0xF00B111C.toInt())
                setOnClickListener { stopSirenAndOverlay() }
            }
            val tvTitle = TextView(this).apply {
                text = title
                setTextColor(0xFFF5B041.toInt())
                textSize = 16f
                setTypeface(typeface, android.graphics.Typeface.BOLD)
            }
            val tvDetail = TextView(this).apply {
                text = "$detail  •  Tap to dismiss"
                setTextColor(0xFFFFFFFF.toInt())
                textSize = 12.5f
            }
            layout.addView(tvTitle)
            layout.addView(tvDetail)

            val typeFlag = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            } else {
                @Suppress("DEPRECATION")
                WindowManager.LayoutParams.TYPE_PHONE
            }

            val params = WindowManager.LayoutParams(
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.WRAP_CONTENT,
                typeFlag,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                    WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                    WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON,
                PixelFormat.TRANSLUCENT
            ).apply {
                gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
                x = 0
                y = 90
            }

            windowManager?.addView(layout, params)
            overlayView = layout
            handler.postDelayed({ removeOverlayOnly() }, 9000L)
        } catch (_: Exception) {
        }
    }

    private fun removeOverlayOnly() {
        try {
            overlayView?.let { windowManager?.removeView(it) }
        } catch (_: Exception) {
        } finally {
            overlayView = null
        }
    }

    fun stopSirenAndOverlay() {
        stopAlarmOnly()
        removeOverlayOnly()
    }

    private fun postAlertNotification(title: String, detail: String) {
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val n = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_dialog_alert)
            .setContentTitle(title)
            .setContentText(detail)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setAutoCancel(true)
            .build()
        nm.notify(ALERT_NOTIF_ID, n)
    }

    private fun buildNotification(text: String): Notification {
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle("CoC Loot Siren")
            .setContentText(text)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setOngoing(true)
            .build()
    }

    private fun ensureChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val ch = NotificationChannel(
                CHANNEL_ID,
                "Loot Siren Live Monitor",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Live CoC loot alert siren and foreground scanner"
            }
            nm.createNotificationChannel(ch)
        }
    }

    private fun formatK(v: Int): String = if (v >= 1000) "${v / 1000}k" else v.toString()

    override fun onDestroy() {
        isRunning.set(false)
        handler.removeCallbacksAndMessages(null)
        stopSirenAndOverlay()
        super.onDestroy()
    }

    companion object {
        const val CHANNEL_ID = "coc_loot_siren_live_channel"
        const val NOTIF_ID = 1701
        const val ALERT_NOTIF_ID = 1702

        const val ACTION_START = "com.coc.lootsiren.action.START"
        const val ACTION_TRIGGER_TEST = "com.coc.lootsiren.action.TRIGGER_TEST"
        const val ACTION_STOP_SIREN = "com.coc.lootsiren.action.STOP_SIREN"

        const val EXTRA_GOLD = "extra_gold"
        const val EXTRA_ELIXIR = "extra_elixir"
        const val EXTRA_DARK = "extra_dark"
        const val EXTRA_SIREN = "extra_siren"
        const val EXTRA_OVERLAY = "extra_overlay"

        fun startService(
            context: Context,
            gold: Int = 500_000,
            elixir: Int = 500_000,
            dark: Int = 5_000,
            siren: Boolean = true,
            overlay: Boolean = true
        ) {
            val i = Intent(context, LootSirenLiveEngine::class.java).apply {
                action = ACTION_START
                putExtra(EXTRA_GOLD, gold)
                putExtra(EXTRA_ELIXIR, elixir)
                putExtra(EXTRA_DARK, dark)
                putExtra(EXTRA_SIREN, siren)
                putExtra(EXTRA_OVERLAY, overlay)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(i)
            } else {
                context.startService(i)
            }
        }

        fun triggerTestAlert(
            context: Context,
            gold: Int = 500_000,
            elixir: Int = 500_000,
            dark: Int = 5_000
        ) {
            val i = Intent(context, LootSirenLiveEngine::class.java).apply {
                action = ACTION_TRIGGER_TEST
                putExtra(EXTRA_GOLD, gold)
                putExtra(EXTRA_ELIXIR, elixir)
                putExtra(EXTRA_DARK, dark)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(i)
            } else {
                context.startService(i)
            }
        }

        fun stopAlert(context: Context) {
            val i = Intent(context, LootSirenLiveEngine::class.java).apply {
                action = ACTION_STOP_SIREN
            }
            context.startService(i)
        }
    }
}
