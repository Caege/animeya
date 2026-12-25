# AGENT.md — Instructions for AI Coding Agents

This repository is the Animiru Android TV port. Work happens on branch
`tv-port`; phone behavior must not regress. These instructions apply to every
AI coding agent session unless the user explicitly gives different directions.

## Read first

1. `AI_HANDOFF.md` — concise current state and environment notes.
2. `docs/tv-port/README.md` — architecture, locked strategy, current TV
   implementation.
3. `docs/tv-port/STATE.md` — snapshot, decisions, known issues, handoff log.
4. `docs/tv-port/TODO.md` — tracked backlog and acceptance criteria.
5. `docs/tv-port/checkpoints.md` — C0–C7 scope/acceptance.
6. `docs/tv-port/BUILD_COMMANDS.md` — copy-paste build/emulator commands.
7. `docs/tv-port/TV_WEBVIEW_NAVIGATION.md` — required before changing
   `TvWebView.kt`/WebView D-pad, focus, IME, or activation behavior.
8. `TV-README.md` — user-facing TV behavior/limitations.

Check `git status --short --branch` at the start. Never discard or overwrite
uncommitted user work; inspect it and work with it.

## Branch, remotes, scope

- Active branch: `tv-port` (pushed to `origin` =
  `https://github.com/Caege/animeya.git`).
- `upstream` = `https://github.com/animiruorg/Animiru.git`; do not push TV work
  to upstream or to `animiru-new-main`.
- TV-only UI belongs in `app/src/tv/...`; reuse shared ViewModels/data/trackers
  and avoid modifying phone UI/source sets. Shared edits must be
  behavior-preserving for phone.
- Keep TV strings/resources under `app/src/tv/res/`; never commit test seeds,
  credentials/tokens, screenshots, local prefs, or build artifacts.
- `app/src/tv/.../TvWebView.kt` currently contains `TvWebViewNav` debug logging
  added for remote focus troubleshooting. Keep or remove instrumentation only
  as requested; do not treat those logs as production telemetry.

## Verify before committing

Set `JAVA_HOME` in every plain shell:

```powershell
$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"
```

Minimum gates for TV/code changes:

```powershell
.\gradlew.bat :app:spotlessApply --console=plain
.\gradlew.bat :app:spotlessCheck :app:assembleTvDebug :app:assembleMobileDebug --console=plain
```

- UI/behavior changes must be verified on the TV emulator (`Television_720p`,
  normally `emulator-5554` or `5556`) with D-pad input, screenshots/
  `uiautomator dump`, and `logcat` check for `FATAL EXCEPTION`; record the
  exact evidence in `STATE.md`. If emulator verification could not be done,
  state why.
- Run `:app:assembleTvRelease` when changing release packaging/shipping or when
  preparing distribution artifacts (stop the emulator or cap Gradle heap if
  host memory is low — see `BUILD_COMMANDS.md`).
- Docs-only work does not require a build, but do not claim code was verified
  by a build that was not run.

## Update documentation

Before ending a session, update the relevant docs:

- Append a handoff-log entry to `docs/tv-port/STATE.md` and update its snapshot
  (date, checkpoint status, code commit, verification evidence, known issues).
- Update `docs/tv-port/TODO.md` when closing/creating backlog items.
- Update `docs/tv-port/TV_WEBVIEW_NAVIGATION.md` for any WebView spatial
  navigation/focus/activation change.
- Update `TV-README.md` for user-visible changes/limitations.
- Be explicit about what was actually verified. In particular, **tracker
  authentication is not verified with actual data/real accounts** (T8):
  provider login pages, D-pad/IME flow, failure paths, and synthetic redirects
  were tested, but real successful sign-in/token exchange and remote sync have
  not. Do not claim otherwise unless you actually verify it with real accounts.

## Commit and push policy

Push **completed, verified, self-contained steps** — not every tiny edit and
not unfinished experiments. A step is ready to commit and push when all are
true:

1. The change is a self-contained user-requested fix, feature, checkpoint, or
   documentation task (or a clearly bounded part of one).
2. Required formatting/build gates pass.
3. TV UI/behavior was verified on emulator/device and evidence is recorded, or
   the change is docs-only.
4. Relevant docs (`STATE.md`, `TODO.md`, user/technical docs) are updated.
5. The diff contains no secrets, tokens, temporary test data, local-only
   configuration, screenshots, or unrelated changes.

Typical push points:

- **After each verified bugfix/feature:** commit code with a `tv: ...` message,
  then commit docs/STATE separately (e.g. `tv: record ...` or `docs: ...`),
  and push both commits to `origin tv-port`.
- **After completing a checkpoint (Cx):** commit code and docs together as
  the checkpoint completion, update `STATE.md`/`checkpoints.md`, and push.
- **After a docs-only request or AGENT/documentation update:** commit the
  docs and push.
- **Do not push** when the build/format gates fail, behavior is unverified
  (except documented docs-only edits), work is mid-refactor/incomplete, or the
  diff contains temporary diagnostics/secrets/test artifacts that were not
  explicitly requested. Leave such work local/uncommitted rather than pushing
  a broken branch.

Commit messages:

- Code/behavior: `tv: <imperative summary>` (include checkpoint ID when
  applicable, e.g. `tv: C6 ...`).
- Docs/records: `tv: record <summary>` or `docs: <summary>`.

Push procedure (non-interactive fallback if credential UI hangs):

```powershell
git push origin tv-port

# If the credential helper blocks:
$env:GCM_INTERACTIVE = "Never"
git -c credential.helper= -c credential.helper=manager push origin tv-port
```

Rules: push only `tv-port` to `origin`; never force-push `tv-port`; never push
to `upstream`. After pushing, run `git status --short --branch` and
`git log --oneline -3` to confirm the tree is clean and the commit is on
`origin/tv-port`. If the user explicitly says not to push, obey that
instruction and leave the commit local.

## End-of-session checklist

- [ ] Working tree clean (`git status --short --branch`) or user work clearly
      preserved and explained.
- [ ] `STATE.md` snapshot + handoff log updated with commit SHA and real
      verification evidence.
- [ ] Relevant TODO/technical/user docs updated; unverified areas called out.
- [ ] Verified step pushed to `origin tv-port` (or reason it was left local
      stated).
