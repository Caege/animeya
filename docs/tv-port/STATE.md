# TV Port — State Ledger

> **Every agent updates this file before ending a session.** Append to the handoff log; keep the snapshot and tables current.

## Snapshot

- **Updated:** 2026-12-24
- **Branch:** `tv-port` (branched from `animiru-new-main` @ `1f93e2085`)
- **HEAD:** `50f5dc54e` — `tv: C0 baseline docs and AGP 9.4.1 pin` (plus C0-close doc update)
- **Current checkpoint:** **C0 complete** — next is C1
- **Next checkpoint:** C1 — TV app shell

## Checkpoint log

| CP | Status | Commit | Evidence | Notes |
|---|---|---|---|---|
| C0 | done | `50f5dc54e` | `:app:assembleDebug` BUILD SUCCESSFUL (42s, AGP 9.4.1); x86_64 debug APK installed on `Medium_Phone` (emulator-5554); pid stable 18829; `topResumedActivity` = `MainActivity`; no app FATAL in logcat | docs + AGP pin |
| C1 | not started | | | next |
| C2 | not started | | | |
| C3 | not started | | | |
| C4 | not started | | | |
| C5 | not started | | | |
| C6 | not started | | | |
| C7 | not started | | | |

## C0 checklist

- [x] Docs scaffolded (`README.md`, `checkpoints.md`, `STATE.md`)
- [x] AGP pinned to `9.4.1` in `gradle/libs.versions.toml`
- [x] Create/switch to `tv-port` branch and commit baseline (`50f5dc54e`)
- [x] Verify Gradle sync + `.\gradlew.bat :app:assembleDebug` pass with pinned AGP (`BUILD SUCCESSFUL in 42s`, 393 tasks)
- [x] Smoke-launch on `Medium_Phone` AVD to confirm phone baseline intact (`app-x86_64-debug.apk`, pid 18829 stable, `MainActivity` top resumed, no app crashes in logcat)

## Open decisions / questions

- **C1 — flavor vs module:** default recommendation is a `tv` product flavor inside `:app` (`app/src/tv/...`) because ViewModels live in `:app` and a separate `:app-tv` module would require extracting them first. Record the chosen approach and rationale here.
- **C1 — `androidx.tv:tv-material` compatibility** with Compose BOM `2026.12.00` / Kotlin `2.5.0` / Metro DI. Verify at C1 start.
- **C4/C6 — WebView/auth flows** on TV (extensions, Cloudflare, tracker OAuth): inventory in C4, decide workarounds vs graceful degradation in C6.

## Known issues

- Android Studio 2026.1.4 rejects AGP 9.5.3 → pinned to 9.4.1 (see `README.md`). Upstream sync will conflict on `gradle/libs.versions.toml:4`; re-apply `9.4.1`.
- No TV code exists yet. `origin/animiru-tv-main` is stale reference only.
- Plain shells have no `java` on PATH; set `$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"` before running Gradle.
- Debug APKs are ABI-split (no flavors yet): use `app-x86_64-debug.apk` on emulator, `app-arm64-v8a-debug.apk` on device.

## Kickoff prompt for the next agent

```
You are continuing the Animiru → Android TV port in C:\Users\mrcap\StudioProjects\AnimiruTV.
Read docs/tv-port/README.md, docs/tv-port/STATE.md, and docs/tv-port/checkpoints.md first.
C0 is complete. Start C1 — TV app shell. Follow the agent workflow in README.md and
update STATE.md before ending the session.
```

## Handoff log (append-only)

### 2026-12-24 — session 1

- Interviewed repo structure: single-activity Compose app; ViewModels in `:app`; shared non-UI modules reusable; upstream sync active; `origin/animiru-tv-main` stale.
- Confirmed upstream remote = `origin` → `https://github.com/animiruorg/Animiru.git`; pulled `animiru-new-main` to `1f93e2085`.
- Identified Android Studio 2026.1.4 / AGP 9.5.3 mismatch; pinned `android-gradle = "9.4.1"` in `gradle/libs.versions.toml`.
- Authored `docs/tv-port/` (README, checkpoints C0–C7, this ledger).
- **C0 complete** (`50f5dc54e`): created `tv-port` branch, pinned AGP 9.4.1, committed baseline.
  - Verified build: `$env:JAVA_HOME` = Studio JBR, `.\gradlew.bat :app:assembleDebug --console=plain` → **BUILD SUCCESSFUL in 42s**.
  - Verified smoke launch on running `Medium_Phone` emulator (`emulator-5554`, x86_64): installed `app-x86_64-debug.apk`, launched `xyz.Quickdev.Animiru.mi.dev/eu.kanade.tachiyomi.ui.main.MainActivity`, pid 18829 stable, `topResumedActivity` correct, no app FATAL in logcat.
  - Environment notes: no `java` on PATH (use Studio JBR); debug APKs are ABI-split (`app-x86_64-debug.apk`, `app-arm64-v8a-debug.apk`, etc.).
- **Next session:** start C1 — TV app shell (decide flavor vs module, then manifest + TV entry + nav shell).
