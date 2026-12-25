# TV Port — TODO / Backlog

Tracked follow-ups for the TV port. When an item is done, mark it done here with the commit SHA and fold its acceptance checks into the relevant checkpoint in `checkpoints.md` / `STATE.md`.

---

## T1 — Rail focus should update displayed section immediately (no OK required)

**Status:** done (`6b3aab3d6`; verified on `Television_720p` in C2 session — Up/Down on rail switches placeholder/content immediately, e.g. Library grid ↔ Updates)
**Created:** 2026-12-24
**Area:** TV shell nav rail (`app/src/tv/java/eu/kanade/tachiyomi/ui/tv/TvApp.kt`)

**Implementation note:** `TvNavRailItem` observes `Modifier.onFocusChanged` and invokes `onFocused`; the shell sets `selectedIndex` to the newly focused item, so content updates on focus move. OK/Right still moves focus into content; Left still returns to selected rail item.
**Build evidence:** `:app:spotlessCheck :app:assembleTvDebug :app:assembleMobileDebug` → BUILD SUCCESSFUL in 47s.

**Problem:** Today the displayed content only changes after clicking/OK-ing a rail item
(`onClick` updates `selectedIndex`). On Android TV users expect moving D-pad focus
(Up/Down) on the main section rail to immediately switch the displayed/side content,
without having to press OK.

**Desired behavior:**
- Moving D-pad focus onto a rail item immediately selects that section and updates the displayed content.
- Focus highlight, selected state, and displayed section stay in sync.
- OK (or Right) still moves focus into the content as before.
- Left from content still returns focus to the currently selected rail item.
- No change to phone behavior.

**Acceptance:**
- On `Television_720p` (D-pad only): pressing Down/Up on the rail changes the content placeholder
  to the newly focused section without pressing OK (verify via `uiautomator dump` text / screenshot).
- OK/Right enters content; Left returns focus to the selected rail item.
- `:app:assembleTvDebug`, `:app:assembleMobileDebug`, `:app:spotlessCheck` pass; evidence recorded in `STATE.md`.

---

## T2 — Restore library grid focus/scroll when returning from details

**Status:** open — target: C3/C5
**Created:** 2026-12-24 (found during C2 verification)
**Area:** `TvLibraryScreen.kt`, `TvShell.kt`

**Problem:** After Back from TV Anime details, the selected rail tab is restored but focus lands on the rail's selected item (`LaunchedEffect` in `TvShell`); pressing Right/OK then focuses the *first* grid card and the grid is back at the top. It loses the previously focused card/scroll position.

**Desired behavior:** Opening details from a mid-grid card and pressing Back returns focus to that same card with the grid scroll preserved.

**Hint:** Hoist a `LazyGridState` (or save `firstVisibleItemIndex/offset`) + last focused item id per category in saveable state; on return request focus on that item's `FocusRequester`, else fall back to first card. Or use `focusRestorer`/remembered focus targets.

**Acceptance:** Open details from a mid-grid card → Back → same card focused, same scroll; build/spotless pass.

---

## T3 — TV Library search, filters, sorting, multi-select actions

**Status:** open — target: C4/C5
**Created:** 2026-12-24 (scope trimmed from C2)

**Problem:** C2 TV Library shows category chips + grid and opens details. Phone `LibraryTab` also has search, filter/settings sheet, and long-press selection with actions (mark seen/unseen, download, delete, change category, migrate). None are reachable on TV yet.

**Acceptance:** Decide which actions are needed on TV; expose search/filter/sort and at least mark-seen + remove-from-library via D-pad-friendly UI (long-press OK or a context dialog). Keep phone behavior untouched.

---

## T4 — TV Anime details header actions & secondary features

**Status:** open — target: C3/C5
**Created:** 2026-12-24 (scope trimmed from C2)

**Problem:** TV details header is informational only; no focusable actions (add/remove library, refresh, mark previous seen, trackers, notes, related anime, source settings). Only the episode/season list is interactive.

