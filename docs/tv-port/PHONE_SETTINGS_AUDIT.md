# Phone Settings Audit - TV Port Decisions

Research date: 2026-12-25
Audited build: Animiru phone APK `Animiru-arm64-v8a-v0.20.1.2.apk`
Install target: `Medium_Phone` emulator (`xyz.Quickdev.Animiru.mi`)
Installed version: `versionName=0.20.1.2`, `versionCode=158` (Android 16 / API 36 emulator)
Workspace: `tv-port` branch (`613bbcd37` at audit time)

This document records what exists in the phone **More -> Settings** screen, what was
visited on the emulator, and which settings should (or should not) be ported to the
Animiru TV app. It is a research/decision document only; no code changed in this session.

## Method and sources

- Installed the provided phone APK on the `Medium_Phone` emulator, completed onboarding,
  opened `More -> Settings`, and walked every category and dialog on the device.
- Verified labels, list entries, and current values from emulator layout dumps and screenshots
  (screenshots were used for research only and are not committed).
- Cross-checked semantics against the workspace source under
  `app/src/main/java/eu/kanade/presentation/more/settings/screen/` and the shared preference
  holders (`UiPreferences`, `LibraryPreferences`, `DownloadPreferences`, `SourcePreferences`,
  `StoragePreferences`, `SecurityPreferences`, `NetworkPreferences`, etc.).
- Compared against the current TV implementation:
  `TvSettingsScreen.kt`, `TvMoreScreen.kt`, `TvApp.kt`, `TvTrackersScreen.kt`,
  `TvBrowseScreen.kt`, `TvExtensionsSection.kt`, `TvAnimeDetailsScreen.kt`,
  `TvHistoryScreen.kt`, `TvUpdatesScreen.kt`, `TvAiringScreen.kt`, `TvPlayerScreen.kt`,
  and `TvPlayerActivity.kt`.

### Version skew note

The installed APK and the workspace source are not identical point-for-point:

- The installed APK has **no** `Airing calendar` category in Settings; the workspace source
  has `SettingsAiringScreen` and includes it in `SettingsMainScreen`.
- The installed APK shows `Library dynamic category updates`; workspace source labels the same
  grouping preference `Library grouping updates`.
- The installed APK shows `Refresh library covers` under Advanced -> Library; workspace source
  does not contain that string in the settings screens.
- Some rows are conditional and were not visible in the default emulator state:
  - `Update restrictions` (Library) only when `Automatic updates` is not `Off`.
  - `Download new unseen episodes only` and auto-download `Categories` only when
    `Download new episodes` is on.
  - `Number of threads` and `Download speed limit` only when `Use internal downloader` is on.
  - `Reset user agent string` only after a custom user agent is set.
  - `Lock with biometrics` / `Lock when idle` only when device authentication is supported.

The tables below follow the labels seen on the installed APK, with extra rows noted where the
workspace source adds/changes something. Conditional rows confirmed from source are marked
`[conditional]`.

## Decision legend

| Decision | Meaning |
|---|---|
| **Port** | Should be exposed in TV Settings. Mostly remote-friendly, meaningful on a 10-foot shared TV, and/or already affects shared TV code paths. |
| **Port later** | Should ideally be ported, but is lower priority, needs TV UI work, or is blocked on another missing TV feature (player/episode actions, details UI, backups, etc.). |
| **Do not port** | Phone-only or touch/OS-specific; not appropriate for the TV experience. Keep it phone-only (optionally a notice if users may look for it). |
| **Already on TV** | Equivalent already exists in the TV UI; keep it and avoid duplicating controls. |

Suggested priority for the rollout is at the end of this document.

---

## 1. Appearance

Visited: theme mode selector, theme style carousel (scrolled end to end), Pure black dark mode,
App language list, Tablet UI dialog, Date format dialog, Time format dialog, scrolled to Entry
section, Related anime display mode dialog.

