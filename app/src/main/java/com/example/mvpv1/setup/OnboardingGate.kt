package com.example.mvpv1.setup

import android.content.Context
import android.os.SystemClock
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.example.mvpv1.R
import com.example.mvpv1.ui.theme.WashiCream

private const val NAV_GUARD_MS = 350L

internal enum class Page(val progress: Int = 0, val titleRes: Int) {
    Welcome(titleRes = R.string.setup_welcome),
    Size(titleRes = R.string.setup_font),
    Role(titleRes = R.string.setup_who),
    Apps(progress = 1, titleRes = R.string.setup_apps),
    Person(progress = 2, titleRes = R.string.setup_person),
    Phone(progress = 3, titleRes = R.string.setup_phone),
    Notify(progress = 4, titleRes = R.string.setup_notify),
    Method(progress = 5, titleRes = R.string.setup_method),
    Access(progress = 6, titleRes = R.string.setup_access),
    Care(titleRes = R.string.setup_care)
}

private enum class SetupMessage(val resId: Int) {
    NONE(0),
    WARNING(R.string.setup_warning),
    PENDING(R.string.setup_pending),
    UNAVAILABLE(R.string.setup_unavailable),
    NO_POST(R.string.setup_no_post),
    PHONE_LOST(R.string.setup_phone_lost_notice),
    WIDGET_UNAVAILABLE(R.string.setup_widget_unavailable);

    companion object {
        fun fromResId(id: Int): SetupMessage = entries.firstOrNull { it.resId == id } ?: NONE
    }
}

/** Keeps the phone number in process RAM across rotation/config changes without writing it to savedInstanceState. */
internal class SetupPhoneMemory : ViewModel() {
    var phone: String = ""
}

internal class Flow(
    initial: Draft,
    start: Page = Page.Welcome,
    sized: Boolean = false,
    initialMessage: Int = 0,
    internal val hadPhoneInRam: Boolean = false
) {
    var draft by mutableStateOf(initial)
    var page by mutableStateOf(start)
    var choseSize by mutableStateOf(sized)
    var message by mutableIntStateOf(initialMessage)
    var phoneRejectedPaste by mutableStateOf(false)
    private var lastNavMs: Long = 0L

    private fun previousRolePage() = if (choseSize) Page.Size else Page.Welcome

    fun selectRelationship(index: Int) {
        if (draft.relationship != index) {
            // Clear contact details when switching trusted person so alerts never go to the previous contact.
            phoneRejectedPaste = false
            draft = draft.copy(relationship = index, phone = "", notify = false)
        }
    }

    fun tryNavigate(expected: Page, action: () -> Unit) {
        val now = SystemClock.uptimeMillis()
        if (page == expected && now - lastNavMs >= NAV_GUARD_MS) {
            lastNavMs = now
            action()
        }
    }

    fun back() {
        val now = SystemClock.uptimeMillis()
        if (now - lastNavMs < NAV_GUARD_MS) return
        lastNavMs = now
        page = when (page) {
            Page.Role -> previousRolePage()
            Page.Care -> Page.Role
            Page.Access -> when {
                draft.caregiver -> Page.Care
                !draft.notify -> Page.Notify
                else -> Page.Method
            }
            else -> Page.entries[(page.ordinal - 1).coerceAtLeast(0)]
        }
    }
}

// Privacy: phone number is intentionally excluded from savedInstanceState Bundle so it stays in app RAM only.
// Only a boolean flag (hadPhoneInRam) is saved to warn the user if the OS killed the process and wiped RAM.
private val flowSaver = listSaver<Flow, Any>(
    save = {
        listOf(
            it.draft.tier,
            it.draft.caregiver,
            it.draft.apps,
            it.draft.relationship,
            it.draft.notify,
            it.draft.contact,
            it.page.name,
            it.choseSize,
            SetupMessage.fromResId(it.message).name,
            it.draft.phone.isNotEmpty()
        )
    },
    restore = { list ->
        val draft = Draft(
            tier = list.getOrNull(0) as? Int ?: 0,
            caregiver = list.getOrNull(1) as? Boolean ?: false,
            apps = list.getOrNull(2) as? Int ?: 0,
            relationship = list.getOrNull(3) as? Int ?: -1,
            notify = list.getOrNull(4) as? Boolean ?: false,
            contact = list.getOrNull(5) as? Int ?: 0
        )
        val pageName = list.getOrNull(6) as? String
        val page = Page.entries.firstOrNull { it.name == pageName } ?: Page.Welcome
        val sized = list.getOrNull(7) as? Boolean ?: false
        val msgName = list.getOrNull(8) as? String
        val msg = SetupMessage.entries.firstOrNull { it.name == msgName }?.resId ?: 0
        val hadPhone = list.getOrNull(9) as? Boolean ?: false
        Flow(draft, page, sized, msg, hadPhone)
    }
)

