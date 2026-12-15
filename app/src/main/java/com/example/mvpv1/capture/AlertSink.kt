package com.example.mvpv1.capture

import com.example.mvpv1.engine.api.MessageInput
import com.example.mvpv1.engine.api.Verdict

/**
 * Outbound sink for non-SAFE classification results produced by the capture pipeline.
 *
 * Implementations must keep [input] text in RAM only and never log or persist it.
 */
fun interface AlertSink {
    fun onAlert(input: MessageInput, verdict: Verdict)
}
