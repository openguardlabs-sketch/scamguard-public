package com.example.mvpv1.capture

import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import android.util.Log
import com.example.mvpv1.engine.api.ScamEngine
import com.example.mvpv1.engine.stub.EngineProvider
import java.util.concurrent.Executors

/**
 * Listens for posted notifications, filters/extracts target messages, and sends them to [ScamEngine].
 * Never logs message content; logs package names and verdict enum names only.
 */
class ScamNotificationListenerService : NotificationListenerService() {
    private val engine: ScamEngine by lazy { EngineProvider.create() }
    private val deduplicator by lazy {
        Deduplicator(getSharedPreferences(DEDUP_PREFS, MODE_PRIVATE))
    }
    private val executor = Executors.newSingleThreadExecutor()

    override fun onListenerConnected() {
        super.onListenerConnected()
        Log.d(TAG, "Listener connected")
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        val pkg = sbn?.packageName ?: return
        try {
            if (pkg == packageName || !TargetAppRegistry.isTarget(pkg)) return
            val input = Extractor.extract(sbn) ?: return
            if (deduplicator.isDuplicate(input)) return

            executor.execute { classifySafely(input.appPackage, input) }
        } catch (e: Exception) {
            Log.e(TAG, "Capture failed for $pkg: ${e::class.java.simpleName}")
        }
    }

    private fun classifySafely(pkg: String, input: com.example.mvpv1.engine.api.MessageInput) {
        try {
            val verdict = engine.evaluate(input)
            Log.d(TAG, "Evaluated $pkg -> $verdict")
        } catch (e: Exception) {
            Log.e(TAG, "Engine failed for $pkg: ${e::class.java.simpleName}")
        }
    }

    override fun onDestroy() {
        executor.shutdown()
        super.onDestroy()
    }

    private companion object {
        const val TAG = "ScamGuard"
        const val DEDUP_PREFS = "scamguard_dedup"
    }
}
