package com.example.mvpv1.status

import android.content.SharedPreferences
import android.content.SharedPreferences.OnSharedPreferenceChangeListener
import com.example.mvpv1.setup.WatchApp
import com.example.mvpv1.widget.ShibaWidgetProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Clock
import java.time.Instant
import java.time.ZoneId

internal class StatusStoreTest {
    private val prefs = MemoryStatusPrefs()
    private val start = Instant.parse("2026-12-29T01:00:00Z")
    private val clock = MutableStatusClock(start, ZoneId.of("Asia/Tokyo"))
    private val store = StatusStore(prefs, clock)

    @Test fun freshStoreStartsUnknownAndPermissionsGateStatus() {
        assertEquals(ListenerState.UNKNOWN, store.listenerState())
        assertNull(store.lastCheckedEpochMs())
        assertEquals(ProtectionStatus.UNKNOWN, store.evaluateProtection(hasListenerAccess = true, hasPostPermission = true))
        assertEquals(ProtectionStatus.OFF, store.evaluateProtection(hasListenerAccess = true, hasPostPermission = false))
        assertEquals(ProtectionStatus.OFF, store.evaluateProtection(hasListenerAccess = false, hasPostPermission = true))
    }

    @Test fun processRestartNeverClaimsOnFromStaleConnectedState() {
        store.markListenerConnected()
        assertEquals(ProtectionStatus.ON, store.evaluateProtection(true, true))

        val afterProcessDeath = StatusStore(prefs, clock)
        assertEquals(ListenerState.UNKNOWN, afterProcessDeath.listenerState())
        assertEquals(ProtectionStatus.UNKNOWN, afterProcessDeath.evaluateProtection(true, true))
    }

    @Test fun allWatchedSilentForcesOffStatus() {
        store.markListenerConnected()
        assertEquals(ProtectionStatus.OFF, store.evaluateProtection(true, true, allWatchedSilent = true))
    }

    @Test fun connectAndDisconnectUpdateStatusAndTimestampsOnly() {
        store.markListenerConnected()
        assertEquals(ProtectionStatus.ON, store.evaluateProtection(true, true))
        assertEquals(start.toEpochMilli(), store.lastCheckedEpochMs())
        assertEquals(start.toEpochMilli(), store.trackingStartedEpochMs())

        clock.instant = start.plusSeconds(300)
        store.markListenerDisconnected()
        assertEquals(ProtectionStatus.OFF, store.evaluateProtection(true, true))
        assertEquals(start.plusSeconds(300).toEpochMilli(), store.lastCheckedEpochMs())
    }

    @Test fun observingRespectsWatchedMaskAndClearsNudge() {
        store.markNudged(StatusAppBits.LINE_BIT)
        store.recordObserved("jp.naver.line.android", watchedMask = 1 shl StatusAppBits.LINE_BIT)
        assertFalse(StatusAppBits.LINE_BIT in store.nudgedBits())
        assertEquals(start.toEpochMilli(), store.lastSeenByBit()[StatusAppBits.LINE_BIT])

        // Unselected WhatsApp updates last_checked_ms but must not record per-app silence state.
        store.recordObserved("com.whatsapp", watchedMask = 1 shl StatusAppBits.LINE_BIT)
        assertNull(store.lastSeenByBit()[StatusAppBits.WHATSAPP_BIT])
        assertFalse(prefs.all.keys.any { it.contains("line") })
    }

    @Test fun backwardClockJumpResetsFutureAnchor() {
        clock.instant = Instant.parse("2027-01-10T00:00:00Z")
        store.markListenerConnected()
        clock.instant = start
        store.markListenerConnected()
        assertEquals(start.toEpochMilli(), store.trackingStartedEpochMs())
    }

