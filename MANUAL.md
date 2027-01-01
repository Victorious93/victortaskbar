# VictorTaskbar — Manual

## Install
1. Get the APK: download the `victortaskbar-debug-apk` artifact from the latest GitHub Actions run,
   or build it with `./gradlew assembleDebug`.
2. Install it: `adb install -r app-debug.apk`, or copy it to the phone and open it
   (allow "Install unknown apps" for your file manager if asked).

## First run
1. Open **VictorTaskbar**.
2. **Display over other apps** — read the explanation, tap **Open overlay settings**, enable
   VictorTaskbar, then go back.
3. **Usage access** (optional) — tap **Open usage access settings**, enable VictorTaskbar, go back.
   Without it the taskbar shows pinned apps only.
4. Tap **Start taskbar**. Allow notifications if asked (Android 13+). A 48dp handle appears at the selected screen edge by default.

## Use
- **Edge handle** — tap to expand the dock; long-press to open Victor Assistant. Tap ⌄ to collapse. Compact mode hides the dock after eight seconds without touching it or after an app launch. Only the small handle stays visible. Choose left/right edge or Keep dock expanded in settings.
- **AI** — open DroidCommand-AI's local Victor Assistant panel, without sending a prompt or screen context. Choose a question there yourself. If DroidCommand-AI is missing or incompatible, the taskbar shows a message and works independently.
- **VictorLaunch Home (⌂)** — appears if the HomeActivity is installed. Opens the launcher and collapses the dock. It does not switch the default launcher. Automatic overlay suppression whenever the launcher is foreground is planned, not yet implemented.
- **◎ button** — opens/closes the start menu. Type to search apps; tap an app to launch it.
- **Pin/Unpin** — in the start menu, tap Pin/Unpin (or long-press an app). Pinned apps appear left
  on the bar, then a divider, then recent apps.
- **Tray** — battery percentage (⚡ when charging) and the clock, on the right.
- **Headset** — when a wired, USB or Bluetooth headset is connected, 🎧 appears left of the battery (🎧 mic, in magenta, when the headset has a microphone). Tap it to open Android's volume and output panel (Android 10+) or the volume slider (older Android). [Likely] A Bluetooth headset shows "mic" only while its call profile (HFP) is connected; music-only Bluetooth earbuds show 🎧 alone.
- **Push-to-talk (🎙)** — tap it, then speak. "Open Spotify", "launch camera" or "go to YouTube Music" opens the best-matching app. Anything else (or "search for notes") opens the start menu filtered by what you said. The first time, a consent screen explains the microphone use before Android asks. It listens only while that small window is open and uses the headset mic when one is connected: Android 12+ through the communication-device route, older Android through Bluetooth SCO; a wired headset mic is already the default input. [Likely] Speech is turned into text by the phone's speech recognizer (often Google), which may need a network connection. [Guessing] Some Bluetooth headsets need a moment to open the mic, so the app waits 0.7 s before listening on Bluetooth.
- **When a headset connects** — in VictorTaskbar settings, pick Do nothing (default), Open the start menu, or Open an app. It runs only while the taskbar is running, and a headset already plugged in when the taskbar starts does not count. [Likely] Opening an app from the background works because the taskbar holds the overlay permission, which Android exempts from its background-launch limits.
- **Settings** — "VictorTaskbar settings" at the bottom of the start menu reopens the app.
- **Stop** — open the app and tap **Stop**, tap Stop taskbar in its notification, or revoke the overlay permission.

## Troubleshooting
- Bar doesn't appear: check the overlay permission is on, then tap Start again.
- No recent apps: grant usage access; some apps only show after you use them.
- Aggressive battery savers (some OEMs) may kill the service — exempt VictorTaskbar from battery optimisation.

## Fleet theme (VictorLaunch)

VictorTaskbar is a **read-only** client of VictorLaunch's fleet theme (spec: victorlaunch `docs/specs/FLEET_THEME.md`).

- On start it queries `content://com.victorious.launch.theme/current`, registers a `ContentObserver`, and listens for the explicit broadcast `com.victorious.launch.action.FLEET_THEME_CHANGED` (exported receiver; extras are ignored, it only triggers a re-query).
- Before querying it verifies that the authority resolves to package `com.victorious.launch` **and** that the signer SHA-256 matches the pinned VictorLaunch cert (not just a signature permission).
- `schemaVersion != 1`, a `SecurityException`, a failed pin, or bad data → built-in neon theme. The app never writes to the provider.
- `palette.*` applies live to both the app and the overlay taskbar.
- **Pin status:** VictorLaunch main includes the VictorTaskbar debug pin. A missing/mismatched provider still falls back; real-device verification pending. VictorTaskbar debug cert SHA-256: `4F:58:A5:C5:75:93:5E:10:3B:1F:73:C0:7A:D2:E0:0A:FF:64:57:76:27:71:1B:77:96:79:37:D5:FC:3B:C2:92`.

## Optional root module (Magisk / KernelSU / APatch)

**Optional, for rooted devices only, untested on a real device.** VictorTaskbar works fully without it.

The module `victortaskbar_priv` installs the same debug APK systemlessly as a privileged system app
(`/system/priv-app/VictorTaskbar`) and allowlists one privileged permission,
`android.permission.PACKAGE_USAGE_STATS`, so *recent apps* works without turning on Usage access by hand.

1. **Back up first.** System modules can bootloop a device.
2. Get `victortaskbar-root-module-<version>.zip` from the `victortaskbar-root-module` CI artifact,
   or build it: `scripts/build-module.sh`.
3. Install it: Magisk → Modules → *Install from storage*; KernelSU → Module → *Install*;
   APatch → APModule → *Install*. Reboot.
4. Open VictorTaskbar. The main screen shows `Install: Privileged system app (root module)` and
   usage access shows ✓ Granted. The consent screens are unchanged; the overlay permission is
   still asked for the normal way.

Uninstall: remove the module in the manager and reboot. Bootloop recovery (safe mode, removing
`/data/adb/modules/victortaskbar_priv`) and the reason for each permission are in
[module/README.md](module/README.md).
