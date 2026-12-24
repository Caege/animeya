# TV Port — State Ledger

> **Every agent updates this file before ending a session.** Append to the handoff log; keep the snapshot and tables current.

## Snapshot

- **Updated:** 2026-12-24
- **Branch:** `animiru-new-main` in the working tree (create/switch to `tv-port` to finish C0)
- **HEAD:** `1f93e2085` + uncommitted changes (AGP pin, `docs/tv-port/`)
- **Current checkpoint:** C0 — Baseline & scaffolding (in progress)
- **Next checkpoint:** C1 — TV app shell

## Checkpoint log

| CP | Status | Commit | Evidence | Notes |
|---|---|---|---|---|
| C0 | in progress | — | docs written; AGP pinned to 9.4.1; sync/build verification pending | see C0 checklist |
| C1 | not started | | | |
| C2 | not started | | | |
| C3 | not started | | | |
| C4 | not started | | | |
| C5 | not started | | | |
| C6 | not started | | | |
| C7 | not started | | | |

## C0 checklist

- [x] Docs scaffolded (`README.md`, `checkpoints.md`, `STATE.md`)
- [x] AGP pinned to `9.4.1` in `gradle/libs.versions.toml`
- [ ] Create/switch to `tv-port` branch and commit baseline
- [ ] Verify Gradle sync + `.\gradlew.bat :app:assembleDebug` pass with pinned AGP
- [ ] Smoke-launch on `Medium_Phone` AVD to confirm phone baseline intact

## Open decisions / questions

- **C1 — flavor vs module:** default recommendation is a `tv` product flavor inside `:app` (`app/src/tv/...`) because ViewModels live in `:app` and a separate `:app-tv` module would require extracting them first. Record the chosen approach and rationale here.
- **C1 — `androidx.tv:tv-material` compatibility** with Compose BOM `2026.12.00` / Kotlin `2.5.0` / Metro DI. Verify at C1 start.
- **C4/C6 — WebView/auth flows** on TV (extensions, Cloudflare, tracker OAuth): inventory in C4, decide workarounds vs graceful degradation in C6.

## Known issues

- Android Studio 2026.1.4 rejects AGP 9.5.3 → pinned to 9.4.1 (see `README.md`). Upstream sync will conflict on `gradle/libs.versions.toml:4`; re-apply `9.4.1`.
- No TV code exists yet. `origin/animiru-tv-main` is stale reference only.

## Kickoff prompt for the next agent

```
You are continuing the Animiru → Android TV port in C:\Users\mrcap\StudioProjects\AnimiruTV.
Read docs/tv-port/README.md, docs/tv-port/STATE.md, and docs/tv-port/checkpoints.md first.
Resume at the "Current checkpoint" in STATE.md. Follow the agent workflow in README.md and
update STATE.md before ending the session.
```

## Handoff log (append-only)

### 2026-12-24 — session 1

- Interviewed repo structure: single-activity Compose app; ViewModels in `:app`; shared non-UI modules reusable; upstream sync active; `origin/animiru-tv-main` stale.
- Confirmed upstream remote = `origin` → `https://github.com/animiruorg/Animiru.git`; pulled `animiru-new-main` to `1f93e2085`.
- Identified Android Studio 2026.1.4 / AGP 9.5.3 mismatch; pinned `android-gradle = "9.4.1"` in `gradle/libs.versions.toml`.
- Authored `docs/tv-port/` (README, checkpoints C0–C7, this ledger).
- **Not yet done:** `tv-port` branch, baseline commit, build/sync verification, emulator smoke test.
