package com.example.mvpv1.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.util.Log
import android.widget.RemoteViews
import com.example.mvpv1.MainActivity
import com.example.mvpv1.R
import com.example.mvpv1.ScamGuardApplication
import com.example.mvpv1.status.ProtectionStatus
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.concurrent.atomic.AtomicReference

/**
 * Calm home widget using `RemoteViews` + still dog images + one status line only.
 * Reads status/timestamps only; zero polling (`updatePeriodMillis="0"`); throttled batch updates.
 */
class ShibaWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        try {
            val (views, key) = buildViews(context)
            lastRenderedKey.set(key)
            appWidgetManager.updateAppWidget(appWidgetIds, views)
        } catch (e: Exception) {
            Log.e(TAG, "Widget update failed: ${e::class.java.simpleName}")
        }
    }

    internal companion object {
        private const val TAG = "ScamGuard"
        private val TIME_FMT = DateTimeFormatter.ofPattern("HH:mm")
        private val DATE_TIME_FMT = DateTimeFormatter.ofPattern("M/d HH:mm")
        private val lastRenderedKey = AtomicReference<String?>(null)

        fun refreshAll(context: Context, force: Boolean = false, statusOverride: ProtectionStatus? = null) {
            try {
                val appContext = context.applicationContext
                val mgr = AppWidgetManager.getInstance(appContext)
                val ids = mgr.getAppWidgetIds(ComponentName(appContext, ShibaWidgetProvider::class.java))
                if (ids.isEmpty()) return
                val (views, key) = buildViews(appContext, statusOverride)
                if (!force && lastRenderedKey.get() == key) return
                lastRenderedKey.set(key)
                mgr.updateAppWidget(ids, views)
            } catch (e: Exception) {
                Log.e(TAG, "Widget refresh failed: ${e::class.java.simpleName}")
            }
        }

        internal fun formatLastChecked(
            lastCheckedMs: Long,
            nowMs: Long,
            zone: ZoneId,
            todayLabel: (String) -> String,
            dateLabel: (String) -> String,
        ): String {
            val checked = Instant.ofEpochMilli(lastCheckedMs).atZone(zone)
            val today = Instant.ofEpochMilli(nowMs).atZone(zone).toLocalDate()
            return if (checked.toLocalDate() == today) {
                todayLabel(checked.toLocalTime().format(TIME_FMT))
            } else {
                dateLabel(checked.format(DATE_TIME_FMT))
            }
        }

        private fun buildViews(context: Context, statusOverride: ProtectionStatus? = null): Pair<RemoteViews, String> {
            val app = context.applicationContext as? ScamGuardApplication
            val status = statusOverride ?: app?.evaluateProtectionStatus() ?: ProtectionStatus.UNKNOWN
            val lastCheckedMs = app?.statusStore?.lastCheckedEpochMs()
            val label = when (status) {
                ProtectionStatus.OFF -> context.getString(R.string.widget_status_off)
                ProtectionStatus.UNKNOWN -> context.getString(R.string.widget_status_checking)
                ProtectionStatus.ON -> if (lastCheckedMs != null) {
                    formatLastChecked(
                        lastCheckedMs = lastCheckedMs,
                        nowMs = app.clock.millis(),
                        zone = app.clock.zone,
                        todayLabel = { context.getString(R.string.widget_last_checked, it) },
                        dateLabel = { context.getString(R.string.widget_last_checked_date, it) },
                    )
                } else {
                    context.getString(R.string.widget_status_checking)
                }
            }
            val isOn = status == ProtectionStatus.ON
            val tapIntent = Intent(context, MainActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            val pending = PendingIntent.getActivity(context, 0, tapIntent, PendingIntent.FLAG_IMMUTABLE)
            val views = RemoteViews(context.packageName, R.layout.widget_shiba).apply {
                setImageViewResource(R.id.widget_shiba_image, if (isOn) R.drawable.shiba_walk_00 else R.drawable.shiba_rest)
                setContentDescription(
                    R.id.widget_shiba_image,
                    context.getString(if (isOn) R.string.shiba_cd_walking else R.string.shiba_cd_resting),
                )
                setTextViewText(R.id.widget_status_text, label)
                setOnClickPendingIntent(R.id.widget_root, pending)
            }
            return views to "${status.name}|$label"
        }
    }
}
