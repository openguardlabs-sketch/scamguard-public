package com.example.mvpv1.settings

/**
 * Sole gate protecting Advanced Settings access.
 *
 * MVP uses the 5-second `SunHitTarget` hold; future PIN or device-credential
 * checks plug in behind this interface without changing callers.
 */
internal fun interface AdminGate {
    fun requestAccess(onGranted: () -> Unit)
}

/**
 * Session-scoped MVP [AdminGate]. Never persists an unlocked flag.
 *
 * Callers must invoke [lock] when leaving Settings, backgrounding, or stopping.
 */
internal class SessionAdminGate : AdminGate {
    private val lockObj = Any()
    private var sessionOpen = false

    fun isSessionOpen(): Boolean = synchronized(lockObj) { sessionOpen }

    override fun requestAccess(onGranted: () -> Unit) {
        val shouldGrant = synchronized(lockObj) {
            if (sessionOpen) false else {
                sessionOpen = true
                true
            }
        }
        if (shouldGrant) onGranted()
    }

    fun lock() = synchronized(lockObj) {
        sessionOpen = false
    }
}
