package com.example.mvpv1.setup

import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.mvpv1.R
import com.example.mvpv1.ui.theme.*

private val CardShape = RoundedCornerShape(16.dp)
private val FieldShape = RoundedCornerShape(12.dp)
private val ButtonShape = RoundedCornerShape(14.dp)

private val phoneIssueMessages = mapOf(
    PhoneIssue.TOO_SHORT to R.string.setup_phone_err_short,
    PhoneIssue.TOO_LONG to R.string.setup_phone_err_long,
    PhoneIssue.BAD_PREFIX to R.string.setup_phone_err_prefix,
    PhoneIssue.REPEATED to R.string.setup_phone_err_repeated,
    PhoneIssue.BAD_FORMAT to R.string.setup_phone_err_format
)

/** Finalized E3 (3/6): digits-only phone input, strict offline check, privacy warning, balanced layout. */
@Composable
internal fun Flow.PhoneNumberScreen(actions: SetupActions) {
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
    var rejectedPaste by remember { mutableStateOf(false) }
    val check = remember(draft.phone) { validatePhone(draft.phone) }
    val canContinue = check.isValid && !rejectedPaste
    val bottomPad = if (isScrollable) 96.dp else 24.dp

    Column(Modifier.fillMaxSize()) {
        PhoneStepBar(3f / 6f)
        BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
            val minContentH = (maxHeight - 26.dp - bottomPad).coerceAtLeast(0.dp)
            Column(
                Modifier.fillMaxSize().verticalScroll(scroll, enabled = isScrollable)
                    .padding(horizontal = 20.dp).padding(top = 26.dp, bottom = bottomPad)
            ) {
                Column(Modifier.fillMaxWidth().heightIn(min = minContentH), verticalArrangement = Arrangement.SpaceBetween) {
                    Column(verticalArrangement = Arrangement.spacedBy(20.dp)) {
                        PhoneHeading(personName)
                        PhoneInputCard(
                            value = draft.phone,
                            check = check,
                            rejectedPaste = rejectedPaste,
                            onValueChange = { raw ->
                                val filtered = filterPhoneDigits(raw)
                                if (filtered == null) {
                                    rejectedPaste = true
                                } else {
                                    rejectedPaste = false
                                    draft = draft.copy(phone = filtered)
                                }
                            },
                            onClear = {
                                rejectedPaste = false
                                draft = draft.copy(phone = "")
                            }
                        )
                        ReassuranceCard(dialEnabled = true) { actions.dial(check.normalized.orEmpty()) }
                    }
                    PhoneBottomActions(
                        nextEnabled = canContinue,
                        onNext = { tryNavigate(Page.Phone) { page = Page.Notify } },
                        onSkip = { tryNavigate(Page.Phone) { rejectedPaste = false; draft = draft.copy(phone = ""); page = Page.Notify } }
                    )
                }
            }
            androidx.compose.animation.AnimatedVisibility(showCue, enter = fadeIn(tween(180)), exit = fadeOut(tween(180)), modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth()) {
                ScrollCueOverlay(hintRes = R.string.setup_scroll_more) { scrollDown = true }
            }
        }
    }
}

@Composable
private fun PhoneStepBar(progress: Float) {
    Box(Modifier.fillMaxWidth().padding(horizontal = 20.dp).height(4.dp).clip(RoundedCornerShape(2.dp)).background(ProtectionGreen.copy(alpha = 0.14f))) {
        Box(Modifier.fillMaxWidth(progress).fillMaxHeight().background(ProtectionGreen, RoundedCornerShape(2.dp)))
    }
}

@Composable
private fun PhoneHeading(personName: String) {
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(stringResource(R.string.setup_number, personName), Modifier.semantics { heading() }, color = BubbleInkTitle, fontSize = 28.sp, fontWeight = FontWeight.Bold, lineHeight = 36.sp, letterSpacing = 0.2.sp, textAlign = TextAlign.Center)
        Text(stringResource(R.string.setup_phone_sub), style = Typography.bodyLarge, color = BubbleInkSub, textAlign = TextAlign.Center)
    }
}

@Composable
private fun PhoneInputCard(value: String, check: PhoneCheck, rejectedPaste: Boolean, onValueChange: (String) -> Unit, onClear: () -> Unit) {
    val isInvalid = !check.isValid || rejectedPaste
    Surface(shape = CardShape, color = PureWhite, border = BorderStroke(1.5.dp, BubbleInkSub.copy(alpha = 0.22f)), shadowElevation = 2.dp, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(horizontal = 16.dp, vertical = 18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Text(stringResource(R.string.setup_phone), color = ProtectionGreen, style = Typography.bodyLarge, fontWeight = FontWeight.Bold)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (value.isNotEmpty()) TextButton(onClick = onClear) { Text(stringResource(R.string.setup_apps_clear), color = BubbleInkSub, style = Typography.labelLarge) }
                    Box(Modifier.background(ProtectionGreen.copy(alpha = 0.10f), RoundedCornerShape(999.dp)).padding(horizontal = 10.dp, vertical = 3.dp)) {
                        Text(stringResource(R.string.setup_phone_optional), color = ProtectionGreen, style = Typography.labelLarge)
                    }
                }
            }
            OutlinedTextField(
                value = value,
                onValueChange = onValueChange,
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                isError = isInvalid,
                shape = FieldShape,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                placeholder = { Text(stringResource(R.string.setup_example), fontSize = 20.sp, color = BubbleInkSub) },
                textStyle = Typography.titleLarge.copy(fontSize = 22.sp, letterSpacing = 0.4.sp, color = BubbleInkTitle),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = WashiCream,
                    unfocusedContainerColor = WashiCream,
                    errorContainerColor = WashiCream,
                    focusedBorderColor = ProtectionGreen,
                    unfocusedBorderColor = if (check.normalized != null) ProtectionGreen else ProtectionGreen.copy(alpha = 0.38f),
                    errorBorderColor = WarningTerracotta
                )
            )
            PhoneFeedback(check, rejectedPaste)
        }
    }
}

