package com.example.mvpv1.family

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Log

/**
 * User-initiated family dial and message launcher (zero `<queries>`, zero `CALL_PHONE`/`SEND_SMS`).
 *
 * Uses `ACTION_DIAL` (`tel:`), `ACTION_SENDTO` (`smsto:`), and package-scoped `ACTION_SEND`
 * for LINE and WhatsApp. Never uses web URLs (`line.me`/`wa.me`) that leak text off-device.
 */
internal class FamilyEmergencyHelper(
    private val readContact: () -> FamilyContact,
) {
    fun hasNumber(): Boolean = readContact().hasNumber()

    fun preferredMethodId(): Int = readContact().preferredMethodId

    fun dial(context: Context): FamilyResult {
        val phone = readContact().phone?.takeIf { it.isNotBlank() } ?: return FamilyResult.NUMBER_NOT_SET
        return launchSpec(context, buildDialSpec(phone))
    }

    fun message(context: Context, text: String, methodOverride: Int? = null): FamilyResult {
        val contact = readContact()
        val phone = contact.phone?.takeIf { it.isNotBlank() } ?: return FamilyResult.NUMBER_NOT_SET
        val method = methodOverride ?: contact.preferredMethodId
        return launchSpec(context, buildMessageSpec(method, phone, text))
    }

    private fun launchSpec(context: Context, spec: LaunchSpec): FamilyResult {
        val intent = toAndroidIntent(spec)
        if (context !is Activity) intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return try {
            context.startActivity(intent)
            FamilyResult.OPENED
        } catch (_: ActivityNotFoundException) {
            FamilyResult.APP_UNAVAILABLE
        } catch (e: Exception) {
            // Never log exception messages: OEM wrappers can embed the destination URI.
            Log.w(TAG, "Family launch failed: ${e::class.java.simpleName}")
            FamilyResult.LAUNCH_FAILED
        }
    }

    private fun toAndroidIntent(spec: LaunchSpec): Intent {
        val intent = if (spec.uriScheme != null && spec.uriPart != null) {
            Intent(spec.action, Uri.fromParts(spec.uriScheme, spec.uriPart, null))
        } else {
            Intent(spec.action)
        }
        spec.targetPackage?.let(intent::setPackage)
        spec.mimeType?.let(intent::setType)
        if (spec.extraKey != null && spec.extraText != null) {
            intent.putExtra(spec.extraKey, spec.extraText)
        }
        return intent
    }

    internal companion object {
        private const val TAG = "ScamGuard"
        const val LINE_PACKAGE = "jp.naver.line.android"
        const val WHATSAPP_PACKAGE = "com.whatsapp"
        const val SMS_BODY_EXTRA = "sms_body"

        fun buildDialSpec(phone: String): LaunchSpec = LaunchSpec(
            action = Intent.ACTION_DIAL,
            uriScheme = "tel",
            uriPart = phone,
        )

        fun buildMessageSpec(methodId: Int, phone: String, text: String): LaunchSpec = when (methodId) {
            FamilyContact.METHOD_SMS -> LaunchSpec(
                action = Intent.ACTION_SENDTO,
                uriScheme = "smsto",
                uriPart = phone,
                extraKey = SMS_BODY_EXTRA,
                extraText = text,
            )
            FamilyContact.METHOD_WHATSAPP -> LaunchSpec(
                action = Intent.ACTION_SEND,
                targetPackage = WHATSAPP_PACKAGE,
                mimeType = "text/plain",
                extraKey = Intent.EXTRA_TEXT,
                extraText = text,
            )
            else -> LaunchSpec(
                action = Intent.ACTION_SEND,
                targetPackage = LINE_PACKAGE,
                mimeType = "text/plain",
                extraKey = Intent.EXTRA_TEXT,
                extraText = text,
            )
        }
    }
}
