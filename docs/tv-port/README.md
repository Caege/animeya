# Animiru → Android TV Port — Working Documentation

Single source of truth for porting Animiru (phone-first anime app) to Android TV.
Written so a fresh agent/session can resume at any checkpoint with **zero prior context**.

## Read these first

1. `../../AI_HANDOFF.md` — concise AI agent handoff (status, environment, fixes, next steps).
2. `STATE.md` — current checkpoint, what is done, next kickoff prompt, open questions.
3. `checkpoints.md` — scope and acceptance criteria for each checkpoint.
4. This file — strategy, constraints, workflow.
5. `BUILD_COMMANDS.md` — copy-paste build/install/emulator/D-pad command cheat sheet.
6. `TODO.md` — tracked follow-ups/backlog items (e.g. T1).
7. `../../TV-README.md` — user-facing guide for the Animiru TV build.
8. `TV_WEBVIEW_NAVIGATION.md` — TV WebView D-pad spatial navigation, DOM focus, synthetic tap/IME, limitations, and pitfalls.
9. `../../AGENT.md` - AI agent workflow, verification gates, and step-based commit/push policy.
10. `PHONE_SETTINGS_AUDIT.md` - phone Settings audit (v0.20.1.2) with per-setting TV port decisions and rollout plan.

## Project facts

