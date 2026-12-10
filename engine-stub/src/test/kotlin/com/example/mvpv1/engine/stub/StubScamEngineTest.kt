package com.example.mvpv1.engine.stub

import com.example.mvpv1.engine.api.MessageInput
import com.example.mvpv1.engine.api.Verdict
import org.junit.Assert.assertEquals
import org.junit.Test

class StubScamEngineTest {
    @Test
    fun `evaluate returns SAFE for any input`() {
        val engine = EngineProvider.create()
        val input = MessageInput(
            appPackage = "com.whatsapp",
            titleOrSender = "Sender",
            body = "Click this link now",
            timestamp = 1_700_000_000_000L,
        )
        assertEquals(Verdict.SAFE, engine.evaluate(input))
    }
}
