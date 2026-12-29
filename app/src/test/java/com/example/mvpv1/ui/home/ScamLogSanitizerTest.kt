package com.example.mvpv1.ui.home

import com.example.mvpv1.engine.api.Verdict
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

internal class ScamLogSanitizerTest {
    @Test fun sanitizesBidiControlsAndPreservesNewlinesAndCapsLength() {
        val dirty = "こんにちは\u202E詐欺\u200B\n再配達\u2028\u2029"
        assertEquals("こんにちは詐欺\n再配達", ScamLogSanitizer.sanitizeMessageText(dirty))
        assertEquals(10, ScamLogSanitizer.sanitizeMessageText("a".repeat(50), maxChars = 10).length)
    }

    @Test fun detectsAndDefangsLinksSafely() {
        val raw = "ご確認ください https://bad.example/a または http://x.test や www.phish.jp"
        assertTrue(ScamLogSanitizer.hasSuspectedLink(raw))
        val safe = ScamLogSanitizer.defangLinks(raw)
        assertFalse(safe.contains("https://"))
        assertFalse(safe.contains("http://"))
        assertFalse(safe.contains("www."))
        assertTrue(safe.contains("hxxps://bad.example/a"))
        assertTrue(safe.contains("hxxp://x.test"))
        assertTrue(safe.contains("www[.]phish.jp"))
        assertFalse(ScamLogSanitizer.hasSuspectedLink("今日はお見守り中です"))
    }

    @Test fun messageDetailViewToStringRedactsSenderAndBody() {
        val view = MessageDetailView("id-1", "LINE", "14:22", Verdict.DANGEROUS, "SECRET_SENDER", "SECRET_BODY")
        assertFalse(view.toString().contains("SECRET_SENDER"))
        assertFalse(view.toString().contains("SECRET_BODY"))
    }

    @Test fun clampedIndexHandlesEmptyAndDeletionBounds() {
        assertEquals(0, ScamLogSanitizer.clampedIndex(3, 0))
        assertEquals(1, ScamLogSanitizer.clampedIndex(2, 2))
        assertEquals(0, ScamLogSanitizer.clampedIndex(-1, 2))
    }
}
