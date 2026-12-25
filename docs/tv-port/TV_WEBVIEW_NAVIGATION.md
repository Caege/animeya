# TV WebView Spatial Navigation & Focus

Reference for the D-pad navigation and focus system used by TV WebViews.
This document describes the **current implementation** in
`app/src/tv/java/eu/kanade/tachiyomi/ui/tv/TvWebView.kt` (verified against source
on 2026-12-25). If the code changes, treat the source as authoritative and update
this document.

## Scope and consumers

The shared WebView stack is used by two TV screens:

- `TvOAuthScreen` — tracker OAuth login pages (AniList, MyAnimeList, Shikimori,
  Simkl, Bangumi, Hikka). Wired from `TvTrackersScreen` → `TvOAuthRoute` in
  `TvApp.kt`.
- `TvWebPageScreen` — generic source web page (source login / Cloudflare
  cookie workaround), pushed from `TvBrowseSourceScreen`.

Both wrap `TvWebViewContent(...)`, which creates a `TvNavigableWebView`.
The spatial focus system only operates on **HTML DOM elements inside the main
document**, not on Android Views or Compose focusables.

## Source map

| Location | Symbol / purpose |
|---|---|
| `app/src/tv/java/eu/kanade/tachiyomi/ui/tv/TvWebView.kt:66` | `TvNavigableWebView` (private `WebView` subclass) |
| `TvWebView.kt:68-96` | `dispatchKeyEvent` — intercepts D-pad and OK/Enter |
| `TvWebView.kt:98-112` | `navigate(dx, dy)` — runs spatial navigation JS |
| `TvWebView.kt:114-143` | `activateOrTap()` — runs activation JS and dispatches synthetic touch |
| `TvWebView.kt:146-173` | `activationScript()` — editable/link/button activation |
| `TvWebView.kt:177-284` | `TvWebViewContent` — WebView setup, client callbacks, CSS injection |
| `TvWebView.kt:286-434` | `spatialNavScript(dx, dy)` — candidate discovery, scoring, DOM focus |
| `TvWebView.kt:436-444` | `focusStyleScript()` — injected focus outline CSS |
| `TvWebView.kt:446-469` | `focusEventsDebugScript()` — temporary `[TVNAV]` focus event logging |
| `TvWebView.kt:488-545` | `TvWebPageScreen` |
| `TvWebView.kt:547-687` | `TvOAuthScreen` |
| `TvWebView.kt:753-815` | OAuth redirect host matching/parsing/handoff |
| `app/src/tv/java/eu/kanade/tachiyomi/ui/tv/TvApp.kt:112-133` | Routes for Trackers/OAuth/WebPage screens |
| `app/src/tv/java/eu/kanade/tachiyomi/ui/tv/TvTrackersScreen.kt` | Tracker list; launches `TvOAuthRoute` with provider auth URL |
| `app/src/tv/AndroidManifest.xml:5-10` | TV requires leanback, does **not** require touchscreen |
| `app/src/tv/res/values/strings.xml:92-103` | TV OAuth/Web page hint and error strings |

Broader TV WebView/OAuth verification and limitations are recorded in
`README.md` and `STATE.md` (C6/C7 sections). This file focuses on the
navigation/focus mechanism.

## End-to-end flow

```text
Android D-pad / OK KeyEvent
  ↓
TvNavigableWebView.dispatchKeyEvent(event)
  ├─ DPAD_UP/DOWN/LEFT/RIGHT (ACTION_DOWN)
  │    → navigate(dx, dy)
  │    → evaluateJavascript(spatialNavScript(dx, dy))
  │    → JS finds visible candidate, clears old tags, picks best, tags it,
  │      calls el.focus(), scrollIntoView(center)
  │    → returns "editable" or "other"
  │    → Kotlin callback: if "editable" and WebView lacks Android focus, requestFocus()
  │
  └─ DPAD_CENTER / ENTER (ACTION_DOWN)
       → activateOrTap()
       → evaluateJavascript(activationScript())
       → returns:
            "editable|<xRatio>|<yRatio>" → synthetic ACTION_DOWN/UP tap at
                                            mapped WebView coordinates (opens TV IME)
            "navigated"                 → anchor: window.location.href = el.href
            "clicked"                   → other element: el.click()
            "none"                      → no-op
```

