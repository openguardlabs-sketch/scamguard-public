package com.example.mvpv1.settings

import android.content.SharedPreferences
import android.content.SharedPreferences.OnSharedPreferenceChangeListener
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

internal class SettingsMigrationTest {
    @Test fun incompleteLegacyOnboardingDoesNotMigrate() {
        val target = MigrationPrefs()
        val legacy = MigrationPrefs().apply {
            edit().putBoolean("completed", false).putString("phone", "09012345678").apply()
        }
        assertFalse(SettingsMigration.migrateIfNeeded(target, legacy))
        assertEquals(0, target.writes)
        assertFalse(SettingsStore(target).isSetupCompleted())
    }

    @Test fun completedLegacyOnboardingImportsOnceAndDeletedPhoneNeverResurrects() {
        val target = MigrationPrefs()
        val legacy = MigrationPrefs().apply {
            edit()
                .putBoolean("completed", true)
                .putBoolean("role", true)
                .putInt("font_scale_tier", 2)
                .putInt("watched_apps", 0x1_0005)
                .putInt("relationship", 2)
                .putInt("contact_app", 1)
                .putBoolean("notify_family", true)
                .putString("phone", "０９０-1234-5678")
                .apply()
        }
        assertTrue(SettingsMigration.migrateIfNeeded(target, legacy))
        val store = SettingsStore(target)
        assertEquals(1, store.schemaVersion())
        assertTrue(store.isSetupCompleted())
        assertTrue(store.isCaregiverSetup())
        assertEquals(2, store.fontScaleTier())
        assertEquals(0x0005, store.watchedSilenceApps())
        assertEquals(FamilySettings("09012345678", 2, ContactApp.SMS, notifyFamily = true), store.family())

        // User deletes family phone in Settings; repeating migration must NOT resurrect legacy number.
        store.saveFamily(store.family().copy(phone = null, notifyFamily = false))
        assertFalse(SettingsMigration.migrateIfNeeded(target, legacy))
        assertNull(store.family().phone)
    }

    @Test fun malformedLegacyFieldsFallBackSafely() {
        val target = MigrationPrefs()
        val legacy = MigrationPrefs().apply {
            edit()
                .putBoolean("completed", true)
                .putInt("font_scale_tier", 9)
                .putInt("relationship", 99)
                .putInt("contact_app", 99)
                .putString("phone", "not-a-number-SECRET")
                .apply()
        }
        assertTrue(SettingsMigration.migrateIfNeeded(target, legacy))
        val store = SettingsStore(target)
        assertEquals(0, store.fontScaleTier())
        assertEquals(FamilySettings(), store.family())
        assertFalse(target.all.toString().contains("SECRET"))
    }

    @Test fun maskedPhoneAndSpecialPrefixHelpersWork() {
        assertNull(maskedPhoneDisplay(null))
        assertEquals("•••• 5678", maskedPhoneDisplay("09012345678"))
        assertTrue(isSpecialCallbackNumber("+819012345678"))
        assertTrue(isSpecialCallbackNumber("0570123456"))
        assertTrue(isSpecialCallbackNumber("0120123456"))
        assertFalse(isSpecialCallbackNumber("09012345678"))
    }
}

private class MigrationPrefs : SharedPreferences, SharedPreferences.Editor {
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
        pending.forEach { (k, v) -> if (v == null) saved.remove(k) else saved[k] = v }
        pending.clear()
        writes++
    }

    override fun clear(): SharedPreferences.Editor = error("Unexpected clear")
    override fun commit(): Boolean = error("Unexpected commit")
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
