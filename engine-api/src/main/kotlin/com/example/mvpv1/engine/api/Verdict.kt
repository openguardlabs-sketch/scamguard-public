package com.example.mvpv1.engine.api

/**
 * Classification result produced by a [ScamEngine].
 *
 * - SAFE: No scam indicators detected.
 * - SUSPICIOUS: Looks like a bank or official service and asks the person to update, verify, or confirm something.
 * - DANGEROUS: An outright lie or a direct push, such as "click this link" or "send money now".
 */
enum class Verdict {
    SAFE,
    SUSPICIOUS,
    DANGEROUS,
}
