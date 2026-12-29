package com.example.mvpv1.capture

/**
 * Hardcoded allowlist of messaging app packages inspected by the capture pipeline.
 */
internal object TargetAppRegistry {
    private val TARGET_PACKAGES = setOf(
        "jp.naver.line.android",
        "com.google.android.apps.messaging",
        "com.samsung.android.messaging",
        "com.android.mms",
        "com.nttdocomo.android.msg",
        "com.kddi.android.cmail",
        "jp.softbank.mb.plusmessage",
        "com.google.android.gm",
        "jp.co.yahoo.android.ymail",
        "jp.co.nttdocomo.carriermail",
        "com.nttdocomo.android.docomomail",
        "com.kddi.android.aumail",
        "jp.softbank.mb.mail",
        "jp.co.yahoo.android.ymobile.mail",
        "jp.co.rakuten.android.mailer",
        "com.microsoft.office.outlook",
        "com.instagram.android",
        "com.twitter.android",
        "com.facebook.orca",
        "com.whatsapp",
        "com.whatsapp.w4b",
        "org.telegram.messenger",
        "com.discord",
        "com.tencent.mm",
        "com.viber.voip",
    )

    fun isTarget(packageName: String): Boolean = packageName in TARGET_PACKAGES
}
