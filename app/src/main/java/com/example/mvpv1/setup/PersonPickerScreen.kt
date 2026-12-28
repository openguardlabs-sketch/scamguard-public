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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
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

private val TileShape = RoundedCornerShape(16.dp)
private val IconBoxShape = RoundedCornerShape(12.dp)

private enum class PersonIcon { PAIR, PERSON, HOME, HEART, CHAT, DOTS }

private val personIcons = listOf(
    PersonIcon.PAIR, PersonIcon.PERSON, PersonIcon.PERSON, PersonIcon.HOME,
    PersonIcon.HOME, PersonIcon.HEART, PersonIcon.CHAT, PersonIcon.DOTS
)

/** Finalized E2 (2/6): compact 2x4 square tiles with progress bar, check badge, and scroll cue. */
@Composable
internal fun Flow.PersonPickerScreen() {
    val scroll = rememberScrollState()
    var scrollDown by remember { mutableStateOf(false) }
    val isScrollable by remember { derivedStateOf { scroll.maxValue in 1 until Int.MAX_VALUE } }
    val showCue by remember { derivedStateOf { isScrollable && scroll.value < scroll.maxValue - 24 } }
    LaunchedEffect(scrollDown) {
        if (scrollDown) {
            try { scroll.animateScrollTo(scroll.maxValue, tween(380)) } finally { scrollDown = false }
        }
    }
    val selected = draft.relationship.takeIf { it in people.indices }
    val bottomPad = if (isScrollable) 84.dp else 24.dp

    Column(Modifier.fillMaxSize()) {
        StepBar(progress = 2f / 6f)
        BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
            val cols = if (LocalDensity.current.fontScale > 1.3f || maxWidth < 360.dp) 1 else 2
            Column(
                Modifier.fillMaxSize().verticalScroll(scroll, enabled = isScrollable)
                    .padding(horizontal = 20.dp).padding(top = 16.dp, bottom = bottomPad)
            ) {
                PersonHeading()
                Spacer(Modifier.height(18.dp))
                Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    people.indices.chunked(cols).forEach { row ->
                        Row(Modifier.fillMaxWidth().height(IntrinsicSize.Max), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            row.forEach { idx ->
                                PersonTile(
                                    labelRes = people[idx],
                                    icon = personIcons[idx],
                                    selected = selected == idx,
                                    modifier = Modifier.weight(1f).fillMaxHeight()
                                ) { selectRelationship(idx) }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(18.dp))
                SelectionHint(selected)
                Spacer(Modifier.height(10.dp))
                NextButton(enabled = selected != null) {
                    tryNavigate(Page.Person) { page = Page.Phone }
                }
            }
            androidx.compose.animation.AnimatedVisibility(showCue, enter = fadeIn(tween(180)), exit = fadeOut(tween(180)), modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth()) {
                ScrollCueOverlay(hintRes = R.string.setup_scroll_more) { scrollDown = true }
            }
        }
    }
}

@Composable
private fun StepBar(progress: Float) {
    Box(Modifier.fillMaxWidth().padding(horizontal = 20.dp).height(4.dp).clip(RoundedCornerShape(2.dp)).background(ProtectionGreen.copy(alpha = 0.14f))) {
        Box(Modifier.fillMaxWidth(progress).fillMaxHeight().background(ProtectionGreen, RoundedCornerShape(2.dp)))
    }
}

@Composable
private fun PersonHeading() {
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(stringResource(R.string.setup_person), Modifier.semantics { heading() }, color = BubbleInkTitle, fontSize = 24.sp, fontWeight = FontWeight.Bold, lineHeight = 31.sp, textAlign = TextAlign.Center)
        Text(stringResource(R.string.setup_person_hint), color = BubbleInkSub, fontSize = 14.sp, fontWeight = FontWeight.Medium, lineHeight = 21.sp, textAlign = TextAlign.Center)
    }
}

@Composable
private fun PersonTile(labelRes: Int, icon: PersonIcon, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val border = if (selected) ProtectionGreen else BubbleInkSub.copy(alpha = 0.24f)
    val bg = if (selected) ProtectionGreen.copy(alpha = 0.09f) else PureWhite
    Box(
        modifier.heightIn(min = 96.dp).clip(TileShape).background(bg)
            .border(if (selected) 2.dp else 1.5.dp, border, TileShape)
            .selectable(selected, role = Role.RadioButton, onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 12.dp)
    ) {
        if (selected) TileCheck(Modifier.align(Alignment.TopEnd))
        Column(Modifier.fillMaxWidth().align(Alignment.Center), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(Modifier.size(38.dp).background(if (selected) ProtectionGreen.copy(alpha = 0.14f) else BubbleInkSub.copy(alpha = 0.07f), IconBoxShape), contentAlignment = Alignment.Center) {
                Canvas(Modifier.size(22.dp)) { iconDrawers[icon]?.invoke(this, if (selected) ProtectionGreen else BubbleInkSub) }
            }
            Text(stringResource(labelRes), color = BubbleInkTitle, fontSize = 16.sp, fontWeight = FontWeight.Bold, lineHeight = 21.sp, textAlign = TextAlign.Center)
        }
    }
}