## D-pad interception and key handling

`TvNavigableWebView.dispatchKeyEvent` (lines 64-90) consumes the keys before
WebView's normal key handling:

```kotlin
override fun dispatchKeyEvent(event: KeyEvent): Boolean {
    val keyCode = event.keyCode
    if (keyCode == KeyEvent.KEYCODE_DPAD_CENTER || keyCode == KeyEvent.KEYCODE_ENTER) {
        if (event.action == KeyEvent.ACTION_DOWN) {
            activateOrTap()
        }
        return true
    }
    val isNavigationKey = when (keyCode) {
        KeyEvent.KEYCODE_DPAD_UP,
        KeyEvent.KEYCODE_DPAD_DOWN,
        KeyEvent.KEYCODE_DPAD_LEFT,
        KeyEvent.KEYCODE_DPAD_RIGHT,
        -> true
        else -> false
    }
    if (!isNavigationKey) return super.dispatchKeyEvent(event)
    if (event.action == KeyEvent.ACTION_DOWN) {
        when (keyCode) {
            KeyEvent.KEYCODE_DPAD_UP -> navigate(0, -1)
            KeyEvent.KEYCODE_DPAD_DOWN -> navigate(0, 1)
            KeyEvent.KEYCODE_DPAD_LEFT -> navigate(-1, 0)
            KeyEvent.KEYCODE_DPAD_RIGHT -> navigate(1, 0)
        }
    }
    return true
}
```

Current behavior:

- **All** `DPAD_CENTER` / `ENTER` events return `true`; activation runs only on
  `ACTION_DOWN`.
- All D-pad arrow events return `true`; `navigate` runs only on `ACTION_DOWN`.
- All other keys (including Back, volume, media keys, etc.) go to
  `super.dispatchKeyEvent(event)` unless handled elsewhere in the Compose
  hierarchy (e.g. `BackHandler` on the TV screen).
- There is no explicit `repeatCount` check. Held D-pad keys produce repeat
  `ACTION_DOWN` events, so repeats invoke navigation.
- `dispatchKeyEvent` is used because WebView's own key path bypasses an
  `OnKeyListener`.

## DOM focus vs Android View focus

These are two separate layers and both are required:

### Android View focus

- `TvWebViewContent` configures the single WebView view with:

  ```kotlin
  isFocusable = true
  isFocusableInTouchMode = true
  ```

  and requests Android focus after `loadUrl`:

  ```kotlin
  loadUrl(url)
  post { requestFocus() }
  ```

- Individual HTML fields are **not** Android Views. Android focus remains on the
  WebView; the page reports which DOM element is focused via
  `document.activeElement`.
- After navigation, if the JS spatial script lands on an editable element
  (`result == "\"editable\""`), `navigate` calls `requestFocus()` on the
  WebView **only when `hasFocus()` is false** (lines 98-112). This keeps the
  WebView focused for the synthetic tap/IME without re-requesting Android focus
  while the WebView already owns it. Re-requesting focus on an already-focused
  WebView was observed on MyAnimeList's login page to drop DOM focus from the
  username field, focus the top header link, and scroll back to the top, which
  prevented moving from username to password with Down.

### DOM focus

- `spatialNavScript` explicitly calls `best.focus()` inside the page and tracks
  the chosen element with `data-tv-focus="1"`.
- Browser CSS `:focus` styling and the injected `data-tv-focus` selector make
  the focused element visible.
- `activationScript` reads the tagged element (falling back to
  `document.activeElement`).

Compose `FocusRequester`s in `TvWebView.kt` are used by error panels
(`TvWebErrorPanel`) and other TV screens, not for focusing elements inside the
web page.

## Focusable element selection and visibility filtering

`spatialNavScript(dx, dy)` is generated per D-pad press and injected with
`evaluateJavascript`. It first clears previous tags:

```js
var tagged = document.querySelectorAll('[data-tv-focus]');
for (var t = 0; t < tagged.length; t++) tagged[t].removeAttribute('data-tv-focus');
```

