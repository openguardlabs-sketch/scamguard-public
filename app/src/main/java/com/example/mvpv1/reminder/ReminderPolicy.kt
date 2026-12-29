package com.example.mvpv1.reminder

import java.time.LocalDate
import java.time.LocalTime
import java.time.ZonedDateTime

/** Pure-Kotlin reminder decision (matches AGENTS.md §8; never all-clear when OFF or UNKNOWN). */
internal sealed class ReminderMessage {
    data object ProtectionOff : ReminderMessage()
    data class DetectionsFound(val count: Int) : ReminderMessage()
    data object AllClear : ReminderMessage()
}

internal object ReminderPolicy {
    /** Selects message strictly from [todayCount] (DailyStats) and [isProtectionConfirmedOn]. */
    fun selectMessage(todayCount: Int, isProtectionConfirmedOn: Boolean): ReminderMessage = when {
        !isProtectionConfirmedOn -> ReminderMessage.ProtectionOff
        todayCount > 0 -> ReminderMessage.DetectionsFound(todayCount)
        else -> ReminderMessage.AllClear
    }

    /** Computes next local trigger epoch millis for [targetTime] (DST/clock-change safe). */
    fun nextTriggerEpochMs(now: ZonedDateTime, targetTime: LocalTime): Long {
        val todayTarget = now.toLocalDate().atTime(targetTime).atZone(now.zone)
        val next = if (todayTarget.isAfter(now)) todayTarget else now.toLocalDate().plusDays(1).atTime(targetTime).atZone(now.zone)
        return next.toInstant().toEpochMilli()
    }

    /** Prevents duplicate reminder notification if clock shifts backward on the same local date. */
    fun shouldFireToday(today: LocalDate, lastFiredDateIso: String?): Boolean =
        lastFiredDateIso != today.toString()
}
