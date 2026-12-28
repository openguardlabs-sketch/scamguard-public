package com.example.mvpv1.settings

import android.content.SharedPreferences

/**
 * One-time versioned migration from legacy `scamguard_onboarding` into `scamguard_settings`.
 *
 * Once `schema_version >= 1` is written, legacy preferences are never consulted again
 * (so a deleted family phone number can never silently resurrect).
 */
internal object SettingsMigration {
    private const val LEGACY_COMPLETED = "completed"
    private const val LEGACY_TIER = "font_scale_tier"
    private const val LEGACY_ROLE = "role"
    private const val LEGACY_APPS = "watched_apps"
    private const val LEGACY_RELATIONSHIP = "relationship"
    private const val LEGACY_CONTACT = "contact_app"
    private const val LEGACY_NOTIFY = "notify_family"
    private const val LEGACY_PHONE = "phone"

    /** Imports finalized legacy onboarding values once and retires legacy phone; returns true if a migration write ran. */
    fun migrateIfNeeded(target: SharedPreferences, legacy: SharedPreferences): Boolean {
        val currentVersion = (target.all[SettingsKeys.SCHEMA_VERSION] as? Int) ?: 0
        if (currentVersion >= SettingsKeys.CURRENT_SCHEMA_VERSION) {
            // Retire any lingering legacy phone number so deleted contacts can never resurrect.
            if (legacy.contains(LEGACY_PHONE)) legacy.edit().remove(LEGACY_PHONE).apply()
            return false
        }
        val legacyAll = legacy.all
        if (legacyAll[LEGACY_COMPLETED] != true) return false
        val rawPhone = legacyAll[LEGACY_PHONE] as? String
        val cleanPhone = rawPhone?.let(::normalizedPhone)
        val tier = (legacyAll[LEGACY_TIER] as? Int)?.takeIf { it in 0..SettingsKeys.MAX_FONT_SCALE_TIER } ?: 0
        val relationship = (legacyAll[LEGACY_RELATIONSHIP] as? Int)
            ?.takeIf { it in FamilySettings.VALID_RELATIONSHIPS } ?: FamilySettings.UNSET_RELATIONSHIP
        val contact = ContactApp.fromStoredId(legacyAll[LEGACY_CONTACT] as? Int).storedId
        val apps = ((legacyAll[LEGACY_APPS] as? Int) ?: 0) and SettingsKeys.WATCH_APPS_MASK
        val role = legacyAll[LEGACY_ROLE] == true
        val notify = cleanPhone != null && legacyAll[LEGACY_NOTIFY] == true
        target.edit()
            .putInt(SettingsKeys.SCHEMA_VERSION, SettingsKeys.CURRENT_SCHEMA_VERSION)
            .putBoolean(SettingsKeys.SETUP_COMPLETED, true)
            .putBoolean(SettingsKeys.CAREGIVER_SETUP, role)
            .putInt(SettingsKeys.FONT_SCALE_TIER, tier)
            .putInt(SettingsKeys.WATCHED_APPS, apps)
            .putInt(SettingsKeys.RELATIONSHIP, relationship)
            .putInt(SettingsKeys.CONTACT_APP, contact)
            .putBoolean(SettingsKeys.NOTIFY_FAMILY, notify)
            .putBoolean(SettingsKeys.SHARE_FULL_MESSAGE, false)
            .putString(SettingsKeys.FAMILY_PHONE, cleanPhone)
            .apply()
        if (legacy.contains(LEGACY_PHONE)) legacy.edit().remove(LEGACY_PHONE).apply()
        return true
    }
}
