package com.example.mvpv1.ui.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.mvpv1.R
import com.example.mvpv1.engine.api.Verdict
import com.example.mvpv1.ui.theme.*

/** Metadata-only item rendered on Screen 2A (no sender, no body, no links). */
internal data class LogCardSummary(
    val cardId: String,
    val appLabel: String,
    val timeLabel: String,
    val level: Verdict,
)

private val CardShape = RoundedCornerShape(24.dp)
private val ButtonShape = RoundedCornerShape(18.dp)
private val PillShape = RoundedCornerShape(999.dp)

/** Screen 2A: metadata-only log styled identically to HomeScreen & HomeButtons. */
@Composable
internal fun ScamLogScreen(
    cards: List<LogCardSummary>,
    todayCount: Int,
    status: ProtectionVisualState,
    dogName: String,
    onCheckCard: (String) -> Unit,
    onRemoveCard: (String) -> Unit,
    onBack: () -> Unit,
) {
    var index by remember { mutableIntStateOf(0) }
    val safeIndex = ScamLogSanitizer.clampedIndex(index, cards.size)
    LaunchedEffect(cards.size) { index = safeIndex }

    Box(Modifier.fillMaxSize().background(WashiCream)) {
        StorybookBackdrop(status)
        BoxWithConstraints(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
            val minContentHeight = maxHeight
            Column(
                Modifier.fillMaxWidth().heightIn(min = minContentHeight).verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                LogHeader(stringResource(R.string.log_title), onBack)
                Column(
                    Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    CountPillsRow(todayCount = todayCount, waitingCount = cards.size)
                    if (cards.isEmpty()) {
                        EmptyLogCard(todayCount = todayCount, status = status, dogName = dogName)
                    } else {
                        CounterDivider(stringResource(R.string.log_position, cards.size, safeIndex + 1))
                        MetadataCard(cards[safeIndex])
                    }
                }
                Column(
                    Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    if (cards.isEmpty()) {
                        HomeStylePrimaryButton(stringResource(R.string.settings_return_home), onClick = onBack)
                    } else {
                        val active = cards[safeIndex]
                        HomeStylePrimaryButton(stringResource(R.string.log_check_button)) { onCheckCard(active.cardId) }
                        HomeStyleSecondaryButton(stringResource(R.string.log_remove_button)) { onRemoveCard(active.cardId) }
                        PrevNextRow(
                            canPrev = safeIndex > 0,
                            canNext = safeIndex < cards.lastIndex,
                            onPrev = { index = (safeIndex - 1).coerceAtLeast(0) },
                            onNext = { index = (safeIndex + 1).coerceAtMost(cards.lastIndex) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun LogHeader(title: String, onBack: () -> Unit) {
    val backLabel = stringResource(R.string.setup_back)
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(
            onClick = onBack,
            modifier = Modifier.size(48.dp).semantics { contentDescription = backLabel },
        ) {
            Canvas(Modifier.size(24.dp)) {
                val tip = Offset(size.width * 0.28f, center.y)
                drawLine(BubbleInkTitle, center + Offset(5.dp.toPx(), -10.dp.toPx()), tip, 3.dp.toPx(), StrokeCap.Round)
                drawLine(BubbleInkTitle, tip, center + Offset(5.dp.toPx(), 10.dp.toPx()), 3.dp.toPx(), StrokeCap.Round)
            }
        }
        Text(
            title,
            color = ProtectionGreen,
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            modifier = Modifier.weight(1f).semantics { heading() },
        )
        // Mirror the 48dp back button so the title sits optically dead-center.
        Spacer(Modifier.size(48.dp))
    }
}

@Composable
private fun CountPillsRow(todayCount: Int, waitingCount: Int) {
    Row(Modifier.fillMaxWidth().height(IntrinsicSize.Max), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        CountPill(
            text = stringResource(R.string.log_detected_today, todayCount),
            bg = BubbleCream,
            border = ProtectionGreen.copy(alpha = 0.55f),
            ink = ProtectionGreen,
            modifier = Modifier.weight(1f).fillMaxHeight(),
        )
        CountPill(
            text = stringResource(R.string.log_waiting, waitingCount),
            bg = CountBadgeGold.copy(alpha = 0.55f),
            border = WarningAmber.copy(alpha = 0.55f),
            ink = BubbleInkTitle,
            modifier = Modifier.weight(1f).fillMaxHeight(),
        )
    }
}

@Composable
private fun CountPill(text: String, bg: Color, border: Color, ink: Color, modifier: Modifier = Modifier) {
    Surface(
        shape = PillShape,
        color = bg,
        border = BorderStroke(1.5.dp, border),
        shadowElevation = 2.dp,
        modifier = modifier,
    ) {
        Box(Modifier.padding(horizontal = 12.dp, vertical = 12.dp), contentAlignment = Alignment.Center) {
            Text(text, color = ink, fontSize = 15.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
        }
    }
}

@Composable
private fun CounterDivider(label: String) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        HorizontalDivider(Modifier.weight(1f), color = BubbleInkSub.copy(alpha = 0.25f), thickness = 1.dp)
        Surface(shape = PillShape, color = WashiCream.copy(alpha = 0.85f)) {
            Text(
                label,
                color = BubbleInkSub,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 2.dp),
            )
        }
        HorizontalDivider(Modifier.weight(1f), color = BubbleInkSub.copy(alpha = 0.25f), thickness = 1.dp)
    }
}

@Composable
private fun MetadataCard(card: LogCardSummary) {
    val isDangerous = card.level == Verdict.DANGEROUS
    val accent = if (isDangerous) WarningTerracotta else WarningAmber
    val badgeBg = Color(ScamLogSanitizer.badgeColorHex(card.appLabel))
    Surface(
        shape = CardShape,
        color = BubbleCream,
        border = BorderStroke(1.6.dp, accent.copy(alpha = 0.45f)),
        shadowElevation = 4.dp,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 24.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Box(
                Modifier.size(60.dp).clip(RoundedCornerShape(16.dp)).background(badgeBg),
                contentAlignment = Alignment.Center,
            ) {
                Text(card.appLabel.take(4), color = PureWhite, fontSize = 14.sp, fontWeight = FontWeight.Bold, maxLines = 1)
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(card.appLabel, color = BubbleInkTitle, style = Typography.titleLarge)
                Text(card.timeLabel, color = BubbleInkSub, fontSize = 18.sp, fontWeight = FontWeight.Medium)
            }
            LevelShieldPill(level = card.level, filled = true)
        }
    }
}

@Composable
internal fun LevelShieldPill(level: Verdict, filled: Boolean) {
    val isDangerous = level == Verdict.DANGEROUS
    val accent = if (isDangerous) WarningTerracotta else WarningAmber
    val fg = if (filled) BubbleCream else accent
    val label = stringResource(if (isDangerous) R.string.warning_dangerous_title else R.string.warning_suspicious_title)
    Surface(
        shape = PillShape,
        color = if (filled) accent else BubbleCream,
        border = if (filled) null else BorderStroke(1.5.dp, accent.copy(alpha = 0.65f)),
    ) {
        Row(
            Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            AlertShieldGlyph(shieldColor = fg, markColor = if (filled) accent else BubbleCream)
            Text(label, color = fg, fontSize = 15.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun AlertShieldGlyph(shieldColor: Color, markColor: Color) {
    Canvas(Modifier.size(16.dp)) {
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
        drawLine(markColor, Offset(w * 0.5f, h * 0.28f), Offset(w * 0.5f, h * 0.56f), w * 0.13f, StrokeCap.Round)
        drawCircle(markColor, w * 0.075f, Offset(w * 0.5f, h * 0.74f))
    }
}

@Composable
private fun EmptyLogCard(todayCount: Int, status: ProtectionVisualState, dogName: String) {
    val isOff = status == ProtectionVisualState.OFF
    val accent = if (isOff) WarningTerracotta else ProtectionGreen
    val message = when {
        isOff -> stringResource(R.string.log_empty_off)
        todayCount > 0 -> stringResource(R.string.log_empty_with_count, todayCount)
        else -> stringResource(R.string.log_empty_clear, dogName)
    }
    Surface(
        shape = CardShape,
        color = BubbleCream,
        border = BorderStroke(1.6.dp, accent.copy(alpha = 0.45f)),
        shadowElevation = 4.dp,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            Modifier.padding(horizontal = 24.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            ProtectionStatusIcon(status, size = 48.dp)
            Text(message, color = if (isOff) WarningTerracotta else BubbleInkTitle, style = Typography.titleMedium, textAlign = TextAlign.Center)
        }
    }
}

@Composable
internal fun HomeStylePrimaryButton(label: String, onClick: () -> Unit) {
    OutlinedButton(
        onClick = onClick,
        shape = ButtonShape,
        colors = ButtonDefaults.outlinedButtonColors(containerColor = ProtectionGreen, contentColor = BubbleCream),
        border = null,
        modifier = Modifier.fillMaxWidth().heightIn(min = 62.dp),
    ) {
        Text(label, fontSize = 20.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
    }
}

@Composable
internal fun HomeStyleSecondaryButton(label: String, onClick: () -> Unit) {
    OutlinedButton(
        onClick = onClick,
        shape = ButtonShape,
        colors = ButtonDefaults.outlinedButtonColors(containerColor = PureWhite, contentColor = ProtectionGreen),
        border = BorderStroke(1.5.dp, ProtectionGreen.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth().heightIn(min = 60.dp),
    ) {
        Text(label, fontSize = 20.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
    }
}

@Composable
private fun PrevNextRow(canPrev: Boolean, canNext: Boolean, onPrev: () -> Unit, onNext: () -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        OutlinedButton(
            onClick = onPrev,
            enabled = canPrev,
            shape = ButtonShape,
            colors = ButtonDefaults.outlinedButtonColors(
                containerColor = PureWhite,
                contentColor = ProtectionGreen,
                disabledContainerColor = PathCream.copy(alpha = 0.7f),
                disabledContentColor = BubbleInkSub.copy(alpha = 0.55f),
            ),
            border = BorderStroke(1.5.dp, if (canPrev) ProtectionGreen.copy(alpha = 0.45f) else PathCream),
            modifier = Modifier.weight(1f).heightIn(min = 56.dp),
        ) { Text(stringResource(R.string.log_prev), fontSize = 18.sp, fontWeight = FontWeight.Bold) }
        OutlinedButton(
            onClick = onNext,
            enabled = canNext,
            shape = ButtonShape,
            colors = ButtonDefaults.outlinedButtonColors(
                containerColor = ProtectionGreen,
                contentColor = BubbleCream,
                disabledContainerColor = PathCream.copy(alpha = 0.7f),
                disabledContentColor = BubbleInkSub.copy(alpha = 0.55f),
            ),
            border = null,
            modifier = Modifier.weight(1f).heightIn(min = 56.dp),
        ) { Text(stringResource(R.string.log_next), fontSize = 18.sp, fontWeight = FontWeight.Bold) }
    }
}
