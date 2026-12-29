package com.example.mvpv1.status

import android.content.Context
import android.content.SharedPreferences
import java.time.Clock

/**
 * Timestamps-only status store (`scamguard_status`).
 *
 * Never stores message text, sender names, phone numbers, or alert cards.
 * Thread-safe via a private lock; all writes use `apply()`.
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

    fun listenerState(): ListenerState = synchronized(lock) {
        ListenerState.fromStoredId(prefs.all[KEY_LISTENER_STATE] as? Int)
    }

    fun markListenerConnected() = synchronized(lock) {
        val now = clock.millis()
        val editor = prefs.edit()
            .putInt(KEY_LISTENER_STATE, ListenerState.CONNECTED.storedId)
            .putLong(KEY_LAST_CHECKED_MS, now)
        if (trackingStartedEpochMs() == null) editor.putLong(KEY_TRACKING_STARTED_MS, now)
        editor.apply()
    }

    fun markListenerDisconnected() = synchronized(lock) {
        prefs.edit()
            .putInt(KEY_LISTENER_STATE, ListenerState.DISCONNECTED.storedId)
            .putLong(KEY_LAST_CHECKED_MS, clock.millis())
            .apply()
    }

    fun recordObserved(appPackage: String) = synchronized(lock) {
        val now = clock.millis()
        val editor = prefs.edit().putLong(KEY_LAST_CHECKED_MS, now)
        StatusAppBits.bitForPackage(appPackage)?.let { bit ->
            editor.putLong(lastSeenKey(bit), now).putBoolean(nudgedKey(bit), false)
        }
        if (trackingStartedEpochMs() == null) editor.putLong(KEY_TRACKING_STARTED_MS, now)
        editor.apply()
    }

    fun lastCheckedEpochMs(): Long? = synchronized(lock) {
        (prefs.all[KEY_LAST_CHECKED_MS] as? Long)?.takeIf { it > 0L }
    }

    fun trackingStartedEpochMs(): Long? = synchronized(lock) {
        (prefs.all[KEY_TRACKING_STARTED_MS] as? Long)?.takeIf { it > 0L }
    }

    fun lastSeenByBit(): Map<Int, Long> = synchronized(lock) {
        val all = prefs.all
        buildMap {
            for (bit in 0 until MAX_BITS) {
                val ts = (all[lastSeenKey(bit)] as? Long)?.takeIf { it > 0L }
                if (ts != null) put(bit, ts)
            }
        }
    }

    fun nudgedBits(): Set<Int> = synchronized(lock) {
        val all = prefs.all
        buildSet {
            for (bit in 0 until MAX_BITS) {
                if (all[nudgedKey(bit)] == true) add(bit)
            }
        }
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

    fun evaluateProtection(hasListenerAccess: Boolean, hasPostPermission: Boolean): ProtectionStatus {
        if (!hasListenerAccess || !hasPostPermission) return ProtectionStatus.OFF
        return when (listenerState()) {
            ListenerState.CONNECTED -> ProtectionStatus.ON
            ListenerState.DISCONNECTED -> ProtectionStatus.OFF
            ListenerState.UNKNOWN -> ProtectionStatus.UNKNOWN
        }
    }

    internal companion object {
        const val PREFS_NAME = "scamguard_status"
        const val KEY_LISTENER_STATE = "listener_state"
        const val KEY_LAST_CHECKED_MS = "last_checked_ms"
        const val KEY_TRACKING_STARTED_MS = "tracking_started_ms"
        const val KEY_LAST_REMINDER_DATE = "last_reminder_date"
        const val MAX_BITS = 16

        fun lastSeenKey(bit: Int): String = "last_seen_bit_$bit"
        fun nudgedKey(bit: Int): String = "nudged_bit_$bit"
    }
}
