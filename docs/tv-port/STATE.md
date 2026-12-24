# TV Port — State Ledger

> **Every agent updates this file before ending a session.** Append to the handoff log; keep the snapshot and tables current.

## Snapshot

- **Updated:** 2026-12-24
- **Branch:** `tv-port` (branched from `animiru-new-main` @ `1f93e2085`)
- **HEAD:** `6b3aab3d6` — `tv: T1 rail focus immediately switches displayed section` (plus T1-close doc update)
- **Current checkpoint:** **C1 complete** — next is C2
- **Next checkpoint:** C2 — Library, Anime details, navigation

## Checkpoint log

| CP | Status | Commit | Evidence | Notes |
|---|---|---|---|---|
| C0 | done | `50f5dc54e` | `:app:assembleDebug` BUILD SUCCESSFUL (42s, AGP 9.4.1); x86_64 debug APK installed on `Medium_Phone` (emulator-5554); pid stable 18829; `topResumedActivity` = `MainActivity`; no app FATAL in logcat | docs + AGP pin |
| C1 | done | `de1a570a0` | `:app:assembleTvDebug` BUILD SUCCESSFUL (2m39s); `:app:assembleMobileDebug` BUILD SUCCESSFUL (1m14s); `:app:spotlessCheck` PASS; `aapt2 dump badging` shows `package='xyz.Quickdev.Animiru.mi.tv.dev'`, `banner='res/drawable-xhdpi-v4/tv_banner.png'`, `leanback-launchable-activity: eu.kanade.tachiyomi.ui.tv.TvMainActivity`; installed `app-tv-x86-debug.apk` on `Television_720p` (emulator-5556, x86 API 36 AOSP TV); launched via `monkey -c LEANBACK_LAUNCHER` → `TvMainActivity` top resumed; D-pad rail traversal verified with uiautomator focus dumps (Library/Updates/History/Browse/More, OK selects + moves focus to content, Left returns to rail, Right enters content); Back exits cleanly to `com.google.android.tvlauncher/.MainActivity`, no app FATAL; phone APK reinstalled/launched on `Medium_Phone`, `MainActivity` top resumed, pid 27110 | `tv` flavor + tv-material shell |
| C2 | not started | | | next |
| C3 | not started | | | |
| C4 | not started | | | |
| C5 | not started | | | |
| C6 | not started | | | |
| C7 | not started | | | |

## C1 decisions (resolved)

- **Flavor vs module → `tv` product flavor in `:app`** (`flavorDimensions += "device"`; `mobile` with `isDefault = true`, `tv` with `applicationIdSuffix = ".tv"`). Rationale: ViewModels and screens live in `:app`; a separate `:app-tv` module would require extracting them first. Phone UI stays in `src/main`; TV-only code/resources/manifest live in `app/src/tv/`. `MainActivity`'s launcher intent-filter moved from `main` to `app/src/mobile/AndroidManifest.xml`.
- **`androidx.tv:tv-material:1.1.0` works** with Compose BOM 2026.12.00 / Kotlin 2.5.0. TV shell maps `TachiyomiTheme`'s M3 color scheme into tv-material's `ColorScheme` (dark/light) and reuses `TopLevelRoute.options()` + `TABS` from `HomeScreen.kt` for rail titles/icons.
- **TV identity:** package `xyz.Quickdev.Animiru.mi.tv.dev` (debug) / `xyz.Quickdev.Animiru.mi.tv` (release); entry `eu.kanade.tachiyomi.ui.tv.TvMainActivity`; landscape; `leanback` required, `touchscreen` not required; banner `app/src/tv/res/drawable-xhdpi/tv_banner.png` (320×180, simple generated placeholder).
- **Focus model so far:** rail items are tv-material `Surface(selected, onClick)`; initial focus on selected rail item; Up/Down moves between rail items; OK selects section and moves focus to content placeholder; Right enters content; Left returns focus to the selected rail item; Back at root finishes to TV launcher (no nav back stack yet).

## TODO / backlog

See `TODO.md` for details/acceptance.

| ID | Status | Item | Target |
|---|---|---|---|
| T1 | implemented (`6b3aab3d6`) — build verified; user screen verification pending | Rail focus should immediately update the displayed section (no OK needed) | C2 |

## Open decisions / questions

- **C2 — nav stack:** how TV screens integrate with the existing `core:navigation` Navigation3 graph (`AppNavGraph`, `Navigator`) vs a separate TV nav state; phone `HomeScreen` uses `HomeRoute` + `TopLevelRoute` tab navigator. Aim to reuse `Navigator`/routes for details/player without disturbing phone.
- **C2 — screen reuse strategy:** build TV composables that call existing TV-agnostic pieces/ViewModels where possible; decide per screen whether to wrap phone composables or write TV-specific layouts in `app/src/tv/`. Record decisions in handoff.
- **C4/C6 — WebView/auth flows** on TV (extensions, Cloudflare, tracker OAuth): inventory in C4, decide workarounds vs graceful degradation in C6.

## Known issues / gotchas

