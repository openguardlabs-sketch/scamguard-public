package com.example.mvpv1.status

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

internal class SilenceMonitorTest {
    private val hourMs = 3_600_000L

    @Test fun emptyOrUnsupportedWatchedSetNeverSignalsSilence() {
        val result = SilenceMonitor.evaluate(
            watchedMask = (1 shl 16) or (1 shl 17), // Out-of-range bits outside WatchApp / SUPPORTED_MASK
            windowHours = 24,
            nowEpochMs = 48 * hourMs,
            trackingStartedEpochMs = 0L,
            lastSeenByBit = emptyMap(),
            alreadyNudgedBits = emptySet(),
        )
        assertTrue(result.silentBits.isEmpty())
        assertTrue(result.newNudgeBits.isEmpty())
        assertFalse(result.allWatchedSilent)
    }

    @Test fun singleSilentWatchedAppTriggersGentleNudgeOnceWithoutOffSignal() {
        val first = SilenceMonitor.evaluate(
            watchedMask = 1 shl StatusAppBits.LINE_BIT,
            windowHours = 24,
            nowEpochMs = 25 * hourMs,
            trackingStartedEpochMs = 0L,
            lastSeenByBit = emptyMap(),
            alreadyNudgedBits = emptySet(),
        )
        assertEquals(listOf(StatusAppBits.LINE_BIT), first.newNudgeBits)
        assertFalse(first.allWatchedSilent)

        val repeat = SilenceMonitor.evaluate(
            watchedMask = 1 shl StatusAppBits.LINE_BIT,
            windowHours = 24,
            nowEpochMs = 26 * hourMs,
            trackingStartedEpochMs = 0L,
            lastSeenByBit = emptyMap(),
            alreadyNudgedBits = setOf(StatusAppBits.LINE_BIT),
        )
        assertTrue(repeat.newNudgeBits.isEmpty())
        assertFalse(repeat.allWatchedSilent)
    }

    @Test fun perBitAnchorsPreventFalseSilenceForNewlySupportedBits() {
        val mask = (1 shl StatusAppBits.GMAIL_BIT) or (1 shl StatusAppBits.YAHOO_MAIL_BIT)
        val result = SilenceMonitor.evaluate(
            watchedMask = mask,
            windowHours = 24,
            nowEpochMs = 30 * hourMs,
            trackingStartedEpochMs = 0L,
            lastSeenByBit = emptyMap(),
            alreadyNudgedBits = emptySet(),
            bitAnchors = mapOf(StatusAppBits.GMAIL_BIT to 28 * hourMs, StatusAppBits.YAHOO_MAIL_BIT to 29 * hourMs),
        )
        assertTrue(result.silentBits.isEmpty())
        assertFalse(result.allWatchedSilent)
    }

    @Test fun multipleWatchedAppsAllSilentFlagsProtectionOffSignal() {
        val mask = (1 shl StatusAppBits.LINE_BIT) or (1 shl StatusAppBits.SMS_BIT)
        val result = SilenceMonitor.evaluate(
            watchedMask = mask,
            windowHours = 24,
            nowEpochMs = 30 * hourMs,
            trackingStartedEpochMs = 0L,
            lastSeenByBit = mapOf(StatusAppBits.LINE_BIT to 2 * hourMs, StatusAppBits.SMS_BIT to 3 * hourMs),
            alreadyNudgedBits = emptySet(),
        )
        assertEquals(listOf(StatusAppBits.LINE_BIT, StatusAppBits.SMS_BIT), result.silentBits)
        assertTrue(result.allWatchedSilent)
    }
}
