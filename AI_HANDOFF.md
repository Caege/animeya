# AI Agent Handoff — Animiru Android TV Port

Quick context for the next AI agent/developer picking up this repo. **Read
[`AGENT.md`](AGENT.md) first** for agent workflow/verification/push policy. For
full history and evidence, read [`docs/tv-port/STATE.md`](docs/tv-port/STATE.md),
[`docs/tv-port/README.md`](docs/tv-port/README.md),
[`docs/tv-port/TODO.md`](docs/tv-port/TODO.md),
[`docs/tv-port/checkpoints.md`](docs/tv-port/checkpoints.md) and
[`docs/tv-port/TV_WEBVIEW_NAVIGATION.md`](docs/tv-port/TV_WEBVIEW_NAVIGATION.md).

## Repo / branch / remotes

- Working directory: `C:\Users\mrcap\StudioProjects\AnimiruTV`
- Active branch: `tv-port` (latest code commit `3519cecdc`; 2026-12-25 docs/AGENT updates pushed together)
- Remotes:
  - `origin` = fork `https://github.com/Caege/animeya.git`
  - `upstream` = `https://github.com/animiruorg/Animiru.git`
- Push TV work to `origin tv-port`. `upstream/animiru-new-main` is the remembered
  upstream tip (`animiru-new-main` local branch tracks upstream, not TV work).
- If `git push` hangs in the credential helper selector, push non-interactively:
  ```powershell
  $env:GCM_INTERACTIVE = "Never"
  git -c credential.helper= -c credential.helper=manager push origin tv-port
  ```

## Current status

- **All planned checkpoints C0–C7 are complete** (emulator QA).
- TV port is a **`tv` product flavor in `:app`** (single codebase; phone UI/behavior
  untouched; TV code lives in `app/src/tv/`).
- Package IDs:
  - Release TV: `xyz.Quickdev.Animiru.mi.tv`
  - Debug TV: `xyz.Quickdev.Animiru.mi.tv.dev`
  - Phone release/debug unchanged: `xyz.Quickdev.Animiru.mi` / `...mi.dev`
