# ScamGuard — Agent Guide & Agreed MVP Blueprint

**Status**: Agreed in design chat (December 10, 2026)  
**Current Workspace**: `/home/omarch/AndroidStudioProjects/mvpv1` (`com.example.mvpv1`)  
**Next Action**: Step 6 — `stats/` (`DailyStats`).

> How to read this file: **Section 0 is the contract and overrides everything else.** Sections 1–12 say **what** we are building and **why**. Sections 13–19 say **how to write the code**. Section 20 is the end-of-session checklist. Section 21 covers git. Section 22 covers what to do when stuck. If anything here conflicts with a request in chat, stop and ask before coding.

---

## 0. Agent Conduct Contract (Read First, Obey Always)

### 0.1 One box per session. No exceptions.
1. A session works on **exactly one box** (one folder from Section 2) and **exactly one build step** (Section 11).
2. At the start of the session, write: `BOX: <name> | STEP: <number> | FILES I MAY TOUCH: <list>`. Do not touch anything outside that list.
3. **Never edit, rename, move, or "fix" a file in another box**, even for a one-line change, even if it "obviously" needs it. If another box must change, **stop**, explain which interface must change and why, and wait for the human.
4. The only allowed cross-box touches are: reading other boxes' *public interfaces* for reference, and the single wiring line(s) in `ScamGuardApplication.kt` **if the human approved wiring for this step**.
5. If a change seems to need two boxes, the design is wrong or the step is too big. Stop and ask. Do not combine.

### 0.2 No shortcuts. Solve the real problem or say you can't.
You must not make something "work somehow." Specifically forbidden:
1. Editing, deleting, skipping, `@Ignore`-ing, or loosening a test or assertion to make it pass.
2. Hardcoding expected outputs, special-casing a test input, or returning fake values.
3. Swallowing exceptions (`catch` with nothing meaningful) to hide a crash.
4. Adding a permission, `INTERNET`, library, plugin, or Gradle repository "just to get it working."
5. Logging message text "temporarily" for debugging.
6. Putting logic in the wrong box or bypassing an interface because it was faster.
7. Disabling lint, R8, compiler warnings, or any check in `verify.sh`.
8. Leaving a fake, stubbed, or half-done implementation without clearly labeling it in the code **and** in the summary.
9. Declaring "done" without actually running the build and tests, or claiming results that were not produced.
10. Changing this file, `verify.sh`, the permission allowlist, or the regression corpus to make your own work pass. These are **guard files**: do not modify them without explicit human instruction.

