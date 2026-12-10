package com.example.mvpv1.capture

import android.content.SharedPreferences
import com.example.mvpv1.engine.api.MessageInput
import java.util.Objects

/**
 * Thread-safe bounded deduplicator that drops repeated notifications within [windowMs].
 * Persists only message hashes and timestamps in [prefs]; never retains or logs raw message text.
 */
internal class Deduplicator(
    private val prefs: SharedPreferences? = null,
    private val windowMs: Long = DEFAULT_WINDOW_MS,
    private val maxEntries: Int = MAX_ENTRIES,
) {
    private val seen = object : LinkedHashMap<Int, Long>(maxEntries, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<Int, Long>?): Boolean =
            size > maxEntries
    }

    init {
        prefs?.all?.forEach { (k, v) ->
            val key = k.toIntOrNull()
            val ts = v as? Long
            if (key != null && ts != null) seen[key] = ts
        }
    }

    @Synchronized
    fun isDuplicate(input: MessageInput): Boolean {
        val key = Objects.hash(input.appPackage, input.titleOrSender, input.body)
        val previous = seen[key]
        val now = input.timestamp
        if (previous != null && (now - previous) in 0L..windowMs) return true

        seen[key] = now
        prefs?.edit()?.putLong(key.toString(), now)?.apply()
        return false
    }

    private companion object {
        const val DEFAULT_WINDOW_MS = 5_000L
        const val MAX_ENTRIES = 64
    }
}
