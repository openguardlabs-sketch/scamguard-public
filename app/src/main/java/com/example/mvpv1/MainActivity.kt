package com.example.mvpv1

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.example.mvpv1.family.FamilyResult
import com.example.mvpv1.settings.AdvancedSettingsScreen
import com.example.mvpv1.settings.SettingsUiState
import com.example.mvpv1.setup.OnboardingGate
import com.example.mvpv1.ui.home.FamilyContactSheet
import com.example.mvpv1.ui.home.HomeAction
import com.example.mvpv1.ui.home.HomeScreen
import com.example.mvpv1.ui.home.HomeUiState
import com.example.mvpv1.ui.home.NoticeTone
import com.example.mvpv1.ui.home.ProtectionVisualState
import com.example.mvpv1.ui.theme.BubbleCream
import com.example.mvpv1.ui.theme.BubbleInkTitle
import com.example.mvpv1.ui.theme.MvpV1Theme

private enum class HomeRoutePage { HOME, SETTINGS }
private enum class HomeFamilyDialog { NONE, SHEET, NUMBER_NOT_SET, APP_UNAVAILABLE }

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
        )
        // Guard SunHitTarget and Advanced Settings against tapjacking overlays.
        window.decorView.filterTouchesWhenObscured = true
        setContent { MvpV1Theme { OnboardingGate { HomeRoute() } } }
    }
}

@Composable
private fun HomeRoute() {
    val ctx = LocalContext.current
    val app = ctx.applicationContext as? ScamGuardApplication
    // Honest default: CHECKING until real listener/status box is wired (never fake ON).
    var status by rememberSaveable { mutableStateOf(ProtectionVisualState.CHECKING) }
    var notice by remember { mutableStateOf<Triple<String, String, NoticeTone>?>(null) }
    // Security: SETTINGS route is strictly in-memory (`remember`, never `rememberSaveable`).
    var page by remember { mutableStateOf(HomeRoutePage.HOME) }
    var familyDialog by remember { mutableStateOf(HomeFamilyDialog.NONE) }
    var settingsVersion by remember { mutableIntStateOf(0) }
    val snack = remember { SnackbarHostState() }
    var taps by rememberSaveable { mutableIntStateOf(0) }
    var pendingTap by remember { mutableStateOf<Pair<Int, HomeAction>?>(null) }

    val closeSettings = {
        app?.adminGate?.lock()
        page = HomeRoutePage.HOME
    }
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) {
        if (page == HomeRoutePage.SETTINGS) closeSettings()
    }
    BackHandler(enabled = page == HomeRoutePage.SETTINGS) { closeSettings() }

    if (page == HomeRoutePage.SETTINGS && app != null) {
        val snapshot = remember(settingsVersion) { readSettingsUiState(app) }
        AdvancedSettingsScreen(
            state = snapshot,
            onSaveFamily = { app.settingsStore.saveFamily(it); settingsVersion++ },
            onSaveDogName = { app.settingsStore.setDogName(it); settingsVersion++ },
            onSaveReminder = { app.settingsStore.setReminderTime(it); settingsVersion++ },
            onSaveSilenceHours = { app.settingsStore.setSilenceWindowHours(it); settingsVersion++ },
            onSaveFontTier = { app.settingsStore.setFontScaleTier(it); settingsVersion++ },
            onClose = closeSettings,
        )
        return
    }

    val titleRes = when (pendingTap?.second) {
        HomeAction.SCAMS -> R.string.rock_scams_title
        HomeAction.STATS -> R.string.rock_stats_title
        else -> 0
    }
    LaunchedEffect(pendingTap) {
        if (pendingTap != null && titleRes != 0) {
            snack.showSnackbar(ctx.getString(R.string.tap_feedback_format, ctx.getString(titleRes)))
        }
    }
    Box(Modifier.fillMaxSize()) {
        HomeScreen(
            state = HomeUiState(
                status = status,
                suspiciousCount = 0,
                noticeTitle = notice?.first,
                noticeBody = notice?.second,
                noticeTone = notice?.third ?: NoticeTone.INFO,
            ),
            onAction = { action ->
                when (action) {
                    HomeAction.DISMISS_NOTICE -> notice = null
                    HomeAction.SETTINGS -> app?.adminGate?.requestAccess { page = HomeRoutePage.SETTINGS }
                    HomeAction.FAMILY -> familyDialog = HomeFamilyDialog.SHEET
                    HomeAction.SCAMS, HomeAction.STATS -> { taps++; pendingTap = taps to action }
                }
            },
        )
        SnackbarHost(
            snack,
            Modifier.align(Alignment.TopCenter).statusBarsPadding().padding(top = 64.dp, start = 18.dp, end = 18.dp),
        ) { data ->
            Snackbar(snackbarData = data, containerColor = BubbleInkTitle, contentColor = BubbleCream, shape = RoundedCornerShape(16.dp))
        }
    }
    HomeFamilyDialogs(
        dialog = familyDialog,
        onCall = {
            familyDialog = HomeFamilyDialog.NONE
            familyDialog = when (app?.familyHelper?.dial(ctx)) {
                FamilyResult.OPENED -> HomeFamilyDialog.NONE
                FamilyResult.NUMBER_NOT_SET -> HomeFamilyDialog.NUMBER_NOT_SET
                else -> HomeFamilyDialog.APP_UNAVAILABLE
            }
        },
        onMessage = {
            familyDialog = HomeFamilyDialog.NONE
            val text = ctx.getString(R.string.family_msg_general)
            familyDialog = when (app?.familyHelper?.message(ctx, text)) {
                FamilyResult.OPENED -> HomeFamilyDialog.NONE
                FamilyResult.NUMBER_NOT_SET -> HomeFamilyDialog.NUMBER_NOT_SET
                else -> HomeFamilyDialog.APP_UNAVAILABLE
            }
        },
        onDismiss = { familyDialog = HomeFamilyDialog.NONE },
    )
}

@Composable
private fun HomeFamilyDialogs(
    dialog: HomeFamilyDialog,
    onCall: () -> Unit,
    onMessage: () -> Unit,
    onDismiss: () -> Unit,
) {
    when (dialog) {
        HomeFamilyDialog.NONE -> Unit
        HomeFamilyDialog.SHEET -> FamilyContactSheet(onCall = onCall, onMessage = onMessage, onDismiss = onDismiss)
        HomeFamilyDialog.NUMBER_NOT_SET -> AlertDialog(
            onDismissRequest = onDismiss,
            title = { Text(stringResource(R.string.family_number_not_set_title)) },
            text = { Text(stringResource(R.string.family_number_not_set_body)) },
            confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.warning_close)) } },
        )
        HomeFamilyDialog.APP_UNAVAILABLE -> AlertDialog(
            onDismissRequest = onDismiss,
            title = { Text(stringResource(R.string.family_app_unavailable_title)) },
            text = { Text(stringResource(R.string.family_app_unavailable_body)) },
            confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.warning_close)) } },
        )
    }
}

private fun readSettingsUiState(app: ScamGuardApplication): SettingsUiState {
    val store = app.settingsStore
    return SettingsUiState(
        family = store.family(),
        numberUpdatedAtEpochMs = store.numberUpdatedAtEpochMs(),
        dogName = store.dogName(),
        reminderTime = store.reminderTime(),
        watchedAppCount = Integer.bitCount(store.watchedSilenceApps()),
        silenceWindowHours = store.silenceWindowHours(),
        fontScaleTier = store.fontScaleTier(),
    )
}
