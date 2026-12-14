package com.example.mvpv1.alertstore

import com.example.mvpv1.engine.api.MessageInput
import com.example.mvpv1.engine.api.Verdict
import java.time.Clock
import java.time.Instant
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AlertStoreTest {
    private class MutableClock(
        private var instant: Instant,
        private val zone: ZoneId = ZoneId.of("Asia/Kolkata"),
    ) : Clock() {
        override fun getZone(): ZoneId = zone
        override fun withZone(zone: ZoneId): Clock = MutableClock(instant, zone)
        override fun instant(): Instant = instant
        fun advanceSeconds(seconds: Long) {
            instant = instant.plusSeconds(seconds)
        }
    }

    private fun sampleInput(
        pkg: String = "com.whatsapp",
        sender: String = "Unknown Bank",
        body: String = "Click this link now",
        timestamp: Long = 1_000L,
        isRedacted: Boolean = false,
    ) = MessageInput(
        appPackage = pkg,
        titleOrSender = sender,
        body = body,
        timestamp = timestamp,
        isRedacted = isRedacted,
    )

    @Test
    fun `safe verdicts are ignored and not stored`() {
        val store = AlertStore()
        val result = store.add(sampleInput(), Verdict.SAFE)

        assertNull(result)
        assertEquals(0, store.count())
        assertTrue(store.getAll().isEmpty())
    }

    @Test
    fun `adds cards with unique ids and returns newest first`() {
        val store = AlertStore()
        val older = store.add(sampleInput(sender = "A", timestamp = 1_000L), Verdict.SUSPICIOUS)!!
        val newer = store.add(sampleInput(sender = "B", timestamp = 2_000L), Verdict.DANGEROUS)!!

        assertNotEquals(older.id, newer.id)
        assertEquals(2, store.count())
        assertEquals(listOf(newer, older), store.getAll())
        assertEquals(older, store.getById(older.id))
    }

    @Test
    fun `remove deletes card on dismiss and lowers count`() {
        val store = AlertStore()
        val first = store.add(sampleInput(timestamp = 1_000L), Verdict.SUSPICIOUS)!!
        val second = store.add(sampleInput(timestamp = 2_000L), Verdict.DANGEROUS)!!

        assertTrue(store.remove(first.id))
        assertFalse(store.remove(first.id))
        assertNull(store.getById(first.id))
        assertEquals(1, store.count())
        assertEquals(listOf(second), store.getAll())
    }

    @Test
    fun `new store instance starts empty proving ram only lifecycle`() {
        val store1 = AlertStore()
        store1.add(sampleInput(), Verdict.DANGEROUS)
        assertEquals(1, store1.count())

        val store2 = AlertStore()
        assertEquals(0, store2.count())
        assertTrue(store2.getAll().isEmpty())
    }

    @Test
    fun `midnight rollover wipes prior day cards lazily`() {
        val clock = MutableClock(Instant.parse("2026-12-14T18:29:50Z")) // 23:59:50 IST
        val store = AlertStore(clock = clock)

        val nightCard = store.add(sampleInput(timestamp = 1_000L), Verdict.DANGEROUS)!!
        assertEquals(1, store.count())

        clock.advanceSeconds(15) // 00:00:05 IST next day
        assertEquals(0, store.count())
        assertNull(store.getById(nightCard.id))
        assertFalse(store.remove(nightCard.id))
        assertTrue(store.getAll().isEmpty())
    }

    @Test
    fun `message arriving before midnight and processed after midnight stays for new day`() {
        val clock = MutableClock(Instant.parse("2026-12-14T18:30:01Z")) // 00:00:01 IST
        val store = AlertStore(clock = clock)
        val preMidnightPostTime = Instant.parse("2026-12-14T18:29:58Z").toEpochMilli()

        val card = store.add(sampleInput(timestamp = preMidnightPostTime), Verdict.DANGEROUS)
        assertNotNull(card)
        assertEquals(1, store.count())
    }

    @Test
    fun `memory cap evicts oldest suspicious card before dangerous card`() {
        // Each short card is ~256 bytes, so 600 bytes fits 2 cards and forces eviction on the 3rd.
        val store = AlertStore(maxBytes = 600L)
        val dangerous = store.add(sampleInput(sender = "S1", body = "B1", timestamp = 1_000L), Verdict.DANGEROUS)!!
        val suspicious = store.add(sampleInput(sender = "S2", body = "B2", timestamp = 2_000L), Verdict.SUSPICIOUS)!!
        val newest = store.add(sampleInput(sender = "S3", body = "B3", timestamp = 3_000L), Verdict.SUSPICIOUS)!!

        assertEquals(2, store.count())
        assertTrue(store.estimatedBytesUsed() <= 600L)
        assertNotNull(store.getById(dangerous.id))
        assertNull(store.getById(suspicious.id))
        assertNotNull(store.getById(newest.id))
    }

    @Test
    fun `toString redacts sender and message body`() {
        val secretSender = "SECRET_BANK_SENDER"
        val secretBody = "SECRET_OTP_PHISHING_LINK"
        val store = AlertStore()
        val card = store.add(sampleInput(sender = secretSender, body = secretBody), Verdict.DANGEROUS)!!

        val rendered = card.toString()
        assertFalse(rendered.contains(secretSender))
        assertFalse(rendered.contains(secretBody))
        assertTrue(rendered.contains("DANGEROUS"))
        assertTrue(rendered.contains("com.whatsapp"))
    }
}
