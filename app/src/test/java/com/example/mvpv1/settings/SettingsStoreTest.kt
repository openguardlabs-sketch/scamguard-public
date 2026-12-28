package com.example.mvpv1.settings

import android.content.SharedPreferences
import android.content.SharedPreferences.OnSharedPreferenceChangeListener
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Clock
import java.time.Instant
import java.time.LocalTime
import java.time.ZoneId

internal class SettingsStoreTest {
    private val prefs = MemorySettingsPrefs()
    private val clock = Clock.fixed(Instant.parse("2026-12-29T01:00:00Z"), ZoneId.of("Asia/Tokyo"))
    private val store = SettingsStore(prefs, clock = clock)

    @Test fun freshStoreReturnsSafeDefaults() {
        assertEquals(0, store.schemaVersion())
        assertFalse(store.isSetupCompleted())
        assertFalse(store.isCaregiverSetup())
        assertEquals(FamilySettings(), store.family())
        assertNull(store.numberUpdatedAtEpochMs())
        assertNull(store.dogName())
        assertEquals(LocalTime.of(19, 0), store.reminderTime())
        assertEquals(0, store.watchedSilenceApps())
        assertEquals(0, store.fontScaleTier())
        assertEquals(24, store.silenceWindowHours())
        assertEquals(2, store.ramBudgetPercent())
        assertEquals(0, prefs.writes)
    }

    @Test fun malformedValuesFallBackSafely() {
        prefs.edit()
            .putString(SettingsKeys.FAMILY_PHONE, "not-a-phone-SECRET")
            .putInt(SettingsKeys.RELATIONSHIP, 99)
            .putInt(SettingsKeys.CONTACT_APP, 77)
            .putInt(SettingsKeys.NOTIFY_FAMILY, 1)
            .putInt(SettingsKeys.REMINDER_MINUTE_OF_DAY, 1440)
            .putInt(SettingsKeys.FONT_SCALE_TIER, 5)
            .putInt(SettingsKeys.SILENCE_WINDOW_HOURS, 6)
            .putInt(SettingsKeys.RAM_BUDGET_PERCENT, 50)
            .putInt(SettingsKeys.WATCHED_APPS, 0x1_0005)
            .apply()

        assertEquals(FamilySettings(), store.family())
        assertEquals(LocalTime.of(19, 0), store.reminderTime())
        assertEquals(0, store.fontScaleTier())
        assertEquals(24, store.silenceWindowHours())
        assertEquals(2, store.ramBudgetPercent())
        assertEquals(0x0005, store.watchedSilenceApps())
    }

    @Test fun saveFamilyIsAtomicRedactedAndRecordsTimestampOnly() {
        val secretPhone = "09012345678"
        val value = FamilySettings(secretPhone, 2, ContactApp.WHATSAPP, notifyFamily = true)
        store.saveFamily(value)

        assertEquals(1, prefs.writes)
        assertEquals(value, store.family())
        assertEquals(clock.millis(), store.numberUpdatedAtEpochMs())
        assertFalse(value.toString().contains("5678"))
        assertFalse(store.family().toString().contains("5678"))
    }

    @Test fun relationshipChangeClearsPhoneNotifyAndShareConsent() {
        val enabledStore = SettingsStore(prefs, clock = clock, fullMessageEnabled = true)
        enabledStore.saveFamily(FamilySettings("09012345678", 2, ContactApp.LINE, notifyFamily = true))
        enabledStore.saveFamily(
            FamilySettings("09012345678", 2, ContactApp.LINE, notifyFamily = true, shareFullMessage = true),
        )
        assertTrue(enabledStore.family().shareFullMessage)

        enabledStore.saveFamily(
            FamilySettings("09012345678", 1, ContactApp.SMS, notifyFamily = true, shareFullMessage = true),
        )
        val after = enabledStore.family()
        assertEquals(1, after.relationship)
        assertEquals(ContactApp.SMS, after.preferredApp)
        assertNull(after.phone)
        assertFalse(after.notifyFamily)
        assertFalse(after.shareFullMessage)
        assertNull(enabledStore.numberUpdatedAtEpochMs())
    }

    @Test fun fullMessageShareIsBlockedByDefaultAndResetsOnPhoneChange() {
        store.saveFamily(FamilySettings("09012345678", 2, ContactApp.LINE, true, true))
        assertFalse(store.family().shareFullMessage)

        val enabledStore = SettingsStore(prefs, clock = clock, fullMessageEnabled = true)
        enabledStore.saveFamily(FamilySettings("09012345678", 2, ContactApp.LINE, true, true))
        assertTrue(enabledStore.family().shareFullMessage)

        enabledStore.saveFamily(FamilySettings("08012345678", 2, ContactApp.LINE, true, true))
        assertFalse(enabledStore.family().shareFullMessage)
    }

    @Test fun dogNameTrimsStripsControlsCapsCodePointsAndClearsBlank() {
        store.setDogName("  ま\nも\u200Eり犬太郎花子一二三四五六  ")
        assertEquals("まもり犬太郎花子一二三四", store.dogName())
        assertEquals(12, store.dogName()!!.codePointCount(0, store.dogName()!!.length))

        store.setDogName("   \n\t  ")
        assertNull(store.dogName())
        assertFalse(prefs.contains(SettingsKeys.DOG_NAME))
    }

