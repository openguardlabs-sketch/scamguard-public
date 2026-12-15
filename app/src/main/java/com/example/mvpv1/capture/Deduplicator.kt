package com.example.mvpv1.capture

import com.example.mvpv1.engine.api.MessageInput
import java.nio.charset.StandardCharsets
import java.security.MessageDigest
import java.time.Clock
import java.time.LocalDate

/**
 * Thread-safe RAM-only deduplicator using SHA-256 fingerprints.
 *
 * Tracks both active notification lines (by notification key) and a 30s sliding window so
 * chat updates cannot mask unread messages or double-count previously seen lines.
 * Never persists or logs raw message text or hashes.
 */
internal class Deduplicator(
    private val clock: Clock = Clock.systemDefaultZone(),
    private val windowMs: Long = DEFAULT_WINDOW_MS,
    private val maxSeenEntries: Int = MAX_SEEN_ENTRIES,
    private val maxTrackedNotifications: Int = MAX_TRACKED_NOTIFICATIONS,
    private val maxLinesPerNotification: Int = MAX_LINES_PER_NOTIFICATION,
) {
    private var activeDate: LocalDate = LocalDate.now(clock)

    private val seenByWindow = object : LinkedHashMap<String, Long>(maxSeenEntries, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, Long>?): Boolean =
            size > maxSeenEntries
    }

    private val seenByNotification =
        object : LinkedHashMap<String, ArrayDeque<String>>(maxTrackedNotifications, 0.75f, true) {
            override fun removeEldestEntry(
                eldest: MutableMap.MutableEntry<String, ArrayDeque<String>>?,
            ): Boolean = size > maxTrackedNotifications
        }

    @Synchronized
    fun shouldProcess(notificationKey: String?, input: MessageInput): Boolean {
        pruneIfNewDay(LocalDate.now(clock))
        val hash = sha256Key(input)
        if (isSeenInNotification(notificationKey, hash)) return false

        val now = clock.millis()
        val previous = seenByWindow[hash]
        if (previous != null && (now - previous) in 0L..windowMs) {
            rememberForNotification(notificationKey, hash)
            return false
        }

        seenByWindow[hash] = now
        rememberForNotification(notificationKey, hash)
        return true
    }

    fun isDuplicate(input: MessageInput): Boolean = !shouldProcess(null, input)

    @Synchronized
    fun removeNotification(notificationKey: String?) {
        if (notificationKey != null) {
            seenByNotification.remove(notificationKey)
        }
    }

    private fun pruneIfNewDay(today: LocalDate) {
        if (today == activeDate) return
        seenByWindow.clear()
        seenByNotification.clear()
        activeDate = today
    }

    private fun isSeenInNotification(notificationKey: String?, hash: String): Boolean {
        if (notificationKey == null) return false
        return seenByNotification[notificationKey]?.contains(hash) == true
    }

    private fun rememberForNotification(notificationKey: String?, hash: String) {
        if (notificationKey == null) return
        val hashes = seenByNotification.getOrPut(notificationKey) { ArrayDeque() }
        if (hash in hashes) return
        if (hashes.size >= maxLinesPerNotification) hashes.removeFirst()
        hashes.addLast(hash)
    }

    private fun sha256Key(input: MessageInput): String {
        val digest = MessageDigest.getInstance("SHA-256")
        updatePart(digest, input.appPackage)
        updatePart(digest, input.titleOrSender)
        updatePart(digest, input.body)
        return toHex(digest.digest())
    }

    private fun updatePart(digest: MessageDigest, value: String) {
        val bytes = value.toByteArray(StandardCharsets.UTF_8)
        digest.update("${bytes.size}:".toByteArray(StandardCharsets.UTF_8))
        digest.update(bytes)
        digest.update(0)
    }

    private fun toHex(bytes: ByteArray): String {
        val out = CharArray(bytes.size * 2)
        for (i in bytes.indices) {
            val v = bytes[i].toInt() and 0xFF
            out[i * 2] = HEX_CHARS[v ushr 4]
            out[i * 2 + 1] = HEX_CHARS[v and 0x0F]
        }
        return String(out)
    }

    private companion object {
        const val DEFAULT_WINDOW_MS = 30_000L
        const val MAX_SEEN_ENTRIES = 64
        const val MAX_TRACKED_NOTIFICATIONS = 64
        const val MAX_LINES_PER_NOTIFICATION = 32
        val HEX_CHARS = charArrayOf(
            '0', '1', '2', '3', '4', '5', '6', '7', '8', '9', 'a', 'b', 'c', 'd', 'e', 'f',
        )
    }
}