| Setting | Control / options observed | TV decision | Rationale / notes |
|---|---|---|---|
| Theme | Segmented `System` / `Light` / `Dark` | **Port later** | TV currently follows the system via `isSystemInDarkTheme()` in `TachiyomiTheme`; phone sets `AppCompatDelegate` from `themeMode`. If ported, TV must apply `uiPreferences.themeMode` itself and verify light/dark contrast and focus rings. |
| Theme style | Horizontal carousel with 21 styles: Default, Dynamic, Catppuccin, Cloudflare, Cotton Candy, Doom, Green Apple, Lavender, Matrix, Midnight Dusk, Mocha, Sapphire, Nord, Strawberry Daiquiri, Tako, Teal & Turquoise, Tidal Wave, Yin & Yang, Yotsuba, Tokyo Night, Monochrome | **Port later** | `TachiyomiTheme` already reads `uiPreferences.appTheme`, so wiring is easy, but a D-pad carousel/list and contrast QA across themes are needed. Consider a curated TV-tested subset or a TV-styled list grid. |
| Pure black dark mode | Toggle (off by default) | **Already on TV** | TV has `AMOLED dark theme` (`themeDarkAmoled`) in `TvSettingsScreen`. Keep. |
| App language | Screen with `Default` plus a long list of locales (Català, Cebuano, Dansk, Deutsch, English, Español, Esperanto, Euskara, Filipino, Français, ...) | **Do not port yet** | TV-only strings live only in `app/src/tv/res/values/strings.xml` (English-only). Changing language today would produce mixed-language TV UI. Revisit only if TV strings are localized. |
| Tablet UI | Dialog: `Auto` (checked), `Always`, `Landscape`, `Never` | **Do not port** | Phone/tablet adaptive-layout preference; TV has a dedicated leanback UI and layout. Irrelevant and confusing on TV. |
| Date format | Dialog: `Default (12/25/26)`, `MM/dd/yy (12/25/26)`, `dd/MM/yy (25/12/26)`, `yyyy-MM-dd (2026-12-25)`, `dd MMM yyyy (25 Dec 2026)`, `MMM dd, yyyy (Dec 25, 2026)` | **Port** | Useful for TV Airing/Updates/History dates. TV screens currently hardcode formats (`TvHistoryScreen` prints `LocalDate.toString()`, `TvUpdatesScreen` headers use ISO `LocalDate.toString()`), so porting needs TV screens to use the shared `UiPreferences.dateFormat` formatter too. |
| Time format | Dialog: `Follow language (6:09 PM)` (checked), `Follow system (6:09 PM)`, `24-hour (18:09)`, `12-hour (6:09 PM)` | **Port** | Airing times in `TvAiringScreen` are currently hardcoded to 24-hour `"%02d:%02d"`. Use shared `UiPreferences.timeFormat` when applying. |
| Relative timestamps | Toggle (`"Today" instead of "12/25/26"`) | **Port** | Fits with date/time formats; update TV date headers to use shared relative formatting when enabled. |
| Render images in anime descriptions | Toggle | **Port later** | TV anime details currently renders description as plain text. The toggle has no visible effect until TV renders inline images in descriptions; port the setting with that feature. |
| Related anime display mode | Dialog: `In description` (checked), `Separate`, `Menu only` | **Port later** | TV anime details has no related-anime section/menu yet. Port when related anime is added to TV details. |

---

## 2. Library

Visited: all rows on the Library settings screen, Default category dialog, Automatic updates
dialog, Categories tri-state dialog, Library dynamic category updates dialog, Smart update
dialog, swipe-left dialog, duplicate-seen dialog, and scrolled to the end.

