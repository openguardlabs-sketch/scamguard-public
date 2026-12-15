package com.example.mvpv1.capture

import android.app.Notification
import android.os.Bundle
import android.os.Parcelable
import android.service.notification.StatusBarNotification
import com.example.mvpv1.engine.api.MessageInput

internal data class ChatMessageSnapshot(
    val sender: String?,
    val text: String?,
    val timestamp: Long,
) {
    override fun toString(): String = "ChatMessageSnapshot(timestamp=$timestamp)"
}

internal data class NotificationSnapshot(
    val packageName: String,
    val shouldSkipByFlags: Boolean,
    val postTime: Long,
    val title: String?,
    val conversationTitle: String?,
    val bigText: String?,
    val text: String?,
    val textLines: List<String> = emptyList(),
    val messages: List<ChatMessageSnapshot> = emptyList(),
) {
    override fun toString(): String =
        "NotificationSnapshot(packageName=$packageName, postTime=$postTime)"
}

/**
 * Extracts message fields from a [StatusBarNotification] into RAM-only [MessageInput] items.
 */
internal object Extractor {
    private const val SKIP_FLAGS =
        Notification.FLAG_GROUP_SUMMARY or
            Notification.FLAG_ONGOING_EVENT or
            Notification.FLAG_FOREGROUND_SERVICE

    fun extract(sbn: StatusBarNotification): List<MessageInput> {
        val snapshot = toSnapshot(sbn) ?: return emptyList()
        return extractFromSnapshot(snapshot)
    }

    internal fun extractFromSnapshot(snapshot: NotificationSnapshot): List<MessageInput> {
        if (snapshot.shouldSkipByFlags) return emptyList()
        val fallbackTitle = firstNonBlank(snapshot.title, snapshot.conversationTitle)

        val fromMessages = extractMessages(snapshot, fallbackTitle)
        if (fromMessages.isNotEmpty()) return fromMessages

        val fromLines = extractTextLines(snapshot, fallbackTitle)
        if (fromLines.isNotEmpty()) return fromLines

        return extractSingleText(snapshot, fallbackTitle)
    }

    private fun extractMessages(
        snapshot: NotificationSnapshot,
        fallbackTitle: String,
    ): List<MessageInput> = snapshot.messages.mapNotNull { msg ->
        val body = msg.text?.trim().orEmpty()
        if (body.isBlank()) return@mapNotNull null
        MessageInput(
            appPackage = snapshot.packageName,
            titleOrSender = firstNonBlank(msg.sender, fallbackTitle),
            body = body,
            timestamp = msg.timestamp.takeIf { it > 0L } ?: snapshot.postTime,
        )
    }

    private fun extractTextLines(
        snapshot: NotificationSnapshot,
        fallbackTitle: String,
    ): List<MessageInput> = snapshot.textLines.mapNotNull { rawLine ->
        val body = rawLine.trim()
        if (body.isBlank()) return@mapNotNull null
        MessageInput(
            appPackage = snapshot.packageName,
            titleOrSender = fallbackTitle,
            body = body,
            timestamp = snapshot.postTime,
        )
    }

    private fun extractSingleText(
        snapshot: NotificationSnapshot,
        fallbackTitle: String,
    ): List<MessageInput> {
        val body = firstNonBlank(snapshot.bigText, snapshot.text)
        if (fallbackTitle.isBlank() && body.isBlank()) return emptyList()
        return listOf(
            MessageInput(
                appPackage = snapshot.packageName,
                titleOrSender = fallbackTitle,
                body = body,
                timestamp = snapshot.postTime,
            ),
        )
    }

    private fun toSnapshot(sbn: StatusBarNotification): NotificationSnapshot? {
        val notification = sbn.notification
        val skip = (notification.flags and SKIP_FLAGS) != 0
        val extras = notification.extras ?: return null
        return NotificationSnapshot(
            packageName = sbn.packageName,
            shouldSkipByFlags = skip,
            postTime = sbn.postTime,
            title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString(),
            conversationTitle = extras.getCharSequence(Notification.EXTRA_CONVERSATION_TITLE)?.toString(),
            bigText = extras.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString(),
            text = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString(),
            textLines = extras.getCharSequenceArray(Notification.EXTRA_TEXT_LINES)
                ?.mapNotNull { it?.toString() }
                .orEmpty(),
            messages = readChatMessages(extras),
        )
    }

    private fun readChatMessages(extras: Bundle): List<ChatMessageSnapshot> {
        val raw = extras.getParcelableArray(Notification.EXTRA_MESSAGES, Parcelable::class.java)
        if (raw.isNullOrEmpty()) return emptyList()
        return Notification.MessagingStyle.Message.getMessagesFromBundleArray(raw).map { msg ->
            ChatMessageSnapshot(
                sender = msg.senderPerson?.name?.toString(),
                text = msg.text?.toString(),
                timestamp = msg.timestamp,
            )
        }
    }

    private fun firstNonBlank(primary: String?, secondary: String?): String {
        val first = primary?.trim().orEmpty()
        return if (first.isNotEmpty()) first else secondary?.trim().orEmpty()
    }
}
