package com.example.mvpv1

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.os.SystemClock
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.example.mvpv1.alerts.AlertPolicy
import com.example.mvpv1.family.FamilyContact
import com.example.mvpv1.family.FamilyResult
import com.example.mvpv1.reminder.DailyReminderReceiver
import com.example.mvpv1.settings.AdvancedSettingsScreen
import com.example.mvpv1.settings.SettingsUiState
import com.example.mvpv1.setup.OnboardingGate
import com.example.mvpv1.status.ProtectionStatus
import com.example.mvpv1.ui.home.*
import com.example.mvpv1.ui.theme.MvpV1Theme
import com.example.mvpv1.ui.theme.ProtectDialogWindow
import java.time.Instant
import java.time.format.DateTimeFormatter

private enum class HomeRoutePage { HOME, SCAMS, DETAIL, SETTINGS }
private enum class HomeFamilyDialog { NONE, SHEET, NUMBER_NOT_SET, APP_UNAVAILABLE, DIAL_UNAVAILABLE }
private const val HOME_LAUNCH_GUARD_MS = 600L
private val CARD_TIME_FMT: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm")

class MainActivity : ComponentActivity() {
    private var openScamsRequest by mutableIntStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
        )
        // Guard SunHitTarget and Advanced Settings against tapjacking overlays.
        window.decorView.filterTouchesWhenObscured = true
        if (intent?.getBooleanExtra(DailyReminderReceiver.EXTRA_OPEN_SCAMS, false) == true) {
            openScamsRequest++
        }
        setContent {
            MvpV1Theme {
                OnboardingGate { onFontTierChanged ->
                    HomeRoute(openScamsRequest, onFontTierChanged)
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (intent.getBooleanExtra(DailyReminderReceiver.EXTRA_OPEN_SCAMS, false)) {
            openScamsRequest++
        }
    }
}

@Composable
private fun HomeRoute(openScamsRequest: Int, onFontTierChanged: (Int) -> Unit) {
    val ctx = LocalContext.current
    val app = ctx.applicationContext as? ScamGuardApplication
    // Security: SETTINGS route and selectedCardId stay strictly in RAM (`remember`, never `rememberSaveable`).
    var page by remember { mutableStateOf(HomeRoutePage.HOME) }
    var selectedCardId by remember { mutableStateOf<String?>(null) }
    var familyDialog by remember { mutableStateOf(HomeFamilyDialog.NONE) }
    var showStatsDialog by remember { mutableStateOf(false) }
    var refreshTick by remember { mutableIntStateOf(0) }
    var lastLaunchMs by remember { mutableLongStateOf(0L) }

    val lockAndCloseSettings = {
        app?.adminGate?.lock()
        if (page == HomeRoutePage.SETTINGS) page = HomeRoutePage.HOME
    }
    LaunchedEffect(openScamsRequest) {
        if (openScamsRequest > 0) page = HomeRoutePage.SCAMS
    }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        app?.refreshProtectionOutputs()
        refreshTick++
    }
    LifecycleEventEffect(Lifecycle.Event.ON_PAUSE) { lockAndCloseSettings() }
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { lockAndCloseSettings() }
    DisposableEffect(app) { onDispose { app?.adminGate?.lock() } }
    BackHandler(enabled = page != HomeRoutePage.HOME) {
        page = when (page) {
            HomeRoutePage.DETAIL -> { selectedCardId = null; HomeRoutePage.SCAMS }
            HomeRoutePage.SETTINGS -> { app?.adminGate?.lock(); HomeRoutePage.HOME }
            else -> HomeRoutePage.HOME
        }
    }

    val live = remember(refreshTick, page) { readHomeSnapshot(app, ctx) }
    val canLaunch = {
        val now = SystemClock.elapsedRealtime()
        if (now - lastLaunchMs < HOME_LAUNCH_GUARD_MS) false else { lastLaunchMs = now; true }
    }
    val launchCall: () -> Unit = {
        if (canLaunch()) {
            familyDialog = when (app?.familyHelper?.dial(ctx)) {
                FamilyResult.OPENED -> HomeFamilyDialog.NONE
                FamilyResult.NUMBER_NOT_SET -> HomeFamilyDialog.NUMBER_NOT_SET
                else -> HomeFamilyDialog.DIAL_UNAVAILABLE
            }
        }
    }
    val launchMessage: (Int?) -> Unit = { overrideMethod ->
        if (canLaunch()) {
            val text = ctx.getString(R.string.family_msg_general)
            familyDialog = when (app?.familyHelper?.message(ctx, text, methodOverride = overrideMethod)) {
                FamilyResult.OPENED -> HomeFamilyDialog.NONE
                FamilyResult.NUMBER_NOT_SET -> HomeFamilyDialog.NUMBER_NOT_SET
                else -> HomeFamilyDialog.APP_UNAVAILABLE
            }
        }
    }

    when (page) {
        HomeRoutePage.SETTINGS -> if (app != null) {
            AdvancedSettingsScreen(
                state = remember(refreshTick) { readSettingsUiState(app) },
                onSaveFamily = { app.settingsStore.saveFamily(it); refreshTick++ },
                onSaveDogName = { app.settingsStore.setDogName(it); refreshTick++ },
                onSaveReminder = { time ->
                    app.settingsStore.setReminderTime(time)
                    app.reminderScheduler.scheduleNext(time, lastFiredDateIso = app.statusStore.lastReminderDateIso())
                    refreshTick++
                },
                onSaveSilenceHours = { app.settingsStore.setSilenceWindowHours(it); refreshTick++ },
                onSaveFontTier = { tier ->
                    app.settingsStore.setFontScaleTier(tier)
                    onFontTierChanged(tier)
                    refreshTick++
                },
                onClose = { app.adminGate.lock(); page = HomeRoutePage.HOME },
            )
        }
        HomeRoutePage.SCAMS -> ScamLogScreen(
            cards = live.cards,
            todayCount = live.todayCount,
            status = live.status,
            dogName = live.dogName,
            onCheckCard = { id -> selectedCardId = id; page = HomeRoutePage.DETAIL },
            onRemoveCard = { id -> app?.confirmAlertShared(id); refreshTick++ },
            onBack = { page = HomeRoutePage.HOME },
        )
        HomeRoutePage.DETAIL -> {
            val detail = remember(selectedCardId, refreshTick) { readMessageDetail(app, ctx, selectedCardId) }
            MessageDetailScreen(
                detail = detail,
                status = live.status,
                onInformFamily = { familyDialog = HomeFamilyDialog.SHEET },
                onAcknowledge = {
                    // Decision 3: dismiss notification bar only; keep card in RAM until day rollover.
                    selectedCardId?.let { app?.alertNotifier?.cancel(it) }
                    selectedCardId = null
                    page = HomeRoutePage.SCAMS
                },
                onBack = { selectedCardId = null; page = HomeRoutePage.SCAMS },
            )
        }
        HomeRoutePage.HOME -> Box(Modifier.fillMaxSize()) {
            HomeScreen(
                state = HomeUiState(status = live.status, suspiciousCount = live.cards.size, dogName = live.dogName),
                onAction = { action ->
                    when (action) {
                        HomeAction.SCAMS -> { refreshTick++; page = HomeRoutePage.SCAMS }
                        HomeAction.FAMILY -> familyDialog = HomeFamilyDialog.SHEET
                        HomeAction.STATS -> { refreshTick++; showStatsDialog = true }
                        HomeAction.SETTINGS -> app?.adminGate?.requestAccess { page = HomeRoutePage.SETTINGS }
                        HomeAction.DISMISS_NOTICE -> Unit
                    }
                },
            )
        }
    }

    if (showStatsDialog) {
        val statusRes = when (live.status) {
            ProtectionVisualState.ON -> R.string.stats_state_on
            ProtectionVisualState.OFF -> R.string.stats_state_off
            ProtectionVisualState.CHECKING -> R.string.stats_state_checking
        }
        AlertDialog(
            onDismissRequest = { showStatsDialog = false },
            title = { ProtectDialogWindow(); Text(stringResource(R.string.stats_dialog_title)) },
            text = { Text(stringResource(R.string.stats_dialog_body, live.todayCount, live.cards.size, stringResource(statusRes))) },
            confirmButton = {
                TextButton(onClick = { showStatsDialog = false }, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text(stringResource(R.string.warning_close))
                }
            },
        )
    }

    HomeFamilyDialogs(
        dialog = familyDialog,
        showSmsFallback = app?.familyHelper?.preferredMethodId() != FamilyContact.METHOD_SMS,
        onCall = { if (familyDialog == HomeFamilyDialog.SHEET || familyDialog == HomeFamilyDialog.APP_UNAVAILABLE) launchCall() },
        onMessage = { if (familyDialog == HomeFamilyDialog.SHEET) launchMessage(null) },
        onRetrySms = { launchMessage(FamilyContact.METHOD_SMS) },
        onDismiss = { familyDialog = HomeFamilyDialog.NONE },
    )
}

