# Animiru TV — User Guide (Android TV)

Animiru TV is the Android TV / remote-first build of Animiru. It shares the same anime library,
sources, extension format, tracker accounts and local playback engine as the phone app, with a
10-foot UI designed for a D-pad remote.

- **Release package:** `xyz.Quickdev.Animiru.mi.tv` (app name **Animiru TV**)
- **Debug package:** `xyz.Quickdev.Animiru.mi.tv.dev` (installs alongside release)
- **Version:** `0.20.1.2` (versionCode `160`)
- **Requirements:** Android TV / Google TV API 26+ (Android 8.0+), `android.software.leanback`,
  network for extensions, online sources and trackers.

---

## Install

Build the release APKs from the repository root (PowerShell):

```powershell
$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"
.\gradlew.bat :app:assembleTvRelease --console=plain
```

APKs are written to `app\build\outputs\apk\tv\release\`:

| File | Use for |
|---|---|
| `app-tv-arm64-v8a-release.apk` | Most physical Android TV / Google TV devices (recommended) |
| `app-tv-x86-release.apk` | x86 32-bit emulators (e.g. the `Television_720p` test AVD) |
| `app-tv-x86_64-release.apk` | x86_64 emulators |
| `app-tv-armeabi-v7a-release.apk` | Older 32-bit ARM devices |
| `app-tv-universal-release.apk` | Sideloading when the device ABI is unknown (large) |

Install over ADB:

```powershell
adb install -r app\build\outputs\apk\tv\release\app-tv-arm64-v8a-release.apk
```

> **Signing note:** the Gradle release build signs with the repository's configured debug/store
> signing key by default. For distribution, provide your own release keystore via
> `keystore.properties` or the `ANIMIRU_GITHUB_RELEASE` environment variables before building.
> Do not publish builds signed with the debug key.

The app appears in the Android TV launcher with its **Animiru TV** banner.

---

## First run

On first launch a three-step welcome flow introduces the remote and main features:

1. **Welcome to Animiru TV** — D-pad moves, OK selects, Back returns.
2. **Find and watch anime** — Library, Browse (sources/extensions/repositories/search), and
   More → Trackers.
3. **You're all set** — playback controls and what is phone-only.

Use **Next** / **Back** (or the remote Back button) and **Get started** on the last step. The
flow is shown once; later launches go straight to Library. Most phone setup steps (permissions,
storage folders, notifications) are not required on TV.

---

## Remote controls

### Navigating the app

- **D-pad** moves focus; focused items show a light border and glow.
- **OK** selects / opens the focused item.
- **Back** returns to the previous screen, closes a dialog/overlay, or exits from the home shell.
- On the left navigation rail, moving **Up/Down** immediately switches sections while focus stays
  on the rail. Press **Right** or **OK** to enter the section content; press **Left** from the
  content to return to the rail.
- Lists and grids scroll automatically as focus moves.

### Text fields and the TV keyboard

- Highlight a text field and press **OK** to open the system on-screen keyboard.
- Use the keyboard with the D-pad and **OK** to type; **Back** hides the keyboard.
- After hiding the keyboard, use **Down/Up** (or screen-specific Left/Right mappings) to move
  between fields and buttons. In search, **Right** from the field moves to Search.

### In-app web pages (tracker sign-in, source page)

- Tracker OAuth pages load inside the app; no external browser is required.
- **D-pad** moves the blue focus outline between links, buttons and fields on the page.
- **OK** on a field opens the TV keyboard; **OK** on a link/button activates it.
- **Back** hides the keyboard if open; pressing **Back** again leaves the sign-in page.
- When sign-in succeeds the app returns to Trackers automatically.

### Playback

| State | Remote key | Action |
|---|---|---|
| Controls hidden | **OK** / Enter | Play / pause (pausing shows controls) |
| Controls hidden | **Left / Right** | Seek back / forward 10 seconds (hint shown) |
| Controls hidden | **Up** | Show controls |
| Controls hidden | **Down** | Open Tracks (subtitles/audio) |
| Controls hidden | **Menu** | Show controls |
| Controls visible | **D-pad** | Move between controls; **OK** activates |
| Controls visible | **Menu** | Hide controls |
| Track menu | **D-pad** / **OK** | Choose Subtitles/Audio tab and track; **Back** closes |
| Any | **Back** | Close overlay/controls; Back again exits playback |
| Any | Hardware **Play/Pause/Stop** | Media key equivalents |

TV player buttons include: Play/Pause, -10s, +10s, Subtitles, Audio, Speed (cycles
0.5x–2x), Aspect (Fit/Stretched/etc.), Next episode when available, and Close controls.
Controls auto-hide after 4 seconds while playing.

---

## Screens

### Library (home)
- Shows your anime in a grid; category chips appear above the grid when more than one category
  exists (use D-pad Left/Right/OK to switch).
- **OK** on a card opens details: cover, title, author/artist, source, genres, description and
  the episode (or season) list. **OK** on an episode starts TV playback; the Seen badge marks
  watched episodes. Season entries open their own details screen.

### Updates
- Recent episode updates grouped by date, with **Refresh** and **Airing calendar** shortcuts.

### History
- Recently watched episodes grouped by date. **OK** launches the TV player for that episode.

### Browse
Sub-tabs (Left/Right on the sub-tab row, **Down** into the list):
- **Sources** — installed sources grouped by language. **OK** opens a source; source browsing
  has **Popular** / **Latest** and, for web sources, **Source page** (opens the source website in
  the in-app browser; useful for signing in or completing a Cloudflare check — cookies are shared
  with the source).
- **Extensions** — **Refresh** / **Update all**; **OK** installs available extensions or opens an
  action dialog for installed/untrusted ones (Trust, Update, Uninstall, Cancel).
- **Repositories** — **Refresh** and **Add repository** (enter the index URL with the TV
  keyboard); select a repository to delete it.
- **Search** — the Search action in the Browse sub-tab row opens Global Search: type a query,
  press **Search** (or the keyboard Search action) and browse results across sources in a grid.

### More
- **Settings** — eight TV-safe toggles: Downloaded only, Incognito mode, AMOLED dark theme,
  Auto play next episode, Show loading circle, Remember player volume, Show current chapter,
  Reduce motion.
- **Trackers** — MyAnimeList, AniList, Kitsu, Shikimori, Simkl, Bangumi, Hikka. Shows signed-in
  state and username; **Sign out** asks for confirmation. Kitsu opens a username/password
  dialog; other services open their sign-in page in the in-app browser. Jellyfin tracking is
  automatic through the Jellyfin source. **Note:** tracker sign-in UI, provider login pages,
  remote field navigation, and error paths have been tested, but successful authentication with
  real accounts has **not** been verified end-to-end on TV yet (see T8 in
  `docs/tv-port/TODO.md`). If a provider sign-in fails, you can sign in with the phone app.
- **Downloads** — download queue; **Start/Pause** and **OK** to cancel an item (empty queue shows
  a message).
- **Airing calendar** — upcoming episodes grouped by date, with local airing times. **OK** on a
  linked anime opens details; other entries open Global Search for that title.
- **Backup & restore** / **Local source storage** — **Phone only** on TV; selecting each explains
  that the file/folder picker is not adapted for TV yet. Configure local sources and backups in
  the phone app.
- **About** — app version and a short note.

### Updates / Airing / Downloads shortcuts
- Updates has an **Airing calendar** button in its header; More has direct rows for Downloads
  and Airing calendar.

---

## Phone-only features (not in the TV build)

The TV build intentionally hides or disables phone-first features rather than exposing broken
touch UI:

- Backup & restore file picker and local-source storage folder picker (use the phone app).
- Notifications for new episodes/updates are not exposed and the TV app does not request the
  notification permission.
- Discord RPC / external connections, cast, home-screen widgets, and touch gestures.
- Phone onboarding/permission/storage steps are skipped in favour of the TV welcome flow.

Known gaps tracked for later polish (see `docs/tv-port/TODO.md`): library search/filters/sorting
and multi-select actions (T3), details header actions such as add/remove library or trackers
(T4), advanced player extras such as seekbar scrubbing/skip-intro/subtitle delay/custom buttons
(T5), source options/migration and extension search/details (T6), TV-native file/folder
pickers (T7), and end-to-end tracker authentication verification with real accounts (T8).

---

## Troubleshooting

- **Sign-in page won't load:** check the TV's network connection and press **Retry**. The
  in-app browser supports main-page content; pop-up windows and iframe-only forms are not
  supported. You can also try the phone app to sign in first.
- **Source fails with a Cloudflare/verification error:** open the source in **Browse → Sources →
  source → Source page**, complete the check or sign in there (cookies are shared), then retry
  the source.
- **Keyboard covers the form:** press **Back** to hide the keyboard, then use the D-pad.
- **Local source shows no results:** local storage folders are configured on the phone app;
  the TV folder picker is not adapted yet.
- **No new episodes in Updates:** open Updates and press **Refresh**; ensure sources/extensions
  are installed and the TV has network access.
- **OAuth redirect asks which app to use:** on a TV with only the TV build this opens Animiru TV
  directly. If a phone build is also side-loaded, choose Animiru TV (or remove the phone build).

---

## For developers

Build commands, architecture, focus conventions, test data and checkpoint history live in
[`docs/tv-port/`](docs/tv-port/README.md) — start with `README.md`, `STATE.md`,
`checkpoints.md`, `TODO.md` and `BUILD_COMMANDS.md`. WebView spatial navigation/DOM focus details
are in [`docs/tv-port/TV_WEBVIEW_NAVIGATION.md`](docs/tv-port/TV_WEBVIEW_NAVIGATION.md), and AI
agent workflow/push policy is in [`AGENT.md`](AGENT.md).
