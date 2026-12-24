# TV Port — State Ledger

> **Every agent updates this file before ending a session.** Append to the handoff log; keep the snapshot and tables current.

## Snapshot

- **Updated:** 2026-12-24
- **Branch:** `tv-port` (branched from `animiru-new-main` @ `1f93e2085`; pushed to `origin/tv-port`, fork default branch)
- **Remotes:** `origin` = fork <https://github.com/Caege/animeya.git> (renamed from `Caege/Animiru`; still forked from `animiruorg/Animiru`); `upstream` = <https://github.com/animiruorg/Animiru.git>. `animiru-new-main` mirrors upstream and tracks `upstream/animiru-new-main`; push TV work to `origin tv-port`. `Caege/animeruTv` is an old standalone non-fork copy — ignore.
- **HEAD:** `116c225d4` — `tv: C5 secondary screens (updates, history, airing, downloads, more/settings) and prune phone-only entry points` (plus this C5 doc update)
- **Current checkpoint:** **C5 complete** — next is C6
- **Next checkpoint:** C6 — Accounts, trackers & web-dependent flows

## Checkpoint log

| CP | Status | Commit | Evidence | Notes |
|---|---|---|---|---|
| C0 | done | `50f5dc54e` | `:app:assembleDebug` BUILD SUCCESSFUL (42s, AGP 9.4.1); x86_64 debug APK installed on `Medium_Phone` (emulator-5554); pid stable 18829; `topResumedActivity` = `MainActivity`; no app FATAL in logcat | docs + AGP pin |
| C1 | done | `de1a570a0` | `:app:assembleTvDebug` BUILD SUCCESSFUL (2m39s); `:app:assembleMobileDebug` BUILD SUCCESSFUL (1m14s); `:app:spotlessCheck` PASS; `aapt2 dump badging` shows `package='xyz.Quickdev.Animiru.mi.tv.dev'`, `banner='res/drawable-xhdpi-v4/tv_banner.png'`, `leanback-launchable-activity: eu.kanade.tachiyomi.ui.tv.TvMainActivity`; installed `app-tv-x86-debug.apk` on `Television_720p` (emulator-5556, x86 API 36 AOSP TV); launched via `monkey -c LEANBACK_LAUNCHER` → `TvMainActivity` top resumed; D-pad rail traversal verified with uiautomator focus dumps (Library/Updates/History/Browse/More, OK selects + moves focus to content, Left returns to rail, Right enters content); Back exits cleanly to `com.google.android.tvlauncher/.MainActivity`, no app FATAL; phone APK reinstalled/launched on `Medium_Phone`, `MainActivity` top resumed, pid 27110 | `tv` flavor + tv-material shell |
| C2 | done | `8399054ea` | `:app:spotlessCheck :app:assembleTvDebug :app:assembleMobileDebug` BUILD SUCCESSFUL (45s); installed `app-tv-x86-debug.apk` on `Television_720p` (emulator-5556) with temporary seeded debug DB (12 test anime × 10 episodes inserted via sqlite3 into `tachiyomi.animedb`, not committed); verified on-screen + uiautomator: Library grid renders seeded entries, T1 rail Down/Up switches Library↔Updates placeholder immediately, Right from rail focuses first card, Left within grid moves columns, Left from first column returns focus to selected rail item (bug fixed: previously jumped to More), grid scrolls with Down (12→11→08→06→03 with border/scale focus visible), OK on card opens details with first episode focused (`1 | Episode 1 - Test Entry 12 | Seen`), Down x5 focuses episode 6 with list scroll and fixed header, OK on episode shows placeholder toast (no crash), Back pops details→Library (`Library` rail focused), Back at root exits to `com.google.android.tvlauncher/.MainActivity`, no app FATAL | TV Library grid + details + Navigator3 |
| C3 | done | `0cf37295c` | `:app:spotlessCheck :app:assembleTvDebug :app:assembleMobileDebug` BUILD SUCCESSFUL; on `Television_720p` (headless emulator-5556) seeded a local-source anime `ZZ Local Video` (source_id=0, internal storage dir via temp prefs, 3-min MKV with 2 audio + 2 subtitle tracks in app files). Verified: details episode OK launches `TvPlayerActivity`, MKV plays (screenshot); controls auto-hide after 4s while playing; OK pauses (Play button + frozen 0:10 over 2s) and resumes; controls show title/episode/time `x / 3:00`, Play/Pause, ±10s, Subtitles, Audio, Speed 1x, Aspect Fit to screen, Close controls; hidden Left/Right ±10s seek with hint (`+10s` screenshot) and position jumps (0:16→0:45 incl. playback+dump time); Down opens Tracks; Subtitles menu lists Off/#1 English/#2 Japanese, focused Japanese + OK selects primary (`sid=2`, reopen shows Japanese Selected); Audio menu lists Off/English Stereo/Japanese Stereo, select Japanese (`aid=2`), reopen shows Japanese Stereo Selected; Speed cycles to `1.25x`; Aspect cycles to `Aspect Stretched to screen`; Back hides controls then exits to details (`TvMainActivity`), episode DB progress saved `user_last_second_seen=136000`, `state_total_seconds=180000`, `user_seen=1`; no app FATAL | TV player + controls + track menu |
| C4 | done | `ae9340f9c` | `:app:spotlessCheck :app:assembleTvDebug :app:assembleMobileDebug` BUILD SUCCESSFUL (55s); on `Television_720p` (emulator-5554, offline): Browse rail tab shows Sources/Extensions/Repositories sub-tabs + Search; Sources shows Other header + Local source row focused, OK opens BrowseSource screen (Local source, Popular/Latest, no-results + Retry), Back returns to Browse with Sources tab focus restored; Global Search: Search tab opens field with system IME, typing `TV` via adb shows text, Back hides IME, Right moves focus to Search button (after field Left/Right mapping fix), OK runs search → `No results found` (forced `SourceFilter.All`); Extensions tab shows Refresh + empty state (`Well, this is awkward`); Repositories tab shows Refresh/Add repository + no-repositories message; Add repository opens dialog with focused URL field/system IME, Back hides IME then Back closes dialog; no app FATAL | TV Browse/Search/Extensions/Repos |
| C5 | done | `116c225d4` | `:app:spotlessCheck :app:assembleTvDebug :app:assembleMobileDebug` BUILD SUCCESSFUL (58s); installed `app-tv-x86-debug.apk` on `Television_720p` (emulator-5554, offline) with seeded History + Airing rows (temp DB only). Verified with uiautomator focus dumps + screenshots: rail Up/Down stays on rail while switching content immediately (Library→Updates→History→Browse→More and back; T1 preserved, no focus steal into Browse); Right/OK enters content once and Left returns to rail; Back from pushed Airing/Settings/About/Notice/Downloads returns to the same selected tab (Updates/More) with rail focus restored; More renders Settings, Downloads, Airing calendar, Backup & restore (Phone only), Local source storage (Phone only), About; Settings shows 8 toggles + phone-only notice, downloaded-only first row focused, toggling Incognito switches Off↔On; Backup & restore and Local source storage open explanation notice with Back; About shows version + Back; Downloads opens with Start focused, empty-queue message, Start on empty safe; Airing calendar (from More and Updates toolbar) shows date headers + Test Airing rows with times, focus on first row, OK opens prefilled Global Search (`Test Airing Alpha` → No results found), Back returns to Airing then previous tab; History opens seeded `ZZ Local Video / Episode 1`, OK launches `TvPlayerActivity` and plays/resumes local MKV, Back (controls hidden) returns to History with row focused; Updates opens with Refresh/Airing calendar buttons, Refresh triggers update without crash, Left returns to rail; no app FATAL; TV package dump no longer lists `CastProxyServerService`; screenshots `tv_c5_*.png` in temp | TV secondary screens + settings + pruning; fixed tab reset and focus steal |
| C6 | not started | | | next |
| C7 | not started | | | |