@Composable
private fun TileCheck(modifier: Modifier) {
    Box(modifier.size(20.dp).background(ProtectionGreen, CircleShape), contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(11.dp)) {
            val p = Path().apply { moveTo(size.width * 0.16f, size.height * 0.52f); lineTo(size.width * 0.42f, size.height * 0.78f); lineTo(size.width * 0.86f, size.height * 0.24f) }
            drawPath(p, BubbleCream, style = Stroke(2.2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
    }
}

@Composable
private fun NextButton(enabled: Boolean, onClick: () -> Unit) {
    Surface(
        onClick = onClick, enabled = enabled, shape = TileShape,
        color = if (enabled) ProtectionGreen else PathCream,
        modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp).semantics { role = Role.Button }
    ) {
        Box(Modifier.padding(14.dp), contentAlignment = Alignment.Center) {
            Text(stringResource(R.string.setup_next), color = if (enabled) PureWhite else BubbleInkSub, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun SelectionHint(selected: Int?) {
    val text = if (selected != null) stringResource(R.string.setup_person_selected_hint, stringResource(people[selected]))
    else stringResource(R.string.setup_person_pick_hint)
    Text(text, Modifier.fillMaxWidth(), color = BubbleInkSub, fontSize = 13.sp, fontWeight = FontWeight.Medium, textAlign = TextAlign.Center)
}

private val iconDrawers: Map<PersonIcon, DrawScope.(Color) -> Unit> = mapOf(
    PersonIcon.PAIR to { ink ->
        val st = Stroke(1.9.dp.toPx(), cap = StrokeCap.Round)
        drawCircle(ink, size.width * 0.13f, Offset(size.width * 0.37f, size.height * 0.33f), style = st)
        drawCircle(ink, size.width * 0.10f, Offset(size.width * 0.70f, size.height * 0.38f), style = st)
        drawArc(ink, 180f, 180f, false, Offset(size.width * 0.16f, size.height * 0.56f), Size(size.width * 0.42f, size.height * 0.42f), style = st)
        drawArc(ink, 210f, 140f, false, Offset(size.width * 0.54f, size.height * 0.61f), Size(size.width * 0.34f, size.height * 0.34f), style = st)
    },
    PersonIcon.PERSON to { ink ->
        val st = Stroke(1.9.dp.toPx(), cap = StrokeCap.Round)
        drawCircle(ink, size.width * 0.15f, Offset(size.width * 0.5f, size.height * 0.34f), style = st)
        drawArc(ink, 180f, 180f, false, Offset(size.width * 0.22f, size.height * 0.56f), Size(size.width * 0.56f, size.height * 0.48f), style = st)
    },
    PersonIcon.HOME to { ink ->
        val st = Stroke(1.9.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        val roof = Path().apply { moveTo(size.width * 0.16f, size.height * 0.48f); lineTo(size.width * 0.5f, size.height * 0.2f); lineTo(size.width * 0.84f, size.height * 0.48f) }
        val wall = Path().apply { moveTo(size.width * 0.26f, size.height * 0.44f); lineTo(size.width * 0.26f, size.height * 0.8f); lineTo(size.width * 0.74f, size.height * 0.8f); lineTo(size.width * 0.74f, size.height * 0.44f) }
        drawPath(roof, ink, style = st); drawPath(wall, ink, style = st)
    },
    PersonIcon.HEART to { ink ->
        val w = size.width; val h = size.height
        val p = Path().apply {
            moveTo(w * 0.5f, h * 0.80f)
            cubicTo(w * 0.16f, h * 0.58f, w * 0.14f, h * 0.26f, w * 0.35f, h * 0.26f)
            cubicTo(w * 0.44f, h * 0.26f, w * 0.5f, h * 0.35f, w * 0.5f, h * 0.35f)
            cubicTo(w * 0.5f, h * 0.35f, w * 0.56f, h * 0.26f, w * 0.65f, h * 0.26f)
            cubicTo(w * 0.86f, h * 0.26f, w * 0.84f, h * 0.58f, w * 0.5f, h * 0.80f)
            close()
        }
        drawPath(p, ink, style = Stroke(1.9.dp.toPx(), join = StrokeJoin.Round))
    },
    PersonIcon.CHAT to { ink ->
        val w = size.width; val h = size.height
        val p = Path().apply { moveTo(w * 0.18f, h * 0.22f); lineTo(w * 0.82f, h * 0.22f); lineTo(w * 0.82f, h * 0.68f); lineTo(w * 0.46f, h * 0.68f); lineTo(w * 0.24f, h * 0.84f); lineTo(w * 0.24f, h * 0.68f); lineTo(w * 0.18f, h * 0.68f); close() }
        drawPath(p, ink, style = Stroke(1.9.dp.toPx(), join = StrokeJoin.Round))
    },
    PersonIcon.DOTS to { ink ->
        val r = size.width * 0.07f
        listOf(0.27f, 0.5f, 0.73f).forEach { x -> drawCircle(ink, r, Offset(size.width * x, size.height * 0.5f)) }
    }
)