**Acceptance:** Add TV-focusable header actions as needed (at minimum add/remove library and refresh), plus route hooks for trackers/notes/related when their TV screens exist. Keep focus order predictable (header actions ↔ episodes) and verify on `Television_720p`.

---

## T5 — TV player polish (advanced controls)

**Status:** open — target: C5/C7
**Created:** 2026-12-24 (C3 scope trim)

**Problem:** C3 TV player covers remote play/pause, ±10s seek, subtitle/audio track menus, speed cycle, aspect cycle, next episode, auto-hide controls and Back handling. Not yet exposed on TV: seekbar scrubbing, skip-intro button / AniSkip actions, episode picker inside player, custom buttons, subtitle/audio delay & appearance settings, add external subtitle/audio, sleep timer, playback speed preset picker (currently cycles fixed 0.5–2x presets), cast/quality hoster picker (ONLY best video path currently loaded automatically by `PlayerViewModel.loadHosters`). Decide which are needed; add if practical.

**Acceptance:** At least seekbar scrubbing or a better seek UX and skip-intro action evaluated; anything still missing documented in `STATE.md`.

---

## T6 — TV Browse/Search/Extensions polish

**Status:** open - target: C5/C6/C7
**Created:** 2026-12-24 (C4 scope trim)
**C6 note:** emulator network was reachable in C6 (AniList OAuth page + Kitsu API); tracker OAuth now uses the TV in-app WebView. Extension install/update and online source browse/search still need end-to-end verification.

**Problem:** C4 TV Browse covers the main flows but leaves gaps vs phone:
- Sources: no pin/disable/options menu, no per-source filter sheet, no direct Latest shortcut from source list (switch listing inside source screen), no source migration.
- Source browse: no toolbar search field, no filter dialog, no duplicate/remove dialog when adding results to library (OK opens details; add-to-library via details not yet exposed), default display is grid only.
- Global search: defaults to all sources (phone defaults to pinned-only); no source filter toggle, no errors summary; results open details (`AnimeRoute(id, true)`), but result grid behavior with real online sources was not verified (emulator offline).
- Extensions: no extension search field, no extension details/settings screen, no extension store links/contacts, install/update/error dialogs not exercised due offline emulator; repository add/delete works via TV dialogs.
- Repositories: create/add uses plain URL text field (system IME); no contact links/copy; refresh/store info not shown.

**Acceptance:** Decide which gaps matter for TV; at minimum verify extension install/update + source browse/search against a network-connected device or local test extension; add extension search/details and source options as time allows. Keep phone untouched.

---

## T7 — TV-friendly backup/restore & local-source storage pickers

**Status:** open — target: C6/C7
**Created:** 2026-12-24 (C5 scope trim)
**Area:** `TvMoreScreen.kt`, `TvInfoScreens.kt`, `TvSettingsScreen.kt`

**Problem:** Backup & restore and local-source storage folder selection are phone-only flows using system document pickers/permissions; on TV both rows show `Phone only` and open an explanation notice (`TvNoticeRoute`). LocalSource can only be configured via the phone app/shared storage today.

**Desired behavior:** Decide whether TV should get a D-pad-friendly local folder/file browser or keep phone-only with the notice; if implemented, wire it to the same backup restore/backup and local storage preferences without touching phone flows.

**Acceptance:** Either a working TV file/folder picker flow verified on `Television_720p`, or the notice path remains documented as an accepted limitation in `STATE.md`.

---

## T8 — Verify tracker authentication end-to-end with actual data

**Status:** open — target: post-C7
**Created:** 2026-12-25
**Area:** `TvTrackersScreen.kt`, `TvWebView.kt`, `TvOAuthScreen`, `TvTrackLoginActivity.kt`

**Problem:** Tracker authentication is **not verified with actual data/real accounts**. TV work verified the login UI, provider login pages up to D-pad/IME interaction, failure panels, Kitsu HTTP 400 failure path, synthetic `animiru://anilist-auth#access_token=testtoken` redirect handling, and logout from temp-seeded fake AniList prefs — but no real account completed sign-in on TV:

