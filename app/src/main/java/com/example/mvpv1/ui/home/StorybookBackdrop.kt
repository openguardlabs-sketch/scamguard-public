package com.example.mvpv1.ui.home

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.example.mvpv1.ui.theme.*

/** Calm Mount Fuji & mountain village storybook backdrop rendered behind HomeScreen. */
@Composable
internal fun StorybookBackdrop(status: ProtectionVisualState, modifier: Modifier = Modifier) {
    val skyTop by animateColorAsState(
        when (status) {
            ProtectionVisualState.ON -> SkyProtectedTop
            ProtectionVisualState.OFF -> SkyOffTop
            ProtectionVisualState.CHECKING -> SkyCheckingTop
        },
        tween(240),
        label = "skyTop"
    )
    val skyBottom by animateColorAsState(
        when (status) {
            ProtectionVisualState.ON -> SkyProtectedBottom
            ProtectionVisualState.OFF -> SkyOffBottom
            ProtectionVisualState.CHECKING -> SkyCheckingBottom
        },
        tween(240),
        label = "skyBottom"
    )
    Canvas(modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val horizon = h * 0.62f

        drawRect(Brush.verticalGradient(listOf(skyTop, skyBottom)), size = Size(w, horizon))
        drawCloud(Offset(w * 0.14f, horizon * 0.72f), w * 0.18f)
        drawCloud(Offset(w * 0.88f, horizon * 0.68f), w * 0.20f)
        drawFuji(w, horizon)
        drawHillsAndPath(w, h, horizon)
        drawPineCluster(w * 0.08f, horizon * 0.96f, w * 0.06f)
        drawPineCluster(w * 0.86f, horizon * 0.95f, w * 0.065f)
        drawHouse(w * 0.24f, horizon * 0.95f, w * 0.11f)
    }
}

private fun DrawScope.drawCloud(center: Offset, width: Float) {
    val ch = width * 0.34f
    drawCircle(CloudSoft, width * 0.22f, Offset(center.x - width * 0.2f, center.y))
    drawCircle(CloudSoft, width * 0.26f, Offset(center.x, center.y - ch * 0.2f))
    drawCircle(CloudSoft, width * 0.2f, Offset(center.x + width * 0.22f, center.y + ch * 0.05f))
}

private fun DrawScope.drawFuji(w: Float, horizon: Float) {
    val peakX = w * 0.52f
    val peakY = horizon * 0.76f
    val base = Path().apply {
        moveTo(w * 0.16f, horizon)
        quadraticTo(w * 0.38f, horizon * 0.88f, peakX - w * 0.04f, peakY)
        lineTo(peakX + w * 0.04f, peakY)
        quadraticTo(w * 0.66f, horizon * 0.88f, w * 0.88f, horizon)
        close()
    }
    drawPath(base, FujiBlue)
    val snow = Path().apply {
        moveTo(peakX - w * 0.04f, peakY)
        lineTo(peakX + w * 0.04f, peakY)
        lineTo(peakX + w * 0.12f, horizon * 0.86f)
        lineTo(peakX + w * 0.05f, horizon * 0.83f)
        lineTo(peakX, horizon * 0.87f)
        lineTo(peakX - w * 0.06f, horizon * 0.83f)
        lineTo(peakX - w * 0.12f, horizon * 0.86f)
        close()
    }
    drawPath(snow, FujiSnow)
}

private fun DrawScope.drawHillsAndPath(w: Float, h: Float, horizon: Float) {
    val far = Path().apply {
        moveTo(0f, horizon)
        quadraticTo(w * 0.3f, horizon * 0.90f, w * 0.62f, horizon * 0.97f)
        quadraticTo(w * 0.84f, horizon * 0.91f, w, horizon * 0.96f)
        lineTo(w, h); lineTo(0f, h); close()
    }
    drawPath(far, HillFar)
    val near = Path().apply {
        moveTo(0f, horizon * 0.98f)
        quadraticTo(w * 0.45f, horizon * 0.94f, w, horizon * 1.01f)
        lineTo(w, h); lineTo(0f, h); close()
    }
    drawPath(near, HillNear)
    val path = Path().apply {
        moveTo(w * 0.47f, horizon * 0.97f)
        quadraticTo(w * 0.42f, horizon * 1.06f, w * 0.34f, h * 0.68f)
        lineTo(w * 0.56f, h * 0.68f)
        quadraticTo(w * 0.50f, horizon * 1.05f, w * 0.51f, horizon * 0.97f)
        close()
    }
    drawPath(path, PathCream)
    // Soft feathered transition into the lower washi ground (avoids hard horizontal clipping seam).
    drawRect(
        brush = Brush.verticalGradient(listOf(Color.Transparent, WashiCream), h * 0.62f, h * 0.71f),
        topLeft = Offset(0f, h * 0.62f),
        size = Size(w, h * 0.09f)
    )
    drawRect(WashiCream, topLeft = Offset(0f, h * 0.71f), size = Size(w, h * 0.29f))
}

private fun DrawScope.drawPineCluster(x: Float, baseY: Float, size: Float) {
    listOf(-0.6f to 0.78f, 0f to 1f, 0.55f to 0.82f).forEach { (dx, s) ->
        val cx = x + dx * size
        val treeH = size * 1.4f * s
        val tree = Path().apply {
            moveTo(cx, baseY - treeH)
            lineTo(cx - size * 0.38f * s, baseY)
            lineTo(cx + size * 0.38f * s, baseY)
            close()
        }
        drawPath(tree, PineDark)
    }
}

private fun DrawScope.drawHouse(x: Float, baseY: Float, w: Float) {
    val bodyH = w * 0.56f
    val padX = 4.dp.toPx()
    val padY = 1.dp.toPx()
    drawRect(WallCream, Offset(x, baseY - bodyH), Size(w, bodyH))
    val roof = Path().apply {
        moveTo(x - w * 0.14f, baseY - bodyH)
        lineTo(x + w * 0.5f, baseY - bodyH - w * 0.38f)
        lineTo(x + w * 1.14f, baseY - bodyH)
        close()
    }
    drawPath(roof, RoofBrown)
    drawRect(RoofBrown, Offset(x + w * 0.42f, baseY - bodyH * 0.58f), Size(w * 0.22f, bodyH * 0.58f))
    drawLine(GroundLineGreen, Offset(x - padX, baseY + padY), Offset(x + w + padX, baseY + padY), 2.dp.toPx(), StrokeCap.Round)
    drawRect(FujiBlue, Offset(x + w * 0.14f, baseY - bodyH * 0.55f), Size(w * 0.18f, w * 0.18f), style = Stroke(1.2.dp.toPx()))
}
