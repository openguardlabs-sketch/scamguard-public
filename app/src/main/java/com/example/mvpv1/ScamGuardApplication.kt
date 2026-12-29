package com.example.mvpv1

import android.Manifest.permission.POST_NOTIFICATIONS
import android.app.Application
import android.app.NotificationManager
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import android.os.Handler
import android.os.Looper
import android.util.Log
import androidx.compose.runtime.mutableIntStateOf
import com.example.mvpv1.alerts.AlertNotifier
import com.example.mvpv1.alertstore.AlertStore
import com.example.mvpv1.capture.AlertSink
import com.example.mvpv1.capture.CaptureHost
import com.example.mvpv1.capture.ScamNotificationListenerService
import com.example.mvpv1.engine.api.MessageInput
import com.example.mvpv1.engine.api.ScamEngine
import com.example.mvpv1.engine.api.Verdict
import com.example.mvpv1.engine.stub.EngineProvider
import com.example.mvpv1.family.FamilyContact
import com.example.mvpv1.family.FamilyEmergencyHelper
import com.example.mvpv1.reminder.ReminderScheduler
import com.example.mvpv1.settings.SessionAdminGate
import com.example.mvpv1.settings.SettingsKeys
import com.example.mvpv1.settings.SettingsMigration
import com.example.mvpv1.settings.SettingsStore
import com.example.mvpv1.setup.OnboardingStore
import com.example.mvpv1.stats.DailyStats
import com.example.mvpv1.stats.SharedPreferencesStatsStorage
import com.example.mvpv1.status.ProtectionStatus
import com.example.mvpv1.status.SilenceMonitor
import com.example.mvpv1.status.StatusNotifier
import com.example.mvpv1.status.StatusStore
import com.example.mvpv1.widget.ShibaWidgetProvider
import java.time.Clock
import java.time.Instant
import java.time.ZoneId
import java.util.UUID

/** Resolves the device's current zone dynamically so timezone changes apply without restart. */
private class LiveZoneClock : Clock() {
    override fun getZone(): ZoneId = ZoneId.systemDefault()
    override fun withZone(zone: ZoneId): Clock = Clock.system(zone)
    override fun instant(): Instant = Instant.now()
}

/** Sole composition root wiring capture -> engine -> alertstore -> stats -> alerts -> settings/family -> status/reminder/widget. */
class ScamGuardApplication : Application(), CaptureHost {
    internal val clock: Clock = LiveZoneClock()
    private val mainHandler = Handler(Looper.getMainLooper())
    /** Content-free revision counter observed by Home/Log so live updates refresh immediately. */
    internal val stateRevision = mutableIntStateOf(0)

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
    internal lateinit var statusStore: StatusStore
        private set
    internal lateinit var statusNotifier: StatusNotifier
        private set
    internal lateinit var reminderScheduler: ReminderScheduler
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
        statusStore = StatusStore(this, clock)
        statusNotifier = StatusNotifier(this).apply { createChannel() }
        reminderScheduler = ReminderScheduler(this, clock) { dateIso ->
            statusStore.recordScheduledDateIso(dateIso)
        }
        scamEngine = EngineProvider.create()
        alertStore = AlertStore(clock)
        dailyStats = DailyStats(SharedPreferencesStatsStorage(this), clock)
        alertNotifier = AlertNotifier(this, clock).apply { createChannels() }
        alertSink = AlertSink(::handleAlert)
    }

    override fun onListenerConnected() {
        statusStore.markListenerConnected()
        refreshProtectionOutputs()
        bumpRevision()
    }

    override fun onListenerDisconnected() {
        statusStore.markListenerDisconnected()
        statusNotifier.updateProtectionNotice(ProtectionStatus.OFF)
        ShibaWidgetProvider.refreshAll(this, force = true)
        bumpRevision()
    }

    override fun onTargetMessageObserved(appPackage: String) {
        statusStore.recordObserved(appPackage, settingsStore.watchedSilenceApps())
        ShibaWidgetProvider.refreshAll(this)
    }

    /** Reconciles status notice, home widget, and pending reminder (returns computed status to avoid duplicate IPC). */
    internal fun refreshProtectionOutputs(): ProtectionStatus {
        val status = evaluateProtectionStatus()
        statusNotifier.updateProtectionNotice(status)
        reminderScheduler.ensureScheduled(
            targetTime = settingsStore.reminderTime(),
            lastFiredDateIso = statusStore.lastReminderDateIso(),
            lastScheduledDateIso = statusStore.lastScheduledDateIso(),
        )
        ShibaWidgetProvider.refreshAll(this, statusOverride = status)
        return status
    }

    private fun bumpRevision() {
        mainHandler.post { stateRevision.intValue++ }
    }

    internal fun evaluateProtectionStatus(): ProtectionStatus = try {
        val nm = getSystemService(NotificationManager::class.java)
        val listenerAccess = nm?.isNotificationListenerAccessGranted(
            ComponentName(this, ScamNotificationListenerService::class.java),
        ) == true
        val postGranted = checkSelfPermission(POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED &&
            nm?.areNotificationsEnabled() == true &&
            alertNotifier.hasActiveWarningChannel()
        statusStore.ensureSupportedMaskAnchored()
        val silence = SilenceMonitor.evaluate(
            watchedMask = settingsStore.watchedSilenceApps(),
            windowHours = settingsStore.silenceWindowHours(),
            nowEpochMs = clock.millis(),
            trackingStartedEpochMs = statusStore.trackingStartedEpochMs(),
            lastSeenByBit = statusStore.lastSeenByBit(),
            alreadyNudgedBits = statusStore.nudgedBits(),
            bitAnchors = statusStore.trackingAnchorsByBit(),
        )
        statusStore.evaluateProtection(listenerAccess, postGranted, allWatchedSilent = silence.allWatchedSilent)
    } catch (e: Exception) {
        Log.e(TAG, "Status check failed: ${e::class.java.simpleName}")
        ProtectionStatus.UNKNOWN
    }

    internal fun evaluateCurrentProtectionOn(): Boolean = evaluateProtectionStatus() == ProtectionStatus.ON

    /** Requests pinning the Home widget without exposing `ShibaWidgetProvider` directly to `setup/`. */
    internal fun requestPinShibaWidget(): Boolean = try {
        val manager = AppWidgetManager.getInstance(this)
        if (!manager.isRequestPinAppWidgetSupported) false
        else manager.requestPinAppWidget(ComponentName(this, ShibaWidgetProvider::class.java), null, null)
    } catch (e: Exception) {
        Log.w(TAG, "Widget pin failed: ${e::class.java.simpleName}")
        false
    }

    /** Removes the exact shared card from RAM and cancels its notification; never decrements daily stats. */
    internal fun confirmAlertShared(cardId: String) {
        try {
            alertStore.remove(cardId)
            alertNotifier.cancel(cardId)
            bumpRevision()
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
        bumpRevision()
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
