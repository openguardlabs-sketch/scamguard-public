package com.example.mvpv1.ui.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ScrollState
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
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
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
import kotlinx.coroutines.launch

/** Metadata-only item rendered on Screen 2A (no sender, no body, no links). */
internal data class LogCardSummary(
    val cardId: String,
    val appLabel: String,
    val timeLabel: String,
    val level: Verdict,
)

private val CardShape = RoundedCornerShape(24.dp)
private val PillShape = RoundedCornerShape(999.dp)

/** Screen 2A: metadata-only log styled identically to HomeScreen & Home v5 3D buttons. */
@Composable
internal fun ScamLogScreen(
    cards: List<LogCardSummary>,
    todayCount: Int,
    status: ProtectionVisualState,
    dogName: String,
    activeCardId: String?,
    unavailable: Boolean,
    onSelectActiveCard: (String?) -> Unit,
    onCheckCard: (String) -> Unit,
    onRemoveCard: (String) -> Unit,
    onBack: () -> Unit,
) {
    val scroll = rememberScrollState()
    val resolvedIndex = cards.indexOfFirst { it.cardId == activeCardId }.takeIf { it >= 0 } ?: 0
    val safeIndex = ScamLogSanitizer.clampedIndex(resolvedIndex, cards.size)
    LaunchedEffect(cards, activeCardId) {
        val wanted = cards.getOrNull(safeIndex)?.cardId
        if (wanted != activeCardId) onSelectActiveCard(wanted)
    }

    Box(Modifier.fillMaxSize().background(WashiCream)) {
        StorybookBackdrop(status)
        BoxWithConstraints(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
            val minContentHeight = maxHeight
            Column(
                Modifier.fillMaxWidth().heightIn(min = minContentHeight).verticalScroll(scroll),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                LogHeader(stringResource(R.string.log_title), onBack)
                Column(
                    Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    if (!unavailable) CountPillsRow(todayCount = todayCount, waitingCount = cards.size)
                    when {
                        unavailable -> EmptyLogCard(todayCount, status, dogName, unavailable = true)
                        cards.isEmpty() -> EmptyLogCard(todayCount, status, dogName, unavailable = false)
                        else -> {
                            CounterDivider(stringResource(R.string.log_position, cards.size, safeIndex + 1))
                            MetadataCard(cards[safeIndex])
                        }
                    }
                }
                Column(
                    Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    if (unavailable || cards.isEmpty()) {
                        HomeStylePrimaryButton(stringResource(R.string.settings_return_home), onClick = onBack)
                    } else {
                        val active = cards[safeIndex]
                        HomeStylePrimaryButton(stringResource(R.string.log_check_button)) { onCheckCard(active.cardId) }
                        HomeStyleSecondaryButton(stringResource(R.string.log_remove_button)) { onRemoveCard(active.cardId) }
                        PrevNextRow(
                            canPrev = safeIndex > 0,
                            canNext = safeIndex < cards.lastIndex,
                            onPrev = { onSelectActiveCard(cards[(safeIndex - 1).coerceAtLeast(0)].cardId) },
                            onNext = { onSelectActiveCard(cards[(safeIndex + 1).coerceAtMost(cards.lastIndex)].cardId) },
                        )
                    }
                }
            }
            ScrollCuePill(scroll, Modifier.align(Alignment.BottomCenter).padding(bottom = 12.dp, start = 16.dp, end = 16.dp))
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
            fontSize = 21.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            modifier = Modifier.weight(1f).semantics { heading() },
        )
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
        Surface(shape = PillShape, color = WashiCream.copy(alpha = 0.88f)) {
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
    val compact = LocalDensity.current.fontScale >= 1.35f
    Surface(
        shape = CardShape,
        color = BubbleCream,
        border = BorderStroke(1.6.dp, accent.copy(alpha = 0.45f)),
        shadowElevation = 4.dp,
        modifier = Modifier.fillMaxWidth().semantics(mergeDescendants = true) {},
    ) {
        if (compact) {
            Column(
                Modifier.fillMaxWidth().padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    AppBadge(card.appLabel)
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(card.appLabel, color = BubbleInkTitle, style = Typography.titleLarge)
                        Text(card.timeLabel, color = BubbleInkSub, fontSize = 18.sp, fontWeight = FontWeight.Medium)
                    }
                }
                LevelShieldPill(level = card.level, filled = true)
            }
        } else {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 24.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                AppBadge(card.appLabel)
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(card.appLabel, color = BubbleInkTitle, style = Typography.titleLarge)
                    Text(card.timeLabel, color = BubbleInkSub, fontSize = 18.sp, fontWeight = FontWeight.Medium)
                }
                LevelShieldPill(level = card.level, filled = true)
            }
        }
    }
}

