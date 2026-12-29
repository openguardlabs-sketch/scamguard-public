package com.example.mvpv1.setup

import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.mvpv1.R
import com.example.mvpv1.ui.theme.*

private val AccessCardShape = RoundedCornerShape(16.dp)
private val StatusBadgeShape = RoundedCornerShape(12.dp)

/** Finalized E6 (6/6): Play Store prominent disclosure, affirmative consent, live grant badges. */
@Composable
internal fun Flow.NotificationAccessScreen(actions: SetupActions, finish: () -> Unit) {
    val scroll = rememberScrollState()
    var scrollDown by remember { mutableStateOf(false) }
    var visitedSettings by rememberSaveable { mutableStateOf(false) }
    val isScrollable by remember { derivedStateOf { scroll.maxValue in 1 until Int.MAX_VALUE } }
    val showCue by remember { derivedStateOf { isScrollable && scroll.value < scroll.maxValue - 24 } }
    LaunchedEffect(scrollDown) {
        if (scrollDown) {
            try {
                // Advance one step at a time so elders do not skip past the Prominent Disclosure.
                val step = (scroll.viewportSize * 3 / 4).coerceAtLeast(180)
                scroll.animateScrollTo((scroll.value + step).coerceAtMost(scroll.maxValue), tween(340))
            } finally { scrollDown = false }
        }
    }
    val bottomPad = if (isScrollable) 96.dp else 28.dp
    val bothGranted = actions.listener && actions.posting

    Column(Modifier.fillMaxSize()) {
        if (!draft.caregiver) AccessStepBar(1f)
        Box(Modifier.weight(1f).fillMaxWidth()) {
            Column(
                Modifier.fillMaxSize().verticalScroll(scroll, enabled = isScrollable)
                    .padding(horizontal = 20.dp).padding(top = 20.dp, bottom = bottomPad),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                AccessHeading()
                DisclosureCard()
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    GrantBadge(R.string.setup_access, actions.listener)
                    GrantBadge(R.string.setup_posting, actions.posting)
                    if (!actions.posting) Text(stringResource(R.string.setup_return), color = BubbleInkSub, style = Typography.bodyMedium, lineHeight = 22.sp)
                    if (!actions.posting) Text(stringResource(R.string.setup_no_post), color = WarningAmber, style = Typography.bodyMedium, fontWeight = FontWeight.Bold, lineHeight = 22.sp)
                }
                DeveloperPromiseCard()
                Text(stringResource(R.string.setup_help), color = BubbleInkSub, style = Typography.bodyLarge, lineHeight = 24.sp)
                if (visitedSettings && !actions.listener) {
                    Text(stringResource(R.string.setup_restricted_help), color = BubbleInkSub, style = Typography.bodyMedium, lineHeight = 22.sp)
                    TextButton(onClick = actions.openAppInfo, modifier = Modifier.heightIn(min = 48.dp)) {
                        Text(stringResource(R.string.setup_open_app_info), color = ProtectionGreen, style = Typography.bodyLarge, fontWeight = FontWeight.Bold, textDecoration = TextDecoration.Underline)
                    }
                }
                TextButton(onClick = { message = R.string.setup_pending }, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text(stringResource(R.string.setup_policy), color = ProtectionGreen, style = Typography.bodyLarge, fontWeight = FontWeight.Bold, textDecoration = TextDecoration.Underline)
                }
                AccessActions(
                    bothGranted = bothGranted,
                    caregiver = draft.caregiver,
                    onConsent = {
                        visitedSettings = true
                        actions.consent()
                    },
                    onSecondary = { if (draft.caregiver) back() else finish() }
                )
                if (!draft.caregiver) FinalSetupExtras(actions) { message = it }
            }
            androidx.compose.animation.AnimatedVisibility(showCue, enter = fadeIn(tween(180)), exit = fadeOut(tween(180)), modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth()) {
                ScrollCueOverlay(hintRes = R.string.setup_scroll_more) { scrollDown = true }
            }
        }
    }
}

@Composable
private fun AccessStepBar(progress: Float) {
    Box(Modifier.fillMaxWidth().padding(horizontal = 20.dp).height(4.dp).clip(RoundedCornerShape(2.dp)).background(ProtectionGreen.copy(alpha = 0.14f))) {
        Box(Modifier.fillMaxWidth(progress).fillMaxHeight().background(ProtectionGreen, RoundedCornerShape(2.dp)))
    }
}

