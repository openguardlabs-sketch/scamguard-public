package com.example.mvpv1.reminder

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.util.Log
import java.time.Clock
import java.time.LocalTime
import java.time.ZonedDateTime

/**
 * Schedules the daily inexact reminder using `AlarmManager.setAndAllowWhileIdle` only.
 * Zero `SCHEDULE_EXACT_ALARM`, zero `RECEIVE_BOOT_COMPLETED`.
 */
internal class ReminderScheduler(
    context: Context,
    private val clock: Clock = Clock.systemDefaultZone(),
) {
    private val appContext = context.applicationContext
    private val alarmManager: AlarmManager? = appContext.getSystemService(AlarmManager::class.java)

    fun scheduleNext(targetTime: LocalTime) {
        val am = alarmManager ?: return
        try {
            val triggerMs = ReminderPolicy.nextTriggerEpochMs(ZonedDateTime.now(clock), targetTime)
            val intent = Intent(appContext, DailyReminderReceiver::class.java)
                .setAction(ACTION_DAILY_REMINDER)
            val pending = PendingIntent.getBroadcast(
                appContext,
                REQUEST_CODE,
                intent,
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
            )
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerMs, pending)
        } catch (e: Exception) {
            Log.e(TAG, "Reminder schedule failed: ${e::class.java.simpleName}")
        }
    }

    internal companion object {
        private const val TAG = "ScamGuard"
        const val ACTION_DAILY_REMINDER = "com.example.mvpv1.action.DAILY_REMINDER"
        const val REQUEST_CODE = 7001
    }
}
