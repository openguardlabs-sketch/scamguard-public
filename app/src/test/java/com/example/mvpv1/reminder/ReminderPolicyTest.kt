package com.example.mvpv1.reminder

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.ZonedDateTime

internal class ReminderPolicyTest {
    @Test fun offOrUnknownStatusNeverSendsAllClear() {
        assertEquals(ReminderMessage.ProtectionOff, ReminderPolicy.selectMessage(todayCount = 0, isProtectionConfirmedOn = false))
        assertEquals(ReminderMessage.ProtectionOff, ReminderPolicy.selectMessage(todayCount = 3, isProtectionConfirmedOn = false))
    }

    @Test fun detectionsCountTakesPriorityWhenProtectionIsOn() {
        assertEquals(ReminderMessage.DetectionsFound(3), ReminderPolicy.selectMessage(todayCount = 3, isProtectionConfirmedOn = true))
        assertEquals(ReminderMessage.AllClear, ReminderPolicy.selectMessage(todayCount = 0, isProtectionConfirmedOn = true))
    }

    @Test fun nextTriggerSelectsTodayOrTomorrowAndHonorsSkipToday() {
        val zone = ZoneId.of("Asia/Tokyo")
        val before = ZonedDateTime.of(2026, 12, 29, 18, 0, 0, 0, zone)
        val after = ZonedDateTime.of(2026, 12, 29, 19, 0, 0, 0, zone)
        val target = LocalTime.of(19, 0)

        val todayTrigger = ReminderPolicy.nextTrigger(before, target)
        assertEquals(LocalDate.of(2026, 12, 29), todayTrigger.targetDate)
        assertEquals(
            ZonedDateTime.of(2026, 12, 29, 19, 0, 0, 0, zone).toInstant().toEpochMilli(),
            todayTrigger.triggerEpochMs,
        )

        val skipped = ReminderPolicy.nextTrigger(before, target, skipToday = true)
        assertEquals(LocalDate.of(2026, 12, 30), skipped.targetDate)

        val tomorrowTrigger = ReminderPolicy.nextTrigger(after, target)
        assertEquals(LocalDate.of(2026, 12, 30), tomorrowTrigger.targetDate)
    }

    @Test fun dstOverlapSchedulesUpcomingSecondOccurrence() {
        val ny = ZoneId.of("America/New_York")
        // Second 01:15 EST (-05:00) on fall-back day Nov 1, 2026
        val now = ZonedDateTime.ofLocal(
            java.time.LocalDateTime.of(2026, 11, 1, 1, 15),
            ny,
            ZoneOffset.ofHours(-5),
        )
        val trigger = ReminderPolicy.nextTrigger(now, LocalTime.of(1, 30))
        val expected = ZonedDateTime.ofLocal(
            java.time.LocalDateTime.of(2026, 11, 1, 1, 30),
            ny,
            ZoneOffset.ofHours(-5),
        ).toInstant().toEpochMilli()
        assertEquals(LocalDate.of(2026, 11, 1), trigger.targetDate)
        assertEquals(expected, trigger.triggerEpochMs)
    }

    @Test fun expiredMidnightAlarmAndDuplicateSameDayAreRejected() {
        val today = LocalDate.ofInstant(Instant.parse("2026-12-29T15:05:00Z"), ZoneId.of("Asia/Tokyo")) // 2026-12-30 00:05
        assertEquals(LocalDate.of(2026, 12, 30), today)
        assertFalse(ReminderPolicy.shouldFireForDate(today, intendedDateIso = "2026-12-29", lastFiredDateIso = "2026-12-28"))
        assertTrue(ReminderPolicy.shouldFireForDate(today, intendedDateIso = "2026-12-30", lastFiredDateIso = "2026-12-29"))
        assertFalse(ReminderPolicy.shouldFireForDate(today, intendedDateIso = "2026-12-30", lastFiredDateIso = "2026-12-30"))
    }
}
