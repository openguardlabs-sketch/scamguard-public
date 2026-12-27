package com.example.mvpv1.ui.home

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.mvpv1.ui.theme.BubbleCream
import com.example.mvpv1.ui.theme.SealInk
import kotlin.math.cos
import kotlin.math.sin

private const val ADMIN_HOLD_NS = 5_000_000_000L
private const val MAX_FRAME_DELTA_NS = 100_000_000L
private const val RING_REVEAL_THRESHOLD = 0.16f

/**
 * Visible hanko-seal header button (matches plans/scamguard_home_v5.html) enforcing a strict
 * single-pointer, frame-delta-capped 5-second hold. TODO(step 8): gate via AdminGate.
 */
@Composable
internal fun SunHitTarget(onAdminUnlock: () -> Unit, contentDescription: String, modifier: Modifier = Modifier) {
    val latestUnlock by rememberUpdatedState(onAdminUnlock)
    val haptic = LocalHapticFeedback.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val windowFocused = LocalWindowInfo.current.isWindowFocused
    val slipPx = with(LocalDensity.current) { 12.dp.toPx() }
    var holding by remember { mutableStateOf(false) }
    var progress by remember { mutableFloatStateOf(0f) }

    DisposableEffect(lifecycle) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE || event == Lifecycle.Event.ON_STOP) {
                holding = false; progress = 0f
            }
        }
        lifecycle.addObserver(observer)
        onDispose { lifecycle.removeObserver(observer); holding = false; progress = 0f }
    }
    LaunchedEffect(windowFocused) { if (!windowFocused) { holding = false; progress = 0f } }
    LaunchedEffect(holding) {
        if (!holding) { progress = 0f; return@LaunchedEffect }
        var elapsed = 0L
        var last = withFrameNanos { it }
        while (holding && elapsed < ADMIN_HOLD_NS) {
            val now = withFrameNanos { it }
            elapsed += (now - last).coerceIn(0L, MAX_FRAME_DELTA_NS)
            last = now
            progress = (elapsed.toFloat() / ADMIN_HOLD_NS).coerceIn(0f, 1f)
        }
        if (holding && elapsed >= ADMIN_HOLD_NS) {
            holding = false; progress = 0f
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            latestUnlock()
        }
    }
    Box(
        modifier.size(48.dp)
            .semantics { this.contentDescription = contentDescription }
            .pointerInput(slipPx) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    holding = true
                    try { trackSingleHold(down.id, size, slipPx) } finally { holding = false }
                }
            }
    ) {
        Canvas(Modifier.fillMaxSize()) {
            drawSealMark(size.width * 0.5f, size.height * 0.5f, size.minDimension * 0.44f)
            if (progress >= RING_REVEAL_THRESHOLD) {
                val p = ((progress - RING_REVEAL_THRESHOLD) / (1f - RING_REVEAL_THRESHOLD)).coerceIn(0f, 1f)
                drawArc(SealInk.copy(alpha = 0.22f), 0f, 360f, false, style = Stroke(2.dp.toPx()))
                drawArc(SealInk, -90f, 360f * p, false, style = Stroke(3.dp.toPx(), cap = StrokeCap.Round))
            }
        }
    }
}

private suspend fun androidx.compose.ui.input.pointer.AwaitPointerEventScope.trackSingleHold(
    pointerId: androidx.compose.ui.input.pointer.PointerId,
    bounds: IntSize,
    slipPx: Float
) {
    while (true) {
        val event = awaitPointerEvent()
        val active = event.changes.filter { it.pressed }
        if (active.size != 1 || active.first().id != pointerId) return
        val pos = active.first().position
        val inside = pos.x in -slipPx..(bounds.width + slipPx) && pos.y in -slipPx..(bounds.height + slipPx)
        if (!inside) return
    }
}

private fun DrawScope.drawSealMark(cx: Float, cy: Float, r: Float) {
    val stroke = 1.6.dp.toPx()
    drawCircle(SealInk.copy(alpha = 0.86f), r, Offset(cx, cy), style = Stroke(stroke))
    drawCircle(SealInk.copy(alpha = 0.65f), r * 0.82f, Offset(cx, cy), style = Stroke(1.dp.toPx()))
    repeat(8) { i ->
        val a = i * (Math.PI / 4.0)
        val inner = r * 0.46f
        val outer = r * 0.69f
        drawLine(
            SealInk.copy(alpha = 0.78f),
            Offset(cx + (inner * cos(a)).toFloat(), cy + (inner * sin(a)).toFloat()),
            Offset(cx + (outer * cos(a)).toFloat(), cy + (outer * sin(a)).toFloat()),
            strokeWidth = 1.5.dp.toPx(),
            cap = StrokeCap.Round
        )
    }
    drawCircle(SealInk, r * 0.34f, Offset(cx, cy))
    val smile = Path().apply {
        moveTo(cx - r * 0.18f, cy + r * 0.05f)
        quadraticTo(cx, cy - r * 0.1f, cx + r * 0.18f, cy + r * 0.05f)
    }
    drawPath(smile, BubbleCream, style = Stroke(1.1.dp.toPx(), cap = StrokeCap.Round))
}