/** Keeps the chosen scale safely capped over the system preference on both routes. */
@Composable
internal fun OnboardingGate(home: @Composable (onFontTierChanged: (Int) -> Unit) -> Unit) {
    val context = LocalContext.current
    val store = remember {
        OnboardingStore(
            prefs = context.getSharedPreferences(OnboardingStore.FILE, Context.MODE_PRIVATE),
            canonicalPrefs = context.getSharedPreferences(com.example.mvpv1.settings.SettingsKeys.PREFS_NAME, Context.MODE_PRIVATE),
        )
    }
    val phoneMemory = remember(context) {
        (context as? ComponentActivity)?.let { ViewModelProvider(it)[SetupPhoneMemory::class.java] } ?: SetupPhoneMemory()
    }
    var complete by remember { mutableStateOf(store.isCompleted()) }
    var activeTier by remember { mutableIntStateOf(store.tier()) }
    val flow = rememberSaveable(saver = flowSaver) { Flow(Draft(tier = store.tier())) }
    LaunchedEffect(flow) {
        if (flow.draft.phone.isEmpty() && phoneMemory.phone.isNotEmpty()) {
            flow.draft = flow.draft.copy(phone = phoneMemory.phone)
        } else if (flow.hadPhoneInRam && phoneMemory.phone.isEmpty()) {
            // Phone loss always takes priority over restored confirmation dialogs.
            flow.message = R.string.setup_phone_lost_notice
        }
    }
    LaunchedEffect(flow.draft.phone) { phoneMemory.phone = flow.draft.phone }
    val density = LocalDensity.current
    val rawSystemScale = density.fontScale
    val effectiveTier = if (complete) activeTier else flow.draft.tier
    val scale = (rawSystemScale * fontScale(effectiveTier)).coerceAtMost(2f)
    val finish = {
        if (!complete) {
            complete = true
            val finalDraft = flow.draft
            activeTier = finalDraft.tier
            phoneMemory.phone = ""
            flow.phoneRejectedPaste = false
            flow.message = 0
            flow.draft = Draft(tier = finalDraft.tier)
            store.finish(finalDraft)
            (context.applicationContext as? com.example.mvpv1.ScamGuardApplication)?.refreshProtectionOutputs()
        }
    }
    CompositionLocalProvider(LocalDensity provides Density(density.density, scale)) {
        if (complete) home { tier -> activeTier = tier } else flow.Setup(rawSystemScale, finish)
    }
}

@Composable
private fun Flow.Setup(rawSystemScale: Float, finish: () -> Unit) {
    val actions = rememberSetupActions { message = it }
    val careScroll = rememberScrollState()
    BackHandler(page != Page.Welcome) { back() }
    val activeTitle = stringResource(page.titleRes)
    val finishOrWarn = {
        if (actions.listener && actions.posting) finish() else message = R.string.setup_warning
    }
    Column(
        Modifier.fillMaxSize().background(WashiCream).safeDrawingPadding()
            .semantics { paneTitle = activeTitle }
    ) {
        if (page != Page.Welcome) Navigation()
        key(page) {
            when (page) {
                Page.Welcome -> WelcomeScreen()
                Page.Size -> SizePickerScreen(rawSystemScale)
                Page.Role -> RolePickerScreen()
                Page.Apps -> AppsPickerScreen()
                Page.Person -> PersonPickerScreen()
                Page.Phone -> PhoneNumberScreen(actions)
                Page.Notify -> NotifyFamilyScreen()
                Page.Method -> ContactMethodScreen(actions)
                Page.Access -> NotificationAccessScreen(actions, finishOrWarn)
                Page.Care -> CaregiverHost(careScroll, actions, finishOrWarn)
            }
        }
    }
    if (message != 0) Message(finish)
}

@Composable
private fun Flow.Navigation() {
    Box(Modifier.fillMaxWidth().heightIn(min = 52.dp)) {
        BackButton(::back)
        if (page.progress > 0 && !draft.caregiver) {
            Text(stringResource(R.string.setup_progress, page.progress),
                Modifier.align(Alignment.Center), style = MaterialTheme.typography.titleMedium)
        }
    }
}

@Composable
private fun Flow.CaregiverHost(scroll: androidx.compose.foundation.ScrollState, actions: SetupActions, finishOrWarn: () -> Unit) {
    Column(
        Modifier.fillMaxSize().verticalScroll(scroll).padding(horizontal = 20.dp).padding(top = 16.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Caregiver(actions, finishOrWarn)
    }
}

@Composable
private fun Flow.Message(finish: () -> Unit) {
    val warning = message == R.string.setup_warning
    val close = { message = 0 }
    AlertDialog(
        onDismissRequest = close,
        text = { Text(stringResource(message), Modifier.verticalScroll(rememberScrollState())) },
        confirmButton = {
            DialogButton(if (warning) R.string.setup_anyway else R.string.setup_ok, if (warning) finish else close)
        },
        dismissButton = { if (warning) DialogButton(R.string.setup_back, close) }
    )
}

@Composable
private fun DialogButton(label: Int, close: () -> Unit) {
    TextButton(onClick = close) { Text(stringResource(label)) }
}