| Setting | Control / options observed | TV decision | Rationale / notes |
|---|---|---|---|
| Edit categories | Screen row (`0 categories`) | **Do not port** (v1) | Category create/rename/reorder/hide UI is a phone/tablet management screen; complex touch-style UX. TV Library already renders category chips from shared data. Revisit only if category management is explicitly requested for TV. |
| Default category | Dialog: `Always ask` (checked), `Default` (+ user categories if present) | **Port later** | Only affects adding anime to library. TV details currently has no add-to-library action (tracked by T2/T3), so this has no effect yet. |
| Per-category settings for sort | Row (`Categorized display settings`) | **Do not port** (v1) | Phone/tablet category display/sort customization; TV grid layout is curated for 10-foot browsing and low value vs complexity. |
| Hide hidden categories from categories and storage screen | Toggle | **Do not port** | Only meaningful alongside hidden-category management, which stays phone-only. |
| Automatic updates | Dialog: `Off` (checked), `Every 12 hours`, `Daily`, `Every 2 days`, `Every 3 days`, `Weekly` | **Port** | Core background behavior (`LibraryUpdateWorker`). Android TV boxes are always-on, so scheduled library updates are very useful. |
| `[conditional]` Update restrictions | Multi-select: `Connected to Wi-Fi`, `Network not metered`, `Charging` (visible when interval > 0) | **Port later** | Port with Automatic updates. Note `Charging` may be a poor fit/no-op on many TVs; can still keep the same worker restrictions or omit Charging on TV. |
| Categories (global update filter) | Tri-state dialog (`Include` / `Exclude` / neutral) per category; observed summary `Include: All / Exclude: None`; dialog message: "Entries in excluded categories will not be updated even if they are also in included categories." | **Port later** | Directly controls which categories are updated; needs a D-pad-friendly tri-state dialog. Low complexity once automatic updates are in. |
| Library dynamic category updates | Dialog: `Always launch global updates` (checked), `Launch global updates only for ungrouped, category updates for others`, `Launch category updates all the time` | **Port later** | Shared library-update grouping preference (`groupLibraryUpdateType`); easy list dialog. Workspace source calls it `Library grouping updates`. |
| Automatically refresh metadata | Toggle (`Check for new cover and details when updating library`) | **Port** | Simple toggle, directly affects library update results. |
| Smart update | Multi-select dialog: `Skip entries with unseen episode(s)`, `Skip unstarted entries`, `Skip entries with "Completed" status`, `Predict next release time`; `OK` / `Cancel` | **Port later** | Affects library update filtering; needs a D-pad checkbox dialog. Note workspace source has newer/different smart-update entries including "aired"; follow the release build's strings when implementing. |
| Show unseen count on Updates icon | Toggle | **Port later** | TV rail currently has no badges/counters, so it would be a no-op. Port if TV rail badges are added. |
| Update seasons with episodes on refresh | Toggle | **Port later** | Shared season-expansion behavior; simple toggle, but verify it affects TV season/episode UI as expected. |
| Update seasons with episodes on library update | Toggle | **Port later** | Same as above. |
| Episode on swipe to left | Dialog: `Disabled`, `Bookmark episode`, `Fillermark episode`, `Mark as seen`, `Download` (observed current: `Bookmark episode`) | **Do not port** | Touch swipe gesture; TV uses D-pad. TV episode actions (T3) should be explicit menus/buttons rather than swipe bindings. |
| Episode on swipe to right | Same choices as above (observed current: `Mark as seen`) | **Do not port** | Same as above. |
| Mark duplicate seen episode as seen | Multi-select dialog: `After watching an episode`, `After fetching new episode`; `OK` / `Cancel` | **Port later** | Once TV exposes mark-as-seen episode actions (T3), port this multi-select; shared library logic handles it. |
| Hide missing episode indicators | Toggle | **Port later** | Only useful if/when TV episode list renders missing-episode indicators; currently low value. |

Workspace source also contains conditional update restriction rows above, and labels
`Library dynamic category updates` as `Library grouping updates`; those should be reconciled
when porting the Library category.

---

## 2a. Airing calendar (workspace source only; not present in installed APK)

The workspace source has `SettingsAiringScreen` and a top-level `Airing calendar` Settings
category that the installed APK does not show. TV already exposes an Airing calendar screen.

| Setting | Control / options (source) | TV decision | Rationale / notes |
|---|---|---|---|
| Automatic update interval | List: Never (0), every 1-7 days | **Port later** | TV has an Airing calendar; this controls `AiringUpdateWorker`. List dialog is remote-friendly. Re-evaluate once the source feature is in the TV build. |
| Update restrictions | Multi-select: Connected to Wi-Fi, Network not metered, Charging | **Port later** | Same as Library update restrictions; Charging may be a no-op on TV. |

---

## 3. Downloads

Visited: all rows on Downloads settings (top and scrolled to end), Number of threads dialog,
Download speed limit dialog, After watching automatically delete dialog, Auto download while
watching dialog, Downloader app preference dialog. Conditional rows confirmed in source.

