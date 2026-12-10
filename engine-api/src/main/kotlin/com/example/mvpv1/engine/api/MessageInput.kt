package com.example.mvpv1.engine.api

/**
 * Input passed to a [ScamEngine] for classification.
 *
 * Raw message text lives in RAM only and must never be logged or persisted.
 */
data class MessageInput(
    val appPackage: String,
    val titleOrSender: String,
    val body: String,
    val timestamp: Long,
    val isRedacted: Boolean = false,
) {
    override fun toString(): String =
        "MessageInput(appPackage=$appPackage, timestamp=$timestamp, isRedacted=$isRedacted)"
}
