# Architecture — VictorTaskbar

Victorious Framework · written 2026-12-12 from the code at 51f3d63. Labels: [Certain] read in the code, [Likely] strong inference, [Guessing] assumption.

## 1. Shape

[Certain] One module, `:app`: 11 Kotlin sources, 2 unit-test files (install info, fleet theme).

```
MainActivity ── consent screens (overlay, usage access) ──▶ starts TaskbarService
TaskbarService (foreground, specialUse) ── WindowManager overlay ──▶ TaskbarUi (Compose)
    ├─ AppRepository: launchable apps (QUERY_ALL_PACKAGES), recents (UsageStatsManager)
    ├─ PinnedAppsStore: DataStore
    ├─ FleetThemeClient: VictorLaunch provider, neon fallback
    └─ audio/HeadsetMonitor: AudioDeviceCallback (no permission) ──▶ tray headset indicator
```

## 2. Surfaces

[Certain] from `app/src/main/AndroidManifest.xml`:
- `MainActivity` (launcher) and `FleetThemeChangedReceiver` (exported; only refreshes the theme) are the exported components.
- `TaskbarService` is a `specialUse` foreground service, not exported.
- Permissions: `SYSTEM_ALERT_WINDOW`, `FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_SPECIAL_USE`, `POST_NOTIFICATIONS`, `PACKAGE_USAGE_STATS`, `QUERY_ALL_PACKAGES`, `RECORD_AUDIO` (push-to-talk, runtime, optional), `MODIFY_AUDIO_SETTINGS` (mic routing). No network permission.
- The root module installs the app as a priv-app with a privapp-permissions file for `PACKAGE_USAGE_STATS`.

## 2a. Headset

[Certain] `audio/HeadsetMonitor` registers an `AudioDeviceCallback` while the service runs and turns the device list into a `HeadsetState` through the pure `HeadsetClassifier` (unit-tested). The first callback sets the baseline and emits no connect event. Tapping the tray icon opens `Settings.Panel.ACTION_VOLUME` (API 29+). [Likely] Bluetooth mic detection relies on the SCO input device being listed while HFP is connected; not tested on a device.

## 3. Fleet

[Certain] VictorLaunch already lists `com.victorious.taskbar` with a certificate in `core/.../theme/FleetThemeConsumers.kt` and in its fleet dashboard. [Guessing] that certificate matches this repo's `app/debug.keystore`; not checked.

## 4. Known gaps

1. **[Certain] Phases 2 to 4 are stubs** (`stubs/FutureFeatures.kt`).
2. **[Certain] SDK levels differ from most of the fleet** (minSdk 24 and target 36 here; most fleet apps use 26 and 35).
3. **[Certain] Only a debug pre-release (`v0.1.0-debug`)** exists. License is all rights reserved.
4. **[Certain] Root module not flash-tested** on a device.
