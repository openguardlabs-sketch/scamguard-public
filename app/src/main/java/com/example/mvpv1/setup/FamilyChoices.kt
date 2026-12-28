package com.example.mvpv1.setup

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.mvpv1.R

@Composable
internal fun Flow.NotifyOptions() {
    Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Choice(R.string.setup_yes, draft.notify) { draft = draft.copy(notify = true) }
        Choice(R.string.setup_no, !draft.notify) { draft = draft.copy(notify = false) }
    }
}

@Composable
internal fun Flow.ContactOptions() {
    Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Choice(apps[0], draft.contact == 0) { draft = draft.copy(contact = 0) }
        Choice(apps[1], draft.contact == 1) { draft = draft.copy(contact = 1) }
    }
}

@Composable
internal fun Flow.Practice(actions: SetupActions, label: Int) {
    Note(R.string.setup_sample)
    Body(R.string.setup_review)
    Action(label, enabled = hasValidPhone() && !phoneRejectedPaste) {
        actions.practice(draft.contact, normalizedPhone(draft.phone).orEmpty())
    }
}
