package com.example.mvpv1

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.mvpv1.ui.home.HomeAction
import com.example.mvpv1.ui.home.HomeScreen
import com.example.mvpv1.ui.home.HomeUiState
import com.example.mvpv1.ui.home.ProtectionVisualState
import com.example.mvpv1.ui.theme.BubbleCream
import com.example.mvpv1.ui.theme.BubbleInkTitle
import com.example.mvpv1.ui.theme.MvpV1Theme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
        )
        setContent { MvpV1Theme { HomeRoute() } }
    }
}

@Composable
private fun HomeRoute() {
    var status by remember { mutableStateOf(ProtectionVisualState.ON) }
    var notice by remember { mutableStateOf<Pair<String, String>?>(null) }
    val snack = remember { SnackbarHostState() }
    val ctx = LocalContext.current
    var taps by remember { mutableIntStateOf(0) }
    var pendingTap by remember { mutableStateOf<Pair<Int, HomeAction>?>(null) }
    val titleRes = when (pendingTap?.second) {
        HomeAction.SCAMS -> R.string.rock_scams_title
        HomeAction.FAMILY -> R.string.rock_family_title
        HomeAction.STATS -> R.string.rock_stats_title
        HomeAction.SETTINGS -> R.string.settings_title
        HomeAction.DISMISS_NOTICE, null -> 0
    }
    LaunchedEffect(pendingTap) {
        if (pendingTap != null && titleRes != 0) {
            snack.showSnackbar(ctx.getString(R.string.tap_feedback_format, ctx.getString(titleRes)))
        }
    }
    Box(Modifier.fillMaxSize()) {
        HomeScreen(
            state = HomeUiState(
                status = status,
                suspiciousCount = 0,
                noticeTitle = notice?.first,
                noticeBody = notice?.second
            ),
            onAction = { action ->
                if (action == HomeAction.DISMISS_NOTICE) {
                    notice = null
                } else {
                    taps++
                    pendingTap = taps to action
                }
            }
        )
        SnackbarHost(snack, Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(horizontal = 18.dp, vertical = 20.dp)) { data ->
            Snackbar(snackbarData = data, containerColor = BubbleInkTitle, contentColor = BubbleCream, shape = RoundedCornerShape(16.dp))
        }
    }
}
