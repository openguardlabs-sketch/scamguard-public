package com.example.mvpv1.ui.home

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.mvpv1.ui.theme.*

/** Content-aware wooden signpost preview toggle with enamel cream status badge (AAA icon contrast). */
@Composable
internal fun WoodenProtectionSign(
    label: String,
    status: ProtectionVisualState,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) 0.96f else 1f, spring(dampingRatio = 0.7f, stiffness = 450f), label = "signScale")
    val plankShape = remember { RoundedCornerShape(8.dp) }
    Column(
        modifier.graphicsLayer { scaleX = scale; scaleY = scale }.widthIn(min = 116.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            Modifier.clip(plankShape)
                .semantics { role = Role.Button }
                .clickable(interaction, ripple(color = WoodInk.copy(alpha = 0.16f)), onClick = onClick)
                .drawWithCache {
                    val corner = CornerRadius(8.dp.toPx(), 8.dp.toPx())
                    val brush = Brush.verticalGradient(listOf(WoodTop, WoodBottom))
                    val grain = Path().apply {
                        moveTo(size.width * 0.08f, size.height * 0.34f)
                        quadraticTo(size.width * 0.5f, size.height * 0.14f, size.width * 0.92f, size.height * 0.44f)
                    }
                    onDrawBehind {
                        drawRoundRect(brush, cornerRadius = corner)
                        drawPath(grain, WoodGrain, style = Stroke(1.3.dp.toPx()))
                        drawRoundRect(WoodOutline, cornerRadius = corner, style = Stroke(1.5.dp.toPx()))
                    }
                }
                .padding(horizontal = 12.dp, vertical = 9.dp),
            contentAlignment = Alignment.Center
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                Box(Modifier.size(22.dp).background(SignBadgeCream, CircleShape), contentAlignment = Alignment.Center) {
                    ProtectionStatusIcon(status, size = 15.dp)
                }
                Text(label, color = WoodInk, style = MaterialTheme.typography.labelLarge)
            }
        }
        Spacer(
            Modifier.size(width = 16.dp, height = 18.dp).drawWithCache {
                onDrawBehind {
                    drawRect(WoodPost)
                    drawRect(WoodOutline.copy(alpha = 0.45f), size = Size(size.width * 0.22f, size.height))
                    drawGrassTuft(Offset(size.width * 0.5f, size.height), 0.78f, GrassSign)
                }
            }
        )
    }
}
