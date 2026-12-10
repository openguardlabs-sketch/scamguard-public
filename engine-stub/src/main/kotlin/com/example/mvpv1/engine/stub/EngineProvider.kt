package com.example.mvpv1.engine.stub

import com.example.mvpv1.engine.api.ScamEngine

/**
 * Entry point for creating the stub [ScamEngine].
 */
object EngineProvider {
    fun create(): ScamEngine = StubScamEngine()
}
