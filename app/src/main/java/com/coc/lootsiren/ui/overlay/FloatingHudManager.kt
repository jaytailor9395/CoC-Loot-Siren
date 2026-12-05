package com.coc.lootsiren.ui.overlay

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.hardware.display.DisplayManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.view.*
import android.widget.*
import com.coc.lootsiren.data.LootConfig
import com.coc.lootsiren.data.PrefsManager
import com.coc.lootsiren.ocr.ParsedLoot
import com.coc.lootsiren.service.LootAccessibilityOverlayService
import com.coc.lootsiren.utils.AppUtils
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class FloatingHudManager(
    private val context: Context,
    private val prefs: PrefsManager,
    private val onTogglePause: () -> Boolean,
    private val onStopSiren: () -> Unit,
    private val onStopService: () -> Unit
) {
    private val mainHandler = Handler(Looper.getMainLooper())
    private val scope = CoroutineScope(Dispatchers.Main)

    private var bubbleView: View? = null
    private var panelView: View? = null
    private var cropBoxView: View? = null
    private var alarmBannerView: View? = null

    private var liveLootText: TextView? = null
    private var targetSummaryText: TextView? = null
    private var bubbleIcon: TextView? = null
    private var currentConfig = LootConfig()
    private var currentSavedX = 220
    private var currentSavedY = 24

    private fun resolveOverlayContext(): Context {
        val acc = LootAccessibilityOverlayService.instance
        if (acc != null) return acc
        return try {
            val dm = context.getSystemService(Context.DISPLAY_SERVICE) as DisplayManager
            val display = dm.getDisplay(Display.DEFAULT_DISPLAY)
            if (display != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                context.createDisplayContext(display)
                    .createWindowContext(WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY, null)
            } else {
                context.applicationContext
            }
        } catch (_: Exception) {
            context.applicationContext
        }
    }

    private fun resolveWindowManager(ctx: Context): WindowManager =
        ctx.getSystemService(Context.WINDOW_SERVICE) as WindowManager

    private fun resolveWindowType(): Int =
        if (LootAccessibilityOverlayService.instance != null) {
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY
        } else {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        }

    private fun baseOverlayFlags(): Int =
        WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
        WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
        WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
        WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS or
        WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON

    private fun applyCutoutMode(params: WindowManager.LayoutParams) {
        params.preferredRefreshRate = 120f
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            params.layoutInDisplayCutoutMode =
                WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
        }
    }

    fun updateConfig(config: LootConfig) {
        currentConfig = config
        mainHandler.post {
            bubbleIcon?.alpha = config.bubbleAlpha
            targetSummaryText?.text =
                "Target: G ${AppUtils.formatCompact(config.minGold)} | E ${AppUtils.formatCompact(config.minElixir)} | D ${AppUtils.formatCompact(config.minDark)}"
        }
    }

    fun updateLiveLoot(loot: ParsedLoot, isPaused: Boolean) {
        mainHandler.post {
            bubbleIcon?.text = if (isPaused) "⏸ PAUSED" else "🎯 ${AppUtils.formatCompact(loot.gold)}"
            liveLootText?.text =
                "Live: G ${AppUtils.formatCompact(loot.gold)} | E ${AppUtils.formatCompact(loot.elixir)} | D ${AppUtils.formatCompact(loot.darkElixir)}"
        }
    }

    @SuppressLint("ClickableViewAccessibility")
    fun showBubble(forceRecreate: Boolean = false) {
        mainHandler.post {
            val useAcc = LootAccessibilityOverlayService.instance != null
            if (!useAcc && !AppUtils.hasOverlayPermission(context)) return@post

            val overlayCtx = resolveOverlayContext()
            val wm = resolveWindowManager(overlayCtx)

            // Force recreate if detached by any Game Booster or orientation change
            if (forceRecreate || bubbleView?.isAttachedToWindow == false) {
                removeViewSafe(bubbleView)
                bubbleView = null
            }

            if (bubbleView != null) {
                try {
                    bubbleView?.visibility = View.VISIBLE
                    bubbleView?.bringToFront()
                } catch (_: Exception) {
                    bubbleView = null
                }
                if (bubbleView != null) return@post
            }

            val params = WindowManager.LayoutParams(
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.WRAP_CONTENT,
                resolveWindowType(),
                baseOverlayFlags(),
                PixelFormat.TRANSLUCENT
            ).apply {
                gravity = Gravity.TOP or Gravity.START
                x = currentSavedX
                y = currentSavedY
                applyCutoutMode(this)
            }

            val btn = TextView(overlayCtx).apply {
                text = "🎯 RADAR ON"
                setTextColor(Color.parseColor("#F5B041"))
                textSize = 13f
                gravity = Gravity.CENTER
                setPadding(28, 14, 28, 14)
                elevation = 50f
                alpha = currentConfig.bubbleAlpha
                background = GradientDrawable().apply {
                    cornerRadius = 50f
                    setColor(Color.parseColor("#F50B0E14"))
                    setStroke(5, Color.parseColor("#F5B041"))
                }
            }
            bubbleIcon = btn

            var initX = 0; var initY = 0; var touchX = 0f; var touchY = 0f; var moved = false

            btn.setOnTouchListener { _, event ->
                when (event.action) {
                    MotionEvent.ACTION_DOWN -> {
                        initX = params.x; initY = params.y
                        touchX = event.rawX; touchY = event.rawY
                        moved = false
                        true
                    }
                    MotionEvent.ACTION_MOVE -> {
                        val dx = (event.rawX - touchX).toInt()
                        val dy = (event.rawY - touchY).toInt()
                        if (kotlin.math.abs(dx) > 10 || kotlin.math.abs(dy) > 10) moved = true
                        params.x = (initX + dx).coerceAtLeast(0)
                        params.y = (initY + dy).coerceAtLeast(0)
                        currentSavedX = params.x
                        currentSavedY = params.y
                        try { wm.updateViewLayout(btn, params) } catch (_: Exception) {}
                        true
                    }
                    MotionEvent.ACTION_UP -> {
                        if (!moved) toggleExpandedPanel()
                        true
                    }
                    else -> false
                }
            }

            bubbleView = btn
            try {
                wm.addView(btn, params)
            } catch (_: Exception) {
                bubbleView = null
            }
        }
    }

    private fun toggleExpandedPanel() {
        val overlayCtx = resolveOverlayContext()
        val wm = resolveWindowManager(overlayCtx)

        if (panelView != null) {
            removeViewSafe(panelView)
            panelView = null
            return
        }

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            resolveWindowType(),
            baseOverlayFlags(),
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.CENTER
            applyCutoutMode(this)
        }

        val container = LinearLayout(overlayCtx).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(36, 32, 36, 32)
            elevation = 55f
            background = GradientDrawable().apply {
                cornerRadius = 36f
                setColor(Color.parseColor("#F8151B26"))
                setStroke(5, Color.parseColor("#F5B041"))
            }
        }

        val title = TextView(overlayCtx).apply {
            text = "⚔️ LootSiren CoC HUD"
            setTextColor(Color.parseColor("#F5B041"))
            textSize = 17f
            setPadding(0, 0, 0, 12)
        }

        val liveTv = TextView(overlayCtx).apply {
            text = "Live: Scanning screen..."
            setTextColor(Color.WHITE)
            textSize = 13f
        }
        liveLootText = liveTv

        val targetTv = TextView(overlayCtx).apply {
            text = "Target: G ${AppUtils.formatCompact(currentConfig.minGold)} | E ${AppUtils.formatCompact(currentConfig.minElixir)}"
            setTextColor(Color.parseColor("#A6ACAF"))
            textSize = 12f
            setPadding(0, 4, 0, 18)
        }
        targetSummaryText = targetTv

        val stepRow = LinearLayout(overlayCtx).apply { orientation = LinearLayout.HORIZONTAL }
        val btnMinus = makeHudButton(overlayCtx, "-1L G/E", "#2C3E50") {
            scope.launch {
                val g = (currentConfig.minGold - 100000).coerceAtLeast(100000)
                val e = (currentConfig.minElixir - 100000).coerceAtLeast(100000)
                prefs.updateTargets(g, e, currentConfig.minDark, currentConfig.minTrophies, currentConfig.useOrLogic)
            }
        }
        val btnPlus = makeHudButton(overlayCtx, "+1L G/E", "#2C3E50") {
            scope.launch {
                prefs.updateTargets(currentConfig.minGold + 100000, currentConfig.minElixir + 100000, currentConfig.minDark, currentConfig.minTrophies, currentConfig.useOrLogic)
            }
        }
        stepRow.addView(btnMinus)
        stepRow.addView(btnPlus)

        val actionRow = LinearLayout(overlayCtx).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(0, 14, 0, 0)
        }
        val btnPause = makeHudButton(overlayCtx, "Pause/Play", "#D68910") {
            val paused = onTogglePause()
            bubbleIcon?.text = if (paused) "⏸ PAUSED" else "🎯 RADAR ON"
        }
        val btnCrop = makeHudButton(overlayCtx, "Set Crop Box", "#2980B9") {
            toggleExpandedPanel()
            showCropCalibrator()
        }
        val btnExit = makeHudButton(overlayCtx, "Stop App", "#C0392B") {
            onStopService()
        }
        actionRow.addView(btnPause)
        actionRow.addView(btnCrop)
        actionRow.addView(btnExit)

        container.addView(title)
        container.addView(liveTv)
        container.addView(targetTv)
        container.addView(stepRow)
        container.addView(actionRow)

        panelView = container
        try { wm.addView(container, params) } catch (_: Exception) { panelView = null }
    }

    @SuppressLint("ClickableViewAccessibility")
    fun showCropCalibrator() {
        if (cropBoxView != null) return
        val overlayCtx = resolveOverlayContext()
        val wm = resolveWindowManager(overlayCtx)
        val metrics = overlayCtx.resources.displayMetrics
        val screenW = metrics.widthPixels
        val screenH = metrics.heightPixels

        val params = WindowManager.LayoutParams(
            (screenW * currentConfig.cropW).toInt().coerceAtLeast(180),
            (screenH * currentConfig.cropH).toInt().coerceAtLeast(140),
            resolveWindowType(),
            baseOverlayFlags(),
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = (screenW * currentConfig.cropX).toInt()
            y = (screenH * currentConfig.cropY).toInt()
            applyCutoutMode(this)
        }

        val box = FrameLayout(overlayCtx).apply {
            elevation = 55f
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#442ECC71"))
                setStroke(6, Color.parseColor("#2ECC71"))
            }
        }

        val label = TextView(overlayCtx).apply {
            text = "Drag Over Loot\n[TAP SAVE]"
            setTextColor(Color.WHITE)
            textSize = 11f
            gravity = Gravity.CENTER
            setBackgroundColor(Color.parseColor("#CC000000"))
            setPadding(12, 8, 12, 8)
        }
        box.addView(label, FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.CENTER))

        val resizeHandle = TextView(overlayCtx).apply {
            text = "↘"
            setTextColor(Color.BLACK)
            textSize = 16f
            gravity = Gravity.CENTER
            setBackgroundColor(Color.parseColor("#2ECC71"))
            setPadding(18, 10, 18, 10)
        }
        box.addView(resizeHandle, FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.BOTTOM or Gravity.END))

        var startX = 0; var startY = 0; var rawX = 0f; var rawY = 0f
        box.setOnTouchListener { _, e ->
            when (e.action) {
                MotionEvent.ACTION_DOWN -> { startX = params.x; startY = params.y; rawX = e.rawX; rawY = e.rawY; true }
                MotionEvent.ACTION_MOVE -> {
                    params.x = (startX + (e.rawX - rawX)).toInt().coerceIn(0, screenW - params.width)
                    params.y = (startY + (e.rawY - rawY)).toInt().coerceIn(0, screenH - params.height)
                    try { wm.updateViewLayout(box, params) } catch (_: Exception) {}
                    true
                }
                else -> false
            }
        }

        var startW = 0; var startH = 0; var rRawX = 0f; var rRawY = 0f
        resizeHandle.setOnTouchListener { _, e ->
            when (e.action) {
                MotionEvent.ACTION_DOWN -> { startW = params.width; startH = params.height; rRawX = e.rawX; rRawY = e.rawY; true }
                MotionEvent.ACTION_MOVE -> {
                    params.width = (startW + (e.rawX - rRawX)).toInt().coerceIn(140, screenW - params.x)
                    params.height = (startH + (e.rawY - rRawY)).toInt().coerceIn(120, screenH - params.y)
                    try { wm.updateViewLayout(box, params) } catch (_: Exception) {}
                    true
                }
                else -> false
            }
        }

        label.setOnClickListener {
            scope.launch {
                prefs.updateCrop(
                    params.x.toFloat() / screenW,
                    params.y.toFloat() / screenH,
                    params.width.toFloat() / screenW,
                    params.height.toFloat() / screenH
                )
            }
            removeViewSafe(cropBoxView)
            cropBoxView = null
            Toast.makeText(context, "Loot Scan Box Saved!", Toast.LENGTH_SHORT).show()
        }

        cropBoxView = box
        try { wm.addView(box, params) } catch (_: Exception) { cropBoxView = null }
    }

    fun showJackpotBanner(loot: ParsedLoot) {
        mainHandler.post {
            if (alarmBannerView != null) return@post
            val overlayCtx = resolveOverlayContext()
            val wm = resolveWindowManager(overlayCtx)

            val params = WindowManager.LayoutParams(
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.WRAP_CONTENT,
                resolveWindowType(),
                baseOverlayFlags(),
                PixelFormat.TRANSLUCENT
            ).apply {
                gravity = Gravity.TOP
                y = 20
                applyCutoutMode(this)
            }

            val banner = Button(overlayCtx).apply {
                text = "🚨 JACKPOT LOOT! G: ${AppUtils.formatCompact(loot.gold)} | E: ${AppUtils.formatCompact(loot.elixir)} [TAP TO STOP]"
                setTextColor(Color.WHITE)
                textSize = 14f
                setPadding(24, 28, 24, 28)
                setBackgroundColor(Color.parseColor("#E74C3C"))
                setOnClickListener {
                    onStopSiren()
                    dismissJackpotBanner()
                }
            }
            alarmBannerView = banner
            try { wm.addView(banner, params) } catch (_: Exception) { alarmBannerView = null }
        }
    }

    fun dismissJackpotBanner() {
        mainHandler.post {
            removeViewSafe(alarmBannerView)
            alarmBannerView = null
        }
    }

    private fun makeHudButton(ctx: Context, label: String, hexColor: String, onClick: () -> Unit): Button {
        return Button(ctx).apply {
            text = label
            setTextColor(Color.WHITE)
            textSize = 11f
            setBackgroundColor(Color.parseColor(hexColor))
            setPadding(18, 10, 18, 10)
            setOnClickListener { onClick() }
        }
    }

    fun destroyAll() {
        mainHandler.post {
            removeViewSafe(bubbleView); bubbleView = null
            removeViewSafe(panelView); panelView = null
            removeViewSafe(cropBoxView); cropBoxView = null
            removeViewSafe(alarmBannerView); alarmBannerView = null
        }
    }

    private fun removeViewSafe(view: View?) {
        if (view != null) {
            try {
                val wm = resolveWindowManager(view.context)
                wm.removeView(view)
            } catch (_: Exception) {}
        }
    }
}
