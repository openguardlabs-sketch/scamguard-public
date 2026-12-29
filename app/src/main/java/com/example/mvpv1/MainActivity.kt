package com.example.mvpv1

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.os.SystemClock
import android.util.Log
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
import com.example.mvpv1.alerts.FailedFamilyAction
import com.example.mvpv1.alerts.FamilyActionDialog
import com.example.mvpv1.alerts.FamilyDialog
import com.example.mvpv1.engine.api.Verdict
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
import kotlinx.coroutines.delay
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter

private enum class HomeRoutePage { HOME, SCAMS, DETAIL, SETTINGS }
private enum class HomeFamilyDialog { NONE, SHEET, NUMBER_NOT_SET, APP_UNAVAILABLE, DIAL_UNAVAILABLE }
private const val HOME_LAUNCH_GUARD_MS = 600L
private const val TAG = "ScamGuard"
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
        consumeOpenScamsExtra(intent)
        setContent {
            MvpV1Theme {
                OnboardingGate { onFontTierChanged ->
                    HomeRoute(openScamsRequest, { openScamsRequest = 0 }, onFontTierChanged)
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        consumeOpenScamsExtra(intent)
    }

    private fun consumeOpenScamsExtra(incoming: Intent?) {
        if (incoming?.getBooleanExtra(DailyReminderReceiver.EXTRA_OPEN_SCAMS, false) == true) {
            incoming.removeExtra(DailyReminderReceiver.EXTRA_OPEN_SCAMS)
            openScamsRequest++
        }
    }
}

@Composable
private fun HomeRoute(openScamsRequest: Int, onConsumedScamsRequest: () -> Unit, onFontTierChanged: (Int) -> Unit) {
    val ctx = LocalContext.current
    val app = ctx.applicationContext as? ScamGuardApplication
    val liveRevision = app?.stateRevision?.intValue ?: 0
    // Security: SETTINGS route and selectedCardId stay strictly in RAM (`remember`, never `rememberSaveable`).
    var page by remember { mutableStateOf(HomeRoutePage.HOME) }
    var activeCardId by remember { mutableStateOf<String?>(null) }
    var selectedCardId by remember { mutableStateOf<String?>(null) }
    var familyDialog by remember { mutableStateOf(HomeFamilyDialog.NONE) }
    var showStatsDialog by remember { mutableStateOf(false) }
    var localTick by remember { mutableIntStateOf(0) }
    var cachedStatus by remember { mutableStateOf<ProtectionStatus?>(null) }
    var lastLaunchMs by remember { mutableLongStateOf(0L) }
    // Detail verdict-specific sharing state (metadata-only draft, exact pending UUID).
    var detailDialog by remember { mutableStateOf(FamilyDialog.NONE) }
    var detailFailedAction by remember { mutableStateOf(FailedFamilyAction.NONE) }
    var detailDraft by remember { mutableStateOf("") }
    var detailPendingCardId by remember { mutableStateOf<String?>(null) }
    var detailAwaitingReturn by remember { mutableStateOf(false) }
    var detailMethodId by remember { mutableIntStateOf(FamilyContact.METHOD_LINE) }

    val lockAndCloseSettings = {
        app?.adminGate?.lock()
        if (page == HomeRoutePage.SETTINGS) page = HomeRoutePage.HOME
    }
    LaunchedEffect(openScamsRequest) {
        if (openScamsRequest > 0) {
            app?.adminGate?.lock()
            selectedCardId = null
            showStatsDialog = false
            familyDialog = HomeFamilyDialog.NONE
            page = HomeRoutePage.SCAMS
            onConsumedScamsRequest()
        }
    }
    // Midnight refresh invalidates any raw message detail held in RAM past day rollover.
    LaunchedEffect(app, localTick) {
        val zone = app?.clock?.zone ?: return@LaunchedEffect
        val now = ZonedDateTime.now(app.clock)
        val nextMidnight = LocalDate.now(app.clock).plusDays(1).atStartOfDay(zone)
        val waitMs = Duration.between(now, nextMidnight).toMillis().coerceAtLeast(1_000L) + 250L
        delay(waitMs)
        selectedCardId = null
        localTick++
    }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        cachedStatus = app?.refreshProtectionOutputs()
        if (detailAwaitingReturn) {
            detailAwaitingReturn = false
            val targetId = detailPendingCardId
            val stillPresent = targetId != null && app?.alertStore?.getById(targetId) != null
            if (stillPresent) detailDialog = FamilyDialog.CONFIRM_SENT else {
                detailPendingCardId = null
                detailDraft = ""
            }
        }
        localTick++
    }
    LifecycleEventEffect(Lifecycle.Event.ON_PAUSE) { lockAndCloseSettings() }
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) {
        lockAndCloseSettings()
        if (!detailAwaitingReturn && detailDialog != FamilyDialog.CONFIRM_SENT) {
            selectedCardId = null
            if (page == HomeRoutePage.DETAIL) page = HomeRoutePage.SCAMS
        }
    }
    DisposableEffect(app) { onDispose { app?.adminGate?.lock() } }
    BackHandler(enabled = page != HomeRoutePage.HOME) {
        page = when (page) {
            HomeRoutePage.DETAIL -> { selectedCardId = null; HomeRoutePage.SCAMS }
            HomeRoutePage.SETTINGS -> { app?.adminGate?.lock(); HomeRoutePage.HOME }
            else -> HomeRoutePage.HOME
        }
    }

    val live = remember(liveRevision, localTick, cachedStatus) { readHomeSnapshot(app, ctx, cachedStatus) }
    val canAct = {
        val now = SystemClock.elapsedRealtime()
        if (now - lastLaunchMs < HOME_LAUNCH_GUARD_MS) false else { lastLaunchMs = now; true }
    }
    val launchCall: () -> Unit = {
        if (canAct()) {
            familyDialog = when (app?.familyHelper?.dial(ctx)) {
                FamilyResult.OPENED -> HomeFamilyDialog.NONE
                FamilyResult.NUMBER_NOT_SET -> HomeFamilyDialog.NUMBER_NOT_SET
                else -> HomeFamilyDialog.DIAL_UNAVAILABLE
            }
        }
    }
    val launchGenericMessage: (Int?) -> Unit = { overrideMethod ->
        if (canAct()) {
            val text = ctx.getString(R.string.family_msg_general)
            familyDialog = when (app?.familyHelper?.message(ctx, text, methodOverride = overrideMethod)) {
                FamilyResult.OPENED -> HomeFamilyDialog.NONE
                FamilyResult.NUMBER_NOT_SET -> HomeFamilyDialog.NUMBER_NOT_SET
                else -> HomeFamilyDialog.APP_UNAVAILABLE
            }
        }
    }
    val launchDetailMessage: (Int?) -> Unit = { overrideMethod ->
        val helper = app?.familyHelper
        if (helper != null && canAct()) {
            val chosen = overrideMethod ?: helper.preferredMethodId()
            detailMethodId = chosen
            detailDialog = FamilyDialog.NONE
            when (helper.message(ctx, detailDraft, methodOverride = chosen)) {
                FamilyResult.OPENED -> detailAwaitingReturn = detailPendingCardId != null
                FamilyResult.NUMBER_NOT_SET -> { detailPendingCardId = null; detailDraft = ""; detailDialog = FamilyDialog.NUMBER_NOT_SET }
                else -> { detailFailedAction = FailedFamilyAction.MESSAGE; detailDialog = FamilyDialog.APP_UNAVAILABLE }
            }
        }
    }

    when (page) {
        HomeRoutePage.SETTINGS -> if (app != null) {
            AdvancedSettingsScreen(
                state = remember(localTick, liveRevision) { readSettingsUiState(app) },
                onSaveFamily = { app.settingsStore.saveFamily(it); localTick++ },
                onSaveDogName = { app.settingsStore.setDogName(it); localTick++ },
                onSaveReminder = { time ->
                    app.settingsStore.setReminderTime(time)
                    app.reminderScheduler.scheduleNext(time, lastFiredDateIso = app.statusStore.lastReminderDateIso())
                    localTick++
                },
                onSaveSilenceHours = { app.settingsStore.setSilenceWindowHours(it); localTick++ },
                onSaveFontTier = { tier ->
                    app.settingsStore.setFontScaleTier(tier)
                    onFontTierChanged(tier)
                    localTick++
                },
                onClose = { app.adminGate.lock(); page = HomeRoutePage.HOME },
            )
        }
        HomeRoutePage.SCAMS -> ScamLogScreen(
            cards = live.cards,
            todayCount = live.todayCount,
            status = live.status,
            dogName = live.dogName,
            activeCardId = activeCardId,
            unavailable = live.unavailable,
            onSelectActiveCard = { activeCardId = it },
            onCheckCard = { id ->
                // Apply FLAG_SECURE synchronously before composing Detail to eliminate frame-0 race.
                (ctx as? Activity)?.window?.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
                activeCardId = id
                selectedCardId = id
                page = HomeRoutePage.DETAIL
            },
            onRemoveCard = { id ->
                if (canAct()) {
                    app?.confirmAlertShared(id)
                    localTick++
                }
            },
            onBack = { page = HomeRoutePage.HOME },
        )
        HomeRoutePage.DETAIL -> {
            val detail = remember(selectedCardId, liveRevision, localTick) { readMessageDetail(app, ctx, selectedCardId) }
            MessageDetailScreen(
                detail = detail,
                status = live.status,
                onInformFamily = {
                    val helper = app?.familyHelper
                    if (helper == null || !helper.hasNumber()) {
                        detailDialog = FamilyDialog.NUMBER_NOT_SET
                    } else {
                        detailMethodId = helper.preferredMethodId()
                        detailPendingCardId = selectedCardId
                        detailDraft = buildDetailMetadataDraft(ctx, detail)
                        detailDialog = FamilyDialog.REVIEW_MESSAGE
                    }
                },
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
                        HomeAction.SCAMS -> { localTick++; page = HomeRoutePage.SCAMS }
                        HomeAction.FAMILY -> familyDialog = HomeFamilyDialog.SHEET
                        HomeAction.STATS -> { localTick++; showStatsDialog = true }
                        HomeAction.SETTINGS -> app?.adminGate?.requestAccess { page = HomeRoutePage.SETTINGS }
                        HomeAction.DISMISS_NOTICE -> Unit
                    }
                },
            )
        }
    }

    if (showStatsDialog) {
        StatsDialog(live) { showStatsDialog = false }
    }

    FamilyActionDialog(
        dialog = detailDialog,
        methodId = detailMethodId,
        failedAction = detailFailedAction,
        draftPreview = detailDraft,
        confirmAppLabel = live.cards.firstOrNull { it.cardId == detailPendingCardId }?.appLabel,
        onConfirmShare = { launchDetailMessage(null) },
        onRetrySms = { launchDetailMessage(FamilyContact.METHOD_SMS) },
        onCallInstead = {
            detailDialog = FamilyDialog.NONE
            detailFailedAction = FailedFamilyAction.NONE
            launchCall()
        },
        onConfirmSentYes = {
            val targetId = detailPendingCardId
            detailPendingCardId = null
            detailDraft = ""
            detailDialog = FamilyDialog.NONE
            if (targetId != null) app?.confirmAlertShared(targetId)
            if (targetId == selectedCardId) {
                selectedCardId = null
                page = HomeRoutePage.SCAMS
            }
        },
        onConfirmSentNo = {
            detailPendingCardId = null
            detailDraft = ""
            detailDialog = FamilyDialog.NONE
        },
        onDismiss = {
            if (detailDialog == FamilyDialog.REVIEW_MESSAGE || detailDialog == FamilyDialog.APP_UNAVAILABLE) {
                detailPendingCardId = null
                detailDraft = ""
            }
            detailFailedAction = FailedFamilyAction.NONE
            detailDialog = FamilyDialog.NONE
        },
    )

    HomeFamilyDialogs(
        dialog = familyDialog,
        showSmsFallback = app?.familyHelper?.preferredMethodId() != FamilyContact.METHOD_SMS,
        onCall = { if (familyDialog == HomeFamilyDialog.SHEET || familyDialog == HomeFamilyDialog.APP_UNAVAILABLE) launchCall() },
        onMessage = { if (familyDialog == HomeFamilyDialog.SHEET) launchGenericMessage(null) },
        onRetrySms = { launchGenericMessage(FamilyContact.METHOD_SMS) },
        onDismiss = { familyDialog = HomeFamilyDialog.NONE },
    )
}

