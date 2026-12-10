package com.example.mvpv1.capture

import com.example.mvpv1.engine.api.MessageInput
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CapturePipelineTest {
    @Test
    fun `target app registry allows messaging apps and rejects others`() {
        assertTrue(TargetAppRegistry.isTarget("com.whatsapp"))
        assertTrue(TargetAppRegistry.isTarget("jp.naver.line.android"))
        assertFalse(TargetAppRegistry.isTarget("com.android.settings"))
    }

    @Test
    fun `deduplicator drops repeat within window and allows after window`() {
        val dedup = Deduplicator(windowMs = 5_000L)
        val first = MessageInput("com.whatsapp", "Alice", "Hello", 1_000L)
        val repeat = first.copy(timestamp = 3_000L)
        val later = first.copy(timestamp = 7_000L)

        assertFalse(dedup.isDuplicate(first))
        assertTrue(dedup.isDuplicate(repeat))
        assertFalse(dedup.isDuplicate(later))
    }
}
