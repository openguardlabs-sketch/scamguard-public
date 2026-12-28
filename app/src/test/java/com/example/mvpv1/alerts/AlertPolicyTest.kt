package com.example.mvpv1.alerts

import com.example.mvpv1.engine.api.Verdict
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.UUID

internal class AlertPolicyTest {
    @Test fun nextAlertIdStaysInReservedRangeAndWrapsSafely() {
        assertEquals(AlertPolicy.MIN_ALERT_ID, AlertPolicy.nextAlertId(0))
        assertEquals(AlertPolicy.MIN_ALERT_ID, AlertPolicy.nextAlertId(AlertPolicy.MIN_ALERT_ID - 1))
        assertEquals(1001, AlertPolicy.nextAlertId(1000))
        assertEquals(AlertPolicy.MIN_ALERT_ID, AlertPolicy.nextAlertId(Int.MAX_VALUE))
        assertEquals(AlertPolicy.MIN_ALERT_ID, AlertPolicy.nextAlertId(-5))
    }

    @Test fun channelIdMappingRejectsSafe() {
        assertEquals(AlertPolicy.CHANNEL_DANGEROUS_ID, AlertPolicy.channelIdFor(Verdict.DANGEROUS))
        assertEquals(AlertPolicy.CHANNEL_SUSPICIOUS_ID, AlertPolicy.channelIdFor(Verdict.SUSPICIOUS))
        assertNull(AlertPolicy.channelIdFor(Verdict.SAFE))
    }

    @Test fun validCardIdAcceptsOnlyCanonicalUuids() {
        val id = UUID.randomUUID().toString()
        assertEquals(id, AlertPolicy.validCardId(id))
        assertNull(AlertPolicy.validCardId(null))
        assertNull(AlertPolicy.validCardId(""))
        assertNull(AlertPolicy.validCardId("1-2-3-4-5"))
        assertNull(AlertPolicy.validCardId("not-a-uuid"))
        assertNull(AlertPolicy.validCardId("message body secret text"))
        assertNull(AlertPolicy.validCardId("a".repeat(65)))
    }

    @Test fun evictionDropsOldestSuspiciousBeforeDangerousAndRecoversFromOverCap() {
        val active = listOf(
            AlertPolicy.ActiveAlert("d1", 1000, AlertPolicy.CHANNEL_DANGEROUS_ID, 100L),
            AlertPolicy.ActiveAlert("s1", 1001, AlertPolicy.CHANNEL_SUSPICIOUS_ID, 200L),
            AlertPolicy.ActiveAlert("s2", 1002, AlertPolicy.CHANNEL_SUSPICIOUS_ID, 300L)
        )
        assertTrue(AlertPolicy.evictionTargets(active, Verdict.DANGEROUS, maxActive = 4).isEmpty())
        assertEquals(listOf("s1"), AlertPolicy.evictionTargets(active, Verdict.DANGEROUS, maxActive = 3).map { it.tag })
        assertEquals(listOf("s1", "s2"), AlertPolicy.evictionTargets(active, Verdict.DANGEROUS, maxActive = 2).map { it.tag })
        assertFalse(AlertPolicy.shouldSkipIncoming(active, Verdict.SUSPICIOUS, maxActive = 3))
    }

    @Test fun whenFullOfDangerousNewSuspiciousIsSkippedWhileDangerousEvictsOldest() {
        val onlyDangerous = listOf(
            AlertPolicy.ActiveAlert("d1", 1000, AlertPolicy.CHANNEL_DANGEROUS_ID, 100L),
            AlertPolicy.ActiveAlert("d2", 1001, AlertPolicy.CHANNEL_DANGEROUS_ID, 200L)
        )
        assertTrue(AlertPolicy.shouldSkipIncoming(onlyDangerous, Verdict.SUSPICIOUS, maxActive = 2))
        assertTrue(AlertPolicy.evictionTargets(onlyDangerous, Verdict.SUSPICIOUS, maxActive = 2).isEmpty())
        assertFalse(AlertPolicy.shouldSkipIncoming(onlyDangerous, Verdict.DANGEROUS, maxActive = 2))
        assertEquals(listOf("d1"), AlertPolicy.evictionTargets(onlyDangerous, Verdict.DANGEROUS, maxActive = 2).map { it.tag })
    }

    @Test fun reconcileHandlesDelayedSnapshotsAndPendingCancels() {
        val s1 = AlertPolicy.ActiveAlert("s1", 1000, AlertPolicy.CHANNEL_SUSPICIOUS_ID, 100L)
        val s2 = AlertPolicy.ActiveAlert("s2", 1001, AlertPolicy.CHANNEL_SUSPICIOUS_ID, 200L)
        val reconciled = AlertPolicy.reconcileActive(
            snapshot = listOf(s1),
            pendingPosts = mapOf("s2" to s2),
            pendingCancels = setOf("s1")
        )
        assertEquals(listOf("s2"), reconciled.map { it.tag })
    }

    @Test fun parseVerdictAndKnownAppLabelsCoverTargetRegistry() {
        assertEquals(Verdict.DANGEROUS, AlertPolicy.parseVerdict("DANGEROUS"))
        assertEquals(Verdict.SUSPICIOUS, AlertPolicy.parseVerdict("SUSPICIOUS"))
        assertNull(AlertPolicy.parseVerdict("SAFE"))
        assertNull(AlertPolicy.parseVerdict("garbage"))
        assertNull(AlertPolicy.parseVerdict(null))
        assertEquals("LINE", AlertPolicy.knownAppLabel("jp.naver.line.android"))
        assertEquals("WhatsApp Business", AlertPolicy.knownAppLabel("com.whatsapp.w4b"))
        assertEquals("Viber", AlertPolicy.knownAppLabel("com.viber.voip"))
        assertEquals("Gmail", AlertPolicy.knownAppLabel("com.google.android.gm"))
        assertNull(AlertPolicy.knownAppLabel("com.evil.unknown"))
    }
}
