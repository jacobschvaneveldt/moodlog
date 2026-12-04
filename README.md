# MoodLog

A native Android mood tracker (Kotlin + Jetpack Compose).

## Features
- **Log**: rate your mood 1 to 10 (slider or tap a number), add notes and tags, backdate entries.
- **History**: entries grouped by day with daily averages, search notes and tags, tap to edit, delete.
- **Insights** (7D / 30D / 90D / 1Y / All):
  - Summary tiles: average, entries, median, range, change vs previous period, volatility, current and longest streak
  - Mood over time: daily averages plus a 7-day rolling average
  - Mood calendar: each day colored by its average mood
  - Rating distribution, average by weekday, average by time of day
  - Tag impact: which tags go with better or worse moods
- **Settings**: JSON backup and restore, CSV export, sample data to preview the charts.

## Data and sync
Entries are stored on the device with Room. The schema is sync-ready (UUID ids, `updatedAt`,
soft-delete tombstones, a `dirty` flag), and `sync/SyncProvider.kt` is the seam for plugging in
a cloud backend (Firebase, Supabase, Google Drive app data, ...).

## Building
Requires JDK 17+ and the Android SDK (platform 35).

    ./gradlew assembleDebug        # Windows: gradlew.bat assembleDebug

The APK lands in `app/build/outputs/apk/debug/app-debug.apk`. Or open the folder in Android Studio and press Run.
Pushing to GitHub also builds the APK via `.github/workflows/build.yml`.

## In-app updates
CI publishes every build on `main` to the `latest` release with `versionCode=<run number>` in its notes.
The app checks that release when it opens (and from Settings > Check for updates), downloads the APK
and opens the Android installer. For updates to install over the old app, every build must be signed
with the same key: add a long `SIGNING_PASSWORD` repository secret, then run the "Create signing key (run once)"
workflow, which commits a keystore encrypted with that password to `signing/`. The repo must be public, since the
app reads releases without a token.
