package com.example.mvpv1.capture

import android.content.ComponentName
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import android.util.Log
import com.example.mvpv1.engine.api.MessageInput
import com.example.mvpv1.engine.api.Verdict
import java.util.concurrent.Executors

/**
 * Listens for posted notifications, filters/extracts target messages, and sends them to [CaptureHost].
 * Never logs message content; logs package names, verdict enum names, and exception classes only.
 */
class ScamNotificationListenerService : NotificationListenerService() {
    private val deduplicator = Deduplicator()
    private val executor = Executors.newSingleThreadExecutor()

    override fun onListenerConnected() {
        super.onListenerConnected()
        try {
            Log.d(TAG, "Listener connected")
            captureHost()?.onListenerConnected()
        } catch (e: Exception) {
            Log.e(TAG, "Listener connect failed: ${e::class.java.simpleName}")
        }
    }

    override fun onListenerDisconnected() {
        super.onListenerDisconnected()
        try {
            Log.d(TAG, "Listener disconnected")
            captureHost()?.onListenerDisconnected()
            requestRebind(ComponentName(this, ScamNotificationListenerService::class.java))
        } catch (e: Exception) {
            Log.e(TAG, "Listener disconnect failed: ${e::class.java.simpleName}")
        }
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        try {
            deduplicator.removeNotification(sbn?.key)
        } catch (e: Exception) {
            Log.e(TAG, "Remove failed for ${sbn?.packageName ?: packageName}: ${e::class.java.simpleName}")
        }
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        val pkg = sbn?.packageName ?: return
        try {
            if (pkg == packageName || !TargetAppRegistry.isTarget(pkg)) return
            val host = captureHost()
            if (host == null) {
                Log.w(TAG, "CaptureHost not wired; skipping $pkg")
                return
            }
            val inputs = Extractor.extract(sbn)
            if (inputs.isEmpty()) return

            // Hand status persistence and widget refresh off the main thread per AGENTS.md §14.
            executor.execute { observeSafely(host, pkg) }
            inputs.filter { deduplicator.shouldProcess(sbn.key, it) }
                .forEach { input -> executor.execute { classifySafely(host, input) } }
        } catch (e: Exception) {
            Log.e(TAG, "Capture failed for $pkg: ${e::class.java.simpleName}")
        }
    }

    private fun observeSafely(host: CaptureHost, pkg: String) {
        try {
            host.onTargetMessageObserved(pkg)
        } catch (e: Exception) {
            Log.e(TAG, "Observe failed for $pkg: ${e::class.java.simpleName}")
        }
    }

    private fun classifySafely(host: CaptureHost, input: MessageInput) {
        try {
            val verdict = host.scamEngine.evaluate(input)
            Log.d(TAG, "Evaluated ${input.appPackage} -> $verdict")
            if (verdict != Verdict.SAFE) {
                host.alertSink.onAlert(input, verdict)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Engine failed for ${input.appPackage}: ${e::class.java.simpleName}")
        }
    }

    private fun captureHost(): CaptureHost? = applicationContext as? CaptureHost

    override fun onDestroy() {
        executor.shutdown()
        super.onDestroy()
    }

    private companion object {
        const val TAG = "ScamGuard"
    }
}