@Composable
private fun PhoneFeedback(check: PhoneCheck, rejectedPaste: Boolean) {
    if (rejectedPaste) {
        Text(stringResource(R.string.setup_phone_rejected_paste), color = WarningTerracotta, style = Typography.bodyMedium, fontWeight = FontWeight.Bold)
        return
    }
    if (check.normalized != null) {
        Text(stringResource(R.string.setup_phone_valid), color = ProtectionGreen, style = Typography.bodyMedium, fontWeight = FontWeight.Bold)
        return
    }
    val msgRes = phoneIssueMessages[check.issue] ?: return
    Text(stringResource(msgRes), color = WarningTerracotta, style = Typography.bodyMedium, fontWeight = FontWeight.Bold)
}

@Composable
private fun ReassuranceCard(dialEnabled: Boolean, onDial: () -> Unit) {
    val dash = Modifier.fillMaxWidth().background(BubbleCream, CardShape).drawBehind {
        val strokePx = 1.5.dp.toPx(); val half = strokePx / 2f
        drawRoundRect(WarningAmber.copy(alpha = 0.42f), Offset(half, half), Size(size.width - strokePx, size.height - strokePx), CornerRadius(16.dp.toPx()), style = Stroke(strokePx, pathEffect = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 5.dp.toPx()))))
    }
    Column(dash.padding(horizontal = 16.dp, vertical = 18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.Top) {
            Box(Modifier.size(36.dp).background(WarningAmber.copy(alpha = 0.10f), RoundedCornerShape(10.dp)), contentAlignment = Alignment.Center) { PhoneGlyph(WarningAmber) }
            Text(stringResource(R.string.setup_reassure), style = Typography.bodyLarge, color = BubbleInkSub, lineHeight = 25.sp)
        }
        Surface(
            onClick = onDial, enabled = dialEnabled, shape = ButtonShape, color = PureWhite,
            border = BorderStroke(1.5.dp, if (dialEnabled) ProtectionGreen else BubbleInkSub.copy(alpha = 0.35f)),
            modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp).semantics { role = Role.Button }
        ) {
            Row(Modifier.padding(horizontal = 14.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
                PhoneGlyph(if (dialEnabled) ProtectionGreen else BubbleInkSub)
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.setup_dial), style = Typography.titleMedium, color = if (dialEnabled) ProtectionGreen else BubbleInkSub)
            }
        }
    }
}

@Composable
private fun PhoneBottomActions(nextEnabled: Boolean, onNext: () -> Unit, onSkip: () -> Unit) {
    Column(Modifier.padding(top = 20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Surface(onClick = onNext, enabled = nextEnabled, shape = CardShape, color = if (nextEnabled) ProtectionGreen else PathCream, modifier = Modifier.fillMaxWidth().heightIn(min = 60.dp).semantics { role = Role.Button }) {
            Box(Modifier.padding(14.dp), contentAlignment = Alignment.Center) {
                Text(stringResource(R.string.setup_next), style = Typography.titleLarge, color = if (nextEnabled) PureWhite else BubbleInkSub)
            }
        }
        TextButton(onClick = onSkip, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
            Text(stringResource(R.string.setup_skip), color = ProtectionGreen, fontSize = 17.sp, fontWeight = FontWeight.Bold, textDecoration = TextDecoration.Underline)
        }
    }
}

@Composable
private fun PhoneGlyph(tint: Color) {
    Canvas(Modifier.size(20.dp)) {
        val w = size.width; val h = size.height
        val p = Path().apply {
            moveTo(w * 0.22f, h * 0.16f); lineTo(w * 0.38f, h * 0.16f); lineTo(w * 0.44f, h * 0.36f); lineTo(w * 0.34f, h * 0.44f)
            quadraticTo(w * 0.44f, h * 0.62f, w * 0.58f, h * 0.68f)
            lineTo(w * 0.66f, h * 0.58f); lineTo(w * 0.84f, h * 0.64f); lineTo(w * 0.84f, h * 0.80f)
            quadraticTo(w * 0.72f, h * 0.88f, w * 0.50f, h * 0.78f)
            quadraticTo(w * 0.20f, h * 0.60f, w * 0.14f, h * 0.28f)
            close()
        }
        drawPath(p, tint, style = Stroke(1.9.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}
