package com.example.mvpv1.family

/** Narrow contact snapshot passed into `family/` from `ScamGuardApplication` wiring. */
internal data class FamilyContact(
    val phone: String?,
    val preferredMethodId: Int,
) {
    fun hasNumber(): Boolean = !phone.isNullOrBlank()

    // Phone number is personal data and must never appear in diagnostic strings.
    override fun toString(): String = "FamilyContact(redacted, method=$preferredMethodId)"

    internal companion object {
        const val METHOD_LINE = 0
        const val METHOD_SMS = 1
        const val METHOD_WHATSAPP = 2
    }
}

/** Fixed metadata-only message kinds; raw message text never enters `family/`. */
internal sealed class FamilyDraft {
    data class Suspicious(val appLabel: String) : FamilyDraft()
    data class Dangerous(val appLabel: String) : FamilyDraft()
    data object MissingCard : FamilyDraft()
    data object GeneralHome : FamilyDraft()
}

/** Pure-Kotlin description of an outbound dial/message intent (easy to unit test on JVM). */
internal data class LaunchSpec(
    val action: String,
    val uriScheme: String? = null,
    val uriPart: String? = null,
    val targetPackage: String? = null,
    val mimeType: String? = null,
    val extraKey: String? = null,
    val extraText: String? = null,
) {
    // Outbound specs may hold the destination phone URI or share text.
    override fun toString(): String = "LaunchSpec(action=$action, pkg=$targetPackage)"
}

/** Outcome of a user-initiated family call or message launch. */
internal enum class FamilyResult {
    OPENED,
    NUMBER_NOT_SET,
    APP_UNAVAILABLE,
    LAUNCH_FAILED,
}
