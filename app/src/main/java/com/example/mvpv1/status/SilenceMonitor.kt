package com.example.mvpv1.status

/** Pure-Kotlin result of evaluating silence streaks across watched, inspectable apps. */
internal data class SilenceEvaluation(
    val silentBits: List<Int>,
    val newNudgeBits: List<Int>,
    val allWatchedSilent: Boolean,
)

/**
 * Evaluates silence streaks without `<queries>` or package inspection.
 *
 * Only bits present in both [watchedMask] and [supportedMask] are evaluated.
 * Per Decision 7, a single silent app triggers a gentle nudge only — never an OFF signal.
 */
internal object SilenceMonitor {
    private const val MS_PER_HOUR = 3_600_000L

    fun evaluate(
        watchedMask: Int,
        supportedMask: Int = StatusAppBits.SUPPORTED_MASK,
        windowHours: Int,
        nowEpochMs: Long,
        trackingStartedEpochMs: Long?,
        lastSeenByBit: Map<Int, Long>,
        alreadyNudgedBits: Set<Int>,
        bitAnchors: Map<Int, Long> = emptyMap(),
    ): SilenceEvaluation {
        val effectiveMask = watchedMask and supportedMask
        val windowMs = windowHours.coerceAtLeast(1) * MS_PER_HOUR
        val effectiveBits = (0 until StatusStore.MAX_BITS).filter { (effectiveMask and (1 shl it)) != 0 }
        if (effectiveBits.isEmpty()) return SilenceEvaluation(emptyList(), emptyList(), allWatchedSilent = false)

        val silentBits = effectiveBits.filter { bit ->
            val anchor = lastSeenByBit[bit] ?: bitAnchors[bit] ?: trackingStartedEpochMs ?: nowEpochMs
            nowEpochMs - anchor >= windowMs
        }
        val newNudges = silentBits.filterNot { it in alreadyNudgedBits }
        val allSilent = effectiveBits.size >= 2 && silentBits.size == effectiveBits.size
        return SilenceEvaluation(silentBits = silentBits, newNudgeBits = newNudges, allWatchedSilent = allSilent)
    }
}
