<div align="center">

<img src="docs/assets/banner.png" alt="VictorTaskbar — Part of the Victorious Framework fleet" width="1280" />

# VictorTaskbar

**A desktop-style taskbar for Android**

Works on its own; fleet integration (droidcommand-AI) is optional

<p>
  <a href="https://github.com/Victorious93/victortaskbar/releases/tag/v0.1.0-debug"><img src="https://img.shields.io/github/v/release/Victorious93/victortaskbar?include_prereleases&style=flat-square&label=Release&labelColor=0B0F1A&color=00E5FF" alt="Latest release" /></a>
  <a href="LICENSE"><img src="https://img.shields.io/badge/License-All_rights_reserved-FF2BD6?style=flat-square&labelColor=0B0F1A" alt="License" /></a>
  <a href="https://github.com/Victorious93/victortaskbar/actions/workflows/android.yml"><img src="https://img.shields.io/github/actions/workflow/status/Victorious93/victortaskbar/android.yml?style=flat-square&label=CI&labelColor=0B0F1A&color=00E5FF" alt="CI" /></a>
  <a href="https://victorious-framework.pages.dev"><img src="https://img.shields.io/badge/Fleet-Victorious_Framework-FF2BD6?style=flat-square&labelColor=0B0F1A" alt="Victorious Framework fleet" /></a>
</p>

</div>

## Features

- Compact edge handle by default: tap to expand the bottom dock, long-press for Victor Assistant. The collapsed window is 48dp wide/high and does not take keyboard focus; expanded dock auto-collapses after eight seconds without touching it or after app launch. Optional keep-expanded mode and left/right edge setting.
- Integrated **Victor Assistant** (`AI` in the dock/start menu) opens DroidCommand-AI's existing local assistant panel. No screen capture, prompt, app list or new permissions; no second AI backend. Missing/incompatible DroidCommand-AI shows a clear message.
- When VictorLaunch is installed, Home opens its existing HomeActivity and collapses the dock. Existing pinned read-only theme sharing remains; each app works independently. Automatic Home visibility coordination is still planned.
- Start menu with app search; pin and unpin apps (stored in DataStore)
- Recent apps via UsageStatsManager (optional usage-access permission)
- Tray: clock and battery indicator
- Headset indicator in the tray: shows 🎧 when a wired, USB or Bluetooth headset is connected (🎧 mic when it has a microphone); tap it for the system volume and output panel. No extra permission.
- Push-to-talk: tap 🎙 in the tray and say "open Spotify" or what to search for. Uses the headset mic when one is connected. Optional microphone permission with its own consent screen; listens only while its window is open.
- When a headset connects (optional, off by default): open the start menu or a chosen app.
- Consent screens for overlay and usage access before those permissions are requested
- Read-only FleetThemeClient for VictorLaunch's shared theme, with a built-in neon fallback
- Kotlin + Jetpack Compose, package `com.victorious.taskbar` (minSdk 24, compileSdk/targetSdk 36)

Status: MVP scaffold (v0.1.0). Planned work is in [ROADMAP.md](ROADMAP.md) and is not in this build: freeform and split-screen windowing, quick toggles, notification icons, optional Shizuku, and an accessibility service only if it is strictly needed. No accessibility service is used in this build.

## Screenshots

No screenshots of the running app are in the repo yet.

## Install / download

This is a **debug pre-release**, not finished software. Install only if you understand the risk.

There is no stable GitHub Release yet. GitHub's `/releases/latest` link does not resolve, because the only published release is marked as a pre-release.

- Pre-release: [v0.1.0-debug](https://github.com/Victorious93/victortaskbar/releases/tag/v0.1.0-debug)
- APK: [app-debug.apk](https://github.com/Victorious93/victortaskbar/releases/download/v0.1.0-debug/app-debug.apk) from tag `v0.1.0-debug` (`arm64-v8a` and `armeabi-v7a`, about 11.8 MB)

## Build from source

Requires JDK 17+ and the Android SDK (platform 36). Gradle wrapper 8.14.3, AGP 8.13.2.

```
./gradlew assembleDebug
# APK: app/build/outputs/apk/debug/app-debug.apk
```

CI (`.github/workflows/android.yml`) builds the debug APK on every push and pull request and uploads it as the `victortaskbar-debug-apk` artifact.

Debug builds use this repo's fixed debug keystore (`app/debug.keystore`) so every local or CI debug build has the same signature and can install over the previous one. This is a debug key only. Release keys are never committed.

## Optional root module

Rooted? An **optional** Magisk / KernelSU / APatch module installs VictorTaskbar as a privileged system app, so recent apps work without the manual usage-access toggle. It grants one privileged permission (`PACKAGE_USAGE_STATS`). You do not need it: the app works the same without root. CI builds it as the `victortaskbar-root-module` artifact. It has not been tested on a device yet; back up first. Details: [module/README.md](module/README.md).

## Manual

How-to: [MANUAL.md](MANUAL.md)

## Victorious fleet

VictorTaskbar is part of the [Victorious Framework](https://victorious-framework.pages.dev), a family of Android and PC tools by Victorious. **It works standalone; fleet integrations are optional.** Related: [droidcommand-AI](https://github.com/Victorious93/droidcommand-AI), [victorlaunch](https://github.com/Victorious93/victorlaunch), [fleet-fdroid](https://github.com/Victorious93/fleet-fdroid). The roster is in [victorious-fleet](https://github.com/Victorious93/victorious-fleet) and live status is in [fleet-manifest](https://github.com/Victorious93/fleet-manifest).

Official logo files (unchanged): [assets/logo/victortaskbar-logo.png](assets/logo/victortaskbar-logo.png) and the ring-only icon at [assets/logo/victortaskbar-icon-ring.png](assets/logo/victortaskbar-icon-ring.png).

### Fleet theme (VictorLaunch)

VictorTaskbar is a **read-only** client of VictorLaunch's fleet theme (spec: victorlaunch `docs/specs/FLEET_THEME.md`). On start it queries `content://com.victorious.launch.theme/current`, observes changes, and applies `palette.*` live to the app and the overlay. It never writes to the provider. If the provider is missing, the signer pin fails, `schemaVersion` is not 1, or the data is bad, it falls back to the built-in neon theme. VictorLaunch currently includes the VictorTaskbar debug pin; an absent, incompatible or differently signed provider falls back to the built-in theme. Physical-device verification remains pending. Details and the debug certificate fingerprint are in [MANUAL.md](MANUAL.md).


## Contributing

Issues and pull requests are welcome. Please describe what you changed and why, and keep documentation accurate to the code — do not invent features, builds, or test results.

## License

All rights reserved, Victorious. See [LICENSE](LICENSE).

## Security checks

`.github/workflows/security-scan.yml` scans for committed secrets (gitleaks, full git history) and known-vulnerable dependencies (osv-scanner, plus direct Gradle dependencies) on every pull request, on pushes to `main` and weekly. It is report-only: findings show as warnings and in the run summary, with secret values redacted, and never block a merge.
