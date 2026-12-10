package com.example.mvpv1.capture

import android.app.Notification
import android.service.notification.StatusBarNotification
import com.example.mvpv1.engine.api.MessageInput

/**
 * Extracts message fields from a [StatusBarNotification] into RAM-only [MessageInput].
 */
internal object Extractor {
    private const val SKIP_FLAGS =
        Notification.FLAG_GROUP_SUMMARY or
            Notification.FLAG_ONGOING_EVENT or
            Notification.FLAG_FOREGROUND_SERVICE

    fun extract(sbn: StatusBarNotification): MessageInput? {
        val notification = sbn.notification
        if ((notification.flags and SKIP_FLAGS) != 0) return null

        val extras = notification.extras ?: return null
        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()
            ?: extras.getCharSequence(Notification.EXTRA_CONVERSATION_TITLE)?.toString()
            ?: ""
        val body = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString()
            ?: extras.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString()
            ?: ""
        if (title.isBlank() && body.isBlank()) return null

        return MessageInput(
            appPackage = sbn.packageName,
            titleOrSender = title.trim(),
            body = body.trim(),
            timestamp = sbn.postTime,
        )
    }
}