Base candidate selector (lines 309-310):

```js
var sel = 'a[href],button,input,select,textarea,[role="button"],[tabindex]:not([tabindex="-1"])';
var baseEls = Array.prototype.slice.call(document.querySelectorAll(sel));
```

Non-semantic clickable elements are added as **extras** (for example AniList's
`<div class="submit">Login</div>`). The script scans `div, span, li, label, p`
for elements that have `cursor: pointer`, non-empty text, are not inside a base
candidate, and do not contain a base candidate; only the innermost matching
extra is kept to avoid nested duplicates:

```js
var extraTags = Array.prototype.slice.call(document.querySelectorAll('div,span,li,label,p'));
var extraEls = extraTags.filter(function(el) {
  if (el.matches(sel)) return false;
  if (el.closest(sel)) return false;
  if (el.querySelector(sel)) return false;
  if (getComputedStyle(el).cursor !== 'pointer') return false;
  if (!(el.textContent || '').replace(/\s+/g, ' ').trim()) return false;
  return true;
});
var leafExtras = extraEls.filter(function(el) {
  for (var k = 0; k < extraEls.length; k++) {
    if (extraEls[k] !== el && el.contains(extraEls[k])) return false;
  }
  return true;
});
var all = baseEls.concat(leafExtras);
```

Extras may not be natively focusable. Before `.focus()`, the script gives them
`tabindex="-1"` if `best.tabIndex < 0`, so DOM focus actually moves to them and
the next D-pad press can compare from their center (`addedTabindex=true` in
`FOCUS` logs).

Visibility filter (`visible`, lines 250-258):

```js
function visible(el) {
  if (el.disabled) return false;
  var r = el.getBoundingClientRect();
  if (r.width < 2 || r.height < 2) return false;
  var s = getComputedStyle(el);
  if (s.display === 'none' || s.visibility === 'hidden') return false;
  if (r.bottom <= 0 || r.top >= window.innerHeight || r.right <= 0 || r.left >= window.innerWidth) return false;
  return true;
}
```

Important details:

- It only queries the **main document**. See "Known limitations".
- Candidates must be enabled, at least 2×2 CSS px, `display != none`,
  `visibility != hidden`, and not completely outside the current viewport.
- It does **not** inspect `aria-hidden`, `inert`, `opacity`, `pointer-events`,
  or whether an element is clipped by an ancestor with `overflow: hidden`.
- If no visible candidates exist (`els.length === 0`), it scrolls and returns
  `'other'`:

  ```js
  window.scrollBy(dx * window.innerWidth * 0.5, dy * window.innerHeight * 0.5);
  ```

## Initial focus and directional candidate scoring

### Current focus validity

The script reads `document.activeElement`:

```js
var cur = document.activeElement;
var curValid = cur && cur !== document.body && els.indexOf(cur) >= 0;
var best = null;
```

If the active element is invalid/body/not in the filtered candidate list
(lines 267-271):

```js
for (var i = 0; i < els.length; i++) {
  if (isEditable(els[i])) { best = els[i]; break; }
}
if (!best) best = els[0];
```

Current behavior:

- **First D-pad press with no valid focus picks the first editable element in
  DOM order**, not necessarily the visually first field or the first focusable
  link.
- If there is no editable candidate, it picks the first focusable element in
  DOM order.
- On an AniList OAuth page this focused the Email field first (verified in C6).
- If there are no candidates at all, it only scrolls (above).

### Directional scoring

When a valid element is already focused, candidates must lie in the pressed
direction from the current center (lines 272-293):

