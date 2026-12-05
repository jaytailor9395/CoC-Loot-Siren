package com.coc.lootsiren.service

import android.accessibilityservice.AccessibilityService
import android.content.Context
import android.view.accessibility.AccessibilityEvent
import com.coc.lootsiren.ui.overlay.GlobalHudHolder

class LootAccessibilityOverlayService : AccessibilityService() {

    companion object {
        var instance: LootAccessibilityOverlayService? = null
        fun getOverlayContext(fallback: Context): Context = instance ?: fallback.applicationContext
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
        if (LootScannerService.isRunning) {
            GlobalHudHolder.showImmediately(this)
        }
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        // Keep overlay forcefully pinned on top whenever game window changes
        if (LootScannerService.isRunning && event?.packageName == "com.supercell.clashofclans") {
            GlobalHudHolder.ensureVisible(this)
        }
    }

    override fun onInterrupt() {}

    override fun onDestroy() {
        instance = null
        super.onDestroy()
    }
}
