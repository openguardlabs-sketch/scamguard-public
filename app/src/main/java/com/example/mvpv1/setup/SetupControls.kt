package com.example.mvpv1.setup

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.mvpv1.R
import com.example.mvpv1.ui.theme.*

private val corners = RoundedCornerShape(15.dp)

@Composable
internal fun Heading(id: Int) {
    Text(stringResource(id), Modifier.semantics { heading() }, color = BubbleInkTitle,
        style = Typography.titleLarge.copy(fontSize = 32.sp, lineHeight = 40.sp))
}

@Composable
internal fun Body(id: Int) {
    Text(stringResource(id), style = Typography.bodyLarge, fontSize = 18.sp,
        lineHeight = 27.sp, color = BubbleInkSub)
}

@Composable
internal fun Note(id: Int) {
    val border = Modifier.background(BubbleCream, corners).drawBehind {
        val dash = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 5.dp.toPx()))
        drawRoundRect(WarningAmber, cornerRadius = CornerRadius(15.dp.toPx()),
            style = Stroke(1.5.dp.toPx(), pathEffect = dash))
    }
    Box(Modifier.fillMaxWidth().then(border).padding(16.dp)) { Body(id) }
}

@Composable
internal fun BackButton(back: () -> Unit) {
    val label = stringResource(R.string.setup_back)
    IconButton(onClick = back, modifier = Modifier.semantics { contentDescription = label }) {
        Canvas(Modifier.size(24.dp)) {
            val tip = Offset(size.width * .3f, center.y)
            drawLine(BubbleInkTitle, center + Offset(5.dp.toPx(), -10.dp.toPx()), tip, 3.dp.toPx())
            drawLine(BubbleInkTitle, tip, center + Offset(5.dp.toPx(), 10.dp.toPx()), 3.dp.toPx())
        }
    }
}

@Composable
internal fun Action(
    id: Int, primary: Boolean = true, enabled: Boolean = true,
    highlighted: Boolean = false, click: () -> Unit
) {
    val color = actionColor(primary, highlighted, enabled)
    val ink = if (primary && enabled && !highlighted) PureWhite else BubbleInkTitle
    Surface(onClick = click, enabled = enabled, shape = corners,
        modifier = Modifier.fillMaxWidth().heightIn(min = 60.dp),
        color = color,
        border = BorderStroke(if (highlighted) 2.dp else 1.dp, if (enabled) ProtectionGreen else BubbleInkSub)
    ) {
        Box(Modifier.padding(12.dp), contentAlignment = Alignment.Center) {
            Text(stringResource(id), textAlign = TextAlign.Center, style = Typography.titleLarge,
                color = ink)
        }
    }
}

private fun actionColor(primary: Boolean, highlighted: Boolean, enabled: Boolean) = when {
    !enabled -> PathCream
    highlighted -> GroundLineGreen.copy(alpha = .15f)
    primary -> ProtectionGreen
    else -> PureWhite
}

@Composable
internal fun Choice(id: Int, selected: Boolean, multi: Boolean = false, size: Int = 22, click: () -> Unit) {
    val input = if (multi) Modifier.toggleable(selected, role = Role.Checkbox) { click() }
        else Modifier.selectable(selected, role = Role.RadioButton, onClick = click)
    val outline = if (selected) ProtectionGreen else BubbleInkSub.copy(alpha = .55f)
    Row(
        Modifier.fillMaxWidth().heightIn(min = 58.dp).clip(corners)
            .background(if (selected) GroundLineGreen.copy(alpha = .13f) else PureWhite)
            .border(if (selected) 2.dp else 1.dp, outline, corners)
            .then(input).padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (multi) Checkbox(selected, null) else RadioButton(selected, null)
        Text(stringResource(id), fontSize = size.sp, lineHeight = (size + 7).sp,
            color = BubbleInkTitle, fontWeight = FontWeight.Bold)
    }
}