private data class HomeLiveSnapshot(
    val status: ProtectionVisualState,
    val cards: List<LogCardSummary>,
    val todayCount: Int,
    val dogName: String,
)

private fun readHomeSnapshot(app: ScamGuardApplication?, ctx: android.content.Context): HomeLiveSnapshot {
    val defaultDog = ctx.getString(R.string.dog_name)
    if (app == null) return HomeLiveSnapshot(ProtectionVisualState.CHECKING, emptyList(), 0, defaultDog)
    val status = when (app.evaluateProtectionStatus()) {
        ProtectionStatus.ON -> ProtectionVisualState.ON
        ProtectionStatus.OFF -> ProtectionVisualState.OFF
        ProtectionStatus.UNKNOWN -> ProtectionVisualState.CHECKING
    }
    val fallbackApp = ctx.getString(R.string.alert_app_unknown)
    val cards = runCatching {
        app.alertStore.getAll().map { card ->
            val time = Instant.ofEpochMilli(card.timestamp).atZone(app.clock.zone).toLocalTime().format(CARD_TIME_FMT)
            LogCardSummary(
                cardId = card.id,
                appLabel = AlertPolicy.knownAppLabel(card.appPackage) ?: fallbackApp,
                timeLabel = time,
                level = card.level,
            )
        }
    }.getOrDefault(emptyList())
    val todayCount = runCatching { app.dailyStats.todayCount() }.getOrDefault(0)
    val dogName = runCatching { app.settingsStore.dogName() }.getOrNull() ?: defaultDog
    return HomeLiveSnapshot(status, cards, todayCount, dogName)
}

