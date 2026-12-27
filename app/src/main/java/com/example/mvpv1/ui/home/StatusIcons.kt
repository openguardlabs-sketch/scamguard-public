package com.example.mvpv1.ui.home

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.mvpv1.ui.theme.BubbleCream
import com.example.mvpv1.ui.theme.CheckingInk
import com.example.mvpv1.ui.theme.ProtectionGreen
import com.example.mvpv1.ui.theme.WarningTerracotta

/** UI-only protection states so CHECKING never shows false reassurance. */
internal enum class ProtectionVisualState { CHECKING, ON, OFF }

internal enum class RockIcon { WARNING, PHONE, CHART }

/** Non-color-only status shield: check for ON, exclamation for OFF, dots for CHECKING. */
@Composable
internal fun ProtectionStatusIcon(
    state: ProtectionVisualState,
    size: Dp = 20.dp,
    modifier: Modifier = Modifier
) {
    val tint = when (state) {
        ProtectionVisualState.ON -> ProtectionGreen
        ProtectionVisualState.OFF -> WarningTerracotta
        ProtectionVisualState.CHECKING -> CheckingInk
    }
    Canvas(modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val shield = Path().apply {
            moveTo(w * 0.5f, h * 0.06f)
            lineTo(w * 0.9f, h * 0.2f)
            lineTo(w * 0.9f, h * 0.55f)
            quadraticTo(w * 0.88f, h * 0.82f, w * 0.5f, h * 0.96f)
            quadraticTo(w * 0.12f, h * 0.82f, w * 0.1f, h * 0.55f)
            lineTo(w * 0.1f, h * 0.2f)
            close()
        }
        drawPath(shield, tint)
        when (state) {
            ProtectionVisualState.ON -> drawCheckGlyph(w, h)
            ProtectionVisualState.OFF -> drawAlertGlyph(w, h)
            ProtectionVisualState.CHECKING -> drawDotsGlyph(w, h)
        }
    }
}

private fun DrawScope.drawCheckGlyph(w: Float, h: Float) {
    val check = Path().apply {
        moveTo(w * 0.31f, h * 0.5f)
        lineTo(w * 0.45f, h * 0.65f)
        lineTo(w * 0.71f, h * 0.35f)
    }
    drawPath(check, BubbleCream, style = Stroke(w * 0.11f, cap = StrokeCap.Round, join = StrokeJoin.Round))
}

private fun DrawScope.drawAlertGlyph(w: Float, h: Float) {
    drawLine(BubbleCream, Offset(w * 0.5f, h * 0.28f), Offset(w * 0.5f, h * 0.57f), w * 0.12f, StrokeCap.Round)
    drawCircle(BubbleCream, w * 0.07f, Offset(w * 0.5f, h * 0.74f))
}

private fun DrawScope.drawDotsGlyph(w: Float, h: Float) {
    val r = w * 0.065f
    listOf(0.32f, 0.5f, 0.68f).forEach { fx -> drawCircle(BubbleCream, r, Offset(w * fx, h * 0.5f)) }
}

/** Tinted action icon ensuring >=4.5:1 contrast on both dark primary and light secondary buttons. */
@Composable
internal fun RockVectorIcon(
    icon: RockIcon,
    tint: Color = ProtectionGreen,
    glyphColor: Color = BubbleCream,
    size: Dp = 22.dp,
    modifier: Modifier = Modifier
) {
    Canvas(modifier.size(size)) {
        val s = this.size.minDimension
        when (icon) {
            RockIcon.WARNING -> drawWarning(s, center, tint, glyphColor)
            RockIcon.PHONE -> drawPhone(s, center, tint)
            RockIcon.CHART -> drawChart(s, center, tint)
        }
    }
}

private fun DrawScope.drawWarning(s: Float, c: Offset, tint: Color, glyphColor: Color) {
    val p = Path().apply {
        moveTo(c.x, c.y - s * 0.43f)
        lineTo(c.x + s * 0.47f, c.y + s * 0.39f)
        lineTo(c.x - s * 0.47f, c.y + s * 0.39f)
        close()
    }
    drawPath(p, tint)
    drawLine(glyphColor, Offset(c.x, c.y - s * 0.14f), Offset(c.x, c.y + s * 0.13f), s * 0.1f, StrokeCap.Round)
    drawCircle(glyphColor, s * 0.065f, Offset(c.x, c.y + s * 0.27f))
}

private fun DrawScope.drawPhone(s: Float, c: Offset, tint: Color) {
    val box = Offset(c.x - s * 0.4f, c.y - s * 0.4f)
    drawArc(tint, 190f, 160f, false, box, Size(s * 0.8f, s * 0.8f), style = Stroke(s * 0.17f, cap = StrokeCap.Round))
    drawCircle(tint, s * 0.135f, Offset(c.x - s * 0.28f, c.y + s * 0.23f))
    drawCircle(tint, s * 0.135f, Offset(c.x + s * 0.28f, c.y - s * 0.23f))
}

private fun DrawScope.drawChart(s: Float, c: Offset, tint: Color) {
    repeat(3) { i ->
        val f = 0.32f + i * 0.24f
        drawRoundRect(
            tint,
            Offset(c.x - s * 0.43f + i * s * 0.31f, c.y + s * 0.41f - s * f),
            Size(s * 0.21f, s * f),
            CornerRadius(s * 0.06f, s * 0.06f)
        )
    }
}
