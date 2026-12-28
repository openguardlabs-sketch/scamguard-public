package com.example.mvpv1

import android.app.Application
import android.util.Log
import com.example.mvpv1.alerts.AlertNotifier
import com.example.mvpv1.alertstore.AlertStore
import com.example.mvpv1.capture.AlertSink
import com.example.mvpv1.capture.CaptureHost
import com.example.mvpv1.engine.api.MessageInput
import com.example.mvpv1.engine.api.ScamEngine
import com.example.mvpv1.engine.api.Verdict
import com.example.mvpv1.engine.stub.EngineProvider
import com.example.mvpv1.stats.DailyStats
import com.example.mvpv1.stats.SharedPreferencesStatsStorage
import java.time.Clock
import java.util.UUID

/** Sole composition root wiring capture -> engine -> alertstore -> stats -> alerts. */
class ScamGuardApplication : Application(), CaptureHost {
    private val clock: Clock = Clock.systemDefaultZone()

    internal lateinit var alertStore: AlertStore
        private set
    internal lateinit var alertNotifier: AlertNotifier
        private set
    internal lateinit var dailyStats: DailyStats
        private set

    override lateinit var scamEngine: ScamEngine
        private set
    override lateinit var alertSink: AlertSink
        private set

    override fun onCreate() {
        super.onCreate()
        scamEngine = EngineProvider.create()
        alertStore = AlertStore(clock)
        dailyStats = DailyStats(SharedPreferencesStatsStorage(this), clock)
        alertNotifier = AlertNotifier(this, clock).apply { createChannels() }
        alertSink = AlertSink(::handleAlert)
    }

    private fun handleAlert(input: MessageInput, verdict: Verdict) {
        if (verdict == Verdict.SAFE) return
        val cardId = addCardSafely(input, verdict)
        if (cardId == null) Log.w(TAG, "AlertStore did not store card ($verdict)")
        recordStatSafely()
        val posted = alertNotifier.post(cardId ?: UUID.randomUUID().toString(), verdict, input.appPackage)
        if (!posted) Log.w(TAG, "Alert notification skipped ($verdict)")
    }

    private fun addCardSafely(input: MessageInput, verdict: Verdict): String? = try {
        alertStore.add(input, verdict)?.id
    } catch (e: Exception) {
        Log.e(TAG, "AlertStore add failed: ${e::class.java.simpleName}")
        null
    }

    private fun recordStatSafely() = try {
        dailyStats.recordDetection()
    } catch (e: Exception) {
        Log.e(TAG, "DailyStats record failed: ${e::class.java.simpleName}")
    }

    private companion object {
        const val TAG = "ScamGuard"
    }
}
