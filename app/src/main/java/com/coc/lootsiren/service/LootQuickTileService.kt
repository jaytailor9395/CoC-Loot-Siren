package com.coc.lootsiren.service

import android.content.Intent
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import com.coc.lootsiren.MainActivity

class LootQuickTileService : TileService() {

    override fun onStartListening() {
        super.onStartListening()
        qsTile?.apply {
            state = if (LootScannerService.isRunning) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
            label = "CoC Loot HUD"
            updateTile()
        }
    }

    override fun onClick() {
        super.onClick()
        if (LootScannerService.isRunning) {
            val showIntent = Intent(this, LootScannerService::class.java).apply {
                action = LootScannerService.ACTION_SHOW_HUD
            }
            startService(showIntent)
        } else {
            val launchIntent = Intent(this, MainActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            startActivityAndCollapse(launchIntent)
        }
    }
}