| Setting | Control / options observed | TV decision | Rationale / notes |
|---|---|---|---|
| Only on Wi-Fi | Toggle (on by default in observed state) | **Port** | Prevents downloads on metered connections; shared downloader preference, useful on TV with Wi-Fi/Ethernet. |
| Skip broken external tracks | Toggle | **Port later** | Safe, simple downloader robustness toggle; lower priority than core download settings. |
| Concurrent source downloads | Discrete slider 1-10 (value `5` shown) | **Port later** | Affects download parallelism; slider is awkward with a remote. If ported, use Left/Right on a focused row with +/- steps or a short choice list. |
| Use internal downloader | Toggle (on in observed state) | **Do not port** (v1) | Keep the internal downloader enabled by default on TV. The alternative legacy/DownloadManager path is phone-oriented (notification-driven) and exposing it risks confusing users; revisit only if internal downloader has a TV compatibility issue. |
| `[conditional]` Number of threads | List 1..64 (value `4`, visible when internal downloader on) | **Port later** | Advanced tuning; 64-entry list is poor for D-pad. If needed, expose a few presets (e.g. 2/4/8/16). |
| `[conditional]` Download speed limit | Dialog: numeric KiB/s with +/- buttons; `0` disables (observed `Off`) | **Port later** | Numeric text entry on a TV remote is painful; provide presets if ported. TV is often wired/unmetered, so low priority. |
| After manually marked as seen | Toggle | **Port later** | Cleanup behavior once TV has explicit mark-as-seen actions (T3). |
| After watching automatically delete | Dialog: `Disabled` (checked), `Last seen episode`, `Second to last seen episode`, `Third to last seen episode`, `Fourth to last seen episode`, `Fifth to last seen episode` | **Port** (or **Port later**) | Very useful on TV storage boxes. Shared `PlayerViewModel` handles `removeAfterSeenSlots`, and TV player already uses `PlayerViewModel`; verify actual file deletion on TV before claiming done. |
| Allow deleting bookmarked episodes | Toggle | **Port later** | Goes with delete policy group; shared `DownloadManager` enforces it. |
| Allow downloading of fillermarked episodes | Toggle | **Port later** | Shared download filter; easy toggle. |
| Excluded categories | Category dialog (observed `None`) | **Port later** | Only useful with categories/auto-download; tri-state dialog can be shared with other category filters. |
| Download new episodes | Toggle | **Port later** | Auto-download new episodes on TV; depends on downloads/storage working on TV and shared worker. |
| `[conditional]` Download new unseen episodes only | Toggle (visible when Download new episodes on) | **Port later** | Easy conditional toggle; source only in workspace? Confirm on a fresh install with Download new episodes enabled. |
| `[conditional]` Categories (auto-download filter) | Tri-state/dialog | **Port later** | With auto-download; same D-pad dialog as update categories. |
| Auto download while watching | Dialog: `Disabled` (checked), `Next 2 unseen episodes`, `Next 3 unseen episodes`, `Next 5 unseen episodes`, `Next 10 unseen episodes` | **Port later** | Shared `PlayerViewModel` reads `autoDownloadWhileWatching`; useful on TV but needs download queue/storage verification. Info: "Only works if the current episode + the next one are already downloaded." |
| External downloader: Always use external downloader for anime | Toggle | **Do not port** | Supported external downloader packages are phone apps (IDM/ADM variants); not a TV workflow. |
| External downloader: Downloader app preference | Dialog: `None` + installed supported apps (IDM/ADM variants) | **Do not port** | Same; not applicable on Android TV. |

---

## 4. Tracking

Visited: Tracking screen (top and bottom), Update progress when marked as seen dialog,
checked tracker list and Enhanced trackers footer. Did not initiate tracker sign-in from this
screen.

| Setting | Control / options observed | TV decision | Rationale / notes |
|---|---|---|---|
| Update progress after watching | Toggle (on) | **Port** | TV already supports tracker sign-in (More -> Trackers). This controls automatic progress updates after playback; shared `PlayerViewModel`/tracker logic. Note T8: real authenticated sync is still unverified on TV. |
| Open track menu on adding to library | Toggle (on) | **Port later** | Requires TV add-to-library action (T2/T3). Port with that flow. |
| Show next episode's airing time | Toggle (on) | **Port later** | Needs a TV details/tracker surface that displays next airing time; shared preference can be added when that UI exists. |
| Sync progress from enhanced trackers | Toggle (on) | **Do not port** (v1) | Only relevant for Jellyfin enhanced tracker; Jellyfin source is not installed/available on TV (footer: "Available but source not installed: Jellyfin"). Niche; skip. |
| Smart sync seasons | Toggle (`Skip completed items and stop at entry in progress`, on) | **Port** | Simple toggle affecting shared tracker sync behavior; worth exposing for tracker users. |
| Update progress when marked as seen | Dialog: `Always` (checked), `Always ask`, `Never` | **Port later** | Requires TV mark-as-seen episode flow (T3); list dialog easy when available. |
| Trackers list (MyAnimeList, AniList, Kitsu, Shikimori, Simkl, Bangumi, Hikka) | Rows opening tracker sign-in/settings (icons + names) | **Already on TV** | TV has `More -> Trackers` (`TvTrackersScreen`) with the same 7 trackers, Kitsu dialog, OAuth WebView, sign-out confirm. Do not duplicate the account list in TV Settings; optionally add a shortcut row if desired. |
| Enhanced trackers (Jellyfin) | Info/footer list | **Do not port** | Not installed/available on TV; TV Trackers already notes Jellyfin in footer. |
| Tracking guide | Toolbar `?` action | **Do not port** | Help link; not needed in TV settings. |

---

## 5. Connections

Visited: Connections screen.

| Setting | Control / options observed | TV decision | Rationale / notes |
|---|---|---|---|
| Special Services: Discord | Row; warning text: "This Discord Service works through token logging. Use at your own risk. Your token is stored locally and Animiru does not share it anywhere else" | **Do not port** | Already recorded as unsupported in `STATE.md`. Token-based Discord RPC is phone/desktop-client oriented, risky, and not part of TV shell. Keep out. |

---

## 6. Browse

Visited: Browse settings screen, Allowed content warnings dialog, scrolled end. Extension stores
screen exists via row (0 stores).

