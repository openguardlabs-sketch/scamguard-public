package com.example.mvpv1.setup

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.mvpv1.R
import com.example.mvpv1.ui.theme.*

private val AppCardShape = RoundedCornerShape(16.dp)
private val CheckShape = RoundedCornerShape(6.dp)
private const val MAX_INPUT_FIELD_LEN = 64

/** Finalized E1 (1/6): multi-select JP apps + RAM-only allowlist alias matcher + scaled scroll cue. */
@Composable
internal fun Flow.AppsPickerScreen() {
    val scroll = rememberScrollState()
    val keyboard = LocalSoftwareKeyboardController.current
    val focus = LocalFocusManager.current
    var queryState by remember { mutableStateOf(TextFieldValue("")) } // RAM-only; cleared on pick/nav, never persisted.
    var revealedMask by rememberSaveable { mutableIntStateOf(0) }
    var confirmZero by rememberSaveable { mutableStateOf(false) }
    var scrollDown by remember { mutableStateOf(false) }
    val isScrollable by remember { derivedStateOf { scroll.maxValue in 1 until Int.MAX_VALUE } }
    val showCue by remember { derivedStateOf { isScrollable && scroll.value < scroll.maxValue - 24 } }
    LaunchedEffect(scrollDown) {
        if (scrollDown) {
            try {
                scroll.animateScrollTo(scroll.maxValue, tween(380))
            } finally {
                scrollDown = false
            }
        }
    }
    val hideIme = {
        focus.clearFocus()
        keyboard?.hide()
    }
    val proceed = {
        hideIme()
        queryState = TextFieldValue("")
        tryNavigate(Page.Apps) { page = Page.Person }
    }
    val shown = WatchApp.entries.filter { it.defaultVisible || (revealedMask and it.bit) != 0 || (draft.apps and it.bit) != 0 }
    val matches = remember(queryState.text) { matchWatchApps(queryState.text) }
    val bottomPad = if (isScrollable) 88.dp else 36.dp

    Column(Modifier.fillMaxSize()) {
        Box(Modifier.fillMaxWidth().padding(horizontal = 20.dp).height(4.dp).clip(RoundedCornerShape(2.dp)).background(ProtectionGreen.copy(alpha = 0.14f))) {
            Box(Modifier.fillMaxWidth(1f / 6f).fillMaxHeight().background(ProtectionGreen, RoundedCornerShape(2.dp)))
        }
        Box(Modifier.weight(1f).fillMaxWidth()) {
            Column(Modifier.fillMaxSize().verticalScroll(scroll, enabled = isScrollable).padding(horizontal = 20.dp).padding(top = 18.dp, bottom = bottomPad)) {
                AppsHeading()
                Spacer(Modifier.height(22.dp))
                Text(stringResource(R.string.setup_apps_popular), color = ProtectionGreen, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(10.dp))
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    shown.forEach { app ->
                        AppCheckCard(app, (draft.apps and app.bit) != 0) { draft = draft.copy(apps = draft.apps xor app.bit) }
                    }
                }
                Spacer(Modifier.height(20.dp))
                AliasMatcherCard(
                    query = queryState,
                    matches = matches,
                    appsMask = draft.apps,
                    onQuery = { next ->
                        val clipped = next.text.take(MAX_INPUT_FIELD_LEN)
                        queryState = if (clipped.length == next.text.length) next else next.copy(text = clipped, selection = androidx.compose.ui.text.TextRange(clipped.length))
                    }
                ) { picked ->
                    hideIme()
                    draft = draft.copy(apps = draft.apps or picked.bit)
                    revealedMask = revealedMask or picked.bit
                    queryState = TextFieldValue("")
                }
                if (draft.apps == 0) ZeroAppsWarning()
                Spacer(Modifier.height(24.dp))
                Surface(
                    onClick = {
                        if (draft.apps == 0) {
                            hideIme()
                            confirmZero = true
                        } else {
                            proceed()
                        }
                    },
                    shape = AppCardShape, color = ProtectionGreen,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp).semantics { role = Role.Button }
                ) {
                    Box(Modifier.padding(14.dp), contentAlignment = Alignment.Center) {
                        Text(stringResource(R.string.setup_next), color = PureWhite, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
            androidx.compose.animation.AnimatedVisibility(showCue, enter = fadeIn(tween(180)), exit = fadeOut(tween(180)), modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth()) {
                ScrollCueOverlay { scrollDown = true }
            }
        }
    }
    if (confirmZero) {
        AlertDialog(
            onDismissRequest = { confirmZero = false },
            text = { Text(stringResource(R.string.setup_apps_zero_dialog)) },
            confirmButton = {
                TextButton(onClick = { confirmZero = false; proceed() }) {
                    Text(stringResource(R.string.setup_apps_zero_proceed))
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmZero = false }) {
                    Text(stringResource(R.string.setup_apps_zero_pick))
                }
            }
        )
    }
}

@Composable
private fun AppsHeading() {
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(stringResource(R.string.setup_apps), Modifier.semantics { heading() }, color = BubbleInkTitle, fontSize = 28.sp, fontWeight = FontWeight.Bold, lineHeight = 36.sp, textAlign = TextAlign.Center)
        Text(stringResource(R.string.setup_apps_hint), color = BubbleInkSub, fontSize = 15.sp, fontWeight = FontWeight.Medium, lineHeight = 23.sp, textAlign = TextAlign.Center)
    }
}

