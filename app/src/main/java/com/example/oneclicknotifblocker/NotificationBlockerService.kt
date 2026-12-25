package com.example.oneclicknotifblocker

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification

class NotificationBlockerService : NotificationListenerService() {

    companion object {
        const val PREFS_NAME = "NotifBlockerPrefs"
        const val KEY_BLOCKING_ACTIVE = "is_blocking_active"
        const val KEY_BLOCKED_APPS = "blocked_packages"
        const val ACTION_CLEAR_EXISTING = "com.example.oneclicknotifblocker.CLEAR_EXISTING"
    }

    private val clearReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            clearSelectedActiveNotifications()
        }
    }

    override fun onCreate() {
        super.onCreate()
        val filter = IntentFilter(ACTION_CLEAR_EXISTING)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            registerReceiver(clearReceiver, filter, Context.RECEIVER_NOT_EXPORTED)
        } else {
            registerReceiver(clearReceiver, filter)
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        try {
            unregisterReceiver(clearReceiver)
        } catch (_: Exception) {}
    }

    override fun onListenerConnected() {
        super.onListenerConnected()
        clearSelectedActiveNotifications()
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        super.onNotificationPosted(sbn)
        if (sbn == null) return

        val prefs = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        if (!prefs.getBoolean(KEY_BLOCKING_ACTIVE, false)) return

        val blockedApps = prefs.getStringSet(KEY_BLOCKED_APPS, emptySet()) ?: emptySet()
        if (blockedApps.contains(sbn.packageName)) {
            cancelNotification(sbn.key)
        }
    }

    private fun clearSelectedActiveNotifications() {
        val prefs = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        if (!prefs.getBoolean(KEY_BLOCKING_ACTIVE, false)) return

        val blockedApps = prefs.getStringSet(KEY_BLOCKED_APPS, emptySet()) ?: emptySet()
        try {
            activeNotifications?.forEach { sbn ->
                if (blockedApps.contains(sbn.packageName)) {
                    cancelNotification(sbn.key)
                }
            }
        } catch (_: Exception) {}
    }
}
