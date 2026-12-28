package com.example.mvpv1

import android.app.Application
import android.content.Context
import android.util.Log
import com.example.mvpv1.alerts.AlertNotifier
import com.example.mvpv1.alertstore.AlertStore
import com.example.mvpv1.capture.AlertSink
import com.example.mvpv1.capture.CaptureHost
import com.example.mvpv1.engine.api.MessageInput
import com.example.mvpv1.engine.api.ScamEngine
import com.example.mvpv1.engine.api.Verdict
import com.example.mvpv1.engine.stub.EngineProvider
import com.example.mvpv1.family.FamilyContact
import com.example.mvpv1.family.FamilyEmergencyHelper
import com.example.mvpv1.settings.SessionAdminGate
import com.example.mvpv1.settings.SettingsKeys
import com.example.mvpv1.settings.SettingsMigration
import com.example.mvpv1.settings.SettingsStore
import com.example.mvpv1.setup.OnboardingStore
import com.example.mvpv1.stats.DailyStats
import com.example.mvpv1.stats.SharedPreferencesStatsStorage
import java.time.Clock
import java.util.UUID

/** Sole composition root wiring capture -> engine -> alertstore -> stats -> alerts -> settings/family. */
class ScamGuardApplication : Application(), CaptureHost {
    private val clock: Clock = Clock.systemDefaultZone()

    internal lateinit var alertStore: AlertStore
        private set
    internal lateinit var alertNotifier: AlertNotifier
        private set
    internal lateinit var dailyStats: DailyStats
        private set
    internal lateinit var settingsStore: SettingsStore
        private set
    internal lateinit var adminGate: SessionAdminGate
        private set
    internal lateinit var familyHelper: FamilyEmergencyHelper
        private set

    override lateinit var scamEngine: ScamEngine
        private set
    override lateinit var alertSink: AlertSink
        private set

    override fun onCreate() {
        super.onCreate()
        val settingsPrefs = getSharedPreferences(SettingsKeys.PREFS_NAME, Context.MODE_PRIVATE)
        val legacyPrefs = getSharedPreferences(OnboardingStore.FILE, Context.MODE_PRIVATE)
        try {
            SettingsMigration.migrateIfNeeded(settingsPrefs, legacyPrefs)
        } catch (e: Exception) {
            Log.e(TAG, "Settings migration failed: ${e::class.java.simpleName}")
        }
        settingsStore = SettingsStore(settingsPrefs, clock = clock)
        adminGate = SessionAdminGate()
        familyHelper = FamilyEmergencyHelper {
            val fam = settingsStore.family()
            FamilyContact(phone = fam.phone, preferredMethodId = fam.preferredApp.storedId)
        }
        scamEngine = EngineProvider.create()
        alertStore = AlertStore(clock)
        dailyStats = DailyStats(SharedPreferencesStatsStorage(this), clock)
        alertNotifier = AlertNotifier(this, clock).apply { createChannels() }
        alertSink = AlertSink(::handleAlert)
    }

    /** Removes the exact shared card from RAM and cancels its notification; never decrements daily stats. */
    internal fun confirmAlertShared(cardId: String) {
        try {
            alertStore.remove(cardId)
            alertNotifier.cancel(cardId)
        } catch (e: Exception) {
            Log.e(TAG, "Alert share cleanup failed: ${e::class.java.simpleName}")
        }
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
