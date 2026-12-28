package com.example.mvpv1.alerts

import android.content.Intent
import android.os.Bundle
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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.mvpv1.R
import com.example.mvpv1.ScamGuardApplication
import com.example.mvpv1.engine.api.Verdict
import com.example.mvpv1.ui.theme.*

private val BannerShape = RoundedCornerShape(16.dp)
private val ActionShape = RoundedCornerShape(16.dp)

private data class WarningView(
    val cardId: String?,
    val level: Verdict?,
    val cardMissing: Boolean,
    val todayCount: Int
)

/** Calm standalone warning screen showing fixed copy + 3 buttons only (no raw message text). */
class ScamWarningActivity : ComponentActivity() {
    private var activeWarning by mutableStateOf(WarningView(null, null, false, 0))

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        try {
            window.decorView.filterTouchesWhenObscured = true
            resolveIntent(intent)?.let { activeWarning = it } ?: run { finish(); return }
            setContent {
                MvpV1Theme {
                    key(activeWarning.cardId) {
                        ScamWarningScreen(
                            view = activeWarning,
                            onAcknowledge = ::acknowledgeCurrent
                        )
                    }
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Warning screen failed: ${e::class.java.simpleName}")
            finish()
        }
    }

    override fun onResume() {
        super.onResume()
        try {
            resolveIntent(intent)?.let { activeWarning = it }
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
            }
        } catch (e: Exception) {
            Log.e(TAG, "Warning update failed: ${e::class.java.simpleName}")
        }
    }

    private fun resolveIntent(incoming: Intent?): WarningView? {
        val cardId = AlertPolicy.validCardId(incoming?.getStringExtra(AlertPolicy.EXTRA_CARD_ID)) ?: return null
        val app = applicationContext as? ScamGuardApplication
        // Always trust RAM AlertStore level when present; fall back to validated extra when card is gone.
        val storedLevel = runCatching { app?.alertStore?.getById(cardId)?.level }.getOrNull()
        val extraLevel = AlertPolicy.parseVerdict(incoming?.getStringExtra(AlertPolicy.EXTRA_VERDICT))
        val todayCount = if (storedLevel == null) {
            runCatching { app?.dailyStats?.todayCount() ?: 0 }.getOrDefault(0)
        } else 0
        return WarningView(
            cardId = cardId,
            level = storedLevel ?: extraLevel,
            cardMissing = storedLevel == null,
            todayCount = todayCount
        )
    }

    private fun acknowledgeCurrent() {
        val cardId = activeWarning.cardId
        val app = applicationContext as? ScamGuardApplication
        // Decision 3: dismiss from the notification bar only; keep card in RAM until 00:00 wipe.
        if (cardId != null) app?.alertNotifier?.cancel(cardId)
        finish()
    }

    private companion object {
        const val TAG = "ScamGuard"
    }
}

@Composable
private fun ScamWarningScreen(view: WarningView, onAcknowledge: () -> Unit) {
    var showFamilyUnavailable by rememberSaveable(view.cardId) { mutableStateOf(false) }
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
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        WarningBanner(titleRes, accent)
        Text(bodyText, color = BubbleInkTitle, fontSize = 19.sp, fontWeight = FontWeight.Medium, lineHeight = 29.sp)
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            // TODO(step 8): wire FamilyEmergencyHelper dial and message actions.
            FamilyButton(R.string.warning_call_family, primary = true) { showFamilyUnavailable = true }
            FamilyButton(R.string.warning_message_family, primary = false) { showFamilyUnavailable = true }
        }
        Spacer(Modifier.height(12.dp))
        Surface(
            onClick = onAcknowledge,
            shape = ActionShape,
            color = WashiCream,
            border = BorderStroke(1.dp, BubbleInkSub),
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).semantics { role = Role.Button }
        ) {
            Box(Modifier.padding(12.dp), contentAlignment = Alignment.Center) {
                Text(stringResource(R.string.warning_acknowledge), color = BubbleInkSub, style = Typography.titleMedium, textAlign = TextAlign.Center)
            }
        }
    }
    if (showFamilyUnavailable) {
        AlertDialog(
            onDismissRequest = { showFamilyUnavailable = false },
            title = { Text(stringResource(R.string.warning_family_unavailable_title)) },
            text = { Text(stringResource(R.string.warning_family_unavailable_body), Modifier.verticalScroll(rememberScrollState())) },
            confirmButton = {
                TextButton(onClick = { showFamilyUnavailable = false }) { Text(stringResource(R.string.warning_close)) }
            }
        )
    }
}

@Composable
private fun WarningBanner(titleRes: Int, accent: Color) {
    Box(
        Modifier.fillMaxWidth().clip(BannerShape).background(BubbleCream)
            .border(2.dp, accent, BannerShape).padding(horizontal = 18.dp, vertical = 18.dp)
    ) {
        Text(
            stringResource(titleRes),
            Modifier.semantics { heading() },
            color = accent,
            fontSize = 28.sp,
            fontWeight = FontWeight.Bold,
            lineHeight = 36.sp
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
        modifier = Modifier.fillMaxWidth().heightIn(min = 60.dp).semantics { role = Role.Button }
    ) {
        Box(Modifier.padding(14.dp), contentAlignment = Alignment.Center) {
            Text(
                stringResource(labelRes),
                color = if (primary) PureWhite else ProtectionGreen,
                style = Typography.titleLarge,
                textAlign = TextAlign.Center
            )
        }
    }
}
