package com.example.mvpv1.stats

import java.time.Clock
import java.time.LocalDate

/**
 * Number-only daily detection counter stored with its calendar date.
 *
 * Resets lazily: if the saved ISO date differs from today in [clock]'s time zone,
 * [todayCount] returns `0` without writing to disk. Thread-safe via a private
 * [synchronized] lock. Never stores message text, sender names, or card contents.
 */
class DailyStats(
    private val storage: StatsStorage,
    private val clock: Clock = Clock.systemDefaultZone(),
) {
    private val lock = Any()

    fun recordDetection() {
        synchronized(lock) {
            val today = LocalDate.now(clock).toString()
            val snapshot = storage.read()
            val current = if (snapshot.dateIso == today) snapshot.count.coerceAtLeast(0) else 0
            val next = if (current < Int.MAX_VALUE) current + 1 else current
            storage.write(dateIso = today, count = next)
        }
    }

    fun todayCount(): Int = synchronized(lock) {
        val today = LocalDate.now(clock).toString()
        val snapshot = storage.read()
        if (snapshot.dateIso == today) snapshot.count.coerceAtLeast(0) else 0
    }
}
