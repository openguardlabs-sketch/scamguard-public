package com.example.mvpv1.ui.home

import android.graphics.BlurMaskFilter
import android.graphics.Color.argb
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asAndroidPath
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.mvpv1.ui.theme.*

internal fun DrawScope.drawShadowLayer(androidPath: android.graphics.Path, paint: android.graphics.Paint, dy: Float) {
    drawIntoCanvas { c -> c.save(); c.translate(0f, dy); c.nativeCanvas.drawPath(androidPath, paint); c.restore() }
}

internal fun makeBlurPaint(colorInt: Int, blurPx: Float): android.graphics.Paint = Paint().asFrameworkPaint().apply {
    isAntiAlias = true
    color = colorInt
    maskFilter = BlurMaskFilter(blurPx.coerceAtLeast(1f), BlurMaskFilter.Blur.NORMAL)
}

private fun bubblePath(w: Float, h: Float, r: Float, tail: Float): Path = Path().apply {
    val tx = w * 0.5f
    moveTo(r, 0f); lineTo(w - r, 0f); quadraticTo(w, 0f, w, r)
    lineTo(w, h - tail - r); quadraticTo(w, h - tail, w - r, h - tail)
    lineTo(tx + tail * 0.72f, h - tail)
    quadraticTo(tx + tail * 0.15f, h - tail * 0.1f, tx - tail * 0.12f, h)
    quadraticTo(tx - tail * 0.42f, h - tail * 0.25f, tx - tail * 0.7f, h - tail)
    lineTo(r, h - tail); quadraticTo(0f, h - tail, 0f, h - tail - r)
    lineTo(0f, r); quadraticTo(0f, 0f, r, 0f); close()
}

/** Calm cream speech bubble with centered tail toward Shiba and state-tinted hairline border. */
@Composable
internal fun SpeechBubbleCard(
    title: String,
    subtitle: String,
    status: ProtectionVisualState,
    modifier: Modifier = Modifier
) {
    val border by animateColorAsState(
        when (status) {
            ProtectionVisualState.OFF -> WarningTerracotta.copy(alpha = 0.28f)
            ProtectionVisualState.CHECKING -> CheckingInk.copy(alpha = 0.18f)
            ProtectionVisualState.ON -> ProtectionGreen.copy(alpha = 0.12f)
        },
        tween(240),
        label = "bubbleBorder"
    )
    Box(modifier.fillMaxWidth().padding(horizontal = 24.dp), contentAlignment = Alignment.Center) {
        Spacer(Modifier.matchParentSize().drawWithCache {
            val r = 24.dp.toPx(); val tail = 16.dp.toPx()
            val path = bubblePath(size.width, size.height, r, tail)
            val androidPath = path.asAndroidPath()
            val shadow = makeBlurPaint(argb(38, 60, 100, 130), 10.dp.toPx())
            onDrawBehind {
                drawShadowLayer(androidPath, shadow, 4.dp.toPx())
                drawPath(path, BubbleCream)
                drawPath(path, border, style = Stroke(1.2.dp.toPx()))
            }
        })
        Column(
            Modifier.padding(start = 22.dp, end = 22.dp, top = 16.dp, bottom = 30.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(title, color = BubbleInkTitle, style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
                ProtectionStatusIcon(status, size = 20.dp)
                Spacer(Modifier.width(8.dp))
                Text(subtitle, color = BubbleInkSub, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f, fill = false), textAlign = TextAlign.Center)
            }
        }
    }
}
