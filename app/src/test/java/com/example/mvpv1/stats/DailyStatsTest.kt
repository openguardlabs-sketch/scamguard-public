package com.example.mvpv1.stats

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Clock
import java.time.Instant
import java.time.ZoneId

class DailyStatsTest {

    @Test
    fun freshStorageReadsZero() {
        val storage = InMemoryStatsStorage()
        val stats = DailyStats(storage, fixedClock("2026-12-25T16:30:00Z", "Asia/Tokyo"))

        assertEquals(0, stats.todayCount())
        assertEquals(0, storage.writeCount)
    }

    @Test
    fun recordDetectionIncrementsAndNeverDecrements() {
        val storage = InMemoryStatsStorage()
        val stats = DailyStats(storage, fixedClock("2026-12-26T02:00:00Z", "Asia/Tokyo"))

        stats.recordDetection()
        stats.recordDetection()
        stats.recordDetection()

        assertEquals(3, stats.todayCount())
        assertEquals(3, stats.todayCount())
        assertEquals(3, storage.writeCount)
    }

    @Test
    fun countSurvivesReinstantiation() {
        val storage = InMemoryStatsStorage()
        val clock = fixedClock("2026-12-26T05:00:00Z", "Asia/Tokyo")

        val first = DailyStats(storage, clock)
        first.recordDetection()
        first.recordDetection()

        val afterRestart = DailyStats(storage, clock)
        assertEquals(2, afterRestart.todayCount())
        afterRestart.recordDetection()
        assertEquals(3, afterRestart.todayCount())
    }

    @Test
    fun dayChangeResetsLazilyWithoutWrite() {
        val storage = InMemoryStatsStorage()
        val clock = MutableClock(Instant.parse("2026-12-26T14:59:59Z"), ZoneId.of("Asia/Tokyo"))
        val stats = DailyStats(storage, clock)

        stats.recordDetection()
        stats.recordDetection()
        assertEquals(2, stats.todayCount())
        assertEquals(2, storage.writeCount)

        // Advance past midnight in Asia/Tokyo (UTC+9: 15:00:00Z == 00:00:00+09:00).
        clock.instant = Instant.parse("2026-12-26T15:00:00Z")

        assertEquals(0, stats.todayCount())
        assertEquals(2, storage.writeCount)
        assertEquals("2026-12-26", storage.dateIso)
    }

    @Test
    fun firstDetectionOnNewDayStartsAtOneAtomically() {
        val storage = InMemoryStatsStorage()
        val clock = MutableClock(Instant.parse("2026-12-26T14:59:59Z"), ZoneId.of("Asia/Tokyo"))
        val stats = DailyStats(storage, clock)

        stats.recordDetection()
        stats.recordDetection()
        clock.instant = Instant.parse("2026-12-26T15:00:00Z")

        val writesBefore = storage.writeCount
        stats.recordDetection()

        assertEquals(1, stats.todayCount())
        assertEquals("2026-12-27", storage.dateIso)
        assertEquals(writesBefore + 1, storage.writeCount)
    }

    @Test
    fun negativeStoredCountCoercesToZero() {
        val storage = InMemoryStatsStorage(dateIso = "2026-12-26", count = -5)
        val stats = DailyStats(storage, fixedClock("2026-12-26T03:00:00Z", "Asia/Tokyo"))

        assertEquals(0, stats.todayCount())
        stats.recordDetection()
        assertEquals(1, stats.todayCount())
    }

    @Test
    fun maxIntCountDoesNotOverflow() {
        val storage = InMemoryStatsStorage(dateIso = "2026-12-26", count = Int.MAX_VALUE)
        val stats = DailyStats(storage, fixedClock("2026-12-26T03:00:00Z", "Asia/Tokyo"))

        stats.recordDetection()

        assertEquals(Int.MAX_VALUE, stats.todayCount())
    }

    private fun fixedClock(isoInstant: String, zoneId: String): Clock =
        Clock.fixed(Instant.parse(isoInstant), ZoneId.of(zoneId))

    private class InMemoryStatsStorage(
        var dateIso: String? = null,
        var count: Int = 0,
    ) : StatsStorage {
        var writeCount: Int = 0

        override fun read(): StatsSnapshot = StatsSnapshot(dateIso = dateIso, count = count)

        override fun write(dateIso: String, count: Int) {
            this.dateIso = dateIso
            this.count = count
            writeCount++
        }
    }

    private class MutableClock(
        var instant: Instant,
        private val zoneId: ZoneId,
    ) : Clock() {
        override fun getZone(): ZoneId = zoneId
        override fun withZone(zone: ZoneId): Clock = MutableClock(instant, zone)
        override fun instant(): Instant = instant
    }
}
