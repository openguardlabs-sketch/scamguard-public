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
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/**
 * Calm home widget using `RemoteViews` + still dog images + one status line only.
 * Reads timestamps/status only; zero polling (`updatePeriodMillis="0"`).
 */
class ShibaWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        try {
            val views = buildViews(context)
            appWidgetIds.forEach { id -> appWidgetManager.updateAppWidget(id, views) }
        } catch (e: Exception) {
            Log.e(TAG, "Widget update failed: ${e::class.java.simpleName}")
        }
    }

    internal companion object {
        private const val TAG = "ScamGuard"
        private val TIME_FMT = DateTimeFormatter.ofPattern("HH:mm")

        fun refreshAll(context: Context) {
            try {
                val appContext = context.applicationContext
                val mgr = AppWidgetManager.getInstance(appContext)
                val ids = mgr.getAppWidgetIds(ComponentName(appContext, ShibaWidgetProvider::class.java))
                if (ids.isEmpty()) return
                val views = buildViews(appContext)
                ids.forEach { id -> mgr.updateAppWidget(id, views) }
            } catch (e: Exception) {
                Log.e(TAG, "Widget refresh failed: ${e::class.java.simpleName}")
            }
        }

        private fun buildViews(context: Context): RemoteViews {
            val app = context.applicationContext as? ScamGuardApplication
            val isOn = app?.evaluateCurrentProtectionOn() == true
            val lastCheckedMs = app?.statusStore?.lastCheckedEpochMs()
            val label = when {
                !isOn -> context.getString(R.string.widget_status_off)
                lastCheckedMs != null -> {
                    val time = Instant.ofEpochMilli(lastCheckedMs).atZone(ZoneId.systemDefault()).toLocalTime().format(TIME_FMT)
                    context.getString(R.string.widget_last_checked, time)
                }
                else -> context.getString(R.string.widget_status_checking)
            }
            val tapIntent = Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            val pending = PendingIntent.getActivity(context, 0, tapIntent, PendingIntent.FLAG_IMMUTABLE)
            return RemoteViews(context.packageName, R.layout.widget_shiba).apply {
                setImageViewResource(R.id.widget_shiba_image, if (isOn) R.drawable.shiba_walk_00 else R.drawable.shiba_rest)
                setTextViewText(R.id.widget_status_text, label)
                setOnClickPendingIntent(R.id.widget_root, pending)
            }
        }
    }
}