```js
var cr = cur.getBoundingClientRect();
var ccx = cr.left + cr.width / 2;
var ccy = cr.top + cr.height / 2;
var bestScore = Infinity;
for (var j = 0; j < els.length; j++) {
  var el = els[j];
  if (el === cur || el.contains(cur) || cur.contains(el)) continue;
  var r = el.getBoundingClientRect();
  var ex = r.left + r.width / 2;
  var ey = r.top + r.height / 2;
  var ddx = ex - ccx;
  var ddy = ey - ccy;
  if (dx > 0 && ddx <= 2) continue;
  if (dx < 0 && ddx >= -2) continue;
  if (dy > 0 && ddy <= 2) continue;
  if (dy < 0 && ddy >= -2) continue;
  var primary = dx !== 0 ? Math.abs(ddx) : Math.abs(ddy);
  var cross = dx !== 0 ? Math.abs(ddy) : Math.abs(ddx);
  var score = primary + cross * 2.5;
  if (score < bestScore) { bestScore = score; best = el; }
}
```

Algorithm:

1. Center = bounding-box center (`getBoundingClientRect`), in CSS pixels.
2. Skip the current element, its ancestors, and its descendants.
3. Require the candidate center to be more than 2 CSS px in the requested
   direction (`<= 2` / `>= -2` are rejected). This is a directional gate, not a
   full geometric overlap test.
4. Score = distance along the pressed axis (`primary`) + 2.5× distance on the
   perpendicular axis (`cross`). Lower wins.
5. Ties keep the first matching element in DOM order because comparison is
   strict `<`.
6. The cross-axis penalty makes the algorithm prefer elements roughly aligned
   with the current one rather than jumping diagonally.

If no candidate is found in that direction (lines 294-297), it scrolls the
page by half a viewport and returns `'other'`; **focus does not move**:

```js
if (!best) {
  window.scrollBy(dx * window.innerWidth * 0.5, dy * window.innerHeight * 0.5);
  return 'other';
}
```

## Applying focus and `data-tv-focus` tracking

After choosing `best`:

```js
best.setAttribute('data-tv-focus', '1');
if (best.tabIndex < 0) best.setAttribute('tabindex', '-1');
best.focus();
try { best.scrollIntoView({block: 'center', inline: 'center'}); } catch (e) { best.scrollIntoView(); }
return isEditable(best) ? 'editable' : 'other';
```

Effects:

1. Old `data-tv-focus` attributes are cleared at the start of every spatial
   navigation; the newly selected element is tagged `data-tv-focus="1"`.
2. Non-focusable extracted extras receive `tabindex="-1"` so DOM focus can
   actually land on them.
3. DOM `.focus()` is called on the element.
4. The element is scrolled to the center of the viewport when supported, with
   a plain `scrollIntoView()` fallback.
5. If the element is editable, the script returns `'editable'`; otherwise
   `'other'`. Kotlin uses this to call `WebView.requestFocus()` for
   `'editable'` only when the WebView does not already have Android focus
   (the JSON-encoded result is `"\"editable\""`).

`activationScript` looks up the tracked element first:

```js
var el = document.querySelector('[data-tv-focus="1"]');
if (!el || !document.contains(el)) el = document.activeElement;
if (!el || el === document.body || el === document.documentElement) return 'none';
```

The `data-tv-focus` tag is what OK uses as the primary target. If the tag no
longer exists in the document it falls back to `document.activeElement`.
Note that activation does not re-run visibility checks; if a page mutates DOM
while leaving a stale tagged element in place, the tag wins until the next
D-pad navigation clears tags or page navigation occurs.

## Focus indicator CSS injection

`onPageFinished` injects `focusStyleScript()` (lines 193-195):

```kotlin
override fun onPageFinished(view: WebView, url: String?) {
    view.evaluateJavascript(focusStyleScript(), null)
}
```

Script (lines 310-318):

```js
(function() {
  if (document.getElementById('__tv_focus_style')) return;
  var s = document.createElement('style');
  s.id = '__tv_focus_style';
  s.innerHTML = '*:focus, [data-tv-focus="1"] { outline: 3px solid #7cb3ff !important; outline-offset: 3px !important; }';
  (document.head || document.documentElement).appendChild(s);
})();
```

- Guarded by style element id `__tv_focus_style`, so it is not duplicated on
  repeated `onPageFinished` calls in the same document.
- Matches both native `:focus` and the custom `data-tv-focus="1"` attribute.
- Style is injected only in `onPageFinished`; there is no later re-injection on
  DOM replacement.
- The blue outline (`#7cb3ff`, 3px, 3px offset, `!important`) is the visible
  focus indicator on the TV.

