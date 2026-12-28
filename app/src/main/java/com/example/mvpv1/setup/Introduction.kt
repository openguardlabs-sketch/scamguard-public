package com.example.mvpv1.setup

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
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

private val RoleCardShape = RoundedCornerShape(16.dp)
private val IconBadgeShape = RoundedCornerShape(14.dp)

/** Finalized S1 Role Selection: two equally neutral white cards, conditional scroll lock, cue pill. */
@Composable
internal fun Flow.RolePickerScreen() {
    val scroll = rememberScrollState()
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
    val pick = { isCaregiver: Boolean, next: Page ->
        tryNavigate(Page.Role) { draft = draft.copy(caregiver = isCaregiver); page = next }
    }
    val bottomPad = if (isScrollable) 76.dp else 28.dp
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val minH = maxHeight
        Column(
            Modifier.fillMaxSize().verticalScroll(scroll, enabled = isScrollable)
                .padding(horizontal = 20.dp).padding(top = 16.dp, bottom = bottomPad),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(Modifier.fillMaxWidth().heightIn(min = (minH - 16.dp - bottomPad).coerceAtLeast(0.dp)), verticalArrangement = Arrangement.Center) {
                RoleHeading()
                Spacer(Modifier.height(32.dp))
                Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    RoleCard(R.string.setup_self, R.string.setup_slow, pair = false) { pick(false, Page.Apps) }
                    RoleCard(R.string.setup_helper, R.string.setup_fast, pair = true) { pick(true, Page.Care) }
                }
            }
        }
        AnimatedVisibility(showCue, enter = fadeIn(tween(180)), exit = fadeOut(tween(180)), modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth()) {
            ScrollCueOverlay(hintRes = R.string.setup_scroll_more) { scrollDown = true }
        }
    }
}

@Composable
private fun RoleHeading() {
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(stringResource(R.string.setup_who), Modifier.semantics { heading() }, color = BubbleInkTitle, fontSize = 28.sp, fontWeight = FontWeight.Bold, lineHeight = 36.sp, textAlign = TextAlign.Center)
        Text(stringResource(R.string.setup_who_hint), color = BubbleInkSub, fontSize = 15.sp, fontWeight = FontWeight.Medium, lineHeight = 24.sp, textAlign = TextAlign.Center)
    }
}

@Composable
private fun RoleCard(title: Int, hint: Int, pair: Boolean, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = RoleCardShape,
        color = PureWhite,
        border = BorderStroke(1.5.dp, BubbleInkSub.copy(alpha = 0.28f)),
        shadowElevation = 2.dp,
        modifier = Modifier.fillMaxWidth().heightIn(min = 104.dp).semantics { role = Role.Button }
    ) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 18.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(Modifier.size(48.dp).background(ProtectionGreen.copy(alpha = 0.10f), IconBadgeShape), contentAlignment = Alignment.Center) {
                RoleOutlineIcon(pair)
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(stringResource(title), color = BubbleInkTitle, fontSize = 19.sp, fontWeight = FontWeight.Bold, lineHeight = 25.sp)
                Text(stringResource(hint), color = BubbleInkSub, fontSize = 15.sp, fontWeight = FontWeight.Medium, lineHeight = 22.sp)
            }
            Canvas(Modifier.size(12.dp, 20.dp)) {
                val p = androidx.compose.ui.graphics.Path().apply {
                    moveTo(size.width * 0.2f, size.height * 0.12f); lineTo(size.width * 0.82f, size.height * 0.5f); lineTo(size.width * 0.2f, size.height * 0.88f)
                }
                drawPath(p, ProtectionGreen, style = Stroke(2.6.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
            }
        }
    }
}

@Composable
private fun RoleOutlineIcon(pair: Boolean) {
    Canvas(Modifier.size(26.dp)) {
        val stroke = Stroke(2.1.dp.toPx(), cap = StrokeCap.Round)
        val w = size.width; val h = size.height
        if (pair) {
            drawCircle(ProtectionGreen, w * 0.135f, Offset(w * 0.37f, h * 0.35f), style = stroke)
            drawArc(ProtectionGreen, 180f, 180f, false, Offset(w * 0.12f, h * 0.56f), androidx.compose.ui.geometry.Size(w * 0.5f, h * 0.5f), style = stroke)
            drawCircle(ProtectionGreen, w * 0.105f, Offset(w * 0.72f, h * 0.39f), style = stroke)
            drawArc(ProtectionGreen, 250f, 110f, false, Offset(w * 0.58f, h * 0.59f), androidx.compose.ui.geometry.Size(w * 0.34f, h * 0.4f), style = stroke)
        } else {
            drawCircle(ProtectionGreen, w * 0.17f, Offset(w * 0.5f, h * 0.33f), style = stroke)
            drawArc(ProtectionGreen, 180f, 180f, false, Offset(w * 0.2f, h * 0.56f), androidx.compose.ui.geometry.Size(w * 0.6f, h * 0.55f), style = stroke)
        }
    }
}
