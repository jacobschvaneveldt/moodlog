# MoodLog: notes for working on this app

Single user (the owner), on a Samsung Galaxy S25 Ultra.

## Design rules
- Pure black AMOLED theme (`Palette` in `ui/theme/Theme.kt`), clean and minimal.
- No emojis anywhere. Don't add them back.
- UI copy is extremely brief and concise. No tutorial or explanatory language
  ("Pick emotion", not "Scroll to turn the wheel and tap..."). No "(optional)" labels.
- Speed matters: CI ships the R8-optimized release build; keep drawing code allocation-free per frame.

## Shipping
Push to `main` and CI publishes the `latest` release; the app offers it as an in-app update.
Test risky changes on a branch first (CI builds every branch, releases only `main`).
