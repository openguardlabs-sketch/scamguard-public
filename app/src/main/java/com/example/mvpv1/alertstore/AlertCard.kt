package com.example.mvpv1.alertstore

import com.example.mvpv1.engine.api.Verdict

/**
 * In-RAM alert card representing a detected suspicious or dangerous message.
 * Raw message fields stay in RAM only and are redacted from [toString].
 */
data class AlertCard(
    val id: String,
    val appPackage: String,
    val titleOrSender: String,
    val body: String,
    val timestamp: Long,
    val level: Verdict,
    val isRedacted: Boolean = false,
) {
    init {
        require(level != Verdict.SAFE) { "AlertCard requires SUSPICIOUS or DANGEROUS verdict" }
    }

    // Privacy rule: never expose titleOrSender or body in logs or string interpolation.
    override fun toString(): String =
        "AlertCard(id=$id, pkg=$appPackage, level=$level, timestamp=$timestamp, isRedacted=$isRedacted)"
}
