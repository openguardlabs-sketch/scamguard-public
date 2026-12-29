package com.example.mvpv1.ui.home

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.mvpv1.R
import com.example.mvpv1.ui.theme.*

internal enum class NoticeTone { INFO, WARNING, DANGER, FAMILY }

private val ActionShape = RoundedCornerShape(19.dp)
private val PrimaryLipColor = Color(0xFF163C2A)
private val SecondaryBorderColor = Color(0xFF426A51)
private val SecondaryLipColor = Color(0xFFB2BEA9)
private val NeutralLipColor = Color(0xFFC9CEBD)

/**
 * Shared 3D tactile push-down button matching `plans/scamguard_home_v5.html`.
 * Draws a solid bottom thickness lip and physically depresses 3dp on press.
 */
@Composable
internal fun TactileActionButton(
    onClick: () -> Unit,
    containerColor: Color,
    contentColor: Color,
    borderColor: Color,
    lipColor: Color,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    lipDepth: Dp = 4.dp,
    minHeight: Dp = 60.dp,
    contentPadding: PaddingValues = PaddingValues(horizontal = 18.dp, vertical = 14.dp),
    content: @Composable RowScope.() -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val effectiveLip = if (enabled) lipDepth else 0.dp
    val pressOffset by animateDpAsState(
        targetValue = if (pressed && enabled) (lipDepth - 1.dp).coerceAtLeast(1.dp) else 0.dp,
        animationSpec = tween(durationMillis = 90),
        label = "tactilePress",
    )
    Box(modifier = modifier.padding(bottom = effectiveLip)) {
        if (enabled && lipDepth > 0.dp) {
            Surface(
                shape = ActionShape,
                color = lipColor,
                modifier = Modifier.matchParentSize().offset(y = effectiveLip),
            ) {}
        }
        OutlinedButton(
            onClick = onClick,
            enabled = enabled,
            interactionSource = interaction,
            shape = ActionShape,
            contentPadding = contentPadding,
            colors = ButtonDefaults.outlinedButtonColors(
                containerColor = containerColor,
                contentColor = contentColor,
                disabledContainerColor = PathCream,
                disabledContentColor = BubbleInkSub,
            ),
            border = BorderStroke(if (enabled) 2.dp else 1.5.dp, if (enabled) borderColor else NeutralLipColor),
            modifier = Modifier.fillMaxWidth().heightIn(min = minHeight).offset(y = pressOffset),
            content = content,
        )
    }
}

@Composable
internal fun HeroNoticeCard(
    title: String,
    body: String,
    tone: NoticeTone,
    modifier: Modifier = Modifier,
    onDismiss: () -> Unit,
) {
    val accent = when (tone) {
        NoticeTone.DANGER -> WarningTerracotta
        NoticeTone.WARNING -> WarningAmber
        NoticeTone.INFO, NoticeTone.FAMILY -> ProtectionGreen
    }
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(24.dp),
        color = BubbleCream,
        border = BorderStroke(1.6.dp, accent.copy(alpha = 0.45f)),
        shadowElevation = 4.dp,
    ) {
        Column(
            Modifier.padding(horizontal = 24.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(title, color = accent, style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center)
            Text(body, color = BubbleInkTitle, style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center)
            OutlinedButton(
                onClick = onDismiss,
                shape = RoundedCornerShape(999.dp),
                border = BorderStroke(1.2.dp, BubbleInkTitle),
                modifier = Modifier.heightIn(min = 48.dp),
            ) {
                Text(stringResource(R.string.warning_acknowledge), color = BubbleInkTitle, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
internal fun PrimaryScamButton(count: Int, modifier: Modifier = Modifier, onClick: () -> Unit) {
    TactileActionButton(
        onClick = onClick,
        containerColor = ProtectionGreen,
        contentColor = BubbleCream,
        borderColor = ProtectionGreen,
        lipColor = PrimaryLipColor,
        lipDepth = 5.dp,
        minHeight = 62.dp,
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
        ) {
            if (count > 0) {
                Surface(shape = RoundedCornerShape(8.dp), color = CountBadgeGold) {
                    Text(
                        stringResource(R.string.count_badge_format, count),
                        color = BubbleInkTitle,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    )
                }
            } else {
                RockVectorIcon(RockIcon.WARNING, tint = BubbleCream, glyphColor = ProtectionGreen)
            }
            Text(
                stringResource(R.string.rock_scams_title),
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                modifier = Modifier.weight(1f, fill = false),
            )
        }
    }
}

@Composable
internal fun SecondaryActionButton(label: String, icon: RockIcon, modifier: Modifier = Modifier, onClick: () -> Unit) {
    TactileActionButton(
        onClick = onClick,
        containerColor = PureWhite,
        contentColor = ProtectionGreen,
        borderColor = SecondaryBorderColor,
        lipColor = SecondaryLipColor,
        lipDepth = 4.dp,
        minHeight = 60.dp,
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
        ) {
            RockVectorIcon(icon, tint = ProtectionGreen, glyphColor = PureWhite)
            Text(
                label,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                modifier = Modifier.weight(1f, fill = false),
            )
        }
    }
}

@Composable
internal fun HomeStylePrimaryButton(label: String, enabled: Boolean = true, modifier: Modifier = Modifier, onClick: () -> Unit) {
    TactileActionButton(
        onClick = onClick,
        enabled = enabled,
        containerColor = ProtectionGreen,
        contentColor = BubbleCream,
        borderColor = ProtectionGreen,
        lipColor = PrimaryLipColor,
        lipDepth = 5.dp,
        minHeight = 62.dp,
        modifier = modifier.fillMaxWidth(),
    ) {
        Text(label, fontSize = 20.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
    }
}

@Composable
internal fun HomeStyleSecondaryButton(label: String, enabled: Boolean = true, modifier: Modifier = Modifier, onClick: () -> Unit) {
    TactileActionButton(
        onClick = onClick,
        enabled = enabled,
        containerColor = PureWhite,
        contentColor = ProtectionGreen,
        borderColor = SecondaryBorderColor,
        lipColor = SecondaryLipColor,
        lipDepth = 4.dp,
        minHeight = 60.dp,
        modifier = modifier.fillMaxWidth(),
    ) {
        Text(label, fontSize = 20.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
    }
}