private data class HomeLiveSnapshot(
    val status: ProtectionVisualState,
    val cards: List<LogCardSummary>,
    val todayCount: Int,
    val dogName: String,
    val unavailable: Boolean = false,
)

private fun readHomeSnapshot(app: ScamGuardApplication?, ctx: Context, cached: ProtectionStatus?): HomeLiveSnapshot {
    val defaultDog = ctx.getString(R.string.dog_name)
    if (app == null) return HomeLiveSnapshot(ProtectionVisualState.CHECKING, emptyList(), 0, defaultDog, unavailable = true)
    return try {
        val rawStatus = cached ?: app.evaluateProtectionStatus()
        val status = when (rawStatus) {
            ProtectionStatus.ON -> ProtectionVisualState.ON
            ProtectionStatus.OFF -> ProtectionVisualState.OFF
            ProtectionStatus.UNKNOWN -> ProtectionVisualState.CHECKING
        }
        val fallbackApp = ctx.getString(R.string.alert_app_unknown)
        val cards = app.alertStore.getAll().map { card ->
            val time = Instant.ofEpochMilli(card.timestamp).atZone(app.clock.zone).toLocalTime().format(CARD_TIME_FMT)
            LogCardSummary(card.id, AlertPolicy.knownAppLabel(card.appPackage) ?: fallbackApp, time, card.level)
        }
        val todayCount = app.dailyStats.todayCount()
        val dogName = app.settingsStore.dogName() ?: defaultDog
        HomeLiveSnapshot(status, cards, todayCount, dogName)
    } catch (e: Exception) {
        Log.e(TAG, "Home snapshot read failed: ${e::class.java.simpleName}")
        HomeLiveSnapshot(ProtectionVisualState.CHECKING, emptyList(), 0, defaultDog, unavailable = true)
    }
}

