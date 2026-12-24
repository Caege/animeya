# TV Port — TODO / Backlog

Tracked follow-ups for the TV port. When an item is done, mark it done here with the commit SHA and fold its acceptance checks into the relevant checkpoint in `checkpoints.md` / `STATE.md`.

---

## T1 — Rail focus should update displayed section immediately (no OK required)

**Status:** open — target: C2
**Created:** 2026-12-24
**Area:** TV shell nav rail (`app/src/tv/java/eu/kanade/tachiyomi/ui/tv/TvApp.kt`)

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