private fun readMessageDetail(app: ScamGuardApplication?, ctx: android.content.Context, cardId: String?): MessageDetailView? {
    if (app == null || cardId == null) return null
    val card = runCatching { app.alertStore.getById(cardId) }.getOrNull() ?: return null
    val time = Instant.ofEpochMilli(card.timestamp).atZone(app.clock.zone).toLocalTime().format(CARD_TIME_FMT)
    val appLabel = AlertPolicy.knownAppLabel(card.appPackage) ?: ctx.getString(R.string.alert_app_unknown)
    return MessageDetailView(card.id, appLabel, time, card.level, card.titleOrSender, card.body)
}

@Composable
private fun HomeFamilyDialogs(
    dialog: HomeFamilyDialog,
    showSmsFallback: Boolean,
    onCall: () -> Unit,
    onMessage: () -> Unit,
    onRetrySms: () -> Unit,
    onDismiss: () -> Unit,
) {
    when (dialog) {
        HomeFamilyDialog.NONE -> Unit
        HomeFamilyDialog.SHEET -> FamilyContactSheet(onCall = onCall, onMessage = onMessage, onDismiss = onDismiss)
        HomeFamilyDialog.NUMBER_NOT_SET -> AlertDialog(
            onDismissRequest = onDismiss,
            title = { ProtectDialogWindow(); Text(stringResource(R.string.family_number_not_set_title)) },
            text = { Text(stringResource(R.string.family_number_not_set_body)) },
            confirmButton = { TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) { Text(stringResource(R.string.warning_close)) } },
        )
        HomeFamilyDialog.DIAL_UNAVAILABLE -> AlertDialog(
            onDismissRequest = onDismiss,
            title = { ProtectDialogWindow(); Text(stringResource(R.string.family_app_unavailable_title)) },
            text = { Text(stringResource(R.string.family_dial_unavailable_body)) },
            confirmButton = { TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) { Text(stringResource(R.string.warning_close)) } },
        )
        HomeFamilyDialog.APP_UNAVAILABLE -> AlertDialog(
            onDismissRequest = onDismiss,
            title = { ProtectDialogWindow(); Text(stringResource(R.string.family_app_unavailable_title)) },
            text = { Text(stringResource(R.string.family_app_unavailable_body)) },
            confirmButton = {
                TextButton(onClick = if (showSmsFallback) onRetrySms else onCall, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text(stringResource(if (showSmsFallback) R.string.family_try_sms else R.string.warning_call_family))
                }
            },
            dismissButton = { TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) { Text(stringResource(R.string.warning_close)) } },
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