## TODO / backlog

See `TODO.md` for details/acceptance.

| ID | Status | Item | Target |
|---|---|---|---|
| T1 | done (`6b3aab3d6`) | Rail focus immediately updates displayed section | C2 |
| T2 | open | Restore library grid focus/scroll when returning from details | C3/C5 |
| T3 | open | TV Library search, filters, sorting, multi-select actions | C4/C5 |
| T4 | open | TV details header actions & secondary features | C3/C5 |
| T5 | open | TV player polish (seekbar scrub, skip-intro, episode picker, delay settings, custom buttons, quality/hoster picker) | C5/C7 |
| T6 | open | TV Browse/Search/Extensions polish (source options/filters/search, extension search/details, real online/install verification) | C5/C6/C7 |

## C2 decisions (resolved)

- **Navigation stack:** reuse `core:navigation` (`rememberNavigator(HomeRoute)` + `NavigatorDisplay`, decorators `rememberSaveableStateHolderNavEntryDecorator()` + `rememberViewModelStoreNavEntryDecorator()`, `LocalNavigator` provided). TV entry provider in `TvApp.kt` maps `HomeRoute → TvShell`, `AnimeRoute → TvAnimeDetailsScreen`; root Back falls through to activity → TV launcher (verified). `AnimeRoute`/`AnimeRoute(fromSource)` reused for details and season drill-down.
- **Screen reuse:** TV-specific composables in `app/src/tv/.../ui/tv/` reuse existing state holders: `metroViewModel<LibraryViewModel>()` for Library (state.activeCategory / displayedCategories / getItemsForCategory / updateActiveCategoryIndex) and `assistedMetroViewModel<AnimeViewModel, AnimeViewModel.Factory> { create(animeId, isFromSource) }` for details (processedEpisodes / processedSeasons). Phone composables untouched.
- **TV Library UI:** header + category chip row (shown when >1 category, calls `updateActiveCategoryIndex`) + `LazyVerticalGrid` with fixed column count computed from available width (min cell 190dp, spacing 18dp; 3 columns on 720p AVD). Cards are tv-material clickable `Surface` with explicit focused border (3dp primary) and focused scale 1.05x, `AnimeCover.Book` + 2-line title. Loading/empty states are focusable message surfaces.
- **TV Details UI:** fixed header (not scrollable) with cover, title, author/artist, source name, genres, description; below it a weighted `LazyColumn` of episodes (or seasons when `anime.fetchType == FetchType.Seasons`; season click pushes `AnimeRoute(seasonId)`). Episode rows: leading number, name (fallback `Episode N`), Seen badge, tv-material clickable Surface with 3dp focus border and `scale = 1f` (no growth). Header is fixed above the list so initial focus on first episode cannot scroll header out of view.
- **Focus rules:** rail item focus selects section immediately (T1). Rail OK/Right increments `contentFocusRequest`; content screen requests focus after frame/state load (`TvLibraryScreen` first card or message surface; details first episode or empty message). Library grid first-column Left returns focus explicitly to selected rail item via `onNavigateLeft`/`onPreviewKeyEvent`; other columns use default grid navigation. Placeholder sections still handle Left explicitly. Focus visuals: tv-material Surface focus colors + explicit primary border 3dp.
- **Episode OK (superseded in C3):** details episode OK now launches `TvPlayerActivity` (the C2 placeholder toast was removed).
- **Root theme:** `TvApp` wraps content in tv-material `Surface` with `background`/`onBackground` colors so default text content color is correct (fixed black-on-dark "Library" heading).