- Version: `0.20.1.2` (`versionCode 160`). Label shown in launcher: **Animiru TV**.
- Latest release APKs were built after all fixes (2026-12-24 15:26) in
  `app\build\outputs\apk\tv\release\`:
  - `app-tv-arm64-v8a-release.apk` (~77.7 MB) — real Android TV devices
  - `app-tv-x86-release.apk` (~80.1 MB) — `Television_720p` AVD (x86 32-bit)
  - `app-tv-x86_64-release.apk` (~84.6 MB) — x86_64 emulators
  - `app-tv-armeabi-v7a-release.apk` (~70.6 MB)
  - `app-tv-universal-release.apk` (~269 MB)
- **Release signing warning:** Gradle release uses the repo's configured debug/store
  signing config (debug key unless `keystore.properties` or `ANIMIRU_GITHUB_RELEASE`
  is provided). Supply a production keystore before distributing. See `TV-README.md`.

## Post-C7 bugfixes already landed (don't re-fix)

| Commit | Fix |
|---|---|
| `d211f0c92` | Add repository dialog: removed blanket Left/Right `onPreviewKeyEvent` on dialog overlay and added explicit per-control key navigation; Cancel ↔ Add now works and URL field has cursor keys; Delete/Confirm dialogs also contained. |
| `86f002c5d` | HTTPS video playback (`loading failed` / TLS certificate verification failed on Anikoto/external streams): TV now calls `MpvConfig.copyFiles()` (via `AppGraph.mpvConfig`) from `TvMainActivity.onResume()` and `TvPlayerActivity.onCreate()`, creating `files/mpv/cacert.pem` + fonts/scripts. |
| `8bf9c0500` | Source browser opened on unfiltered `Search(null)` instead of Popular: TV now passes `GetRemoteAnime.QUERY_POPULAR` from `TvApp` and `TvBrowseSourceScreen` defaults null to Popular. Anikoto initial list now matches its `/most-viewed` page. |
| `3519cecdc` | TV WebView D-pad fixes (plus `TvWebViewNav` debug logs): call `WebView.requestFocus()` only when `!hasFocus()` (fixes MyAnimeList username→password DOM focus reset/scroll to top); discover non-semantic clickable extras (`cursor:pointer` + text, `tabindex=-1` when focused) so AniList `<div class="submit">Login</div>` is focusable/clickable instead of skipping to Forgot password. See `TV_WEBVIEW_NAVIGATION.md`. |

Docs-only commits follow each fix (`37f9f9847`, `434a27cef`, `e5cfaa5f8`).
Latest `STATE.md` snapshot line may name the last code commit; trust `git log -1`.

## What exists in the TV app

TV files live in `app/src/tv/java/eu/kanade/tachiyomi/ui/tv/` (plus
`app/src/tv/AndroidManifest.xml`, `app/src/tv/res/values/strings.xml`,
`app/src/tv/res/drawable-xhdpi/tv_banner.png`):

- `TvMainActivity.kt` — TV entry point; calls `MpvConfig.copyFiles()` on resume.
- `TvApp.kt` — tv-material theme wrapper, onboarding gate (`shownOnboardingFlow`),
  Navigation3 host (`HomeRoute`, `AiringRoute`, `DownloadQueueRoute`,
  `TvSettingsRoute`, `TvTrackersRoute`, `TvOAuthRoute`, `TvWebPageRoute`,
  `AboutRoute`, `TvNoticeRoute`, `AnimeRoute`, `GlobalSearchRoute`,
  `BrowseSourceRoute`), hoisted `selectedIndex`.
- `TvShell.kt` — 240dp icon rail (`Library`, `Updates`, `History`, `Browse`, `More`);
  explicit D-pad Up/Down rail navigation (focus = select immediately, T1),
  one-shot content focus on OK/Right, Left returns to rail.
- `TvWelcomeScreen.kt` — 3-step first-run TV onboarding (Next/Back/Get started;
  remote Back goes to previous page); saved via `__APP_STATE_onboarding_complete`.
- `TvLibraryScreen.kt` — category chips + focusable grid; loading/empty states.
- `TvAnimeDetailsScreen.kt` — fixed header + episode/season list; episode OK launches
  `TvPlayerActivity`.
- `TvPlayerActivity.kt` / `TvPlayerScreen.kt` — separate TV player host using shared
  `PlayerViewModel`/`MpvSurface`: remote play/pause, ±10s seek hints, auto-hiding
  controls, Tracks overlay (Subtitles/Audio tabs), speed cycle, aspect cycle, next
  episode, Back handling. `PlayerViewModel.seekBy` takes **seconds**.
- `TvBrowseScreen.kt` — Browse sub-tabs Sources / Extensions / Repositories + Search.
- `TvBrowseSourceScreen.kt` — paged source grid, Popular/Latest buttons (initial
  Popular), Source page button for `AnimeHttpSource`, retry/empty states.
- `TvExtensionsSection.kt` — Extensions list/actions + Repositories CRUD dialogs
  (fixed focus navigation).
- `TvGlobalSearchScreen.kt` — TV global search with system IME, forces
  `SourceFilter.All`, maps Left/Right around the text field.
- `TvUpdatesScreen.kt`, `TvHistoryScreen.kt` (opens TV player), `TvAiringScreen.kt`,
  `TvDownloadQueueScreen.kt`.
- `TvMoreScreen.kt` — Settings, Trackers, Downloads, Airing calendar,
  Backup & restore (Phone only notice), Local source storage (Phone only notice),
  About.
- `TvSettingsScreen.kt` — 8 TV-safe toggles + phone-only settings notice.
- `TvTrackersScreen.kt` — MyAnimeList/AniList/Kitsu/Shikimori/Simkl/Bangumi/Hikka
  live login state; Kitsu username/password TV dialog; logout confirm dialog;
  OAuth entries open `TvOAuthScreen`.
- `TvWebView.kt` — `TvWebViewContent`/`TvNavigableWebView`: JS spatial D-pad nav
  over semantic controls + non-semantic clickable extras (`cursor:pointer` +
  text, `tabindex=-1` when focused), conditional `requestFocus()` only when
  `!hasFocus()`, visible blue focus outline, synthetic tap on OK to open TV
  keyboard for form fields, JS click for links/buttons; `TvOAuthScreen`
  (intercepts `animiru://<provider>-auth`, calls tracker login, Retry/Back
  error panels); `TvWebPageScreen` (generic source page, cookies shared with
  app cookie jar). `TvWebViewNav` debug logs remain in this file; full
  navigation/focus reference: `docs/tv-port/TV_WEBVIEW_NAVIGATION.md`.
- `TvTrackLoginActivity.kt` — TV-safe external OAuth redirect target (returns to
  `TvMainActivity`; phone `TrackLoginActivity` removed from TV manifest).
- `TvRoutes.kt`, `TvInfoScreens.kt` — nav keys, About/Notice screens.