@Composable
private fun AppBadge(appLabel: String) {
    val badgeBg = Color(ScamLogSanitizer.badgeColorHex(appLabel))
    val monogram = ScamLogSanitizer.badgeMonogram(appLabel)
    Box(
        Modifier.size(56.dp).clip(RoundedCornerShape(16.dp)).background(badgeBg).clearAndSetSemantics {},
        contentAlignment = Alignment.Center,
    ) {
        Text(monogram, color = PureWhite, fontSize = 18.sp, fontWeight = FontWeight.Bold, maxLines = 1)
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
private fun EmptyLogCard(todayCount: Int, status: ProtectionVisualState, dogName: String, unavailable: Boolean) {
    val accent = when {
        unavailable -> CheckingInk
        status == ProtectionVisualState.OFF -> WarningTerracotta
        status == ProtectionVisualState.CHECKING -> CheckingInk
        else -> ProtectionGreen
    }
    val message = when {
        unavailable -> stringResource(R.string.log_unavailable)
        status == ProtectionVisualState.OFF -> stringResource(R.string.log_empty_off)
        status == ProtectionVisualState.CHECKING && todayCount == 0 -> stringResource(R.string.log_empty_checking)
        todayCount > 0 -> stringResource(R.string.log_empty_with_count, todayCount)
        else -> stringResource(R.string.log_empty_clear, dogName)
    }
    val iconState = if (unavailable) ProtectionVisualState.CHECKING else status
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
            ProtectionStatusIcon(iconState, size = 48.dp)
            Text(message, color = accent, style = Typography.titleMedium, textAlign = TextAlign.Center)
        }
    }
}

@Composable
private fun PrevNextRow(canPrev: Boolean, canNext: Boolean, onPrev: () -> Unit, onNext: () -> Unit) {
    val compactPad = PaddingValues(horizontal = 12.dp, vertical = 10.dp)
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        TactileActionButton(
            onClick = onPrev,
            enabled = canPrev,
            containerColor = PureWhite,
            contentColor = ProtectionGreen,
            borderColor = Color(0xFF426A51),
            lipColor = Color(0xFFB2BEA9),
            lipDepth = 4.dp,
            minHeight = 56.dp,
            contentPadding = compactPad,
            modifier = Modifier.weight(1f),
        ) { Text(stringResource(R.string.log_prev), fontSize = 18.sp, fontWeight = FontWeight.Bold) }
        TactileActionButton(
            onClick = onNext,
            enabled = canNext,
            containerColor = ProtectionGreen,
            contentColor = BubbleCream,
            borderColor = ProtectionGreen,
            lipColor = Color(0xFF163C2A),
            lipDepth = 4.dp,
            minHeight = 56.dp,
            contentPadding = compactPad,
            modifier = Modifier.weight(1f),
        ) { Text(stringResource(R.string.log_next), fontSize = 18.sp, fontWeight = FontWeight.Bold) }
    }
}

/** Tactile scroll-down cue pill that scales naturally with the active font size. */
@Composable
internal fun ScrollCuePill(scroll: ScrollState, modifier: Modifier = Modifier) {
    if (!scroll.canScrollForward) return
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val stepPx = with(density) { 260.dp.roundToPx() }
    Surface(
        onClick = { scope.launch { scroll.animateScrollTo((scroll.value + stepPx).coerceAtMost(scroll.maxValue)) } },
        shape = PillShape,
        color = BubbleCream,
        border = BorderStroke(2.dp, ProtectionGreen),
        shadowElevation = 6.dp,
        modifier = modifier.heightIn(min = 48.dp),
    ) {
        Text(
            "↓ ${stringResource(R.string.log_scroll_more)}",
            color = ProtectionGreen,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
        )
    }
}
