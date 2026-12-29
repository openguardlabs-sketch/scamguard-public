package com.example.mvpv1.alerts

import android.Manifest.permission.POST_NOTIFICATIONS
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.util.Log
import com.example.mvpv1.R
import com.example.mvpv1.engine.api.Verdict
import java.time.Clock
import java.util.concurrent.atomic.AtomicInteger

private const val COLOR_DANGEROUS_ARGB = 0xFF893929.toInt()
private const val COLOR_SUSPICIOUS_ARGB = 0xFF704600.toInt()

/** Posts private, local-only scam warning notifications using card UUIDs only (never message text). */
internal class AlertNotifier(
    context: Context,
    private val clock: Clock = Clock.systemDefaultZone()
) {
    private val appContext = context.applicationContext
    private val manager: NotificationManager? = appContext.getSystemService(NotificationManager::class.java)
    private val sequence = AtomicInteger(AlertPolicy.MIN_ALERT_ID - 1)
    private val lock = Any()
    private val activeIdsByTag = mutableMapOf<String, Int>()
    private val pendingPosts = mutableMapOf<String, AlertPolicy.ActiveAlert>()
    private val pendingCancels = mutableSetOf<String>()

    fun createChannels() {
        val nm = manager ?: return
        try {
            val dangerous = NotificationChannel(
                AlertPolicy.CHANNEL_DANGEROUS_ID,
                appContext.getString(R.string.channel_dangerous_name),
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = appContext.getString(R.string.channel_dangerous_description)
                enableVibration(true)
                setShowBadge(false)
                lockscreenVisibility = Notification.VISIBILITY_PRIVATE
            }
            val suspicious = NotificationChannel(
                AlertPolicy.CHANNEL_SUSPICIOUS_ID,
                appContext.getString(R.string.channel_suspicious_name),
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = appContext.getString(R.string.channel_suspicious_description)
                setSound(null, null)
                enableVibration(false)
                setShowBadge(false)
                lockscreenVisibility = Notification.VISIBILITY_PRIVATE
            }
            nm.createNotificationChannels(listOf(dangerous, suspicious))
        } catch (e: Exception) {
            Log.e(TAG, "Channel init failed: ${e::class.java.simpleName}")
        }
    }

    fun post(cardId: String, level: Verdict, appPackage: String? = null): Boolean {
        val channelId = AlertPolicy.channelIdFor(level) ?: return false
        val safeCardId = AlertPolicy.validCardId(cardId) ?: return false
        val nm = manager ?: return false
        return try {
            if (!canPost(nm, channelId)) return false
            tryPostLocked(nm, safeCardId, level, channelId, appPackage)
        } catch (e: Exception) {
            Log.e(TAG, "Alert post failed ($level): ${e::class.java.simpleName}")
            false
        }
    }

    fun cancel(cardId: String) {
        val safeCardId = AlertPolicy.validCardId(cardId) ?: return
        val nm = manager ?: return
        try {
            cancelLocked(nm, safeCardId)
        } catch (e: Exception) {
            Log.e(TAG, "Alert cancel failed: ${e::class.java.simpleName}")
        }
    }

    /** True if at least one scam warning channel (dangerous or suspicious) is not blocked by the user. */
    fun hasActiveWarningChannel(): Boolean {
        val nm = manager ?: return false
        return canPost(nm, AlertPolicy.CHANNEL_DANGEROUS_ID) || canPost(nm, AlertPolicy.CHANNEL_SUSPICIOUS_ID)
    }

    private fun tryPostLocked(
        nm: NotificationManager,
        cardId: String,
        level: Verdict,
        channelId: String,
        appPackage: String?
    ): Boolean = synchronized(lock) {
        val active = reconciledAlerts(nm)
        if (AlertPolicy.shouldSkipIncoming(active, level)) return false
        val id = sequence.updateAndGet(AlertPolicy::nextAlertId)
        // Build replacement before evicting so a builder failure never deletes an existing warning.
        val notification = buildNotification(cardId, level, channelId, id, appPackage)
        val victims = AlertPolicy.evictionTargets(active, level)
        nm.notify(cardId, id, notification)
        val now = clock.millis()
        pendingCancels.remove(cardId)
        pendingPosts[cardId] = AlertPolicy.ActiveAlert(cardId, id, channelId, now)
        activeIdsByTag[cardId] = id
        evictAll(nm, victims)
        true
    }

    private fun cancelLocked(nm: NotificationManager, cardId: String) = synchronized(lock) {
        val trackedId = activeIdsByTag.remove(cardId)
        pendingPosts.remove(cardId)
        pendingCancels.add(cardId)
        if (trackedId != null) {
            nm.cancel(cardId, trackedId)
            return@synchronized
        }
        nm.activeNotifications.filter { it.tag == cardId }.forEach { nm.cancel(it.tag, it.id) }
    }

    private fun evictAll(nm: NotificationManager, victims: List<AlertPolicy.ActiveAlert>) {
        victims.forEach { victim ->
            pendingPosts.remove(victim.tag)
            pendingCancels.add(victim.tag)
            activeIdsByTag.remove(victim.tag)
            nm.cancel(victim.tag, victim.id)
        }
    }

    private fun canPost(nm: NotificationManager, channelId: String): Boolean {
        if (appContext.checkSelfPermission(POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) return false
        if (!nm.areNotificationsEnabled()) return false
        val channel = nm.getNotificationChannel(channelId) ?: run {
            createChannels()
            nm.getNotificationChannel(channelId)
        } ?: return false
        return channel.importance != NotificationManager.IMPORTANCE_NONE
    }

    private fun reconciledAlerts(nm: NotificationManager): List<AlertPolicy.ActiveAlert> {
        val snapshot = nm.activeNotifications
            .filter { it.tag != null && isScamChannel(it.notification.channelId) }
            .map { AlertPolicy.ActiveAlert(it.tag, it.id, it.notification.channelId, it.postTime) }
        val snapshotTags = snapshot.map { it.tag }.toSet()
        pendingPosts.keys.removeAll(snapshotTags)
        pendingCancels.retainAll(snapshotTags)
        val reconciled = AlertPolicy.reconcileActive(snapshot, pendingPosts, pendingCancels)
        activeIdsByTag.keys.retainAll(reconciled.map { it.tag }.toSet())
        return reconciled
    }

    private fun isScamChannel(channelId: String?): Boolean =
        channelId == AlertPolicy.CHANNEL_DANGEROUS_ID || channelId == AlertPolicy.CHANNEL_SUSPICIOUS_ID

    private fun buildNotification(
        cardId: String,
        level: Verdict,
        channelId: String,
        notificationId: Int,
        appPackage: String?
    ): Notification {
        val tapIntent = Intent(appContext, ScamWarningActivity::class.java)
            .setIdentifier(cardId)
            .putExtra(AlertPolicy.EXTRA_CARD_ID, cardId)
            .putExtra(AlertPolicy.EXTRA_VERDICT, level.name)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        val pendingIntent = PendingIntent.getActivity(appContext, notificationId, tapIntent, PendingIntent.FLAG_IMMUTABLE)
        val publicVersion = Notification.Builder(appContext, channelId)
            .setSmallIcon(R.drawable.ic_notification_guard)
            .setContentTitle(appContext.getString(R.string.alert_generic_title))
            .setContentText(appContext.getString(R.string.alert_public_body))
            .setVisibility(Notification.VISIBILITY_PUBLIC)
            .setLocalOnly(true)
            .build()
        val appLabel = AlertPolicy.knownAppLabel(appPackage) ?: appContext.getString(R.string.alert_app_unknown)
        val isDangerous = level == Verdict.DANGEROUS
        val title = appContext.getString(if (isDangerous) R.string.alert_dangerous_title else R.string.alert_suspicious_title, appLabel)
        val body = appContext.getString(if (isDangerous) R.string.warning_dangerous_body else R.string.warning_suspicious_body)
        return Notification.Builder(appContext, channelId)
            .setSmallIcon(R.drawable.ic_notification_guard)
            .setColor(if (isDangerous) COLOR_DANGEROUS_ARGB else COLOR_SUSPICIOUS_ARGB)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(Notification.BigTextStyle().bigText(body))
            .setWhen(clock.millis())
            .setShowWhen(true)
            .setContentIntent(pendingIntent)
            .setPublicVersion(publicVersion)
            .setVisibility(Notification.VISIBILITY_PRIVATE)
            .setLocalOnly(true)
            .setAutoCancel(false)
            .build()
    }

    private companion object {
        const val TAG = "ScamGuard"
    }
}