Shared changes made for TV:
- `app/src/main/java/mihon/app/di/AppGraph.kt`: exposed `val mpvConfig: MpvConfig`.
- `app/src/main/java/eu/kanade/tachiyomi/ui/setting/track/BaseOAuthLoginActivity.kt`
  and `TrackLoginActivity.kt`: made `returnToSettings()` / class open + added
  `@HasMemberInjections` so TV can subclass it without altering phone behavior.
- `app/src/tv/AndroidManifest.xml`: leanback required, touchscreen not required,
  banner + `Animiru TV` label (`tools:replace`), removes cast proxy service and
  phone `TrackLoginActivity`, adds `TvTrackLoginActivity` with `animiru://*-auth`
  intent filters.

## Environment / tooling

- No `java` on PATH in plain shells; set:
  `$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"`
- AGP is pinned to **9.4.1** in `gradle/libs.versions.toml` (Android Studio
  2026.1.4 cannot use 9.5.x). Do not bump AGP or Gradle wrapper (9.9.3).
- Debug/release APKs are flavor + ABI splits under
  `app\build\outputs\apk\tv\{debug,release}\` and
  `app\build\outputs\apk\mobile\{debug,release}\`.
- **R8/release build memory quirk:** host OOM can happen when the emulator and
  default 4 GB Gradle daemon run together (leaves `hs_err_pid*.log` /
  `replay_pid*.log` in repo root — delete them). Build release with capped heap:
  ```powershell
  .\gradlew.bat "-Dorg.gradle.jvmargs=-Xmx3g -Dfile.encoding=UTF-8" :app:assembleTvRelease --console=plain
  ```
  or stop the emulator first.
- Formatting gate: `.\gradlew.bat :app:spotlessApply` then `:app:spotlessCheck`.
  Both `:app:assembleTvDebug` and `:app:assembleMobileDebug` must keep passing.
- **Google Android CLI** is installed for agent workflows:
  - Binary: `%USERPROFILE%\AppData\AndroidCLI\android.exe` (v1.1.17205650)
  - On user PATH (registry) + `%APPDATA%\npm\android.cmd` shim for the currently
    running OpenCode server.
  - OpenCode skill installed globally:
    `%USERPROFILE%\.config\opencode\skills\android-cli\SKILL.md`
    (`android skills add --agent=opencode android-cli`). Add more official skills
    with `android skills add --agent=opencode <skill>` or `--all`; list with
    `android skills list --long`.
  - Useful commands: `android layout`, `android screen capture --annotate`,
    `android emulator list/start/stop`, `android docs search`, `android build`,
    `android analyze`, `android skills ...`. OpenCode is v2.6.7.
- Emulator AVD: `Television_720p` (x86 32-bit, API 36, 1280×720, AOSP TV). Start
  headless:
  ```powershell
  & "$env:LOCALAPPDATA\Android\Sdk\emulator\emulator.exe" -avd Television_720p -port 5554 -no-window -no-snapshot-save -no-boot-anim
  ```
  For low-end QA add `-memory 1024` (tested; MemTotal ~989 MB).
  On 2026-12-24 the emulator was left running on `emulator-5554` (2 GB RAM), with
  latest debug build `xyz.Quickdev.Animiru.mi.tv.dev` installed and in foreground.
  (`adb devices` may still show it; check before assuming.)
- Installed on the emulator at handoff:
  - TV debug + TV release + phone debug packages (so implicit `animiru://` links
    may show an Android resolver on this emulator; on real TV only the TV package
    exists; explicit `TvTrackLoginActivity` start was verified).
  - Anikoto extension `eu.kanade.tachiyomi.animeextension.en.anikoto` v16.16, and
    the Yūzōnō repository (`https://raw.githubusercontent.com/yuzono/anime-repo/repo/index.min.json`)
    was added in the debug app's Repositories list.
  - Debug app data includes seeded test DB (12 stub anime × 10 eps, `ZZ Local
    Video` id 200, local MKV in `files/Animiru/localanime/TV Local Show/Episode
    1.mkv` with temp `__APP_STATE_storage_dir`, 1 history row, 2 airing rows),
    onboarding complete, and real Anikoto library/browse entries created during
    testing (Solo Leveling Season 2 etc.). Temporary emulator data only; never
    commit seeds.
- Network works on this emulator (AniList OAuth/Cloudflare Turnstile, Kitsu API,
  Anikoto pages). To simulate network loss use system proxy:
  ```powershell
  adb -s emulator-5554 shell settings put global http_proxy 127.0.0.1:9
  adb -s emulator-5554 shell settings put global http_proxy :0   # restore
  ```
