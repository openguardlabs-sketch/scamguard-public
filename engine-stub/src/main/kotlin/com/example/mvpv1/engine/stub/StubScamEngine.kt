package com.example.mvpv1.engine.stub

import com.example.mvpv1.engine.api.MessageInput
import com.example.mvpv1.engine.api.ScamEngine
import com.example.mvpv1.engine.api.Verdict

/**
 * Stub [ScamEngine] for local wiring and tests; always returns [Verdict.SAFE].
 */
internal class StubScamEngine : ScamEngine {
    override fun evaluate(input: MessageInput): Verdict = Verdict.SAFE
}