    @Test fun reminderTimePersistsAsMinutesSinceMidnight() {
        store.setReminderTime(LocalTime.of(20, 35))
        assertEquals(20 * 60 + 35, prefs.all[SettingsKeys.REMINDER_MINUTE_OF_DAY])
        assertEquals(LocalTime.of(20, 35), store.reminderTime())
    }

    @Test fun watchedAppsSilenceWindowRamBudgetAndFontTierRespectAllowlists() {
        store.setWatchedSilenceApps(0xF_00FF)
        assertEquals(0x00FF, store.watchedSilenceApps())

        store.setSilenceWindowHours(48)
        assertEquals(48, store.silenceWindowHours())
        store.setSilenceWindowHours(3)
        assertEquals(24, store.silenceWindowHours())

        store.setRamBudgetPercent(5)
        assertEquals(5, store.ramBudgetPercent())
        store.setRamBudgetPercent(99)
        assertEquals(2, store.ramBudgetPercent())

        store.setFontScaleTier(2)
        assertEquals(2, store.fontScaleTier())
        store.setFontScaleTier(-1)
        assertEquals(0, store.fontScaleTier())
    }

    @Test fun unsetRelationshipWithPhoneResetsPhoneAndNotifyWhenAssigned() {
        store.saveFamily(FamilySettings("09012345678", FamilySettings.UNSET_RELATIONSHIP, ContactApp.LINE, notifyFamily = true))
        assertTrue(store.family().hasNumber())
        assertTrue(store.family().notifyFamily)

        store.saveFamily(FamilySettings("09012345678", 2, ContactApp.LINE, notifyFamily = true))
        assertNull(store.family().phone)
        assertFalse(store.family().notifyFamily)
        assertEquals(2, store.family().relationship)
    }

    @Test fun clearingPhoneForcesNotifyFamilyOff() {
        store.saveFamily(FamilySettings("09012345678", 2, ContactApp.LINE, notifyFamily = true))
        store.saveFamily(store.family().copy(phone = null, notifyFamily = true))
        assertNull(store.family().phone)
        assertFalse(store.family().notifyFamily)
    }

    @Test fun dogNamePreservesZwjEmojiAndStripsLineSeparators() {
        store.setDogName("🐕\u200D🦺\u2028\u2029")
        assertEquals("🐕\u200D🦺", store.dogName())
    }

    @Test fun contactAppIdsRemainStableAndDefaultToLine() {
        assertEquals(ContactApp.LINE, ContactApp.fromStoredId(0))
        assertEquals(ContactApp.SMS, ContactApp.fromStoredId(1))
        assertEquals(ContactApp.WHATSAPP, ContactApp.fromStoredId(2))
        assertEquals(ContactApp.LINE, ContactApp.fromStoredId(null))
        assertEquals(ContactApp.LINE, ContactApp.fromStoredId(99))
    }
}

private class MemorySettingsPrefs : SharedPreferences, SharedPreferences.Editor {
    private val saved = mutableMapOf<String, Any>()
    private val pending = mutableMapOf<String, Any?>()
    var writes = 0
        private set

    override fun getAll(): Map<String, Any> = saved.toMap()
    override fun contains(key: String) = key in saved
    override fun edit(): SharedPreferences.Editor = this
    override fun putBoolean(key: String, value: Boolean) = apply { pending[key] = value }
    override fun putInt(key: String, value: Int) = apply { pending[key] = value }
    override fun putLong(key: String, value: Long) = apply { pending[key] = value }
    override fun putString(key: String, value: String?) = apply { pending[key] = value }
    override fun apply() {
        pending.forEach { (key, value) -> if (value == null) saved.remove(key) else saved[key] = value }
        pending.clear()
        writes++
    }

    override fun clear(): SharedPreferences.Editor = error("Unexpected clear")
    override fun commit(): Boolean = error("Unexpected synchronous commit")
    override fun remove(key: String): SharedPreferences.Editor = error("Unexpected remove")
    override fun putFloat(key: String, value: Float): SharedPreferences.Editor = error("Unexpected float")
    override fun putStringSet(key: String, values: Set<String>?): SharedPreferences.Editor = error("Unexpected set")
    override fun getBoolean(key: String, fallback: Boolean): Boolean = error("Unexpected read")
    override fun getInt(key: String, fallback: Int): Int = error("Unexpected read")
    override fun getLong(key: String, fallback: Long): Long = error("Unexpected read")
    override fun getFloat(key: String, fallback: Float): Float = error("Unexpected read")
    override fun getString(key: String, fallback: String?): String? = error("Unexpected read")
    override fun getStringSet(key: String, fallback: Set<String>?): Set<String>? = error("Unexpected read")
    override fun registerOnSharedPreferenceChangeListener(listener: OnSharedPreferenceChangeListener) =
        error("Unexpected listener")
    override fun unregisterOnSharedPreferenceChangeListener(listener: OnSharedPreferenceChangeListener) =
        error("Unexpected listener")
}