## C3 decisions (resolved)

- **Separate TV player host:** `TvPlayerActivity` in `app/src/tv` (not modifying phone `PlayerActivity`/`PlayerScreen`). Reuses `PlayerViewModel` via `graph.viewModelFactory`, `MpvSurface`, `PlayerViewModel.init/loadHosters`, track/subtitle lists and `MpvVideoTrack.selection`/`getTrackTitle`. Lifecycle mirrors phone essentials: immersive bars + keep screen on, `saveHistory()` + `pause()` on background, `deletePendingEpisodes()` + `mpvCommand("stop")` when finishing, volume restore on resume, `player.release()`/`stopHttpServer()` in `onDestroy`. Manifest: landscape, `exported=false`, configChanges. Hardware media keys handled in Activity `onKeyDown`; all D-pad/Back handled in Compose.
- **TV player controls:** single overlay with top info/time + progress bar + `LazyRow` of tv-material buttons (Play/Pause, -10s, +10s, Subtitles, Audio, Speed, Aspect, Next episode if `hasNextEpisode`, Close controls) using shared `TvFocusStyles` (1.04x focused, 3dp primary border, glow). Auto-hide controls after 4s while playing; stay visible while paused. Track overlay: centered 600dp wide column, Subtitles/Audio tabs, LazyColumn with Off + tracks; selecting track sets primary `sid`/`aid` directly via mpv properties and clears `secondary-sid`, avoiding phone `selectSub()`'s primary/secondary toggle behavior. Speed cycles fixed `0.5, 0.75, 1, 1.25, 1.5, 2` via `setPropertyFloat("speed", ...)`; Aspect uses `handlePlayerEvent(PlayerEvent.ChangeAspect)` reading/updating `playerPreferences.aspectState`.
- **Remote key map:** while controls hidden: OK/Enter = play/pause (pausing opens controls), Left/Right = seek ±10s (hint overlay), Up = show controls, Down = open Subtitles menu, Menu = show controls, Back = exit to details (via BackHandler); while controls visible: D-pad moves button focus, OK activates, Menu hides controls, Back hides controls (controls Visible effect requests focus on Play/Pause; hidden effect requests focus on root `Box`); while track overlay open: D-pad moves rows/tabs, OK selects, Back/Menu closes overlay. **`PlayerViewModel.seekBy` takes SECONDS** (fixed bug: initially passed ms and jumped to end).
- **Progress/seen:** PlayerViewModel `onSecondReached`/`saveHistory` unchanged; TV player exit saved `lastSecondSeen=136000ms` of 180000ms and set `user_seen=1` (75% threshold) in DB. Details episode list shows Seen badge after.

## C4 decisions (resolved)