@Composable
private fun AppCheckCard(app: WatchApp, checked: Boolean, onToggle: () -> Unit) {
    val border = if (checked) ProtectionGreen else BubbleInkSub.copy(alpha = 0.28f)
    Row(
        Modifier.fillMaxWidth().heightIn(min = 64.dp).clip(AppCardShape)
            .background(if (checked) ProtectionGreen.copy(alpha = 0.09f) else PureWhite)
            .border(if (checked) 2.dp else 1.5.dp, border, AppCardShape)
            .toggleable(checked, role = Role.Checkbox) { onToggle() }
            .padding(horizontal = 16.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(Modifier.size(24.dp).background(if (checked) ProtectionGreen else PureWhite, CheckShape).border(2.dp, if (checked) ProtectionGreen else BubbleInkSub, CheckShape), contentAlignment = Alignment.Center) {
            if (checked) Canvas(Modifier.size(14.dp)) {
                val p = Path().apply { moveTo(size.width * 0.14f, size.height * 0.52f); lineTo(size.width * 0.42f, size.height * 0.8f); lineTo(size.width * 0.88f, size.height * 0.22f) }
                drawPath(p, BubbleCream, style = Stroke(2.6.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
            }
        }
        GenericAppBadge(Color(app.colorHex), app.isMail)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(stringResource(app.nameRes), color = BubbleInkTitle, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            Text(stringResource(app.descRes), color = BubbleInkSub, fontSize = 13.sp, fontWeight = FontWeight.Medium)
        }
    }
}

@Composable
private fun GenericAppBadge(tint: Color, isMail: Boolean) {
    Box(Modifier.size(36.dp).background(tint, RoundedCornerShape(10.dp)), contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(20.dp)) {
            val w = size.width; val h = size.height
            if (isMail) {
                drawRoundRect(PureWhite, Offset(w * 0.08f, h * 0.2f), Size(w * 0.84f, h * 0.6f), CornerRadius(w * 0.1f), style = Stroke(1.9.dp.toPx()))
                val flap = Path().apply { moveTo(w * 0.12f, h * 0.26f); lineTo(w * 0.5f, h * 0.56f); lineTo(w * 0.88f, h * 0.26f) }
                drawPath(flap, PureWhite, style = Stroke(1.9.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
            } else {
                val bubble = Path().apply { moveTo(w * 0.12f, h * 0.18f); lineTo(w * 0.88f, h * 0.18f); lineTo(w * 0.88f, h * 0.72f); lineTo(w * 0.42f, h * 0.72f); lineTo(w * 0.18f, h * 0.9f); lineTo(w * 0.18f, h * 0.72f); lineTo(w * 0.12f, h * 0.72f); close() }
                drawPath(bubble, PureWhite, style = Stroke(1.9.dp.toPx(), join = StrokeJoin.Round))
            }
        }
    }
}

@Composable
private fun AliasMatcherCard(
    query: TextFieldValue,
    matches: List<WatchApp>,
    appsMask: Int,
    onQuery: (TextFieldValue) -> Unit,
    onPick: (WatchApp) -> Unit
) {
    val dash = Modifier.fillMaxWidth().background(BubbleCream, AppCardShape).drawBehind {
        val strokePx = 1.5.dp.toPx()
        val half = strokePx / 2f
        drawRoundRect(
            color = ProtectionGreen.copy(alpha = 0.34f),
            topLeft = Offset(half, half),
            size = Size(size.width - strokePx, size.height - strokePx),
            cornerRadius = CornerRadius(16.dp.toPx()),
            style = Stroke(strokePx, pathEffect = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 5.dp.toPx())))
        )
    }
    Column(dash.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(stringResource(R.string.setup_apps_search_label), color = BubbleInkTitle, fontSize = 14.sp, fontWeight = FontWeight.Bold)
        OutlinedTextField(
            value = query, onValueChange = onQuery, singleLine = true, modifier = Modifier.fillMaxWidth(),
            placeholder = { Text(stringResource(R.string.setup_apps_search_hint)) },
            trailingIcon = { if (query.text.isNotEmpty()) TextButton(onClick = { onQuery(TextFieldValue("")) }) { Text(stringResource(R.string.setup_apps_clear)) } }
        )
        if (query.text.isNotBlank() && matches.isEmpty()) {
            Text(stringResource(R.string.setup_apps_no_match), color = WarningAmber, fontSize = 13.sp, fontWeight = FontWeight.Medium)
        }
        matches.forEach { app ->
            val added = (appsMask and app.bit) != 0
            Surface(onClick = { onPick(app) }, shape = RoundedCornerShape(12.dp), color = if (added) ProtectionGreen.copy(alpha = 0.09f) else PureWhite, border = BorderStroke(1.5.dp, ProtectionGreen), modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                Row(Modifier.padding(horizontal = 12.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    GenericAppBadge(Color(app.colorHex), app.isMail)
                    Text(stringResource(app.nameRes), Modifier.weight(1f), color = BubbleInkTitle, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    Text(stringResource(if (added) R.string.setup_apps_added else R.string.setup_apps_add), color = ProtectionGreen, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
        Text(stringResource(R.string.setup_apps_search_safe), color = BubbleInkSub, fontSize = 12.sp)
    }
}

@Composable
private fun ZeroAppsWarning() {
    Spacer(Modifier.height(16.dp))
    val dash = Modifier.fillMaxWidth().background(BubbleCream, RoundedCornerShape(14.dp)).drawBehind {
        val strokePx = 1.5.dp.toPx()
        val half = strokePx / 2f
        drawRoundRect(
            color = WarningAmber.copy(alpha = 0.45f),
            topLeft = Offset(half, half),
            size = Size(size.width - strokePx, size.height - strokePx),
            cornerRadius = CornerRadius(14.dp.toPx()),
            style = Stroke(strokePx, pathEffect = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 5.dp.toPx())))
        )
    }
    Box(dash.padding(14.dp), contentAlignment = Alignment.Center) {
        Text(stringResource(R.string.setup_apps_zero_warning), color = WarningAmber, fontSize = 14.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
    }
}