- AniList OAuth: real login page + Cloudflare Turnstile + D-pad/IME/field navigation verified, but final OAuth redirect/token exchange with real credentials was not completed; no real GraphQL viewer/library sync after login.
- MyAnimeList, Shikimori, Simkl, Bangumi, Hikka OAuth: shared WebView/redirect implementation; MAL login page field navigation was exercised during focus debugging, but provider pages were not individually completed and no real token/code exchange or sync was verified.
- Kitsu: dialog/IME/failure path (HTTP 400 with test credentials) verified; successful login with a valid account not verified.
- `TvTrackLoginActivity` external redirect: synthetic URI handled and returned to TV shell; no real provider token/code response verified.
- Provider-side tracking writes (episode progress/score/status) were not verified against a real signed-in account.

**Acceptance:** Sign in successfully on TV with a real/test account for each supported tracker (or document per-provider blockers/limitations), verify Trackers shows the signed-in user and a real library/progress sync or update works, and record exact evidence in `STATE.md`. Use private/throwaway test accounts; never commit tokens, credentials, prefs, or test data.

---

## T9 - Port phone settings to TV using audit decisions

**Status:** open
**Created:** 2026-12-25
**Area:** `TvSettingsScreen.kt`, `TvApp.kt`, `TvMoreScreen.kt`, TV date/time formatting; research in `PHONE_SETTINGS_AUDIT.md`

**Problem:** TV Settings is a flat list of 8 toggles; the phone Settings screen has many more remote-relevant options (date/time format, library updates, downloads, content warnings, tracking behavior, WebView/network maintenance) that currently cannot be changed on TV. `PHONE_SETTINGS_AUDIT.md` records every phone Settings row visited on the v0.20.1.2 APK with a Port / Port later / Do not port decision.

**Phase 1 candidates (see audit for full tables/rationale):** date/time format + relative timestamps (with TV date formatter updates in Airing/Updates/History), hide entries already in library, allowed content warnings + apply to installed extensions (TV confirm dialog instead of biometrics), library update interval/restrictions/categories/dynamic category updates/metadata refresh/smart update/season toggles, download Wi-Fi/delete/fillermark/auto-download/download-ahead prefs, tracking update-after-watching + smart sync seasons, keep existing 8 toggles grouped logically.

**Explicitly not porting:** phone-only/touch surfaces listed in the audit (Tablet UI, swipes, external downloader, Discord, storage pickers/backups/export, notifications/secure screen/biometrics, crash logs/verbose logging/clear database/installer picker, About extras, app language until TV i18n exists, etc.).

**Acceptance:** TV Settings grouped by category with D-pad-only navigation/dialogs; ported toggles/lists write shared preferences and are verified on `Television_720p` (focus dumps + toggle persistence + no FATAL); `:app:spotlessCheck :app:assembleTvDebug :app:assembleMobileDebug` pass; update `STATE.md`/user docs with what was verified.

---

## Release / post-C7 follow-ups

- **Physical TV device QA:** run the C7 QA checklist on real Android TV / Google TV hardware (remote hardware, sleep/resume, network loss, low RAM, DRM/CEC, launcher banner/icon).
- **Production signing & distribution:** supply a real release keystore (`keystore.properties` or `ANIMIRU_GITHUB_RELEASE`) and distribute per-ABI APKs (`arm64-v8a` recommended for devices); current Gradle release defaults to debug/store signing.
- **Online verification (T6):** network was reachable in C6/C7, but extension store fetch/install/update, online source browse/search and Cloudflare-protected source flows on an installed extension still need a dedicated pass; `Source page` web workaround is untested on an online source.
- **Tracker authentication with actual data (T8):** tracker sign-in has not been verified end-to-end with real accounts; see T8 above. Do not report tracker authentication as verified until real successful sign-in and sync evidence is recorded in `STATE.md`.
