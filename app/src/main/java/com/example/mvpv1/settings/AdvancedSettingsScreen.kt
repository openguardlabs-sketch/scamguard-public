package com.example.mvpv1.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.mvpv1.R
import com.example.mvpv1.ui.theme.*
import java.time.Instant
import java.time.LocalTime
import java.time.ZoneId
import java.util.Locale

private enum class SettingsDialog { NONE, RELATIONSHIP, PHONE, CONTACT_APP, REMINDER, SILENCE, TEXT_SIZE, DOG_NAME }

/** Read-only snapshot passed into [AdvancedSettingsScreen] (keeps Composables free of I/O). */
internal data class SettingsUiState(
    val family: FamilySettings,
    val numberUpdatedAtEpochMs: Long?,
    val dogName: String?,
    val reminderTime: LocalTime,
    val watchedAppCount: Int,
    val silenceWindowHours: Int,
    val fontScaleTier: Int,
) {
    override fun toString(): String = "SettingsUiState(redacted)"
}

/** Categorized Advanced Settings screen matching Home v5 palette; opens only behind [AdminGate]. */
@Composable
internal fun AdvancedSettingsScreen(
    state: SettingsUiState,
    onSaveFamily: (FamilySettings) -> Unit,
    onSaveDogName: (String?) -> Unit,
    onSaveReminder: (LocalTime) -> Unit,
    onSaveSilenceHours: (Int) -> Unit,
    onSaveFontTier: (Int) -> Unit,
    onClose: () -> Unit,
) {
    var dialog by remember { mutableStateOf(SettingsDialog.NONE) }
    val relLabels = relationshipLabels()
    val appLabels = contactAppLabels()
    val sizeLabels = textSizeLabels()
    val defaultDog = stringResource(R.string.dog_name)
    val updatedLabel = state.numberUpdatedAtEpochMs?.let {
        Instant.ofEpochMilli(it).atZone(ZoneId.systemDefault()).toLocalDate().toString()
    }

    Column(
        Modifier.fillMaxSize().background(WashiCream).safeDrawingPadding()
            .verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(stringResource(R.string.settings_title), style = Typography.titleLarge, color = ProtectionGreen, modifier = Modifier.semantics { heading() })
        Text(stringResource(R.string.settings_subtitle), color = BubbleInkSub)
        AntiCoachingCard()

        SettingsSection(R.string.settings_sec_family) {
            SettingsRow(
                label = stringResource(R.string.settings_relationship),
                value = relLabels.firstOrNull { it.first == state.family.relationship }?.second
                    ?: stringResource(R.string.settings_phone_unset),
                onClick = { dialog = SettingsDialog.RELATIONSHIP },
            )
            SettingsRow(
                label = stringResource(R.string.settings_phone),
                value = maskedPhoneDisplay(state.family.phone) ?: stringResource(R.string.settings_phone_unset),
                sub = updatedLabel?.let { stringResource(R.string.settings_number_updated, it) },
                onClick = { dialog = SettingsDialog.PHONE },
            )
            SettingsRow(
                label = stringResource(R.string.settings_contact_method),
                value = appLabels.firstOrNull { it.first == state.family.preferredApp.storedId }?.second
                    ?: stringResource(R.string.setup_line),
                onClick = { dialog = SettingsDialog.CONTACT_APP },
            )
            ToggleRow(
                label = stringResource(R.string.settings_notify_family),
                sub = stringResource(if (state.family.hasNumber()) R.string.settings_notify_sub else R.string.settings_notify_need_phone),
                checked = state.family.notifyFamily,
                enabled = state.family.hasNumber(),
                onToggle = { onSaveFamily(state.family.copy(notifyFamily = !state.family.notifyFamily)) },
            )
        }

        SettingsSection(R.string.settings_sec_monitor) {
            SettingsRow(
                label = stringResource(R.string.settings_reminder_time),
                value = String.format(Locale.ROOT, "%02d:%02d", state.reminderTime.hour, state.reminderTime.minute),
                onClick = { dialog = SettingsDialog.REMINDER },
            )
            SettingsRow(
                label = stringResource(R.string.settings_watched_apps),
                value = stringResource(R.string.settings_watched_count, state.watchedAppCount),
                onClick = null,
            )
            SettingsRow(
                label = stringResource(R.string.settings_silence_window),
                value = stringResource(R.string.settings_hours_format, state.silenceWindowHours),
                onClick = { dialog = SettingsDialog.SILENCE },
            )
        }

        SettingsSection(R.string.settings_sec_display) {
            SettingsRow(
                label = stringResource(R.string.settings_text_size),
                value = sizeLabels.firstOrNull { it.first == state.fontScaleTier }?.second.orEmpty(),
                onClick = { dialog = SettingsDialog.TEXT_SIZE },
            )
            SettingsRow(
                label = stringResource(R.string.settings_dog_name),
                value = state.dogName ?: defaultDog,
                onClick = { dialog = SettingsDialog.DOG_NAME },
            )
        }

        SettingsSection(R.string.settings_sec_privacy) {
            SettingsRow(
                label = stringResource(R.string.settings_share_scope),
                value = stringResource(R.string.settings_share_metadata_only),
                onClick = null,
            )
            SettingsRow(
                label = stringResource(R.string.settings_stored_info),
                value = stringResource(R.string.settings_stored_summary),
                onClick = null,
            )
            SettingsRow(
                label = stringResource(R.string.setup_policy),
                value = stringResource(R.string.setup_pending),
                onClick = null,
            )
        }

        Button(
            onClick = onClose,
            colors = ButtonDefaults.buttonColors(containerColor = ProtectionGreen, contentColor = PureWhite),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
        ) { Text(stringResource(R.string.settings_return_home), style = Typography.titleMedium) }
    }

    ActiveSettingsDialog(
        dialog = dialog,
        state = state,
        relLabels = relLabels,
        appLabels = appLabels,
        sizeLabels = sizeLabels,
        onSaveFamily = { onSaveFamily(it); dialog = SettingsDialog.NONE },
        onSaveDogName = { onSaveDogName(it); dialog = SettingsDialog.NONE },
        onSaveReminder = { onSaveReminder(it); dialog = SettingsDialog.NONE },
        onSaveSilenceHours = { onSaveSilenceHours(it); dialog = SettingsDialog.NONE },
        onSaveFontTier = { onSaveFontTier(it); dialog = SettingsDialog.NONE },
        onDismiss = { dialog = SettingsDialog.NONE },
    )
}

