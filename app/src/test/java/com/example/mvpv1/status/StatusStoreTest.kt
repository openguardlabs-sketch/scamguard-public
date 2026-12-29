package com.example.mvpv1.status

import android.content.SharedPreferences
import android.content.SharedPreferences.OnSharedPreferenceChangeListener
import com.example.mvpv1.alerts.AlertPolicy
import com.example.mvpv1.capture.TargetAppRegistry
import com.example.mvpv1.setup.WATCH_APPS_MASK
import com.example.mvpv1.setup.WatchApp
import com.example.mvpv1.ui.home.ScamLogSanitizer
import com.example.mvpv1.widget.ShibaWidgetProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Clock
import java.time.Instant
import java.time.ZoneId

internal class StatusStoreTest {
    private val prefs = MemoryStatusPrefs()
    private val start = Instant.parse("2026-12-29T01:00:00Z")
    private val clock = MutableStatusClock(start, ZoneId.of("Asia/Tokyo"))
    private val store = StatusStore(prefs, clock)

    @Test fun freshStoreStartsUnknownAndPermissionsGateStatus() {
        assertEquals(ListenerState.UNKNOWN, store.listenerState())
        assertNull(store.lastCheckedEpochMs())
        assertEquals(ProtectionStatus.UNKNOWN, store.evaluateProtection(hasListenerAccess = true, hasPostPermission = true))
        assertEquals(ProtectionStatus.OFF, store.evaluateProtection(hasListenerAccess = true, hasPostPermission = false))
        assertEquals(ProtectionStatus.OFF, store.evaluateProtection(hasListenerAccess = false, hasPostPermission = true))
    }

    @Test fun processRestartNeverClaimsOnFromStaleConnectedState() {
        store.markListenerConnected()
        assertEquals(ProtectionStatus.ON, store.evaluateProtection(true, true))

        val afterProcessDeath = StatusStore(prefs, clock)
        assertEquals(ListenerState.UNKNOWN, afterProcessDeath.listenerState())
        assertEquals(ProtectionStatus.UNKNOWN, afterProcessDeath.evaluateProtection(true, true))
    }

    @Test fun allWatchedSilentForcesOffStatus() {
        store.markListenerConnected()
        assertEquals(ProtectionStatus.OFF, store.evaluateProtection(true, true, allWatchedSilent = true))
    }

    @Test fun connectAndDisconnectUpdateStatusAndTimestampsOnly() {
        store.markListenerConnected()
        assertEquals(ProtectionStatus.ON, store.evaluateProtection(true, true))
        assertEquals(start.toEpochMilli(), store.lastCheckedEpochMs())
        assertEquals(start.toEpochMilli(), store.trackingStartedEpochMs())

        clock.instant = start.plusSeconds(300)
        store.markListenerDisconnected()
        assertEquals(ProtectionStatus.OFF, store.evaluateProtection(true, true))
        assertEquals(start.plusSeconds(300).toEpochMilli(), store.lastCheckedEpochMs())
    }

    @Test fun observingRespectsWatchedMaskAndClearsNudge() {
        store.markNudged(StatusAppBits.LINE_BIT)
        store.recordObserved("jp.naver.line.android", watchedMask = 1 shl StatusAppBits.LINE_BIT)
        assertFalse(StatusAppBits.LINE_BIT in store.nudgedBits())
        assertEquals(start.toEpochMilli(), store.lastSeenByBit()[StatusAppBits.LINE_BIT])

        // Unselected WhatsApp updates last_checked_ms but must not record per-app silence state.
        store.recordObserved("com.whatsapp", watchedMask = 1 shl StatusAppBits.LINE_BIT)
        assertNull(store.lastSeenByBit()[StatusAppBits.WHATSAPP_BIT])
        assertFalse(prefs.all.keys.any { it.contains("line") })
    }

    @Test fun backwardClockJumpResetsFutureAnchor() {
        clock.instant = Instant.parse("2027-01-10T00:00:00Z")
        store.markListenerConnected()
        clock.instant = start
        store.markListenerConnected()
        assertEquals(start.toEpochMilli(), store.trackingStartedEpochMs())
    }

