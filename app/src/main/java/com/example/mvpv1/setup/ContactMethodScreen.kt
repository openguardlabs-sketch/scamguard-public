package com.example.mvpv1.setup

import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.example.mvpv1.R
import com.example.mvpv1.ui.theme.*

private val MethodCardShape = RoundedCornerShape(16.dp)
private val LineColor = Color(WatchApp.LINE.colorHex)
private val SmsColor = Color(WatchApp.SMS.colorHex)

/** Finalized E5 (5/6): LINE/SMS 2-col tiles, manual-review practice card, ON_RESUME Try again swap. */
@Composable
internal fun Flow.ContactMethodScreen(actions: SetupActions) {
    val scroll = rememberScrollState()
    var scrollDown by remember { mutableStateOf(false) }
    var practiceOpened by rememberSaveable { mutableStateOf(false) }
    var practiceReturned by rememberSaveable { mutableStateOf(false) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        if (practiceOpened) {
            practiceReturned = true
            practiceOpened = false
        }
    }
    val isScrollable by remember { derivedStateOf { scroll.maxValue in 1 until Int.MAX_VALUE } }
    val showCue by remember { derivedStateOf { isScrollable && scroll.value < scroll.maxValue - 24 } }
    LaunchedEffect(scrollDown) {
        if (scrollDown) {
            try { scroll.animateScrollTo(scroll.maxValue, tween(380)) } finally { scrollDown = false }
        }
    }
    val bottomPad = if (isScrollable) 96.dp else 24.dp

    Column(Modifier.fillMaxSize()) {
        MethodStepBar(5f / 6f)
        BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
            val minContentH = (maxHeight - 22.dp - bottomPad).coerceAtLeast(0.dp)
            Column(
                Modifier.fillMaxSize().verticalScroll(scroll, enabled = isScrollable)
                    .padding(horizontal = 20.dp).padding(top = 22.dp, bottom = bottomPad)
            ) {
                Column(Modifier.fillMaxWidth().heightIn(min = minContentH), verticalArrangement = Arrangement.SpaceBetween) {
                    Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
                        MethodHeading()
                        Row(Modifier.fillMaxWidth().height(IntrinsicSize.Max).selectableGroup(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            MethodTile(R.string.setup_line, LineColor, draft.contact == 0, Modifier.weight(1f).fillMaxHeight()) {
                                if (draft.contact != 0) { practiceOpened = false; practiceReturned = false }
                                draft = draft.copy(contact = 0)
                            }
                            MethodTile(R.string.setup_sms, SmsColor, draft.contact == 1, Modifier.weight(1f).fillMaxHeight()) {
                                if (draft.contact != 1) { practiceOpened = false; practiceReturned = false }
                                draft = draft.copy(contact = 1)
                            }
                        }
                        PracticeCard(
                            returned = practiceReturned,
                            enabled = hasValidPhone(),
                            onPractice = {
                                if (actions.practice(draft.contact, normalizedPhone(draft.phone).orEmpty())) {
                                    practiceOpened = true
                                }
                            }
                        )
                    }
                    Surface(
                        onClick = { tryNavigate(Page.Method) { page = Page.Access } },
                        shape = MethodCardShape, color = ProtectionGreen,
                        modifier = Modifier.padding(top = 18.dp).fillMaxWidth().heightIn(min = 60.dp).semantics { role = Role.Button }
                    ) {
                        Box(Modifier.padding(14.dp), contentAlignment = Alignment.Center) {
                            Text(stringResource(R.string.setup_next), style = Typography.titleLarge, color = PureWhite)
                        }
                    }
                }
            }
            androidx.compose.animation.AnimatedVisibility(showCue, enter = fadeIn(tween(180)), exit = fadeOut(tween(180)), modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth()) {
                ScrollCueOverlay(hintRes = R.string.setup_scroll_more) { scrollDown = true }
            }
        }
    }
}

@Composable
private fun MethodStepBar(progress: Float) {
    Box(Modifier.fillMaxWidth().padding(horizontal = 20.dp).height(4.dp).clip(RoundedCornerShape(2.dp)).background(ProtectionGreen.copy(alpha = 0.14f))) {
        Box(Modifier.fillMaxWidth(progress).fillMaxHeight().background(ProtectionGreen, RoundedCornerShape(2.dp)))
    }
}

@Composable
private fun MethodHeading() {
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(stringResource(R.string.setup_method), Modifier.semantics { heading() }, color = BubbleInkTitle, fontSize = 26.sp, fontWeight = FontWeight.Bold, lineHeight = 34.sp, letterSpacing = 0.2.sp, textAlign = TextAlign.Center)
        Text(stringResource(R.string.setup_one), style = Typography.bodyLarge, color = BubbleInkSub, textAlign = TextAlign.Center)
    }
}

