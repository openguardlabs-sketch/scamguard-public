package com.example.mvpv1.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.window.DialogWindowProvider

/** Applies obscured-touch filtering to a Compose Dialog's separate window (defends against tapjacking). */
@Composable
internal fun ProtectDialogWindow() {
    val view = LocalView.current
    SideEffect {
        (view.parent as? DialogWindowProvider)?.window?.decorView?.filterTouchesWhenObscured = true
    }
}