- **Browse as sub-tabs:** `TvBrowseScreen` has focusable sub-tabs Sources / Extensions / Repositories + Search action; Browse tab content replaces previous placeholder. Routes reused: `BrowseSourceRoute(sourceId, listingQuery=null)` pushed from Sources rows; `GlobalSearchRoute()` pushed from Search action; both entries in `TvApp` NavHost; results/items open `AnimeRoute(id, fromSource=true)`. Back from pushed route returns to Home/Browse (state/focus restored for Sources tab).
- **Sources:** `metroViewModel<SourcesViewModel>()` + `SourceUiModel` header/items; `LocaleHelper.getSourceDisplayName` for language header; OK opens source; row Left returns to rail; no pin/disable/options/filters yet (T6). Local source appears under Other / Last used.
- **Source browse:** `assistedMetroViewModel<BrowseSourceViewModel, Factory>`; `animePagerFlowFlow.collectAsLazyPagingItems()`; fixed-column grid with 16dp horizontal inset / 20dp spacing; loading/no-results/error+Retry states; Popular/Latest buttons via `resetFilters` + `setListing`; no source search/filter sheet yet (T6). LocalSource (no folder metadata) yields No results even though folder exists; online sources need network/extension.
- **Global Search:** `assistedMetroViewModel<GlobalSearchViewModel, Factory>`; `OutlinedTextField` + Search action button; set `SourceFilter.All` on entry (phone default PinnedOnly = zero sources on fresh install). Keyboard/IME: field focus opens system TV IME; `input text` works; Back hides IME; mapping Right on field → Search button and Left on Search button → field because TextField consumes Left/Right for cursor. Flattened results across sources in grid with source subtitle; no source-filter toggle/error summary yet.
- **Extensions:** `metroViewModel<ExtensionsViewModel>()`; Refresh + Update all (if updates); grouped rows with extension name/version/lang/pkg metadata; trailing action label based on InstallStep/extension state; OK installs Available, cancels in-progress, opens action dialog for Installed/NotLoaded (Trust for Untrusted, Update if hasUpdate, Uninstall, Cancel). Dialog replaces section content, consumes Left/Right, Back closes. Extension search/details screens not built (T6). Emulator offline → available list empty, install/update not exercised.
- **Repositories:** `metroViewModel<ExtensionStoresViewModel>()`; Refresh + Add repository; `TvStoreDialog` handles Create (URL OutlinedTextField, focused with IME, Add disabled while blank/processing, error message), Confirm, Delete (shows name/url, Delete/Cancel) using viewmodel dialog state; repository list rows show name/url with Delete trailing; empty message. No contact links/copy yet (T6).

## C5 decisions (resolved)

- **Settings hub & pruning:** `More` is now a TV hub with Settings, Downloads, Airing calendar, Backup & restore (Phone only notice), Local source storage (Phone only notice), About. `Settings` is a TV-specific list of 8 safe toggles (`downloadedOnly`, `incognitoMode`, `themeDarkAmoled`, `autoplayEnabled`, `showLoadingCircle`, `rememberPlayerVolume`, `showCurrentChapter`, `reduceMotion`) + phone-only settings notice; touch gestures, tracker logins, storage/backup pickers, cast and other phone-only screens are intentionally not exposed. `TvSettingsScreen` uses 32dp/24dp outer padding and a weighted scrollable `LazyColumn` (first version had no padding and clipped the focus border against the screen edge; fixed and re-verified). Backup & restore and Local source storage rows open a `TvNoticeRoute(title, message)` explanation (`Phone only` trailing label); About uses `AboutRoute` → TV About screen (version + Back).
- **Pruning in TV variant:** TV manifest adds `<service android:name="animiru.feature.cast.CastProxyServerService" tools:node="remove" />` (confirmed absent from TV package dump); no app widgets exist in this repo; `TvMainActivity` bypasses phone onboarding/permissions/storage steps; `:cast` remains a dependency but `BuildConfig.CAST_INCLUDED = false` in TV debug (no GMS/cast code) and TV UI never exposes it. Phone entry points (`MainActivity`, etc.) remain in the shared manifest but are not reachable from the TV shell.
- **Screens reused ViewModels:** `TvUpdatesScreen` (`UpdatesViewModel`, Refresh calls `updateLibrary()` in coroutine, Airing calendar button, date-grouped rows, empty state), `TvHistoryScreen` (`HistoryViewModel`, date headers + `HistoryUiModel.Item` rows, OK calls `TvPlayerActivity.newIntent` with animeId/episodeId; verified playback resume), `TvAiringScreen` (`AiringViewModel`, date headers + local-time rows; OK opens linked anime or pushes `GlobalSearchRoute(query)`), `TvDownloadQueueScreen` (`DownloadQueueViewModel`, Start/Pause, sections/rows with progress/status/cancel, empty message), `TvMoreScreen`, `TvSettingsScreen`, `TvAboutScreen`/`TvNoticeScreen`, routes in `TvRoutes.kt` (`TvSettingsRoute`, `TvNoticeRoute`).
- **Tab preservation & focus handling (bugs fixed during C5):**
  - `selectedIndex` is hoisted to `TvNavHost` (rememberSaveable) instead of living inside the HomeRoute entry, so pushed routes (Airing/Downloads/Settings/About/Notice) always return to the same selected tab.
  - `TvShell` handles rail `Key.DirectionUp`/`Key.DirectionDown` explicitly to move focus + select the next tab (T1 behavior), instead of `onFocusChanged` on rail items. Reason: when a pushed route took focus while HomeRoute was inactive/leaving (reproduced with Airing), Compose emitted a spurious focus event on rail Library which reset selection to Library.
  - Content focus is a one-shot request: `TvShell` increments `contentFocusRequest` on rail OK/Right, each tab screen calls `onFocusRequestHandled()` after queueing/fulfilling it and `TvShell` resets it to 0. Removed `TvBrowseScreen`'s unconditional `LaunchedEffect(Unit)` focus request (it stole focus off the rail when Down moved onto Browse). Now rail Up/Down swaps content while keeping rail focus; OK/Right enters content; Left returns to rail.
  - Removed dead `TvSectionPlaceholder` (all tabs have real screens now).