    @Test fun statusAppBitsMatchAllWatchAppOrdinalsRegistryAndExactLabels() {
        assertEquals(WATCH_APPS_MASK, StatusAppBits.SUPPORTED_MASK)
        assertEquals(WatchApp.LINE.ordinal, StatusAppBits.LINE_BIT)
        assertEquals(WatchApp.SMS.ordinal, StatusAppBits.SMS_BIT)
        assertEquals(WatchApp.GMAIL.ordinal, StatusAppBits.GMAIL_BIT)
        assertEquals(WatchApp.YAHOO_MAIL.ordinal, StatusAppBits.YAHOO_MAIL_BIT)
        assertEquals(WatchApp.DOCOMO_MAIL.ordinal, StatusAppBits.DOCOMO_MAIL_BIT)
        assertEquals(WatchApp.AU_MAIL.ordinal, StatusAppBits.AU_MAIL_BIT)
        assertEquals(WatchApp.SB_MAIL.ordinal, StatusAppBits.SB_MAIL_BIT)
        assertEquals(WatchApp.RAKUTEN_MAIL.ordinal, StatusAppBits.RAKUTEN_MAIL_BIT)
        assertEquals(WatchApp.OUTLOOK.ordinal, StatusAppBits.OUTLOOK_BIT)
        assertEquals(WatchApp.INSTAGRAM.ordinal, StatusAppBits.INSTAGRAM_BIT)
        assertEquals(WatchApp.X_TWITTER.ordinal, StatusAppBits.X_TWITTER_BIT)
        assertEquals(WatchApp.MESSENGER.ordinal, StatusAppBits.MESSENGER_BIT)
        assertEquals(WatchApp.WHATSAPP.ordinal, StatusAppBits.WHATSAPP_BIT)
        assertEquals(WatchApp.TELEGRAM.ordinal, StatusAppBits.TELEGRAM_BIT)
        assertEquals(WatchApp.DISCORD.ordinal, StatusAppBits.DISCORD_BIT)
        assertEquals(WatchApp.WECHAT.ordinal, StatusAppBits.WECHAT_BIT)
        val expected = listOf(
            Tuple("jp.naver.line.android", StatusAppBits.LINE_BIT, "LINE", "LN"),
            Tuple("com.google.android.apps.messaging", StatusAppBits.SMS_BIT, "SMS", "SM"),
            Tuple("com.samsung.android.messaging", StatusAppBits.SMS_BIT, "SMS", "SM"),
            Tuple("com.android.mms", StatusAppBits.SMS_BIT, "SMS", "SM"),
            Tuple("com.nttdocomo.android.msg", StatusAppBits.SMS_BIT, "+メッセージ", "＋"),
            Tuple("com.kddi.android.cmail", StatusAppBits.SMS_BIT, "+メッセージ", "＋"),
            Tuple("jp.softbank.mb.plusmessage", StatusAppBits.SMS_BIT, "+メッセージ", "＋"),
            Tuple("com.google.android.gm", StatusAppBits.GMAIL_BIT, "Gmail", "GM"),
            Tuple("jp.co.yahoo.android.ymail", StatusAppBits.YAHOO_MAIL_BIT, "Yahoo!メール", "YM"),
            Tuple("jp.co.nttdocomo.carriermail", StatusAppBits.DOCOMO_MAIL_BIT, "ドコモメール", "DM"),
            Tuple("com.nttdocomo.android.docomomail", StatusAppBits.DOCOMO_MAIL_BIT, "ドコモメール", "DM"),
            Tuple("com.kddi.android.aumail", StatusAppBits.AU_MAIL_BIT, "auメール", "AU"),
            Tuple("jp.softbank.mb.mail", StatusAppBits.SB_MAIL_BIT, "ソフトバンクメール", "SB"),
            Tuple("jp.co.yahoo.android.ymobile.mail", StatusAppBits.SB_MAIL_BIT, "Y!mobileメール", "YB"),
            Tuple("jp.co.rakuten.android.mailer", StatusAppBits.RAKUTEN_MAIL_BIT, "楽天メール", "RM"),
            Tuple("com.microsoft.office.outlook", StatusAppBits.OUTLOOK_BIT, "Outlook", "OL"),
            Tuple("com.instagram.android", StatusAppBits.INSTAGRAM_BIT, "Instagram", "IG"),
            Tuple("com.twitter.android", StatusAppBits.X_TWITTER_BIT, "X", "X"),
            Tuple("com.facebook.orca", StatusAppBits.MESSENGER_BIT, "Messenger", "MS"),
            Tuple("com.whatsapp", StatusAppBits.WHATSAPP_BIT, "WhatsApp", "WA"),
            Tuple("com.whatsapp.w4b", StatusAppBits.WHATSAPP_BIT, "WhatsApp Business", "WB"),
            Tuple("org.telegram.messenger", StatusAppBits.TELEGRAM_BIT, "Telegram", "TG"),
            Tuple("com.discord", StatusAppBits.DISCORD_BIT, "Discord", "DC"),
            Tuple("com.tencent.mm", StatusAppBits.WECHAT_BIT, "WeChat", "WC"),
        )
        assertEquals(expected.map { it.pkg }.toSet(), StatusAppBits.packageToBit.keys)
        assertEquals(WatchApp.entries.map { it.ordinal }.toSet(), expected.map { it.bit }.toSet())
        val monogramsByLabel = expected.associate { it.label to it.monogram }
        assertEquals(monogramsByLabel.size, monogramsByLabel.values.toSet().size)
        expected.forEach { t ->
            assertTrue("TargetAppRegistry missing ${t.pkg}", TargetAppRegistry.isTarget(t.pkg))
            assertEquals("Wrong bit for ${t.pkg}", t.bit, StatusAppBits.bitForPackage(t.pkg))
            assertEquals("Wrong label for ${t.pkg}", t.label, AlertPolicy.knownAppLabel(t.pkg))
            assertEquals("Wrong monogram for ${t.label}", t.monogram, ScamLogSanitizer.badgeMonogram(t.label))
        }
    }

