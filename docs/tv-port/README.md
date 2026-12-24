# Animiru → Android TV Port — Working Documentation

Single source of truth for porting Animiru (phone-first anime app) to Android TV.
Written so a fresh agent/session can resume at any checkpoint with **zero prior context**.

## Read these first

1. `STATE.md` — current checkpoint, what is done, next kickoff prompt, open questions.
2. `checkpoints.md` — scope and acceptance criteria for each checkpoint.
3. This file — strategy, constraints, workflow.

## Project facts

- **Repo:** `origin` = <https://github.com/animiruorg/Animiru.git>. Branch `animiru-new-main` tracks `origin/animiru-new-main`.
- **Baseline commit:** `1f93e2085` (Add airing calendar #293), fetched 2026-12-24.
- **Architecture:** single-activity Jetpack Compose app. `:app` holds almost all UI **and ViewModels**; reusable non-UI code lives in `:domain`, `:data`, `:source-api`, `:source-local`, `:core:*` (`archive`, `common`, `metro`, `navigation`), `:i18n*`, `:presentation-core`, `:icons:*`, `:cast`.
- **Stack:** Kotlin 2.5.0, Compose BOM 2026.12.00, Metro DI (`libs.plugins.metro`), Gradle wrapper 9.9.3, minSdk 26, compileSdk 37.2, targetSdk 36.
- **App id:** `xyz.Quickdev.Animiru.mi` (debug build adds `.dev`).
- **Host IDE:** Android Studio 2026.1.4 (`AI-261.26222.65.2614.16379836`), which supports AGP up to **9.4.1**.
- **AGP pin (local-only deviation):** `gradle/libs.versions.toml` line 4 is `android-gradle = "9.4.1"` while upstream is `9.5.3`. Re-apply after every upstream merge until Studio supports 9.5.x. **Do not bump it or the Gradle wrapper.**
- **AVDs available:** `Television_720p`, `Medium_Phone`.
- **Reference only:** `origin/animiru-tv-main` — stale (March 2026) TV experiment (TV nav rail, TV navigation drawer, `strings-tv.xml`, removed external-player option). Useful for ideas; **do not branch from or merge it**.

## Locked strategy

1. **Stay in this repo as a single codebase** — not a separate project. Reuse domain/data/sources/trackers/backup/player; keep merging `origin/animiru-new-main`.
2. **Isolate TV UI** — no `isTv` sprinkles through phone screens. TV code lives in its own source set/packages; phone behavior must not regress.
3. **Separate TV entry point** — a `LEANBACK_LAUNCHER` entry point with its own nav shell, sharing ViewModels/data/players with the phone app.
4. **UI stack** — Compose for TV (`androidx.tv:tv-material`) if it resolves and composes with the current Compose BOM; otherwise focus-aware Compose with custom focus visuals. Decide and record in C1.
5. **Branching** — TV work on `tv-port` (from `animiru-new-main`). Merge `origin/animiru-new-main` at checkpoints when practical; keep conflicting edits confined to a few files (AGP pin, version catalogs, manifests).
6. **Non-goals on TV** — Chromecast/cast module, phone widgets, touch gesture overlays, external-player integration.

## Agent workflow (every session)

1. Read `STATE.md`, `checkpoints.md`, and this file.
2. Check `git branch --show-current` and `git status`; respect in-flight uncommitted work.
3. Sanity-build before editing if deps/build files changed: `.\gradlew.bat :app:assembleDebug --console=plain`.
4. Do **only** the current checkpoint scope. New scope goes to `STATE.md` → "Open decisions / questions" or a later checkpoint — do not expand silently.
5. Run acceptance checks, record real evidence (command + result).
6. Update `STATE.md`: status, commit SHA(s), verification evidence, deviations, known issues, kickoff prompt for the next checkpoint. Update `checkpoints.md` if the plan changes.
7. Commit (`tv: Cx <summary>`) on `tv-port`; leave the working tree clean.

## Definition of done for a checkpoint

- [ ] Scope and acceptance criteria in `checkpoints.md` met, with evidence recorded in `STATE.md`
- [ ] `.\gradlew.bat :app:assembleDebug` succeeds (and phone variant too if a new flavor/variant was added)
- [ ] Installed/verified on `Television_720p` emulator (or the reason it could not be is recorded)
- [ ] Phone behavior unchanged
- [ ] `STATE.md` updated and committed

## Verification commands (Windows / PowerShell)

> `JAVA_HOME` is **not** set in a plain shell on this machine. Set it to Studio's bundled JBR before
> running Gradle: `$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"`.

```powershell
# Build (phone/base variant — adjust if a flavor is added in C1)
$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"
.\gradlew.bat :app:assembleDebug --console=plain

# Start TV emulator
& "$env:LOCALAPPDATA\Android\Sdk\emulator\emulator.exe" -avd Television_720p

# Debug outputs are ABI-split (debug build has no flavors yet):
#   app\build\outputs\apk\debug\app-x86_64-debug.apk      <- use on x86_64 emulator
#   app\build\outputs\apk\debug\app-arm64-v8a-debug.apk   <- use on real device
#   app-universal-debug.apk, app-armeabi-v7a-debug.apk, app-x86-debug.apk
adb install -r app\build\outputs\apk\debug\app-x86_64-debug.apk
adb shell am start -W -n xyz.Quickdev.Animiru.mi.dev/eu.kanade.tachiyomi.ui.main.MainActivity
adb shell "dumpsys activity activities | grep topResumedActivity"
adb shell pidof xyz.Quickdev.Animiru.mi.dev

# D-pad / remote key events via adb
adb shell input keyevent 19   # DPAD_UP
adb shell input keyevent 20   # DPAD_DOWN
adb shell input keyevent 21   # DPAD_LEFT
adb shell input keyevent 22   # DPAD_RIGHT
adb shell input keyevent 23   # DPAD_CENTER / OK
adb shell input keyevent 4    # BACK
```

## Known risks

- **WebView-dependent flows** (extension install/auth, Cloudflare challenges, tracker OAuth, some source browsing) are painful on TV — inventory in C4/C6, provide graceful degradation or TV-friendly alternatives.
- **Text input** — rely on system/Leanback IME; avoid text fields with touch-only behavior.
- **Weak TV hardware** (1.5–2 GB RAM boxes) — keep R8 on, ship arm64-v8a (plus x86_64 for emulator).
- **`tv-material` compatibility** with Compose BOM 2026.12.00 / Kotlin 2.5.0 — verify in C1 before building screens on it.
