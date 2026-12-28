# ScamGuard — Agent Guide & Agreed MVP Blueprint

**Status**: Agreed MVP Blueprint (updated Dec 29, 2026)  
**Workspace**: `/home/omarch/AndroidStudioProjects/mvpv1` (`com.example.mvpv1`, branch `ui-home-v5`)  
**Next Action**: Step 7 — `alerts/` (`POST_NOTIFICATIONS`, `AlertNotifier`, `ScamWarningActivity`) + `ScamGuardApplication.kt` wiring.

> **Section 0 is the contract and overrides everything else.** Sections 1–12 define **what** and **why**. Sections 13–19 define **how**. Sections 20–22 cover wrap-up, git, and escalation. If a chat request conflicts with this file, stop and ask first.

---

## 0. Agent Conduct Contract (Obey Always)

### 0.1 One box per session
1. Work on **one box** (Section 2) and **one step** (Section 11) per session.
2. Start every session with: `BOX: <name> | STEP: <number> | FILES I MAY TOUCH: <list>`. Touch nothing else.
3. Never edit/rename/fix files in another box. If another box must change, **stop** and ask.
4. Only cross-box touches allowed: reading public interfaces, and approved wiring lines in `ScamGuardApplication.kt`.

### 0.2 No shortcuts (forbidden)
1. Editing/deleting/skipping/`@Ignore`-ing/loosening tests or assertions.
2. Hardcoding outputs, special-casing tests, or returning fake values.
3. Swallowing exceptions silently.
4. Adding permissions, `INTERNET`, libraries, plugins, or Gradle repos "just to make it work."
5. Logging message text "temporarily."
6. Putting logic in the wrong box or bypassing interfaces.
7. Disabling lint, R8, warnings, or `verify.sh` checks.
8. Leaving stubs/fakes unlabeled in code **and** summary.
9. Claiming "done" without actually running build & tests or fabricating output.
10. Modifying guard files (`AGENTS.md`, `verify.sh`, permission allowlist, regression corpus, `.gitignore`, signing/repo config) without explicit human instruction.

### 0.3 Honesty rules
- Report honestly what could not be done or verified. Quote real command output.
- List every deviation under **Deviations** with reason. Flag earlier mistakes immediately.

### 0.4 Minimal code
1. Smallest code that meets the spec; no speculative features or future-proofing.
2. Hard limits: **max nesting depth 2**; **max 5 branches** (`if`/`else if`/`when` arms) per function (use data tables or split helpers); prefer exhaustive `when` and early returns.
3. Prefer stdlib (`filter`, `map`, `firstOrNull`, `takeIf`, `coerceIn`, `java.time`).
4. Delete dead/replaced code in the same commit.
5. No abstraction until two real users exist.
6. Soft size budgets (exceeding = STOP per 0.5): ~30 lines/function, ~150 lines/file, ~300 lines/step (tests excluded), ~5 files/step.

