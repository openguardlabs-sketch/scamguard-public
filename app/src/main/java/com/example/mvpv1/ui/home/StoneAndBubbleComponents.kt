package com.example.mvpv1.ui.home

import android.graphics.Color.argb
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.asAndroidPath
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.mvpv1.ui.theme.*
import kotlin.random.Random

private fun buildStonePath(w: Float, h: Float, seed: Int): Path {
    val rnd = Random(seed); val j = { f: Float -> (rnd.nextFloat() - 0.5f) * f }
    return Path().apply {
        moveTo(w * 0.17f + j(w * 0.03f), h * 0.11f)
        quadraticTo(w * 0.5f, h * 0.01f + j(h * 0.05f), w * 0.83f + j(w * 0.03f), h * 0.13f)
        quadraticTo(w * 1.01f, h * 0.36f, w * 0.96f + j(w * 0.02f), h * 0.63f)
        quadraticTo(w * 1.0f, h * 0.93f, w * 0.71f, h * 0.97f)
        quadraticTo(w * 0.48f, h * 1.01f, w * 0.27f, h * 0.95f)
        quadraticTo(w * 0.01f, h * 0.88f, w * 0.05f, h * 0.58f)
        quadraticTo(w * 0.01f, h * 0.27f, w * 0.17f + j(w * 0.03f), h * 0.11f); close()
    }
}

/** Tactile matte stepping stone button with cached shadows, GPU spring press, and AA+ ink contrast. */
@Composable
internal fun SteppingStoneButton(
    title: String,
    subtitle: String,
    icon: RockIcon,
    seed: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val pressProgress by animateFloatAsState(
        if (pressed) 1f else 0f, spring(dampingRatio = 0.72f, stiffness = 420f), label = "stonePress"
    )
    val sinkPx = with(LocalDensity.current) { 3.5.dp.toPx() }
    val engraved = MaterialTheme.typography.titleMedium.copy(shadow = Shadow(StoneEngravedBevel, Offset(0f, 1.5f), 0.4f))
    val subEngraved = MaterialTheme.typography.bodyMedium.copy(shadow = Shadow(StoneEngravedBevel, Offset(0f, 1f), 0.35f))
    val rippleShape = remember { RoundedCornerShape(32.dp) }
    Box(
        modifier.fillMaxWidth().heightIn(min = 90.dp)
            .graphicsLayer {
                translationY = sinkPx * pressProgress
                val s = 1f - 0.018f * pressProgress
                scaleX = s; scaleY = s
            }
            .clip(rippleShape)
            .semantics { role = Role.Button }
            .clickable(interaction, ripple(color = StoneSubInk.copy(alpha = 0.14f))) {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove); onClick()
            },
        contentAlignment = Alignment.Center
    ) {
        Spacer(Modifier.matchParentSize().drawWithCache {
            val path = buildStonePath(size.width, size.height, seed)
            val androidPath = path.asAndroidPath(); val b = path.getBounds()
            val rnd = Random(seed * 17 + 11)
            val speckles = List(5) { Offset(b.left + b.width * (0.18f + rnd.nextFloat() * 0.64f), b.top + b.height * (0.28f + rnd.nextFloat() * 0.48f)) }
            val softShadow = makeBlurPaint(argb(68, 35, 65, 22), 9.dp.toPx())
            val tightShadow = makeBlurPaint(argb(104, 32, 56, 18), 2.5.dp.toPx())
            val restBrush = Brush.verticalGradient(listOf(StoneTop, StoneMid, StoneBottom))
            val pressBrush = Brush.verticalGradient(listOf(StonePressedTop, StoneMid, StonePressedBottom))
            onDrawBehind {
                drawShadowLayer(androidPath, softShadow, 4.5.dp.toPx() * (1f - 0.55f * pressProgress))
                drawShadowLayer(androidPath, tightShadow, 1.5.dp.toPx() * (1f - 0.6f * pressProgress))
                drawPath(path, if (pressProgress > 0.5f) pressBrush else restBrush)
                translate(top = 1.dp.toPx()) { drawPath(path, StoneEdgeLight.copy(alpha = 0.62f - 0.25f * pressProgress), style = Stroke(1.3.dp.toPx())) }
                speckles.forEach { drawCircle(StoneSpeckle, 1.8.dp.toPx(), it) }
                drawOval(StoneMoss.copy(alpha = 0.36f), Offset(b.left + b.width * 0.06f, b.top + b.height * 0.62f), Size(b.width * 0.19f, b.height * 0.2f))
                drawOval(StoneMoss.copy(alpha = 0.26f), Offset(b.left + b.width * 0.74f, b.top + b.height * 0.18f), Size(b.width * 0.16f, b.height * 0.17f))
                listOf(0.22f to 0.9f, 0.52f to 1.0f, 0.8f to 0.82f).forEach { drawGrassTuft(Offset(b.left + b.width * it.first, b.bottom - 1.dp.toPx()), it.second, GrassForeground) }
            }
        })
        Column(Modifier.padding(horizontal = 20.dp, vertical = 14.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(title, color = StoneTitleInk, style = engraved, textAlign = TextAlign.Center)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
                RockVectorIcon(icon)
                Spacer(Modifier.width(7.dp))
                Text(subtitle, color = StoneSubInk, style = subEngraved, textAlign = TextAlign.Center)
            }
        }
    }
}
