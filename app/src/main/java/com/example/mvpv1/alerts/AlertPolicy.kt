package com.example.mvpv1.alerts

import com.example.mvpv1.engine.api.Verdict
import java.util.UUID

/** Pure-Kotlin constants, identity checks, label mapping, and rolling flood-cap policy for Step 7 alerts. */
internal object AlertPolicy {
    const val CHANNEL_DANGEROUS_ID = "scam_dangerous_v1"
    const val CHANNEL_SUSPICIOUS_ID = "scam_suspicious_v1"
    const val EXTRA_CARD_ID = "com.example.mvpv1.extra.CARD_ID"
    const val EXTRA_VERDICT = "com.example.mvpv1.extra.VERDICT"
    const val MIN_ALERT_ID = 1000
    const val MAX_ACTIVE_ALERTS = 20

    private val appLabels = mapOf(
        "jp.naver.line.android" to "LINE",
        "com.google.android.apps.messaging" to "SMS",
        "com.android.mms" to "SMS",
        "com.samsung.android.messaging" to "SMS",
        "com.nttdocomo.android.msg" to "+メッセージ",
        "com.kddi.android.cmail" to "+メッセージ",
        "jp.softbank.mb.plusmessage" to "+メッセージ",
        "com.google.android.gm" to "Gmail",
        "jp.co.yahoo.android.ymail" to "Yahoo!メール",
        "jp.co.nttdocomo.carriermail" to "ドコモメール",
        "com.nttdocomo.android.docomomail" to "ドコモメール",
        "com.kddi.android.aumail" to "auメール",
        "jp.softbank.mb.mail" to "ソフトバンクメール",
        "jp.co.yahoo.android.ymobile.mail" to "Y!mobileメール",
        "jp.co.rakuten.android.mailer" to "楽天メール",
        "com.microsoft.office.outlook" to "Outlook",
        "com.instagram.android" to "Instagram",
        "com.twitter.android" to "X",
        "com.facebook.orca" to "Messenger",
        "com.whatsapp" to "WhatsApp",
        "com.whatsapp.w4b" to "WhatsApp Business",
        "org.telegram.messenger" to "Telegram",
        "com.discord" to "Discord",
        "com.tencent.mm" to "WeChat",
        "com.viber.voip" to "Viber",
    )

    internal data class ActiveAlert(val tag: String, val id: Int, val channelId: String, val postTime: Long)

    fun nextAlertId(current: Int): Int =
        if (current < MIN_ALERT_ID || current == Int.MAX_VALUE) MIN_ALERT_ID else current + 1

    fun channelIdFor(level: Verdict): String? = when (level) {
        Verdict.DANGEROUS -> CHANNEL_DANGEROUS_ID
        Verdict.SUSPICIOUS -> CHANNEL_SUSPICIOUS_ID
        Verdict.SAFE -> null
    }

    fun parseVerdict(raw: String?): Verdict? = when (raw) {
        Verdict.DANGEROUS.name -> Verdict.DANGEROUS
        Verdict.SUSPICIOUS.name -> Verdict.SUSPICIOUS
        else -> null
    }

    fun knownAppLabel(appPackage: String?): String? = appPackage?.let { appLabels[it] }

    /** Accepts only canonical 36-char UUID strings (rejects zero-padded forms like "1-2-3-4-5"). */
    fun validCardId(raw: String?): String? = raw?.takeIf { candidate ->
        candidate.length == 36 && runCatching {
            UUID.fromString(candidate).toString().equals(candidate, ignoreCase = true)
        }.getOrDefault(false)
    }

    /** Reconciles an async Android snapshot with recently posted/cancelled alerts to prevent burst cap races. */
    fun reconcileActive(
        snapshot: List<ActiveAlert>,
        pendingPosts: Map<String, ActiveAlert>,
        pendingCancels: Set<String>
    ): List<ActiveAlert> {
        val byTag = LinkedHashMap<String, ActiveAlert>()
        snapshot.filterNot { it.tag in pendingCancels }.forEach { byTag[it.tag] = it }
        pendingPosts.forEach { (tag, alert) -> if (tag !in pendingCancels) byTag.putIfAbsent(tag, alert) }
        return byTag.values.toList()
    }

    /** Returns the active notifications to cancel before posting so active alerts stay bounded at [maxActive]. */
    fun evictionTargets(
        active: List<ActiveAlert>,
        incoming: Verdict,
        maxActive: Int = MAX_ACTIVE_ALERTS
    ): List<ActiveAlert> {
        val needToDrop = active.size - maxActive + 1
        if (needToDrop <= 0) return emptyList()
        val suspicious = active.filter { it.channelId == CHANNEL_SUSPICIOUS_ID }.sortedBy { it.postTime }
        val dangerous = active.filter { it.channelId == CHANNEL_DANGEROUS_ID }.sortedBy { it.postTime }
        val candidates = if (incoming == Verdict.DANGEROUS) suspicious + dangerous else suspicious
        return candidates.take(needToDrop)
    }

    fun shouldSkipIncoming(active: List<ActiveAlert>, incoming: Verdict, maxActive: Int = MAX_ACTIVE_ALERTS): Boolean =
        incoming == Verdict.SUSPICIOUS && active.size >= maxActive &&
            active.none { it.channelId == CHANNEL_SUSPICIOUS_ID }
}
