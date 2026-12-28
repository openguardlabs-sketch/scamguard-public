package com.example.mvpv1.settings

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.mvpv1.R
import com.example.mvpv1.ui.theme.BubbleInkSub
import com.example.mvpv1.ui.theme.WarningAmber
import com.example.mvpv1.ui.theme.WarningTerracotta
import java.time.LocalTime
import java.util.Locale

/** RAM-only phone editor (`remember`, never `rememberSaveable`) with coaching warning and special-prefix check. */
@Composable
internal fun PhoneEditDialog(
    currentPhone: String?,
    onSave: (String?) -> Unit,
    onDismiss: () -> Unit,
) {
    // Privacy: keep draft phone strictly in process RAM, never savedInstanceState.
    var text by remember { mutableStateOf(currentPhone.orEmpty()) }
    var rejectedPaste by remember { mutableStateOf(false) }
    var confirmRemove by remember { mutableStateOf(false) }
    val check = validatePhone(text)
    val isSpecial = check.normalized?.let(::isSpecialCallbackNumber) == true

    if (confirmRemove) {
        ConfirmRemovePhoneDialog(onConfirm = { onSave(null) }, onCancel = { confirmRemove = false })
        return
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.settings_phone)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(stringResource(R.string.settings_anti_coaching), color = WarningTerracotta, fontWeight = FontWeight.Medium)
                currentPhone?.let {
                    Text(
                        stringResource(R.string.settings_replace_phone_notice, maskedPhoneDisplay(it).orEmpty()),
                        color = BubbleInkSub,
                    )
                }
                OutlinedTextField(
                    value = text,
                    onValueChange = { raw ->
                        val filtered = filterPhoneDigits(raw)
                        rejectedPaste = filtered == null
                        if (filtered != null) text = filtered
                    },
                    singleLine = true,
                    label = { Text(stringResource(R.string.setup_example)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    modifier = Modifier.fillMaxWidth(),
                )
                PhoneFeedback(check, rejectedPaste, isSpecial)
                if (currentPhone != null) {
                    TextButton(onClick = { confirmRemove = true }, modifier = Modifier.heightIn(min = 48.dp)) {
                        Text(stringResource(R.string.settings_remove_phone), color = WarningTerracotta)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = check.normalized != null || text.isBlank(),
                onClick = { onSave(if (text.isBlank()) null else check.normalized) },
                modifier = Modifier.heightIn(min = 48.dp),
            ) { Text(stringResource(R.string.settings_save)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
                Text(stringResource(R.string.settings_cancel))
            }
        },
    )
}

@Composable
private fun PhoneFeedback(check: PhoneCheck, rejectedPaste: Boolean, isSpecial: Boolean) {
    when {
        rejectedPaste -> Text(stringResource(R.string.setup_phone_rejected_paste), color = WarningTerracotta)
        check.isEmpty -> Unit
        check.normalized == null -> Text(stringResource(phoneIssueRes(check.issue)), color = WarningTerracotta)
        isSpecial -> Text(stringResource(R.string.settings_special_number_notice), color = WarningAmber)
        else -> Text(stringResource(R.string.setup_phone_valid), color = BubbleInkSub)
    }
}

private fun phoneIssueRes(issue: PhoneIssue): Int = when (issue) {
    PhoneIssue.TOO_SHORT -> R.string.setup_phone_err_short
    PhoneIssue.TOO_LONG -> R.string.setup_phone_err_long
    PhoneIssue.BAD_PREFIX -> R.string.setup_phone_err_prefix
    PhoneIssue.REPEATED -> R.string.setup_phone_err_repeated
    PhoneIssue.BAD_FORMAT, PhoneIssue.NONE -> R.string.setup_phone_err_format
}

@Composable
private fun ConfirmRemovePhoneDialog(onConfirm: () -> Unit, onCancel: () -> Unit) {
    AlertDialog(
        onDismissRequest = onCancel,
        text = { Text(stringResource(R.string.settings_remove_phone_confirm)) },
        confirmButton = {
            TextButton(onClick = onConfirm, modifier = Modifier.heightIn(min = 48.dp)) {
                Text(stringResource(R.string.settings_remove_phone), color = WarningTerracotta)
            }
        },
        dismissButton = {
            TextButton(onClick = onCancel, modifier = Modifier.heightIn(min = 48.dp)) {
                Text(stringResource(R.string.settings_cancel))
            }
        },
    )
}

@Composable
internal fun ChoiceDialog(
    title: String,
    options: List<Pair<Int, String>>,
    selectedId: Int,
    note: String? = null,
    onSelect: (Int) -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                note?.let { Text(it, color = WarningAmber, modifier = Modifier.padding(bottom = 8.dp)) }
                options.forEach { (id, label) ->
                    Row(
                        Modifier.fillMaxWidth().heightIn(min = 48.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(selected = id == selectedId, onClick = { onSelect(id) })
                        TextButton(onClick = { onSelect(id) }, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                            Text(label, modifier = Modifier.fillMaxWidth())
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
                Text(stringResource(R.string.warning_close))
            }
        },
    )
}

@Composable
internal fun DogNameDialog(
    currentName: String?,
    onSave: (String?) -> Unit,
    onDismiss: () -> Unit,
) {
    // Keep personal dog name draft in RAM only.
    var text by remember { mutableStateOf(currentName.orEmpty()) }
    val defaultName = stringResource(R.string.dog_name)
    val preview = text.trim().ifEmpty { defaultName }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.settings_dog_name)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = text,
                    onValueChange = { if (it.codePointCount(0, it.length) <= SettingsKeys.MAX_DOG_NAME_CODE_POINTS) text = it },
                    singleLine = true,
                    label = { Text(stringResource(R.string.settings_dog_hint)) },
                    modifier = Modifier.fillMaxWidth(),
                )
                Text(stringResource(R.string.settings_dog_preview, preview), color = BubbleInkSub)
                TextButton(onClick = { text = "" }, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text(stringResource(R.string.settings_dog_reset))
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(text.ifBlank { null }) }, modifier = Modifier.heightIn(min = 48.dp)) {
                Text(stringResource(R.string.settings_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
                Text(stringResource(R.string.settings_cancel))
            }
        },
    )
}

