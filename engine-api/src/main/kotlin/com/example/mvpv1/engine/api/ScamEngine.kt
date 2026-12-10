package com.example.mvpv1.engine.api

/**
 * Contract for message classification engines.
 */
fun interface ScamEngine {
    fun evaluate(input: MessageInput): Verdict
}
