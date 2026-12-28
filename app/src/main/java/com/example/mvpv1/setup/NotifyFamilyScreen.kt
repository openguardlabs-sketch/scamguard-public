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
import com.example.mvpv1.R
import com.example.mvpv1.ui.theme.*

private val NotifyCardShape = RoundedCornerShape(16.dp)
private val NotifyIconShape = RoundedCornerShape(13.dp)

/** Finalized E4 (4/6): two equal-weight notify choices, dashed privacy card, balanced layout. */
@Composable
internal fun Flow.NotifyFamilyScreen() {
    val scroll = rememberScrollState()
    var scrollDown by remember { mutableStateOf(false) }
    val isScrollable by remember { derivedStateOf { scroll.maxValue in 1 until Int.MAX_VALUE } }
    val showCue by remember { derivedStateOf { isScrollable && scroll.value < scroll.maxValue - 24 } }
    LaunchedEffect(scrollDown) {
        if (scrollDown) {
            try { scroll.animateScrollTo(scroll.maxValue, tween(380)) } finally { scrollDown = false }
        }
    }
    val personName = stringResource(people.getOrElse(draft.relationship) { R.string.setup_other })
    val bottomPad = if (isScrollable) 96.dp else 24.dp

    Column(Modifier.fillMaxSize()) {
        NotifyStepBar(4f / 6f)
        BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
            val minContentH = (maxHeight - 26.dp - bottomPad).coerceAtLeast(0.dp)
            Column(
                Modifier.fillMaxSize().verticalScroll(scroll, enabled = isScrollable)
                    .padding(horizontal = 20.dp).padding(top = 26.dp, bottom = bottomPad)
            ) {
                Column(Modifier.fillMaxWidth().heightIn(min = minContentH), verticalArrangement = Arrangement.SpaceBetween) {
                    Column(verticalArrangement = Arrangement.spacedBy(22.dp)) {
                        NotifyHeading(personName)
                        Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                            NotifyOptionCard(R.string.setup_yes, R.string.setup_yes_sub, draft.notify, isBell = true) {
                                draft = draft.copy(notify = true)
                            }
                            NotifyOptionCard(R.string.setup_no, R.string.setup_no_sub, !draft.notify, isBell = false) {
                                draft = draft.copy(notify = false)
                            }
                        }
                        PrivacyNoteCard()
                    }
                    Surface(
                        onClick = { tryNavigate(Page.Notify) { page = if (draft.notify) Page.Method else Page.Access } },
                        shape = NotifyCardShape, color = ProtectionGreen,
                        modifier = Modifier.padding(top = 20.dp).fillMaxWidth().heightIn(min = 60.dp).semantics { role = Role.Button }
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
private fun NotifyStepBar(progress: Float) {
    Box(Modifier.fillMaxWidth().padding(horizontal = 20.dp).height(4.dp).clip(RoundedCornerShape(2.dp)).background(ProtectionGreen.copy(alpha = 0.14f))) {
        Box(Modifier.fillMaxWidth(progress).fillMaxHeight().background(ProtectionGreen, RoundedCornerShape(2.dp)))
    }
}

@Composable
private fun NotifyHeading(personName: String) {
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(stringResource(R.string.setup_notify), Modifier.semantics { heading() }, color = BubbleInkTitle, fontSize = 28.sp, fontWeight = FontWeight.Bold, lineHeight = 36.sp, letterSpacing = 0.2.sp, textAlign = TextAlign.Center)
        Text(stringResource(R.string.setup_ask, personName), color = BubbleInkSub, fontSize = 18.sp, fontWeight = FontWeight.Medium, lineHeight = 27.sp, textAlign = TextAlign.Center)
    }
}

@Composable
private fun NotifyOptionCard(titleRes: Int, subRes: Int, selected: Boolean, isBell: Boolean, onClick: () -> Unit) {
    val border = if (selected) ProtectionGreen else BubbleInkSub.copy(alpha = 0.26f)
    val bg = if (selected) ProtectionGreen.copy(alpha = 0.09f) else PureWhite
    val iconTint = if (selected) ProtectionGreen else BubbleInkSub
    Row(
        Modifier.fillMaxWidth().heightIn(min = 92.dp).clip(NotifyCardShape).background(bg)
            .border(if (selected) 2.dp else 1.5.dp, border, NotifyCardShape)
            .selectable(selected, role = Role.RadioButton, onClick = onClick)
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Box(Modifier.size(46.dp).background(if (selected) ProtectionGreen.copy(alpha = 0.14f) else BubbleInkSub.copy(alpha = 0.07f), NotifyIconShape), contentAlignment = Alignment.Center) {
            if (isBell) BellGlyph(iconTint) else ShieldCheckGlyph(iconTint)
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(stringResource(titleRes), color = BubbleInkTitle, style = Typography.titleMedium, lineHeight = 25.sp)
            Text(stringResource(subRes), color = BubbleInkSub, style = Typography.bodyMedium, lineHeight = 21.sp)
        }
        NotifyCheckCircle(selected)
    }
}

@Composable
private fun NotifyCheckCircle(selected: Boolean) {
    Box(Modifier.size(24.dp).background(if (selected) ProtectionGreen else PureWhite, CircleShape).border(2.dp, if (selected) ProtectionGreen else BubbleInkSub.copy(alpha = 0.42f), CircleShape), contentAlignment = Alignment.Center) {
        if (selected) Canvas(Modifier.size(13.dp)) {
            val p = Path().apply { moveTo(size.width * 0.16f, size.height * 0.52f); lineTo(size.width * 0.42f, size.height * 0.78f); lineTo(size.width * 0.86f, size.height * 0.24f) }
            drawPath(p, BubbleCream, style = Stroke(2.4.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
    }
}

@Composable
private fun PrivacyNoteCard() {
    val dash = Modifier.fillMaxWidth().background(BubbleCream, NotifyCardShape).drawBehind {
        val strokePx = 1.5.dp.toPx(); val half = strokePx / 2f
        drawRoundRect(WarningAmber.copy(alpha = 0.42f), Offset(half, half), Size(size.width - strokePx, size.height - strokePx), CornerRadius(16.dp.toPx()), style = Stroke(strokePx, pathEffect = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 5.dp.toPx()))))
    }
    Row(dash.padding(16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.Top) {
        Box(Modifier.size(36.dp).background(WarningAmber.copy(alpha = 0.10f), RoundedCornerShape(10.dp)), contentAlignment = Alignment.Center) { LockGlyph(WarningAmber) }
        Text(stringResource(R.string.setup_privacy), style = Typography.bodyLarge, color = BubbleInkSub, lineHeight = 25.sp)
    }
}

@Composable
private fun BellGlyph(tint: Color) = Canvas(Modifier.size(24.dp)) {
    val w = size.width; val h = size.height; val st = Stroke(2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
    val p = Path().apply { moveTo(w * 0.16f, h * 0.72f); lineTo(w * 0.84f, h * 0.72f); lineTo(w * 0.74f, h * 0.56f); lineTo(w * 0.74f, h * 0.38f); quadraticTo(w * 0.74f, h * 0.15f, w * 0.5f, h * 0.15f); quadraticTo(w * 0.26f, h * 0.15f, w * 0.26f, h * 0.38f); lineTo(w * 0.26f, h * 0.56f); close() }
    drawPath(p, tint, style = st)
    drawArc(tint, 0f, 180f, false, Offset(w * 0.4f, h * 0.72f), Size(w * 0.2f, h * 0.16f), style = st)
}

@Composable
private fun ShieldCheckGlyph(tint: Color) = Canvas(Modifier.size(24.dp)) {
    val w = size.width; val h = size.height; val st = Stroke(2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
    val s = Path().apply { moveTo(w * 0.5f, h * 0.13f); lineTo(w * 0.82f, h * 0.26f); lineTo(w * 0.82f, h * 0.52f); quadraticTo(w * 0.82f, h * 0.76f, w * 0.5f, h * 0.88f); quadraticTo(w * 0.18f, h * 0.76f, w * 0.18f, h * 0.52f); lineTo(w * 0.18f, h * 0.26f); close() }
    val c = Path().apply { moveTo(w * 0.36f, h * 0.50f); lineTo(w * 0.46f, h * 0.60f); lineTo(w * 0.66f, h * 0.39f) }
    drawPath(s, tint, style = st); drawPath(c, tint, style = st)
}

@Composable
private fun LockGlyph(tint: Color) = Canvas(Modifier.size(20.dp)) {
    val w = size.width; val h = size.height; val st = Stroke(1.9.dp.toPx(), cap = StrokeCap.Round)
    drawRoundRect(tint, Offset(w * 0.2f, h * 0.46f), Size(w * 0.6f, h * 0.4f), CornerRadius(3.dp.toPx()), style = st)
    drawArc(tint, 180f, 180f, false, Offset(w * 0.32f, h * 0.18f), Size(w * 0.36f, h * 0.56f), style = st)
}