@Composable
internal fun ReminderTimeDialog(
    current: LocalTime,
    onSave: (LocalTime) -> Unit,
    onDismiss: () -> Unit,
) {
    var hour by remember { mutableIntStateOf(current.hour) }
    var minute by remember { mutableIntStateOf(current.minute) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.settings_reminder_time)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(String.format(Locale.ROOT, "%02d:%02d", hour, minute), style = MaterialTheme.typography.headlineMedium)
                StepperRow(stringResource(R.string.settings_hour_label), { hour = (hour + 23) % 24 }, { hour = (hour + 1) % 24 })
                StepperRow(stringResource(R.string.settings_minute_label), { minute = (minute + 45) % 60 }, { minute = (minute + 15) % 60 })
                Text(stringResource(R.string.settings_reminder_note), color = BubbleInkSub)
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(LocalTime.of(hour, minute)) }, modifier = Modifier.heightIn(min = 48.dp)) {
                Text(stringResource(R.string.settings_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
                Text(stringResource(R.string.settings_cancel))
            }
        },
    )
}

@Composable
private fun StepperRow(label: String, onMinus: () -> Unit, onPlus: () -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, fontWeight = FontWeight.Bold)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = onMinus, modifier = Modifier.heightIn(min = 48.dp)) { Text(stringResource(R.string.settings_minus)) }
            OutlinedButton(onClick = onPlus, modifier = Modifier.heightIn(min = 48.dp)) { Text(stringResource(R.string.settings_plus)) }
        }
    }
}
