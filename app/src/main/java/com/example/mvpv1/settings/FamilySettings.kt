package com.example.mvpv1.settings

/** Stable persisted IDs for the preferred family contact method. */
internal enum class ContactApp(val storedId: Int) {
    LINE(0),
    SMS(1),
    WHATSAPP(2);

    internal companion object {
        fun fromStoredId(id: Int?): ContactApp = entries.firstOrNull { it.storedId == id } ?: LINE
    }
}

/**
 * Family contact choices stored in `scamguard_settings`.
 *
 * Overrides [toString] so the phone number never appears in logs or diagnostics.
 */
internal data class FamilySettings(
    val phone: String? = null,
    val relationship: Int = UNSET_RELATIONSHIP,
    val preferredApp: ContactApp = ContactApp.LINE,
    val notifyFamily: Boolean = false,
    val shareFullMessage: Boolean = false,
) {
    fun hasNumber(): Boolean = !phone.isNullOrBlank()

    // Phone number is personal data and must never appear in diagnostic strings.
    override fun toString(): String = "FamilySettings(redacted)"

    internal companion object {
        const val UNSET_RELATIONSHIP = -1
        val VALID_RELATIONSHIPS = 0..7
    }
}

/** Shared preference file name, keys, defaults, and bounds for `settings/`. */
internal object SettingsKeys {
    const val PREFS_NAME = "scamguard_settings"
    const val CURRENT_SCHEMA_VERSION = 1

    const val SCHEMA_VERSION = "schema_version"
    const val SETUP_COMPLETED = "completed"
    const val CAREGIVER_SETUP = "role"
    const val FAMILY_PHONE = "phone"
    const val RELATIONSHIP = "relationship"
    const val CONTACT_APP = "contact_app"
    const val NOTIFY_FAMILY = "notify_family"
    const val SHARE_FULL_MESSAGE = "share_full_message"
    const val NUMBER_UPDATED_AT = "number_updated_at"
    const val DOG_NAME = "dog_name"
    const val REMINDER_MINUTE_OF_DAY = "reminder_minute_of_day"
    const val WATCHED_APPS = "watched_apps"
    const val FONT_SCALE_TIER = "font_scale_tier"
    const val SILENCE_WINDOW_HOURS = "silence_window_hours"
    const val RAM_BUDGET_PERCENT = "ram_budget_percent"

    const val DEFAULT_REMINDER_MINUTE_OF_DAY = 19 * 60
    const val DEFAULT_SILENCE_WINDOW_HOURS = 24
    const val DEFAULT_RAM_BUDGET_PERCENT = 2
    const val MAX_FONT_SCALE_TIER = 2
    const val MAX_DOG_NAME_CODE_POINTS = 12
    const val WATCH_APPS_MASK = 0xFFFF

    val SILENCE_WINDOW_OPTIONS = setOf(12, 24, 48, 72)
    val RAM_BUDGET_OPTIONS = setOf(1, 2, 3, 5)
}
