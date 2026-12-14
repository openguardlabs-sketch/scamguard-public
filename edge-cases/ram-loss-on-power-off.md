# Edge Case: RAM Cleared on Device Power-Off / Process Kill

## Scenario
- Raw suspected message text lives in RAM only (until shared with family or auto-deleted at `00:00`).
- If the phone switches off, reboots, or the OS kills the app process, RAM is wiped immediately.

## What Survives on Disk
- Daily detection count (`DailyStats`).
- Deduplication / analytics records (message hash, timestamp, scam kind).

## Questions to Solve Later
1. **Elder UI / `AlertStore`:** If `DailyStats > 0` for today or a warning notification was already shown, but RAM was wiped on reboot/process kill, should the app show a metadata-only fallback card (e.g., app name + timestamp + scam level, without message text) or show nothing in the pile?
2. **Notification tap after process kill:** If the user taps a heads-up notification after the process was killed, `ScamWarningActivity` / `FamilyEmergencyHelper` must fall back cleanly to a metadata-only summary without crashing.
3. **7 PM Daily Reminder:** `DailyStats` still preserves the count, so the reminder remains accurate.
