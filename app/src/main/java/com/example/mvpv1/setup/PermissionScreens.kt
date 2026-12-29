package com.example.mvpv1.setup

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.mvpv1.R
import com.example.mvpv1.ui.theme.BubbleCream
import com.example.mvpv1.ui.theme.BubbleInkSub
import com.example.mvpv1.ui.theme.BubbleInkTitle
import com.example.mvpv1.ui.theme.ProtectionGreen
import com.example.mvpv1.ui.theme.SealInk
import com.example.mvpv1.ui.theme.Typography

@Composable
internal fun Flow.Caregiver(actions: SetupActions, finish: () -> Unit) {
    Heading(R.string.setup_care)
    Section(R.string.setup_apps)
    Apps()
    Section(R.string.setup_person)
    Relationships()
    Section(R.string.setup_edit)
    PhoneField()
    Section(R.string.setup_notify)
    NotifyOptions()
    Note(R.string.setup_privacy)
    if (draft.notify) {
        Section(R.string.setup_method)
        ContactOptions()
        Practice(actions, R.string.setup_test)
    }
    PermissionStatus(actions)
    Action(R.string.setup_permissions, primary = false) { tryNavigate(Page.Care) { page = Page.Access } }
    Note(R.string.setup_battery)
    FinalSetupExtras(actions) { message = it }
    if (draft.apps == 0 || draft.relationship < 0) Body(R.string.setup_optional)
    Action(R.string.setup_finish, enabled = hasValidPhone() && !phoneRejectedPaste, click = finish)
}

/** Shared final-screen extras: 5-second hanko-seal hint (shown once) and optional widget pin button. */
@Composable
internal fun FinalSetupExtras(actions: SetupActions, onWidgetUnavailable: (Int) -> Unit) {
    var widgetRequested by remember { mutableStateOf(false) }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = BubbleCream,
            border = BorderStroke(1.dp, ProtectionGreen.copy(alpha = 0.28f)),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    stringResource(R.string.setup_admin_gesture_title),
                    Modifier.semantics { heading() },
                    color = ProtectionGreen,
                    style = Typography.titleMedium,
                )
                Text(stringResource(R.string.setup_admin_gesture_hint), color = BubbleInkTitle, style = Typography.bodyLarge)
            }
        }
        Text(stringResource(R.string.setup_pin_widget_note), color = BubbleInkSub, style = Typography.bodyMedium)
        Action(R.string.setup_pin_widget, primary = false) {
            val requested = actions.pinWidget()
            widgetRequested = requested
            if (!requested) onWidgetUnavailable(R.string.setup_widget_unavailable)
        }
        if (widgetRequested) {
            Text(stringResource(R.string.setup_widget_requested), color = BubbleInkSub, style = Typography.bodyMedium)
        }
    }
}

@Composable
private fun Section(id: Int) {
    Text(stringResource(id), Modifier.semantics { heading() },
        color = BubbleInkTitle, style = MaterialTheme.typography.titleLarge)
}

@Composable
private fun PermissionStatus(actions: SetupActions) {
    Badge(R.string.setup_access, actions.listener)
    Badge(R.string.setup_posting, actions.posting)
    if (!actions.posting) Note(R.string.setup_no_post)
}

@Composable
private fun Badge(id: Int, granted: Boolean) {
    val ink = if (granted) ProtectionGreen else SealInk
    val format = if (granted) R.string.setup_on else R.string.setup_off
    Text(
        stringResource(format, stringResource(id)),
        Modifier.fillMaxWidth().border(1.dp, ink, RoundedCornerShape(12.dp)).padding(12.dp),
        color = ink, style = MaterialTheme.typography.titleMedium
    )
}
