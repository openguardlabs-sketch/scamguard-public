package com.example.mvpv1.setup

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

internal class AppCatalogTest {
    @Test fun aliasMatchingFoldsKatakanaAndFullWidth() {
        assertTrue(WatchApp.LINE in matchWatchApps("ライン"))
        assertTrue(WatchApp.LINE in matchWatchApps("らいん"))
        assertTrue(WatchApp.LINE in matchWatchApps("ＬＩＮ"))
        assertTrue(WatchApp.YAHOO_MAIL in matchWatchApps("やふー"))
        assertTrue(WatchApp.DOCOMO_MAIL in matchWatchApps("どこ"))
        assertTrue(WatchApp.INSTAGRAM in matchWatchApps("いんす"))
        assertTrue(WatchApp.X_TWITTER in matchWatchApps("つい"))
    }

    @Test fun injectionAndJunkProduceNoMatchesAndNeverLeak() {
        assertTrue(matchWatchApps("<script>alert(1)</script>").isEmpty())
        assertTrue(matchWatchApps("   ---!!!\u0000\u0007   ").isEmpty())
        assertTrue(matchWatchApps("a".repeat(50_000)).isEmpty())
        assertEquals("", normalizeAppQuery("!!!@@@###"))
    }

    @Test fun watchAppsMaskCoversAllSixteenAppsWithoutOverflow() {
        assertEquals(16, WatchApp.entries.size)
        assertEquals(0xFFFF, WATCH_APPS_MASK)
        assertEquals(1 shl 0, WatchApp.LINE.bit)
        assertEquals(1 shl 1, WatchApp.SMS.bit)
        assertEquals(1 shl 2, WatchApp.GMAIL.bit)
    }

    @Test fun matchesRespectLimit() {
        val allMail = matchWatchApps("めーる")
        assertTrue(allMail.size >= 7)
        assertTrue(WatchApp.SB_MAIL in allMail)
        assertTrue(WatchApp.RAKUTEN_MAIL in allMail)
        assertTrue(WatchApp.OUTLOOK in allMail)
        assertEquals(4, matchWatchApps("めーる", limit = 4).size)
    }

    @Test fun preservesLongVowelAndPreventsFalsePositives() {
        assertTrue(matchWatchApps("メルカリ").isEmpty())
        assertEquals(WatchApp.SMS, matchWatchApps("ショートメール").first())
        assertTrue(WatchApp.SB_MAIL in matchWatchApps("Y!モバイル"))
        listOf("text", "tax", "sex", "next", "audit", "signal", "admin", "online", "微妙").forEach { word ->
            assertTrue("Expected no match for '$word'", matchWatchApps(word).isEmpty())
        }
    }

    @Test fun handlesSurrogatesAndLeadingControlCharsSafely() {
        val norm = normalizeAppQuery("a".repeat(23) + "😀")
        assertEquals(23, norm.length)
        assertTrue(WatchApp.LINE in matchWatchApps("\u0000".repeat(24) + "line"))
        assertTrue(WatchApp.LINE in matchWatchApps("\u200B".repeat(24) + "line"))
    }

    @Test fun matchesFullJapaneseAppNames() {
        assertTrue(WatchApp.INSTAGRAM in matchWatchApps("インスタグラム"))
        assertTrue(WatchApp.DISCORD in matchWatchApps("ディスコード"))
        assertTrue(WatchApp.OUTLOOK in matchWatchApps("マイクロソフト"))
        assertTrue(WatchApp.RAKUTEN_MAIL in matchWatchApps("楽天メール"))
        assertTrue(WatchApp.WECHAT in matchWatchApps("微信"))
        assertTrue(WatchApp.YAHOO_MAIL in matchWatchApps("Yahoo!メール"))
        assertTrue(WatchApp.GMAIL in matchWatchApps("Ｇメール"))
    }
}
