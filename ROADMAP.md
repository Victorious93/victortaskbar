# Roadmap

## Next up (2026-12-12)
1. Prioritize compact edge dock and safe Fleet assistant/Home handoff; verify in real phone/keyboard workflows. Freeform and split-screen remain subsequent work.
2. Fleet theme: VictorLaunch already pins this package; verify the theme on a device.
3. Root module flash test on Magisk, KernelSU and APatch.

See ARCHITECTURE.md for the current shape. Victorious Framework.

## Phase 1 — MVP (this scaffold)
- [x] Foreground service drawing a bottom overlay taskbar
- [x] Consent screens for overlay and usage access
- [x] Start menu with app search
- [x] Pinned apps (DataStore), pin/unpin from start menu
- [x] Recent apps via UsageStatsManager
- [x] Tray: clock + battery
- [x] CI building a debug APK

## Headset (2026-12-17)
- [x] Tray headset indicator (wired / USB / Bluetooth, mic or not), tap for the volume and output panel
- [x] Push-to-talk mic button: voice "open <app>" and start-menu search through the headset mic
- [x] Optional action when a headset connects (open the start menu or an app)
- [ ] Verify on a device with wired, USB-C and Bluetooth headsets

## Phase 2 — Windowing
- [ ] Freeform window launch (`ActivityOptions.setLaunchBounds`) — stub in `stubs/FutureFeatures.kt`
- [ ] Split-screen launch (`FLAG_ACTIVITY_LAUNCH_ADJACENT`)
- [ ] Taskbar position/size/auto-hide: compact 48dp left/right handle and opt-in keep-expanded mode implemented in source (CI and physical acceptance pending); additional expanded dock sizes and reliable keyboard-aware suppression later.

## Phase 3 — Tray
- [ ] Quick toggles (Wi-Fi, Bluetooth, brightness, volume)
- [ ] Notification icons via NotificationListenerService (own consent screen)

## Phase 4 — Power features
- [ ] Optional Shizuku integration for privileged actions
- [ ] Accessibility service only if strictly needed, with its own consent flow

## Optional root module (Magisk / KernelSU / APatch)
- [x] `module/` with priv-app install, minimal privapp-permissions XML (`PACKAGE_USAGE_STATS`), standard Magisk template installer
- [x] `scripts/build-module.sh`, `scripts/check-module-zip.sh`, CI job uploading the zip
- [x] Install-mode line on the main screen; usage access recognised when granted as a priv-app
- [ ] Flash-test on a real device with Magisk, KernelSU and APatch
- [ ] Add `REAL_GET_TASKS` only together with code that uses it (task list / windowing)

## Phase 5 — Release
- [ ] Release signing via CI secrets (never committed)
- [ ] App icon/branding, store listing

## Fleet theme
- [x] Read-only FleetThemeClient (provider query, observer, change broadcast, package+cert pin, neon fallback)
- [x] VictorTaskbar is pinned in VictorLaunch (`FleetThemeConsumers.TASKBAR`)
- [ ] Verify the fleet theme on a device
- [ ] Release-cert pin once release signing exists

## VictorLaunch + Victor Assistant (2026-12-31)
- [ ] VTB-F1: compact window rather than transparent full-width hitbox; user-tapped expansion, 8-second idle collapse, immediate collapse on app launch, configurable edge, nonfocusable except the open menu. Test on gesture/three-button navigation, IME, short screens, portrait/landscape and large font.
- [ ] VTB-F2: open DroidCommand-AI's existing local AssistantPanelActivity with an explicit user action, no extras/prompt, no auto-inference; missing app fallback. Existing app-launch speech controls remain distinct.
- [ ] VTB-F3: optional user-tapped VictorLaunch HomeActivity shortcut, dock collapses; shared theme remains read-only and signer-pinned. No default launcher change or additional permission. Verify both installed/not installed/wrong version.
- [ ] VTB-F4: coordinate Home visibility with VictorLaunch through a minimal read-only, signer-verified freshness-scoped state contract; when the home screen is reliably visible, suppress duplicate overlays, otherwise leave the small handle. No unverified broadcasts, background capture, new accessibility permission or polling private content. Keep VictorLaunch as launcher and Taskbar as overlay. Owner opt-in before sharing pins; do not duplicate assistant state or automatically enable any app capability.
- [ ] VTB-F5: independently evaluate keyboard/fullscreen awareness and optional dock size settings with Android-supported nonprivileged APIs. Do not use hidden APIs, root, forced freeform or broad screen access just to hide the dock.

Reference: user-supplied Farmerbb Taskbar 6.2.2 APK (static inspection only; package classes and hide_taskbar, hide_when_keyboard_shown, position confirmed), and [upstream hide behavior](https://github.com/farmerbb/Taskbar/blob/master/app/src/main/java/com/farmerbb/taskbar/util/U.java). Native implementation only; no third-party APK/code bundled.
