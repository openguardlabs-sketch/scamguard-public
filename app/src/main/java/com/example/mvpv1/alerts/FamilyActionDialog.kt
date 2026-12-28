package com.example.mvpv1.alerts

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.mvpv1.R
import com.example.mvpv1.family.FamilyContact
import com.example.mvpv1.ui.theme.BubbleInkSub

/** Active dialog shown above [ScamWarningScreen] for family actions. */
internal enum class FamilyDialog {
    NONE,
    NUMBER_NOT_SET,
    REVIEW_MESSAGE,
    APP_UNAVAILABLE,
    CONFIRM_SENT,
}

@Composable
internal fun FamilyActionDialog(
    dialog: FamilyDialog,
    methodId: Int,
    draftPreview: String,
    onConfirmShare: () -> Unit,
    onRetrySms: () -> Unit,
    onCallInstead: () -> Unit,
    onConfirmSentYes: () -> Unit,
    onConfirmSentNo: () -> Unit,
    onDismiss: () -> Unit,
) {
    when (dialog) {
        FamilyDialog.NONE -> Unit
        FamilyDialog.NUMBER_NOT_SET -> SimpleInfoDialog(
            titleRes = R.string.family_number_not_set_title,
            bodyRes = R.string.family_number_not_set_body,
            onDismiss = onDismiss,
        )
        FamilyDialog.REVIEW_MESSAGE -> ReviewShareDialog(
            methodId = methodId,
            draftPreview = draftPreview,
            onOpen = onConfirmShare,
            onDismiss = onDismiss,
        )
        FamilyDialog.APP_UNAVAILABLE -> AppUnavailableDialog(
            showSmsFallback = methodId != FamilyContact.METHOD_SMS,
            onRetrySms = onRetrySms,
            onCallInstead = onCallInstead,
            onDismiss = onDismiss,
        )
        FamilyDialog.CONFIRM_SENT -> ConfirmSentDialog(
            onYes = onConfirmSentYes,
            onNo = onConfirmSentNo,
        )
    }
}

@Composable
private fun SimpleInfoDialog(titleRes: Int, bodyRes: Int, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(titleRes)) },
        text = { Text(stringResource(bodyRes), Modifier.verticalScroll(rememberScrollState())) },
        confirmButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
                Text(stringResource(R.string.warning_close))
            }
        },
    )
}

@Composable
private fun ReviewShareDialog(methodId: Int, draftPreview: String, onOpen: () -> Unit, onDismiss: () -> Unit) {
    val guideRes = if (methodId == FamilyContact.METHOD_SMS) R.string.family_share_sms_guide else R.string.family_share_line_guide
    val openRes = when (methodId) {
        FamilyContact.METHOD_SMS -> R.string.family_open_sms
        FamilyContact.METHOD_WHATSAPP -> R.string.family_open_whatsapp
        else -> R.string.family_open_line
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.family_share_title)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(stringResource(guideRes))
                Text(draftPreview, color = BubbleInkSub)
                Text(stringResource(R.string.family_share_privacy), color = BubbleInkSub)
            }
        },
        confirmButton = {
            TextButton(onClick = onOpen, modifier = Modifier.heightIn(min = 48.dp)) {
                Text(stringResource(openRes))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
                Text(stringResource(R.string.family_not_now))
            }
        },
    )
}

@Composable
private fun AppUnavailableDialog(
    showSmsFallback: Boolean,
    onRetrySms: () -> Unit,
    onCallInstead: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.family_app_unavailable_title)) },
        text = { Text(stringResource(R.string.family_app_unavailable_body), Modifier.verticalScroll(rememberScrollState())) },
        confirmButton = {
            TextButton(
                onClick = if (showSmsFallback) onRetrySms else onCallInstead,
                modifier = Modifier.heightIn(min = 48.dp),
            ) { Text(stringResource(if (showSmsFallback) R.string.family_try_sms else R.string.warning_call_family)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
                Text(stringResource(R.string.warning_close))
            }
        },
    )
}

@Composable
private fun ConfirmSentDialog(onYes: () -> Unit, onNo: () -> Unit) {
    AlertDialog(
        onDismissRequest = onNo,
        title = { Text(stringResource(R.string.family_confirm_sent_title)) },
        text = { Text(stringResource(R.string.family_confirm_sent_body), Modifier.verticalScroll(rememberScrollState())) },
        confirmButton = {
            TextButton(onClick = onYes, modifier = Modifier.heightIn(min = 48.dp)) {
                Text(stringResource(R.string.family_sent_yes))
            }
        },
        dismissButton = {
            TextButton(onClick = onNo, modifier = Modifier.heightIn(min = 48.dp)) {
                Text(stringResource(R.string.family_sent_no))
            }
        },
    )
}
