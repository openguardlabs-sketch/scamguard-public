package com.example.mvpv1.alertstore

import com.example.mvpv1.engine.api.MessageInput
import com.example.mvpv1.engine.api.Verdict
import java.time.Clock
import java.time.LocalDate
import java.util.UUID

/**
 * In-RAM cards. Deleted on "I understand".
 *
 * Thread-safe via a private [synchronized] lock. Raw message text lives in RAM only,
 * is wiped lazily when the calendar day changes at 00:00, and is never logged or persisted.
 */
class AlertStore(
    private val clock: Clock = Clock.systemDefaultZone(),
    private val maxBytes: Long = defaultMaxBytes(),
) {
    private val lock = Any()
    private val entries = mutableListOf<StoredEntry>()
    private var totalBytes = 0L

    init {
        require(maxBytes > 0L) { "maxBytes must be positive" }
    }

    fun add(message: MessageInput, level: Verdict): AlertCard? {
        if (level == Verdict.SAFE) return null
        val card = AlertCard(
            id = UUID.randomUUID().toString(),
            appPackage = message.appPackage,
            titleOrSender = message.titleOrSender,
            body = message.body,
            timestamp = message.timestamp,
            level = level,
            isRedacted = message.isRedacted,
        )
        val entryBytes = estimateBytes(card)
        if (entryBytes > maxBytes) return null

        synchronized(lock) {
            val today = LocalDate.now(clock)
            pruneExpired(today)
            evictToFit(entryBytes)
            entries.add(StoredEntry(card = card, storedDate = today, estimatedBytes = entryBytes))
            totalBytes += entryBytes
        }
        return card
    }

    fun getAll(): List<AlertCard> = synchronized(lock) {
        pruneExpired(LocalDate.now(clock))
        entries.map { it.card }.sortedByDescending { it.timestamp }
    }

    fun getById(cardId: String): AlertCard? = synchronized(lock) {
        pruneExpired(LocalDate.now(clock))
        entries.firstOrNull { it.card.id == cardId }?.card
    }

    fun remove(cardId: String): Boolean = synchronized(lock) {
        pruneExpired(LocalDate.now(clock))
        val index = entries.indexOfFirst { it.card.id == cardId }
        if (index < 0) return false
        val removed = entries.removeAt(index)
        totalBytes -= removed.estimatedBytes
        true
    }

    fun count(): Int = synchronized(lock) {
        pruneExpired(LocalDate.now(clock))
        entries.size
    }

    fun clear() {
        synchronized(lock) {
            entries.clear()
            totalBytes = 0L
        }
    }

    internal fun estimatedBytesUsed(): Long = synchronized(lock) {
        pruneExpired(LocalDate.now(clock))
        totalBytes
    }

    private fun pruneExpired(today: LocalDate) {
        val iterator = entries.iterator()
        while (iterator.hasNext()) {
            val entry = iterator.next()
            if (entry.storedDate != today) {
                totalBytes -= entry.estimatedBytes
                iterator.remove()
            }
        }
    }

    private fun evictToFit(neededBytes: Long) {
        while (totalBytes + neededBytes > maxBytes && entries.isNotEmpty()) {
            val evictIndex = findEvictionIndex()
            val removed = entries.removeAt(evictIndex)
            totalBytes -= removed.estimatedBytes
        }
    }

    private fun findEvictionIndex(): Int {
        // Drop oldest SUSPICIOUS alert before sacrificing a DANGEROUS alert.
        val suspiciousIndex = entries.indexOfFirst { it.card.level == Verdict.SUSPICIOUS }
        return if (suspiciousIndex >= 0) suspiciousIndex else 0
    }

    private fun estimateBytes(card: AlertCard): Long {
        val chars = card.id.length + card.appPackage.length + card.titleOrSender.length + card.body.length
        return chars * CHAR_BYTES + ENTRY_OVERHEAD_BYTES
    }

    private data class StoredEntry(
        val card: AlertCard,
        val storedDate: LocalDate,
        val estimatedBytes: Long,
    )

    companion object {
        private const val HEAP_FRACTION_DIVISOR = 50L
        private const val MIN_MAX_BYTES = 256L * 1024L
        private const val CHAR_BYTES = 2L
        private const val ENTRY_OVERHEAD_BYTES = 128L

        fun defaultMaxBytes(runtimeMaxBytes: Long = Runtime.getRuntime().maxMemory()): Long =
            (runtimeMaxBytes / HEAP_FRACTION_DIVISOR).coerceAtLeast(MIN_MAX_BYTES)
    }
}
