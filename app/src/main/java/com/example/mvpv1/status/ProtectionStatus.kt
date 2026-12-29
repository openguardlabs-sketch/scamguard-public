package com.example.mvpv1.status

/** Honest protection status derived from permissions and listener state (never faked ON). */
internal enum class ProtectionStatus {
    ON,
    OFF,
    UNKNOWN,
}

/** Persisted listener binding state stored in `scamguard_status`. */
internal enum class ListenerState(val storedId: Int) {
    UNKNOWN(0),
    CONNECTED(1),
    DISCONNECTED(2);

    internal companion object {
        fun fromStoredId(id: Int?): ListenerState = entries.firstOrNull { it.storedId == id } ?: UNKNOWN
    }
}

/**
 * Pure mapping from currently inspectable `TargetAppRegistry` packages to canonical `WatchApp` bit indices.
 * Keeps `status/` independent from `setup/` internals.
 */
internal object StatusAppBits {
    const val LINE_BIT = 0
    const val SMS_BIT = 1
    const val GMAIL_BIT = 2
    const val YAHOO_MAIL_BIT = 3
    const val DOCOMO_MAIL_BIT = 4
    const val AU_MAIL_BIT = 5
    const val SB_MAIL_BIT = 6
    const val RAKUTEN_MAIL_BIT = 7
    const val OUTLOOK_BIT = 8
    const val INSTAGRAM_BIT = 9
    const val X_TWITTER_BIT = 10
    const val MESSENGER_BIT = 11
    const val WHATSAPP_BIT = 12
    const val TELEGRAM_BIT = 13
    const val DISCORD_BIT = 14
    const val WECHAT_BIT = 15

    internal val packageToBit = mapOf(
        "jp.naver.line.android" to LINE_BIT,
        "com.google.android.apps.messaging" to SMS_BIT,
        "com.samsung.android.messaging" to SMS_BIT,
        "com.android.mms" to SMS_BIT,
        "com.nttdocomo.android.msg" to SMS_BIT,
        "com.kddi.android.cmail" to SMS_BIT,
        "jp.softbank.mb.plusmessage" to SMS_BIT,
        "com.google.android.gm" to GMAIL_BIT,
        "jp.co.yahoo.android.ymail" to YAHOO_MAIL_BIT,
        "jp.co.nttdocomo.carriermail" to DOCOMO_MAIL_BIT,
        "com.nttdocomo.android.docomomail" to DOCOMO_MAIL_BIT,
        "com.kddi.android.aumail" to AU_MAIL_BIT,
        "jp.softbank.mb.mail" to SB_MAIL_BIT,
        "jp.co.yahoo.android.ymobile.mail" to SB_MAIL_BIT,
        "jp.co.rakuten.android.mailer" to RAKUTEN_MAIL_BIT,
        "com.microsoft.office.outlook" to OUTLOOK_BIT,
        "com.instagram.android" to INSTAGRAM_BIT,
        "com.twitter.android" to X_TWITTER_BIT,
        "com.facebook.orca" to MESSENGER_BIT,
        "com.whatsapp" to WHATSAPP_BIT,
        "com.whatsapp.w4b" to WHATSAPP_BIT,
        "org.telegram.messenger" to TELEGRAM_BIT,
        "com.discord" to DISCORD_BIT,
        "com.tencent.mm" to WECHAT_BIT,
    )

    val SUPPORTED_MASK: Int = 0xFFFF

    fun bitForPackage(appPackage: String): Int? = packageToBit[appPackage]
}
