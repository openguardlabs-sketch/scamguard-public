# Planned Settings Features

## AlertStore RAM Budget (%)
- **What:** Option in Advanced Settings to configure the percentage of app heap (`Runtime.getRuntime().maxMemory()`) allocated to `AlertStore` in-RAM cards (current default: 2%, to be tuned during beta testing).
- **Privacy:** Caps volatile RAM growth without persisting any message text.
- **Target Box:** `settings/` + `alertstore/` (wired via `ScamGuardApplication.kt` in Step 8).