## OK / Enter activation behavior

`dispatchKeyEvent` calls `activateOrTap()` on `DPAD_CENTER` / `ENTER`
`ACTION_DOWN`. It evaluates `activationScript()` (lines 123-150):

### Editable detection

```js
function isEditable(node) {
  if (!node) return false;
  if (node.tagName === 'TEXTAREA') return true;
  if (node.tagName === 'INPUT') {
    var t = (node.getAttribute('type') || 'text').toLowerCase();
    return ['text','email','password','search','tel','url','number'].indexOf(t) >= 0;
  }
  return !!node.isContentEditable;
}
```

Editable fields are `textarea`, contentEditable elements, and `input` types
`text`, `email`, `password`, `search`, `tel`, `url`, `number` (missing type
defaults to `text` in this check).

### Editable fields → synthetic tap for TV IME

For editable fields the JS returns the element center as viewport-normalized
ratios:

```js
if (isEditable(el)) {
  var r = el.getBoundingClientRect();
  var x = (r.left + r.width / 2) / Math.max(window.innerWidth, 1);
  var y = (r.top + r.height / 2) / Math.max(window.innerHeight, 1);
  return 'editable|' + x + '|' + y;
}
```

Kotlin callback:

```kotlin
evaluateJavascript(activationScript()) { result ->
    val value = result?.trim('"').orEmpty()
    if (value.startsWith("editable|")) {
        val parts = value.split("|")
        val rx = parts.getOrNull(1)?.toFloatOrNull() ?: return@evaluateJavascript
        val ry = parts.getOrNull(2)?.toFloatOrNull() ?: return@evaluateJavascript
        val x = rx.coerceIn(0f, 1f) * width
        val y = ry.coerceIn(0f, 1f) * height
        val downTime = SystemClock.uptimeMillis()
        val down = MotionEvent.obtain(downTime, downTime, MotionEvent.ACTION_DOWN, x, y, 0)
        dispatchTouchEvent(down)
        down.recycle()
        postDelayed({
            val up = MotionEvent.obtain(downTime, SystemClock.uptimeMillis(), MotionEvent.ACTION_UP, x, y, 0)
            dispatchTouchEvent(up)
            up.recycle()
        }, 60)
    }
}
```

What this does:

1. `evaluateJavascript` returns a JSON-encoded string; `trim('"')` removes the
   surrounding quotes.
2. Parse normalized x/y from `editable|rx|ry`.
3. Clamp ratios to `0..1`, scale to the WebView's current pixel width/height.
4. Dispatch `MotionEvent.ACTION_DOWN` immediately and `ACTION_UP` 60 ms later
   through `dispatchTouchEvent`.
5. This synthetic touch gesture makes Chromium treat the interaction as a user
   gesture, which opens the system TV keyboard/IME for the field.

Current implementation details:

- It uses touch events, not key injection; text entry is handled by the
  system/Leanback IME, not by a custom keyboard.
- Down event uses `downTime = uptimeMillis()` for both event times; up uses the
  same `downTime` and current uptime.
- There is no `ACTION_CANCEL`, pointer index, or cancel-on-interruption logic.
- Only the center point is tapped; field selection/caret position is whatever
  the page determines from that tap.

### Links

If the focused element is an anchor with `href`:

```js
if (el.tagName === 'A' && el.href) {
  window.location.href = el.href;
  return 'navigated';
}
```

This assigns `location.href` directly rather than calling `.click()`.

### Buttons and other elements

Everything else calls:

```js
el.click();
return 'clicked';
```

This includes buttons, elements with `role="button"`, `select` elements,
non-text inputs (checkbox/radio/etc.), and other focusable elements.

### No focused element

Returns `'none'`; Kotlin does nothing.

## WebView setup relevant to navigation

`TvWebViewContent` (lines 154-231) sets:

- `javaScriptEnabled = true`, `domStorageEnabled = true`,
  `databaseEnabled = true`, `javaScriptCanOpenWindowsAutomatically = true`
