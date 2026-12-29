package com.example.mvpv1.reminder

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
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

    @Test fun nextTriggerSelectsTodayOrTomorrow() {
        val zone = ZoneId.of("Asia/Tokyo")
        val before = ZonedDateTime.of(2026, 12, 29, 18, 0, 0, 0, zone)
        val after = ZonedDateTime.of(2026, 12, 29, 19, 0, 0, 0, zone)
        val target = LocalTime.of(19, 0)

        assertEquals(
            ZonedDateTime.of(2026, 12, 29, 19, 0, 0, 0, zone).toInstant().toEpochMilli(),
            ReminderPolicy.nextTriggerEpochMs(before, target),
        )
        assertEquals(
            ZonedDateTime.of(2026, 12, 30, 19, 0, 0, 0, zone).toInstant().toEpochMilli(),
            ReminderPolicy.nextTriggerEpochMs(after, target),
        )
    }

    @Test fun duplicateFireOnSameDateIsSkipped() {
        val today = LocalDate.ofInstant(Instant.parse("2026-12-29T10:00:00Z"), ZoneId.of("Asia/Tokyo"))
        assertTrue(ReminderPolicy.shouldFireToday(today, null))
        assertTrue(ReminderPolicy.shouldFireToday(today, "2026-12-28"))
        assertFalse(ReminderPolicy.shouldFireToday(today, "2026-12-29"))
    }
}
