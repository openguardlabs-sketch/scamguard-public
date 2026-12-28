package com.example.mvpv1.setup

import android.content.SharedPreferences
import android.content.SharedPreferences.OnSharedPreferenceChangeListener
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

internal class OnboardingStoreTest {
    private val prefs = MemoryPreferences()
    private val store = OnboardingStore(prefs)

    @Test fun firstLaunchAndMalformedValuesDefaultToSetupAndNormalSize() {
        assertFalse(store.isCompleted())
        assertEquals(0, store.tier())
        prefs.edit().putInt("completed", 1).putInt("font_scale_tier", 3).apply()
        assertFalse(store.isCompleted())
        assertEquals(0, store.tier())
    }

    @Test fun finishSurvivesNewStoreWithAllChoicesInOneWrite() {
        val draft = Draft(2, true, 5, 1, "０９０-1234-5678", true, 1)
        store.finish(draft)
        val reopened = OnboardingStore(prefs)
        assertTrue(reopened.isCompleted())
        assertEquals(2, reopened.tier())
        assertEquals(1, prefs.writes)
        assertEquals(
            mapOf(
                "completed" to true, "font_scale_tier" to 2, "role" to true,
                "watched_apps" to 5, "relationship" to 1, "contact_app" to 1,
                "notify_family" to true, "phone" to "09012345678"
            ),
            prefs.all
        )
        assertFalse(draft.toString().contains("5678"))
    }

    @Test fun laterCompletesWithoutANumberOrFamilyOptIn() {
        store.finish(Draft())
        assertTrue(OnboardingStore(prefs).isCompleted())
        assertFalse(prefs.contains("phone"))
        assertEquals(false, prefs.all["notify_family"])
    }

    @Test fun arbitraryPastedTextCannotLeakIntoStorageOrDebugStrings() {
        val text = "sentinel-message 09012345678"
        val draft = Draft(phone = text)
        store.finish(draft)
        assertFalse(prefs.contains("phone"))
        assertFalse(prefs.all.toString().contains(text))
        assertFalse(draft.toString().contains(text))
    }

    @Test fun sizeTiersRespectBounds() {
        assertEquals(listOf(1f, 1f, 1.2f, 1.4f, 1f), (-1..3).map(::fontScale))
    }

    @Test fun normalizesFullWidthPlusAndTrimmedNewlines() {
        assertEquals("+819012345678", normalizedPhone("＋81-90-1234-5678\n"))
    }

    @Test fun strictPhoneValidationAcceptsJapanAndInternationalNumbers() {
        assertEquals("09012345678", normalizedPhone("090-1234-5678"))
        assertEquals("07012345678", normalizedPhone("07012345678"))
        assertEquals("0312345678", normalizedPhone("03-1234-5678"))
        assertEquals("08001234567", normalizedPhone("0800-123-4567"))
        assertEquals("+15551234567", normalizedPhone("+1 (555) 123-4567"))
        assertTrue(validatePhone("").isValid)
    }

    @Test fun strictPhoneValidationRejectsInvalidNumbers() {
        assertEquals(PhoneIssue.TOO_SHORT, validatePhone("090-1234").issue)
        assertEquals(PhoneIssue.TOO_LONG, validatePhone("090-1234-5678-999").issue)
        assertEquals(PhoneIssue.BAD_PREFIX, validatePhone("1234567890").issue)
        assertEquals(PhoneIssue.REPEATED, validatePhone("000-0000-0000").issue)
        assertEquals(PhoneIssue.REPEATED, validatePhone("11111111111").issue)
        assertEquals(PhoneIssue.BAD_FORMAT, validatePhone("090-abcd-5678").issue)
        assertEquals(PhoneIssue.TOO_SHORT, validatePhone("+12345").issue)
        assertEquals(PhoneIssue.TOO_LONG, validatePhone("+1234567890123456").issue)
    }

    @Test fun digitsOnlyFilterAcceptsNumbersAndRejectsLetters() {
        assertEquals("09012345678", filterPhoneDigits("０９０-1234-5678"))
        assertEquals("+819012345678", filterPhoneDigits("＋81-90-1234-5678"))
        assertEquals("", filterPhoneDigits("   "))
        assertEquals(null, filterPhoneDigits("090abc"))
        assertEquals(null, filterPhoneDigits("12+34"))
    }