- `setSupportMultipleWindows(false)` — popup windows are disabled
- `mediaPlaybackRequiresUserGesture = false`
- `mixedContentMode = MIXED_CONTENT_COMPATIBILITY_MODE`
- Focusable/focusable-in-touch-mode WebView
- Custom `WebViewClient`:
  - `onPageFinished` → injects focus CSS
  - `shouldOverrideUrlLoading` → delegates to `onUrlOverride`, then blocks
    non-http(s) schemes
  - `onReceivedError` (main frame) → error callback / TV error panel
  - `onReceivedSslError` → cancels and reports error
  - `onRenderProcessGone` → reports renderer stopped
- `loadUrl(url)` then `post { requestFocus() }`

## Known limitations

### Main-document elements only (iframes and shadow DOM)

`document.querySelectorAll(sel)` and `document.activeElement` only see the
main document's light DOM. Consequently:

- Elements inside `<iframe>` documents are **not** discovered or focused.
  Cross-origin iframes cannot be accessed from the parent document at all;
  same-origin iframe traversal/wiring would be new code.
- Elements inside shadow DOM trees (open or closed) are **not** returned by
  the top-level `document.querySelectorAll`; there is no `shadowRoot` traversal.
- Focus/coordinates are computed in the main viewport; nested document
  coordinate spaces are not mapped.

This is the main known limitation for complex OAuth/Cloudflare/source pages.

### Other current limitations

- **No free cursor/pointer mode.** Navigation snaps between DOM candidates.
  Non-semantic clickable elements are only discovered by the cursor-pointer +
  non-empty-text heuristic described above; icon-only or non-pointer-styled
  controls can still be missed, and pointer-styled non-controls can be picked up.
- **Extra clickable elements get `tabindex="-1"`** the first time they are
  focused so `.focus()` and `document.activeElement` work; activation still
  uses `el.click()`.
- **No hover behavior.** Only `.focus()` and `.click()` are used; CSS
  `:hover` menus/tooltips are not activated.
- **Popup windows disabled** (`setSupportMultipleWindows(false)`), and anchor
  activation ignores `target` (assigns `location.href`).
- **No web history Back handling in the WebView itself.** The containing TV
  screen's `BackHandler` exits the screen (when the IME is not consuming Back);
  there is no `goBack()` history walk.
- **Scrolling is only a half-viewport step** when there is no candidate in the
  pressed direction. Offscreen elements are filtered out by the viewport
  test, so scrolling exposes them for the next D-pad press.
- **First editable selection is DOM order**, not visual reading order.
- **Focus and activation rely on `data-tv-focus`**; DOM re-renders after
  navigation can leave a stale tag until the next D-pad press or page change.
- **No `repeatCount` filtering** on D-pad key repeats.
- **Text/date/other input types**: `isEditable` only recognizes the listed
  types. `date`, `time`, `month`, `checkbox`, `radio`, `file`, `range`, etc.
  fall through to `el.click()` and may open native/browser UI that is not
  handled by the TV spatial system. Not all of these were exercised in QA.
- **CSS outline injection** happens on `onPageFinished`; pages that replace the
  style element or head later may lose the visible outline.
- **Synthetic tap coordinate mapping** relies on CSS viewport dimensions
  (`window.innerWidth/innerHeight`) matching the WebView view dimensions.
  Zoom, unusual viewport settings, or transformed elements should be tested
  before relying on it.
- **QA coverage**: real AniList OAuth page + Cloudflare Turnstile + D-pad
  focus/outline + OK → TV IME + typing + Back-to-hide-keyboard + link
  navigation were verified on `Television_720p` (C6/C7). AniList password→Login
  and MyAnimeList username↔password focus fixes were verified on debug in
  2026-12-25. Other providers share this flow but were not individually
  exercised; arbitrary source pages and iframe/shadow-DOM forms were not
  verified. **Tracker authentication with real accounts/actual data is not
  verified** (see `TODO.md` T8 and `STATE.md`): only login UI/provider pages,
  failure paths, synthetic redirects, and temp-seeded logout were exercised;
  no real OAuth token exchange, valid-account Kitsu sign-in, or provider sync
  completed on TV.

## Architectural decisions and modification pitfalls

