# ScamGuard — 50-Day Development & Instagram Reel Plan

Built around the `AGENTS.md` architecture (one small box/feature per evening, zero third-party libraries, privacy-first RAM-only text).  
**Note on Google Play Closed Testing:** Closed testing requires 12 testers for 14 days. Recruitment & opt-in prep starts around **Week 6 (Day 38)** so the 14-day window overlaps the final hardening sprint.

---

## Week 1 (Days 1–7): The Foundation & "Zero-Trust Privacy" Core
*(Days 1–3 are already built in the repo—use them to film strong opening hooks for Week 1.)*

| Day | Dev Milestone (Evening Slice) | Instagram Reel Hook / Angle |
|---|---|---|
| **Day 1** | **Manifest Hardening & Permission Rules** *(Done)* | "Why my anti-scam app refuses to ask for SMS, Call Log, or Internet permissions." |
| **Day 2** | **`:engine-api`, `:engine-stub` & `capture/` Pipeline** *(Done)* | "How an app reads scam notifications without sending a single word to the cloud." |
| **Day 3** | **`AlertStore` (RAM Only) & `00:00` Auto-Wipe** *(Done)* | "Why every suspicious message self-destructs from RAM at midnight." |
| **Day 4** | **Power-Off / Process-Kill Edge Case Fallback** | "What happens if your phone dies while a scam alert is still in RAM?" |
| **Day 5** | **`DailyStats` (Lazy Midnight Reset) & Analytics Schema** | "Tracking scam trends with hashes & timestamps—zero raw text saved to disk." |
| **Day 6** | **`ScamGuardApplication.kt` Manual Wiring** | "Zero third-party libraries: wiring an entire Android app in 1 file." |
| **Day 7** | **Week 1 Integration Smoke Test (Listener -> Stub -> Store)** | "Week 1 Demo: First fake scam caught end-to-end on device (offline!)." |

---

## Week 2 (Days 8–14): Heads-Up Alerts & Elder Warning Screen
| Day | Dev Milestone (Evening Slice) | Instagram Reel Hook / Angle |
|---|---|---|
| **Day 8** | **Alert Notification Channels (`DANGEROUS` vs `SUSPICIOUS`)** | "Red loud alarm vs gentle amber nudge—designing alerts for seniors, not engineers." |
| **Day 9** | **Lock-Screen Privacy (`VISIBILITY_PRIVATE`)** | "Hiding sensitive scam details on the lock screen until the phone is unlocked." |
| **Day 10** | **Unique Notification IDs (No Merging)** | "Why merging notifications hides scams—and how unique IDs fix it." |
| **Day 11** | **`ScamWarningActivity` UI (3 Clear Buttons)** | "Designing a warning screen my grandparents can actually read under panic." |
| **Day 12** | **Share-with-Family Prompt & Immediate RAM Delete** | "One tap to ask family—or auto-delete at midnight. No clutter, no leaks." |
| **Day 13** | **Metadata-Only Fallback After Process Kill** | "Graceful failure: keeping the alert usable even if Android kills the app." |
| **Day 14** | **Week 2 Demo: Live Notification -> Warning Screen** | "Week 2 Demo: Testing a live phishing text against our warning screen." |

---

## Week 3 (Days 15–21): Family Emergency Helper & Hidden Admin Settings
| Day | Dev Milestone (Evening Slice) | Instagram Reel Hook / Angle |
|---|---|---|
| **Day 15** | **`SettingsStore` (Retention Period, Dog Name, Reminder Time)** | "Letting families choose how long scam analytics stay on the phone." |
| **Day 16** | **`AdminGate` (5-Second Long Press on Logo)** | "Hiding advanced settings behind a 5-second hold (and the scammer-coaching risk)." |
| **Day 17** | **`FamilyEmergencyHelper` (`ACTION_DIAL` — No `CALL_PHONE`)** | "Calling family in 1 tap without asking Android for dangerous call permissions." |
| **Day 18** | **WhatsApp / LINE / SMS Share Intents** | "Sharing a scam warning to LINE or WhatsApp without leaking private messages by default." |
| **Day 19** | **"Family Number Not Set" Safe Fallback** | "Never crash when a user skips setup: designing friendly empty states." |
| **Day 20** | **Analytics Retention Pruning (Auto-Clean Old Hashes)** | "Keeping storage tiny by automatically pruning expired scam hashes." |
| **Day 21** | **Week 3 Demo: Alert -> Call / Message Family Flow** | "Week 3 Demo: From suspicious text to calling family in two taps." |

---