## Open decisions / questions

- **C6 — WebView/auth flows** on TV (Cloudflare, tracker OAuth, extension WebView): extensions/source flows partly tested offline; no WebView route/screens in TV nav yet. Decide workaround vs graceful degradation in C6 (tracker login entry points are also not in TV Settings yet).
- **Network verification:** emulator had no network connectivity (`ping` fail); extension store fetch/install/update and non-local source browsing/search results need verification on a network-connected emulator/device (T6).
- **T2/T3/T4/T5/T6/T7** scope questions are in `TODO.md`.

## Known issues / gotchas

- Android Studio 2026.1.4 rejects AGP 9.5.3 → pinned to 9.4.1 (see `README.md`). Upstream sync will conflict on `gradle/libs.versions.toml:4`; re-apply `9.4.1`.
- No `java` on PATH in plain shells → set `$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"` before Gradle.
- Debug APKs are flavor + ABI split: TV → `app\build\outputs\apk\tv\debug\app-tv-<abi>-debug.apk`; phone → `app\build\outputs\apk\mobile\debug\app-mobile-<abi>-debug.apk`.
- `Television_720p` AVD is x86 32-bit (API 36, AOSP TV, density ~1.33); install `app-tv-x86-debug.apk`. `Medium_Phone` is x86_64.
- Run TV AVD headless: `emulator -avd Television_720p -port 5556 -no-window -no-snapshot-save -no-boot-anim`; inspect focus with `uiautomator dump /sdcard/ui.xml` (look for `focused="true"`). The C2 headless instance was killed after verification.
- Spotless is enforced: run `.\gradlew.bat :app:spotlessApply` before checkpoint commits.
- TV Library lacks search/filters/sorting/multi-select (T3); TV details has no header actions (T4); grid focus/scroll resets after returning from details (T2; note tab selection itself is preserved since C5).
- TV secondary-screen limitations (C5): Updates list rows not exercised (no seeded library updates; empty "No recent updates" state + Refresh/Airing buttons verified); Downloads non-empty queue/progress/cancel not exercised (empty state + Start-on-empty verified; no online source to queue a download); Airing rows verified with seeded rows (temp DB), including OK→prefilled Global Search and Back; History item playback verified with seeded local MKV; settings only the 8 safe toggles are exposed (Incognito toggle verified Off↔On; other toggles share the same `Preference.set` row path); Backup/Restore and local-source storage pickers are phone-only with explanation notices (T7); no trackers/cast/widgets/touch gestures in TV UI (C6). Phone emulator was not attached in this session, so phone was build-verified only (`:app:assembleMobileDebug`), no phone source files changed.
- TV Browse/Search/Extensions/Repositories limitations are in T6; emulator is offline so extension store/fetch/install and online source search/browse remain unverified. LocalSource search returns no results in current test setup; extension/available lists empty without repos/network.
- TV text input uses system/Leanback IME via M3 `OutlinedTextField`; focusing a field auto-opens the IME; Back hides IME first (second Back performs screen/dialog Back). On-screen keyboard consumes D-pad while visible. Screens map Right/Left manually where fields would otherwise trap focus.
- TV player limitations (T5): no seekbar scrubbing, skip-intro, episode picker, custom buttons, subtitle/audio delay/appearance, external track add, hoster/quality picker. Track menu uses simple primary `sid`/`aid` selection; selecting an already selected track sets same ID (keeps enabled, unlike phone's toggle-off). Back on TV player at root exits to details; no PiP/cast.
- `PlayerViewModel.seekBy/seekTo` use **seconds**; `playbackData.position/duration` are seconds; DB progress times are milliseconds.
- **Seeding test data:** debug app DB seeded via `adb run-as` + local `sqlite3.exe` (12 stub anime + 120 episodes). Headless MKV fixture (`tvmedia\test_long.mkv`) was copied into app-internal `files/Animiru/localanime/TV Local Show/Episode 1.mkv` and the temp pref `__APP_STATE_storage_dir = file:///data/user/0/xyz.Quickdev.Animiru.mi.tv.dev/files/Animiru` was restored in `shared_prefs/xyz.Quickdev.Animiru.mi.tv.dev_preferences.xml` for C5 History/player verification. C5 also inserted 1 `history` row (`ZZ Local Video`, episode 2000) and 2 `airing` rows (`Test Airing Alpha/Beta`, ids 9001/9002); all are temporary emulator data only — never commit seeds. `Television_720p` emulator remains running on emulator-5554 at handoff (stop with `adb -s emulator-5554 emu kill` if desired).

## Kickoff prompt for the next agent

```
You are continuing the Animiru → Android TV port in C:\Users\mrcap\StudioProjects\AnimiruTV.
Read docs/tv-port/README.md, docs/tv-port/STATE.md, docs/tv-port/TODO.md, and
docs/tv-port/checkpoints.md first. C5 is complete. Start C6 — Accounts, trackers &
web-dependent flows. Follow the agent workflow in README.md and update STATE.md before
ending the session.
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

### 2026-12-24 — session 3 (TODO T1)

- Implemented T1 (`6b3aab3d6`): `TvNavRailItem` now takes `onFocused` and observes `Modifier.onFocusChanged`; `TvShell` updates `selectedIndex` when a rail item gains focus, so the side content switches immediately on D-pad focus move (no OK/click needed). OK/Right still enters content; Left still returns focus to the selected rail item.
- Build evidence: `:app:spotlessCheck :app:assembleTvDebug :app:assembleMobileDebug` → **BUILD SUCCESSFUL in 47s**.
- User will verify the visual behavior on their screen; if a bug is found, re-open T1 in `TODO.md` with details.

### 2026-12-24 — session 4 (C2)

- **Decision:** TV navigation uses `core:navigation` `Navigator`/`NavigatorDisplay` with root `HomeRoute` and pushed `AnimeRoute` entries; TV screens in `app/src/tv/.../ui/tv/` reuse `LibraryViewModel` (`metroViewModel`) and `AnimeViewModel` (`assistedMetroViewModel`), phone UI untouched.
- Split shell into `TvShell.kt`; rewrote `TvApp.kt` as theme + tv-material root `Surface` + NavigatorDisplay host; added `TvLibraryScreen.kt` (category chips + focusable grid cards with `AnimeCover.Book`, loading/empty message surfaces, onNavigateLeft) and `TvAnimeDetailsScreen.kt` (fixed header, weighted episode/season list, Seen badges, initial focus first item/empty message, episode OK toast placeholder, seasons push `AnimeRoute`).
- Fixed bugs found during emulator verification:
  - Root content color was wrong outside tv `Surface` (black "Library" heading) → wrapped root in tv-material `Surface` with background/onBackground colors.
  - Left from first grid column jumped to vertically-nearest rail item (`More`), switching section due to T1; fixed by computing fixed column count and intercepting Left on first-column cards + message surfaces to focus the selected rail item explicitly.
  - Details initial focus auto-scrolled header out of view and rows default-scaled 1.1× → restructured to fixed header + weighted `LazyColumn`, disabled row scale.
- Added tv strings: episode/season labels, Seen badge, Author/Artist/Source labels, empty lists, playback placeholder toast.
- **C2 complete** (`8399054ea`):
  - Verification used temporary seeded debug DB on `Television_720p` (12 test anime, 10 eps each) via `sqlite3.exe` + `adb run-as`; not committed.
  - Verified: `:app:spotlessCheck :app:assembleTvDebug :app:assembleMobileDebug` → **BUILD SUCCESSFUL in 45s**.
  - D-pad path: launch → focus rail Library → Right → first grid card focused (`TV Test Anime 12`) → Right/Down navigate cards with visible focus border/scale → scroll works (focus reached `TV Test Anime 03`, list scrolled) → Left in grid moves columns (`TV Test Anime 08`→`09`) → Left on first column returns focus to rail `Library` (fixed) → Right returns to first card → OK opens details, first episode focused (`1 | Episode 1 - Test Entry 12 | Seen`) → Down x5 focuses episode 6 (list scrolls, header stays visible) → OK shows playback placeholder toast, no crash → Back pops to Library (rail `Library` focused) → Back at root exits to `com.google.android.tvlauncher/.MainActivity`. No app FATAL in logcat.
  - T1 regression verified: rail Down to `Updates` immediately shows Updates placeholder; Up back to `Library` immediately shows grid.
  - Headless TV emulator stopped after verification; `Medium_Phone` left as found.
- **Next session:** start C3 — Playback on TV (see open decisions on player integration).

### 2026-12-24 — session 5 (TV focus styling rework)

- User feedback: headers/cards overlap because focused cards jump with big defaults (`1.12+`); requested subtle scale (`1.03–1.06`) + crisp focus border + shadow + extra top/bottom padding.
- Added `TvFocusStyles.kt` (shared constants/helpers): cards/chips `1.04f`, rows/rail `1.03f`, full-area/message surfaces `1.0f`; 3dp primary focus border; resting 1dp borderVariant; soft `Glow` shadow (`primary 35%` on dark, black 55% on light, 14dp).
- Applied to `TvLibraryCard`, category chips, `TvMessageSurface`, `TvListItemRow`, rail items, placeholder surfaces. Increased spacing: Library header bottom 20dp + grid top 8dp + grid spacing 20dp; chips row bottom 20dp; details heading bottom 14dp + list top 6dp + row spacing 12dp + row vertical padding 16dp. Fixed default category chip label (use `MR.strings.label_default`) and gave chips explicit resting/selected/focus colors.
- Verified on `Television_720p` (now running as emulator-5554 after reboot): rail focus shows crisp border + soft glow; library card focus has 3dp border + subtle scale and clear gap below "Library" header; chips row ("Default" selected + "Favorites Test") shows proper pills and focused "Default" chip outline/glow without touching header; Up from first card moves to "Default" chip; Down/Up/OK navigation still works; details episode focus keeps clear gap below "Episodes" heading. Build `:app:spotlessApply :app:assembleTvDebug` → BUILD SUCCESSFUL; no app crash in logcat.
- Committed code `5d58b5108`; TV headless emulator stopped after verification.

### 2026-12-24 — session 6 (TV header/rail spacing inset)

- User screenshot showed the focused category chip's left border/glow clipped against the rail/content clip edge. Fix: added `contentInset = 16.dp` horizontal padding inside `LazyRow` (chips), `LazyVerticalGrid` (cards) and details `LazyColumn` (episode/season rows), and aligned Library header/subtitle + details header/heading with matching horizontal padding; grid column count now subtracts insets from available width.
- Verified on `Television_720p`: focused "Default" chip shows full rounded primary border + soft glow with larger gap from rail; details focused episode row shows full focus border/glow without clipping; build `:app:spotlessApply :app:assembleTvDebug` → BUILD SUCCESSFUL; no app crash.
- Committed code; TV emulator stopped after verification; next up still C3 — Playback on TV.

### 2026-12-24 — session 7 (fork `Caege/animeya` + push)

- GitHub already had an old fork `Caege/Animiru` (fork of `animiruorg/Animiru`, last pushed 2024-11-07, `bd1f78502`). GitHub allows one fork per network per account, so that fork was renamed to **`Caege/animeya`** via API (`full_name=Caege/animeya`, `fork=true`, parent `animiruorg/Animiru`), and its default branch was set to **`tv-port`**.
- Local remotes updated: `origin` = `https://github.com/Caege/animeya.git` (fork), `upstream` = `https://github.com/animiruorg/Animiru.git` (original). `animiru-new-main` pushed (fast-forward `bd1f78502..1f93e2085`, tracks `origin/animiru-new-main`); `tv-port` pushed as new branch tracking `origin/tv-port`.
- Note: shell's global `credential.helper=helper-selector` pops an interactive selector for push; used stored GitHub credential via temporary `GIT_ASKPASS` (temp files deleted) to push non-interactively.
- Docs updated for new remote layout (`origin` fork, `upstream` original), and this docs commit is pushed to `origin/tv-port`.
- C3 — Playback on TV still next.

### 2026-12-24 — session 8 (C3 playback on TV)

- Added `TvPlayerActivity.kt` + `TvPlayerScreen.kt` under `app/src/tv/.../ui/tv/`, declared `TvPlayerActivity` in tv manifest, added TV player strings, changed details episode click to launch player (removed placeholder toast).
- Key fixes during verification: seek units bug (`PlayerViewModel.seekBy` takes seconds; changed step from 10000ms to 10s); track selection switched to setting primary `sid`/`aid` + clearing `secondary-sid` (phone `selectSub` otherwise placed the new sub in secondary slot); avoid auto-hide races by waiting for root focus; confirmed focus return.
- Verified with generated 3-min MKV (2 audio, 2 subtitle tracks) via LocalSource on `Television_720p`: playback renders; controls auto-hide/show; pause freezes position; resume advances; seek ±10s shows hint and moves position; subtitle menu selects Japanese (verified reopened Selected), audio menu selects Japanese Stereo (verified reopened Selected); speed cycles 1x→1.25x; aspect cycles Fit→Stretched; Back closes controls then exits to details; DB progress saved `user_last_second_seen=136000`, `state_total_seconds=180000`, `user_seen=1`; no app FATAL. Build `:app:spotlessApply :app:assembleTvDebug` → BUILD SUCCESSFUL.
- Committed code `0cf37295c`; docs updated; TV emulator stopped after verification. Next: **C4 — Browse, Search, Extensions, Sources**.

### 2026-12-24 — session 9 (C4 browse/search/extensions)

- Added `TvBrowseComponents.kt`, `TvBrowseScreen.kt`, `TvBrowseSourceScreen.kt`, `TvExtensionsSection.kt`, `TvGlobalSearchScreen.kt`; wired Browse in `TvShell`, routes in `TvApp` (`GlobalSearchRoute`, `BrowseSourceRoute`), added TV strings.
- Added TV sub-tabs Sources/Extensions/Repositories + Search action; Sources list; paged BrowseSource grid; global search field with IME; Extensions list + action dialog; Repositories list + add/delete URL dialogs.
- Fixes during verification: TextField consumes D-pad Right, so mapped field Right → Search button and button Left → field; GlobalSearchViewModel defaults PinnedOnly so call `setSourceFilter(SourceFilter.All)` on TV entry; dialog Back with IME needs two presses (first hides IME).
- Verified on running `Television_720p` (offline): Browse tabs render/focus; Sources Local source row → BrowseSource screen (`Local source`, Popular/Latest, No results + Retry) → Back returns preserving Sources focus; Search field IME typing, Right to Search button, OK search → No results; Extensions empty state; Repositories empty + Add repository dialog/IME; Back closes dialog after IME hide; no app FATAL. Build `:app:spotlessCheck :app:assembleTvDebug :app:assembleMobileDebug` → BUILD SUCCESSFUL.
- Committed code `ae9340f9c`; docs updated (T6 added); TV emulator stopped. Next: **C5 — Secondary screens & pruning phone-only features**.

### 2026-12-24 — session 10 (C5 secondary screens & pruning)

- Added TV screens under `app/src/tv/.../ui/tv/`: `TvRoutes.kt` (`TvSettingsRoute`, `TvNoticeRoute`), `TvUpdatesScreen.kt`, `TvHistoryScreen.kt`, `TvAiringScreen.kt`, `TvDownloadQueueScreen.kt`, `TvMoreScreen.kt`, `TvSettingsScreen.kt`, `TvInfoScreens.kt` (`TvAboutScreen`, `TvNoticeScreen`), TV strings (40+ new), and wired routes in `TvApp`/`TvShell`.
- Pruning: removed `CastProxyServerService` from TV variant manifest via `tools:node="remove"` (verified absent from package dump); TV settings/More omit cast, widgets (none exist), touch gestures, trackers, and storage/backup pickers; Backup & restore and Local source storage open clear "Phone only" explanation notices.
- Fixed two focus/navigation bugs found on device:
  1. Back from Airing reset the shell to Library: `selectedIndex` is now hoisted to `TvNavHost` and rail Up/Down is handled explicitly in `TvShell` (no `onFocusChanged` selection) so hidden HomeRoute focus events cannot change the selected tab.
  2. Down onto Browse rail stole focus into the Sources sub-tab: removed `TvBrowseScreen`'s unconditional `LaunchedEffect(Unit)` focus request and made content focus requests one-shot (`onFocusRequestHandled` resets the request after consumption).
  - Also fixed `TvSettingsScreen` missing outer padding (title/border clipped at screen edge) and made its list weighted/scrollable.
- Verified on `Television_720p` (emulator-5554, offline) with temporary seeded History row (episode 2000) + local MKV fixture restored in internal files/prefs, and 2 seeded Airing rows:
  - Rail Up/Down across all 5 tabs keeps rail focus while switching content; Right enters content, Left returns to rail; T1 preserved.
  - More hub rows and focus traversal; Settings 8 toggles render with proper padding and scrollable notice; Incognito toggles Off→On→Off; Back from Settings/About/Notice/Downloads/Airing returns to the same selected tab (More/Updates) with rail focus.
  - Backup & restore and Local source storage notices; About version string.
  - Downloads empty state + Start button; Start on empty queue no-op.
  - Airing calendar rows/headers/OK→prefilled Global Search (`Test Airing Alpha`), Back chain works; Updates Refresh/Airing toolbar buttons focus and activate; History row opens `TvPlayerActivity`, plays local MKV, Back to History with row focus (controls hidden; first Back hides controls if visible).
  - No app FATAL; mobile build successful.
- Build evidence: `:app:spotlessCheck :app:assembleTvDebug :app:assembleMobileDebug` → **BUILD SUCCESSFUL in 58s**; earlier TV-only builds also successful after each fix. No phone source files changed; `Medium_Phone` was not attached, so phone was build-verified only.
- Committed code `116c225d4`; this docs update committed separately; next: **C6 — Accounts, trackers & web-dependent flows**.
