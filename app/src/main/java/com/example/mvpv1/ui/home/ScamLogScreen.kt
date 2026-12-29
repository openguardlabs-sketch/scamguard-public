package com.example.mvpv1.ui.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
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

/** Screen 2A: calm one-card-at-a-time metadata log matching the finalized design. */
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

    Column(
        Modifier.fillMaxSize().background(WashiCream).navigationBarsPadding()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        FujiTopHeader(title = stringResource(R.string.log_title), heightDp = 152, onBack = onBack)
        Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            CountPillsRow(todayCount = todayCount, waitingCount = cards.size)
            if (cards.isEmpty()) {
                EmptyLogCard(todayCount = todayCount, status = status, dogName = dogName, onBack = onBack)
            } else {
                val active = cards[safeIndex]
                CounterDivider(stringResource(R.string.log_position, cards.size, safeIndex + 1))
                MetadataCard(active)
                PrimaryGreenButton(stringResource(R.string.log_check_button)) { onCheckCard(active.cardId) }
                OutlinedActionButton(stringResource(R.string.log_remove_button)) { onRemoveCard(active.cardId) }
                PrevNextRow(
                    canPrev = safeIndex > 0,
                    canNext = safeIndex < cards.lastIndex,
                    onPrev = { index = (safeIndex - 1).coerceAtLeast(0) },
                    onNext = { index = (safeIndex + 1).coerceAtMost(cards.lastIndex) },
                )
            }
            Spacer(Modifier.height(12.dp))
        }
    }
}

@Composable
internal fun FujiTopHeader(title: String, heightDp: Int, onBack: () -> Unit) {
    Box(Modifier.fillMaxWidth().heightIn(min = heightDp.dp)) {
        Image(
            painter = painterResource(R.drawable.bg_fuji_welcome),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.matchParentSize(),
        )
        Row(
            Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            TextButton(
                onClick = onBack,
                modifier = Modifier.heightIn(min = 48.dp).widthIn(min = 48.dp),
            ) { Text("←", color = BubbleInkTitle, fontSize = 24.sp, fontWeight = FontWeight.Bold) }
            Text(
                title,
                color = BubbleInkTitle,
                style = Typography.titleLarge,
                modifier = Modifier.weight(1f).semantics { heading() },
            )
        }
    }
}

@Composable
private fun CountPillsRow(todayCount: Int, waitingCount: Int) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Surface(
            shape = RoundedCornerShape(999.dp),
            color = BubbleCream,
            border = BorderStroke(1.5.dp, ProtectionGreen),
            modifier = Modifier.weight(1f),
        ) {
            Text(
                stringResource(R.string.log_detected_today, todayCount),
                color = ProtectionGreen,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
            )
        }
        Surface(
            shape = RoundedCornerShape(999.dp),
            color = CountBadgeGold.copy(alpha = 0.5f),
            border = BorderStroke(1.5.dp, WarningAmber),
            modifier = Modifier.weight(1f),
        ) {
            Text(
                stringResource(R.string.log_waiting, waitingCount),
                color = BubbleInkTitle,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
            )
        }
    }
}

@Composable
private fun CounterDivider(label: String) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        HorizontalDivider(Modifier.weight(1f), color = PathCream, thickness = 1.5.dp)
        Text(label, color = BubbleInkSub, fontWeight = FontWeight.Bold)
        HorizontalDivider(Modifier.weight(1f), color = PathCream, thickness = 1.5.dp)
    }
}

@Composable
private fun MetadataCard(card: LogCardSummary) {
    val isDangerous = card.level == Verdict.DANGEROUS
    val accent = if (isDangerous) WarningTerracotta else WarningAmber
    val badgeBg = Color(ScamLogSanitizer.badgeColorHex(card.appLabel))
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = BubbleCream,
        border = BorderStroke(1.5.dp, accent.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            Modifier.fillMaxWidth().padding(18.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Box(
                Modifier.size(56.dp).clip(RoundedCornerShape(14.dp)).background(badgeBg),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    card.appLabel.take(4),
                    color = PureWhite,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                )
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(card.appLabel, color = BubbleInkTitle, style = Typography.titleLarge)
                Text(card.timeLabel, color = BubbleInkSub, fontSize = 18.sp, fontWeight = FontWeight.Medium)
            }
            LevelPill(level = card.level, filled = true)
        }
    }
}

@Composable
internal fun LevelPill(level: Verdict, filled: Boolean) {
    val isDangerous = level == Verdict.DANGEROUS
    val accent = if (isDangerous) WarningTerracotta else WarningAmber
    val label = stringResource(if (isDangerous) R.string.warning_dangerous_title else R.string.warning_suspicious_title)
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = if (filled) accent else BubbleCream,
        border = if (filled) null else BorderStroke(1.5.dp, accent),
    ) {
        Text(
            "! $label",
            color = if (filled) PureWhite else accent,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
        )
    }
}

@Composable
private fun EmptyLogCard(todayCount: Int, status: ProtectionVisualState, dogName: String, onBack: () -> Unit) {
    val isOff = status == ProtectionVisualState.OFF
    val message = when {
        isOff -> stringResource(R.string.log_empty_off)
        todayCount > 0 -> stringResource(R.string.log_empty_with_count, todayCount)
        else -> stringResource(R.string.log_empty_clear, dogName)
    }
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = BubbleCream,
        border = BorderStroke(1.5.dp, if (isOff) WarningTerracotta else PathCream),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Text(
            message,
            color = if (isOff) WarningTerracotta else BubbleInkTitle,
            style = Typography.titleMedium,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(24.dp),
        )
    }
    PrimaryGreenButton(stringResource(R.string.settings_return_home), onBack)
}

@Composable
internal fun PrimaryGreenButton(label: String, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = ProtectionGreen,
        modifier = Modifier.fillMaxWidth().heightIn(min = 58.dp).semantics { role = Role.Button },
    ) {
        Box(Modifier.padding(horizontal = 18.dp, vertical = 14.dp), contentAlignment = Alignment.Center) {
            Text(label, color = PureWhite, style = Typography.titleLarge, textAlign = TextAlign.Center)
        }
    }
}

@Composable
internal fun OutlinedActionButton(label: String, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = BubbleCream,
        border = BorderStroke(1.5.dp, ProtectionGreen),
        modifier = Modifier.fillMaxWidth().heightIn(min = 54.dp).semantics { role = Role.Button },
    ) {
        Box(Modifier.padding(horizontal = 18.dp, vertical = 12.dp), contentAlignment = Alignment.Center) {
            Text(label, color = ProtectionGreen, style = Typography.titleMedium, textAlign = TextAlign.Center)
        }
    }
}

@Composable
private fun PrevNextRow(canPrev: Boolean, canNext: Boolean, onPrev: () -> Unit, onNext: () -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        OutlinedButton(
            onClick = onPrev,
            enabled = canPrev,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.weight(1f).heightIn(min = 52.dp),
        ) { Text("← ${stringResource(R.string.log_prev)}", style = Typography.titleMedium) }
        Button(
            onClick = onNext,
            enabled = canNext,
            colors = ButtonDefaults.buttonColors(containerColor = ProtectionGreen, contentColor = PureWhite),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.weight(1f).heightIn(min = 52.dp),
        ) { Text("${stringResource(R.string.log_next)} →", style = Typography.titleMedium) }
    }
}
