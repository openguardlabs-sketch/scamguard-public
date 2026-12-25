package com.example.mvpv1.stats

/**
 * Number-only persistence contract for [DailyStats].
 *
 * Implementations store only an ISO calendar date string and a non-negative integer count.
 * Never store message text, sender names, or card contents.
 */
interface StatsStorage {
    fun read(): StatsSnapshot
    fun write(dateIso: String, count: Int)
}

/**
 * Snapshot of the persisted daily counter.
 */
data class StatsSnapshot(
    val dateIso: String?,
    val count: Int,
)