@Composable
private fun ActiveSettingsDialog(
    dialog: SettingsDialog,
    state: SettingsUiState,
    relLabels: List<Pair<Int, String>>,
    appLabels: List<Pair<Int, String>>,
    sizeLabels: List<Pair<Int, String>>,
    onSaveFamily: (FamilySettings) -> Unit,
    onSaveDogName: (String?) -> Unit,
    onSaveReminder: (LocalTime) -> Unit,
    onSaveSilenceHours: (Int) -> Unit,
    onSaveFontTier: (Int) -> Unit,
    onDismiss: () -> Unit,
) {
    var pendingRelationship by remember { mutableStateOf<Int?>(null) }
    val silenceOptions = SettingsKeys.SILENCE_WINDOW_OPTIONS.sorted().map { it to stringResource(R.string.settings_hours_format, it) }
    pendingRelationship?.let { newId ->
        ConfirmActionDialog(
            titleRes = R.string.settings_relationship_confirm_title,
            textRes = R.string.settings_relationship_confirm_body,
            confirmRes = R.string.settings_relationship_confirm_yes,
            onConfirm = { pendingRelationship = null; onSaveFamily(state.family.copy(relationship = newId)) },
            onCancel = { pendingRelationship = null },
        )
        return
    }
    when (dialog) {
        SettingsDialog.NONE -> Unit
        SettingsDialog.PHONE -> PhoneEditDialog(state.family.phone, { onSaveFamily(state.family.copy(phone = it)) }, onDismiss)
        SettingsDialog.DOG_NAME -> DogNameDialog(state.dogName, onSaveDogName, onDismiss)
        SettingsDialog.REMINDER -> ReminderTimeDialog(state.reminderTime, onSaveReminder, onDismiss)
        SettingsDialog.RELATIONSHIP -> ChoiceDialog(
            stringResource(R.string.settings_relationship), relLabels, state.family.relationship,
            note = if (state.family.hasNumber()) stringResource(R.string.settings_relationship_change_notice) else null,
            onSelect = { id ->
                if (id != state.family.relationship && state.family.hasNumber()) pendingRelationship = id
                else onSaveFamily(state.family.copy(relationship = id))
            },
            onDismiss = onDismiss,
        )
        SettingsDialog.CONTACT_APP -> ChoiceDialog(
            stringResource(R.string.settings_contact_method), appLabels, state.family.preferredApp.storedId,
            onSelect = { onSaveFamily(state.family.copy(preferredApp = ContactApp.fromStoredId(it))) }, onDismiss = onDismiss,
        )
        SettingsDialog.SILENCE -> ChoiceDialog(
            stringResource(R.string.settings_silence_window), silenceOptions, state.silenceWindowHours,
            onSelect = onSaveSilenceHours, onDismiss = onDismiss,
        )
        SettingsDialog.TEXT_SIZE -> ChoiceDialog(
            stringResource(R.string.settings_text_size), sizeLabels, state.fontScaleTier,
            onSelect = onSaveFontTier, onDismiss = onDismiss,
        )
    }
}

