package com.example.mvpv1.settings

import android.content.Context
import android.content.SharedPreferences
import java.time.Clock
import java.time.LocalTime

/**
 * Canonical `SharedPreferences` store (`scamguard_settings`) for user preferences.
 *
 * Stores primitives only (never message text, sender names, or alert cards).
 * Thread-safe via a private lock; all multi-field edits apply in one `edit()` block.
 */
internal class SettingsStore(
    private val prefs: SharedPreferences,
    private val normalizePhone: (String) -> String? = ::normalizedPhone,
    private val clock: Clock = Clock.systemDefaultZone(),
    private val fullMessageEnabled: Boolean = false,
) {
    constructor(
        context: Context,
        normalizePhone: (String) -> String? = ::normalizedPhone,
        clock: Clock = Clock.systemDefaultZone(),
        fullMessageEnabled: Boolean = false,
    ) : this(
        prefs = context.applicationContext.getSharedPreferences(SettingsKeys.PREFS_NAME, Context.MODE_PRIVATE),
        normalizePhone = normalizePhone,
        clock = clock,
        fullMessageEnabled = fullMessageEnabled,
    )

    private val lock = Any()

    fun schemaVersion(): Int = synchronized(lock) {
        readInt(SettingsKeys.SCHEMA_VERSION, 0).coerceAtLeast(0)
    }

    fun isSetupCompleted(): Boolean = synchronized(lock) { readBoolean(SettingsKeys.SETUP_COMPLETED, false) }

    fun isCaregiverSetup(): Boolean = synchronized(lock) { readBoolean(SettingsKeys.CAREGIVER_SETUP, false) }

    fun family(): FamilySettings = synchronized(lock) {
        val rawPhone = readString(SettingsKeys.FAMILY_PHONE)
        val validPhone = rawPhone?.let(normalizePhone)
        val relationship = readInt(SettingsKeys.RELATIONSHIP, FamilySettings.UNSET_RELATIONSHIP)
            .takeIf { it in FamilySettings.VALID_RELATIONSHIPS } ?: FamilySettings.UNSET_RELATIONSHIP
        val app = ContactApp.fromStoredId(prefs.all[SettingsKeys.CONTACT_APP] as? Int)
        val notify = readBoolean(SettingsKeys.NOTIFY_FAMILY, false)
        val shareFull = fullMessageEnabled && notify && validPhone != null &&
            readBoolean(SettingsKeys.SHARE_FULL_MESSAGE, false)
        FamilySettings(validPhone, relationship, app, notify, shareFull)
    }

    fun saveFamily(value: FamilySettings) = synchronized(lock) {
        val previous = family()
        val safeRelationship = value.relationship.takeIf { it in FamilySettings.VALID_RELATIONSHIPS }
            ?: FamilySettings.UNSET_RELATIONSHIP
        val hadContact = previous.hasNumber() || previous.notifyFamily
        val relationshipChanged = safeRelationship != previous.relationship &&
            (previous.relationship != FamilySettings.UNSET_RELATIONSHIP || hadContact)
        val cleanPhone = if (relationshipChanged) null else value.phone?.let(normalizePhone)
        val safeNotify = if (relationshipChanged || cleanPhone == null) false else value.notifyFamily
        val safeShareFull = fullMessageEnabled && safeNotify && cleanPhone != null &&
            cleanPhone == previous.phone && value.shareFullMessage
        val editor = prefs.edit()
            .putString(SettingsKeys.FAMILY_PHONE, cleanPhone)
            .putInt(SettingsKeys.RELATIONSHIP, safeRelationship)
            .putInt(SettingsKeys.CONTACT_APP, value.preferredApp.storedId)
            .putBoolean(SettingsKeys.NOTIFY_FAMILY, safeNotify)
            .putBoolean(SettingsKeys.SHARE_FULL_MESSAGE, safeShareFull)
        if (cleanPhone != previous.phone) {
            editor.putLong(SettingsKeys.NUMBER_UPDATED_AT, if (cleanPhone == null) 0L else clock.millis())
        }
        editor.apply()
    }

    fun numberUpdatedAtEpochMs(): Long? = synchronized(lock) {
        readLong(SettingsKeys.NUMBER_UPDATED_AT, 0L).takeIf { it > 0L }
    }

    /** Returns custom dog name or `null` when unset (UI falls back to localized まもり / Mamori). */
    fun dogName(): String? = synchronized(lock) {
        readString(SettingsKeys.DOG_NAME)?.let(::sanitizeDogName)
    }

    fun setDogName(rawName: String?) = synchronized(lock) {
        prefs.edit().putString(SettingsKeys.DOG_NAME, rawName?.let(::sanitizeDogName)).apply()
    }

    fun reminderTime(): LocalTime = synchronized(lock) {
        val raw = readInt(SettingsKeys.REMINDER_MINUTE_OF_DAY, SettingsKeys.DEFAULT_REMINDER_MINUTE_OF_DAY)
        val safe = raw.takeIf { it in 0 until MINUTES_PER_DAY } ?: SettingsKeys.DEFAULT_REMINDER_MINUTE_OF_DAY
        LocalTime.of(safe / 60, safe % 60)
    }

    fun setReminderTime(time: LocalTime) = synchronized(lock) {
        prefs.edit().putInt(SettingsKeys.REMINDER_MINUTE_OF_DAY, time.hour * 60 + time.minute).apply()
    }

    fun watchedSilenceApps(): Int = synchronized(lock) {
        readInt(SettingsKeys.WATCHED_APPS, 0) and SettingsKeys.WATCH_APPS_MASK
    }

    fun setWatchedSilenceApps(mask: Int) = synchronized(lock) {
        prefs.edit().putInt(SettingsKeys.WATCHED_APPS, mask and SettingsKeys.WATCH_APPS_MASK).apply()
    }

    fun fontScaleTier(): Int = synchronized(lock) {
        readInt(SettingsKeys.FONT_SCALE_TIER, 0).takeIf { it in 0..SettingsKeys.MAX_FONT_SCALE_TIER } ?: 0
    }

    fun setFontScaleTier(tier: Int) = synchronized(lock) {
        val safe = tier.takeIf { it in 0..SettingsKeys.MAX_FONT_SCALE_TIER } ?: 0
        prefs.edit().putInt(SettingsKeys.FONT_SCALE_TIER, safe).apply()
    }

    fun silenceWindowHours(): Int = synchronized(lock) {
        readInt(SettingsKeys.SILENCE_WINDOW_HOURS, SettingsKeys.DEFAULT_SILENCE_WINDOW_HOURS)
            .takeIf { it in SettingsKeys.SILENCE_WINDOW_OPTIONS } ?: SettingsKeys.DEFAULT_SILENCE_WINDOW_HOURS
    }

    fun setSilenceWindowHours(hours: Int) = synchronized(lock) {
        val safe = hours.takeIf { it in SettingsKeys.SILENCE_WINDOW_OPTIONS }
            ?: SettingsKeys.DEFAULT_SILENCE_WINDOW_HOURS
        prefs.edit().putInt(SettingsKeys.SILENCE_WINDOW_HOURS, safe).apply()
    }

    fun ramBudgetPercent(): Int = synchronized(lock) {
        readInt(SettingsKeys.RAM_BUDGET_PERCENT, SettingsKeys.DEFAULT_RAM_BUDGET_PERCENT)
            .takeIf { it in SettingsKeys.RAM_BUDGET_OPTIONS } ?: SettingsKeys.DEFAULT_RAM_BUDGET_PERCENT
    }

    fun setRamBudgetPercent(percent: Int) = synchronized(lock) {
        val safe = percent.takeIf { it in SettingsKeys.RAM_BUDGET_OPTIONS }
            ?: SettingsKeys.DEFAULT_RAM_BUDGET_PERCENT
        prefs.edit().putInt(SettingsKeys.RAM_BUDGET_PERCENT, safe).apply()
    }

    private fun readBoolean(key: String, fallback: Boolean): Boolean = (prefs.all[key] as? Boolean) ?: fallback
    private fun readInt(key: String, fallback: Int): Int = (prefs.all[key] as? Int) ?: fallback
    private fun readLong(key: String, fallback: Long): Long = (prefs.all[key] as? Long) ?: fallback
    private fun readString(key: String): String? = prefs.all[key] as? String

    internal companion object {
        const val MINUTES_PER_DAY = 24 * 60

        /** Shared dog-name sanitizer so preview and persistence always match. */
        fun sanitizeDogName(raw: String): String? {
            val cleaned = buildString(raw.length) {
                var i = 0
                while (i < raw.length) {
                    val cp = raw.codePointAt(i)
                    i += Character.charCount(cp)
                    val type = Character.getType(cp)
                    // Preserve ZWJ (U+200D) so multi-codepoint emoji like 🐕‍🦺 render identically after saving.
                    val isFormat = type == Character.FORMAT.toInt() && cp != 0x200D
                    val isSep = type == Character.LINE_SEPARATOR.toInt() || type == Character.PARAGRAPH_SEPARATOR.toInt()
                    val isSurrogate = type == Character.SURROGATE.toInt()
                    if (!Character.isISOControl(cp) && !isFormat && !isSep && !isSurrogate) appendCodePoint(cp)
                }
            }.trim()
            if (cleaned.isEmpty()) return null
            val limit = minOf(cleaned.codePointCount(0, cleaned.length), SettingsKeys.MAX_DOG_NAME_CODE_POINTS)
            return cleaned.substring(0, cleaned.offsetByCodePoints(0, limit)).trim().ifEmpty { null }
        }
    }
}
