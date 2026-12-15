package com.example.ioslauncher

import android.content.Intent
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification

class NotificationListener : NotificationListenerService() {

    companion object {
        const val ACTION_NOTIF_UPDATED = "com.example.ioslauncher.NOTIF_UPDATED"
        val activeNotificationsList = mutableListOf<String>()
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        val extras = sbn?.notification?.extras ?: return
        val title = extras.getCharSequence("android.title")?.toString() ?: return
        val text = extras.getCharSequence("android.text")?.toString() ?: ""
        val entry = if (text.isNotBlank()) "$title: $text" else title

        if (activeNotificationsList.firstOrNull() != entry) {
            activeNotificationsList.add(0, entry)
            if (activeNotificationsList.size > 15) {
                activeNotificationsList.removeAt(activeNotificationsList.lastIndex)
            }
            sendBroadcast(Intent(ACTION_NOTIF_UPDATED))
        }
    }
}