- Sleep/wake: `adb shell input keyevent 26`; Home: keyevent 3; Back: 4;
  D-pad 19/20/21/22; OK 23; system TV keyboard opens on focused text fields /
  WebView field OK.

## Verification already done (trusted baseline)

- **C1–C6:** rail shell, library, details, TV player local MKV, browse/sources/
  extensions/repositories/global search, updates/history/airing/downloads/more/
  settings, trackers/OAuth WebView with D-pad+TV keyboard, source page WebView.
- **C7:** onboarding, release build/install, cold starts (release 461–525 ms on
  2 GB AVD; 682–808 ms on 1 GB AVD), D-pad-only main pass, sleep/resume on shell
  and player, network-loss error panel + Retry recovery, low-RAM (1 GB) OAuth +
  local playback, trim-memory/`am kill` recovery, phone debug smoke.
- **Post-C7 fixes:** repository dialog focus (Add↔Cancel verified + repository
  actually added), Anikoto Episode 13 video playback verified (`0:01 / 23:42`,
  no TLS/loading errors), Anikoto initial Popular list matches `/most-viewed`
  (Solo Leveling S2, One Piece, Slime S4, Black Clover S2); Latest switches to a
  distinct list and back. TV WebView D-pad fixes verified on debug: MyAnimeList
  username↔password navigation works without focus reset and OK still opens TV
  IME; AniList Down from Password focuses Login (`div.submit`, score 144 vs
  Forgot password 190), Up returns to Password, OK clicks Login.
- Build gates passed: `:app:spotlessCheck :app:assembleTvDebug
  :app:assembleMobileDebug`; release `:app:assembleTvRelease` (last build at
  15:26 after all fixes, `BUILD SUCCESSFUL in 2m 28s`).
- No physical Android TV hardware has been tested; no production signing /
  store distribution done.

## Open backlog / known limitations

See `docs/tv-port/TODO.md` for acceptance criteria:
- **T2:** restore Library grid focus/scroll after returning from details.
- **T3:** TV Library search/filters/sorting/multi-select actions.
- **T4:** Anime details header actions (add/remove library, refresh, trackers/notes/
  related hooks).
- **T5:** Player polish (seekbar scrub, skip-intro, episode picker, subtitle/audio
  delay/appearance, custom buttons, hoster/quality picker).
- **T6:** Browse/Search/Extensions polish + online verification (extension
  install/update, online source browse/search, source filter sheet/options;
  extension search/details). Repository add via TV input and Anikoto source
  browse/playback now work; note Anikoto filters aren't exposed on TV yet.
- **T7:** TV-friendly backup/restore & local-source folder pickers (currently
  `Phone only` notices).
- **T8 — tracker authentication is NOT verified with actual data/real accounts:**
  only login UI/provider pages/D-pad-IME/failure paths/synthetic redirects and
  temp-seeded logout were tested. No real successful OAuth token/code exchange,
  valid-account Kitsu sign-in, or provider library sync completed on TV. AniList
  final token redirect was not completed; MyAnimeList/Shikimori/Simkl/Bangumi/
  Hikka pages share the flow but weren't individually completed; Kitsu
  valid-credential path not tested (HTTP 400 failure path was). Do not claim
  tracker authentication is verified until real-account evidence is recorded.
- Source `Source page` WebView button is hidden for `LocalSource` and not yet
  tested on an online extension source; interactive Cloudflare on API calls still
  requires opening `Source page`.
- Notifications and Discord RPC/connections are intentionally not exposed on TV.
- Phone emulator not attached in recent sessions; phone was built and smoke-launched
  on the TV emulator, not tested on a dedicated phone AVD.

## Recommended next steps

1. Decide next goal: pick a TODO item (T2–T8), online extension/source verification
   (T6), physical Android TV QA, or production signing/distribution.
2. For any change: keep TV UI in `app/src/tv`, don't alter phone behavior, run
   `spotlessApply/Check`, assemble TV debug, mobile debug, and TV release.
3. Verify on `Television_720p` with D-pad + `uiautomator dump` (or `android layout`)
   and capture logcat (`logcat -d -t 800 | Select-String "FATAL EXCEPTION"`).
4. Update `docs/tv-port/STATE.md` (and `TODO.md` when closing an item), commit,
   and push `origin tv-port`.
5. If editing docs or code, remember release APK is not auto-updated in
   `app/build/outputs/apk/tv/release/` unless you run `:app:assembleTvRelease`
   again; currently installed debug APK on emulator does include all fixes.