    @Test fun upgradeMaskExpansionSeedsFreshAnchorsWithoutFalseOffAndSurvivesRestart() {
        store.markListenerConnected()
        store.recordObserved("jp.naver.line.android", watchedMask = 1 shl StatusAppBits.LINE_BIT)
        val upgradeTime = start.plusSeconds(25 * 3600L)
        clock.instant = upgradeTime

        val upgraded = StatusStore(prefs, clock)
        upgraded.markListenerConnected()
        upgraded.ensureSupportedMaskAnchored(StatusAppBits.SUPPORTED_MASK)

        val anchors = upgraded.trackingAnchorsByBit()
        assertEquals(upgradeTime.toEpochMilli(), anchors[StatusAppBits.GMAIL_BIT])
        assertEquals(upgradeTime.toEpochMilli(), anchors[StatusAppBits.YAHOO_MAIL_BIT])
        assertNull(anchors[StatusAppBits.LINE_BIT])

        val watched = (1 shl StatusAppBits.GMAIL_BIT) or (1 shl StatusAppBits.YAHOO_MAIL_BIT)
        val eval = SilenceMonitor.evaluate(
            watchedMask = watched,
            windowHours = 24,
            nowEpochMs = upgradeTime.toEpochMilli(),
            trackingStartedEpochMs = upgraded.trackingStartedEpochMs(),
            lastSeenByBit = upgraded.lastSeenByBit(),
            alreadyNudgedBits = upgraded.nudgedBits(),
            bitAnchors = anchors,
        )
        assertFalse(eval.allWatchedSilent)
        assertTrue(eval.silentBits.isEmpty())
        assertEquals(start.toEpochMilli(), upgraded.lastSeenByBit()[StatusAppBits.LINE_BIT])

        // Second restart must keep the seeded anchors intact rather than resetting them forward.
        clock.instant = upgradeTime.plusSeconds(10 * 3600L)
        val restarted = StatusStore(prefs, clock)
        restarted.ensureSupportedMaskAnchored(StatusAppBits.SUPPORTED_MASK)
        assertEquals(upgradeTime.toEpochMilli(), restarted.trackingAnchorsByBit()[StatusAppBits.GMAIL_BIT])
    }

