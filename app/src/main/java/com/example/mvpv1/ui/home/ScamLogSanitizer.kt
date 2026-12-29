package com.example.mvpv1.ui.home

/** Pure-Kotlin sanitization and helpers for Elder Screen 2A (metadata) & 2B (RAM message detail). */
internal object ScamLogSanitizer {
    private const val MAX_DISPLAY_CHARS = 1000
    private val URL_SCHEME_HTTP = Regex("(?i)\\bhttp://")
    private val URL_SCHEME_HTTPS = Regex("(?i)\\bhttps://")
    private val URL_WWW = Regex("(?i)\\bwww\\.")
    private val HAS_LINK = Regex("(?i)(https?://|www\\.)")

    /** Strips control/bidi-override/surrogate chars (keeps newlines) and caps length for safe display. */
    fun sanitizeMessageText(raw: String, maxChars: Int = MAX_DISPLAY_CHARS): String {
        val out = StringBuilder(minOf(raw.length, maxChars))
        var i = 0
        while (i < raw.length && out.length < maxChars) {
            val cp = raw.codePointAt(i)
            i += Character.charCount(cp)
            val isNewline = cp == '\n'.code
            val type = Character.getType(cp)
            val isFormat = type == Character.FORMAT.toInt() && cp != 0x200D
            val isSep = type == Character.LINE_SEPARATOR.toInt() || type == Character.PARAGRAPH_SEPARATOR.toInt()
            val isSurrogate = type == Character.SURROGATE.toInt()
            if (isNewline || (!Character.isISOControl(cp) && !isFormat && !isSep && !isSurrogate)) {
                out.appendCodePoint(cp)
            }
        }
        return out.toString().trim()
    }

    fun hasSuspectedLink(text: String): Boolean = HAS_LINK.containsMatchIn(text)

    /** Visually breaks URL schemes so elders clearly see links are non-interactive and unsafe. */
    fun defangLinks(text: String): String = text
        .replace(URL_SCHEME_HTTPS, "hxxps://")
        .replace(URL_SCHEME_HTTP, "hxxp://")
        .replace(URL_WWW, "www[.]")

    fun clampedIndex(index: Int, size: Int): Int = if (size <= 0) 0 else index.coerceIn(0, size - 1)

    fun badgeColorHex(appLabel: String): Long = when (appLabel) {
        "LINE" -> 0xFF06C755
        "SMS" -> 0xFF1A73E8
        "Gmail" -> 0xFFC53B2F
        "WhatsApp", "WhatsApp Business" -> 0xFF1A8D47
        "Messenger" -> 0xFF006AFF
        "Telegram" -> 0xFF2287C9
        else -> 0xFF5A6572
    }
}
