# TV Port — Checkpoints

Each checkpoint must leave the app **buildable and installable** on Android TV. Update `STATE.md` at each boundary; if scope changes, change this file in the same commit.

---

## C0 — Baseline & scaffolding — *complete*

**Tasks**
- [x] Create `docs/tv-port/` (README, checkpoints, STATE)
- [x] Pin `android-gradle = "9.4.1"` in `gradle/libs.versions.toml` (upstream 9.5.3 unsupported by Android Studio 2026.1.4)
- [x] Create `tv-port` branch and commit baseline (`50f5dc54e`)
- [x] Confirm Gradle sync and `.\gradlew.bat :app:assembleDebug` pass with the pin (`BUILD SUCCESSFUL in 42s`)
- [x] Smoke-launch on `Medium_Phone` AVD to confirm phone baseline intact (pid stable, `MainActivity` top resumed, no app crashes)

**Acceptance**
- Build succeeds with pinned AGP
- `docs/tv-port/STATE.md` committed and accurate

---

## C1 — TV app shell — *complete*

**Goal:** A TV-installable app that launches from the leanback launcher and navigates the top-level sections with a D-pad.
**Result:** Implemented as the `tv` product flavor in `:app` (see `README.md` → "Current implementation (after C1)" and `STATE.md` for evidence).

**Tasks**
- Decide approach: `tv` product flavor in `:app` (recommended: ViewModels live in `:app`) vs separate `:app-tv` module. Record decision + rationale in `STATE.md`.
- Manifest for TV variant: `android.software.leanback` feature, `android.hardware.touchscreen required=false`, `android:banner`, `LEANBACK_LAUNCHER` category on TV entry point, landscape, TV-only `applicationId` suffix if needed for side-by-side install.
- TV entry activity + TV nav shell (rail/drawer; reference `upstream/animiru-tv-main`). Sections as placeholders at first: Home/Library, Browse, Updates, History, More/Settings.
- Add Compose for TV dependency (or document fallback) and verify it builds/renders.
- Exclude phone-only bits from TV variant where already trivial (e.g. `:cast`).

**Acceptance**
- Installs on `Television_720p`, appears in TV launcher, starts without touch.
- D-pad moves focus between all top-level sections; OK opens them; Back works.
- Phone build still succeeds and behaves unchanged.
- Record exact build/install commands and APK path in `STATE.md`.

---

## C2 — Library, Anime details, navigation — *complete*

**Goal:** Core browsing loop works with a remote.
**Result:** TV Library (focusable grid + category chips), TV Anime details (fixed header + episode/season list), and Navigator3-based `HomeRoute`/`AnimeRoute` back stack verified end-to-end on `Television_720p`. See `STATE.md` for evidence; remaining polish tracked as T2–T4 in `TODO.md`.

**Tasks**
- **TODO T1 (implemented in `6b3aab3d6`):** rail focus switches the displayed section immediately (no OK click required); keep this working. See `TODO.md`.
- Library screen for TV: grid/list with focused-card visuals, long-press/OK semantics (open details, multi-select for actions), filtering/sorting at least accessible.
- Anime details screen: header actions, synopsis, seasons/episodes list, D-pad focus order, back stack.
- Reuse existing ViewModels/use cases; avoid touching phone screens where possible.
- Handle Back correctly through nav stack.

**Acceptance**
- Can navigate Library → details → episode list → back, entirely with D-pad, on `Television_720p`.
- Focus is always visible; no dead ends; lists scroll with focus.
- Phone build unaffected.

---

## C3 — Playback on TV — *complete*

**Goal:** An episode plays from TV UI with remote-friendly controls.
**Result:** `TvPlayerActivity` + `TvPlayerScreen` reuse `PlayerViewModel` / `MpvSurface` with TV D-pad controls (play/pause, ±10s seek, subtitle/audio track menus, speed, aspect, next episode, auto-hide controls). Verified with a local multi-track MKV on `Television_720p`; progress saved on exit. See `STATE.md` for evidence; remaining player polish tracked as T5 in `TODO.md`.

**Tasks**
- Launch player from episode click/OK; return cleanly to details.
- Remote key mapping: OK play/pause, left/right seek, up/down/back to controls or track selection, MENU for options.
- Bypass touch-only gesture handlers and overlays in TV mode; controller auto-hide/show with focus restore.
- Track/audio/subtitle switching, speed, aspect/resize accessible via D-pad.
- Next-episode flow and progress/tracking updates still fire.

**Acceptance**
- Full playback loop on `Television_720p`: details → play → pause/seek → change track → back → progress saved.
- No touch overlays/gestures active; no focus traps on controller controls.
- Phone player unchanged.

---

## C4 — Browse, Search, Extensions, Sources — *complete*

