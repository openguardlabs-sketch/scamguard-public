package com.example.mvpv1.status

import android.content.Context
import android.content.SharedPreferences
import java.time.Clock
import java.util.concurrent.atomic.AtomicReference

/**
 * Timestamps-only status store (`scamguard_status`).
 *
 * Live listener binding state stays strictly in RAM (starts `UNKNOWN` on every process start)
 * so a killed/rebooted process never falsely claims `ON`. Never stores message text or PII.
 */
internal class StatusStore(
    private val prefs: SharedPreferences,
    private val clock: Clock = Clock.systemDefaultZone(),
) {
    constructor(context: Context, clock: Clock = Clock.systemDefaultZone()) : this(
        prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE),
        clock = clock,
    )

    private val lock = Any()
    private val liveListenerState = AtomicReference(ListenerState.UNKNOWN)

    fun listenerState(): ListenerState = liveListenerState.get()

    fun markListenerConnected() = synchronized(lock) {
        val now = clock.millis()
        liveListenerState.set(ListenerState.CONNECTED)
        val editor = prefs.edit().putLong(KEY_LAST_CHECKED_MS, now)
        if (shouldResetAnchor(KEY_TRACKING_STARTED_MS, now)) {
            editor.putLong(KEY_TRACKING_STARTED_MS, now)
        }
        editor.apply()
    }

    fun markListenerDisconnected() = synchronized(lock) {
        liveListenerState.set(ListenerState.DISCONNECTED)
        prefs.edit().putLong(KEY_LAST_CHECKED_MS, clock.millis()).apply()
    }

    fun recordObserved(appPackage: String, watchedMask: Int = StatusAppBits.SUPPORTED_MASK) = synchronized(lock) {
        val now = clock.millis()
        val editor = prefs.edit().putLong(KEY_LAST_CHECKED_MS, now)
        if (shouldResetAnchor(KEY_TRACKING_STARTED_MS, now)) {
            editor.putLong(KEY_TRACKING_STARTED_MS, now)
        }
        val bit = StatusAppBits.bitForPackage(appPackage)
        if (bit != null && (watchedMask and (1 shl bit)) != 0) {
            editor.putLong(lastSeenKey(bit), now).putBoolean(nudgedKey(bit), false)
        }
        editor.apply()
    }

    fun lastCheckedEpochMs(): Long? = synchronized(lock) {
        readPositiveLong(KEY_LAST_CHECKED_MS)
    }

    fun trackingStartedEpochMs(): Long? = synchronized(lock) {
        readPositiveLong(KEY_TRACKING_STARTED_MS)
    }

    fun lastSeenByBit(): Map<Int, Long> = synchronized(lock) {
        val now = clock.millis()
        (0 until MAX_BITS).mapNotNull { bit ->
            readPositiveLong(lastSeenKey(bit))?.coerceAtMost(now)?.let { bit to it }
        }.toMap()
    }

    fun nudgedBits(): Set<Int> = synchronized(lock) {
        (0 until MAX_BITS).filter { prefs.getBooleanSafe(nudgedKey(it)) }.toSet()
    }

    fun markNudged(bit: Int) = synchronized(lock) {
        if (bit in 0 until MAX_BITS) prefs.edit().putBoolean(nudgedKey(bit), true).apply()
    }

    fun clearNudged(bit: Int) = synchronized(lock) {
        if (bit in 0 until MAX_BITS) prefs.edit().putBoolean(nudgedKey(bit), false).apply()
    }

    fun lastReminderDateIso(): String? = synchronized(lock) {
        prefs.all[KEY_LAST_REMINDER_DATE] as? String
    }

    fun recordReminderDateIso(dateIso: String) = synchronized(lock) {
        prefs.edit().putString(KEY_LAST_REMINDER_DATE, dateIso).apply()
    }

    fun lastScheduledDateIso(): String? = synchronized(lock) {
        prefs.all[KEY_LAST_SCHEDULED_DATE] as? String
    }

    fun recordScheduledDateIso(dateIso: String) = synchronized(lock) {
        prefs.edit().putString(KEY_LAST_SCHEDULED_DATE, dateIso).apply()
    }

    fun evaluateProtection(
        hasListenerAccess: Boolean,
        hasPostPermission: Boolean,
        allWatchedSilent: Boolean = false,
    ): ProtectionStatus {
        if (!hasListenerAccess || !hasPostPermission || allWatchedSilent) return ProtectionStatus.OFF
        return when (liveListenerState.get()) {
            ListenerState.CONNECTED -> ProtectionStatus.ON
            ListenerState.DISCONNECTED -> ProtectionStatus.OFF
            ListenerState.UNKNOWN -> ProtectionStatus.UNKNOWN
        }
    }

    private fun shouldResetAnchor(key: String, nowMs: Long): Boolean {
        val existing = readPositiveLong(key)
        return existing == null || existing > nowMs
    }

    private fun readPositiveLong(key: String): Long? =
        (prefs.all[key] as? Long)?.takeIf { it > 0L }

    private fun SharedPreferences.getBooleanSafe(key: String): Boolean = all[key] == true

    internal companion object {
        const val PREFS_NAME = "scamguard_status"
        const val KEY_LAST_CHECKED_MS = "last_checked_ms"
        const val KEY_TRACKING_STARTED_MS = "tracking_started_ms"
        const val KEY_LAST_REMINDER_DATE = "last_reminder_date"
        const val KEY_LAST_SCHEDULED_DATE = "last_scheduled_date"
        const val MAX_BITS = 16

        fun lastSeenKey(bit: Int): String = "last_seen_bit_$bit"
        fun nudgedKey(bit: Int): String = "nudged_bit_$bit"
    }
}
