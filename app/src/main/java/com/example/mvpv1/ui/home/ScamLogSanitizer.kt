package com.example.mvpv1.ui.home

import java.text.Normalizer

/** Pure-Kotlin sanitization, link defanging, and WCAG-safe badge helpers for Elder Screen 2A & 2B. */
internal object ScamLogSanitizer {
    private const val MAX_DISPLAY_CHARS = 1000
    private val URL_HTTPS = Regex("(?i)https://")
    private val URL_HTTP = Regex("(?i)http://")
    private val URL_WWW = Regex("(?i)www\\.")
    private val FULLWIDTH_LINK = Regex("(?i)(https?://|www\\.)")

    // WCAG AA >=4.5:1 against PureWhite for every badge fill.
    private val BADGE_COLORS = mapOf(
        "LINE" to 0xFF047835,
        "SMS" to 0xFF1A73E8,
        "+メッセージ" to 0xFF0A6FB3,
        "Gmail" to 0xFFC53B2F,
        "Yahoo!メール" to 0xFFB81D33,
        "ドコモメール" to 0xFFB6003A,
        "auメール" to 0xFFB84A00,
        "ソフトバンクメール" to 0xFF4A5568,
        "Y!mobileメール" to 0xFF9C1F33,
        "楽天メール" to 0xFF9F0000,
        "Outlook" to 0xFF0F6CBD,
        "Instagram" to 0xFFB02E6B,
        "X" to 0xFF23211C,
        "WhatsApp" to 0xFF147239,
        "WhatsApp Business" to 0xFF147239,
        "Messenger" to 0xFF006AFF,
        "Telegram" to 0xFF16689E,
        "Discord" to 0xFF4E58C2,
        "WeChat" to 0xFF137A12,
        "Viber" to 0xFF665CAC,
    )
    private const val FALLBACK_BADGE_COLOR = 0xFF5A6572

    private val BADGE_MONOGRAMS = mapOf(
        "LINE" to "LN",
        "SMS" to "SM",
        "+メッセージ" to "＋",
        "Gmail" to "GM",
        "Yahoo!メール" to "YM",
        "ドコモメール" to "DM",
        "auメール" to "AU",
        "ソフトバンクメール" to "SB",
        "Y!mobileメール" to "YB",
        "楽天メール" to "RM",
        "Outlook" to "OL",
        "Instagram" to "IG",
        "X" to "X",
        "WhatsApp" to "WA",
        "WhatsApp Business" to "WB",
        "Messenger" to "MS",
        "Telegram" to "TG",
        "Discord" to "DC",
        "WeChat" to "WC",
        "Viber" to "VB",
    )

    /**
     * Strips control, format/ZWJ/bidi-override, separator, and surrogate chars (keeps newlines)
     * and enforces [maxChars] without splitting UTF-16 surrogate pairs.
     */
    fun sanitizeMessageText(raw: String, maxChars: Int = MAX_DISPLAY_CHARS): String {
        val safeMax = maxChars.coerceAtLeast(0)
        if (safeMax == 0) return ""
        val out = StringBuilder(minOf(raw.length, safeMax))
        var i = 0
        var truncated = false
        while (i < raw.length) {
            val cp = raw.codePointAt(i)
            val width = Character.charCount(cp)
            i += width
            if (!isAllowedDisplayCodePoint(cp)) continue
            if (out.length + width > safeMax) {
                truncated = true
                break
            }
            out.appendCodePoint(cp)
        }
        val cleaned = out.toString().trim()
        return if (truncated && cleaned.isNotEmpty()) "$cleaned…" else cleaned
    }

    private fun isAllowedDisplayCodePoint(cp: Int): Boolean {
        if (cp == '\n'.code) return true
        val type = Character.getType(cp)
        return !Character.isISOControl(cp) &&
            type != Character.FORMAT.toInt() &&
            type != Character.LINE_SEPARATOR.toInt() &&
            type != Character.PARAGRAPH_SEPARATOR.toInt() &&
            type != Character.SURROGATE.toInt()
    }

    /** Detects links even when disguised with full-width ASCII (`ｈｔｔｐｓ：／／`) or embedded next to text. */
    fun hasSuspectedLink(text: String): Boolean {
        val folded = Normalizer.normalize(text, Normalizer.Form.NFKC)
        return FULLWIDTH_LINK.containsMatchIn(folded)
    }

    /** Visually defangs ASCII and full-width URL schemes using the same matcher as [hasSuspectedLink]. */
    fun defangLinks(text: String): String {
        val base = if (FULLWIDTH_LINK.containsMatchIn(text)) text else Normalizer.normalize(text, Normalizer.Form.NFKC)
        return base
            .replace(URL_HTTPS, "hxxps://")
            .replace(URL_HTTP, "hxxp://")
            .replace(URL_WWW, "www[.]")
    }

    fun clampedIndex(index: Int, size: Int): Int = if (size <= 0) 0 else index.coerceIn(0, size - 1)

    fun badgeColorHex(appLabel: String): Long = BADGE_COLORS[appLabel] ?: FALLBACK_BADGE_COLOR

    fun badgeMonogram(appLabel: String): String = BADGE_MONOGRAMS[appLabel] ?: appLabel.take(1).ifEmpty { "?" }
}
