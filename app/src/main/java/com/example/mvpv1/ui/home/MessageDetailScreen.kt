package com.example.mvpv1.ui.home

import android.app.Activity
import android.view.WindowManager
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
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

private val DetailCardShape = RoundedCornerShape(24.dp)

/**
 * Screen 2B: real RAM-only sender & body styled identically to HomeScreen & HomeButtons,
 * with defanged non-clickable text and `FLAG_SECURE` active while visible.
 */
@Composable
internal fun MessageDetailScreen(
    detail: MessageDetailView?,
    status: ProtectionVisualState = ProtectionVisualState.ON,
    onInformFamily: () -> Unit,
    onAcknowledge: () -> Unit,
    onBack: () -> Unit,
) {
    SecureWindowEffect()
    Box(Modifier.fillMaxSize().background(WashiCream)) {
        StorybookBackdrop(status)
        BoxWithConstraints(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
            val minContentHeight = maxHeight
            Column(
                Modifier.fillMaxWidth().heightIn(min = minContentHeight).verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                LogHeader(stringResource(R.string.detail_title), onBack)
                Column(
                    Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    if (detail == null) {
                        MissingDetailCard()
                    } else {
                        DetailCard(detail)
                    }
                }
                Column(
                    Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    if (detail == null) {
                        HomeStylePrimaryButton(stringResource(R.string.setup_back), onClick = onBack)
                    } else {
                        HomeStylePrimaryButton(stringResource(R.string.detail_inform_family), onClick = onInformFamily)
                        HomeStyleSecondaryButton(stringResource(R.string.warning_acknowledge), onClick = onAcknowledge)
                    }
                }
            }
        }
    }
}

@Composable
private fun MissingDetailCard() {
    Surface(
        shape = DetailCardShape,
        color = BubbleCream,
        border = BorderStroke(1.6.dp, ProtectionGreen.copy(alpha = 0.45f)),
        shadowElevation = 4.dp,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Text(
            stringResource(R.string.detail_missing),
            color = BubbleInkTitle,
            style = Typography.titleMedium,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(24.dp),
        )
    }
}

@Composable
private fun DetailCard(detail: MessageDetailView) {
    val accent = if (detail.level == Verdict.DANGEROUS) WarningTerracotta else WarningAmber
    val cleanSender = ScamLogSanitizer.sanitizeMessageText(detail.sender).ifEmpty { stringResource(R.string.detail_sender_unknown) }
    val cleanBody = ScamLogSanitizer.sanitizeMessageText(detail.body)
    val hasLink = ScamLogSanitizer.hasSuspectedLink(cleanBody)
    val displayBody = if (cleanBody.isEmpty()) stringResource(R.string.detail_body_empty) else ScamLogSanitizer.defangLinks(cleanBody)

    Surface(
        shape = DetailCardShape,
        color = BubbleCream,
        border = BorderStroke(1.6.dp, accent.copy(alpha = 0.45f)),
        shadowElevation = 4.dp,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.fillMaxWidth().padding(22.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Text("${detail.appLabel} · ${detail.timeLabel}", color = ProtectionGreen, style = Typography.titleMedium, fontWeight = FontWeight.Bold)
                LevelShieldPill(level = detail.level, filled = false)
            }
            HorizontalDivider(color = PathCream, thickness = 1.dp)
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(stringResource(R.string.detail_sender_label), color = BubbleInkSub, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                Text(cleanSender, color = BubbleInkTitle, fontSize = 21.sp, fontWeight = FontWeight.Bold, lineHeight = 29.sp)
            }
            // Plain non-selectable, non-clickable Text prevents accidental taps and clipboard leaks.
            Text(displayBody, color = BubbleInkTitle, fontSize = 19.sp, lineHeight = 30.sp)
            if (hasLink) {
                Surface(shape = RoundedCornerShape(12.dp), color = CountBadgeGold.copy(alpha = 0.35f), modifier = Modifier.fillMaxWidth()) {
                    Text(
                        stringResource(R.string.detail_link_warning),
                        color = WarningAmber,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    )
                }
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
