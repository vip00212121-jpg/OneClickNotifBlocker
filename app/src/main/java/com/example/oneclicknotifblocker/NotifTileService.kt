package com.example.oneclicknotifblocker

import android.content.Context
import android.content.Intent
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService

class NotifTileService : TileService() {

    override fun onStartListening() {
        super.onStartListening()
        updateTileState()
    }

    override fun onClick() {
        super.onClick()
        val prefs = getSharedPreferences(NotificationBlockerService.PREFS_NAME, Context.MODE_PRIVATE)
        val newState = !prefs.getBoolean(NotificationBlockerService.KEY_BLOCKING_ACTIVE, false)
        prefs.edit().putBoolean(NotificationBlockerService.KEY_BLOCKING_ACTIVE, newState).apply()

        if (newState) {
            val intent = Intent(NotificationBlockerService.ACTION_CLEAR_EXISTING).apply {
                setPackage(packageName)
            }
            sendBroadcast(intent)
        }
        updateTileState()
    }

    private fun updateTileState() {
        val tile = qsTile ?: return
        val prefs = getSharedPreferences(NotificationBlockerService.PREFS_NAME, Context.MODE_PRIVATE)
        val isBlocking = prefs.getBoolean(NotificationBlockerService.KEY_BLOCKING_ACTIVE, false)

        tile.state = if (isBlocking) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
        tile.label = if (isBlocking) "Notif: OFF" else "Notif: ON"
        tile.updateTile()
    }
}
