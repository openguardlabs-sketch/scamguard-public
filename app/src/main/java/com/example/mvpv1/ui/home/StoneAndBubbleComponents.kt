package com.example.mvpv1.ui.home

import android.graphics.BlurMaskFilter
import android.graphics.Color.argb
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.*
import androidx.compose.foundation.interaction.*
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.*
import com.example.mvpv1.ui.theme.*
import kotlin.random.Random

private fun DrawScope.drawBlurredPath(path: Path, colorInt: Int, blur: Float, dy: Float) {
    val paint = Paint().asFrameworkPaint().apply {
        isAntiAlias = true
        color = colorInt
        maskFilter = BlurMaskFilter(blur, BlurMaskFilter.Blur.NORMAL)
    }
    drawIntoCanvas { canvas ->
        canvas.save()
        canvas.translate(0f, dy)
        canvas.nativeCanvas.drawPath(path.asAndroidPath(), paint)
        canvas.restore()
    }
}

private fun bubblePath(w: Float, h: Float, r: Float, tail: Float): Path {
    val p = Path()
    p.moveTo(r, 0f)
    p.lineTo(w - r, 0f)
    p.quadraticTo(w, 0f, w, r)
    p.lineTo(w, h - tail)
    p.quadraticTo(w, h, w - tail * 0.55f, h)
    p.quadraticTo(w - tail * 1.5f, h, w - tail * 1.9f, h - tail)
    p.lineTo(r, h - tail)
    p.quadraticTo(0f, h - tail, 0f, h - tail - r)
    p.lineTo(0f, r)
    p.quadraticTo(0f, 0f, r, 0f)
    p.close()
    return p
}

