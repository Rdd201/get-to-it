# Get to It / 该做正事了

An offline-first Android app for turning intention into one small, immediate
next step. Get to It keeps one action in focus, sends best-effort interval
reminders, and asks for one sentence of reflection after completion.

一个离线优先的 Android 执行力 App：每次只聚焦一个可以立即开始的微行动，
用间隔提醒把你拉回正事，并在完成后用一句话留下复盘。

<p align="center">
  <img src="docs/images/onboarding.png" width="30%" alt="Get to It onboarding" />
  <img src="docs/images/home.png" width="30%" alt="Get to It home screen" />
</p>

## Features

- One focused action with an optional 2, 5, or 10-minute time box.
- Configurable 15/30/60-minute reminders inside a daily active window.
- Notification actions for completion, a 10-minute defer, and opening the app.
- One-off, daily, selected-weekday, and monthly actions.
- Calendar-aware recurring actions with complete missed-date backfill.
- Required one-sentence reflection before an action is recorded as complete.
- Today count, current streak, and a rolling seven-day completion strip.
- Editable local journal with individual deletion, full reset, and PDF export.
- English-primary and Chinese-secondary UI labels.
- Room + DataStore persistence, WorkManager reminders, and Android system backup.
- Material 3 light/dark themes with no account or network dependency.

## Screenshots

The screenshots above are generated from an empty demo profile and contain no
personal user data.

## Requirements

- Android 8.0 (API 26) or newer.
- Android SDK 37 for building.
- JDK 17.
- Android Studio or the included Gradle wrapper.

## Build

On Windows:

```powershell
.\gradlew.bat assembleDebug
```

On macOS or Linux:

```bash
./gradlew assembleDebug
```

The debug APK is written to:

```text
app/build/outputs/apk/debug/app-debug.apk
```

## Test

Run the JVM unit tests:

```powershell
.\gradlew.bat testDebugUnitTest
```

With an emulator or device connected, run the Room and PDF instrumentation
tests:

```powershell
.\gradlew.bat connectedDebugAndroidTest
```

The current test suite covers recurrence expansion, weekday/monthly rules,
streak calculation, reminder-window scheduling, database queue ordering,
required reflections, history snapshots, and PDF generation.

## Architecture

```text
app/
├── data/          Room entities, DAO, repository, DataStore preferences
├── domain/        Recurrence, streak, and reminder scheduling rules
├── notifications/ WorkManager worker, notification actions, scheduler
└── ui/            Compose screens, dialogs, PDF export, theme
```

- **Compose** renders the onboarding, single-page action queue, journal,
  settings, and recurring-action manager.
- **Room** stores rules, pending occurrences, and completed-action snapshots.
- **DataStore** stores reminder settings and onboarding state.
- **WorkManager** schedules best-effort reminders without exact-alarm access.
- **Android PDF APIs** generate shareable reports without storage permission.

## Privacy

- No account, analytics, telemetry, ads, or network permission.
- Actions and reflections remain in the local Room database.
- Android system backup is enabled so data can be restored during device setup.
- Generated PDFs live temporarily in the app cache and are shared explicitly by
  the user through Android's share sheet.

## Known limitations

- Reminders are best-effort and may be delayed by Android battery management.
  Exact-alarm permission is intentionally not requested.
- This repository currently uses the development application ID
  `com.example.myapplication`. Rename it and create a release signing
  configuration before publishing to an app store.
- There is no cloud sync, account system, home-screen widget, or custom
  cross-midnight reminder window yet.

## Contributing

Issues and pull requests are welcome. Keep changes small, add tests for
behavioral changes, and run both unit and instrumentation tests before opening
a pull request.

## License

Released under the [MIT License](LICENSE).
