package com.example.mvpv1

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.platform.*
import androidx.compose.ui.unit.dp
import com.example.mvpv1.ui.home.*
import com.example.mvpv1.ui.theme.MvpV1Theme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(statusBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT))
        setContent { MvpV1Theme { HomeRoute() } }
    }
}

@Composable
private fun HomeRoute() {
    var isProtected by remember { mutableStateOf(true) }
    val snack = remember { SnackbarHostState() }
    val ctx = LocalContext.current
    var taps by remember { mutableIntStateOf(0) }
    var pendingTap by remember { mutableStateOf<Pair<Int, HomeAction>?>(null) }
    val title = when (pendingTap?.second) { HomeAction.SCAMS -> R.string.rock_scams_title; HomeAction.FAMILY -> R.string.rock_family_title; HomeAction.STATS -> R.string.rock_stats_title; HomeAction.SETTINGS -> R.string.settings_title; null -> 0 }
    LaunchedEffect(pendingTap) { val p = pendingTap ?: return@LaunchedEffect; if (title != 0) snack.showSnackbar(ctx.getString(R.string.tap_feedback_format, ctx.getString(title))) }
    Box(Modifier.fillMaxSize()) {
        HomeScreen(state = HomeUiState(isProtected = isProtected), onAction = { taps++; pendingTap = taps to it })
        WoodenProtectionSign(
            label = ctx.getString(if (isProtected) R.string.preview_toggle_on else R.string.preview_toggle_off),
            isProtected = isProtected,
            onClick = { isProtected = !isProtected },
            modifier = Modifier.align(Alignment.BottomEnd).navigationBarsPadding().padding(end = 18.dp, bottom = 10.dp)
        )
        SnackbarHost(snack, Modifier.align(Alignment.BottomCenter).navigationBarsPadding())
    }
}