@Composable
internal fun SpeechBubbleCard(title: String, subtitle: String, isProtected: Boolean, modifier: Modifier = Modifier) {
    val radius = 22.dp
    val tail = 18.dp
    Box(modifier.fillMaxWidth().padding(horizontal = 24.dp), contentAlignment = Alignment.Center) {
        Canvas(Modifier.matchParentSize()) {
            val path = bubblePath(size.width, size.height, radius.toPx(), tail.toPx())
            drawBlurredPath(path, argb(38, 60, 110, 150), 24f, 10f)
            drawPath(path, BubbleCream)
        }
        Column(
            Modifier.padding(start = 20.dp, end = 20.dp, top = 18.dp, bottom = 36.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(title, color = BubbleInkTitle, fontSize = 21.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
            Row(verticalAlignment = Alignment.CenterVertically) {
                ShieldCheckIcon(Modifier.size(18.dp), if (isProtected) ShieldGreen else ShieldMuted)
                Spacer(Modifier.width(8.dp))
                Text(subtitle, color = BubbleInkSub, fontSize = 16.sp, fontWeight = FontWeight.Medium)
            }
        }
    }
}

internal enum class RockIcon { WARNING, PHONE, CHART }

@Composable
private fun RockVectorIcon(icon: RockIcon) {
    Canvas(Modifier.size(16.dp)) {
        val s = size.minDimension
        when (icon) {
            RockIcon.WARNING -> drawWarning(s, center)
            RockIcon.PHONE -> drawPhone(s, center)
            RockIcon.CHART -> drawChart(s, center)
        }
    }
}

private fun DrawScope.drawWarning(s: Float, c: Offset) {
    val p = Path()
    p.moveTo(c.x, c.y - s * 0.44f)
    p.lineTo(c.x + s * 0.48f, c.y + s * 0.4f)
    p.lineTo(c.x - s * 0.48f, c.y + s * 0.4f)
    p.close()
    drawPath(p, StoneSubInk)
    drawLine(BubbleCream, Offset(c.x, c.y - s * 0.12f), Offset(c.x, c.y + s * 0.14f), strokeWidth = s * 0.1f, cap = StrokeCap.Round)
    drawCircle(BubbleCream, s * 0.07f, Offset(c.x, c.y + s * 0.28f))
}

private fun DrawScope.drawPhone(s: Float, c: Offset) {
    val box = Offset(c.x - s * 0.42f, c.y - s * 0.42f)
    val boxSize = Size(s * 0.84f, s * 0.84f)
    drawArc(StoneSubInk, 190f, 160f, false, box, boxSize, style = Stroke(width = s * 0.18f, cap = StrokeCap.Round))
    drawCircle(StoneSubInk, s * 0.14f, Offset(c.x - s * 0.3f, c.y + s * 0.24f))
    drawCircle(StoneSubInk, s * 0.14f, Offset(c.x + s * 0.3f, c.y - s * 0.24f))
}

private fun DrawScope.drawChart(s: Float, c: Offset) {
    repeat(3) { i ->
        val f = 0.32f + i * 0.24f
        drawRoundRect(
            StoneSubInk,
            Offset(c.x - s * 0.44f + i * s * 0.32f, c.y + s * 0.42f - s * f),
            Size(s * 0.2f, s * f),
            CornerRadius(s * 0.06f, s * 0.06f)
        )
    }
}

private fun buildStonePath(w: Float, h: Float, seed: Int): Path {
    val rnd = Random(seed)
    val j = { f: Float -> (rnd.nextFloat() - 0.5f) * f }
    val p = Path()
    p.moveTo(w * 0.17f + j(w * 0.03f), h * 0.11f)
    p.quadraticTo(w * 0.5f, h * 0.01f + j(h * 0.05f), w * 0.83f + j(w * 0.03f), h * 0.13f)
    p.quadraticTo(w * 1.01f, h * 0.36f, w * 0.96f + j(w * 0.02f), h * 0.63f)
    p.quadraticTo(w * 1.0f, h * 0.93f, w * 0.71f, h * 0.97f)
    p.quadraticTo(w * 0.48f, h * 1.01f, w * 0.27f, h * 0.95f)
    p.quadraticTo(w * 0.01f, h * 0.88f, w * 0.05f, h * 0.58f)
    p.quadraticTo(w * 0.01f, h * 0.27f, w * 0.17f + j(w * 0.03f), h * 0.11f)
    p.close()
    return p
}

private fun DrawScope.drawStone(w: Float, h: Float, seed: Int, pressed: Boolean) {
    val path = buildStonePath(w, h, seed)
    val blur = if (pressed) 10f else 22f
    val drop = if (pressed) 4f else 10f
    drawBlurredPath(path, argb(72, 35, 65, 22), blur, drop)
    drawBlurredPath(path, argb(115, 32, 56, 18), 6f, if (pressed) 1f else 3f)
    val colors = if (pressed) listOf(StonePressedTop, StoneMid, StonePressedBottom) else listOf(StoneTop, StoneMid, StoneBottom)
    drawPath(path, Brush.verticalGradient(colors))
    translate(top = 1.5f) { drawPath(path, StoneEdgeLight.copy(alpha = 0.5f), style = Stroke(2f)) }
    drawStoneDetails(path)
}

private fun DrawScope.drawStoneDetails(path: Path) {
    val b = path.getBounds()
    val rnd = Random(11)
    repeat(4) {
        val x = b.left + b.width * (0.2f + rnd.nextFloat() * 0.6f)
        val y = b.top + b.height * (0.3f + rnd.nextFloat() * 0.45f)
        drawCircle(StoneSpeckle, size.minDimension * 0.012f + 1.5f, Offset(x, y))
    }
    drawOval(StoneMoss.copy(alpha = 0.45f), Offset(b.left + b.width * 0.05f, b.top + b.height * 0.6f), Size(b.width * 0.2f, b.height * 0.22f))
    drawOval(StoneMoss.copy(alpha = 0.3f), Offset(b.left + b.width * 0.72f, b.top + b.height * 0.16f), Size(b.width * 0.17f, b.height * 0.18f))
    drawGrassTuft(Offset(b.left + b.width * 0.22f, b.bottom - 2f), 0.9f, GrassForeground)
    drawGrassTuft(Offset(b.left + b.width * 0.52f, b.bottom + 1f), 1.05f, GrassForeground)
    drawGrassTuft(Offset(b.left + b.width * 0.8f, b.bottom - 3f), 0.85f, GrassForeground)
}

@Composable
internal fun SteppingStoneButton(title: String, subtitle: String, icon: RockIcon, seed: Int, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val sink by animateDpAsState(if (pressed) 3.dp else 0.dp, label = "stoneSink")
    val engraved = TextStyle(shadow = Shadow(StoneEngravedBevel, Offset(0f, 1.5f), 0.5f))
    Box(
        modifier.fillMaxWidth().heightIn(min = 88.dp)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
            .offset(y = sink),
        contentAlignment = Alignment.Center
    ) {
        Canvas(Modifier.matchParentSize()) { drawStone(size.width, size.height, seed, pressed) }
        Column(Modifier.padding(horizontal = 18.dp, vertical = 12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(title, color = StoneTitleInk, fontSize = 19.sp, fontWeight = FontWeight.Bold, style = engraved, textAlign = TextAlign.Center)
            Row(verticalAlignment = Alignment.CenterVertically) {
                RockVectorIcon(icon)
                Spacer(Modifier.width(6.dp))
                Text(subtitle, color = StoneSubInk, fontSize = 15.sp, style = engraved)
            }
        }
    }
}

private fun DrawScope.drawSign(w: Float, h: Float) {
    val postW = w * 0.16f
    val postTop = h * 0.45f
    val postLeft = Offset(w * 0.5f - postW * 0.5f, postTop)
    drawRect(WoodPost, postLeft, Size(postW, h - postTop))
    drawRect(WoodOutline.copy(alpha = 0.5f), postLeft, Size(postW * 0.2f, h - postTop))
    val plank = h * 0.62f
    val corner = CornerRadius(8f, 8f)
    drawRoundRect(Brush.verticalGradient(listOf(WoodTop, WoodBottom)), Offset(0f, 0f), Size(w, plank), corner)
    val grain = Path().apply {
        moveTo(w * 0.08f, plank * 0.35f)
        quadraticTo(w * 0.5f, plank * 0.15f, w * 0.92f, plank * 0.42f)
    }
    drawPath(grain, WoodGrain, style = Stroke(2f))
    drawRoundRect(WoodOutline, Offset(0f, 0f), Size(w, plank), corner, style = Stroke(2f))
    drawGrassTuft(Offset(w * 0.5f, h), 0.85f, GrassSign)
}

@Composable
internal fun WoodenProtectionSign(label: String, isProtected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        modifier.widthIn(min = 114.dp).heightIn(min = 56.dp).clickable(onClick = onClick),
        contentAlignment = Alignment.TopCenter
    ) {
        Canvas(Modifier.matchParentSize()) { drawSign(size.width, size.height) }
        Row(Modifier.padding(horizontal = 12.dp, vertical = 9.dp), verticalAlignment = Alignment.CenterVertically) {
            ShieldCheckIcon(Modifier.size(16.dp), if (isProtected) ShieldGreen else ShieldMuted)
            Spacer(Modifier.width(6.dp))
            Text(label, color = WoodInk, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold)
        }
    }
}
