package com.example.mvpv1.notification

import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import android.util.Log

class ScamNotificationListenerService : NotificationListenerService() {

    override fun onListenerConnected() {
        super.onListenerConnected()
        Log.d("ScamGuard", "Listener connected")
    }

    override fun onNotificationPosted(sbn: StatusBarNotification) {
        // Only logs the package name for now. We never log message text.
        Log.d("ScamGuard", "Notification from: ${sbn.packageName}")
    }
}