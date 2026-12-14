package com.example.mvpv1.ui.home

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.example.mvpv1.R
import com.example.mvpv1.ui.theme.*

internal enum class HomeAction { SCAMS, FAMILY, STATS, SETTINGS }

internal data class HomeUiState(
    val isProtected: Boolean = true,
    val suspiciousCount: Int = 0,
    val todayBlockedCount: Int = 0
)

private val WALK_FRAMES = listOf(
    R.drawable.shiba_walk_00, R.drawable.shiba_walk_01, R.drawable.shiba_walk_02, R.drawable.shiba_walk_03,
    R.drawable.shiba_walk_04, R.drawable.shiba_walk_05, R.drawable.shiba_walk_06, R.drawable.shiba_walk_07,
    R.drawable.shiba_walk_08, R.drawable.shiba_walk_09, R.drawable.shiba_walk_10, R.drawable.shiba_walk_11,
    R.drawable.shiba_walk_12, R.drawable.shiba_walk_13, R.drawable.shiba_walk_14, R.drawable.shiba_walk_15
)

private suspend fun walkCycle(isProtected: Boolean, onTick: () -> Unit) {
    if (!isProtected) return
    var last = 0L
    while (true) {
        withFrameNanos { now -> if (now - last >= 85_000_000L) { last = now; onTick() } }
    }
}

@Composable
internal fun WalkingShiba(isProtected: Boolean, modifier: Modifier = Modifier) {
    var frame by remember { mutableStateOf(0) }
    LaunchedEffect(isProtected) { walkCycle(isProtected) { frame = (frame + 1) % WALK_FRAMES.size } }
    val frameRes = if (isProtected) WALK_FRAMES[frame] else R.drawable.shiba_rest
    val cd = stringResource(if (isProtected) R.string.shiba_cd_walking else R.string.shiba_cd_resting)
    Box(modifier.size(width = 156.dp, height = 104.dp), contentAlignment = Alignment.BottomCenter) {
        DogGroundShadow(modifier = Modifier.offset(y = (-4).dp))
        Image(painterResource(frameRes), cd, Modifier.size(width = 156.dp, height = 104.dp))
    }
}

@Composable
private fun SkyArea(state: HomeUiState, modifier: Modifier = Modifier) {
    Box(modifier) {
        val title = if (state.isProtected) {
            stringResource(R.string.status_protected_title, stringResource(R.string.dog_name))
        } else stringResource(R.string.status_off_title)
        val sub = stringResource(if (state.isProtected) R.string.status_protected_sub else R.string.status_off_sub)
        SpeechBubbleCard(title, sub, state.isProtected, Modifier.align(Alignment.TopCenter).padding(top = 28.dp))
        WalkingShiba(state.isProtected, Modifier.align(Alignment.BottomCenter).offset(y = 18.dp))
    }
}

@Composable
private fun GroundArea(state: HomeUiState, onAction: (HomeAction) -> Unit, modifier: Modifier = Modifier) {
    Column(
        modifier.fillMaxSize().padding(top = 26.dp).verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        SteppingStoneButton(stringResource(R.string.rock_scams_title), stringResource(R.string.rock_scams_sub, state.suspiciousCount), RockIcon.WARNING, 0, { onAction(HomeAction.SCAMS) })
        SteppingStoneButton(stringResource(R.string.rock_family_title), stringResource(R.string.rock_family_sub), RockIcon.PHONE, 1, { onAction(HomeAction.FAMILY) })
        SteppingStoneButton(stringResource(R.string.rock_stats_title), stringResource(R.string.rock_stats_sub, state.todayBlockedCount), RockIcon.CHART, 2, { onAction(HomeAction.STATS) })
        Spacer(Modifier.height(58.dp))
    }
}

@Composable
internal fun HomeScreen(state: HomeUiState, onAction: (HomeAction) -> Unit, modifier: Modifier = Modifier) {
    Box(modifier.fillMaxSize()) {
        StorybookBackdrop(state.isProtected)
        Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
            SkyArea(state, Modifier.fillMaxWidth().weight(0.45f).zIndex(1f))
            GroundArea(state, onAction, Modifier.fillMaxWidth().weight(0.55f))
        }
        SunHitTarget({ onAction(HomeAction.SETTINGS) }, stringResource(R.string.sun_cd_settings), Modifier.align(Alignment.TopEnd).padding(top = 86.dp, end = 16.dp))
    }
}