- Android Studio 2026.1.4 rejects AGP 9.5.3 → pinned to 9.4.1 (see `README.md`). Upstream sync will conflict on `gradle/libs.versions.toml:4`; re-apply `9.4.1`.
- No `java` on PATH in plain shells → set `$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"` before Gradle.
- Debug APKs are flavor + ABI split: TV → `app\build\outputs\apk\tv\debug\app-tv-<abi>-debug.apk`; phone → `app\build\outputs\apk\mobile\debug\app-mobile-<abi>-debug.apk`.
- **`Television_720p` AVD is x86 32-bit** (not x86_64) → install `app-tv-x86-debug.apk` there. `Medium_Phone` is x86_64.
- `Television_720p` can be run headless: `emulator -avd Television_720p -port 5556 -no-window -no-snapshot-save -no-boot-anim` (first window-less focus checks work; use `uiautomator dump` to inspect focused node).
- Spotless is enforced: run `.\gradlew.bat :app:spotlessApply` before checkpoints commit.
- TV app currently shows placeholder content in each section; only shell/section switching exists.

## Kickoff prompt for the next agent

```
You are continuing the Animiru → Android TV port in C:\Users\mrcap\StudioProjects\AnimiruTV.
Read docs/tv-port/README.md, docs/tv-port/STATE.md, and docs/tv-port/checkpoints.md first.
C1 is complete and TODO T1 is implemented. Start C2 — Library, Anime details,
navigation. Follow the agent workflow in README.md and update STATE.md before ending
the session.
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

### 2026-12-24 — session 2 (C1)

- **Decision:** TV as product flavor (`mobile` / `tv`) inside `:app`; tv-material 1.1.0 confirmed compatible.
- Added `androidx-tv-material = "1.1.0"` / `androidx-tv-material` library to `gradle/libs.versions.toml`; added `implementation(libs.androidx.tv.material)` to `app/build.gradle.kts`; added `device` flavor dimension with `mobile` (default) + `tv` (`.tv` suffix).
- Split launcher manifest: removed `MAIN/LAUNCHER` filter from `MainActivity` in `app/src/main/AndroidManifest.xml`; added `app/src/mobile/AndroidManifest.xml` with phone launcher filter; added `app/src/tv/AndroidManifest.xml` with leanback features, banner, landscape `TvMainActivity` + `LAUNCHER`/`LEANBACK_LAUNCHER`.
- Added `app/src/tv/java/eu/kanade/tachiyomi/ui/tv/TvMainActivity.kt` (`BaseActivity`, `registerSecureActivity`, `enableEdgeToEdge`, `setComposeContent { TvApp() }`).
- Added `app/src/tv/java/eu/kanade/tachiyomi/ui/tv/TvApp.kt`: wraps `TachiyomiTheme`, maps M3 color scheme to tv-material `darkColorScheme`/`lightColorScheme`, builds TV nav rail shell using `TABS` + `TopLevelRoute.options()`; focus requesters per rail item + content; placeholder `TvSectionPlaceholder` per section.
- Added `app/src/tv/res/values/strings.xml` (`tv_app_name`, `tv_section_placeholder`) and generated `app/src/tv/res/drawable-xhdpi/tv_banner.png` (320×180).
- **C1 complete** (`de1a570a0`):
  - Builds: `:app:assembleTvDebug` → **BUILD SUCCESSFUL in 2m39s**; `:app:assembleMobileDebug` → **BUILD SUCCESSFUL in 1m14s**; `:app:spotlessCheck` PASS (applied formatting via `:app:spotlessApply` first).
  - APK badging (`app-tv-x86-debug.apk`): package `xyz.Quickdev.Animiru.mi.tv.dev`; banner `res/drawable-xhdpi-v4/tv_banner.png`; `leanback-launchable-activity: eu.kanade.tachiyomi.ui.tv.TvMainActivity`; `uses-feature-not-required: android.hardware.touchscreen`; `uses-feature: android.software.leanback`.
  - Started headless `Television_720p` on port 5556 (x86, API 36, AOSP TV; `sdk_google_atv_x86`); installed `app-tv-x86-debug.apk`; resolved `LEANBACK_LAUNCHER` to `TvMainActivity`; `monkey -p xyz.Quickdev.Animiru.mi.tv.dev -c android.intent.category.LEANBACK_LAUNCHER 1` launched `TvMainActivity` (top resumed).
  - Verified via `uiautomator dump` focus inspection: initial focus `Library`; Down reaches `Updates`→`History`→`Browse`→`More`; OK on each selects section and focuses content showing matching placeholder; Left returns focus to selected rail item; Right moves focus into content; Back from top-level returns to `com.google.android.tvlauncher/.MainActivity` (no app crash).
  - Phone smoke: installed `app-mobile-x86_64-debug.apk` on `Medium_Phone` (emulator-5554), launched `MainActivity`, top resumed, pid 27110, no app crash.
- **Next session:** start C2 — Library, Anime details, navigation (see open decisions for nav stack + screen reuse). `Medium_Phone` (emulator-5554) may still be running; the headless TV emulator used for C1 was stopped — start it with the command in `README.md`.

### 2026-12-24 — session 3 (TODO T1)

- Implemented T1 (`6b3aab3d6`): `TvNavRailItem` now takes `onFocused` and observes `Modifier.onFocusChanged`; `TvShell` updates `selectedIndex` when a rail item gains focus, so the side content switches immediately on D-pad focus move (no OK/click needed). OK/Right still enters content; Left still returns focus to the selected rail item.
- Build evidence: `:app:spotlessCheck :app:assembleTvDebug :app:assembleMobileDebug` → **BUILD SUCCESSFUL in 47s**.
- User will verify the visual behavior on their screen; if a bug is found, re-open T1 in `TODO.md` with details.
