package com.example.mvpv1.reminder

import android.Manifest.permission.POST_NOTIFICATIONS
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.util.Log
import com.example.mvpv1.MainActivity
import com.example.mvpv1.R
import com.example.mvpv1.ScamGuardApplication
import java.time.LocalDate
import java.time.LocalTime

/** Fires the daily reminder, posts a private local notification, and always reschedules tomorrow. */
class DailyReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action != ReminderScheduler.ACTION_DAILY_REMINDER) return
        val app = context.applicationContext as? ScamGuardApplication ?: return
        var reminderTime = DEFAULT_REMINDER_TIME
        var lastFired: String? = null
        try {
            val today = LocalDate.now(app.clock)
            reminderTime = app.settingsStore.reminderTime()
            val intendedDate = intent.getStringExtra(ReminderScheduler.EXTRA_TARGET_DATE)
            lastFired = app.statusStore.lastReminderDateIso()
            if (ReminderPolicy.shouldFireForDate(today, intendedDate, lastFired)) {
                val count = app.dailyStats.todayCount()
                val isOn = app.evaluateCurrentProtectionOn()
                val dogName = app.settingsStore.dogName() ?: context.getString(R.string.dog_name)
                if (postReminder(context, ReminderPolicy.selectMessage(count, isOn), dogName)) {
                    lastFired = today.toString()
                    app.statusStore.recordReminderDateIso(lastFired)
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Daily reminder failed: ${e::class.java.simpleName}")
        } finally {
            // Always restore next day's alarm chain even if notification posting threw.
            app.reminderScheduler.scheduleNext(reminderTime, lastFiredDateIso = lastFired)
        }
    }

    private fun postReminder(context: Context, message: ReminderMessage, dogName: String): Boolean {
        val nm = context.getSystemService(NotificationManager::class.java) ?: return false
        if (context.checkSelfPermission(POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) return false
        if (!nm.areNotificationsEnabled()) return false
        ensureChannel(context, nm)
        val channel = nm.getNotificationChannel(CHANNEL_REMINDER_ID) ?: return false
        if (channel.importance == NotificationManager.IMPORTANCE_NONE) return false
        val body = when (message) {
            ReminderMessage.ProtectionOff -> context.getString(R.string.reminder_off_body)
            is ReminderMessage.DetectionsFound -> context.getString(R.string.reminder_detections_body, message.count)
            ReminderMessage.AllClear -> context.getString(R.string.reminder_clear_body, dogName)
        }
        val tapIntent = Intent(context, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            .putExtra(EXTRA_OPEN_SCAMS, message is ReminderMessage.DetectionsFound)
        val pending = PendingIntent.getActivity(
            context,
            REMINDER_NOTIF_ID,
            tapIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val publicVer = Notification.Builder(context, CHANNEL_REMINDER_ID)
            .setSmallIcon(R.drawable.ic_notification_guard)
            .setContentTitle(context.getString(R.string.alert_generic_title))
            .setContentText(context.getString(R.string.alert_public_body))
            .setVisibility(Notification.VISIBILITY_PUBLIC)
            .setLocalOnly(true)
            .build()
        val notification = Notification.Builder(context, CHANNEL_REMINDER_ID)
            .setSmallIcon(R.drawable.ic_notification_guard)
            .setContentTitle(context.getString(R.string.channel_reminder_name))
            .setContentText(body)
            .setStyle(Notification.BigTextStyle().bigText(body))
            .setContentIntent(pending)
            .setPublicVersion(publicVer)
            .setVisibility(Notification.VISIBILITY_PRIVATE)
            .setLocalOnly(true)
            .setAutoCancel(true)
            .build()
        nm.notify(REMINDER_NOTIF_ID, notification)
        return true
    }

    private fun ensureChannel(context: Context, nm: NotificationManager) {
        if (nm.getNotificationChannel(CHANNEL_REMINDER_ID) != null) return
        val channel = NotificationChannel(
            CHANNEL_REMINDER_ID,
            context.getString(R.string.channel_reminder_name),
            NotificationManager.IMPORTANCE_DEFAULT,
        ).apply {
            description = context.getString(R.string.channel_reminder_description)
            setShowBadge(false)
            lockscreenVisibility = Notification.VISIBILITY_PRIVATE
        }
        nm.createNotificationChannel(channel)
    }

    internal companion object {
        private const val TAG = "ScamGuard"
        private val DEFAULT_REMINDER_TIME: LocalTime = LocalTime.of(19, 0)
        const val CHANNEL_REMINDER_ID = "daily_reminder_v1"
        const val REMINDER_NOTIF_ID = 9002
        const val EXTRA_OPEN_SCAMS = "com.example.mvpv1.extra.OPEN_SCAMS"
    }
}
