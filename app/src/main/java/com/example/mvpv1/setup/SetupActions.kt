package com.example.mvpv1.setup

import android.Manifest.permission.POST_NOTIFICATIONS
import android.app.Activity
import android.app.NotificationManager
import android.content.ActivityNotFoundException
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.SystemClock
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts.RequestPermission
import androidx.activity.result.contract.ActivityResultContracts.StartActivityForResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.example.mvpv1.R
import com.example.mvpv1.ScamGuardApplication

// POST_NOTIFICATIONS is declared in AndroidManifest.xml (Step 7).
private const val POST_DECLARED = true
private const val LISTENER = "com.example.mvpv1.capture.ScamNotificationListenerService"
private const val LINE_PACKAGE = "jp.naver.line.android"
private const val SMS_BODY = "sms_body"

/** Permission indicators describe Android grants only, never protection status. */
internal class SetupActions(
    val listener: Boolean,
    val posting: Boolean,
    val dial: (String) -> Unit,
    val practice: (Int, String) -> Boolean,
    val consent: () -> Unit,
    val openAppInfo: () -> Unit,
    val pinWidget: () -> Boolean
)

private data class Grants(val listener: Boolean = false, val posting: Boolean = false)

private fun Context.grants(): Grants = try {
    val manager = getSystemService(NotificationManager::class.java)
    Grants(
        manager?.isNotificationListenerAccessGranted(ComponentName(this, LISTENER)) == true,
        checkSelfPermission(POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED &&
            manager?.areNotificationsEnabled() == true
    )
} catch (_: Exception) {
    // An unavailable system service cannot confirm either grant.
    Grants()
}

@Composable
internal fun rememberSetupActions(onError: (Int) -> Unit): SetupActions {
    val context = LocalContext.current
    var grants by remember(context) { mutableStateOf(context.grants()) }
    var launching by remember { mutableStateOf(false) }
    var lastPinMs by remember { mutableLongStateOf(-1_000L) }
    var askedPostOnce by rememberSaveable { mutableStateOf(false) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        grants = context.grants()
        launching = false
    }
    val guardedOpen: (() -> Intent) -> Boolean = { build ->
        if (launching) false else {
            launching = true
            val ok = context.open(build, onError)
            if (!ok) launching = false
            ok
        }
    }
    val post = rememberLauncherForActivityResult(RequestPermission()) { granted ->
        grants = context.grants()
        if (!granted) onError(R.string.setup_no_post)
    }
    val requestOrOpenAppNotifications: () -> Unit = {
        val runtimeGranted = context.checkSelfPermission(POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        if (runtimeGranted || askedPostOnce) {
            guardedOpen { Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName) }
        } else {
            askedPostOnce = true
            launchSafely(onError) { post.launch(POST_NOTIFICATIONS) }
        }
    }
    val access = rememberLauncherForActivityResult(StartActivityForResult()) {
        // Settings result codes do not indicate which toggles changed.
        launching = false
        grants = context.grants()
        if (!POST_DECLARED) return@rememberLauncherForActivityResult onError(R.string.setup_no_post)
        if (grants.listener && !grants.posting) requestOrOpenAppNotifications()
    }
    return SetupActions(
        grants.listener, grants.posting,
        dial = { guardedOpen { Intent(Intent.ACTION_DIAL, Uri.fromParts("tel", it, null)) } },
        practice = { app, phone -> guardedOpen { context.greeting(app, phone) } },
        consent = {
            if (grants.listener && !grants.posting && POST_DECLARED) {
                requestOrOpenAppNotifications()
            } else if (!launching) {
                launching = true
                if (!launchSafely(onError) { access.launch(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)) }) launching = false
            }
        },
        openAppInfo = {
            guardedOpen { Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", context.packageName, null)) }
        },
        pinWidget = {
            val now = SystemClock.elapsedRealtime()
            if (now - lastPinMs < 1_000L) true else {
                lastPinMs = now
                (context.applicationContext as? ScamGuardApplication)?.requestPinShibaWidget() == true
            }
        }
    )
}

// Only the fixed greeting and optional SMS destination leave the app. The user sends manually.
// Avoid Telephony.Sms.getDefaultSmsPackage() without <queries> visibility declaration on API 34+.
private fun Context.greeting(app: Int, phone: String): Intent {
    val sample = getString(R.string.setup_sample)
    return when (app) {
        0 -> Intent(Intent.ACTION_SEND).setPackage(LINE_PACKAGE)
            .setType("text/plain").putExtra(Intent.EXTRA_TEXT, sample)
        else -> Intent(Intent.ACTION_SENDTO, Uri.fromParts("smsto", phone, null))
            .putExtra(SMS_BODY, sample)
    }
}

private fun Context.open(buildIntent: () -> Intent, onError: (Int) -> Unit): Boolean =
    launchSafely(onError) {
        val intent = buildIntent()
        if (this !is Activity) intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        startActivity(intent)
    }

private fun launchSafely(onError: (Int) -> Unit, launch: () -> Unit): Boolean = try {
    launch()
    true
} catch (_: ActivityNotFoundException) {
    onError(R.string.setup_unavailable)
    false
} catch (_: Exception) {
    // OEM policies may block a launch. Exception details can include the phone URI.
    onError(R.string.setup_unavailable)
    false
}
