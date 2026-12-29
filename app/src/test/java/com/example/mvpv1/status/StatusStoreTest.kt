package com.example.mvpv1.status

import android.content.SharedPreferences
import android.content.SharedPreferences.OnSharedPreferenceChangeListener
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

    @Test fun observingTargetPackageRecordsTimestampAndClearsNudge() {
        store.markNudged(StatusAppBits.LINE_BIT)
        assertTrue(StatusAppBits.LINE_BIT in store.nudgedBits())

        store.recordObserved("jp.naver.line.android")
        assertFalse(StatusAppBits.LINE_BIT in store.nudgedBits())
        assertEquals(start.toEpochMilli(), store.lastSeenByBit()[StatusAppBits.LINE_BIT])
        assertFalse(prefs.all.keys.any { it.contains("line") })
    }

    @Test fun reminderDateRoundTripsSafely() {
        assertNull(store.lastReminderDateIso())
        store.recordReminderDateIso("2026-12-29")
        assertEquals("2026-12-29", store.lastReminderDateIso())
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
