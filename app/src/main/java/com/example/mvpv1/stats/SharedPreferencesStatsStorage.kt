package com.example.mvpv1.stats

import android.content.Context
import android.content.SharedPreferences

/**
 * [StatsStorage] backed by private-mode [SharedPreferences] file `scamguard_stats`.
 *
 * Stores only primitives: ISO date string (`stats_date`) and detection count (`stats_count`).
 * Updates both values inside a single `edit()` block with `apply()` so they cannot disagree.
 */
class SharedPreferencesStatsStorage(
    private val prefs: SharedPreferences,
) : StatsStorage {

    constructor(context: Context) : this(
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE),
    )

    override fun read(): StatsSnapshot {
        val date = try {
            prefs.getString(KEY_DATE, null)
        } catch (_: ClassCastException) {
            null
        }
        val count = try {
            prefs.getInt(KEY_COUNT, 0)
        } catch (_: ClassCastException) {
            0
        }
        return StatsSnapshot(dateIso = date, count = count)
    }

    override fun write(dateIso: String, count: Int) {
        // Atomic edit block keeps date and count consistent across crashes or process kills.
        prefs.edit()
            .putString(KEY_DATE, dateIso)
            .putInt(KEY_COUNT, count)
            .apply()
    }

    companion object {
        const val PREFS_NAME = "scamguard_stats"
        const val KEY_DATE = "stats_date"
        const val KEY_COUNT = "stats_count"
    }
}