private fun readMessageDetail(app: ScamGuardApplication?, ctx: Context, cardId: String?): MessageDetailView? {
    if (app == null || cardId == null) return null
    return try {
        val card = app.alertStore.getById(cardId) ?: return null
        val time = Instant.ofEpochMilli(card.timestamp).atZone(app.clock.zone).toLocalTime().format(CARD_TIME_FMT)
        val appLabel = AlertPolicy.knownAppLabel(card.appPackage) ?: ctx.getString(R.string.alert_app_unknown)
        MessageDetailView(appLabel, time, card.level, card.titleOrSender, card.body)
    } catch (e: Exception) {
        Log.e(TAG, "Message detail read failed: ${e::class.java.simpleName}")
        null
    }
}

private fun buildDetailMetadataDraft(ctx: Context, detail: MessageDetailView?): String {
    if (detail == null) return ctx.getString(R.string.family_msg_missing)
    return if (detail.level == Verdict.DANGEROUS) {
        ctx.getString(R.string.family_msg_dangerous, detail.appLabel)
    } else {
        ctx.getString(R.string.family_msg_suspicious, detail.appLabel)
    }
}

@Composable
private fun StatsDialog(live: HomeLiveSnapshot, onDismiss: () -> Unit) {
    val statusRes = when (live.status) {
        ProtectionVisualState.ON -> R.string.stats_state_on
        ProtectionVisualState.OFF -> R.string.stats_state_off
        ProtectionVisualState.CHECKING -> R.string.stats_state_checking
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { ProtectDialogWindow(); Text(stringResource(R.string.stats_dialog_title)) },
        text = {
            Text(
                if (live.unavailable) stringResource(R.string.log_unavailable)
                else stringResource(R.string.stats_dialog_body, live.todayCount, live.cards.size, stringResource(statusRes)),
                Modifier.verticalScroll(rememberScrollState()),
            )
        },
        confirmButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
                Text(stringResource(R.string.warning_close))
            }
        },
    )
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
            text = { Text(stringResource(R.string.family_number_not_set_body), Modifier.verticalScroll(rememberScrollState())) },
            confirmButton = { TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) { Text(stringResource(R.string.warning_close)) } },
        )
        HomeFamilyDialog.DIAL_UNAVAILABLE -> AlertDialog(
            onDismissRequest = onDismiss,
            title = { ProtectDialogWindow(); Text(stringResource(R.string.family_app_unavailable_title)) },
            text = { Text(stringResource(R.string.family_dial_unavailable_body), Modifier.verticalScroll(rememberScrollState())) },
            confirmButton = { TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) { Text(stringResource(R.string.warning_close)) } },
        )
        HomeFamilyDialog.APP_UNAVAILABLE -> AlertDialog(
            onDismissRequest = onDismiss,
            title = { ProtectDialogWindow(); Text(stringResource(R.string.family_app_unavailable_title)) },
            text = { Text(stringResource(R.string.family_app_unavailable_body), Modifier.verticalScroll(rememberScrollState())) },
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