| Setting | Control / options observed | TV decision | Rationale / notes |
|---|---|---|---|
| Hide entries already in library | Toggle (`Browse sources`) | **Port** | Shared `BrowseSourceViewModel` already reads `sourcePreferences.hideInLibraryItems`; TV BrowseSource currently cannot change it. Porting gives immediate clutter reduction. Note: pref is read when the source browsing VM is created, so changing it affects newly opened source browsing. |
| Extension stores | Row (`0 stores`) opening stores management | **Already on TV** | TV has `Browse -> Repositories` (`TvExtensionStoresSection`), backed by the same `ExtensionStoresViewModel`. Do not duplicate in Settings. |
| Allowed content warnings | Multi-select dialog: `Safe`, `Mixed`, `18+` (observed all enabled) | **Port** | Shared `ExtensionLoader` filters extensions by these warnings, so it already affects TV extensions. On phone, adding non-Safe warnings requires biometric auth; TV has no biometric auth, so use a clear TV confirmation dialog if enabling Mixed/18+. Valuable for shared TVs. |
| Also apply to installed extensions | Toggle (source log line: "When off, extensions you already installed keep loading and updating regardless of their warning") + explanatory info about hidden/unloaded extensions | **Port** | Works with shared `ExtensionLoader`; on phone turning it off requires auth. Use TV confirmation dialog for the risky direction. Port together with Allowed content warnings. |

---

## 7. Data and storage

Visited: Data and storage (top and scrolled end), Automatic backup frequency dialog, Storage
overview screen, reviewed Storage usage blocks and Export section. Did not press destructive
actions like Create/Restore backup or Clear download cache.

| Setting | Control / options observed | TV decision | Rationale / notes |
|---|---|---|---|
| Storage location | Row showing `/storage/emulated/0/Download/Animiru`; opens SAF folder picker; note "Used for automatic backups, episode downloads, and local source." | **Do not port** (keep phone-only) | Existing TV strategy (T7): system document pickers are phone-only flows and TV shows a `Phone only` notice for local source storage/backups. SAF DocumentsUI is awkward with a remote. Keep as is. |
| Backup and restore: Create backup | Button (SAF save) | **Do not port** (phone-only) | Existing TV `More -> Backup & restore (Phone only)` notice covers this. TV backup/restore is tracked separately as T7. |
| Backup and restore: Restore backup | Button (SAF open) | **Do not port** (phone-only) | Same as above. |
| Automatic backup frequency | Dialog: `Off`, `Every 6 hours`, `Every 12 hours` (checked), `Daily`, `Every 2 days`, `Weekly` | **Do not port** | Tied to backup files / storage location, which stay phone-only on TV for now. Revisit only if TV gets a D-pad backup flow (T7). |
| Backup warning / last backup info | Info text ("Backups may contain sensitive data..." / "Last automatically backed up: Never") | **Do not port** | Belongs to phone-only backup section. |
| Storage usage | Read-only list of volumes with "Available / Total" (internal storage, SD card) | **Port later** | Read-only info is safe and helpful before downloading on TV. Low priority; can be a simple info section in TV Data & storage. |
| Clear download cache | Action with count (`0 entries`) | **Port later** | Maintenance action backed by shared `DownloadCache`/download data. Port with confirmation and result feedback once TV Data & storage section exists. |
| Storage overview | Screen with category filter dropdown and per-episode storage list (empty state observed) | **Port later** | Read-only storage breakdown useful for TV storage management; requires a D-pad-friendly list/filter screen. Low priority. |
| Show downloaded episode file size | Toggle | **Port later** | TV episode/details UI currently does not surface downloaded file sizes; port together with a TV details/download indicator update. |
| Export: Library List | Row opening export options/file save (SAF) | **Do not port** | File export via phone storage picker; low value on TV and conflicts with phone-only storage strategy. |

---

## 8. Security and privacy

Visited: Security and privacy screen and Secure screen dialog. Biometric rows are conditional in
source (`Lock with biometrics`, `Lock when idle` when device auth is supported) and were not
shown on the emulator.

| Setting | Control / options observed | TV decision | Rationale / notes |
|---|---|---|---|
| Hide notification content | Toggle | **Do not port** | TV has no notification content UI and TV app does not request notification permission (per existing `STATE.md`). |
| Secure screen | Dialog: `Always`, `Incognito mode` (checked), `Never`; info "Secure screen hides app contents when switching apps and block screenshots" | **Do not port** | FLAG_SECURE/screenshot blocking and app-switcher privacy are phone privacy concepts; on a TV the screen is inherently shared and screenshots/QA are useful. Avoid. |
| `[conditional]` Lock with biometrics | Toggle (when auth supported) | **Do not port** | Biometric app lock is not a TV feature; most Android TV devices have no biometric auth. |
| `[conditional]` Lock when idle | List: Always, 1, 2, 5, 10 mins, Never | **Do not port** | Follows biometric lock; phone-only. |
| Incognito mode (in phone `More` hub, not Security screen) | Toggle filter in `More` | **Already on TV** | TV already exposes `Incognito mode` in `TvSettingsScreen` and More hub. Keep. |

