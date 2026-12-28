package com.example.mvpv1.setup

import android.animation.ValueAnimator
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.mvpv1.R
import com.example.mvpv1.ui.theme.*

private val CardShape = RoundedCornerShape(16.dp)

/** Finalized S0.5 font picker: Live Sample Card, conditional scroll lock, reduced-motion-safe cue pill. */
@Composable
internal fun Flow.SizePickerScreen(rawSystemScale: Float) {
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
    val bottomPad = if (isScrollable) 76.dp else 28.dp
    val isCapped = rawSystemScale * fontScale(draft.tier) > 2f

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val minH = maxHeight
        Column(
            Modifier.fillMaxSize().verticalScroll(scroll, enabled = isScrollable)
                .padding(horizontal = 20.dp).padding(top = 16.dp, bottom = bottomPad),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(Modifier.fillMaxWidth().heightIn(min = (minH - 16.dp - bottomPad).coerceAtLeast(0.dp)), verticalArrangement = Arrangement.Center) {
                SizeHeading()
                Spacer(Modifier.height(24.dp))
                LiveSampleCard()
                Spacer(Modifier.height(24.dp))
                TierRadioGroup(draft.tier, rawSystemScale) { draft = draft.copy(tier = it) }
                if (isCapped) {
                    Spacer(Modifier.height(10.dp))
                    Text(
                        stringResource(R.string.setup_font_capped),
                        color = BubbleInkSub, fontSize = 13.sp, fontWeight = FontWeight.Medium,
                        textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth()
                    )
                }
                Spacer(Modifier.height(28.dp))
                ProceedButton { tryNavigate(Page.Size) { choseSize = true; page = Page.Role } }
            }
        }
        AnimatedVisibility(
            visible = showCue,
            enter = fadeIn(tween(180)),
            exit = fadeOut(tween(180)),
            modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth()
        ) {
            ScrollCueOverlay { scrollDown = true }
        }
    }
}

@Composable
private fun SizeHeading() {
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            stringResource(R.string.setup_font), Modifier.semantics { heading() },
            color = BubbleInkTitle, fontSize = 28.sp, fontWeight = FontWeight.Bold,
            lineHeight = 36.sp, textAlign = TextAlign.Center
        )
        Text(
            stringResource(R.string.setup_font_hint),
            color = BubbleInkSub, fontSize = 15.sp, fontWeight = FontWeight.Medium,
            lineHeight = 24.sp, textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun LiveSampleCard() {
    val dashMod = Modifier.fillMaxWidth().background(BubbleCream, CardShape).drawBehind {
        val strokePx = 1.5.dp.toPx()
        val half = strokePx / 2f
        val effect = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 5.dp.toPx()))
        drawRoundRect(
            color = ProtectionGreen.copy(alpha = 0.30f),
            topLeft = Offset(half, half),
            size = Size(size.width - strokePx, size.height - strokePx),
            cornerRadius = CornerRadius(16.dp.toPx()),
            style = Stroke(strokePx, pathEffect = effect)
        )
    }
    Column(
        dashMod.padding(horizontal = 20.dp, vertical = 18.dp).semantics { liveRegion = LiveRegionMode.Polite },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(stringResource(R.string.setup_sample_tag), color = ProtectionGreen, fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.7.sp)
        Text(stringResource(R.string.setup_sample_text), color = BubbleInkTitle, fontSize = 16.sp, fontWeight = FontWeight.Medium, lineHeight = 25.sp, textAlign = TextAlign.Center)
    }
}

@Composable
private fun TierRadioGroup(selectedTier: Int, rawSystemScale: Float, onSelect: (Int) -> Unit) {
    val current = LocalDensity.current
    val baseScale = rawSystemScale.coerceAtLeast(1f)
    val tiers = listOf(0 to R.string.setup_normal, 1 to R.string.setup_large, 2 to R.string.setup_largest)
    CompositionLocalProvider(LocalDensity provides Density(current.density, baseScale)) {
        Column(Modifier.fillMaxWidth().selectableGroup(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            tiers.forEach { (tier, labelId) ->
                val selected = selectedTier == tier
                val borderColor = if (selected) ProtectionGreen else BubbleInkSub.copy(alpha = 0.28f)
                val bg = if (selected) ProtectionGreen.copy(alpha = 0.09f) else PureWhite
                Row(
                    Modifier.fillMaxWidth().heightIn(min = 60.dp).clip(CardShape)
                        .background(bg).border(if (selected) 2.dp else 1.5.dp, borderColor, CardShape)
                        .selectable(selected = selected, role = Role.RadioButton) { onSelect(tier) }
                        .padding(horizontal = 18.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(Modifier.size(24.dp).border(2.dp, if (selected) ProtectionGreen else BubbleInkSub, CircleShape), contentAlignment = Alignment.Center) {
                        if (selected) Box(Modifier.size(12.dp).background(ProtectionGreen, CircleShape))
                    }
                    val effective = (baseScale * fontScale(tier)).coerceAtMost(2f)
                    val previewSp = (18f * (effective / baseScale)).sp
                    Text(stringResource(labelId), Modifier.weight(1f), color = BubbleInkTitle, fontSize = previewSp, fontWeight = FontWeight.Bold)
                    Text("${fontScale(tier)}×", color = if (selected) ProtectionGreen else BubbleInkSub, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun ProceedButton(onClick: () -> Unit) {
    Surface(onClick = onClick, shape = CardShape, color = ProtectionGreen, modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp).semantics { role = Role.Button }) {
        Box(Modifier.padding(horizontal = 16.dp, vertical = 12.dp), contentAlignment = Alignment.Center) {
            Text(stringResource(R.string.setup_proceed), color = PureWhite, fontSize = 18.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
        }
    }
}

@Composable
internal fun ScrollCueOverlay(hintRes: Int = R.string.setup_scroll_hint, onTap: () -> Unit) {
    val density = LocalDensity.current
    if (WindowInsets.ime.getBottom(density) > 0) return
    val animOn = remember { ValueAnimator.areAnimatorsEnabled() }
    val bob = if (animOn) {
        rememberInfiniteTransition(label = "cueBob").animateFloat(
            0f, 5f, infiniteRepeatable(tween(900, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "bobY"
        ).value
    } else 0f
    Box(
        Modifier.fillMaxWidth().heightIn(min = 74.dp)
            .background(Brush.verticalGradient(0f to Color.Transparent, 0.56f to WashiCream.copy(alpha = 0.92f), 1f to WashiCream))
            .padding(top = 18.dp, bottom = 10.dp),
        contentAlignment = Alignment.BottomCenter
    ) {
        Surface(
            onClick = onTap,
            shape = CircleShape,
            color = BubbleCream,
            border = BorderStroke(1.5.dp, ProtectionGreen),
            shadowElevation = 4.dp,
            modifier = Modifier.graphicsLayer { translationY = with(density) { bob.dp.toPx() } }.semantics { role = Role.Button }.heightIn(min = 48.dp)
        ) {
            Row(Modifier.padding(horizontal = 18.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                Canvas(Modifier.size(18.dp)) {
                    val p = androidx.compose.ui.graphics.Path().apply {
                        moveTo(size.width * 0.22f, size.height * 0.36f)
                        lineTo(size.width * 0.5f, size.height * 0.66f)
                        lineTo(size.width * 0.78f, size.height * 0.36f)
                    }
                    drawPath(p, ProtectionGreen, style = Stroke(2.4.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
                }
                Text(stringResource(hintRes), color = ProtectionGreen, fontSize = 14.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}
