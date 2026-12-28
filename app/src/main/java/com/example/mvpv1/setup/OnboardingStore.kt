package com.example.mvpv1.setup

import android.content.SharedPreferences
import java.io.Serializable

/** Saveable while Android is displaying the dialer or permission settings. */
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

private val rawPhoneChars = Regex("^[+]?[0-9]+$")
private val jpMobile = Regex("^0[5789]0[0-9]{8}$")
private val jpLandline = Regex("^0(?:800[0-9]{7}|(?![5789]0)[1-9][0-9]{8})$")
private const val PHONE_SEPARATORS = " -()　（）－\r\n\t\u00A0\u2010\u2011\u2012\u2013\u2014\u2015\u2212\u30FC\uFF70\uFEFF"
private const val MAX_PHONE_SCAN_CHARS = 128
private const val MAX_PHONE_FIELD_CHARS = 24

internal enum class PhoneIssue { NONE, BAD_FORMAT, REPEATED, BAD_PREFIX, TOO_SHORT, TOO_LONG }
internal data class PhoneCheck(val normalized: String?, val issue: PhoneIssue = PhoneIssue.NONE, val isEmpty: Boolean = false) {
    val isValid: Boolean get() = isEmpty || normalized != null
    // Never expose the phone number in diagnostic strings.
    override fun toString(): String = "PhoneCheck(redacted, issue=$issue, isEmpty=$isEmpty)"
}

private fun foldPhoneChars(input: String): String {
    val out = StringBuilder(minOf(input.length, MAX_PHONE_SCAN_CHARS))
    var seen = 0
    var i = 0
    while (i < input.length && seen < MAX_PHONE_SCAN_CHARS) {
        val cp = input.codePointAt(i)
        i += Character.charCount(cp)
        seen++
        if (cp <= 0xFFFF && cp.toChar() in PHONE_SEPARATORS) continue
        if (Character.isISOControl(cp) || Character.getType(cp) == Character.FORMAT.toInt()) continue
        if (cp == 0xFF0B) out.append('+')
        else if (cp <= 0xFFFF) out.append(cp.toChar().digitToIntOrNull()?.digitToChar() ?: cp.toChar())
        else out.appendCodePoint(cp)
    }
    return out.toString()
}

/** Accepts digits (and optional leading +) plus separators; returns null on disallowed chars or oversize input. */
internal fun filterPhoneDigits(raw: String, maxChars: Int = MAX_PHONE_FIELD_CHARS): String? {
    if (raw.length > MAX_PHONE_SCAN_CHARS) return null
    val compact = foldPhoneChars(raw)
    if (compact.isEmpty()) return ""
    if (compact.length > maxChars) return null
    val validChars = compact.withIndex().all { (i, ch) -> ch in '0'..'9' || (i == 0 && ch == '+') }
    return compact.takeIf { validChars }
}

internal fun validatePhone(input: String): PhoneCheck {
    if (input.isBlank()) return PhoneCheck(null, isEmpty = true)
    if (input.length > MAX_PHONE_SCAN_CHARS) return PhoneCheck(null, PhoneIssue.TOO_LONG)
    val compact = foldPhoneChars(input)
    if (!rawPhoneChars.matches(compact)) return PhoneCheck(null, PhoneIssue.BAD_FORMAT)
    val isIntl = compact.startsWith('+')
    val digits = compact.removePrefix("+")
    if (digits.length >= 4 && digits.toSet().size == 1) return PhoneCheck(null, PhoneIssue.REPEATED)
    return if (isIntl) checkInternational(compact, digits) else checkJapan(digits)
}

private fun checkInternational(compact: String, digits: String): PhoneCheck = when {
    digits.firstOrNull() !in '1'..'9' -> PhoneCheck(null, PhoneIssue.BAD_FORMAT)
    digits.startsWith("810") -> PhoneCheck(null, PhoneIssue.BAD_FORMAT)
    digits.startsWith("81") -> {
        val jp = checkJapan("0" + digits.removePrefix("81"))
        if (jp.normalized != null) PhoneCheck(compact) else PhoneCheck(null, jp.issue)
    }
    digits.length < 8 -> PhoneCheck(null, PhoneIssue.TOO_SHORT)
    digits.length > 15 -> PhoneCheck(null, PhoneIssue.TOO_LONG)
    else -> PhoneCheck(compact)
}

private fun checkJapan(digits: String): PhoneCheck = when {
    !digits.startsWith('0') -> PhoneCheck(null, PhoneIssue.BAD_PREFIX)
    digits.length < 10 -> PhoneCheck(null, PhoneIssue.TOO_SHORT)
    digits.length > 11 -> PhoneCheck(null, PhoneIssue.TOO_LONG)
    jpMobile.matches(digits) || jpLandline.matches(digits) -> PhoneCheck(digits)
    else -> PhoneCheck(null, PhoneIssue.BAD_FORMAT)
}

internal fun normalizedPhone(input: String): String? = validatePhone(input).normalized

/** Saves only the final choices, together with the one-time completion flag. */
internal class OnboardingStore(private val prefs: SharedPreferences) {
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

    internal fun isCompleted(): Boolean = prefs.all[COMPLETED] == true

    internal fun tier(): Int = (prefs.all[TIER] as? Int)?.takeIf { it in scales.indices } ?: 0

    internal fun finish(draft: Draft) {
        // Reject arbitrary pasted text and clear any stale number when skipped.
        prefs.edit()
            .putInt(TIER, draft.tier.takeIf { it in scales.indices } ?: 0)
            .putBoolean(ROLE, draft.caregiver)
            .putInt(APPS, draft.apps and WATCH_APPS_MASK)
            .putInt(RELATIONSHIP, draft.relationship.takeIf { it in 0..7 } ?: -1)
            .putInt(CONTACT, draft.contact.takeIf { it in 0..1 } ?: 0)
            .putBoolean(NOTIFY, draft.notify)
            .putString(PHONE, normalizedPhone(draft.phone))
            .putBoolean(COMPLETED, true)
            .apply()
    }
}
