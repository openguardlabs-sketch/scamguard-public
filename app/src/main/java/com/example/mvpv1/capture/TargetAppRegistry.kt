package com.example.mvpv1.capture

/**
 * Hardcoded allowlist of messaging app packages inspected by the capture pipeline.
 */
internal object TargetAppRegistry {
    private val TARGET_PACKAGES = setOf(
        "com.whatsapp",
        "com.whatsapp.w4b",
        "jp.naver.line.android",
        "com.google.android.apps.messaging",
        "com.samsung.android.messaging",
        "com.facebook.orca",
        "org.telegram.messenger",
        "com.viber.voip",
    )

    fun isTarget(packageName: String): Boolean = packageName in TARGET_PACKAGES
}
