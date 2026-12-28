package com.example.mvpv1.settings

private val rawPhoneChars = Regex("^[+]?[0-9]+$")
private val jpMobile = Regex("^0[5789]0[0-9]{8}$")
private val jpLandline = Regex("^0(?:800[0-9]{7}|(?![5789]0)[1-9][0-9]{8})$")
private const val PHONE_SEPARATORS = " -()　（）－\r\n\t\u00A0\u2010\u2011\u2012\u2013\u2014\u2015\u2212\u30FC\uFF70\uFEFF"
private const val MAX_PHONE_SCAN_CHARS = 128
private const val MAX_PHONE_FIELD_CHARS = 24

internal enum class PhoneIssue { NONE, BAD_FORMAT, REPEATED, BAD_PREFIX, TOO_SHORT, TOO_LONG }

internal data class PhoneCheck(
    val normalized: String?,
    val issue: PhoneIssue = PhoneIssue.NONE,
    val isEmpty: Boolean = false,
) {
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

/** Masks all but the last 4 digits for calm non-edit display (e.g. `•••• 5678`). */
internal fun maskedPhoneDisplay(normalized: String?): String? {
    val clean = normalized?.takeIf { it.isNotBlank() } ?: return null
    val tail = clean.takeLast(minOf(4, clean.length))
    return "•••• $tail"
}

/** True for paid/toll-free JP prefixes (`0570`/`0990`/`0120`/`0800`) or international `+` numbers. */
internal fun isSpecialCallbackNumber(normalized: String): Boolean =
    normalized.startsWith("+") ||
        listOf("0570", "0990", "0120", "0800").any { normalized.startsWith(it) }
