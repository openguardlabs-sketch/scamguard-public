package com.example.mvpv1.status

import android.Manifest.permission.POST_NOTIFICATIONS
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.util.Log
import com.example.mvpv1.MainActivity
import com.example.mvpv1.R

/**
 * Posts/cancels the persistent LOW-importance "Protection is OFF" notice (`protection_status_v1`).
 * Always uses `VISIBILITY_PRIVATE`, `FLAG_IMMUTABLE`, and generic public version.
 */
internal class StatusNotifier(context: Context) {
    private val appContext = context.applicationContext
    private val manager: NotificationManager? = appContext.getSystemService(NotificationManager::class.java)

    fun createChannel() {
        val nm = manager ?: return
        try {
            val channel = NotificationChannel(
                CHANNEL_STATUS_ID,
                appContext.getString(R.string.channel_status_name),
                NotificationManager.IMPORTANCE_LOW,
            ).apply {
                description = appContext.getString(R.string.channel_status_description)
                setShowBadge(false)
                lockscreenVisibility = Notification.VISIBILITY_PRIVATE
            }
            nm.createNotificationChannel(channel)
        } catch (e: Exception) {
            Log.e(TAG, "Status channel init failed: ${e::class.java.simpleName}")
        }
    }

    fun updateProtectionNotice(status: ProtectionStatus) {
        val nm = manager ?: return
        try {
            if (status == ProtectionStatus.ON) {
                nm.cancel(OFF_NOTIFICATION_ID)
                return
            }
            if (status == ProtectionStatus.UNKNOWN) {
                nm.cancel(OFF_NOTIFICATION_ID)
                return
            }
            if (!canPost(nm)) return
            nm.notify(OFF_NOTIFICATION_ID, buildOffNotification())
        } catch (e: Exception) {
            Log.e(TAG, "Status notice update failed: ${e::class.java.simpleName}")
        }
    }

    private fun canPost(nm: NotificationManager): Boolean {
        if (appContext.checkSelfPermission(POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) return false
        if (!nm.areNotificationsEnabled()) return false
        val channel = nm.getNotificationChannel(CHANNEL_STATUS_ID) ?: run {
            createChannel()
            nm.getNotificationChannel(CHANNEL_STATUS_ID)
        } ?: return false
        return channel.importance != NotificationManager.IMPORTANCE_NONE
    }

    private fun buildOffNotification(): Notification {
        val tapIntent = Intent(appContext, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        val pending = PendingIntent.getActivity(appContext, OFF_NOTIFICATION_ID, tapIntent, PendingIntent.FLAG_IMMUTABLE)
        val publicVer = Notification.Builder(appContext, CHANNEL_STATUS_ID)
            .setSmallIcon(R.drawable.ic_notification_guard)
            .setContentTitle(appContext.getString(R.string.alert_generic_title))
            .setContentText(appContext.getString(R.string.alert_public_body))
            .setVisibility(Notification.VISIBILITY_PUBLIC)
            .setLocalOnly(true)
            .build()
        return Notification.Builder(appContext, CHANNEL_STATUS_ID)
            .setSmallIcon(R.drawable.ic_notification_guard)
            .setContentTitle(appContext.getString(R.string.status_off_notif_title))
            .setContentText(appContext.getString(R.string.status_off_notif_body))
            .setContentIntent(pending)
            .setPublicVersion(publicVer)
            .setVisibility(Notification.VISIBILITY_PRIVATE)
            .setOngoing(true)
            .setLocalOnly(true)
            .build()
    }

    internal companion object {
        private const val TAG = "ScamGuard"
        const val CHANNEL_STATUS_ID = "protection_status_v1"
        const val OFF_NOTIFICATION_ID = 9001
    }
}