**Goal:** Content discovery and extension/source management usable on TV.
**Result:** TV Browse tab with Sources / Extensions / Repositories tabs + Search action; TV source-browse paged grid (Popular/Latest); TV Global Search with text field + system IME; TV extension actions dialog (Trust/Update/Uninstall) and extension repository add/delete dialogs. Verified UI/navigation on `Television_720p`; network-dependent extension install/update and non-local source results could not be exercised on the offline emulator (documented in `STATE.md`; tracked in T6).

**Tasks**
- Global search with system/on-screen keyboard; browse popular/latest; source list.
- Extensions screen: list/install/uninstall/update; repository management.
- Source browsing (webview-based screens if applicable) — inventory what is actually usable with D-pad/remote.
- Record any WebView/keyboard blockers rather than hiding them.

**Acceptance**
- Search and source browsing usable on emulator where technically possible; blockers documented in `STATE.md` with proposed fallback for C6.
- Extension install/update flow works or has documented TV workaround.

---

## C5 — Secondary screens & pruning phone-only features — *complete*

**Goal:** Settings and secondary destinations reachable and sane on TV.
**Result:** TV Updates, History (opens TV player), Airing calendar, Downloads queue, More hub, TV Settings (8 safe toggles), About and phone-only explanation notices implemented under `app/src/tv/.../ui/tv/` with routes `TvSettingsRoute`/`TvNoticeRoute` and pushed `AiringRoute`/`DownloadQueueRoute`/`AboutRoute`; cast proxy service removed from TV manifest; phone-only features (gestures, cast, widgets, storage/backup pickers, onboarding) hidden or explicitly disabled with notices. Tab selection/focus preservation and focus-steal fixes verified on `Television_720p`. See `STATE.md` C5 evidence; remaining gaps tracked as T7 (plus existing T2–T6).

**Tasks**
- Settings tree: D-pad focus order, remove/adjust touch-only entries (gestures, some appearance/onboarding), readable 10-foot layouts.
- Updates, History, Airing calendar, Downloads queue, Backup/Restore, storage/local source pickers — verify or gracefully disable with explanation.
- Hide phone-only features in TV variant: cast, widgets, onboarding permissions/storage steps simplified.

**Acceptance**
- All reachable secondary screens either usable with D-pad or explicitly disabled with a clear TV-appropriate message; list in `STATE.md`.
- Phone build unchanged.

---

## C6 — Accounts, trackers & web-dependent flows — *complete*

**Goal:** Handle everything depending on WebView/OAuth.
**Result:** TV Trackers hub (More → Trackers) with live login state and logout confirmation; Kitsu credentials TV dialog with system IME; in-app OAuth WebView (`TvOAuthScreen`) that loads provider auth pages with D-pad spatial navigation, visible focus outline, synthetic-tap TV keyboard opening, and `animiru://<provider>-auth` redirect interception/login handoff for AniList/MAL/Shikimori/Simkl/Bangumi/Hikka; TV-safe `TvTrackLoginActivity` for external-browser redirects; generic `TvWebPageScreen` + BrowseSource `Source page` button for source login/Cloudflare-cookie workaround. Verified real AniList OAuth page load (incl. Cloudflare Turnstile), D-pad focus/IME/typing/link navigation, Kitsu API failure path, logout, redirect handling on `Television_720p`. Flow classifications are recorded in `STATE.md` C6 decisions.

**Tasks**
- Trackers (AniList, MAL, etc.): TV-friendly sign-in (e.g. device/QR or documented workaround) or documented limitation.
- Cloudflare / source auth flows; notifications if kept.
- Extension repository setup via TV input.

**Acceptance**
- Each tracker/web flow classified Works / Workaround / Unsupported in `STATE.md`, with behavior verified when possible on emulator.

---

## C7 — Hardening & release readiness — *complete*

**Goal:** Stable, performant TV build ready to ship.
**Result:** TV first-run welcome flow (`TvWelcomeScreen`, 3 steps, D-pad/Back, sets onboarding pref once); TV launcher label `Animiru TV` + banner; release build (R8 + resource shrink + baseline profiles) produces per-ABI APKs and installs on `Television_720p`; full QA checklist verified on emulator (cold start 461-525ms on 2GB / 682-808ms on 1GB AVD, D-pad-only main flow pass, sleep/resume on shell and player, network-loss error/Retry recovery, 1GB low-RAM WebView + local playback, background trim/process-kill recovery, phone debug smoke); user-facing `TV-README.md` written and linked. All QA is emulator-only; physical TV device QA and production signing/distribution remain as follow-ups (documented in `STATE.md`/`TODO.md`).

**Tasks**
- TV banner/icon, app name, versioning, package id.
- Performance pass on low-end profile; R8 enabled; ABI policy (arm64-v8a + x86_64 emulator).
- Onboarding/first-run TV flow.
- QA checklist: cold start, D-pad-only pass through main flows, sleep/resume, network loss, low RAM.
- User-facing docs/README for the TV build.

**Acceptance**
- Release build installs and passes QA checklist on emulator; physical device test results recorded if available.
