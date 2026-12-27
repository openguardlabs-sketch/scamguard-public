package com.example.mvpv1.ui.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.mvpv1.R
import com.example.mvpv1.ui.theme.BubbleCream
import com.example.mvpv1.ui.theme.CheckingInk
import com.example.mvpv1.ui.theme.ProtectionGreen
import com.example.mvpv1.ui.theme.WarningTerracotta

internal enum class HomeAction { SCAMS, FAMILY, STATS, SETTINGS, DISMISS_NOTICE }

internal data class HomeUiState(
    val status: ProtectionVisualState = ProtectionVisualState.CHECKING,
    val suspiciousCount: Int = 0,
    val todayBlockedCount: Int = 0,
    val noticeTitle: String? = null,
    val noticeBody: String? = null
)

private val CountBadgeGold = Color(0xFFE7CC80)
private val WashiCream = Color(0xFFFAF6EC)

/** Calm Mount Fuji & centered-shield HomeScreen tuned for crisp 100% and 200% font scale. */
@Composable
internal fun HomeScreen(state: HomeUiState, onAction: (HomeAction) -> Unit, modifier: Modifier = Modifier) {
    Box(modifier.fillMaxSize().background(WashiCream)) {
        StorybookBackdrop(state.status)
        Column(
            Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            HomeHeader(onSettingsHold = { onAction(HomeAction.SETTINGS) })
            Box(
                Modifier.fillMaxWidth().weight(1f).padding(horizontal = 24.dp),
                contentAlignment = Alignment.Center
            ) {
                if (state.noticeTitle != null) {
                    HeroNoticeCard(state.noticeTitle, state.noticeBody.orEmpty()) { onAction(HomeAction.DISMISS_NOTICE) }
                } else {
                    HeroStatus(state)
                }
            }
            Column(
                Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                PrimaryScamButton(state.suspiciousCount) { onAction(HomeAction.SCAMS) }
                SecondaryActionButton(stringResource(R.string.rock_family_title), RockIcon.PHONE) { onAction(HomeAction.FAMILY) }
                SecondaryActionButton(stringResource(R.string.rock_stats_title), RockIcon.CHART) { onAction(HomeAction.STATS) }
            }
        }
    }
}

@Composable
private fun HomeHeader(onSettingsHold: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ProtectionStatusIcon(ProtectionVisualState.ON, size = 24.dp)
            Text(
                stringResource(R.string.app_name),
                color = ProtectionGreen,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        SunHitTarget(onSettingsHold, stringResource(R.string.sun_cd_settings))
    }
}

@Composable
private fun HeroStatus(state: HomeUiState) {
    val heading = when (state.status) {
        ProtectionVisualState.ON -> stringResource(R.string.preview_toggle_on)
        ProtectionVisualState.OFF -> stringResource(R.string.preview_toggle_off)
        ProtectionVisualState.CHECKING -> stringResource(R.string.status_checking_title)
    }
    val tint = when (state.status) {
        ProtectionVisualState.ON -> ProtectionGreen
        ProtectionVisualState.OFF -> WarningTerracotta
        ProtectionVisualState.CHECKING -> CheckingInk
    }
    val message = when {
        state.status == ProtectionVisualState.OFF -> stringResource(R.string.status_off_sub)
        state.status == ProtectionVisualState.CHECKING -> stringResource(R.string.status_checking_sub)
        state.suspiciousCount > 0 -> stringResource(R.string.rock_scams_sub, state.suspiciousCount)
        else -> stringResource(R.string.status_protected_sub)
    }
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        ProtectionStatusIcon(state.status, size = 60.dp)
        Text(heading, color = tint, fontSize = 36.sp, fontWeight = FontWeight.Bold, maxLines = 1)
        Text(message, color = tint, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
    }
}

@Composable
private fun HeroNoticeCard(title: String, body: String, onDismiss: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = BubbleCream,
        border = BorderStroke(1.5.dp, ProtectionGreen.copy(alpha = 0.25f)),
        shadowElevation = 4.dp
    ) {
        Column(
            Modifier.padding(horizontal = 24.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(title, color = ProtectionGreen, style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center)
            Text(body, color = Color(0xFF23211C), style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center)
            OutlinedButton(
                onClick = onDismiss,
                shape = RoundedCornerShape(999.dp),
                border = BorderStroke(1.dp, Color(0xFF23211C)),
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text(stringResource(R.string.warning_acknowledge), color = Color(0xFF23211C), fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun PrimaryScamButton(count: Int, onClick: () -> Unit) {
    OutlinedButton(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        colors = ButtonDefaults.outlinedButtonColors(containerColor = ProtectionGreen, contentColor = BubbleCream),
        border = null,
        modifier = Modifier.fillMaxWidth().heightIn(min = 62.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            if (count > 0) {
                Surface(shape = RoundedCornerShape(8.dp), color = CountBadgeGold) {
                    Text(
                        "${count}件",
                        color = Color(0xFF23211C),
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            } else {
                RockVectorIcon(RockIcon.WARNING)
            }
            Text(stringResource(R.string.rock_scams_title), fontSize = 20.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun SecondaryActionButton(label: String, icon: RockIcon, onClick: () -> Unit) {
    OutlinedButton(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        colors = ButtonDefaults.outlinedButtonColors(containerColor = Color.White, contentColor = ProtectionGreen),
        border = BorderStroke(1.5.dp, ProtectionGreen.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth().heightIn(min = 60.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            RockVectorIcon(icon)
            Text(label, fontSize = 20.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}
