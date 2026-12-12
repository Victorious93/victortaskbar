# CLAUDE.md — VictorTaskbar

Victorious Framework fleet app. Read this first, then [ARCHITECTURE.md](ARCHITECTURE.md) and [ROADMAP.md](ROADMAP.md). Next build item: Phase 2, freeform window launch.

## What it is

A desktop-style taskbar drawn over other apps by a foreground service (`com.victorious.taskbar`, v0.1.0, minSdk 24, compile and target 36). Start menu with search, pinned apps, recent apps from usage stats, clock and battery tray. MVP scaffold; windowing, quick toggles and notification icons are not built.

## Build and test

```bash
./gradlew assembleDebug testDebugUnitTest lintDebug
scripts/build-module.sh && scripts/check-module-zip.sh build/module/victortaskbar-root-module-*.zip
```

CI (`.github/workflows/android.yml`) runs all of these and uploads the APK and root-module zip. Debug builds sign with the committed `app/debug.keystore`. A published release pings fleet-fdroid.

## Where things live

`app/src/main/java/com/victorious/taskbar/`: `service/TaskbarService.kt` (overlay), `ui/TaskbarUi.kt`, `data/` (pinned apps in DataStore, app repository), `Permissions.kt` and `InstallMode.kt` (consent and priv-app detection), `theme/` (VictorLaunch fleet theme client), `stubs/FutureFeatures.kt` (placeholders for later phases). `module/` is the optional Magisk / KernelSU / APatch priv-app module.

## Rules for working here

- Every special permission (overlay, usage access, later notification access or accessibility) gets its own consent screen before it is requested.
- No accessibility service unless strictly needed, and then with its own consent flow (ROADMAP Phase 4).
- Add a privileged permission to `module/` only together with code that uses it.
- Keep ROADMAP.md checkboxes in step with the code. Keep docs true to the code; label claims [Certain], [Likely] or [Guessing].
- Open draft PRs. No releases unless the owner asks.

---
Victorious Framework · written 2026-12-12 from the code at 51f3d63