## Week 4 (Days 22–28): Elder Screen 2 & The Shiba Guard Dog
| Day | Dev Milestone (Evening Slice) | Instagram Reel Hook / Angle |
|---|---|---|
| **Day 22** | **Shiba Mascot Assets & States (Calm, Alert, Anxious)** | "Why our anti-scam app is guarded by a Shiba Inu instead of scary red shields." |
| **Day 23** | **Elder Main Screen (Glanceable Protection Status)** | "One glance to know you're safe: building the senior-friendly home screen." |
| **Day 24** | **Elder Screen 2 (Today's Unshared Card Pile)** | "A clean card pile for today's alerts—stored in RAM, wiped at midnight." |
| **Day 25** | **"I Understand" Dismissal vs Persistent `DailyStats`** | "Dismissing a warning deletes the text, never the daily scam count." |
| **Day 26** | **Empty States, Naming the Dog & Midnight Rollover UI** | "Small UX details that make an elder feel calm, not confused." |
| **Day 27** | **Senior Accessibility Pass (Font Scale, Contrast, Tap Targets)** | "Testing our UI at 200% font size—what broke and how I fixed it." |
| **Day 28** | **Week 4 Reveal: Full Shiba & Elder UI Walkthrough** | "Week 4 Reveal: Meet the Shiba protecting my family's messages." |

---

## Week 5 (Days 29–35): 7 PM Check-In, Silence Monitor & Home Widget
| Day | Dev Milestone (Evening Slice) | Instagram Reel Hook / Angle |
|---|---|---|
| **Day 29** | **`ReminderScheduler` (Inexact `AlarmManager`)** | "Scheduling a daily 7 PM safety check without draining battery or needing boot permissions." |
| **Day 30** | **7 PM Reminder Copy (0 Scams vs X Detected vs OFF)** | "Why our app never sends a false 'all clear' when protection was turned off." |
| **Day 31** | **`ProtectionStatus` & `onListenerDisconnected` Rebind** | "How Android silently kills notification listeners—and how we detect it." |
| **Day 32** | **`SilenceMonitor` (Detecting Silent Apps Without `<queries>`)** | "Knowing when WhatsApp goes suspiciously quiet without spying on installed apps." |
| **Day 33** | **Per-App Nudge & Uninstalled App Fallback** | "Handling uninstalled apps gracefully without crashing Settings intents." |
| **Day 34** | **Home Screen Widget (`ScamGuardWidgetProvider`)** | "Putting a calm (or anxious!) Shiba watch-dog right on the home screen." |
| **Day 35** | **Pin-Widget Flow (`requestPinAppWidget`) & Week 5 Demo** | "Week 5 Demo: One-tap home screen watchdog widget + 7 PM daily report." |

---

## Week 6 (Days 36–42): Setup Flow, Real Detection Engine & Closed Test Launch
| Day | Dev Milestone (Evening Slice) | Instagram Reel Hook / Angle |
|---|---|---|
| **Day 36** | **Mandatory Setup (Notification Access + `POST_NOTIFICATIONS`)** | "Why granting only 1 of 2 permissions still means Protection is OFF." |
| **Day 37** | **Extras Setup Checklist (Family, Apps, Battery, Dog, Widget)** | "Turning a complex security setup into a simple 5-step checklist." |
| **Day 38** | **OEM Battery/Autostart Deep Links + Closed-Test Signups Open** | "Fighting Xiaomi & Samsung battery killers (+ inviting our first 12 beta testers!)." |
| **Day 39** | **Swapping `:engine-stub` for Real Classification Rules** | "Replacing the stub engine with real scam detection—zero changes to the app!" |
| **Day 40** | **Scam Corpus Testing (`SAFE` vs `SUSPICIOUS` vs `DANGEROUS`)** | "Throwing 50 real-world phishing & bank scam texts at our engine." |
| **Day 41** | **Android 14/15/16 Redacted Notifications & OEM Edge Cases** | "Why Android 15 hides OTPs from apps—and how our app respects it." |
| **Day 42** | **Week 6 Demo: Fresh Install -> Setup -> Real Scam Caught** | "Week 6 Demo: Full first-time setup to catching a real scam in 60 seconds." |

---

## Week 7–8 (Days 43–50): Hardening, Play Store Prep & Day 50 Launch
| Day | Dev Milestone (Evening Slice) | Instagram Reel Hook / Angle |
|---|---|---|
| **Day 43** | **Production Package Rename (`applicationId`) & Constant Audit** | "The one rename you MUST do before uploading to Google Play (it's permanent!)." |
| **Day 44** | **Release Build & Zero-`INTERNET` Manifest Audit** | "Proving to users our release APK has literally zero internet permission." |
| **Day 45** | **`allowBackup="false"` & Cloud Extraction Audit** | "Making sure Android Auto Backup never uploads sensitive data." |
| **Day 46** | **Play Store Listing, Screenshots & Data Safety Form** | "Filling out Google Play's Data Safety form when you collect 0 bytes of user data." |
| **Day 47** | **Upload Closed-Testing Release & Onboard 12+ Testers** | "Submitting to Google Play Closed Testing—starting the 14-day tester clock." |
| **Day 48** | **Beta Tester Bug Bash (Part 1: Real Device Fixes)** | "Bugs real families found on Day 1 of testing that I completely missed." |
| **Day 49** | **Final Release Candidate (`targetSdk` Check & Smoke Suite)** | "Polishing the final release build after real-world testing." |
| **Day 50** | **Day 50 Finale: Production App Showcase & Launch!** | "Day 50/50: From an empty Android project to a zero-internet scam guard for elders." |