@Composable
private fun AntiCoachingCard() {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = BubbleCream,
        border = BorderStroke(1.5.dp, WarningTerracotta),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Text(
            stringResource(R.string.settings_anti_coaching),
            color = WarningTerracotta,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.padding(14.dp),
        )
    }
}

@Composable
private fun SettingsSection(titleRes: Int, content: @Composable ColumnScope.() -> Unit) {
    Surface(shape = RoundedCornerShape(16.dp), color = BubbleCream, border = BorderStroke(1.dp, PathCream), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(stringResource(titleRes), color = ProtectionGreen, style = Typography.titleMedium, modifier = Modifier.semantics { heading() })
            content()
        }
    }
}

@Composable
private fun SettingsRow(label: String, value: String, sub: String? = null, onClick: (() -> Unit)?) {
    val content: @Composable () -> Unit = {
        Column(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(label, color = BubbleInkTitle, fontWeight = FontWeight.Bold)
            Text(value, color = BubbleInkSub)
            sub?.let { Text(it, color = BubbleInkSub, style = Typography.bodyMedium) }
        }
    }
    if (onClick != null) {
        Surface(onClick = onClick, color = BubbleCream, shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) { content() }
    } else {
        content()
    }
}

@Composable
private fun ToggleRow(label: String, sub: String, checked: Boolean, enabled: Boolean, onToggle: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 48.dp)
            .toggleable(value = checked, enabled = enabled, role = Role.Switch, onValueChange = { onToggle() })
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(Modifier.weight(1f).padding(end = 12.dp)) {
            Text(label, color = if (enabled) BubbleInkTitle else BubbleInkSub, fontWeight = FontWeight.Bold)
            Text(sub, color = BubbleInkSub, style = Typography.bodyMedium)
        }
        Text(
            stringResource(if (checked) R.string.settings_toggle_on else R.string.settings_toggle_off),
            color = if (checked && enabled) ProtectionGreen else BubbleInkSub,
            fontWeight = FontWeight.Bold,
        )
    }
}

@Composable
private fun relationshipLabels(): List<Pair<Int, String>> = listOf(
    0 to stringResource(R.string.setup_spouse),
    1 to stringResource(R.string.setup_son),
    2 to stringResource(R.string.setup_daughter),
    3 to stringResource(R.string.setup_husband),
    4 to stringResource(R.string.setup_wife),
    5 to stringResource(R.string.setup_carer),
    6 to stringResource(R.string.setup_friend),
    7 to stringResource(R.string.setup_other),
)

@Composable
private fun contactAppLabels(): List<Pair<Int, String>> = listOf(
    ContactApp.LINE.storedId to stringResource(R.string.setup_line),
    ContactApp.SMS.storedId to stringResource(R.string.setup_sms),
    ContactApp.WHATSAPP.storedId to stringResource(R.string.setup_whatsapp),
)

@Composable
private fun textSizeLabels(): List<Pair<Int, String>> = listOf(
    0 to stringResource(R.string.setup_normal),
    1 to stringResource(R.string.setup_large),
    2 to stringResource(R.string.setup_largest),
)