### 0.5 Stop conditions (stop immediately & escalate per §22)
1. Need a second box, >~5 files, or >~300 lines.
2. Function/file exceeds §0.4 budget and can't be simplified.
3. Writing a 6th branch or 3rd nesting level.
4. Same build/test failure persists after **2 honest attempts**.
5. Tempted by any §0.2 shortcut.
6. Spec ambiguous, missing, or in §10 "Still Open."
7. A rule here blocks the work (don't bend it — report it).
8. Unsure about a privacy rule (§1, §18).

### 0.6 Git safety
Everything is backed up in git (§21). Uncommitted work does not exist; untagged steps are not done.

---

## 1. Hard Rules (Never Violated)

1. **Zero third-party libraries.** Pure Android SDK + Kotlin stdlib only. Compose (first-party AndroidX) allowed for UI only.
2. **Minimum permissions only:**
   - Allowed: `BIND_NOTIFICATION_LISTENER_SERVICE`, `POST_NOTIFICATIONS`.
   - Forbidden: `READ_SMS`, `READ_CALL_LOG`, `CALL_PHONE`, `SEND_SMS`, `QUERY_ALL_PACKAGES`, `VpnService`, `AccessibilityService`, `SCHEDULE_EXACT_ALARM`, `RECEIVE_BOOT_COMPLETED`, `SYSTEM_ALERT_WINDOW`, and `<queries>`.
3. **No data leaves device.** Release build has **no `INTERNET`**. `INTERNET` allowed only in `debug` manifest (local dev) or future separate volunteer flavor.
4. **Raw message text is RAM-only (cleared at `00:00`).** Never written to disk or logged. Logs may contain **package names only**. If elder shares with family, share and delete from RAM; otherwise auto-delete at `00:00`.
5. **Disk holds only numbers, timestamps, and settings:** `DailyStats` count + date, settings, status timestamps.
6. **Backup disabled:** `android:allowBackup="false"`, extraction/backup rules exclude all domains.
7. **Target SDK:** `targetSdk 36` (current `app/build.gradle.kts` has `minSdk = 34`, `targetSdk = 37`, `compileSdk = 37` — align before release). Future native `.so` must support 16 KB pages (NDK r28+).
8. **Package name:** Keep `com.example.mvpv1` for now; rename before first Play upload (including closed testing).
9. **Open-core split:** `scamguard-public` (`capture`, `alerts`, UI, `engine-api`, `engine-stub`) vs `scamguard-private/engine-core` (closed). Both expose `EngineProvider.create()`.

---

## 2. Architecture: Boxes (One Job Each)

- `capture/` — Listener, extractor, RAM-only SHA-256 deduplicator, hardcoded target app list (1-on-1 & group chats). Deps: `engine-api`, `AlertSink`, `CaptureHost`.
- `engine-api`, `engine-stub`, `engine-core` — Message in; `SAFE`/`SUSPICIOUS`/`DANGEROUS` out. Deps: none.
- `alerts/` — Heads-up notification (private + public) & `ScamWarningActivity`. Deps: `AlertStore`.
- `alertstore/` — RAM-only cards; deleted on `"I understand"`. Deps: none.
- `stats/` — `DailyStats`: number-only counter + date, lazy reset (`recordDetection()`, `todayCount()`). Deps: none.
- `family/` — `FamilyEmergencyHelper`: dialer/share intents, `hasNumber()`. Deps: settings values.
- `status/` — `SilenceMonitor` & `ON`/`OFF`/`UNKNOWN` status (timestamps only).
- `widget/` — Home widget: still dog images + `"Last checked HH:mm"`. Reads status only.
- `reminder/` — 7 PM daily message. Reads stats + status only.
- `settings/` — Settings storage + `AdminGate`. Deps: none.
- `setup/` — Mandatory setup & extras checklist. Deps: `settings`.
- `ScamGuardApplication.kt` — **Only** file wiring boxes together.

**Dependency rules:** Only `engine-api` and small shared interfaces cross boxes. No importing another box's internals. Every box must be deletable/rewritable from its one-line job.

---

## 3. Message Flow

1. Notification posted → `capture/` ignores non-target apps, extracts text, deduplicates, calls engine.
2. `SAFE`: no alert, no count, no card.
3. `SUSPICIOUS` / `DANGEROUS`: add card to `AlertStore` (RAM), `stats.recordDetection()`, `alerts` posts notification.
4. One unique notification ID per message (no merging). Both levels interrupt and count.
5. Lock screen shows generic public version; app name & level appear only after unlock.
6. `DANGEROUS` = red + sound. `SUSPICIOUS` = amber, **no sound**, gentler copy (e.g., *"Check with your family before you tap anything"*).
7. Tap opens `ScamWarningActivity`: fixed message per level + **Call family**, **Message family**, **I understand** (no false-positive button).
8. Share with family deletes card/text from RAM; declining keeps it until `00:00`. `"I understand"` deletes card/text and lowers pile count. Daily count **never** decreases.

---

## 4. Engine Contract (`engine-api`)

- **Input (`MessageInput`)**: `appPackage`, `titleOrSender`, `body`, `timestamp`, `isRedacted` (room for future `isSensitive: Boolean = false`).
- **Output (`Verdict`)**: Only `SAFE`, `SUSPICIOUS`, `DANGEROUS` (no free text; UI owns wording). Exact enum KDoc definitions:
  - `SUSPICIOUS`: Looks like a bank or official service and asks the person to update, verify, or confirm something.
  - `DANGEROUS`: An outright lie or a direct push, such as "click this link" or "send money now".

---

## 5. Family Contact

- `ACTION_DIAL` (saved number pre-filled) and `ACTION_SEND`/`ACTION_SENDTO` for LINE, WhatsApp, SMS (no `CALL_PHONE`/`SEND_SMS`).
- Default share: **metadata-only** (no message content). Admin may enable `"share whole suspected message"` (RAM-only; falls back to metadata-only if process died).
- Number optional at setup. When unset, tapping shows *"Ask your family to add their number"*; status shows *"Family contact: not set"*.

---

## 6. Admin Access

- Advanced Settings opens via **5-second logo long-press** (no PIN in MVP) through `AdminGate.requestAccess(onGranted)`.
- Known limitation: obscurity, not security (watch `"share whole message"` against phone-coaching scams).
- Show the gesture once on the final setup screen.

---

## 7. Protection Status & Silence

- `"Protection off"` = not receiving notifications (revoked access, listener unbound, process killed, force-stop). Force-stop is undetectable in-app (note exception in T&C; setup links battery/autostart).
- When OFF: anxious dog on widget, persistent `"Protection is OFF, tap to fix"` notification, 7 PM message says `"Protection was off today"`.
- Widget: still images, `"Last checked HH:mm"`, pinned in setup via `requestPinAppWidget`.
- `SilenceMonitor`: watches admin-ticked apps only (no `<queries>`), default 24h window.
  - Never call `resolveActivity()`/`getPackageInfo()` without `<queries>` on API 34+; launch `startActivity()` inside `try/catch (ActivityNotFoundException)`.
  - One app silent: soft nudge once per streak with **Open notification settings** (graceful fail if uninstalled) & **Remove from list** (stops nudges only; `TargetAppRegistry` scanning continues).
  - All watched apps silent: treated as protection-off signal.

---

## 8. Daily Reminder

- Default **7:00 PM** (configurable in Advanced Settings). Inexact `AlarmManager.setAndAllowWhileIdle` only; rescheduled on alarm fire & `onListenerConnected`. No `SCHEDULE_EXACT_ALARM`, no `RECEIVE_BOOT_COMPLETED`.
- `X > 0`: *"Today we detected X suspicious messages. Please share with your family."* (tap → Elder Screen 2).
- `X == 0` & ON: *"Today [dog name] didn't see any scam messages in your chats. Thank you for trusting us."*
- OFF: *"Protection was off today"* (never all-clear). Count comes from `DailyStats`, not card pile.

---

## 9. Setup

- **Mandatory** (turns protection ON): Notification Access + `POST_NOTIFICATIONS`. Only one granted → status `OFF`.
  - Play Store requirement: in-app **Prominent Disclosure + Affirmative Consent** before `Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS`, plus public Privacy Policy URL.
- **Extras checklist** (finish anytime): family number, watched apps, battery exemption, pin widget, dog name, reminder time.

---

## 10. Parked & Still Open

- **Parked**: OTP+call correlation (private engine), reason codes shown to elder, volunteer flavor (`INTERNET`), Admin PIN, crash reporting SDK (use Play Vitals), animated Shiba widget, local LLM, C++ NDK, Play Billing.
- **Still Open**: Elder Screen 2 card pile layout; reboot/process-kill UX; dog-name setting & empty fallback; `targetSdk` 36 vs 37.

---

## 11. Build Order (Build → Test → Fix → Next)

1. Manifest hardening — **done**
2. Listener skeleton (package names only) — **done** (`ScamNotificationListenerService.kt`)
3. `engine-api` & `engine-stub` — **done**
4. Capture pipeline (extractor, RAM SHA-256 dedupe, `TargetAppRegistry`, `AlertSink`, `CaptureHost`) — **done** *(note: 11 of 16 `WatchApp` entries still need packages in `TargetAppRegistry`)*
5. `AlertStore` (RAM) — **done** (`step-05-done`)
6. `DailyStats` — **done** (`94cc1b2`)
7. `alerts/` (`POST_NOTIFICATIONS`, `AlertNotifier`, `ScamWarningActivity`) + `ScamGuardApplication.kt` wiring — **NEXT**
8. `settings/`, `family/`, `AdminGate`
9. Elder Screen 2 + Home v5 wiring *(Home v5 UI done on `ui-home-v5`)*
10. `reminder/` (7 PM daily reminder)
11. `status/`, `SilenceMonitor`, `widget/`
12. `setup/` *(S0–E6 + Caregiver UI done & audited at `75f2dbd`; extras + admin gesture + live Privacy Policy URL + `POST_DECLARED=true` pending)*
13. OEM testing (FCNT Raku-Raku, AQUOS, Xperia, Samsung, Xiaomi, Oppo; Android 14/15/16)
14. Rename package, align `targetSdk 36`, closed testing (12 testers, 14 days)

---

## 12. Key Test Cases

- Notification Access ON + `POST_NOTIFICATIONS` denied → status `OFF`.
- 3 scams dismissed, 7 PM arrives → reminder says `3`, not `0`.
- Cache cleared / reboot → daily count survives (`SharedPreferences`).
- Dialer tapped with no saved number → friendly message, no crash.
- Notification settings for uninstalled app → friendly message, no crash.
- Process killed with `"share whole message"` ON → metadata-only fallback.
- Day changes with no launch → `todayCount()` reads `0`.

---

## 13. Project Layout & Naming

```
com.example.mvpv1/
  ScamGuardApplication.kt   # ONLY wiring file
  MainActivity.kt
  capture/ alerts/ alertstore/ stats/ family/ status/
  widget/ reminder/ settings/ setup/
  ui/                       # shared Compose theme/components only
```

- One top-level public class per file (`DailyStats.kt`). `PascalCase` classes; capability interfaces without `I` prefix (`AlertSink`). `camelCase` funcs/props; `SCREAMING_SNAKE_CASE` constants.
- Booleans read as questions (`hasNumber()`, `isRedacted`, `isProtectionOn`).
- Pref keys, channel IDs, intent actions/extras are constants in one place per box, prefixed `com.example.mvpv1.action.*`.

---

## 14. Kotlin Coding Rules

- **General:** Kotlin only (no Java, reflection, kapt/ksp, `Class.forName`, dynamic loading, `WebView`, `Runtime.exec`). Stdlib + `java.time` only (no `kotlinx.*`). Plain Android/Java concurrency (`Handler`, `Executors`, `AtomicInteger`, `synchronized`; no coroutines/RxJava). Immutability by default (`val`, `data class`, read-only public collections). No `!!` outside tests. No global mutable singletons except `ScamGuardApplication` wiring. No unnecessary `lateinit`. `internal`/`private` by default. KDoc one-line job per box main class + privacy comments where relevant. No dead code; TODOs need step owner (`// TODO(step 7): ...`).
- **Error handling:** Framework callbacks (`onNotificationPosted`, `onReceive`, `onCreate`) wrap in `try/catch (e: Exception)`, log only `e::class.java.simpleName` + package name, and fail safe (`SAFE`, record nothing). `startActivity()` always wrapped in `try/catch (ActivityNotFoundException)` with friendly UI copy.
- **Logging:** `android.util.Log` via small helper only. Allowed: package names, enum names, counts, exception class names, lifecycle events. **Forbidden**: title, body, sender, `extras`, phone number, dog name, or raw `toString()` of `Notification`/`StatusBarNotification`/`Bundle`/cards. Models holding message text/phone **must override `toString()`** to redact. Rules apply in debug builds too.
- **Threading:** `onNotificationPosted` runs on main thread — hand slow work to a single background executor. Protect shared RAM stores (`AlertStore`, `Deduplicator`) with `synchronized` or single-thread confinement (document in KDoc). No main-thread disk I/O beyond `SharedPreferences.apply()`.
- **DI:** Manual constructor injection in `ScamGuardApplication.onCreate()`. Framework components read one narrow property from `applicationContext as ScamGuardApplication`. No service locators.
- **Time:** Use `java.time` with `ZoneId.systemDefault()` and injectable `Clock` (no scattered `System.currentTimeMillis()`). Document ISO string vs epoch millis per box.

---

## 15. Android-Specific Coding Rules

- **Manifest:** Explicit `android:exported` on every component (`ScamNotificationListenerService`: `true` + `BIND_NOTIFICATION_LISTENER_SERVICE`; `MainActivity`: `true`; others `false` unless system requires). `allowBackup="false"` + excluding rules. No extra permissions, `<queries>`, or app-declared `<uses-library>`. Note manifest changes in §20.
- **NotificationListenerService:**
  1. Filter `sbn.packageName` against `TargetAppRegistry` first; ignore own package & `FLAG_GROUP_SUMMARY` / ongoing notifications.
  2. Read `notification.extras` only: `EXTRA_TITLE` (fallback `EXTRA_CONVERSATION_TITLE`); priority `EXTRA_MESSAGES` (per non-blank item, `senderPerson?.name` fallback title) → `EXTRA_TEXT_LINES` → `EXTRA_BIG_TEXT` → `EXTRA_TEXT`. `CharSequence.toString()`, `null` → `""`. `isRedacted = false` until Step 13 (no public SDK flag on API 34–36).
  3. Dedupe: RAM-only SHA-256 of length-prefixed `(appPackage, titleOrSender, body)` with injected `Clock`: (a) active line map by `sbn.key` (cleared on `onNotificationRemoved` & `00:00`), (b) 30 s sliding window.
  4. `onListenerConnected`: set ON (if `POST_NOTIFICATIONS` granted), reschedule reminder. `onListenerDisconnected`: set OFF/UNKNOWN + `requestRebind()`.
  5. Never `cancelNotification`/`snoozeNotification` other apps. No `START_STICKY`, foreground services, or wake locks.
- **Notifications (`alerts/`):** Channels created once with `_v1` suffix constants (`scam_dangerous_v1` HIGH+sound+red; `scam_suspicious_v1` HIGH+no sound+amber; `protection_status_v1` LOW persistent OFF notice; `daily_reminder_v1` DEFAULT). Always set `VISIBILITY_PRIVATE` + generic `setPublicVersion()`. Unique RAM monotonic ID per message (no merging). Check `POST_NOTIFICATIONS`/`areNotificationsEnabled()` before posting. `PendingIntent`: `FLAG_IMMUTABLE`, carry card ID only (never message text). Copy from `strings.xml`.
- **Activities & UI:** `ScamWarningActivity` receives card ID + level only; if card is gone, show fixed message + 3 buttons. `FLAG_SECURE` proposed off for MVP. Copy in `res/values/strings.xml` (no hard-coded UI strings). Stateless composables; no logic/I/O inside composables; use `remember`/`rememberSaveable` (no unapproved `ViewModel`). Accessibility: ≥48dp touch targets, 200% font scale, ≥4.5:1 contrast, `contentDescription`, never color-only status. No `Toast` for essential info.
- **Storage:** Private `SharedPreferences`, one file per box (`scamguard_settings`, `scamguard_stats`, `scamguard_status`). Primitives only — never message text/sender/cards. `apply()` writes, safe defaults on reads. `DailyStats` updates `(date, count)` in one `edit()`. Phone & dog name are personal data (no logs, no backup).
- **Intents (`family/`):** Only `ACTION_DIAL` (`tel:`) and `ACTION_SEND`/`ACTION_SENDTO`; never `ACTION_CALL`. Build URIs with `Uri.fromParts`/`Uri.encode`. Add `FLAG_ACTIVITY_NEW_TASK` only for non-Activity context. `try/catch (ActivityNotFoundException)`; never `resolveActivity()`/`getDefaultSmsPackage()` without `<queries>`. Default share metadata-only.
- **Alarms (`reminder/`):** `AlarmManager.setAndAllowWhileIdle` only; `FLAG_IMMUTABLE` receiver `PendingIntent`; minimal work + reschedule. No boot receiver.
- **Widget:** `AppWidgetProvider` + `RemoteViews` only, still images, one text line, `updatePeriodMillis="0"`. Reads status + last-checked timestamp only.
- **Build files:** Approved deps only (`:engine-api`, `:engine-stub`/`:engine-core`, Compose BOM/UI/Material3/Activity-Compose, `core-ktx`, `lifecycle-runtime-ktx`, `junit` test-only, Compose UI test). Release target: minify + shrink enabled before Step 14 (no keep-everything rules). No analytics/crash SDKs/Play Services. Verify merged release manifest after any manifest/Gradle change (`./gradlew :app:processReleaseMainManifest`).

---

## 16. Engine Rules

1. `engine-api`: only `MessageInput`, `Verdict`, `ScamEngine` (pure Kotlin). `EngineProvider` lives in `engine-stub`/`engine-core`.
2. `fun evaluate(input: MessageInput): Verdict` — synchronous, side-effect free, never logs/stores/transmits.
3. Add fields to `MessageInput` with defaults only; override `toString()` to hide `titleOrSender`/`body`.
4. `engine-stub`: deterministic placeholder (document in KDoc). `capture/` never names a concrete engine.
5. No network, file access, or `Context` in `engine-api`. Include exact §4 definitions in `Verdict` KDoc.

---

## 17. Testing Rules

1. Every box ships with tests beside its package (`src/test` pure JVM preferred; manual fakes, no mocking libs).
2. Required checks per step:
   - Engine: deterministic verdicts + `MessageInput.toString()` redaction.
   - Capture: allowlist, group summaries ignored, `EXTRA_MESSAGES`/`TEXT_LINES`/`BIG_TEXT`, 30 s dedupe, `sbn.key` update/remove/midnight, null extras guard.
   - AlertStore: add, dismiss, pile count, RAM-only.
   - DailyStats: increment, persist, day rollover → `0`, never decrements.
   - Alerts: unique IDs, public version, no message text in `PendingIntent`, missing-card fallback.
   - Settings/Family: unset number friendly path, `ACTION_DIAL`, `AdminGate` only path.
3. Privacy test per text-touching box: verify test string never appears in `SharedPreferences` or logs.
4. Step is **done** only when: unit tests pass, debug & release build, merged release manifest verified, manual test steps passed, §20 summary written.

---

## 18. Privacy & Security Self-Audit (Before Every "Done")

1. Any message text read outside RAM-only classes?
2. Could any log/exception/`toString()` contain title, body, number, or dog name?
3. Any disk write holding anything besides numbers, timestamps, and settings?
4. Did merged **release** manifest gain any permission, `<queries>`, exported component, or `INTERNET`?
5. Any `Intent`/`PendingIntent` carrying message text or mutable flags?
6. Any new Gradle dependency/plugin?
7. Can any framework callback throw and crash the process?

If any answer is "yes" or "unsure", stop and flag it.

---

## 19. AI Session Rules & Multi-Agent Loop

- **Workflow:** Read this file + box code + manifest/gradle → declare box/step/files → ask on §10 open items → smallest change → write tests → build debug/release + test + §18 audit → §20 summary.
- **Never:** change permissions/`<queries>`/exported/SDK/applicationId without asking; edit `local.properties`/keystores/`scamguard-private/`; create utils dumping grounds; invent unapproved elder-facing copy.
- **Commits:** Small, single-box, imperative `box: what changed`. Never commit secrets, keystores, build outputs, or private-repo code.
- **Style:** Define industry terms briefly in `(...)` on first use.
- **Multi-agent loop (mandatory on code/design changes):** Run applicable checks from **`critic`** (Android 14–16/OEM edge cases), **`auditor`** (Play Store + Android docs/SDK compliance), **`red-team`** (scammer bypasses, spoofing, intent hijacking, `AdminGate` coaching), and **`elder-user`** (72-year-old panic UX, 200% font, TalkBack, contrast). Fix or escalate Critical/High findings before finishing, and include a brief **elder-user simulation** (what they do, think/feel, understand vs misunderstand).

---

## 20. End-of-Session Checklist

Report: step/box & done status; files changed (vs declared list); interface/manifest/Gradle changes (or "none"); §18 privacy answers; exact test output + manual verification steps; deviations; §0.4 size check; git branch/commit/tag & `verify.sh` status; multi-agent review findings & elder-user simulation; open questions; open-core split reminder (`scamguard-public` vs keep `engine-core`/debug `INTERNET`/keystores/`local.properties` private).

---

## 21. Git Rules

- **Repos:** `scamguard-public` (this repo) and `scamguard-private` (`engine-core`, never pushed publicly). `.gitignore` excludes `local.properties`, `*.keystore`, `*.jks`, `keystore.properties`, `build/`, `.gradle/`, `.idea/`, `captures/`, `*.log`, `scamguard-private/`.
- **Branch/commit/tag:** One branch per step (`step-NN-box-name`); clean tree before starting; single-box commits (`box: summary`; wiring in its own commit); merge + tag `step-NN-done` only after `verify.sh` + manual verification.
- **Forbidden without explicit human ask:** `push --force`, `reset --hard`, `clean -fd`, `checkout .`, rebasing pushed commits, deleting branches/tags, rewriting/squashing history.
- **Safety net:** Tag `backup-before-<what>` before risky refactors. Stop & report last good tag instead of blindly fixing forward.
- **Guard files:** `AGENTS.md`, `verify.sh`, `permissions-allowlist.txt`, regression corpus, `.gitignore`, signing/repo Gradle config. Modify only with explicit human instruction.

---

## 22. Stuck? Escalation Protocol

When §0.5 triggers, **stop coding** and report:
1. One-paragraph plain summary of the block.
2. What was tried (max 3 bullets, real errors).
3. Which §0.5 stop condition triggered.
4. Git state (branch, last commit, last good tag).
5. Filled **Escalation Prompt** for a stronger reviewer model:

```text
Review a blocked task for ScamGuard (privacy-first Android app, minSdk 34, Android 14-16).
Hard constraints: Pure Android SDK + Kotlin stdlib (+ Compose UI only); only BIND_NOTIFICATION_LISTENER_SERVICE & POST_NOTIFICATIONS; no INTERNET in release, no <queries>, no SMS/call/accessibility; raw text RAM-only (no logs/disk/Intents); one box only; max nesting 2, max 5 branches/function.
State: Step/Box: [..] | Goal: [..]
Problem: [..]
Tried: [attempt + error output]
Relevant code (redacted): [..]
Stop condition: [§0.5 #]
Needed (concise numbered list): 1) Root cause (<=3 sentences), 2) Simplest compliant fix (diff only), 3) Minimal redesign if needed, 4) Hidden shortcuts/privacy/OEM risks.
```

Re-check returned answers against §§0–1 before applying. If a second box/interface is needed, human decides and updates this file first.
