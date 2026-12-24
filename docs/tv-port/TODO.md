# TV Port — TODO / Backlog

Tracked follow-ups for the TV port. When an item is done, mark it done here with the commit SHA and fold its acceptance checks into the relevant checkpoint in `checkpoints.md` / `STATE.md`.

---

## T1 — Rail focus should update displayed section immediately (no OK required)

**Status:** implemented (`6b3aab3d6`) — build verified; pending user screen verification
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
