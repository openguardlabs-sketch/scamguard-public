package com.example.mvpv1.setup

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.mvpv1.R

internal val apps = listOf(R.string.setup_line, R.string.setup_sms, R.string.setup_gmail)
internal val people = listOf(
    R.string.setup_spouse, R.string.setup_son, R.string.setup_daughter, R.string.setup_husband,
    R.string.setup_wife, R.string.setup_carer, R.string.setup_friend, R.string.setup_other
)

@Composable
internal fun Flow.Apps() {
    WatchApp.entries.forEach { app ->
        Choice(app.nameRes, (draft.apps and app.bit) != 0, multi = true) {
            draft = draft.copy(apps = draft.apps xor app.bit)
        }
    }
}

@Composable
internal fun Flow.Relationships() {
    val columns = if (LocalDensity.current.fontScale > 1.1f) 1 else 2
    Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        people.indices.chunked(columns).forEach { PersonRow(it) }
    }
}

@Composable
private fun Flow.PersonRow(indices: List<Int>) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        indices.forEach { index -> PersonCell(index, Modifier.weight(1f)) }
    }
}

@Composable
private fun Flow.PersonCell(index: Int, modifier: Modifier) {
    Box(modifier) { Person(index) }
}
@Composable
private fun Flow.Person(index: Int) {
    Choice(people[index], draft.relationship == index, size = 18) {
        selectRelationship(index)
    }
}

internal fun Flow.hasValidPhone() = draft.phone.isBlank() || normalizedPhone(draft.phone) != null

private val elderPhoneErrors = mapOf(
    PhoneIssue.TOO_SHORT to R.string.setup_phone_err_short,
    PhoneIssue.TOO_LONG to R.string.setup_phone_err_long,
    PhoneIssue.BAD_PREFIX to R.string.setup_phone_err_prefix,
    PhoneIssue.REPEATED to R.string.setup_phone_err_repeated,
    PhoneIssue.BAD_FORMAT to R.string.setup_phone_err_format
)

@Composable
internal fun Flow.PhoneField() {
    val check = validatePhone(draft.phone)
    val errRes = if (phoneRejectedPaste) R.string.setup_phone_rejected_paste else elderPhoneErrors[check.issue]
    OutlinedTextField(
        value = draft.phone,
        onValueChange = { raw ->
            val filtered = filterPhoneDigits(raw)
            if (filtered == null) {
                phoneRejectedPaste = true
            } else {
                phoneRejectedPaste = false
                draft = draft.copy(phone = filtered)
            }
        },
        modifier = Modifier.fillMaxWidth(), singleLine = true, isError = errRes != null,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
        label = { Text(stringResource(R.string.setup_phone)) },
        placeholder = { Text(stringResource(R.string.setup_example)) },
        trailingIcon = {
            if (draft.phone.isNotEmpty() || phoneRejectedPaste) {
                TextButton(onClick = { phoneRejectedPaste = false; draft = draft.copy(phone = "") }) {
                    Text(stringResource(R.string.setup_apps_clear))
                }
            }
        },
        textStyle = MaterialTheme.typography.titleLarge
    )
    if (errRes != null) Body(errRes)
}
