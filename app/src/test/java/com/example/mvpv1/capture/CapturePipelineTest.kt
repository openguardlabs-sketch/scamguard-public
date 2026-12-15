package com.example.mvpv1.capture

import com.example.mvpv1.engine.api.MessageInput
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Clock
import java.time.Instant
import java.time.ZoneId

class CapturePipelineTest {
    @Test
    fun `target app registry allows messaging apps and rejects others`() {
        assertTrue(TargetAppRegistry.isTarget("com.whatsapp"))
        assertTrue(TargetAppRegistry.isTarget("jp.naver.line.android"))
        assertFalse(TargetAppRegistry.isTarget("com.android.settings"))
    }

    @Test
    fun `extractor emits every message in EXTRA_MESSAGES so trailing hello cannot hide scam`() {
        val snapshot = NotificationSnapshot(
            packageName = "com.whatsapp",
            shouldSkipByFlags = false,
            postTime = 10_000L,
            title = "Unknown",
            conversationTitle = "Family Group",
            bigText = null,
            text = "2 new messages",
            messages = listOf(
                ChatMessageSnapshot(sender = "Scammer", text = "Click http://evil.test", timestamp = 9_500L),
                ChatMessageSnapshot(sender = null, text = "Hello", timestamp = 0L),
                ChatMessageSnapshot(sender = "Alice", text = "   ", timestamp = 9_900L),
            ),
        )

        val result = Extractor.extractFromSnapshot(snapshot)

        assertEquals(2, result.size)
        assertEquals("Scammer", result[0].titleOrSender)
        assertEquals("Click http://evil.test", result[0].body)
        assertEquals(9_500L, result[0].timestamp)
        assertEquals("Unknown", result[1].titleOrSender)
        assertEquals("Hello", result[1].body)
        assertEquals(10_000L, result[1].timestamp)
    }

    @Test
    fun `extractor prefers EXTRA_BIG_TEXT over EXTRA_TEXT and skips group summary flags`() {
        val skipped = NotificationSnapshot(
            packageName = "com.whatsapp",
            shouldSkipByFlags = true,
            postTime = 1_000L,
            title = "Bank",
            conversationTitle = null,
            bigText = "Verify now",
            text = "Verify",
        )
        assertTrue(Extractor.extractFromSnapshot(skipped).isEmpty())

        val bigTextWins = skipped.copy(shouldSkipByFlags = false, text = "Hello...")
        val extracted = Extractor.extractFromSnapshot(bigTextWins)
        assertEquals(1, extracted.size)
        assertEquals("Verify now", extracted[0].body)
    }

    @Test
    fun `extractor falls back to EXTRA_TEXT_LINES and skips blank notifications`() {
        val linesSnapshot = NotificationSnapshot(
            packageName = "jp.naver.line.android",
            shouldSkipByFlags = false,
            postTime = 5_000L,
            title = "LINE",
            conversationTitle = null,
            bigText = null,
            text = "2 unread",
            textLines = listOf("Urgent verify account", "Hello"),
        )
        val extracted = Extractor.extractFromSnapshot(linesSnapshot)
        assertEquals(listOf("Urgent verify account", "Hello"), extracted.map { it.body })

        val blank = linesSnapshot.copy(title = " ", text = "", textLines = emptyList())
        assertTrue(Extractor.extractFromSnapshot(blank).isEmpty())
    }

    @Test
    fun `deduplicator drops repeat within 30s window and allows after window`() {
        val clock = MutableClock(Instant.parse("2026-12-15T10:00:00Z"))
        val dedup = Deduplicator(clock = clock)
        val first = MessageInput("com.whatsapp", "Alice", "Hello", 1_000L)

        assertFalse(dedup.isDuplicate(first))
        clock.advanceSeconds(15)
        assertTrue(dedup.isDuplicate(first))
        clock.advanceSeconds(16)
        assertFalse(dedup.isDuplicate(first))
    }

