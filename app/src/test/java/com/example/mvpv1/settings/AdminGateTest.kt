package com.example.mvpv1.settings

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

internal class AdminGateTest {
    @Test fun requestAccessGrantsOncePerSessionAndBlocksDuplicates() {
        val gate = SessionAdminGate()
        var grants = 0

        assertFalse(gate.isSessionOpen())
        gate.requestAccess { grants++ }
        gate.requestAccess { grants++ }

        assertTrue(gate.isSessionOpen())
        assertEquals(1, grants)
    }

    @Test fun lockClosesSessionAndAllowsFreshRequest() {
        val gate = SessionAdminGate()
        var grants = 0

        gate.requestAccess { grants++ }
        gate.lock()
        assertFalse(gate.isSessionOpen())

        gate.requestAccess { grants++ }
        assertTrue(gate.isSessionOpen())
        assertEquals(2, grants)
    }
}