    private data class Tuple(val pkg: String, val bit: Int, val label: String, val monogram: String)

    @Test fun widgetTimestampFormatsTodayVsPreviousDate() {
        val zone = ZoneId.of("Asia/Tokyo")
        val now = Instant.parse("2026-12-29T06:00:00Z").toEpochMilli() // 15:00 JST
        val earlierToday = Instant.parse("2026-12-29T05:22:00Z").toEpochMilli() // 14:22 JST
        val yesterday = Instant.parse("2026-12-28T05:22:00Z").toEpochMilli() // 12/28 14:22 JST

        assertEquals(
            "today:14:22",
            ShibaWidgetProvider.formatLastChecked(earlierToday, now, zone, { "today:$it" }, { "date:$it" }),
        )
        assertEquals(
            "date:12/28 14:22",
            ShibaWidgetProvider.formatLastChecked(yesterday, now, zone, { "today:$it" }, { "date:$it" }),
        )
    }

    @Test fun reminderDatesRoundTripSafely() {
        assertNull(store.lastReminderDateIso())
        store.recordReminderDateIso("2026-12-29")
        store.recordScheduledDateIso("2026-12-30")
        assertEquals("2026-12-29", store.lastReminderDateIso())
        assertEquals("2026-12-30", store.lastScheduledDateIso())
    }
}

private class MutableStatusClock(var instant: Instant, private val zoneId: ZoneId) : Clock() {
    override fun getZone(): ZoneId = zoneId
    override fun withZone(zone: ZoneId): Clock = MutableStatusClock(instant, zone)
    override fun instant(): Instant = instant
}

private class MemoryStatusPrefs : SharedPreferences, SharedPreferences.Editor {
    private val saved = mutableMapOf<String, Any>()
    private val pending = mutableMapOf<String, Any?>()

    override fun getAll(): Map<String, Any> = saved.toMap()
    override fun contains(key: String) = key in saved
    override fun edit(): SharedPreferences.Editor = this
    override fun putBoolean(key: String, value: Boolean) = apply { pending[key] = value }
    override fun putInt(key: String, value: Int) = apply { pending[key] = value }
    override fun putLong(key: String, value: Long) = apply { pending[key] = value }
    override fun putString(key: String, value: String?) = apply { pending[key] = value }
    override fun apply() {
        pending.forEach { (k, v) -> if (v == null) saved.remove(k) else saved[k] = v }
        pending.clear()
    }

    override fun clear(): SharedPreferences.Editor = error("Unexpected clear")
    override fun commit(): Boolean = error("Unexpected commit")
    override fun remove(key: String): SharedPreferences.Editor = apply { pending[key] = null }
    override fun putFloat(key: String, value: Float): SharedPreferences.Editor = error("Unexpected float")
    override fun putStringSet(key: String, values: Set<String>?): SharedPreferences.Editor = error("Unexpected set")
    override fun getBoolean(key: String, fallback: Boolean): Boolean = error("Unexpected read")
    override fun getInt(key: String, fallback: Int): Int = error("Unexpected read")
    override fun getLong(key: String, fallback: Long): Long = error("Unexpected read")
    override fun getFloat(key: String, fallback: Float): Float = error("Unexpected read")
    override fun getString(key: String, fallback: String?): String? = error("Unexpected read")
    override fun getStringSet(key: String, fallback: Set<String>?): Set<String>? = error("Unexpected read")
    override fun registerOnSharedPreferenceChangeListener(listener: OnSharedPreferenceChangeListener) = error("Unexpected listener")
    override fun unregisterOnSharedPreferenceChangeListener(listener: OnSharedPreferenceChangeListener) = error("Unexpected listener")
}
