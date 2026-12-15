# Edge Case: RAM Cleared on Device Power-Off / Process Kill

## Scenario
- Raw suspected message text lives in RAM only (until shared with family or auto-deleted at `00:00`).
- If the phone switches off, reboots, or the OS kills the app process, RAM is wiped immediately.

## What Survives on Disk
- Daily detection count (`DailyStats`).
- Deduplication / analytics records (message hash, timestamp, scam kind).

## Decisions So Far (Dec 15, 2026)
- `AlertStore` remains purely volatile (RAM-only, empty on restart).
- Post-kill / fallback cards remain dismissible and show friendly Shiba copy (e.g., *"Sorry, Shiba lost it..."*) while metadata (`DailyStats`, hashes/timestamps/verdict) remains tracked in `stats/`.

## Questions Still Open
1. **Elder UI Card Pile:** Exact layout when `DailyStats > 0` after a process kill (1 summary notice vs. metadata-derived placeholder cards).
2. **Notification tap after process kill:** If the user taps a heads-up notification after the process was killed, `ScamWarningActivity` / `FamilyEmergencyHelper` must fall back cleanly to a metadata-only summary without crashing.
3. **7 PM Daily Reminder:** `DailyStats` still preserves the count, so the reminder remains accurate.