### Why this design (current rationale)

- Android TV remotes emit D-pad key events and the TV manifest does not require
  a touchscreen. WebView/Chromium does not provide a Leanback-style focus
  traversal, so the app supplies one via injected JS.
- DOM focus snapping is deterministic and visible on a 10-foot screen, unlike
  free pointer movement across small targets.
- Editable fields need a **user-gesture-like touch** for Chromium to open the
  system TV IME; JS `.focus()` alone was not sufficient for that, hence the
  synthetic `MotionEvent` tap.
- Focus styling is injected into the page so focus remains visible regardless
  of the provider's own CSS.

### Implementation pitfalls when changing this system

1. **Keep the coupling in sync.** `data-tv-focus="1"` is used by
   `spatialNavScript`, `focusStyleScript`, `activationScript`, and the
   navigation callback. Renaming it requires updating all of those.
2. **Respect `evaluateJavascript` JSON quoting.** The script's return value
   `'editable'` arrives as `"\"editable\""`; `navigate` compares exactly.
   `activationScript` results are parsed with `trim('"')` and `|` splitting.
   Changing return formats breaks Kotlin parsing and IME opening.
3. **Do not change activation to `.click()` for editable fields** unless you
   also verify the TV IME still opens. The synthetic touch dispatch is
   deliberate.
4. **Coordinate transforms need care.** If adding zoom, DPI scaling, CSS
   transforms, or scrolling-aware mapping, derive coordinates consistently from
   `getBoundingClientRect()` / viewport metrics and test on the TV AVD/device.
   Changing to `visualViewport` or raw pixels must be validated against IME
   placement.
5. **If extending traversal (iframes/shadow DOM), handle coordinate spaces and
   focus ownership separately.** For same-origin iframes, element rects are in
   the iframe's viewport; converting to main-WebView coordinates requires
   adding the iframe's offset. Shadow roots need explicit recursive query and
   active-element traversal. Cross-origin iframes may require a different
   strategy and cannot be scripted via the parent document.
6. **Avoid stale tags when page state changes.** If the page re-renders or
   removes the focused node, consider validating the tagged element's visibility/
   connectedness before activation; currently only `document.contains(el)` is
   checked in `activationScript`.
7. **Test key repeat behavior** if debouncing or changing `dispatchKeyEvent`;
   currently repeated `ACTION_DOWN` events trigger repeated navigation.
8. **Do not call `requestFocus()` on an already-focused WebView after DOM
   focus moves.** Calling it unconditionally after `kind == "editable"` caused
   MyAnimeList's login page to lose DOM focus on `#loginUserName`, focus the top
   header link, and scroll to the top. Guard with `hasFocus()`; if changing this
   path, verify Down/Up between username and password and OK-to-open-TV-IME.
9. **Keep fallback behavior defined.** If no candidate/editable is found, the
   current code returns `'other'`/`'none'`; callers rely on those strings and
   should not assume focus changed.
10. **Do not duplicate this logic in individual screens.** `TvOAuthScreen` and
    `TvWebPageScreen` both use `TvWebViewContent`; changes belong in
    `TvWebView.kt` unless a screen-specific override is truly needed.
11. **Verify on emulator/device, not just build.** Useful checks: D-pad focus
    outline on first press, field-to-field navigation, OK opens system TV
    keyboard, Back hides keyboard, link/button activation, error/Retry screens,
    and the existing OAuth/source-page regression flows described in
    `STATE.md`/`README.md`.

### Recommendations (not currently implemented)

Clearly optional ideas; none of these exist in the current code:

- A virtual pointer/cursor mode as a fallback for pages with canvas, non-
  semantic controls, or unusual layouts.
- Recursive traversal of open shadow roots and same-origin iframes.
- Re-validating the `data-tv-focus` target (visible/connected) before
  activation, or tagging by a stable reference rather than querying the first
  matching attribute.
- Configurable spatial scoring/cross-axis weights, or directional scroll
  alignment when no candidate exists.
- Explicit handling for `<select>`, date/time inputs, and other native browser
  pickers.
- Automated instrumentation for the JS navigation script/coordinate mapping.