    @Test
    fun `deduplicator tracks active notification lines past 30s without double counting`() {
        val clock = MutableClock(Instant.parse("2026-12-15T10:00:00Z"))
        val dedup = Deduplicator(clock = clock)
        val scam = MessageInput("com.whatsapp", "Bob", "Click http://evil.test", 1_000L)
        val hello = MessageInput("com.whatsapp", "Bob", "Hello", 1_200L)
        val followUp = MessageInput("com.whatsapp", "Bob", "How are you?", 301_000L)

        assertTrue(dedup.shouldProcess("notif-1", scam))
        assertTrue(dedup.shouldProcess("notif-1", hello))

        clock.advanceSeconds(300)
        assertFalse(dedup.shouldProcess("notif-1", scam))
        assertFalse(dedup.shouldProcess("notif-1", hello))
        assertTrue(dedup.shouldProcess("notif-1", followUp))

        dedup.removeNotification("notif-1")
        assertTrue(dedup.shouldProcess("notif-1", scam))
    }

    @Test
    fun `deduplicator clears active lines at midnight and avoids prefix ambiguity`() {
        val clock = MutableClock(Instant.parse("2026-12-15T23:59:50Z"), ZoneId.of("UTC"))
        val dedup = Deduplicator(clock = clock)
        val a = MessageInput("com.whatsapp", "ab", "c", 1_000L)
        val b = MessageInput("com.whatsapp", "a", "bc", 1_000L)

        assertTrue(dedup.shouldProcess("notif-1", a))
        assertTrue(dedup.shouldProcess("notif-1", b))

        clock.advanceSeconds(20)
        assertTrue(dedup.shouldProcess("notif-1", a))

        val secret = MessageInput("com.whatsapp", "SecretSender123", "SecretBody456", 1_000L)
        val chatSnap = ChatMessageSnapshot("SecretSender123", "SecretBody456", 1_000L)
        val notifSnap = NotificationSnapshot(
            packageName = "com.whatsapp",
            shouldSkipByFlags = false,
            postTime = 1_000L,
            title = "SecretSender123",
            conversationTitle = "SecretGroup789",
            bigText = "SecretBody456",
            text = "SecretBody456",
            textLines = listOf("SecretBody456"),
            messages = listOf(chatSnap),
        )
        assertFalse(secret.toString().contains("SecretSender123"))
        assertFalse(secret.toString().contains("SecretBody456"))
        assertFalse(chatSnap.toString().contains("SecretSender123"))
        assertFalse(chatSnap.toString().contains("SecretBody456"))
        assertFalse(notifSnap.toString().contains("SecretSender123"))
        assertFalse(notifSnap.toString().contains("SecretGroup789"))
        assertFalse(notifSnap.toString().contains("SecretBody456"))
    }

    @Test
    fun `deduplicator enforces notification line eviction cap`() {
        val clock = MutableClock(Instant.parse("2026-12-15T10:00:00Z"))
        val dedup = Deduplicator(clock = clock, maxLinesPerNotification = 2)
        val m1 = MessageInput("com.whatsapp", "Bob", "Msg1", 1_000L)
        val m2 = MessageInput("com.whatsapp", "Bob", "Msg2", 1_000L)
        val m3 = MessageInput("com.whatsapp", "Bob", "Msg3", 1_000L)

        assertTrue(dedup.shouldProcess("notif-1", m1))
        assertTrue(dedup.shouldProcess("notif-1", m2))
        assertTrue(dedup.shouldProcess("notif-1", m3))

        clock.advanceSeconds(35)
        assertFalse(dedup.shouldProcess("notif-1", m2))
        assertTrue(dedup.shouldProcess("notif-1", m1))
    }

    private class MutableClock(
        private var current: Instant,
        private val zoneId: ZoneId = ZoneId.of("UTC"),
    ) : Clock() {
        override fun getZone(): ZoneId = zoneId
        override fun withZone(zone: ZoneId): Clock = MutableClock(current, zone)
        override fun instant(): Instant = current
        fun advanceSeconds(seconds: Long) {
            current = current.plusSeconds(seconds)
        }
    }
}