@Composable
private fun AccessHeading() {
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(stringResource(R.string.setup_access), Modifier.semantics { heading() }, color = BubbleInkTitle, fontSize = 27.sp, fontWeight = FontWeight.Bold, lineHeight = 35.sp, letterSpacing = 0.2.sp, textAlign = TextAlign.Center)
        Text(stringResource(R.string.setup_access_sub), style = Typography.bodyLarge, color = BubbleInkSub, textAlign = TextAlign.Center)
    }
}

@Composable
private fun DisclosureCard() {
    Surface(shape = AccessCardShape, color = PureWhite, border = BorderStroke(1.5.dp, ProtectionGreen.copy(alpha = 0.34f)), shadowElevation = 2.dp, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ShieldGlyph()
                Text(stringResource(R.string.setup_disclosure_title), color = ProtectionGreen, style = Typography.titleMedium)
            }
            Text(stringResource(R.string.setup_disclosure), color = BubbleInkTitle, style = Typography.bodyLarge, lineHeight = 25.sp)
        }
    }
}

@Composable
private fun GrantBadge(labelRes: Int, granted: Boolean) {
    val ink = if (granted) ProtectionGreen else SealInk
    val bg = if (granted) ProtectionGreen.copy(alpha = 0.09f) else SealInk.copy(alpha = 0.07f)
    val format = if (granted) R.string.setup_on else R.string.setup_off
    Box(Modifier.fillMaxWidth().clip(StatusBadgeShape).background(bg).border(1.5.dp, ink, StatusBadgeShape).padding(horizontal = 14.dp, vertical = 12.dp)) {
        Text(stringResource(format, stringResource(labelRes)), color = ink, style = Typography.titleMedium)
    }
}

@Composable
private fun DeveloperPromiseCard() {
    val dash = Modifier.fillMaxWidth().background(BubbleCream, AccessCardShape).drawBehind {
        val strokePx = 1.5.dp.toPx(); val half = strokePx / 2f
        drawRoundRect(WarningAmber.copy(alpha = 0.42f), Offset(half, half), Size(size.width - strokePx, size.height - strokePx), CornerRadius(16.dp.toPx()), style = Stroke(strokePx, pathEffect = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 5.dp.toPx()))))
    }
    Column(dash.padding(15.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(stringResource(R.string.setup_developer), color = WarningAmber, style = Typography.labelLarge)
        Text(stringResource(R.string.setup_parth), color = BubbleInkSub, style = Typography.bodyLarge, lineHeight = 24.sp)
    }
}

@Composable
private fun AccessActions(bothGranted: Boolean, caregiver: Boolean, onConsent: () -> Unit, onSecondary: () -> Unit) {
    val secRes = when {
        caregiver -> R.string.setup_back
        bothGranted -> R.string.setup_finish
        else -> R.string.setup_later
    }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Surface(onClick = onConsent, shape = AccessCardShape, color = ProtectionGreen, modifier = Modifier.fillMaxWidth().heightIn(min = 60.dp).semantics { role = Role.Button }) {
            Box(Modifier.padding(14.dp), contentAlignment = Alignment.Center) {
                Text(stringResource(R.string.setup_consent), style = Typography.titleLarge, color = PureWhite, textAlign = TextAlign.Center)
            }
        }
        Surface(onClick = onSecondary, shape = RoundedCornerShape(14.dp), color = PureWhite, border = BorderStroke(1.5.dp, ProtectionGreen), modifier = Modifier.fillMaxWidth().heightIn(min = 54.dp).semantics { role = Role.Button }) {
            Box(Modifier.padding(12.dp), contentAlignment = Alignment.Center) {
                Text(stringResource(secRes), style = Typography.titleMedium, color = ProtectionGreen, textAlign = TextAlign.Center)
            }
        }
    }
}

@Composable
private fun ShieldGlyph() = Canvas(Modifier.size(20.dp)) {
    val w = size.width; val h = size.height
    val p = Path().apply { moveTo(w * 0.5f, h * 0.13f); lineTo(w * 0.82f, h * 0.26f); lineTo(w * 0.82f, h * 0.52f); quadraticTo(w * 0.82f, h * 0.76f, w * 0.5f, h * 0.88f); quadraticTo(w * 0.18f, h * 0.76f, w * 0.18f, h * 0.52f); lineTo(w * 0.18f, h * 0.26f); close() }
    drawPath(p, ProtectionGreen, style = Stroke(2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
}
