package com.example.mvpv1.ui.home

import com.example.mvpv1.engine.api.Verdict
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

internal class ScamLogSanitizerTest {
    @Test fun sanitizesBidiZwjControlsAndEnforcesExactCapWithEllipsis() {
        val dirty = "こんにちは\u202E詐欺\u200B\u200D\n再配達\u2028\u2029"
        assertEquals("こんにちは詐欺\n再配達", ScamLogSanitizer.sanitizeMessageText(dirty))
        assertEquals("", ScamLogSanitizer.sanitizeMessageText("\u200D\u200D\u200D"))
        assertEquals("", ScamLogSanitizer.sanitizeMessageText("abc", maxChars = -5))

        // Supplementary code point at boundary must not split or exceed cap before ellipsis.
        val truncated = ScamLogSanitizer.sanitizeMessageText("a".repeat(999) + "😀", maxChars = 1000)
        assertTrue(truncated.endsWith("…"))
        assertFalse(truncated.contains("😀"))
        assertEquals(1000, truncated.length)
    }

    @Test fun detectsAndDefangsAsciiEmbeddedAndFullWidthLinks() {
        val cases = listOf(
            "https://bad.example/a",
            "確認https://bad.example/a",
            "ahttp://x.test",
            "prefix_www.phish.jp",
            "ｈｔｔｐｓ：／／bad.example/verify",
            "ht\u200Dtps://bad.example",
        )
        cases.forEach { raw ->
            val clean = ScamLogSanitizer.sanitizeMessageText(raw)
            assertTrue("Expected link detection for: $raw", ScamLogSanitizer.hasSuspectedLink(clean))
            val safe = ScamLogSanitizer.defangLinks(clean)
            assertFalse("Expected defanged output for: $raw -> $safe", ScamLogSanitizer.hasSuspectedLink(safe))
        }
        assertFalse(ScamLogSanitizer.hasSuspectedLink("今日はお見守り中です"))
    }

    @Test fun messageDetailViewToStringRedactsSenderAndBody() {
        val view = MessageDetailView("LINE", "14:22", Verdict.DANGEROUS, "SECRET_SENDER", "SECRET_BODY")
        assertFalse(view.toString().contains("SECRET_SENDER"))
        assertFalse(view.toString().contains("SECRET_BODY"))
    }

    @Test fun badgeMonogramsAndColorsAreDistinctAndNonEmpty() {
        assertEquals("LN", ScamLogSanitizer.badgeMonogram("LINE"))
        assertEquals("WA", ScamLogSanitizer.badgeMonogram("WhatsApp"))
        assertEquals("WB", ScamLogSanitizer.badgeMonogram("WhatsApp Business"))
        assertEquals("VB", ScamLogSanitizer.badgeMonogram("Viber"))
        assertEquals(0xFF047835, ScamLogSanitizer.badgeColorHex("LINE"))
    }

    @Test fun clampedIndexHandlesEmptyAndDeletionBounds() {
        assertEquals(0, ScamLogSanitizer.clampedIndex(3, 0))
        assertEquals(1, ScamLogSanitizer.clampedIndex(2, 2))
        assertEquals(0, ScamLogSanitizer.clampedIndex(-1, 2))
    }
}
