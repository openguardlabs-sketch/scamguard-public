package com.example.mvpv1.ui.home

import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.*
import com.example.mvpv1.ui.theme.*
import kotlin.math.*

private val CloudOffsets = listOf(0.18f to 0.16f, 0.46f to 0.24f, 0.72f to 0.11f)

@Composable
internal fun StorybookBackdrop(isProtected: Boolean, modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition()
    val drift = transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(28000, easing = LinearEasing))
    ).value
    Canvas(modifier.fillMaxSize()) {
        drawSkyAndSun(isProtected, drift)
        drawSunlitHill()
    }
}

internal fun DrawScope.drawSkyAndSun(isProtected: Boolean, drift: Float) {
    val w = size.width
    val h = size.height
    val top = if (isProtected) SkyProtectedTop else SkyOffTop
    val bottom = if (isProtected) SkyProtectedBottom else SkyOffBottom
    drawRect(
        brush = Brush.verticalGradient(listOf(top, bottom)),
        size = androidx.compose.ui.geometry.Size(w, h * 0.54f)
    )
    val sun = Offset(w * 0.87f, h * 0.135f)
    val halo = w * 0.34f
    drawCircle(
        brush = Brush.radialGradient(
            listOf(SunHaloMid, SunHaloOuter, Color.Transparent),
            center = sun,
            radius = halo
        ),
        radius = halo,
        center = sun
    )
    drawCircle(SunCore, radius = w * 0.055f, center = sun)
    CloudOffsets.forEachIndexed { index, cloud ->
        val shift = ((drift + index * 0.33f) % 1f) * w * 0.12f
        drawSoftCloud(
            Offset(w * cloud.first + shift, h * cloud.second),
            w * (0.16f + index * 0.03f)
        )
    }
}

internal fun DrawScope.drawSoftCloud(center: Offset, width: Float) {
    val height = width * 0.34f
    translate(left = center.x - width * 0.5f, top = center.y - height * 0.5f) {
        listOf(0.28f to 0.62f, 0.55f to 0.42f, 0.78f to 0.66f).forEach { lobe ->
            drawCircle(
                color = CloudFaint,
                radius = width * 0.26f,
                center = Offset(width * lobe.first, height * lobe.second)
            )
        }
        drawRoundRect(
            color = CloudFaint,
            topLeft = Offset(width * 0.16f, height * 0.5f),
            size = androidx.compose.ui.geometry.Size(width * 0.7f, height * 0.5f),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(height * 0.25f)
        )
    }
}

internal fun DrawScope.drawSunlitHill() {
    val w = size.width
    val h = size.height
    val hillY = h * 0.45f
    val sag = 28.dp.toPx()
    val hill = Path().apply {
        moveTo(0f, hillY)
        quadraticTo(w * 0.5f, hillY + sag, w, hillY)
        lineTo(w, h)
        lineTo(0f, h)
        close()
    }
    drawPath(
        path = hill,
        brush = Brush.verticalGradient(listOf(HillTop, HillMid, HillBottom), hillY, h)
    )
    val tufts = listOf(0.06f, 0.24f, 0.76f, 0.94f)
    tufts.forEach { x ->
        val y = hillY + sag * (1f - (2f * x - 1f) * (2f * x - 1f))
        drawGrassTuft(Offset(w * x, y), scale = 1f, color = GrassCrest)
    }
    listOf(0.1f to 0.9f, 0.88f to 0.86f, 0.5f to 0.97f).forEach { flower ->
        drawWildflower(Offset(w * flower.first, h * flower.second))
    }
}

internal fun DrawScope.drawWildflower(base: Offset) {
    val r = size.width * 0.006f
    drawLine(GrassSign, base, Offset(base.x, base.y - r * 4f), strokeWidth = r * 0.6f)
    repeat(5) { petal ->
        val angle = petal * (360f / 5f)
        drawCircle(
            color = SunCore,
            radius = r,
            center = Offset(base.x + r * 1.6f * cos(angle), base.y - r * 4f + r * 1.6f * sin(angle))
        )
    }
}

internal fun DrawScope.drawGrassTuft(base: Offset, scale: Float = 1f, color: Color = GrassForeground) {
    val h = 12.dp.toPx() * scale
    val spread = h * 0.45f
    val blades = listOf(-spread to -h, 0f to -h * 1.25f, spread to -h * 0.85f)
    blades.forEach { blade ->
        val path = Path().apply {
            moveTo(base.x, base.y)
            quadraticTo(base.x + blade.first * 0.4f, base.y + blade.second * 0.6f, base.x + blade.first, base.y + blade.second)
        }
        drawPath(path, color, style = Stroke(width = 2.dp.toPx() * scale, cap = StrokeCap.Round))
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun SunHitTarget(onLongPress: () -> Unit, contentDescription: String, modifier: Modifier = Modifier) {
    Box(
        modifier
            .size(56.dp)
            .semantics { this.contentDescription = contentDescription }
            .combinedClickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {},
                onLongClick = onLongPress
            )
    )
}

@Composable
internal fun DogGroundShadow(width: Dp = 132.dp, height: Dp = 24.dp, modifier: Modifier = Modifier) {
    Canvas(modifier.size(width, height)) {
        val center = Offset(size.width * 0.5f, size.height * 0.5f)
        scale(scaleX = 1f, scaleY = size.height / size.width, pivot = center) {
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(DogShadowCore, DogShadowMid, Color.Transparent),
                    center = center,
                    radius = size.width * 0.5f
                ),
                radius = size.width * 0.5f,
                center = center
            )
        }
    }
}

@Composable
internal fun ShieldCheckIcon(modifier: Modifier = Modifier, shieldColor: Color = ShieldGreen) {
    Canvas(modifier.size(24.dp)) {
        val w = size.width
        val h = size.height
        val shield = Path().apply {
            moveTo(w * 0.5f, h * 0.06f)
            lineTo(w * 0.9f, h * 0.2f)
            lineTo(w * 0.9f, h * 0.55f)
            quadraticTo(w * 0.88f, h * 0.82f, w * 0.5f, h * 0.96f)
            quadraticTo(w * 0.12f, h * 0.82f, w * 0.1f, h * 0.55f)
            lineTo(w * 0.1f, h * 0.2f)
            close()
        }
        drawPath(shield, shieldColor)
        val check = Path().apply {
            moveTo(w * 0.32f, h * 0.5f)
            lineTo(w * 0.45f, h * 0.65f)
            lineTo(w * 0.7f, h * 0.34f)
        }
        drawPath(
            check,
            Color.White,
            style = Stroke(width = w * 0.11f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }
}
