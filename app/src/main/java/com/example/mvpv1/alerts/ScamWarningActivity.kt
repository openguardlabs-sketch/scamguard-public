package com.example.mvpv1.alerts

import android.content.Intent
import android.os.Bundle
import android.os.SystemClock
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.mvpv1.R
import com.example.mvpv1.ScamGuardApplication
import com.example.mvpv1.engine.api.Verdict
import com.example.mvpv1.family.FamilyContact
import com.example.mvpv1.family.FamilyResult
import com.example.mvpv1.ui.theme.*

private val BannerShape = RoundedCornerShape(16.dp)
private val ActionShape = RoundedCornerShape(16.dp)
private val FONT_TIERS = listOf(1f, 1.2f, 1.4f)
private const val LAUNCH_GUARD_MS = 600L

private data class WarningView(
    val cardId: String?,
    val level: Verdict?,
    val appLabel: String?,
    val cardMissing: Boolean,
    val todayCount: Int,
)

/** Calm standalone warning screen showing fixed copy + 3 buttons only (no raw message text). */
class ScamWarningActivity : ComponentActivity() {
    private var activeWarning by mutableStateOf(WarningView(null, null, null, false, 0))
    private var dialog by mutableStateOf(FamilyDialog.NONE)
    private var failedAction by mutableStateOf(FailedFamilyAction.NONE)
    private var draftPreview by mutableStateOf("")
    private var activeMethodId by mutableIntStateOf(FamilyContact.METHOD_LINE)
    private var fontTier by mutableIntStateOf(0)
    // Track exact UUID launched for sharing so incoming Warning B never deletes the wrong card.
    private var pendingShareCardId: String? = null
    private var awaitingShareReturn = false
    private var lastLaunchMs = 0L

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        try {
            window.decorView.filterTouchesWhenObscured = true
            restoreShareState(savedInstanceState)
            resolveIntent(intent)?.let { activeWarning = it } ?: run { finish(); return }
            refreshSettings()
            setContent {
                MvpV1Theme {
                    val density = LocalDensity.current
                    val scale = (density.fontScale * (FONT_TIERS.getOrNull(fontTier) ?: 1f)).coerceAtMost(2f)
                    CompositionLocalProvider(LocalDensity provides Density(density.density, scale)) {
                        key(activeWarning.cardId) {
                            ScamWarningScreen(activeWarning, ::callFamily, ::openMessageReview, ::acknowledgeCurrent)
                        }
                        FamilyActionDialog(
                            dialog = dialog,
                            methodId = activeMethodId,
                            failedAction = failedAction,
                            draftPreview = draftPreview,
                            confirmAppLabel = pendingShareLabel(),
                            onConfirmShare = { launchFamilyMessage(overrideMethod = null) },
                            onRetrySms = { launchFamilyMessage(overrideMethod = FamilyContact.METHOD_SMS) },
                            onCallInstead = { dialog = FamilyDialog.NONE; failedAction = FailedFamilyAction.NONE; callFamily() },
                            onConfirmSentYes = ::completeSharedCard,
                            onConfirmSentNo = ::clearPendingShare,
                            onDismiss = ::dismissDialog,
                        )
                    }
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Warning screen failed: ${e::class.java.simpleName}")
            finish()
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        // Persist canonical UUID + phase only (never draft text or raw message content).
        pendingShareCardId?.let { outState.putString(STATE_PENDING_CARD_ID, it) }
        outState.putBoolean(STATE_AWAITING_RETURN, awaitingShareReturn)
        outState.putBoolean(STATE_CONFIRMING_SENT, dialog == FamilyDialog.CONFIRM_SENT)
    }

    override fun onResume() {
        super.onResume()
        try {
            refreshSettings()
            resolveIntent(intent)?.let { activeWarning = it }
            if (awaitingShareReturn || dialog == FamilyDialog.CONFIRM_SENT) {
                awaitingShareReturn = false
                val targetId = pendingShareCardId
                if (targetId != null && app()?.alertStore?.getById(targetId) != null) {
                    dialog = FamilyDialog.CONFIRM_SENT
                } else {
                    clearPendingShare()
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Warning refresh failed: ${e::class.java.simpleName}")
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        try {
            resolveIntent(intent)?.let {
                setIntent(intent)
                activeWarning = it
                // Preserve an active share return or confirmation for Warning A across Warning B.
                if (!awaitingShareReturn && dialog != FamilyDialog.CONFIRM_SENT) {
                    dismissDialog()
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Warning update failed: ${e::class.java.simpleName}")
        }
    }

    private fun restoreShareState(saved: Bundle?) {
        if (saved == null) return
        val restoredId = AlertPolicy.validCardId(saved.getString(STATE_PENDING_CARD_ID))
        if (restoredId != null) {
            pendingShareCardId = restoredId
            awaitingShareReturn = saved.getBoolean(STATE_AWAITING_RETURN, false)
            if (saved.getBoolean(STATE_CONFIRMING_SENT, false)) dialog = FamilyDialog.CONFIRM_SENT
        }
    }

    private fun app(): ScamGuardApplication? = applicationContext as? ScamGuardApplication

    private fun pendingShareLabel(): String? {
        val targetId = pendingShareCardId ?: return null
        val pkg = runCatching { app()?.alertStore?.getById(targetId)?.appPackage }.getOrNull() ?: return null
        return AlertPolicy.knownAppLabel(pkg)
    }

    private fun refreshSettings() {
        val appRef = app() ?: return
        fontTier = runCatching { appRef.settingsStore.fontScaleTier() }.getOrDefault(0)
        activeMethodId = runCatching { appRef.familyHelper.preferredMethodId() }.getOrDefault(FamilyContact.METHOD_LINE)
    }

    private fun resolveIntent(incoming: Intent?): WarningView? {
        val cardId = AlertPolicy.validCardId(incoming?.getStringExtra(AlertPolicy.EXTRA_CARD_ID)) ?: return null
        val appRef = app()
        val storedCard = runCatching { appRef?.alertStore?.getById(cardId) }.getOrNull()
        val extraLevel = AlertPolicy.parseVerdict(incoming?.getStringExtra(AlertPolicy.EXTRA_VERDICT))
        val todayCount = if (storedCard == null) {
            runCatching { appRef?.dailyStats?.todayCount() ?: 0 }.getOrDefault(0)
        } else 0
        return WarningView(
            cardId = cardId,
            level = storedCard?.level ?: extraLevel,
            appLabel = storedCard?.let { AlertPolicy.knownAppLabel(it.appPackage) },
            cardMissing = storedCard == null,
            todayCount = todayCount,
        )
    }

    private fun canLaunchNow(): Boolean {
        val now = SystemClock.elapsedRealtime()
        if (now - lastLaunchMs < LAUNCH_GUARD_MS) return false
        lastLaunchMs = now
        return true
    }

    private fun callFamily() {
        if (!canLaunchNow()) return
        val helper = app()?.familyHelper ?: run { showUnavailable(FailedFamilyAction.DIAL); return }
        when (helper.dial(this)) {
            FamilyResult.OPENED -> Unit
            FamilyResult.NUMBER_NOT_SET -> dialog = FamilyDialog.NUMBER_NOT_SET
            FamilyResult.APP_UNAVAILABLE, FamilyResult.LAUNCH_FAILED -> showUnavailable(FailedFamilyAction.DIAL)
        }
    }

    private fun openMessageReview() {
        val appRef = app() ?: run { showUnavailable(FailedFamilyAction.MESSAGE); return }
        if (!appRef.familyHelper.hasNumber()) {
            dialog = FamilyDialog.NUMBER_NOT_SET
            return
        }
        activeMethodId = appRef.familyHelper.preferredMethodId()
        pendingShareCardId = activeWarning.cardId.takeIf { !activeWarning.cardMissing }
        draftPreview = buildShareDraft(activeWarning)
        dialog = FamilyDialog.REVIEW_MESSAGE
    }

    private fun buildShareDraft(view: WarningView): String {
        val label = view.appLabel ?: getString(R.string.alert_app_unknown)
        return when {
            view.cardMissing -> getString(R.string.family_msg_missing)
            view.level == Verdict.DANGEROUS -> getString(R.string.family_msg_dangerous, label)
            else -> getString(R.string.family_msg_suspicious, label)
        }
    }

    private fun launchFamilyMessage(overrideMethod: Int?) {
        if (!canLaunchNow()) return
        val helper = app()?.familyHelper ?: run { showUnavailable(FailedFamilyAction.MESSAGE); return }
        val chosen = overrideMethod ?: helper.preferredMethodId()
        val messageText = draftPreview.ifBlank { buildShareDraft(activeWarning) }
        draftPreview = messageText
        activeMethodId = chosen
        dialog = FamilyDialog.NONE
        when (helper.message(this, messageText, methodOverride = chosen)) {
            FamilyResult.OPENED -> awaitingShareReturn = pendingShareCardId != null
            FamilyResult.NUMBER_NOT_SET -> { clearPendingShare(); dialog = FamilyDialog.NUMBER_NOT_SET }
            FamilyResult.APP_UNAVAILABLE, FamilyResult.LAUNCH_FAILED -> showUnavailable(FailedFamilyAction.MESSAGE)
        }
    }

    private fun showUnavailable(action: FailedFamilyAction) {
        failedAction = action
        dialog = FamilyDialog.APP_UNAVAILABLE
    }

    private fun dismissDialog() {
        if (dialog == FamilyDialog.REVIEW_MESSAGE || dialog == FamilyDialog.APP_UNAVAILABLE) {
            draftPreview = ""
            if (!awaitingShareReturn) pendingShareCardId = null
        }
        failedAction = FailedFamilyAction.NONE
        dialog = FamilyDialog.NONE
    }

    private fun completeSharedCard() {
        val targetId = pendingShareCardId
        clearPendingShare()
        if (targetId != null) app()?.confirmAlertShared(targetId)
        if (targetId == activeWarning.cardId) finish()
    }

    private fun clearPendingShare() {
        pendingShareCardId = null
        awaitingShareReturn = false
        draftPreview = ""
        failedAction = FailedFamilyAction.NONE
        dialog = FamilyDialog.NONE
    }

    private fun acknowledgeCurrent() {
        val cardId = activeWarning.cardId
        // Decision 3: dismiss from the notification bar only; keep card in RAM until 00:00 wipe.
        if (cardId != null) app()?.alertNotifier?.cancel(cardId)
        finish()
    }

    private companion object {
        const val TAG = "ScamGuard"
        const val STATE_PENDING_CARD_ID = "pending_share_card_id"
        const val STATE_AWAITING_RETURN = "awaiting_share_return"
        const val STATE_CONFIRMING_SENT = "confirming_sent"
    }
}

@Composable
private fun ScamWarningScreen(
    view: WarningView,
    onCallFamily: () -> Unit,
    onMessageFamily: () -> Unit,
    onAcknowledge: () -> Unit,
) {
    val (titleRes, accent) = when (view.level) {
        Verdict.DANGEROUS -> R.string.warning_dangerous_title to WarningTerracotta
        Verdict.SUSPICIOUS -> R.string.warning_suspicious_title to WarningAmber
        else -> R.string.warning_missing_title to WarningAmber
    }
    val bodyText = when {
        view.cardMissing && view.todayCount > 0 -> stringResource(R.string.warning_missing_body, view.todayCount)
        view.cardMissing -> stringResource(R.string.warning_missing_body_zero)
        view.level == Verdict.DANGEROUS -> stringResource(R.string.warning_dangerous_body)
        else -> stringResource(R.string.warning_suspicious_body)
    }
    Column(
        Modifier.fillMaxSize().background(WashiCream).safeDrawingPadding()
            .verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 24.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        WarningBanner(titleRes, accent)
        Text(bodyText, color = BubbleInkTitle, fontSize = 19.sp, fontWeight = FontWeight.Medium, lineHeight = 29.sp)
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            FamilyButton(R.string.warning_call_family, primary = true, onClick = onCallFamily)
            FamilyButton(R.string.warning_message_family, primary = false, onClick = onMessageFamily)
        }
        Spacer(Modifier.height(12.dp))
        Surface(
            onClick = onAcknowledge,
            shape = ActionShape,
            color = WashiCream,
            border = BorderStroke(1.dp, BubbleInkSub),
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).semantics { role = Role.Button },
        ) {
            Box(Modifier.padding(12.dp), contentAlignment = Alignment.Center) {
                Text(stringResource(R.string.warning_acknowledge), color = BubbleInkSub, style = Typography.titleMedium, textAlign = TextAlign.Center)
            }
        }
    }
}

@Composable
private fun WarningBanner(titleRes: Int, accent: Color) {
    Box(
        Modifier.fillMaxWidth().clip(BannerShape).background(BubbleCream)
            .border(2.dp, accent, BannerShape).padding(horizontal = 18.dp, vertical = 18.dp),
    ) {
        Text(
            stringResource(titleRes),
            Modifier.semantics { heading() },
            color = accent,
            fontSize = 28.sp,
            fontWeight = FontWeight.Bold,
            lineHeight = 36.sp,
        )
    }
}

@Composable
private fun FamilyButton(labelRes: Int, primary: Boolean, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = ActionShape,
        color = if (primary) ProtectionGreen else BubbleCream,
        border = if (primary) null else BorderStroke(2.dp, ProtectionGreen),
        modifier = Modifier.fillMaxWidth().heightIn(min = 60.dp).semantics { role = Role.Button },
    ) {
        Box(Modifier.padding(14.dp), contentAlignment = Alignment.Center) {
            Text(
                stringResource(labelRes),
                color = if (primary) PureWhite else ProtectionGreen,
                style = Typography.titleLarge,
                textAlign = TextAlign.Center,
            )
        }
    }
}
