# Agent guidance

Rules for any coding agent (Codex, ChatGPT, Claude, Cursor and others) working in this repo.

## Standing documentation rule

Whenever you add a feature, add new code, or merge a PR that changes behavior in this repo, you MUST:

1. Update this repo's README to mirror the change, so a reader knows what the project does now.
2. Record the change for the Fleet Guide handbook (the offline fleet to-do manual maintained by the Fleet Guide bot), so the handbook stays current.

Shared fleet standard: [victorious-fleet CLAUDE.md](https://github.com/Victorious93/victorious-fleet/blob/main/CLAUDE.md) and [fleet-manifest ROADMAP.md](https://github.com/Victorious93/fleet-manifest/blob/main/ROADMAP.md).

## Open tasks

Concrete work an agent can pick up. Re-check the default branch, open pull requests, and these sources before starting, because another agent may already be on the item.

- Verify on a device with wired, USB-C and Bluetooth headsets (from `ROADMAP.md`)
- Freeform window launch (`ActivityOptions.setLaunchBounds`) — stub in `stubs/FutureFeatures.kt` (from `ROADMAP.md`)
- Split-screen launch (`FLAG_ACTIVITY_LAUNCH_ADJACENT`) (from `ROADMAP.md`)
- Compact edge-handle dock, assistant and VictorLaunch handoff: implemented in source, CI plus physical acceptance pending. Follow VTB-F1–F5 for coordinated Home visibility and nonprivileged keyboard/fullscreen awareness.
- Quick toggles (Wi-Fi, Bluetooth, brightness, volume) (from `ROADMAP.md`)

## Fleet rules for coding agents

- Attribute every file, commit, pull request, issue, and release note to Victorious <Victorious93@users.noreply.github.com>. Do not put a personal name in any repository file or public artifact.
- Use the dark neon theme: background `#0B0F1A`, cyan `#00E5FF`, magenta `#FF2BD6`. Do not use white backgrounds. Keep user-facing text in English.
- Work on a branch and open a pull request. Squash-merge only when every CI check is green and the pull request is mergeable, not a draft, and has no conflicts. If the repository has no CI checks, a docs-only pull request may merge.
- Whenever a feature is added, new code is added, or a pull request is merged, update this repo's README to mirror the change, and record the change for the Fleet Guide handbook.
- Keep fleet apps standalone. Cross-app integration stays optional.
- Never commit secrets.

## Report-back format

- What changed
- Files touched
- Pull request link
- CI result actually observed
- Merged, or still open and why
- What was tested, and what was not tested
- Claims labeled [Certain], [Likely], or [Guessing]

## Fleet Guide handoff — 2026-12-31
VictorTaskbar defaults to a small edge handle rather than a persistent full-width bar. Tap to expand; hold for Victor Assistant; collapse or choose a left/right edge and optional keep-expanded mode in settings. If installed, VictorLaunch Home opens through an explicit user-tapped handoff and collapses the overlay; theme sharing remains read-only. DroidCommand owns the assistant, no prompt or screen data is transferred. Automatic launcher visibility and real device tests remain open. Five focused JVM policy tests passed; Android CI pending.
