package com.example.mvpv1.setup

import com.example.mvpv1.R
import java.text.Normalizer
import java.util.Locale

private const val MAX_QUERY_LEN = 24
private const val MAX_SCAN_LEN = 256

/** Closed allowlist of Japanese messaging & email apps. Only canonical bit indices are persisted. */
internal enum class WatchApp(
    val nameRes: Int,
    val descRes: Int,
    val colorHex: Long,
    val defaultVisible: Boolean,
    val isMail: Boolean,
    val aliases: List<String>
) {
    LINE(R.string.setup_line, R.string.setup_app_desc_chat, 0xFF06C755, true, false, listOf("line", "らいん", "とーく", "lin")),
    SMS(R.string.setup_sms, R.string.setup_app_desc_sms, 0xFF1A73E8, true, false, listOf("sms", "message", "めっせーじ", "しょーと", "しょーとめーる", "てきすと", "めっせ")),
    GMAIL(R.string.setup_gmail, R.string.setup_app_desc_mail, 0xFFC53B2F, true, true, listOf("gmail", "じーめーる", "gめーる", "ぐーぐるめーる", "めーる", "gma")),
    YAHOO_MAIL(R.string.setup_yahoo_mail, R.string.setup_app_desc_mail, 0xFFB81D33, true, true, listOf("yahoo", "yahoomail", "yahooめーる", "やふー", "やふう", "やほー", "やふーめーる", "yめーる", "めーる")),
    DOCOMO_MAIL(R.string.setup_docomo_mail, R.string.setup_app_desc_carrier, 0xFFB6003A, true, true, listOf("docomo", "どこも", "どこ", "どこもめーる", "dめーる", "きゃりあ", "めーる")),
    AU_MAIL(R.string.setup_au_mail, R.string.setup_app_desc_carrier, 0xFFE05A00, false, true, listOf("au", "えーゆー", "auめーる", "あうめーる", "ezweb", "きゃりあ", "めーる")),
    SB_MAIL(R.string.setup_sb_mail, R.string.setup_app_desc_carrier, 0xFF5A6572, false, true, listOf("softbank", "sb", "そふとばんく", "そふ", "そふとばんくめーる", "sbめーる", "わいもば", "わいもばいる", "ymobile", "yもば", "yもばいる", "きゃりあ", "めーる")),
    RAKUTEN_MAIL(R.string.setup_rakuten_mail, R.string.setup_app_desc_mail, 0xFF9F0000, false, true, listOf("rakuten", "らくてん", "らく", "楽天", "らくてんめーる", "楽天めーる", "めーる")),
    OUTLOOK(R.string.setup_outlook, R.string.setup_app_desc_mail, 0xFF0F6CBD, false, true, listOf("outlook", "out", "あうとるっく", "あうとるっくめーる", "あうと", "まいくろ", "まいくろそふと", "hotmail", "めーる")),
    INSTAGRAM(R.string.setup_instagram, R.string.setup_app_desc_dm, 0xFFB02E6B, false, false, listOf("instagram", "ig", "いんすた", "いんすたぐらむ", "いんす", "dm")),
    X_TWITTER(R.string.setup_x, R.string.setup_app_desc_dm, 0xFF23211C, false, false, listOf("x", "twitter", "tw", "ついったー", "つい", "えっくす", "dm")),
    MESSENGER(R.string.setup_messenger, R.string.setup_app_desc_dm, 0xFF006AFF, false, false, listOf("messenger", "facebook", "fb", "ふぇいすぶっく", "めっせんじゃー", "めっせ", "dm")),
    WHATSAPP(R.string.setup_whatsapp, R.string.setup_app_desc_chat, 0xFF1A8D47, false, false, listOf("whatsapp", "wa", "わっつあっぷ", "わっつ")),
    TELEGRAM(R.string.setup_telegram, R.string.setup_app_desc_chat, 0xFF2287C9, false, false, listOf("telegram", "tg", "てれぐらむ", "てれ")),
    DISCORD(R.string.setup_discord, R.string.setup_app_desc_chat, 0xFF4E58C2, false, false, listOf("discord", "dc", "でぃすこ", "でぃすこーど", "でぃす")),
    WECHAT(R.string.setup_wechat, R.string.setup_app_desc_chat, 0xFF1AAD19, false, false, listOf("wechat", "weixin", "うぃーちゃっと", "うぃー", "微信", "微"));

    val bit: Int get() = 1 shl ordinal
}

internal val WATCH_APPS_MASK: Int = (1 shl WatchApp.entries.size) - 1

/** Strips symbols/controls, folds NFKC + katakana->hiragana (preserving U+30FC), and caps by code point. */
internal fun normalizeAppQuery(raw: String): String {
    val clean = stripControlsAndCap(raw)
    val nfkc = Normalizer.normalize(clean, Normalizer.Form.NFKC).lowercase(Locale.ROOT)
    val out = StringBuilder(nfkc.length)
    for (ch in nfkc) {
        val folded = if (ch in '\u30A1'..'\u30F6') (ch.code - 0x60).toChar() else ch
        if (isAllowedQueryChar(folded)) out.append(folded)
    }
    return out.toString()
}

private fun stripControlsAndCap(raw: String): String {
    val buf = StringBuilder(MAX_QUERY_LEN)
    var i = 0
    var count = 0
    val scanLimit = raw.length.coerceAtMost(MAX_SCAN_LEN)
    while (i < scanLimit && count < MAX_QUERY_LEN) {
        val cp = raw.codePointAt(i)
        i += Character.charCount(cp)
        if (!Character.isISOControl(cp) && Character.getType(cp) != Character.FORMAT.toInt()) {
            buf.appendCodePoint(cp)
            count++
        }
    }
    return buf.toString()
}

private fun isAllowedQueryChar(ch: Char): Boolean =
    ch in 'a'..'z' || ch in '0'..'9' || ch == '\u30FC' ||
        ch in '\u3040'..'\u309F' || ch in '\u4E00'..'\u9FAF'

private fun matchScore(candidate: String, q: String): Int? = when {
    candidate == q -> 0
    candidate.startsWith(q) -> 1
    q.length >= 2 && candidate.contains(q) -> 2
    else -> null
}

/** Returns ranked canonical allowlisted apps matching a short normalized word. Never returns raw user text. */
internal fun matchWatchApps(raw: String, limit: Int = WatchApp.entries.size): List<WatchApp> {
    val q = normalizeAppQuery(raw)
    if (q.isEmpty() || limit <= 0) return emptyList()
    return WatchApp.entries.mapNotNull { app ->
        val best = (sequenceOf(app.name) + app.aliases.asSequence())
            .mapNotNull { matchScore(normalizeAppQuery(it), q) }
            .minOrNull()
        best?.let { it to app }
    }.sortedWith(compareBy({ it.first }, { it.second.ordinal }))
        .map { it.second }
        .take(limit)
}
