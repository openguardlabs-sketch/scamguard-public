package com.example.mvpv1.ui.home

import android.app.Activity
import android.view.WindowManager
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.mvpv1.R
import com.example.mvpv1.engine.api.Verdict
import com.example.mvpv1.ui.theme.*

/** RAM-only detail model for Screen 2B (overrides [toString] so message text never leaks). */
internal data class MessageDetailView(
    val cardId: String,
    val appLabel: String,
    val timeLabel: String,
    val level: Verdict,
    val sender: String,
    val body: String,
) {
    override fun toString(): String = "MessageDetailView(redacted, level=$level)"
}

/**
 * Screen 2B: shows the real RAM-only sender & body with links visually defanged,
 * non-selectable/non-clickable text, and `FLAG_SECURE` active while visible.
 */
@Composable
internal fun MessageDetailScreen(
    detail: MessageDetailView?,
    onInformFamily: () -> Unit,
    onAcknowledge: () -> Unit,
    onBack: () -> Unit,
) {
    SecureWindowEffect()
    Column(
        Modifier.fillMaxSize().background(WashiCream).navigationBarsPadding()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        FujiTopHeader(title = stringResource(R.string.detail_title), heightDp = 108, onBack = onBack)
        Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            if (detail == null) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = BubbleCream,
                    border = BorderStroke(1.5.dp, PathCream),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(stringResource(R.string.detail_missing), color = BubbleInkTitle, style = Typography.titleMedium, modifier = Modifier.padding(24.dp))
                }
                PrimaryGreenButton(stringResource(R.string.setup_back), onBack)
            } else {
                DetailCard(detail)
                PrimaryGreenButton(stringResource(R.string.detail_inform_family), onInformFamily)
                OutlinedActionButton(stringResource(R.string.warning_acknowledge), onAcknowledge)
            }
            Spacer(Modifier.height(12.dp))
        }
    }
}

@Composable
private fun DetailCard(detail: MessageDetailView) {
    val cleanSender = ScamLogSanitizer.sanitizeMessageText(detail.sender).ifEmpty { stringResource(R.string.detail_sender_unknown) }
    val cleanBody = ScamLogSanitizer.sanitizeMessageText(detail.body)
    val hasLink = ScamLogSanitizer.hasSuspectedLink(cleanBody)
    val displayBody = if (cleanBody.isEmpty()) stringResource(R.string.detail_body_empty) else ScamLogSanitizer.defangLinks(cleanBody)

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = BubbleCream,
        border = BorderStroke(1.5.dp, PathCream),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.fillMaxWidth().padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Text("${detail.appLabel} · ${detail.timeLabel}", color = ProtectionGreen, style = Typography.titleMedium, fontWeight = FontWeight.Bold)
                LevelPill(level = detail.level, filled = false)
            }
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(stringResource(R.string.detail_sender_label), color = BubbleInkSub, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                Text(cleanSender, color = BubbleInkTitle, fontSize = 21.sp, fontWeight = FontWeight.Bold, lineHeight = 29.sp)
            }
            // Plain non-selectable, non-clickable Text prevents accidental taps and clipboard leaks.
            Text(displayBody, color = BubbleInkTitle, fontSize = 19.sp, lineHeight = 30.sp)
            if (hasLink) {
                Text(stringResource(R.string.detail_link_warning), color = WarningAmber, fontSize = 14.sp, fontWeight = FontWeight.Medium)
            }
        }
    }
}

/** Blocks screenshots and screen-share coaching while raw suspected message text is displayed. */
@Composable
private fun SecureWindowEffect() {
    val activity = LocalContext.current as? Activity ?: return
    DisposableEffect(activity) {
        activity.window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        onDispose { activity.window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE) }
    }
}