### 0.3 Honesty rules
- "I could not do X properly" or "I did not verify X" is always acceptable. A false "done" never is.
- Quote real command output for builds and tests. Do not paraphrase a pass.
- List every deviation from the plan under **Deviations** in the session summary, with the reason.
- If you notice an earlier mistake (yours or the spec's), say so immediately.

### 0.4 Minimal code. Less code is better code.
1. **Write the smallest code that meets the spec.** Do not implement features, options, or "future-proofing" that the current step does not ask for.
2. **No if/else sprawl.** Hard limits:
   - Max nesting depth: **2**.
   - Max branches (`if`/`else if`/`when` arms) per function: **5**. Beyond that, replace logic with a **data table** (`Map`, `List<Pair>`, enum with properties) or split into small single-purpose functions.
   - Prefer `when` over exhaustive enums (no `else` branch, so the compiler flags missing cases) and early returns over deep nesting.
3. **Prefer stdlib over hand-rolled code** (`filter`, `map`, `firstOrNull`, `takeIf`, `coerceIn`, `java.time`).
4. **Delete before adding.** If a change makes code unnecessary, remove it in the same commit.
5. **No new abstraction until there are two real users.** No base classes, generic frameworks, builders, or "manager" classes for a single use.
6. **Size budgets** (soft, but exceeding means STOP, see 0.5):
   - A function over ~30 lines.
   - A file over ~150 lines.
   - A step adding more than ~300 lines in total (tests excluded).
   - More than ~5 files created or changed in one step.

### 0.5 Stop conditions: when to stop and escalate
Stop coding **immediately** (do not push through) and follow Section 22 if any of these happens:
1. You need to touch a second box, or the step needs more than ~5 files or ~300 lines.
2. A function or file exceeds the size budgets in 0.4 and cannot be simplified.
3. You are writing the 6th branch in a function or a third level of nesting.
4. The same build or test failure persists after **2 honest fix attempts**.
5. You are tempted to use any shortcut from 0.2.
6. The spec is ambiguous, missing, or listed under "Still Open" (Section 10).
7. A rule in this file seems to block the work. Do not bend the rule. Report it.
8. You are unsure whether something violates privacy rules (Section 1, 18).

Stopping early with a clear report is **always better** than finishing with a hack.

### 0.6 Everything is backed up in git
Follow Section 21. No work exists until it is committed; no step is done until it is tagged.

---

## 1. Hard Rules (Never Violated)

1. **Zero third-party libraries, ever.** Pure Android SDK and Kotlin stdlib only. Compose is first-party AndroidX and allowed for UI only. Every line of code is liability.
2. **Absolute minimum permissions**:
   - Allowed: `BIND_NOTIFICATION_LISTENER_SERVICE`, `POST_NOTIFICATIONS`.
   - Forbidden: `READ_SMS`, `READ_CALL_LOG`, `CALL_PHONE`, `SEND_SMS`, `QUERY_ALL_PACKAGES`, `VpnService`, `AccessibilityService`, `SCHEDULE_EXACT_ALARM`, `RECEIVE_BOOT_COMPLETED`, `SYSTEM_ALERT_WINDOW`, and `<queries>` element.
3. **No data leaves the device.**
   - Release build has **no `INTERNET` permission**.
   - `INTERNET` may appear only in the `debug` manifest (for local dev API testing) and later in a separate volunteer flavor.
4. **Raw message text lives in RAM only (cleared at 00:00).**
   - Never written to disk (`SharedPreferences`, SQLite, files) and never logged.
   - Logs may contain **package names only**.
   - Elder is asked whether to share with family: if yes, share and delete from RAM; if no, auto-delete at `00:00`.
5. **Disk holds only numbers, timestamps, and settings**: daily detected count + its date (`DailyStats`), settings values, and status timestamps. (Multi-day salted/HMAC hash analytics records and retention pruning are deferred post-MVP.)
6. **Backup disabled**: `android:allowBackup="false"` and data extraction / backup rules exclude everything.
7. **Target SDK**: `targetSdk 36` (note: current `app/build.gradle.kts` has `minSdk = 34`, `targetSdk = 37`, `compileSdk = 37` — align `targetSdk` when ready). Any future native `.so` must support 16 KB pages (NDK r28+).
8. **Package name**: Keep `com.example.mvpv1` for now. Rename before the first Play upload (including closed testing), because `applicationId` is permanent.
9. **Open-core split**: `scamguard-public` (`capture`, `alerts`, UI, `engine-api`, `engine-stub`) and `scamguard-private/engine-core` (closed). Both engines expose `EngineProvider.create()`.

---

## 2. Architecture: Boxes (One Job Each)

- `capture/` — Notification listener, extractor, RAM-only SHA-256 deduplicator, hardcoded target app list. Scans 1-on-1 and group chats. Depends on: `engine-api`, `AlertSink`, and `CaptureHost`.
- `engine-api`, `engine-stub`, `engine-core` — Message in; `SAFE` / `SUSPICIOUS` / `DANGEROUS` out. Depends on: nothing.
- `alerts/` — Heads-up notification (private and public versions) and `ScamWarningActivity`. Depends on: `AlertStore`.
- `alertstore/` — In-RAM cards. Deleted on `"I understand"`. Depends on: nothing.
- `stats/` — `DailyStats`: number-only counter stored with its date. Resets lazily (if saved date != today, count reads `0`). Two functions: `recordDetection()` and `todayCount()`. Depends on: nothing.
- `family/` — `FamilyEmergencyHelper`: dialer and share intents, `hasNumber()`. Depends on: settings values.
- `status/` — `SilenceMonitor` and `ON` / `OFF` / `UNKNOWN` protection status value. Stores timestamps only.
- `widget/` — Home screen widget with still dog images and `"Last checked HH:mm"`. Reads the status value only.
- `reminder/` — The 7 PM daily message. Reads stats and status values only.
- `settings/` — Settings storage and `AdminGate`. Depends on: nothing.
- `setup/` — Mandatory setup and the extras checklist. Depends on: `settings`.
- `ScamGuardApplication.kt` — The **only** file that wires boxes together.

### Dependency Rules
- A box may use only `engine-api` and small shared models/interfaces.
- No box imports another box's internals.
- Boxes communicate through small interfaces (e.g., `AlertSink`) wired in `ScamGuardApplication`.
- Each box must be deletable and rewritable from its one-line job without touching other boxes.

---

## 3. Message Flow

1. Notification posted -> `capture/` ignores non-target apps, extracts text, deduplicates, calls the engine.
2. `SAFE`: nothing happens (no alert, no count, no card).
3. `SUSPICIOUS` or `DANGEROUS`: card goes into `AlertStore` (RAM), `stats` records one detection, and `alerts` posts a notification.
4. One notification per message with a unique ID (no merging). Both levels interrupt and both count.
5. Lock screen shows a generic public version; details (app name and level) appear only after unlock.
6. `DANGEROUS` = red with sound. `SUSPICIOUS` = amber, no sound, gentler wording (e.g., *"Check with your family before you tap anything"*).
7. Tapping opens `ScamWarningActivity` with one fixed message per level and 3 buttons: **Call family**, **Message family**, **I understand** (no false-positive button).
8. Elder is asked if they want to share with family: if yes, share and delete the card/text from RAM; if no, auto-delete from RAM at `00:00`. `"I understand"` also deletes the card and its text from RAM and lowers the pile count. The daily detected count **never** goes down.

---

## 4. Engine Contract (`engine-api`)

- **Input**: `appPackage`, `titleOrSender`, `body`, `timestamp`, `isRedacted` (Android 15+ redacted notifications). Leave room to add a sensitive/OTP flag later without breaking the contract.
- **Output**: Only `SAFE`, `SUSPICIOUS`, or `DANGEROUS` (no free text; UI owns all wording).
  - Put these exact definitions in a doc comment above the verdict enum:
    - `SUSPICIOUS`: Looks like a bank or official service and asks the person to update, verify, or confirm something.
    - `DANGEROUS`: An outright lie or a direct push, such as "click this link" or "send money now".

---

## 5. Family Contact

- Uses `ACTION_DIAL` with saved number pre-filled, and `ACTION_SEND` / `ACTION_SENDTO` for LINE, WhatsApp, or SMS (no `CALL_PHONE` or `SEND_SMS`).
- Default shares **no message content**. Admin can enable `"share whole suspected message"` (comes from RAM only; if process was killed, falls back to metadata-only summary).
- Family number is optional at setup. When unset, buttons still show; tapping displays *"Ask your family to add their number"*. Status screen shows *"Family contact: not set"*.

---

## 6. Admin Access

- Advanced Settings opens by **long-pressing the logo for 5 seconds** (no PIN in MVP).
- All admin access goes through `AdminGate.requestAccess(onGranted)`.
- Known weakness: obscurity, not security (a scammer coaching the elder could find it — watch `"share whole message"` in particular).
- Show the gesture once on the final setup screen.

---

## 7. Protection Status & Silence

- `"Protection off"` = not receiving notifications (causes: access revoked, listener unbound, process killed, app force-stopped).
- Detectable: revoked access (`isNotificationListenerAccessGranted`), unbound listener (`onListenerDisconnected` -> `requestRebind`), and silence. Force-stop is undetectable from inside the app.
- When OFF: widget dog looks anxious, persistent `"Protection is OFF, tap to fix"` notification appears, and 7 PM message says `"Protection was off today"` instead of an all-clear.
- Widget: still images only, shows `"Last checked HH:mm"`, pinned during setup via `requestPinAppWidget`.
- Terms & conditions carry a force-stop exception; setup links to battery & autostart settings.
- `SilenceMonitor`: watches only the apps admin ticked during setup (no `<queries>`). Default window: 24h (adjustable in Advanced Settings).
  - Never call `resolveActivity()` or `getPackageInfo()` without `<queries>` on API 34+; launch `startActivity()` directly inside `try/catch (ActivityNotFoundException)`.
  - Silence on one app: soft nudge once per streak with **Open notification settings** (fail gracefully if app not installed) and **Remove from list** (stops nudges only; `TargetAppRegistry` scanning continues).
  - Silence on all watched apps at once: treated as protection-off signal.

---

## 8. Daily Reminder

- Default **7:00 PM**, configurable in Advanced Settings.
- Inexact `AlarmManager` only; rescheduled on alarm fire and `onListenerConnected`. No `SCHEDULE_EXACT_ALARM`, no `RECEIVE_BOOT_COMPLETED`.
- `X > 0`: *"Today we detected X suspicious messages. Please share with your family."* -> tapping opens Elder Screen 2.
- `X == 0` and protection ON: *"Today [dog name] didn't see any scam messages in your chats. Thank you for trusting us."*
- Protection was OFF: *"Protection was off today"* (never an all-clear).
- Count comes from `DailyStats`, not the card pile.

---

## 9. Setup

- **Mandatory** (turns protection ON): Notification Access + `POST_NOTIFICATIONS`. If only one is granted, status reads `OFF`.
  - Play Store requirement: show an in-app **Prominent Disclosure + Affirmative Consent** screen before opening `Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS`, and link a public Privacy Policy URL.
- **Extras checklist** (admin finishes anytime): family number, apps to watch, battery exemption, pin widget, dog name, reminder time.

---

## 10. Parked (Not in MVP) & Still Open

- **Parked**: OTP + call correlation (private engine), engine reason codes shown to elder, volunteer flavor (`INTERNET` + share scam), Admin PIN, crash reporting code (use Play Console Android Vitals), experimental Shiba Canvas animation (widget stays still images), local LLM, C++ NDK, Play Billing.
- **Still Open**: Elder main screen & card pile layout; behavior after reboot / process kill; where dog's name is set & empty-name fallback; `targetSdk` 36 vs 37.

---

## 11. Build Order (1 Feature at a Time: Build -> Test -> Fix -> Next)

1. Manifest hardening — **done**
2. Listener skeleton, package names only — **done** (`ScamNotificationListenerService.kt`)
3. `engine-api` and `engine-stub` — **done** (`:engine-api`, `:engine-stub`)
4. Capture pipeline (`extractor`, RAM-only SHA-256 `deduplicator`, `TargetAppRegistry`, `AlertSink`, `CaptureHost`) — **done** (merged to `main`; pending Step 6 wiring for on-device smoke test)
5. `AlertStore` (RAM) — **done** (`step-05-done`)
6. `DailyStats` — **NEXT**
7. Alerts: notification and `ScamWarningActivity`
8. Settings, family helper, `AdminGate`
9. Elder Screen 2 and the Shiba
10. Daily reminder
11. Status, `SilenceMonitor`, and widget
12. Setup (mandatory part, then extras)
13. OEM testing (Samsung, Xiaomi, Oppo) + Android 14/15/16 edge cases
14. Rename package, closed testing (12 testers, 14 days)

---

## 12. Key Test Cases to Remember

- Notification Access ON + `POST_NOTIFICATIONS` denied -> status `OFF`.
- 3 scams dismissed, 7 PM arrives -> reminder says `3`, not `0`.
- Cache cleared or reboot -> daily count survives (`SharedPreferences`).
- Dialer button with no saved number -> friendly message, no crash.
- Open notification settings for an uninstalled app -> friendly message, no crash.
- Process killed with `"share whole message"` ON -> falls back to metadata-only.
- Day changes with no app launch -> `todayCount()` reads `0` for the new day.

---

## 13. Project Layout & Naming

### 13.1 Source layout
One folder per box under the app's main package. Nothing else sits at the package root except `ScamGuardApplication.kt` and `MainActivity.kt`.

```
com.example.mvpv1/
  ScamGuardApplication.kt        # the ONLY wiring file
  MainActivity.kt
  capture/                       # ScamNotificationListenerService, Extractor, Deduplicator, TargetAppRegistry, AlertSink, CaptureHost
  alerts/                        # AlertNotifier, ScamWarningActivity, AlertSink impl
  alertstore/                    # AlertStore, AlertCard (RAM only)
  stats/                         # DailyStats
  family/                        # FamilyEmergencyHelper
  status/                        # ProtectionStatus, SilenceMonitor
  widget/                        # ScamGuardWidgetProvider
  reminder/                      # ReminderReceiver, ReminderScheduler
  settings/                      # SettingsStore, AdminGate
  setup/                         # Setup screens
  ui/                            # shared Compose theme/components only (no logic)
```

Engine code (`:engine-api`, `:engine-stub`) uses separate Gradle modules.

### 13.2 Naming
- Files: one top-level public class per file, file name = class name (`DailyStats.kt`).
- Classes: `PascalCase`. Interfaces are named by capability, **no `I` prefix** (`AlertSink`, not `IAlertSink`).
- Functions/properties: `camelCase`. Constants: `SCREAMING_SNAKE_CASE` in `companion object` or top-level `private const val`.
- Booleans read as questions: `hasNumber()`, `isRedacted`, `isProtectionOn`.
- SharedPreferences keys, notification channel IDs, intent actions and extras are **constants in one place per box**, never inline string literals.
- Intent actions/extras are prefixed with the package: `com.example.mvpv1.action.OPEN_WARNING`. (When the package is renamed, these change with it — keep them as constants so it is one edit.)

---

## 14. Kotlin Coding Rules

### 14.1 General
1. **Kotlin only.** No Java files. No Kotlin reflection, no kapt/ksp annotation processors.
2. **Stdlib only.** Prefer `kotlin.collections`, `kotlin.text`, and `java.time`. No `kotlinx.*` (coroutines, serialization, datetime) — these are third-party libraries and break Rule 1.
3. **Concurrency is plain Android/Java**: `Handler(Looper.getMainLooper())`, `java.util.concurrent` (`Executors.newSingleThreadExecutor()`), `AtomicInteger`, `synchronized`. No coroutines, no RxJava.
4. **Immutability by default**: `val` over `var`, `data class` for models, read-only collection types in public APIs. Mutable state is private and owned by exactly one class.
5. **No `!!`.** Use `?.`, `?:`, `requireNotNull(...)` with a message, or restructure. The only exception is test code.
6. **No global mutable singletons** except the single instance wired in `ScamGuardApplication`. Boxes get their dependencies through constructors, never via `object` lookups or static holders.
7. **No `lateinit` for anything that can be a constructor parameter.** `lateinit` is allowed only for framework-created objects (e.g., a field in `Application` set in `onCreate`).
8. **Explicit visibility**: classes and functions are `internal` or `private` by default. Make something `public` only if another box or module must call it. The public surface of each box should fit in one small interface.
9. **Keep it small**: functions aim for under ~30 lines, classes for under ~200. If a file grows past that, it likely holds two jobs — split it **inside the same box**.
10. **Comments explain *why*, not *what*.** Every box's main class carries a KDoc with its one-line job from Section 2. Anything related to privacy (RAM-only, no logging) gets a comment at the spot where someone might be tempted to break the rule.
11. **No dead code, no TODO without an owner/step number** (e.g., `// TODO(step 7): ...`). Never commit commented-out code.
12. **No reflection, no `Class.forName`, no dynamic code loading, no `WebView`, no `Runtime.exec`.**

### 14.2 Error handling
- Never let an exception escape from a framework callback (`onNotificationPosted`, `onReceive`, `onCreate`, etc.). Wrap the body in `try/catch (e: Exception)`, log **only** `e::class.java.simpleName` and the package name, and fail safe.
- Fail-safe direction: if anything goes wrong while classifying, treat it as `SAFE` **but** record nothing about the content. Never crash the listener — a crashed listener means protection OFF.
- Intent launches (`startActivity`) are always wrapped in `try/catch (ActivityNotFoundException)` and show the friendly message from the spec.
- No error dialogs with technical text. User-facing errors are one short human sentence owned by the UI layer.

### 14.3 Logging
- Use `android.util.Log` only through one tiny helper per box or a shared `Logger` object (no third-party loggers).
- **Allowed in logs**: package names, enum names (`SAFE`/`SUSPICIOUS`/`DANGEROUS`), counts, exception class names, lifecycle events ("listener connected").
- **Forbidden in logs**: `title`, `body`, sender, notification `extras`, family phone number, dog name, any `toString()` of a `Notification`, `StatusBarNotification`, `Bundle`, or a card.
- `data class` models that hold message text **must override `toString()`** to redact the content (e.g., `"AlertCard(pkg=$appPackage, level=$level)"`) so accidental string interpolation cannot leak it.
- Debug logs are guarded with `BuildConfig.DEBUG`, but the content rules above apply in debug builds too.

### 14.4 Threading
- `onNotificationPosted` runs on the **main thread**. Keep it fast: extract, dedupe, call the engine. If the engine can be slow (the private engine will be), hand off to a single background executor and return immediately.
- Results that touch UI or post notifications are delivered back on the main thread or are safe to call from any thread (`NotificationManager.notify` is thread-safe).
- `AlertStore` and the deduplicator are shared across threads: protect them with `synchronized` or confine them to one thread. State clearly in the KDoc which one.
- Never block the main thread with disk I/O beyond `SharedPreferences.apply()`.

### 14.5 Dependency injection (no framework)
- Constructor injection by hand. `ScamGuardApplication.onCreate()` builds every box once and exposes them through a tiny interface or field for Android components that the system instantiates (listener service, receivers, activities).
- Framework-instantiated components obtain dependencies by casting `applicationContext as ScamGuardApplication` and reading one narrow property. They never construct other boxes themselves.
- No service locators, no `object` registries.

### 14.6 Time and dates
- Use `java.time` (`LocalDate`, `ZoneId.systemDefault()`, `Instant`). Day boundaries use the **device's current time zone** at the moment of the call.
- Clock access goes through a small `Clock`-style parameter (`java.time.Clock`) so tests can fix "now". No `System.currentTimeMillis()` scattered in logic code.
- Stored dates are ISO strings (`2026-12-10`) or epoch millis — pick one per box and document it in that box's KDoc.

---

## 15. Android-Specific Coding Rules

### 15.1 Manifest
- Every component sets `android:exported` explicitly.
  - `ScamNotificationListenerService`: `exported="true"`, protected by `android:permission="android.permission.BIND_NOTIFICATION_LISTENER_SERVICE"`, with the `android.service.notification.NotificationListenerService` intent filter.
  - Launcher `MainActivity`: `exported="true"`.
  - `ScamWarningActivity`, receivers, widget provider: `exported="false"` unless the system strictly requires otherwise (the widget provider needs its `APPWIDGET_UPDATE` filter; keep everything else minimal).
- `android:allowBackup="false"`, plus `dataExtractionRules` and `fullBackupContent` that exclude every domain.
- No `<uses-permission>` beyond Section 1. No `<queries>`. No app-declared `<uses-library>` (standard AndroidX dependencies merge `androidx.window.*`, `androidx.startup`, and `androidx.profileinstaller` entries automatically).
- Manifest changes need an explicit mention in the session summary (Section 20).

### 15.2 NotificationListenerService
1. **Target app filter first.** The first thing `onNotificationPosted` does is check `sbn.packageName` against `TargetAppRegistry`. Non-target and own-package notifications return immediately, before touching `extras`.
2. **Ignore our own notifications** (`sbn.packageName == packageName`) to avoid loops.
3. **Ignore group summaries** (`Notification.FLAG_GROUP_SUMMARY`) and ongoing/foreground-service notifications unless a specific app requires otherwise.
4. **Extraction** reads only from `notification.extras` (scans both 1-on-1 and group chats; no group-chat skip toggle in MVP):
   - Title/sender: `Notification.EXTRA_TITLE` (fall back to `EXTRA_CONVERSATION_TITLE`).
   - Extraction priority: emit each non-blank message in `EXTRA_MESSAGES` (`MessagingStyle`) individually (`senderPerson?.name` fallback to title), else each line in `EXTRA_TEXT_LINES`, else `EXTRA_BIG_TEXT` before `EXTRA_TEXT`.
   - Convert every `CharSequence` with `toString()`; treat `null` as empty string.
   - `isRedacted`: Android 15/16 exposes no public `FLAG_REDACTED` or `isRedacted` SDK API (`RECEIVE_SENSITIVE_NOTIFICATIONS` is `signature|preinstalled|knownSigner|role` only); keep `isRedacted = false` until Step 13 real-device testing.
5. **Deduplication**: RAM-only SHA-256 of length-prefixed `(appPackage, titleOrSender, body)` — never persisted to `SharedPreferences` or disk. Combine two RAM-only layers using an injected `Clock`: (a) active notification line tracking keyed by `sbn.key` (cleared in `onNotificationRemoved(sbn)` and lazily at `00:00`), and (b) a 30 s sliding window (constant in one place). Messaging apps often re-post or append to the same notification — neither must drop a new message nor double-count an old one.
6. **Lifecycle**:
   - `onListenerConnected`: set status ON (if `POST_NOTIFICATIONS` is also granted), reschedule the daily reminder.
   - `onListenerDisconnected`: set status UNKNOWN/OFF per Section 7 and call `NotificationListenerService.requestRebind(ComponentName(this, ScamNotificationListenerService::class.java))`.
   - The service holds **no** message state in fields beyond what the capture box defines as RAM-only.
7. **Never call `cancelNotification` / `snoozeNotification`** on other apps' notifications. We observe, we do not modify.
8. Do not request `START_STICKY` hacks, foreground services, wake locks, or any trick to stay alive. The listener binding is system-managed.

### 15.3 Notifications (`alerts/`)
- Create channels once (in `ScamGuardApplication.onCreate()` or the alerts box init). Channel IDs are constants.
  - `scam_dangerous`: `IMPORTANCE_HIGH`, sound on, red accent.
  - `scam_suspicious`: `IMPORTANCE_HIGH`, **no sound**, amber accent.
  - `protection_status`: `IMPORTANCE_LOW`, persistent "Protection is OFF" notice.
  - `daily_reminder`: `IMPORTANCE_DEFAULT`.
- **Channel settings are frozen after the first creation on a device.** If sound/importance must change during development, use a new channel ID (e.g., suffix `_v2`) and delete the old one. **PROPOSED**: use a `_v1` suffix from day one.
- Always set a **public version** (`setPublicVersion`) with generic text and `setVisibility(VISIBILITY_PRIVATE)`, so the lock screen never reveals app name or level.
- Unique notification ID per message (monotonic counter held in RAM, or derived from the card ID). No grouping or merging.
- Check `POST_NOTIFICATIONS` (`NotificationManager.areNotificationsEnabled()` / runtime permission on API 33+) before posting; if not granted, report status OFF rather than crashing.
- `PendingIntent` flags: always `FLAG_IMMUTABLE` (add `FLAG_UPDATE_CURRENT` only when extras must refresh). Each intent carries only the card ID — **never the message text**.
- Notification texts come from string resources, never from the message content.

### 15.4 Activities and UI
- `ScamWarningActivity` receives only a **card ID** (and level) via intent extras. It reads the card from `AlertStore`; if the card is gone (process killed), it shows the fixed level message and the three buttons without any message detail.
- Set `FLAG_SECURE` on `ScamWarningActivity` if the team decides screenshots of suspected messages should be blocked. **PROPOSED**: off for MVP, revisit later.
- Fixed UI copy lives in `res/values/strings.xml`. **No hard-coded user-visible strings in Kotlin.** One string resource set per language; start with English, structure so more languages can be added without code changes.
- Compose: stateless composables take state + lambdas; no business logic, no Android service calls, no I/O inside composables. State holders are plain classes (or `ViewModel` from AndroidX if later approved — currently use `remember`/`rememberSaveable` and simple holders).
- Accessibility is a feature, not polish: minimum touch targets of 48dp, large default font support (test at 200% font scale), contrast ratio at least 4.5:1, `contentDescription` for every image/icon button, no information conveyed by color alone (level also shown as text/icon).
- Do not use `Toast` for essential information; use an in-screen message. Toast is acceptable only for the short "Ask your family to add their number" style hints from the spec.

### 15.5 Storage (`settings/`, `stats/`, `status/`)
- Storage is `SharedPreferences` in private mode. One file per box (`scamguard_settings`, `scamguard_stats`, `scamguard_status`).
- Only primitives: `Boolean`, `Int`, `Long`, short `String` (settings such as dog name or phone number). **Never store message text, sender names, or card contents.**
- Writes use `apply()`, not `commit()`, except where the next line of code depends on a durable result.
- Reads provide a safe default for every key (missing key must never throw).
- `DailyStats` stores `(dateString, count)` together and updates them in one `edit()` block so they cannot disagree.
- Family phone number and dog name are **personal data**: not logged, not backed up, not placed in intents sent outside the app unless the user triggers the dial/share action.

### 15.6 Intents to other apps (`family/`)
- Use only `ACTION_DIAL` (`tel:` URI) and `ACTION_SEND` / `ACTION_SENDTO`. Never `ACTION_CALL`.
- Build URIs with `Uri.fromParts` or `Uri.encode` so numbers/text cannot break the URI.
- Add `Intent.FLAG_ACTIVITY_NEW_TASK` when starting from a non-Activity context.
- Wrap in `try/catch (ActivityNotFoundException)` and show the friendly message. Never call `resolveActivity()` beforehand (blocked for non-system apps without `<queries>` on API 34+).
- Message sharing default is **metadata-only**: app name, level, time. Full-text sharing only when the admin setting is on and the card still exists in RAM.

### 15.7 Alarms and reminders
- `AlarmManager.setAndAllowWhileIdle(...)` (inexact, fires during Doze without requiring `SCHEDULE_EXACT_ALARM`) only. No `setExact*`, no `setAlarmClock` (plain `set()`/`setWindow()` are deferred during Doze).
- The alarm triggers a `BroadcastReceiver` with `FLAG_IMMUTABLE` `PendingIntent`; the receiver does minimal work, posts the notification, reschedules, and returns.
- Rescheduling happens on alarm fire and `onListenerConnected`. There is no boot receiver by design (Section 8), so document this limitation in user-facing help if needed.

### 15.8 Widget
- `AppWidgetProvider` with `RemoteViews` only. Still images, one text line. No services, no `RemoteViewsFactory`, no periodic update (`updatePeriodMillis="0"`); the widget is refreshed by the status box when status changes.
- The widget reads only the status value and the last-checked timestamp — never stats content or cards.

### 15.9 Build files
- `build.gradle.kts` dependencies: only `:engine-api`, `:engine-stub` (or `:engine-core`), AndroidX Compose BOM/UI/Material3/Activity-Compose, `core-ktx`, `lifecycle-runtime-ktx`, standard test dependencies (`junit`, Compose UI test), and the Kotlin/Android Gradle plugins. Adding anything else requires a written decision in this file first.
- Release build type: target is `isMinifyEnabled = true`, `isShrinkResources = true` (AGP 9 `optimization { enable = true }`) before Step 14 release; currently `app/build.gradle.kts` has `optimization { enable = false }` during early development. Keep ProGuard rules minimal — no keep-everything rules.
- `INTERNET`, if ever needed for local dev testing, may appear **only** in `app/src/debug/AndroidManifest.xml` (not needed/created in offline baseline). After any manifest or Gradle change, verify the merged release manifest (`./gradlew :app:processReleaseMainManifest`, then inspect `app/build/intermediates/merged_manifest/release/processReleaseMainManifest/AndroidManifest.xml`) contains no forbidden permissions.
- Do not enable analytics, crash SDKs, or Google Play Services dependencies.
- **AGREED**: test-only dependencies (`junit`) are allowed in `testImplementation` because they never ship in the APK.

---

## 16. Engine Rules (`engine-api`, `engine-stub`, `engine-core`)

1. `engine-api` contains only: the input model (`MessageInput`), the verdict enum (`Verdict`), and the `ScamEngine` interface (`EngineProvider` lives in `engine-stub` / `engine-core`). No Android imports unless unavoidable; prefer pure Kotlin so it is unit-testable and portable.
2. The interface is synchronous and side-effect free: `fun evaluate(input: MessageInput): Verdict`. It must **never** log, store, or transmit the message.
3. The input model:
   - Fields exactly as Section 4. Add new fields only with defaults, so existing engines still compile (e.g., `val isSensitive: Boolean = false`).
   - `toString()` is overridden to hide `titleOrSender` and `body`.
4. `engine-stub` is deliberately dumb and deterministic: currently returns `Verdict.SAFE` for wiring baseline and will add a tiny keyword/URL heuristic in Step 6 wiring to drive end-to-end tests. Document in KDoc that it is a placeholder and not the real detection logic.
5. `engine-stub` and `engine-core` both expose `EngineProvider.create(): ScamEngine`. The app depends on **one** of them selected by build configuration; `capture/` never names a concrete engine class.
6. No network, no file access, no `Context` in the public contract. If the private engine needs resources, it gets them in its own `create()`.
7. The enum KDoc must contain the exact `SUSPICIOUS` / `DANGEROUS` definitions from Section 4.

---

## 17. Testing Rules

1. **Every box ships with tests for its one-line job** before it is considered done. Tests live next to the box's package under `src/test` (pure JVM) or `src/androidTest` (needs the framework).
2. Prefer **pure JVM unit tests**. Design boxes so logic (dedupe window, day rollover, status calculation, extraction from a `Bundle`-like abstraction) can be tested without a device. Isolate Android calls behind a thin wrapper.
3. Fake dependencies by hand (small classes implementing the box's interface). No mocking libraries.
4. Required test cases per step:
   - Step 3 engine: stub returns `SAFE` for baseline (and each verdict for sample inputs once Step 6 keyword heuristic is added); `MessageInput.toString()` does not leak text.
   - Step 4 capture: target allowlist rejects non-target and own package; group summary flags ignored; `EXTRA_MESSAGES` / `EXTRA_TEXT_LINES` / `EXTRA_BIG_TEXT` extracted per line; duplicate within 30s window ignored; duplicate after window passes; `sbn.key` active-line tracking prevents double-count across updates and clears on `onNotificationRemoved` / midnight; null extras guard verified in `Extractor.toSnapshot` (`isRedacted` deferred to Step 13).
   - Step 5 AlertStore: add, remove on "I understand", pile count lowers, nothing survives a new instance (RAM only).
   - Step 6 DailyStats: increments; survives re-instantiation; day change reads `0`; count never decrements.
   - Step 7 alerts: unique IDs; public version present; no message text in `PendingIntent` extras; `ScamWarningActivity` opens with a missing card.
   - Step 8 settings/family: no number -> friendly message path, no crash; `ACTION_DIAL` pre-fills number; `AdminGate` is the only path to Advanced Settings.
   - Remaining steps follow Section 12.
5. A privacy test belongs to every box that touches text: assert that after processing, nothing containing a known test string appears in `SharedPreferences` files or in captured log output.
6. Manual verification script for each step (write it in the session summary): exact steps on a device, expected result, observed result.
7. A feature is **done** only when: unit tests pass, the app builds in debug and release, the merged release manifest is checked, manual verification passed, and the session summary is written.

---

## 18. Privacy & Security Self-Audit (Run Before Every "Done")

Answer each question in the session summary:

1. Did any new code read message text outside RAM-only classes?
2. Could any log line (including exceptions and `toString()` output) contain title, body, number, or dog name?
3. Did any new `SharedPreferences`/file/DB write store anything other than numbers, timestamps, and settings?
4. Did the merged **release** manifest gain a permission, a `<queries>` entry, an exported component, or `INTERNET`?
5. Did any `Intent` or `PendingIntent` carry message text, or use a mutable flag?
6. Did a new dependency, plugin, or library sneak into any Gradle file?
7. Is there any code path where an exception in a framework callback could crash the process?

If any answer is "yes" or "unsure", stop and flag it before moving on.

---

## 19. Rules for Every AI Coding Session

### 19.1 Core rules
1. **Never work on more than 1 feature at a time.** Build, pass tests, and manually verify the current feature before starting the next.
2. **Keep everything strictly compartmentalized.** Work in **one box only**; stay inside that box's one-line job and small interfaces.
3. **Never edit another box.** If an interface must change, state it explicitly first.
4. **No new dependencies, permissions, or logging of message content.**

### 19.2 Session workflow
1. **Read first**: this file, the box's existing code, and the current `build.gradle.kts` / manifest. Do not assume files exist — check the workspace.
2. **State the plan** in a few lines before coding: which step, which box, which files will be created/changed, which interfaces are touched.
3. **Ask, don't guess**, when a decision is listed under "Still Open" (Section 10) or the spec is silent. Present 2–3 options with a recommendation.
4. **Make the smallest change that satisfies the step.** No drive-by refactors, no renaming, no reformatting unrelated files, no speculative abstractions for later steps.
5. **Write tests with the code**, not after.
6. **Run**: build debug and release, run unit tests, run the privacy self-audit (Section 18).
7. **Report** using the checklist in Section 20.

### 19.3 What the agent must never do
- Add or change a permission, `<queries>`, or an exported component without saying so first.
- Add `INTERNET` anywhere except the debug manifest.
- Log, persist, or pass through an intent any raw message text.
- Edit `local.properties`, signing configs, keystores, or anything in `scamguard-private/`.
- Change `applicationId`, `minSdk`, `targetSdk`, or `compileSdk` without explicit instruction.
- Add a helper "utils" dumping ground. Shared code must be a small, named, single-purpose interface or model, and must be listed in this file.
- Invent UI copy for scam/elder-facing messages. Use the exact wording in this file; if a string is missing, propose it and wait for approval.
- Mark a step as done without the verification described in Section 17.

### 19.4 Code review checklist (self-review before reporting)
- [ ] One feature, one box.
- [ ] Public surface is the smallest possible; everything else is `private`/`internal`.
- [ ] No `!!`, no raw string literals for keys/channel IDs/actions, no hard-coded UI strings.
- [ ] No third-party imports (check imports at the top of every new file).
- [ ] No message text in logs, disk, intents, `toString()`, or exceptions.
- [ ] Framework callbacks cannot throw.
- [ ] Tests added and passing; manual verification steps written.
- [ ] Critic, Auditor, Red-Team, and Elder-User passes completed as applicable (`critic` for edge cases; `auditor` vs Play Store/Android docs; `red-team` for scammer bypasses; `elder-user` for UX/accessibility/copy).
- [ ] Non-tech-savvy customer simulation run (what they think, feel, and understand).
- [ ] Section 20 summary produced.

### 19.5 Commit conventions
- Small commits, one per logical change, imperative mood: `capture: ignore group summary notifications`.
- Prefix with the box name (`capture:`, `alerts:`, `stats:`, `build:`, `docs:`).
- Never commit secrets, keystores, `local.properties`, build outputs, or anything from `scamguard-private/`.

### 19.6 Communication style
- When discussing architecture, implementation, or trade-offs during development, use standard **industry technical terms** and add a short inline definition in parentheses `(...)` on first use so the human learns the terminology alongside the build.

### 19.7 Mandatory Critic, Auditor, Red-Team & Elder-User Feedback Loop
*(Active for every coding and design session from now on until the app works end-to-end.)*
1. **Session startup — spin up the review subagents**:
   - At the start of every new session, ensure **`critic`**, **`auditor`**, **`red-team`**, and **`elder-user`** subagents are defined/active.
2. **Multi-agent loop on every decision and code change**:
   - After proposing a decision or finishing a code change (before marking anything done), run the relevant checks:
     - **Critic (`critic` subagent)**: challenge assumptions, look for Android 14–16 / OEM edge cases, failure modes, and architecture/box traps.
     - **Auditor (`auditor` subagent)**: cross-check **every API, permission, manifest rule, lifecycle behavior, and store requirement** against **official Google Play Store policies** (`support.google.com/googleplay/android-developer`) and **official Android documentation & installed SDK** (`developer.android.com` + `android.jar`), check strict compliance with Sections 0, 1, and 14–18, and **verify every claim** directly against actual files and command output.
     - **Red-Team (`red-team` subagent)**: think like an active scammer (crafted messages, coalescing/dedupe evasion, live phone coaching past `AdminGate`, Sharesheet hijacking, engine evasion) on security, capture, sharing, admin, and engine steps.
     - **Elder-User (`elder-user` subagent)**: blindly test UI copy, screens, alerts, setup, and accessibility (200% font scale, TalkBack, >=48dp touch targets, >=4.5:1 contrast, non-color-only status) as a non-tech-savvy 72-year-old under panic.
   - Any Critical/High finding from any subagent is fixed or explicitly escalated to the human before wrapping up.
3. **Post-session non-tech-savvy customer summary**:
   - At the end of **every** session (coding or decision-making), include the **`elder-user` simulation** for the session's changes/decisions:
     - **What they do**: how they navigate or react in real life (including panic or confusion).
     - **What they think & feel**: trust, fear, false safety, frustration.
     - **What they understand vs. misunderstand**: whether the copy, buttons, and behavior communicate the truth accurately.

---

## 20. End-of-Session GitHub & Open-Core Checklist

After **every** coding session, output a clear split summary before finishing:
- **Step/box worked on**, and whether the step is *done* per Section 17.
- **Files changed in this session** (and which box they belong to).
- **Interface, manifest, permission or Gradle changes** (or the explicit statement "none").
- **Privacy self-audit answers** (Section 18).
- **Tests run and results**, plus the manual verification steps for the human to perform.
- **Box and file list declared at session start** versus what was actually touched (must match; any difference is a deviation).
- **Deviations** from the plan or from this file, each with its reason (or "none").
- **Size check**: files changed, lines added, longest function, deepest nesting (Section 0.4 budgets).
- **Git status**: commits made, branch, tag created (Section 21), and the result of `verify.sh`.
- **Critic, Auditor, Red-Team & Elder-User verification**: key challenges raised, edge cases and scammer-bypass checks, Play Store / official Android doc citations verified by `auditor`, and verification evidence for all claims.
- **Non-tech-savvy customer simulation (`elder-user`)**: what a non-technical user thinks, feels, and understands after this session's changes/decisions.
- **Open questions / decisions needed** before the next step.
- **Push to `scamguard-public` (GitHub)**: public boxes (`capture/`, `alerts/`, `alertstore/`, `stats/`, `family/`, `status/`, `widget/`, `reminder/`, `settings/`, `setup/`, UI, `ScamGuardApplication.kt`, `engine-api`, `engine-stub`, `AGENTS.md`, build config).
- **Keep private (`scamguard-private` / local-only, never push to public)**: `engine-core` (closed model/rules/weights), debug-only `INTERNET` / local dev API configs, signing keystores, `local.properties`, and any volunteer-flavor code.

---

## 21. Git: Backup & History Rules

### 21.1 Setup (once, by the human)
- `git init` in the project root. Two repositories, matching the open-core split:
  - `scamguard-public` (this project).
  - `scamguard-private` (`engine-core`, local-only or private remote). **Never** push it to the public remote.
- Required `.gitignore` entries: `local.properties`, `*.keystore`, `*.jks`, `keystore.properties`, `build/`, `.gradle/`, `.idea/`, `captures/`, `*.log`, and any `scamguard-private/` path.
- Signing keys are **never** in git. Back them up separately (offline, encrypted, two locations).
- Add a remote and push after every verified step so the work exists off this machine.

### 21.2 Branch, commit, tag
1. **One branch per step**, named `step-NN-box-short-name` (e.g., `step-04-capture-extractor`). Never work directly on `main`.
2. **Before starting a step**: working tree must be clean (`git status`). If it is not, stop and ask.
3. **Commit early and often**: small commits, each limited to **one box**, message format `box: what changed` (e.g., `stats: reset count lazily on new day`).
4. **A commit that touches two boxes is a rule violation**, except the approved wiring line in `ScamGuardApplication.kt`, which goes in its own separate commit.
5. When `verify.sh` passes **and** the human has manually verified, merge to `main` and create a tag `step-NN-done`. Tags are the restore points.
6. Never merge a branch that has not passed `verify.sh`.

### 21.3 Forbidden git actions (without explicit human instruction)
- `git push --force`, `git reset --hard`, `git clean -fd`, `git checkout .`, `git rebase` of pushed commits, deleting branches or tags, rewriting history.
- Committing generated build output, secrets, or private-repo content.
- Amending or squashing commits just to hide mistakes. History must show what really happened.

### 21.4 Safety net
- Before any risky refactor, create a tag `backup-before-<what>`.
- If a session goes wrong, the recovery is: stop, do not "fix forward" blindly, tell the human the last good tag, and let the human decide.
- **PROPOSED**: a local `pre-commit` hook that runs `verify.sh` (fast checks only) and rejects commits containing forbidden imports, `Log.` near message fields, `!!`, or changes to guard files without a `GUARD-OK` marker in the commit message written by the human.

### 21.5 Guard files (agent must not modify)
`AGENTS.md`, `verify.sh`, `permissions-allowlist.txt`, the regression corpus, `.gitignore`, and signing/Gradle repository configuration. Changes to these come only from the human (or from an agent explicitly told to change a named guard file for a named reason, in its own commit).

---

## 22. Stuck? Escalation Protocol

When a Section 0.5 stop condition triggers, **stop writing code** and produce the report below. Do not guess, do not hack around it, and do not start another step.

### 22.1 What the agent outputs
1. One-paragraph plain-language statement of what is blocked and why.
2. What was tried (max 3 bullets, with real error output).
3. The exact stop condition from 0.5 that triggered.
4. The current git state (branch, last commit, last good tag).
5. A ready-to-paste **Escalation Prompt** (22.2), filled in, for the human to give to a more capable model (for example a stronger Claude model or Gemini).

### 22.2 Escalation Prompt template (agent fills in the brackets)

```
You are a senior Android engineer reviewing a blocked task for a privacy-first Android app called ScamGuard. Act as an independent reviewer. Do not rewrite the whole app and do not add dependencies.

HARD CONSTRAINTS (must not be violated by any suggestion):
- Pure Android SDK + Kotlin stdlib only. No third-party libraries (no coroutines library, no Retrofit, no DI framework, etc.). Compose is allowed for UI only.
- Only permissions: BIND_NOTIFICATION_LISTENER_SERVICE, POST_NOTIFICATIONS. No INTERNET in release, no <queries>, no accessibility, no SMS/call permissions.
- Raw message text exists only in RAM. Never logged, never on disk, never in Intents.
- Architecture is "boxes" (one folder = one job). A box may not import another box's internals. Only engine-api and small interfaces are shared. Changes must stay inside ONE box.
- Minimal code: max nesting 2, max 5 branches per function, prefer data tables over if/else chains, no speculative abstractions.

CURRENT STATE:
- Step / box: [STEP NUMBER AND NAME] / [BOX]
- Goal of this step (one line from AGENTS.md): [GOAL]
- Target: minSdk 34, Android 14 to 16.

THE PROBLEM:
[plain-language description of what is blocked]

WHAT WAS TRIED:
[attempt 1 with error output]
[attempt 2 with error output]

RELEVANT CODE (only the necessary files, message text redacted):
[paste files / interfaces]

STOP CONDITION THAT TRIGGERED: [from section 0.5]

WHAT I NEED FROM YOU:
1. The root cause in 3 sentences or less.
2. The simplest fix that respects every hard constraint above. Show only the changed code.
3. If the design itself is wrong (e.g., the step is too big, the interface is wrong), say so and propose the smallest redesign, listing exactly which files and boxes it touches.
4. Anything in my approach that looks like a shortcut or a hidden risk (privacy, lifecycle, OEM battery killing, Android 15/16 behavior).
5. Do not give me a long essay. Prefer a short numbered answer.
```

### 22.3 After the answer comes back
- The human pastes the answer into the next session. The agent re-checks it against Section 0 and Section 1 **before** applying (a stronger model can still suggest a rule-breaking fix, such as adding a library).
- If the fix needs a second box or a new interface, the human decides and updates this file first.
- Apply the fix in a new commit on the same step branch, then rerun `verify.sh`.