---

## 9. Advanced

Visited: Advanced (top to bottom), DNS over HTTPS dialog, Installer dialog. Did not execute
destructive actions (Clear cookies/WebView data/database, Reindex downloads) or share crash logs.

| Setting | Control / options observed | TV decision | Rationale / notes |
|---|---|---|---|
| Share crash logs | Row: "Saves error logs to a file for sharing with the developers" | **Do not port** | Opens Android share/file flow; phone-oriented. TV debugging is done via `adb logcat`. |
| Verbose logging | Toggle: "Print verbose logs to system log (reduces app performance)" | **Do not port** | Developer/debug option with performance cost; leave out of TV user settings (developers can use debug builds/logcat). |
| Redact sensitive headers | Toggle: "Redacts certain sensitive values in the logs..." | **Do not port** | Security should stay on by default; no reason for a TV user to turn it off. |
| Debug info | Screen | **Do not port** | Developer diagnostics; not a user setting. |
| Onboarding guide | Row | **Do not port** | TV has its own 3-step `TvWelcomeScreen` onboarding. Phone onboarding is not applicable; a TV "replay welcome" would be a separate TV-specific feature if ever wanted. |
| Manage notifications | Row | **Do not port** | TV has no notification settings UI/permission request. |
| Disable battery optimization | Toggle: "Helps with background library updates and backups" | **Do not port** | Phone OEM battery optimization workaround; Android TV boxes are typically always-on and this jumps to system settings. Low value/confusing on TV. |
| Don't kill my app! | Row linking manufacturer restrictions website | **Do not port** | Phone OEM-specific help link; irrelevant on TV. |
| Data: Reindex downloads | Row: "Force app to recheck downloaded episodes" (`downloadCache.invalidateCache()`) | **Port later** | Useful recovery action if TV downloads list looks stale; simple confirm/action/toast via shared download cache. |
| Data: Clear database | Screen: select non-library entries by source/anime to delete history (`Delete history for entries that are not saved in your library`) | **Do not port** | Destructive multi-step selection screen; TV has no backup/restore on device yet. Avoid exposing this maintenance tool on TV for v1. |
| Networking: Clear cookies | Row/action | **Port later** | TV uses in-app WebView for tracker OAuth and source pages; clearing cookies is useful when sign-in gets stuck. Simple confirm action. |
| Networking: Clear WebView data | Row/action | **Port later** | Same reason; helps recover broken OAuth/Cloudflare/WebView sessions on TV. |
| Networking: DNS over HTTPS (DoH) | Dialog: `Disabled` (checked), Cloudflare, Google, AdGuard, Quad9, AliDNS, DNSPod, 360, Quad 101, Mullvad, Control D, Njalla, Shecan, LibreDNS | **Port later** | D-pad list dialog is easy and affects shared network preferences; useful on TV networks with ISP DNS issues. Keep Disabled default. |
| Networking: Default user agent string | Dialog with long UA text (`Mozilla/5.0 (Linux; Android 10; K) ... Mobile Safari/537.36`) | **Do not port** | Long text editing with a TV remote is poor UX; advanced source-compat knob, keep default. |
| `[conditional]` Networking: Reset user agent string | Row visible only when UA changed | **Do not port** | Follows default UA string decision. |
| Library: Refresh library covers | Row/action (observed in installed APK; not in workspace source) | **Port later** | Bulk maintenance action; useful if TV library grid has stale/missing covers, but needs confirmation/progress UX. Low priority. |
| Library: Update library anime titles to match source | Row/action with warning: "if an anime is renamed, it will be removed from the download queue (if present)." | **Port later** | Bulk action with destructive side effect; only if TV users need source-title sync. Needs warning confirm dialog. Low priority. |
| Library: Disallow non-ASCII filenames | Toggle with long storage-media compatibility explanation | **Do not port** | Niche storage-media compatibility setting; TV storage location is not user-configurable. Confusing. |
| Library: Enable episode name hash suffix | Toggle: unique hash suffix to avoid duplicate episode filename conflicts | **Do not port** | Technical filename tuning; default behavior is sufficient on TV. Hide from TV settings. |
| Extensions: Installer | Dialog: `Legacy`, `PackageInstaller` (checked), `Shizuku`, `Private` | **Do not port** | TV should keep the default `PackageInstaller` path. `Shizuku` requires external ADB/root tooling; `Private`/`Legacy` are phone/compat workarounds and could break TV extension installs. Verify/repair TV extension installation under default installer instead. |
| Extensions: Revoke trusted unknown extensions | Row/action | **Do not port** | Obscure security-recovery action for extension trust; risky/advanced; not needed in TV UI. |

