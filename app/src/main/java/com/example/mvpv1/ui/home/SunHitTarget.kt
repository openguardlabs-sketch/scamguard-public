package com.example.mvpv1.ui.home

import androidx.compose.animation.core.LinearEasing
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.mvpv1.ui.theme.SunHoldRing
import kotlin.math.roundToInt

private const val ADMIN_HOLD_MS = 5_000L

/** Sun hitbox anchored to the drawn sun center; enforces AGENTS.md 5-second hold. TODO(step 8): gate via AdminGate. */
@Composable
internal fun SunHitTarget(onAdminUnlock: () -> Unit, contentDescription: String, modifier: Modifier = Modifier) {
    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current
    var holding by remember { mutableStateOf(false) }
    var progress by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(holding) {
        if (!holding) { progress = 0f; return@LaunchedEffect }
        val start = withFrameNanos { it }
        while (holding && progress < 1f) {
            val now = withFrameNanos { it }
            progress = LinearEasing.transform(((now - start) / (ADMIN_HOLD_MS * 1_000_000f)).coerceIn(0f, 1f))
        }
        if (holding && progress >= 1f) {
            holding = false; progress = 0f
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            onAdminUnlock()
        }
    }
    val hitSize = 64.dp
    BoxWithConstraints(modifier.fillMaxSize()) {
        val half = with(density) { (hitSize / 2).toPx() }
        val left = (constraints.maxWidth * SUN_CENTER_X - half).roundToInt()
        val top = (constraints.maxHeight * SUN_CENTER_Y - half).roundToInt()
        Box(
            Modifier.offset { IntOffset(left, top) }.size(hitSize)
                .semantics { this.contentDescription = contentDescription; role = Role.Button }
                .pointerInput(Unit) {
                    awaitEachGesture {
                        awaitFirstDown(requireUnconsumed = false)
                        holding = true
                        waitForUpOrCancellation()
                        holding = false
                    }
                }
        ) {
            Canvas(Modifier.fillMaxSize()) {
                if (progress > 0.02f) {
                    drawArc(SunHoldRing, -90f, 360f * progress, false, style = Stroke(3.dp.toPx(), cap = StrokeCap.Round))
                }
            }
        }
    }
}
