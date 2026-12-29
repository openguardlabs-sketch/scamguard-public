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

/** Computed trigger instant paired with its intended local calendar date. */
internal data class ReminderTrigger(
    val targetDate: LocalDate,
    val triggerEpochMs: Long,
)

internal object ReminderPolicy {
    /** Selects message strictly from [todayCount] (DailyStats) and [isProtectionConfirmedOn]. */
    fun selectMessage(todayCount: Int, isProtectionConfirmedOn: Boolean): ReminderMessage = when {
        !isProtectionConfirmedOn -> ReminderMessage.ProtectionOff
        todayCount > 0 -> ReminderMessage.DetectionsFound(todayCount)
        else -> ReminderMessage.AllClear
    }

    /**
     * Computes next local trigger instant for [targetTime] (DST-overlap safe).
     * When [skipToday] is true (already fired today), always schedules tomorrow.
     */
    fun nextTrigger(now: ZonedDateTime, targetTime: LocalTime, skipToday: Boolean = false): ReminderTrigger {
        val today = now.toLocalDate()
        if (!skipToday) {
            val candidate = earliestValidFuture(today, targetTime, now)
            if (candidate != null) return ReminderTrigger(today, candidate.toInstant().toEpochMilli())
        }
        val tomorrow = today.plusDays(1)
        val next = tomorrow.atTime(targetTime).atZone(now.zone)
        return ReminderTrigger(tomorrow, next.toInstant().toEpochMilli())
    }

    private fun earliestValidFuture(date: LocalDate, time: LocalTime, now: ZonedDateTime): ZonedDateTime? {
        val local = date.atTime(time)
        val offsets = now.zone.rules.getValidOffsets(local)
        if (offsets.isEmpty()) {
            val gap = local.atZone(now.zone)
            return gap.takeIf { it.isAfter(now) }
        }
        return offsets.map { offset -> local.atOffset(offset).atZoneSameInstant(now.zone) }
            .filter { it.isAfter(now) }
            .minByOrNull { it.toInstant() }
    }

    /** Rejects expired past-midnight alarms and duplicate same-day fires. */
    fun shouldFireForDate(today: LocalDate, intendedDateIso: String?, lastFiredDateIso: String?): Boolean {
        val todayIso = today.toString()
        if (intendedDateIso != null && intendedDateIso != todayIso) return false
        return lastFiredDateIso != todayIso
    }
}