---

## 10. About

Visited: About screen from Settings (Version, Check for updates, What's new, Help translate,
Open source licenses, Privacy policy, Website, Discord, GitHub).

| Setting | TV decision | Rationale / notes |
|---|---|---|
| About section (version, update check, changelog, translation, licenses, privacy, external links) | **Already on TV (subset)** / **Do not port** phone extras | TV already has `TvAboutScreen` reachable from `More -> About` (version + Back). Phone extras are oriented to phone release updates and external links; not needed for TV parity. If legal/policy needs licenses/privacy on TV, add static in-app pages later, not the whole phone About screen. |

---

## Existing TV Settings baseline (keep)

`TvSettingsScreen` currently exposes 8 flat toggles. None should be removed while restructuring:

- Downloaded only (phone has this as a `More` hub filter, not under Settings)
- Incognito mode (phone has this in `More`)
- AMOLED dark theme (phone: Appearance -> Pure black dark mode)
- Auto play next episode (phone: Player settings -> Internal player area)
- Show loading circle (phone: Player settings)
- Remember player volume (phone: Player settings)
- Show current chapter (phone: Player settings)
- Reduce motion (phone: Player settings -> Reduce player animation / shared prefs)

The phone's `More -> Player settings` screen is a separate surface (Internal player, Gestures,
Decoder, Subtitles, Audio, Custom buttons, Script editor, Torrent, Advanced) and was not the
subject of this audit. TV already carries a curated subset of player prefs; a dedicated player
settings audit can follow separately.

## Recommended TV Settings structure

Instead of a single flat list of toggles, group TV Settings into D-pad-friendly sections that
mirror the phone categories where it makes sense:

1. **Appearance** - AMOLED (existing), Theme style / Theme mode (later), Date format,
   Time format, Relative timestamps, plus entry preferences once TV details supports them.
2. **Library** - Downloaded only (existing), Automatic updates + restrictions, update
   categories filter, dynamic category updates/grouping, refresh metadata, Smart update,
   season toggles.
3. **Downloads** - Only on Wi-Fi, After watching automatically delete, Allow deleting
   bookmarked / downloading fillermarked, Download new episodes (+ conditional unseen only),
   Auto download while watching; advanced tuning (concurrent downloads, skip broken tracks,
   speed limit/threads) later if needed.
4. **Tracking** - Update progress after watching, Smart sync seasons; a shortcut/link to the
   existing More -> Trackers hub rather than duplicating tracker accounts. Add add-to-library /
   mark-as-seen-dependent prefs when those TV flows exist.
5. **Browse** - Hide entries already in library, Allowed content warnings, Also apply to
   installed extensions. Extension stores stay in Browse -> Repositories.
6. **Data & storage** (later) - Storage usage (read-only), Clear download cache, Storage
   overview, Reindex downloads, Clear cookies / Clear WebView data, DNS over HTTPS. Backups,
   storage location, export remain phone-only per T7.
7. **Privacy / General** - Incognito mode (existing), plus the existing player-related toggles
   in a sensible "Playback" group if not kept on the top level.

### TV UI guidance for ported controls

- **Toggles**: reuse the existing focusable row + On/Off trailing label. Works well with D-pad.
- **Single-choice lists**: TV dialog with D-pad focus and checkmark; reuse patterns from
  `TvExtensionsSection` / tracker dialogs. Avoid phone dropdowns/sheets.
- **Multi-select lists** (Smart update, content warnings, duplicate-seen, update restrictions):
  TV checkbox dialog with focus containment (`tvDialogButtonKeys` / explicit arrow handlers).
- **Tri-state category filters** (include/exclude/neutral): D-pad-friendly row that cycles with
  OK/Left/Right, not a phone dropdown.
- **Sliders / numeric input** (concurrent downloads, speed limit, threads): replace with step
  +/- row or few preset choices; avoid requiring the TV IME for numbers.
- **Confirmations**: content warnings/installed extension auth uses biometrics on phone; use
  plain TV confirmation dialog on TV (no biometric/device credential on most TVs).
- **Date/time formatting**: add a shared TV formatting helper used by `TvAiringScreen`,
  `TvUpdatesScreen`, and `TvHistoryScreen`; do not leave hardcoded `%02d:%02d` / `toString()`.
- **Theme mode**: if ported, apply `uiPreferences.themeMode` in TV activity/theme (TV currently
  uses `isSystemInDarkTheme()` only); `appTheme` is already read by `TachiyomiTheme`.