    @Test fun statusAppBitsMatchWatchAppOrdinals() {
        assertEquals(WatchApp.LINE.ordinal, StatusAppBits.LINE_BIT)
        assertEquals(WatchApp.SMS.ordinal, StatusAppBits.SMS_BIT)
        assertEquals(WatchApp.MESSENGER.ordinal, StatusAppBits.MESSENGER_BIT)
        assertEquals(WatchApp.WHATSAPP.ordinal, StatusAppBits.WHATSAPP_BIT)
        assertEquals(WatchApp.TELEGRAM.ordinal, StatusAppBits.TELEGRAM_BIT)
    }

    @Test fun widgetTimestampFormatsTodayVsPreviousDate() {
        val zone = ZoneId.of("Asia/Tokyo")
        val now = Instant.parse("2026-12-29T06:00:00Z").toEpochMilli() // 15:00 JST
        val earlierToday = Instant.parse("2026-12-29T05:22:00Z").toEpochMilli() // 14:22 JST
        val yesterday = Instant.parse("2026-12-28T05:22:00Z").toEpochMilli() // 12/28 14:22 JST

        assertEquals(
            "today:14:22",
            ShibaWidgetProvider.formatLastChecked(earlierToday, now, zone, { "today:$it" }, { "date:$it" }),
        )
        assertEquals(
            "date:12/28 14:22",
            ShibaWidgetProvider.formatLastChecked(yesterday, now, zone, { "today:$it" }, { "date:$it" }),
        )
    }

    @Test fun reminderDatesRoundTripSafely() {
        assertNull(store.lastReminderDateIso())
        store.recordReminderDateIso("2026-12-29")
        store.recordScheduledDateIso("2026-12-30")
        assertEquals("2026-12-29", store.lastReminderDateIso())
        assertEquals("2026-12-30", store.lastScheduledDateIso())
    }
}

private class MutableStatusClock(var instant: Instant, private val zoneId: ZoneId) : Clock() {
    override fun getZone(): ZoneId = zoneId
    override fun withZone(zone: ZoneId): Clock = MutableStatusClock(instant, zone)
    override fun instant(): Instant = instant
}

private class MemoryStatusPrefs : SharedPreferences, SharedPreferences.Editor {
    private val saved = mutableMapOf<String, Any>()
    private val pending = mutableMapOf<String, Any?>()

    override fun getAll(): Map<String, Any> = saved.toMap()
    override fun contains(key: String) = key in saved
    override fun edit(): SharedPreferences.Editor = this
    override fun putBoolean(key: String, value: Boolean) = apply { pending[key] = value }
    override fun putInt(key: String, value: Int) = apply { pending[key] = value }
    override fun putLong(key: String, value: Long) = apply { pending[key] = value }
    override fun putString(key: String, value: String?) = apply { pending[key] = value }
    override fun apply() {
        pending.forEach { (k, v) -> if (v == null) saved.remove(k) else saved[k] = v }
        pending.clear()
    }

    override fun clear(): SharedPreferences.Editor = error("Unexpected clear")
    override fun commit(): Boolean = error("Unexpected commit")
    override fun remove(key: String): SharedPreferences.Editor = apply { pending[key] = null }
    override fun putFloat(key: String, value: Float): SharedPreferences.Editor = error("Unexpected float")
    override fun putStringSet(key: String, values: Set<String>?): SharedPreferences.Editor = error("Unexpected set")
    override fun getBoolean(key: String, fallback: Boolean): Boolean = error("Unexpected read")
    override fun getInt(key: String, fallback: Int): Int = error("Unexpected read")
    override fun getLong(key: String, fallback: Long): Long = error("Unexpected read")
    override fun getFloat(key: String, fallback: Float): Float = error("Unexpected read")
    override fun getString(key: String, fallback: String?): String? = error("Unexpected read")
    override fun getStringSet(key: String, fallback: Set<String>?): Set<String>? = error("Unexpected read")
    override fun registerOnSharedPreferenceChangeListener(listener: OnSharedPreferenceChangeListener) = error("Unexpected listener")
    override fun unregisterOnSharedPreferenceChangeListener(listener: OnSharedPreferenceChangeListener) = error("Unexpected listener")
}
