package com.example.mvpv1.reminder

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.util.Log
import java.time.Clock
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZonedDateTime

/**
 * Schedules the daily inexact reminder using `AlarmManager.setAndAllowWhileIdle` only.
 * Zero `SCHEDULE_EXACT_ALARM`, zero `RECEIVE_BOOT_COMPLETED`.
 */
internal class ReminderScheduler(
    context: Context,
    private val clock: Clock = Clock.systemDefaultZone(),
    private val onScheduledDate: (String) -> Unit = {},
) {
    private val appContext = context.applicationContext
    private val alarmManager: AlarmManager? = appContext.getSystemService(AlarmManager::class.java)

    fun scheduleNext(targetTime: LocalTime, lastFiredDateIso: String? = null) {
        val am = alarmManager ?: return
        try {
            val now = ZonedDateTime.now(clock)
            val skipToday = lastFiredDateIso == now.toLocalDate().toString()
            val trigger = ReminderPolicy.nextTrigger(now, targetTime, skipToday = skipToday)
            val intent = Intent(appContext, DailyReminderReceiver::class.java)
                .setAction(ACTION_DAILY_REMINDER)
                .putExtra(EXTRA_TARGET_DATE, trigger.targetDate.toString())
            val pending = PendingIntent.getBroadcast(
                appContext,
                REQUEST_CODE,
                intent,
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
            )
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, trigger.triggerEpochMs, pending)
            onScheduledDate(trigger.targetDate.toString())
        } catch (e: Exception) {
            Log.e(TAG, "Reminder schedule failed: ${e::class.java.simpleName}")
        }
    }

    /** Preserves an already-pending today alarm across listener reconnects. */
    fun ensureScheduled(targetTime: LocalTime, lastFiredDateIso: String?, lastScheduledDateIso: String?) {
        val todayIso = LocalDate.now(clock).toString()
        if (lastScheduledDateIso == todayIso && lastFiredDateIso != todayIso) return
        scheduleNext(targetTime, lastFiredDateIso = lastFiredDateIso)
    }

    internal companion object {
        private const val TAG = "ScamGuard"
        const val ACTION_DAILY_REMINDER = "com.example.mvpv1.action.DAILY_REMINDER"
        const val EXTRA_TARGET_DATE = "com.example.mvpv1.extra.TARGET_DATE"
        const val REQUEST_CODE = 7001
    }
}