- **Remotes:** `origin` = fork <https://github.com/Caege/animeya.git>; `upstream` = original <https://github.com/animiruorg/Animiru.git>. Branch `animiru-new-main` mirrors upstream; TV work lives on `tv-port` (pushed to `origin`). Pull upstream changes with `git fetch upstream` / merge `upstream/animiru-new-main`.
- **Baseline commit:** `1f93e2085` (Add airing calendar #293), fetched 2026-12-24.
- **Architecture:** single-activity Jetpack Compose app. `:app` holds almost all UI **and ViewModels**; reusable non-UI code lives in `:domain`, `:data`, `:source-api`, `:source-local`, `:core:*` (`archive`, `common`, `metro`, `navigation`), `:i18n*`, `:presentation-core`, `:icons:*`, `:cast`.
- **Stack:** Kotlin 2.5.0, Compose BOM 2026.12.00, Metro DI (`libs.plugins.metro`), Gradle wrapper 9.9.3, minSdk 26, compileSdk 37.2, targetSdk 36.
- **App ids:** phone `xyz.Quickdev.Animiru.mi` (debug `.dev`); TV flavor adds `.tv` → `xyz.Quickdev.Animiru.mi.tv` (debug `.tv.dev`).
- **Host IDE:** Android Studio 2026.1.4 (`AI-261.26222.65.2614.16379836`), which supports AGP up to **9.4.1**.
- **AGP pin (local-only deviation):** `gradle/libs.versions.toml` line 4 is `android-gradle = "9.4.1"` while upstream is `9.5.3`. Re-apply after every upstream merge until Studio supports 9.5.x. **Do not bump it or the Gradle wrapper.**
- **AVDs available:** `Television_720p` (x86 32-bit, API 36, AOSP TV image, `sdk_google_atv_x86`) and `Medium_Phone` (x86_64 phone).
- **Reference only:** `upstream/animiru-tv-main` - stale (March 2026) TV experiment (TV nav rail, TV navigation drawer, `strings-tv.xml`, removed external-player option). Useful for ideas; **do not branch from or merge it**.

## Locked strategy

1. **Stay in this repo as a single codebase** — not a separate project. Reuse domain/data/sources/trackers/backup/player; keep merging `upstream/animiru-new-main`.
2. **Isolate TV UI** — no `isTv` sprinkles through phone screens. TV code lives in its own source set/packages; phone behavior must not regress.
3. **Separate TV entry point** — a `LEANBACK_LAUNCHER` entry point with its own nav shell, sharing ViewModels/data/players with the phone app.
4. **UI stack** — Compose for TV `androidx.tv:tv-material:1.1.0` (verified in C1 with Compose BOM 2026.12.00 / Kotlin 2.5.0). App theme colors are mapped from `TachiyomiTheme`'s Material 3 scheme into tv-material's `darkColorScheme`/`lightColorScheme`.
5. **Branching** — TV work on `tv-port` (from `animiru-new-main`), pushed to fork `origin` (`Caege/animeya`). Merge `upstream/animiru-new-main` at checkpoints when practical; keep conflicting edits confined to a few files (AGP pin, version catalogs, manifests).
6. **Non-goals on TV** — Chromecast/cast module, phone widgets, touch gesture overlays, external-player integration.

## Current implementation (after C2-C7)

- **Flavor:** `device` dimension in `app/build.gradle.kts` with `mobile` (default) and `tv` (`applicationIdSuffix = ".tv"`). TV build = `:app:assembleTvDebug`, phone build = `:app:assembleMobileDebug`.
- **Source sets:**
  - `app/src/main/AndroidManifest.xml` — shared manifest; `MainActivity` launcher intent-filter was moved out of `main`.
  - `app/src/mobile/AndroidManifest.xml` — phone `LAUNCHER` intent-filter on `MainActivity`.
  - `app/src/mobile/…` currently only has the manifest; phone UI stays in `main` (unchanged).
  - `app/src/tv/AndroidManifest.xml` - `leanback` required, `touchscreen` not required, `android:banner="@drawable/tv_banner"`, `android:label="@string/tv_launcher_name"` (`Animiru TV`) with `tools:replace="android:label"`, `TvMainActivity` with `LAUNCHER` + `LEANBACK_LAUNCHER`, landscape `TvPlayerActivity` (`exported=false`), `tools:node="remove"` for `animiru.feature.cast.CastProxyServerService` (cast service absent from TV APK; `BuildConfig.CAST_INCLUDED=false` in default TV builds), and `tools:node="remove"` for phone `TrackLoginActivity` replaced by `.ui.tv.TvTrackLoginActivity` with the same `animiru://*-auth` VIEW/BROWSABLE intent filters (external-browser OAuth redirect returns to `TvMainActivity`).
  - `app/src/tv/java/eu/kanade/tachiyomi/ui/tv/TvMainActivity.kt` - `BaseActivity`, `setComposeContent { TvApp() }` (skips phone onboarding/permission/storage steps).
  - `app/src/tv/java/eu/kanade/tachiyomi/ui/tv/TvWelcomeScreen.kt` - 3-step first-run TV onboarding (banner, step counter, Next/Get started, Back button, remote Back returns previous page; sets `shownOnboardingFlow` on finish).
  - `app/src/tv/java/eu/kanade/tachiyomi/ui/tv/TvApp.kt` - tv-material theme wrap (app M3 colors → tv `ColorScheme`), root `Surface` with `onBackground` content color, first-run gate (`basePreferences.shownOnboardingFlow`; shows `TvWelcomeScreen` until completed), and the TV nav host: `rememberNavigator(HomeRoute)` + `NavigatorDisplay` (saveable + ViewModelStore decorators), `LocalNavigator` provided, entries `HomeRoute -> TvShell`, `AiringRoute -> TvAiringScreen`, `DownloadQueueRoute -> TvDownloadQueueScreen`, `TvSettingsRoute -> TvSettingsScreen`, `TvTrackersRoute -> TvTrackersScreen`, `TvOAuthRoute -> TvOAuthScreen`, `TvWebPageRoute -> TvWebPageScreen`, `AboutRoute -> TvAboutScreen`, `TvNoticeRoute -> TvNoticeScreen`, `AnimeRoute -> TvAnimeDetailsScreen`, `GlobalSearchRoute -> TvGlobalSearchScreen`, `BrowseSourceRoute -> TvBrowseSourceScreen`; selected rail tab `selectedIndex` is hoisted here as `rememberSaveable` so pushed routes return to the same tab.
  - `app/src/tv/java/eu/kanade/tachiyomi/ui/tv/TvShell.kt` — nav rail shell with the five `TopLevelRoute` tabs (`TABS`), explicit D-pad Up/Down handling on rail items (moves focus + selects tab immediately, T1), OK/Right requests one-shot content focus, Left from content returns to rail focus; real content for all five tabs (Library, Updates, History, Browse, More).
  - `app/src/tv/java/eu/kanade/tachiyomi/ui/tv/TvLibraryScreen.kt` — TV Library using `metroViewModel<LibraryViewModel>()`: header, category chips when >1 category (calls `updateActiveCategoryIndex`), `LazyVerticalGrid` of focusable cards (tv `Surface` clickable with focus border/scale, `AnimeCover.Book`, title), loading/empty message surfaces, first-column Left returns focus to the selected rail item (returns `onNavigateLeft`), Right/OK from rail focuses the first card.
  - `app/src/tv/java/eu/kanade/tachiyomi/ui/tv/TvAnimeDetailsScreen.kt` — TV details using `assistedMetroViewModel<AnimeViewModel, AnimeViewModel.Factory>` (`create(animeId, isFromSource)`): fixed header (cover, title, author/artist, source name, genres, cleaned description) above a weighted episode list (or seasons list for `FetchType.Seasons`; season click pushes `AnimeRoute(seasonId)`); episode rows focusable with number, title, Seen badge; initial focus on first episode (or empty message). Episode OK launches `TvPlayerActivity.newIntent(context, animeId, episodeId)`. Back via remote pops details → library, Back at root exits to launcher.
  - `app/src/tv/java/eu/kanade/tachiyomi/ui/tv/TvPlayerActivity.kt` — TV player host: reuses `PlayerViewModel` (`graph.viewModelFactory`), `init(animeId, episodeId, hostList="", hostIndex=-1, vidIndex=-1)` then `loadHosters(...)`, collects `eventFlow` (Finish/errors/toasts), lifecycle (`onStart` immersive + KEEP_SCREEN_ON, `onPause` saveHistory + pause or delete pending episodes/stop when finishing, `onResume` volume restore, `onDestroy` `player.release()` + `stopHttpServer()`), handles hardware media keys (`MEDIA_PLAY_PAUSE/PLAY/PAUSE/STOP`, `SPACE`). No PiP/cast/Discord.
  - `app/src/tv/java/eu/kanade/tachiyomi/ui/tv/TvPlayerScreen.kt` — fullscreen `MpvSurface` + TV overlay: auto-hide controls after 4s while playing (stay visible when paused); focusable button row (Play/Pause, -10s, +10s, Subtitles, Audio, Speed cycle, Aspect cycle, Next episode when available, Close controls); top title/episode/time + progress bar; track overlay with Subtitles/Audio tabs, Off + track rows, Selected marker (sets primary `sid`/`aid` directly and clears `secondary-sid`); center hint for seek/speed. Remote keys: controls hidden → OK play/pause (pausing shows controls), Left/Right seek ±10s (`TV_SEEK_STEP_SECONDS = 10`; `PlayerViewModel.seekBy` takes SECONDS), Up shows controls, Down opens Subtitles tracks, MENU shows controls; controls visible → D-pad navigates buttons (Up/Down consumed), OK activates, MENU hides; track menu → D-pad navigates rows/tabs; BackHandler closes track menu → hides controls → exits to details.
  - `app/src/tv/res/values/strings.xml` — TV-only Android strings (app title, episode/season labels, detail labels, TV player controls/track menu labels, browse/search/extension/repository labels, updates/history/airing/downloads/more/settings/about/notice labels).
  - `app/src/tv/res/drawable-xhdpi/tv_banner.png` — 320×180 TV banner.
  - `app/src/tv/java/eu/kanade/tachiyomi/ui/tv/TvFocusStyles.kt` — shared TV focus styling (`TvFocus` constants, `TvCardShape`/`TvRowShape`/`TvPillShape`/`TvMessageShape`, `tvRestingBorder`, `tvFocusBorder`, `tvFocusGlow`).
  - `app/src/tv/java/eu/kanade/tachiyomi/ui/tv/TvBrowseComponents.kt` — shared TV browse widgets: `TvActionButton`, `TvFocusableRow`, `TvAnimeGridCard` (cover + title + optional source subtitle), `TvTextField`, `TvEmptyMessage` (optional Retry action).
  - `app/src/tv/java/eu/kanade/tachiyomi/ui/tv/TvBrowseScreen.kt` — TV Browse tab with sub-tabs Sources / Extensions / Repositories + Search action (pushes `GlobalSearchRoute`); `TvSourcesSection` uses `metroViewModel<SourcesViewModel>()` and renders language headers + focusable source rows (OK opens `BrowseSourceRoute(source.id, null)`; Left returns to rail); `TvBrowseTab` remembered saveable; focus enters content only on explicit rail OK/Right (no unconditional initial focus steal).
  - `app/src/tv/java/eu/kanade/tachiyomi/ui/tv/TvExtensionsSection.kt` — Extensions / Repositories sections using `metroViewModel<ExtensionsViewModel>()` / `metroViewModel<ExtensionStoresViewModel>()`: Refresh + Update all toolbar; grouped extension rows with install/update/cancel/error states; action dialog for Installed (Update if available, Uninstall) / NotLoaded Untrusted (Trust, Uninstall); repository list with Refresh + Add repository dialog (URL `OutlinedTextField` with system IME) and Delete confirmation. Dialogs replace section content while open and consume Left/Right so focus stays inside.
  - `app/src/tv/java/eu/kanade/tachiyomi/ui/tv/TvBrowseSourceScreen.kt` - pushed TV source browser using `assistedMetroViewModel<BrowseSourceViewModel, Factory> { create(sourceId, listingQuery) }`: header with source name + Popular/Latest tv buttons + `Source page` button for `AnimeHttpSource.getHomeUrl()` (pushes `TvWebPageRoute`), `viewModel.animePagerFlowFlow.collectAsLazyPagingItems()` in a fixed-column `LazyVerticalGrid` of `TvAnimeGridCard` (same 16dp inset/20dp spacing as Library), loading/error(Retry)/empty messages; OK opens `AnimeRoute(anime.id, fromSource = true)`; StubSource shows source-not-installed message.
  - `app/src/tv/java/eu/kanade/tachiyomi/ui/tv/TvGlobalSearchScreen.kt` — TV global search using `assistedMetroViewModel<GlobalSearchViewModel, Factory> { create(initialQuery, null) }`: `OutlinedTextField` (system IME; IME search action triggers) + Search button; maps Right on field → Search button and Left on button → field (TextField otherwise eats Left/Right cursor); forces `viewModel.setSourceFilter(SourceFilter.All)` because phone default PinnedOnly yields zero sources on fresh TV install; flattens `SearchItemResult.Success` across sources into a focusable grid of `TvAnimeGridCard` with source subtitle; clicking opens `AnimeRoute(anime.id, fromSource = true)`; status messages for prompt/searching/no-result.
  - `app/src/tv/java/eu/kanade/tachiyomi/ui/tv/TvUpdatesScreen.kt` — Updates tab using `metroViewModel<UpdatesViewModel>()`: header + Refresh (`updateLibrary()` in coroutine) + Airing calendar button, date-grouped episode rows (episode update opens `AnimeRoute`), loading/empty states.
  - `app/src/tv/java/eu/kanade/tachiyomi/ui/tv/TvHistoryScreen.kt` — History tab using `metroViewModel<HistoryViewModel>()`: date headers + rows (title + episode number); OK launches `TvPlayerActivity` for that anime/episode; loading/empty states.
  - `app/src/tv/java/eu/kanade/tachiyomi/ui/tv/TvAiringScreen.kt` — pushed Airing calendar using `metroViewModel<AiringViewModel>()`: date headers + rows with local airing time/type; OK opens library anime if linked, else pushes `GlobalSearchRoute(searchQuery = title)`; empty state.
  - `app/src/tv/java/eu/kanade/tachiyomi/ui/tv/TvDownloadQueueScreen.kt` — pushed Downloads queue using `metroViewModel<DownloadQueueViewModel>()`: header + Start/Pause button, grouped queue rows with live status/progress and OK-to-cancel, empty message.
  - `app/src/tv/java/eu/kanade/tachiyomi/ui/tv/TvMoreScreen.kt` - More hub tab: Settings, Trackers, Downloads, Airing calendar, Backup & restore (`Phone only` → notice), Local source storage (`Phone only` → notice), About.
  - `app/src/tv/java/eu/kanade/tachiyomi/ui/tv/TvSettingsScreen.kt` - TV settings list (8 safe toggles: Downloaded only, Incognito mode, AMOLED dark theme, Auto play next episode, Show loading circle, Remember player volume, Show current chapter, Reduce motion) + phone-only settings notice; 32dp/24dp outer padding, weighted scrollable list.
  - `app/src/tv/java/eu/kanade/tachiyomi/ui/tv/TvInfoScreens.kt` - `TvAboutScreen` (version + Back) and `TvNoticeScreen(title, message, Back)` used for phone-only features.
  - `app/src/tv/java/eu/kanade/tachiyomi/ui/tv/TvRoutes.kt` - serializable `TvSettingsRoute`, `TvNoticeRoute(title, message)`, `TvTrackersRoute`, `TvOAuthRoute(trackerId, title, authUrl)` and `TvWebPageRoute(title, url)` nav keys.
  - `app/src/tv/java/eu/kanade/tachiyomi/ui/tv/TvTrackersScreen.kt` - Trackers screen listing MyAnimeList, AniList, Kitsu, Shikimori, Simkl, Bangumi, Hikka with live `isLoggedInFlow` state, username + Sign in/Sign out labels; Kitsu credentials dialog (`TvKitsuLoginDialog`: masked password, TV IME, explicit D-pad focus order, error text) and sign-out confirm dialog (`TvTrackerLogoutDialog`); OAuth trackers call `onOpenOAuth` with URL from `trackerOAuthUrl(...)` (phone URL builders).
  - `app/src/tv/java/eu/kanade/tachiyomi/ui/tv/TvWebView.kt` - shared TV WebView stack: `TvNavigableWebView` intercepts D-pad in `dispatchKeyEvent`, runs injected JS spatial navigation over visible focusable/editable elements plus non-semantic clickable extras (`cursor:pointer` + text, `tabindex="-1"` when focused - e.g. AniList `<div class="submit">Login</div>`), calls `WebView.requestFocus()` only when `!hasFocus()` (avoids MyAnimeList DOM focus reset), tags focus with `data-tv-focus="1"` + injected blue outline CSS, and on OK/Enter dispatches a synthetic tap at editable coordinates to open the TV IME (or JS-clicks buttons/links); `TvWebViewContent`; `TvOAuthScreen` (in-app OAuth WebView, intercepts `animiru://<tracker>-auth` redirects, parses token/code/reference, calls tracker login, success toast + pop, failure/network error panels with Retry/Back); `TvWebPageScreen` (generic source web page with shared cookies, error panel + Retry/Back). Detailed reference: `TV_WEBVIEW_NAVIGATION.md`. `TvWebViewNav` debug logging remains in `TvWebView.kt`.
  - `app/src/tv/java/eu/kanade/tachiyomi/ui/tv/TvTrackLoginActivity.kt` - extends `TrackLoginActivity`, overrides `returnToSettings()` to open `TvMainActivity` (TV-safe external-browser OAuth redirect target).
- **Back behavior:** NavigatorDisplay pops details/routes → previous screen; selected rail tab is preserved across pushed routes (hoisted in `TvNavHost`), Back at root exits to the TV launcher. In TV player, Back closes the track menu → hides controls → exits to details/History (progress saved via `PlayerViewModel.saveHistory()` / `updateEpisodeProgress`). Content focus requests are one-shot so rail Up/Down changes content while focus stays on the rail; OK/Right enters content.
- **TV player UX:** works with only a remote. Primary keys while controls hidden: OK play/pause (pausing shows controls), Left/Right ±10s with on-screen hint, Up show controls, Down open Tracks (Subtitles default; Audio via controls/tab), MENU show controls, Back closes overlays/controls then exits. Not yet exposed on TV: seekbar scrubbing, skip-intro, episode picker, subtitle/audio delay settings, custom buttons, hoster/quality picker (T5).
- **C3 verification note:** tested with a locally seeded `LocalSource` anime (`ZZ Local Video`, internal `files/Animiru/localanime` storage dir set via temporary prefs edit) and a generated MKV (2 audio tracks + 2 subtitle tracks, 3 min) on `Television_720p`; seeded DB/prefs are temporary emulator data, not in the repo.
- **C4 verification note:** emulator had no network, so extension install/update and non-local source results could not be exercised; UI states verified were Sources list (Local source), BrowseSource header Popular/Latest + empty/no-results Retry state, Back returning to Browse preserving focus, Browse sub-tab navigation, Extensions empty state + Refresh, Repositories empty state + Add repository dialog (text field opens system IME; Back hides IME first, second Back closes dialog), and Global Search field/IME/typing/Search button → "No results found". `GlobalSearchViewModel` defaults to PinnedOnly, so TV screen calls `setSourceFilter(SourceFilter.All)`. Extension install/update on network device remains to be verified (T6).
- **C5 verification note (offline emulator, temporary seeded History + Airing rows + local MKV restored):** rail Up/Down over all tabs switches content while keeping rail focus; Right/OK enters content and Left returns to rail; Back from pushed routes preserves selected tab; More/Settings/About/notice/Downloads/Airing/Updates/History screens verified with D-pad focus dumps and screenshots (`tv_c5_*.png`); Incognito toggle Off↔On verified; Downloads empty + Start safe; Airing row OK opens prefilled Global Search; History row launches TV player and Back returns to History; no app FATAL. Not exercised: Updates list rows (no library updates), non-empty Downloads queue, Airing linked-library anime navigation, all 8 toggle writes individually. Backup/Restore and local-source storage pickers are phone-only with notices (T7); cast service removed from TV manifest.
- **C6 verification note (network reachable on `Television_720p`, temp-seeded AniList creds for logout test then cleared):** Trackers screen verified with real login state; Kitsu dialog + TV IME + field navigation + real Kitsu API failure message (HTTP 400); AniList OAuth in-app WebView loaded real `anilist.co` login page with Cloudflare Turnstile `Success!`, D-pad Down focused Email with blue outline, OK opened TV keyboard, typing worked, Back hid keyboard, Down moved to Password, OK reopened keyboard, link activation navigated to AniList signup page, Back returned to Trackers; logout confirm cleared state; explicit `TvTrackLoginActivity` OAuth redirect returned to `TvMainActivity`; no app FATAL; screenshots `tv_c6_*.png`. Full tracker classification table is in `STATE.md` C6 decisions (OAuth login page/inputs verified for AniList; final token exchange with real credentials not tested; other OAuth providers share the flow; source WebView page hidden for LocalSource and not tested on an online extension source; extension repo setup verified in C4; notifications/Discord not exposed on TV). **Tracker authentication is NOT verified with actual data/real accounts (T8):** no real successful OAuth exchange, valid-account Kitsu sign-in, or provider library sync was completed; only login UI/provider pages/D-pad-IME/failure paths/synthetic redirect/temp-seeded logout were exercised. D-pad/IME in WebView relies on injected JS spatial navigation + synthetic tap (main-document elements only; no iframe/shadow DOM, no popup windows, Back exits the TV WebView screen).
- **C7 verification note (release + debug on `Television_720p`, no physical TV):** TV first-run welcome flow verified on fresh release install and debug (Next/Back/Get started, remote Back returns previous page); sets onboarding pref and skips on later cold starts; release cold start ~461-525ms (2GB AVD) and ~682-808ms (1GB `-memory 1024` AVD); release `app-tv-x86-release.apk` (R8 + shrink + baseline profile) installs/launches with package `xyz.Quickdev.Animiru.mi.tv`, label `Animiru TV`, banner, versionName 0.20.1.2/versionCode 160, leanback required/touchscreen not required; release D-pad-only pass across Library/Updates/Airing/History/Browse/Sources/Extensions/Repositories/Global Search/More/Settings/Trackers/OAuth; sleep/resume verified on shell and debug player; network loss simulated with invalid HTTP proxy showed TV WebView error panel + Retry recovery; 1GB low-end AVD verified OAuth WebView/TV IME and debug local MKV playback; background trim-memory and `am kill` process-kill recovery verified; phone debug smoke launched on emulator. Screenshots `tv_c7_*.png` in temp. Release build artifacts per ABI (arm64-v8a recommended for devices, x86 for `Television_720p`, x86_64 for standard emulator, universal fallback); release signing defaults to configured debug/store signing config — production must supply own keystore. Build note: R8 release build can OOM host while emulator + 4g Gradle daemon run; stop emulator or pass `-Dorg.gradle.jvmargs="-Xmx3g -Dfile.encoding=UTF-8"`. User-facing guide: `TV-README.md`. Remaining backlog T2-T8 + physical device QA/release distribution listed in `STATE.md`/`TODO.md`.
- **TV focus visual standard (`TvFocusStyles.kt`):** never use tv-material's default 1.1x focus scale. Cards/chips: focused scale `1.04f`; rows/rail items: `1.03f`; full-area/message surfaces: `1.0f` (no scale). Crisp 3dp `primary` focused border; resting 1dp `borderVariant` border on cards/rows/chips; soft shadow via tv-material `Glow` (`tvFocusGlow()`: primary 35% alpha on dark backgrounds, black 55% on light, 14dp elevation). Spacing so focus never overlaps headers or gets clipped: Lazy containers get a **`contentInset` of 16dp horizontally** (`LazyRow` chips, `LazyVerticalGrid` cards, details `LazyColumn` rows) with headers/headings padded to match — this keeps the rail gap larger than focus scale + glow so focused borders/glows are never cut off at container clip bounds. Other spacing: Library header bottom padding 20dp + grid top 8dp; grid spacing 20dp; chip row bottom 20dp; details "Episodes/Seasons" heading bottom 14dp + list top 6dp; episode row spacing 12dp with vertical padding 16dp; details header stays fixed above the weighted list. Category chips use `MR.strings.label_default` for the system category (id 0 has empty DB name). Grid uses fixed columns derived from available width minus insets (min cell ~190dp).
- **Dependency:** `androidx.tv:tv-material:1.1.0` added in `gradle/libs.versions.toml` (`androidx-tv-material`) and `app/build.gradle.kts`.

## Agent workflow (every session)

1. Read `STATE.md`, `checkpoints.md`, and this file.
2. Check `git branch --show-current` and `git status`; respect in-flight uncommitted work.
3. Sanity-build before editing: `.\gradlew.bat :app:assembleTvDebug :app:assembleMobileDebug --console=plain` (see the `JAVA_HOME` note below).
4. Do **only** the current checkpoint scope. New scope goes to `STATE.md` → "Open decisions / questions" or a later checkpoint — do not expand silently.
5. Run acceptance checks, record real evidence (command + result).
6. Update `STATE.md`: status, commit SHA(s), verification evidence, deviations, known issues, kickoff prompt for the next checkpoint. Update `checkpoints.md` if the plan changes.
7. Commit (`tv: Cx <summary>`) on `tv-port`; leave the working tree clean.

## Definition of done for a checkpoint

- [ ] Scope and acceptance criteria in `checkpoints.md` met, with evidence recorded in `STATE.md`
- [ ] `.\gradlew.bat :app:assembleTvDebug` and `.\gradlew.bat :app:assembleMobileDebug` both succeed
- [ ] `.\gradlew.bat :app:spotlessCheck` passes (run `:app:spotlessApply` first if needed)
- [ ] Installed/verified on `Television_720p` emulator (or the reason it could not be is recorded)
- [ ] Phone behavior unchanged
- [ ] `STATE.md` updated and committed

## Verification commands (Windows / PowerShell)

> `JAVA_HOME` is **not** set in a plain shell on this machine. Set it to Studio's bundled JBR before
> running Gradle: `$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"`.

```powershell
$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"

# Build both flavors
.\gradlew.bat :app:assembleTvDebug --console=plain
.\gradlew.bat :app:assembleMobileDebug --console=plain
.\gradlew.bat :app:spotlessCheck --console=plain   # formatting gate

# Start TV emulator headless on port 5556 (AVD is x86 32-bit, API 36 AOSP TV)
& "$env:LOCALAPPDATA\Android\Sdk\emulator\emulator.exe" -avd Television_720p -port 5556 -no-window -no-snapshot-save -no-boot-anim
adb -s emulator-5556 wait-for-device
# wait until: adb -s emulator-5556 shell getprop sys.boot_completed == 1

# TV debug outputs are flavor + ABI split under app\build\outputs\apk\tv\debug\:
#   app-tv-x86-debug.apk      <- Television_720p AVD (x86!)
#   app-tv-x86_64-debug.apk   <- x86_64 emulator
#   app-tv-arm64-v8a-debug.apk <- real Android TV device
#   app-tv-universal-debug.apk, app-tv-armeabi-v7a-debug.apk
adb -s emulator-5556 install -r app\build\outputs\apk\tv\debug\app-tv-x86-debug.apk
adb -s emulator-5556 shell am start -W -n xyz.Quickdev.Animiru.mi.tv.dev/eu.kanade.tachiyomi.ui.tv.TvMainActivity
# simulate launch from the TV launcher (LEANBACK_LAUNCHER)
adb -s emulator-5556 shell monkey -p xyz.Quickdev.Animiru.mi.tv.dev -c android.intent.category.LEANBACK_LAUNCHER 1
adb -s emulator-5556 shell "dumpsys activity activities | grep topResumedActivity"
adb -s emulator-5556 shell pidof xyz.Quickdev.Animiru.mi.tv.dev

# Phone debug output: app\build\outputs\apk\mobile\debug\app-mobile-x86_64-debug.apk
# Package: xyz.Quickdev.Animiru.mi.dev, activity eu.kanade.tachiyomi.ui.main.MainActivity

# D-pad / remote key events via adb
adb -s emulator-5556 shell input keyevent 19   # DPAD_UP
adb -s emulator-5556 shell input keyevent 20   # DPAD_DOWN
adb -s emulator-5556 shell input keyevent 21   # DPAD_LEFT
adb -s emulator-5556 shell input keyevent 22   # DPAD_RIGHT
adb -s emulator-5556 shell input keyevent 23   # DPAD_CENTER / OK
adb -s emulator-5556 shell input keyevent 4    # BACK
adb -s emulator-5556 shell input keyevent 3    # HOME

# Inspect focused node (uiautomator XML dump)
adb -s emulator-5556 shell uiautomator dump /sdcard/ui.xml
adb -s emulator-5556 shell cat /sdcard/ui.xml   # look for focused="true"

# Stop a headless emulator you started
adb -s emulator-5556 emu kill
```

## Known risks

- **WebView-dependent flows** (extension install/auth, Cloudflare challenges, tracker OAuth, some source browsing) are painful on TV. C6 adds an in-app TV WebView (`TvWebView.kt`) with D-pad spatial navigation, visible focus outline, synthetic-tap IME opening and redirect interception; tracker OAuth works through it, and a `Source page` web view exists for source login/Cloudflare workarounds with shared cookies. Remaining limits: main-document elements only/no iframes or popup windows, and interactive Cloudflare challenges on API calls still require opening the source page. Extension install/update and online source browse/search against network remain to verify (T6).
- **Tracker authentication unverified with actual data (T8):** sign-in UI/provider pages and failure paths were tested, but real-account OAuth/Kitsu sign-in success and provider library sync have not been verified on TV; see `TODO.md` T8 and `STATE.md` C6/Known issues.
- **Release distribution:** Gradle release build is minified/shrunk and installable, but its default signingConfig points at the debug/store key; provide a production keystore (`keystore.properties` or `ANIMIRU_GITHUB_RELEASE`) before shipping. No physical Android TV device QA has been performed yet (all QA is on the x86 `Television_720p` AVD, including a 1GB RAM boot); universal APK is ~282MB (prefer per-ABI APKs). Host OOM can hit R8 when the emulator and a 4g Gradle daemon run together — stop the emulator or cap Gradle heap.
- **Text input** — rely on system/Leanback IME; avoid text fields with touch-only behavior.
- **Weak TV hardware** (1.5–2 GB RAM boxes) — keep R8 on, ship arm64-v8a (plus x86_64 for emulator; `Television_720p` AVD needs x86).