- **Preference effect caveat**: some shared ViewModels read prefs once at creation (for example
  `BrowseSourceViewModel.hideInLibraryItems`); after changing a setting, re-open the affected
  screen or follow the same lifecycle as phone.

### Suggested rollout

**Phase 1 (highest value, remote-friendly, mostly trivial wiring)**

- Appearance: Date format, Time format, Relative timestamps (with TV date/time formatter fix),
  keep AMOLED.
- Library: Automatic updates, Automatic update restrictions (when applicable), Categories
  update filter, Dynamic category updates, Automatically refresh metadata, Smart update,
  Update seasons toggles.
- Downloads: Only on Wi-Fi, After watching automatically delete, Allow deleting bookmarked
  episodes, Allow downloading of fillermarked episodes, Download new episodes (+ conditional
  Download new unseen episodes only), Auto download while watching (verify TV player/download
  integration).
- Tracking: Update progress after watching, Smart sync seasons (note T8 auth caveat).
- Browse: Hide entries already in library, Allowed content warnings, Also apply to installed
  extensions (with TV confirmation dialog).
- Keep existing 8 toggles (group into Appearance/Library/Playback/Privacy sections).

**Phase 2 (after related TV features or as follow-up)**

- Appearance: Theme mode + theme style picker (contrast QA; light/dark behavior).
- Library: Default category (after TV add-to-library), Mark duplicate seen episode (after
  TV mark-seen), Show unseen count on Updates icon (if TV badges added), Hide missing episode
  indicators, workspace-source `Airing calendar` update settings.
- Downloads: Skip broken external tracks, Concurrent source downloads (step control), port
  deletion/fillermark/auto-download follow-ups if any of Phase 1 deferred, advanced
  threads/speed presets if requested.
- Tracking: Open track menu on adding to library / Show next episode airing time / Update
  progress when marked as seen (once TV add/episode actions exist).
- Data & storage: Storage usage, Clear download cache, Storage overview, Reindex downloads,
  Clear cookies, Clear WebView data, DNS over HTTPS.
- Advanced maintenance: Refresh library covers, Update library anime titles to match source.
- Entry: Render images in anime descriptions, Related anime display mode (once TV details
  supports them).

**Do not port (keep phone-only / omit)**

- Appearance: App language (blocked on TV i18n), Tablet UI.
- Library: Edit categories, Per-category display/sort settings, Hide hidden categories,
  Episode swipe left/right.
- Downloads: Use internal downloader, External downloader section (Always use external
  downloader, Downloader app preference).
- Tracking: Sync progress from enhanced trackers (Jellyfin), Tracking guide.
- Connections: Discord / Special Services.
- Data & storage: Storage location, Backup/restore, Automatic backup frequency, Export.
- Security: Hide notification content, Secure screen, biometric app lock rows.
- Advanced: Share crash logs, Verbose logging, Redact sensitive headers, Debug info,
  Onboarding guide, Manage notifications, Disable battery optimization, Don't kill my app!,
  Clear database, Default user agent string, Disallow non-ASCII filenames, Enable episode
  name hash suffix, Installer picker, Revoke trusted unknown extensions.
- About: phone About extras (TV already has `TvAboutScreen`).

## Open questions / follow-ups

1. Do we want all 21 theme styles on TV, or a curated TV-tested subset? Some color schemes may
   have poor focus-ring/text contrast on 10-foot UI and need screenshot QA.
2. Should TV keep the phone's category grouping in Settings, or a flatter two-level hub
   (category -> section rows) tailored for D-pad scrolling? The category hub mirrors phone and
   scales better as rows grow.
3. Content warnings on TV: should enabling Mixed/18+ require a simple confirm, or a TV PIN /
   parental lock? There is no TV PIN feature yet, so confirmation is the minimal safe option.
4. Verify shared background workers (`LibraryUpdateWorker`, `AiringUpdateWorker`, downloads)
   actually run on Android TV under the TV manifest/permissions before advertising related
   settings as functional.
5. Keep T7 (TV backup/restore & local storage pickers) and T8 (real tracker auth verification)
   open; settings in those areas should not be advertised as working until T7/T8 are verified.
6. Workspace source contains additional Airing calendar settings and renames some Library
   rows; re-run a quick diff check against the next release APK before implementing.

## Verification note

- This was a research/audit session only: no app code, resources, or phone behavior were
  changed.
- Device interaction was on the phone APK on `Medium_Phone`; no TV emulator verification was
  needed for a docs-only change.
- Test state on the emulator was modified only locally (onboarding completed, storage folder
  set to `/storage/emulated/0/Download/Animiru`); no credentials, tokens, or screenshots were
  written into the repository.
