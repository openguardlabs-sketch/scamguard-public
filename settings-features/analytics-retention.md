# Planned Settings Features

## Analytics Retention Period
- **What:** Option in Settings to configure how long persistent analytics records (message hash, timestamp, and scam kind/verdict) are kept on disk before pruning.
- **Privacy:** Never stores raw message text or sender names.
- **Target Box:** `settings/` + `stats/` (when analytics storage is wired).