    @Test fun rejectsMobileShortByOneDigitAndTrunkZeroInternational() {
        assertEquals(PhoneIssue.BAD_FORMAT, validatePhone("090-1234-567").issue)
        assertEquals(PhoneIssue.BAD_FORMAT, validatePhone("080-123-4567").issue)
        assertEquals(PhoneIssue.BAD_FORMAT, validatePhone("070-123-4567").issue)
        assertEquals(PhoneIssue.BAD_FORMAT, validatePhone("050-123-4567").issue)
        assertEquals(PhoneIssue.BAD_FORMAT, validatePhone("+81-090-1234-5678").issue)
        assertEquals(PhoneIssue.BAD_FORMAT, validatePhone("+81(0)90-1234-5678").issue)
        assertEquals(PhoneIssue.BAD_FORMAT, validatePhone("+81-90-1234-567").issue)
        assertEquals(PhoneIssue.TOO_LONG, validatePhone("+81-90-1234-56789").issue)
        assertEquals("+819012345678", normalizedPhone("+81-90-1234-5678"))
        assertEquals(PhoneIssue.TOO_SHORT, validatePhone("0").issue)
        assertFalse(validatePhone("09012345678").toString().contains("5678"))
    }

    @Test fun handlesUnicodeSeparatorsAndBidiMarksAndBlocksOversizePaste() {
        assertEquals("09012345678", filterPhoneDigits("\u200E090\u00A01234\u22125678\u200F"))
        assertEquals("09012345678", filterPhoneDigits("090\u20131234\u30FC5678"))
        assertEquals("+12345678901234567", filterPhoneDigits("+12345678901234567"))
        assertEquals(PhoneIssue.TOO_LONG, validatePhone("+12345678901234567").issue)
        assertEquals(null, filterPhoneDigits("0901234567890123<script>"))
        assertEquals(null, filterPhoneDigits("0".repeat(10_000)))
        assertEquals(PhoneIssue.TOO_LONG, validatePhone("0".repeat(10_000)).issue)
    }
}

/** Only the API used by onboarding is supported. Changes become visible on apply. */
private class MemoryPreferences : SharedPreferences, SharedPreferences.Editor {
    private val saved = mutableMapOf<String, Any>()
    private val pending = mutableMapOf<String, Any?>()
    var writes = 0
        private set

    override fun getAll(): Map<String, Any> = saved.toMap()
    override fun contains(key: String) = key in saved
    override fun edit(): SharedPreferences.Editor = this
    override fun putBoolean(key: String, value: Boolean) = apply { pending[key] = value }
    override fun putInt(key: String, value: Int) = apply { pending[key] = value }
    override fun putString(key: String, value: String?) = apply { pending[key] = value }
    override fun apply() {
        pending.forEach { (key, value) ->
            if (value == null) saved.remove(key) else saved[key] = value
        }
        pending.clear()
        writes++
    }

    override fun clear(): SharedPreferences.Editor = error("Unexpected clear")
    override fun commit(): Boolean = error("Unexpected synchronous write")
    override fun remove(key: String): SharedPreferences.Editor = error("Unexpected remove")
    override fun putFloat(key: String, value: Float): SharedPreferences.Editor = error("Unexpected float")
    override fun putLong(key: String, value: Long): SharedPreferences.Editor = error("Unexpected long")
    override fun putStringSet(key: String, values: Set<String>?): SharedPreferences.Editor = error("Unexpected set")
    override fun getBoolean(key: String, fallback: Boolean): Boolean = error("Unexpected boolean read")
    override fun getInt(key: String, fallback: Int): Int = error("Unexpected integer read")
    override fun getFloat(key: String, fallback: Float): Float = error("Unexpected float read")
    override fun getLong(key: String, fallback: Long): Long = error("Unexpected long read")
    override fun getString(key: String, fallback: String?): String? = error("Unexpected string read")
    override fun getStringSet(key: String, fallback: Set<String>?): Set<String>? = error("Unexpected set read")
    override fun registerOnSharedPreferenceChangeListener(listener: OnSharedPreferenceChangeListener): Unit =
        error("Unexpected listener")
    override fun unregisterOnSharedPreferenceChangeListener(listener: OnSharedPreferenceChangeListener): Unit =
        error("Unexpected listener")
}
