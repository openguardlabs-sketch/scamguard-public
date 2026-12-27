package com.example.mvpv1.ui.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.mvpv1.R
import com.example.mvpv1.ui.theme.*

internal enum class NoticeTone { INFO, WARNING, DANGER, FAMILY }

@Composable
internal fun HeroNoticeCard(
    title: String,
    body: String,
    tone: NoticeTone,
    modifier: Modifier = Modifier,
    onDismiss: () -> Unit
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
        shadowElevation = 4.dp
    ) {
        Column(
            Modifier.padding(horizontal = 24.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(title, color = accent, style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center)
            Text(body, color = BubbleInkTitle, style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center)
            OutlinedButton(
                onClick = onDismiss,
                shape = RoundedCornerShape(999.dp),
                border = BorderStroke(1.2.dp, BubbleInkTitle),
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text(stringResource(R.string.warning_acknowledge), color = BubbleInkTitle, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
internal fun PrimaryScamButton(count: Int, modifier: Modifier = Modifier, onClick: () -> Unit) {
    OutlinedButton(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        colors = ButtonDefaults.outlinedButtonColors(containerColor = ProtectionGreen, contentColor = BubbleCream),
        border = null,
        modifier = modifier.fillMaxWidth().heightIn(min = 62.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally)
        ) {
            if (count > 0) {
                Surface(shape = RoundedCornerShape(8.dp), color = CountBadgeGold) {
                    Text(
                        stringResource(R.string.count_badge_format, count),
                        color = BubbleInkTitle,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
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
                modifier = Modifier.weight(1f, fill = false)
            )
        }
    }
}

@Composable
internal fun SecondaryActionButton(label: String, icon: RockIcon, modifier: Modifier = Modifier, onClick: () -> Unit) {
    OutlinedButton(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        colors = ButtonDefaults.outlinedButtonColors(containerColor = PureWhite, contentColor = ProtectionGreen),
        border = BorderStroke(1.5.dp, ProtectionGreen.copy(alpha = 0.45f)),
        modifier = modifier.fillMaxWidth().heightIn(min = 60.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally)
        ) {
            RockVectorIcon(icon, tint = ProtectionGreen, glyphColor = PureWhite)
            Text(
                label,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                modifier = Modifier.weight(1f, fill = false)
            )
        }
    }
}