@Composable
private fun MethodTile(labelRes: Int, tint: Color, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val border = if (selected) ProtectionGreen else BubbleInkSub.copy(alpha = 0.24f)
    Box(
        modifier.heightIn(min = 98.dp).clip(MethodCardShape)
            .background(if (selected) ProtectionGreen.copy(alpha = 0.09f) else PureWhite)
            .border(if (selected) 2.dp else 1.5.dp, border, MethodCardShape)
            .selectable(selected, role = Role.RadioButton, onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 14.dp)
    ) {
        if (selected) Box(Modifier.align(Alignment.TopEnd).size(22.dp).background(ProtectionGreen, CircleShape), contentAlignment = Alignment.Center) {
            Canvas(Modifier.size(12.dp)) {
                val p = Path().apply { moveTo(size.width * 0.16f, size.height * 0.52f); lineTo(size.width * 0.42f, size.height * 0.78f); lineTo(size.width * 0.86f, size.height * 0.24f) }
                drawPath(p, BubbleCream, style = Stroke(2.4.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
            }
        }
        Column(Modifier.fillMaxWidth().align(Alignment.Center), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(Modifier.size(40.dp).background(tint, RoundedCornerShape(11.dp)), contentAlignment = Alignment.Center) { ChatBubbleGlyph() }
            Text(stringResource(labelRes), color = BubbleInkTitle, style = Typography.titleMedium, textAlign = TextAlign.Center)
        }
    }
}

@Composable
private fun PracticeCard(returned: Boolean, enabled: Boolean, onPractice: () -> Unit) {
    val dash = Modifier.fillMaxWidth().background(BubbleCream, MethodCardShape).drawBehind {
        val strokePx = 1.5.dp.toPx(); val half = strokePx / 2f
        drawRoundRect(WarningAmber.copy(alpha = 0.42f), Offset(half, half), Size(size.width - strokePx, size.height - strokePx), CornerRadius(16.dp.toPx()), style = Stroke(strokePx, pathEffect = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 5.dp.toPx()))))
    }
    Column(dash.padding(15.dp), verticalArrangement = Arrangement.spacedBy(11.dp)) {
        Text(stringResource(R.string.setup_greeting_tag), color = WarningAmber, style = Typography.labelLarge)
        Box(Modifier.fillMaxWidth().background(PureWhite, RoundedCornerShape(12.dp)).border(1.dp, BubbleInkSub.copy(alpha = 0.18f), RoundedCornerShape(12.dp)).padding(horizontal = 13.dp, vertical = 11.dp)) {
            Text(stringResource(R.string.setup_sample), color = BubbleInkTitle, style = Typography.bodyLarge, fontWeight = FontWeight.Bold)
        }
        Text(stringResource(R.string.setup_review), color = BubbleInkSub, style = Typography.bodyMedium, lineHeight = 22.sp)
        if (returned) {
            Box(Modifier.fillMaxWidth().background(ProtectionGreen.copy(alpha = 0.09f), RoundedCornerShape(12.dp)).border(1.dp, ProtectionGreen.copy(alpha = 0.32f), RoundedCornerShape(12.dp)).padding(horizontal = 12.dp, vertical = 10.dp)) {
                Text(stringResource(R.string.setup_practice_returned), color = ProtectionGreen, style = Typography.bodyMedium, fontWeight = FontWeight.Bold, lineHeight = 21.sp)
            }
        }
        Surface(
            onClick = onPractice, enabled = enabled, shape = RoundedCornerShape(14.dp), color = PureWhite,
            border = BorderStroke(1.5.dp, if (enabled) ProtectionGreen else BubbleInkSub.copy(alpha = 0.35f)),
            modifier = Modifier.fillMaxWidth().heightIn(min = 54.dp).semantics { role = Role.Button }
        ) {
            Row(Modifier.padding(horizontal = 14.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
                Text(stringResource(if (returned) R.string.setup_try_again else R.string.setup_practice), style = Typography.titleMedium, color = if (enabled) ProtectionGreen else BubbleInkSub)
            }
        }
    }
}

@Composable
private fun ChatBubbleGlyph() = Canvas(Modifier.size(22.dp)) {
    val w = size.width; val h = size.height
    val p = Path().apply { moveTo(w * 0.14f, h * 0.18f); lineTo(w * 0.86f, h * 0.18f); lineTo(w * 0.86f, h * 0.72f); lineTo(w * 0.44f, h * 0.72f); lineTo(w * 0.2f, h * 0.9f); lineTo(w * 0.2f, h * 0.72f); lineTo(w * 0.14f, h * 0.72f); close() }
    drawPath(p, PureWhite, style = Stroke(2.dp.toPx(), join = StrokeJoin.Round))
}
