package com.coc.lootsiren.ui.overlay

import android.content.Context
import com.coc.lootsiren.data.PrefsManager

object GlobalHudHolder {
    private var hudInstance: FloatingHudManager? = null

    fun getOrCreate(
        context: Context,
        prefs: PrefsManager,
        onTogglePause: () -> Boolean = { false },
        onStopSiren: () -> Unit = {},
        onStopService: () -> Unit = {}
    ): FloatingHudManager {
        val existing = hudInstance
        if (existing != null) return existing
        val created = FloatingHudManager(
            context = context.applicationContext,
            prefs = prefs,
            onTogglePause = onTogglePause,
            onStopSiren = onStopSiren,
            onStopService = onStopService
        )
        hudInstance = created
        return created
    }

    fun showImmediately(context: Context) {
        val prefs = PrefsManager(context.applicationContext)
        val hud = getOrCreate(context.applicationContext, prefs)
        hud.showBubble(forceRecreate = true)
    }

    fun ensureVisible(context: Context) {
        val prefs = PrefsManager(context.applicationContext)
        val hud = getOrCreate(context.applicationContext, prefs)
        hud.showBubble(forceRecreate = false)
    }

    fun destroy() {
        hudInstance?.destroyAll()
        hudInstance = null
    }
}
