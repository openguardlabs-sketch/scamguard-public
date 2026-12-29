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
    const val MESSENGER_BIT = 11
    const val WHATSAPP_BIT = 12
    const val TELEGRAM_BIT = 13

    private val packageToBit = mapOf(
        "jp.naver.line.android" to LINE_BIT,
        "com.google.android.apps.messaging" to SMS_BIT,
        "com.samsung.android.messaging" to SMS_BIT,
        "com.facebook.orca" to MESSENGER_BIT,
        "com.whatsapp" to WHATSAPP_BIT,
        "com.whatsapp.w4b" to WHATSAPP_BIT,
        "org.telegram.messenger" to TELEGRAM_BIT,
    )

    val SUPPORTED_MASK: Int = (1 shl LINE_BIT) or (1 shl SMS_BIT) or (1 shl MESSENGER_BIT) or
        (1 shl WHATSAPP_BIT) or (1 shl TELEGRAM_BIT)

    fun bitForPackage(appPackage: String): Int? = packageToBit[appPackage]
}
