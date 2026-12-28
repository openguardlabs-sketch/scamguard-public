package com.example.mvpv1.setup

import android.content.SharedPreferences
import com.example.mvpv1.settings.SettingsKeys
import java.io.Serializable
import java.time.Clock

/** Holds draft onboarding choices in memory during setup (phone is excluded from savedInstanceState). */
internal data class Draft(
    val tier: Int = 0,
    val caregiver: Boolean = false,
    val apps: Int = 0,
    val relationship: Int = -1,
    val phone: String = "",
    val notify: Boolean = false,
    val contact: Int = 0
) : Serializable {
    // A phone number must never appear in diagnostics.
    override fun toString(): String = "Draft(redacted)"
}

private val scales = listOf(1f, 1.2f, 1.4f)
internal fun fontScale(tier: Int): Float = scales.getOrNull(tier) ?: scales.first()

// Shared phone validation lives in settings/PhoneValidation.kt (Step 8B).
internal typealias PhoneIssue = com.example.mvpv1.settings.PhoneIssue
internal typealias PhoneCheck = com.example.mvpv1.settings.PhoneCheck
internal fun filterPhoneDigits(raw: String, maxChars: Int = 24): String? =
    com.example.mvpv1.settings.filterPhoneDigits(raw, maxChars)
internal fun validatePhone(input: String): PhoneCheck =
    com.example.mvpv1.settings.validatePhone(input)
internal fun normalizedPhone(input: String): String? =
    com.example.mvpv1.settings.normalizedPhone(input)

/** Saves only the final choices, together with the one-time completion flag. */
internal class OnboardingStore(
    private val prefs: SharedPreferences,
    private val canonicalPrefs: SharedPreferences? = null,
    private val clock: Clock = Clock.systemDefaultZone(),
) {
    internal companion object {
        const val FILE = "scamguard_onboarding"
        private const val COMPLETED = "completed"
        private const val TIER = "font_scale_tier"
        private const val ROLE = "role"
        private const val APPS = "watched_apps"
        private const val RELATIONSHIP = "relationship"
        private const val CONTACT = "contact_app"
        private const val NOTIFY = "notify_family"
        private const val PHONE = "phone"
    }

    internal fun isCompleted(): Boolean =
        canonicalPrefs?.all?.get(SettingsKeys.SETUP_COMPLETED) == true || prefs.all[COMPLETED] == true

    internal fun tier(): Int =
        (canonicalPrefs?.all?.get(SettingsKeys.FONT_SCALE_TIER) as? Int)?.takeIf { it in scales.indices }
            ?: (prefs.all[TIER] as? Int)?.takeIf { it in scales.indices } ?: 0

    internal fun finish(draft: Draft) {
        // Guard against stale second onboarding sessions overwriting newer canonical settings.
        if (canonicalPrefs != null && isCompleted()) return
        val safeTier = draft.tier.takeIf { it in scales.indices } ?: 0
        val safeApps = draft.apps and WATCH_APPS_MASK
        val safeRel = draft.relationship.takeIf { it in 0..7 } ?: -1
        val safeContact = draft.contact.takeIf { it in 0..2 } ?: 0
        val cleanPhone = normalizedPhone(draft.phone)
        val safeNotify = cleanPhone != null && draft.notify
        if (canonicalPrefs != null) {
            canonicalPrefs.edit()
                .putInt(SettingsKeys.SCHEMA_VERSION, SettingsKeys.CURRENT_SCHEMA_VERSION)
                .putInt(SettingsKeys.FONT_SCALE_TIER, safeTier)
                .putBoolean(SettingsKeys.CAREGIVER_SETUP, draft.caregiver)
                .putInt(SettingsKeys.WATCHED_APPS, safeApps)
                .putInt(SettingsKeys.RELATIONSHIP, safeRel)
                .putInt(SettingsKeys.CONTACT_APP, safeContact)
                .putBoolean(SettingsKeys.NOTIFY_FAMILY, safeNotify)
                .putBoolean(SettingsKeys.SHARE_FULL_MESSAGE, false)
                .putString(SettingsKeys.FAMILY_PHONE, cleanPhone)
                .putLong(SettingsKeys.NUMBER_UPDATED_AT, if (cleanPhone == null) 0L else clock.millis())
                .putBoolean(SettingsKeys.SETUP_COMPLETED, true)
                .apply()
            // Keep completion flag only in legacy file; never duplicate phone number on disk.
            prefs.edit().putBoolean(COMPLETED, true).apply()
            return
        }
        // Legacy standalone path (preserves existing single-write OnboardingStoreTest contract).
        prefs.edit()
            .putInt(TIER, safeTier)
            .putBoolean(ROLE, draft.caregiver)
            .putInt(APPS, safeApps)
            .putInt(RELATIONSHIP, safeRel)
            .putInt(CONTACT, safeContact)
            .putBoolean(NOTIFY, draft.notify)
            .putString(PHONE, cleanPhone)
            .putBoolean(COMPLETED, true)
            .apply()
    }
}
