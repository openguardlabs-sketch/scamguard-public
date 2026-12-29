package com.example.mvpv1.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.mvpv1.R
import com.example.mvpv1.ui.theme.*

internal enum class HomeAction { SCAMS, FAMILY, STATS, SETTINGS, DISMISS_NOTICE }

internal data class HomeUiState(
    val status: ProtectionVisualState = ProtectionVisualState.CHECKING,
    val suspiciousCount: Int = 0,
    val dogName: String? = null,
    val noticeTitle: String? = null,
    val noticeBody: String? = null,
    val noticeTone: NoticeTone = NoticeTone.INFO
)

/** Calm Mount Fuji HomeScreen: scrollable at 200% scale, crisp AAA contrast, never hides OFF state. */
@Composable
internal fun HomeScreen(state: HomeUiState, onAction: (HomeAction) -> Unit, modifier: Modifier = Modifier) {
    Box(modifier.fillMaxSize().background(WashiCream)) {
        StorybookBackdrop(state.status)
        BoxWithConstraints(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
            val minContentHeight = maxHeight
            Column(
                Modifier.fillMaxWidth().heightIn(min = minContentHeight).verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                HomeHeader(state.status) { onAction(HomeAction.SETTINGS) }
                Column(
                    Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (state.noticeTitle != null) {
                        if (state.status == ProtectionVisualState.OFF) OffStateChip()
                        HeroNoticeCard(state.noticeTitle, state.noticeBody.orEmpty(), state.noticeTone) {
                            onAction(HomeAction.DISMISS_NOTICE)
                        }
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
}

@Composable
private fun HomeHeader(status: ProtectionVisualState, onSettingsHold: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier.weight(1f, fill = false),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ProtectionStatusIcon(status, size = 24.dp)
            Text(stringResource(R.string.app_name), color = ProtectionGreen, fontSize = 22.sp, fontWeight = FontWeight.Bold)
        }
        SunHitTarget(onSettingsHold, stringResource(R.string.sun_cd_hold))
    }
}

@Composable
private fun OffStateChip() {
    Surface(shape = RoundedCornerShape(999.dp), color = WarningTerracotta) {
        Text(
            stringResource(R.string.preview_toggle_off),
            color = BubbleCream,
            style = MaterialTheme.typography.labelLarge,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
        )
    }
}

@Composable
private fun HeroStatus(state: HomeUiState) {
    val activeDog = state.dogName?.takeIf { it.isNotBlank() } ?: stringResource(R.string.dog_name)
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
        else -> stringResource(R.string.status_protected_title, activeDog)
    }
    // Soft translucent backing guarantees >=7:1 contrast even if 200% text expands over Mount Fuji.
    Surface(shape = RoundedCornerShape(24.dp), color = WashiCream.copy(alpha = 0.78f)) {
        Column(
            Modifier.padding(horizontal = 24.dp, vertical = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            ProtectionStatusIcon(state.status, size = 60.dp)
            Text(heading, color = tint, fontSize = 36.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
            Text(message, color = tint, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
        }
    }
}
