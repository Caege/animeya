package eu.kanade.tachiyomi.ui.tv

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import android.net.http.SslError
import android.os.SystemClock
import android.util.Log
import android.view.KeyEvent
import android.view.MotionEvent
import android.webkit.ConsoleMessage
import android.webkit.RenderProcessGoneDetail
import android.webkit.SslErrorHandler
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.net.toUri
import androidx.tv.material3.Text
import eu.kanade.tachiyomi.R
import eu.kanade.tachiyomi.data.track.Tracker
import eu.kanade.tachiyomi.data.track.TrackerManager
import kotlinx.coroutines.launch
import mihon.app.di.appGraph
import androidx.compose.ui.res.stringResource as composeStringResource
import androidx.tv.material3.MaterialTheme as TvMaterialTheme

private const val TAG = "TvWebViewNav"

@SuppressLint("ViewConstructor")
private class TvNavigableWebView(context: Context) : WebView(context) {

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        val keyCode = event.keyCode
        if (keyCode == KeyEvent.KEYCODE_DPAD_CENTER || keyCode == KeyEvent.KEYCODE_ENTER) {
            Log.d(TAG, "key ${KeyEvent.keyCodeToString(keyCode)} action=${event.action} repeat=${event.repeatCount}")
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
        Log.d(TAG, "key ${KeyEvent.keyCodeToString(keyCode)} action=${event.action} repeat=${event.repeatCount}")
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

    private fun navigate(dx: Int, dy: Int) {
        Log.d(TAG, "navigate start dx=$dx dy=$dy view=${width}x$height")
        evaluateJavascript(spatialNavScript(dx, dy)) { result ->
            val editable = result == "\"editable\""
            Log.d(TAG, "navigate result dx=$dx dy=$dy raw=$result editable=$editable")
            if (editable) {
                if (hasFocus()) {
                    Log.d(TAG, "requestFocus(WebView) skipped alreadyHasFocus=true")
                } else {
                    val focused = requestFocus()
                    Log.d(TAG, "requestFocus(WebView) result=$focused")
                }
            }
        }
    }

    private fun activateOrTap() {
        Log.d(TAG, "activateOrTap start view=${width}x$height")
        evaluateJavascript(activationScript()) { result ->
            val value = result?.trim('"').orEmpty()
            Log.d(TAG, "activate result raw=$result parsed=$value")
            if (value.startsWith("editable|")) {
                val parts = value.split("|")
                val rx = parts.getOrNull(1)?.toFloatOrNull()
                val ry = parts.getOrNull(2)?.toFloatOrNull()
                if (rx == null || ry == null) {
                    Log.d(TAG, "activate editable parse failed parts=$parts")
                    return@evaluateJavascript
                }
                val x = rx.coerceIn(0f, 1f) * width
                val y = ry.coerceIn(0f, 1f) * height
                Log.d(TAG, "activate editable rx=$rx ry=$ry x=$x y=$y view=${width}x$height")
                val downTime = SystemClock.uptimeMillis()
                val down = MotionEvent.obtain(downTime, downTime, MotionEvent.ACTION_DOWN, x, y, 0)
                val downDispatched = dispatchTouchEvent(down)
                down.recycle()
                Log.d(TAG, "tap DOWN x=$x y=$y dispatched=$downDispatched")
                postDelayed({
                    val up = MotionEvent.obtain(downTime, SystemClock.uptimeMillis(), MotionEvent.ACTION_UP, x, y, 0)
                    val upDispatched = dispatchTouchEvent(up)
                    up.recycle()
                    Log.d(TAG, "tap UP x=$x y=$y dispatched=$upDispatched")
                }, 60)
            }
        }
    }
}

private fun activationScript(): String = """
    (function() {
      var el = document.querySelector('[data-tv-focus="1"]');
      if (!el || !document.contains(el)) el = document.activeElement;
      if (!el || el === document.body || el === document.documentElement) return 'none';
      function isEditable(node) {
        if (!node) return false;
        if (node.tagName === 'TEXTAREA') return true;
        if (node.tagName === 'INPUT') {
          var t = (node.getAttribute('type') || 'text').toLowerCase();
          return ['text','email','password','search','tel','url','number'].indexOf(t) >= 0;
        }
        return !!node.isContentEditable;
      }
      if (isEditable(el)) {
        var r = el.getBoundingClientRect();
        var x = (r.left + r.width / 2) / Math.max(window.innerWidth, 1);
        var y = (r.top + r.height / 2) / Math.max(window.innerHeight, 1);
        return 'editable|' + x + '|' + y;
      }
      if (el.tagName === 'A' && el.href) {
        window.location.href = el.href;
        return 'navigated';
      }
      el.click();
      return 'clicked';
    })();
""".trimIndent()

@SuppressLint("SetJavaScriptEnabled")
@Composable
internal fun TvWebViewContent(
    url: String,
    modifier: Modifier = Modifier,
    onUrlOverride: (Uri) -> Boolean = { false },
    onMainFrameError: (String) -> Unit = {},
) {
    val currentOnUrlOverride by rememberUpdatedState(onUrlOverride)
    val currentOnMainFrameError by rememberUpdatedState(onMainFrameError)

    AndroidView(
        modifier = modifier,
        factory = { context ->
            TvNavigableWebView(context).apply {
                Log.d(TAG, "WebView init url=${redactUrl(url)}")
                setBackgroundColor(android.graphics.Color.BLACK)
                settings.javaScriptEnabled = true
                settings.domStorageEnabled = true
                settings.databaseEnabled = true
                settings.javaScriptCanOpenWindowsAutomatically = true
                settings.setSupportMultipleWindows(false)
                settings.mediaPlaybackRequiresUserGesture = false
                settings.mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
                isFocusable = true
                isFocusableInTouchMode = true

                fun shouldOverride(uri: Uri): Boolean {
                    if (currentOnUrlOverride(uri)) return true
                    return uri.scheme != "http" && uri.scheme != "https"
                }

                webViewClient = object : WebViewClient() {
                    override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean =
                        shouldOverride(request.url)

                    @Deprecated("Deprecated in Java")
                    override fun shouldOverrideUrlLoading(view: WebView, url: String): Boolean =
                        shouldOverride(url.toUri())

                    override fun onPageStarted(view: WebView, url: String?, favicon: Bitmap?) {
                        Log.d(TAG, "onPageStarted url=${redactUrl(url)}")
                    }

                    override fun onPageFinished(view: WebView, url: String?) {
                        Log.d(TAG, "onPageFinished url=${redactUrl(url)}")
                        view.evaluateJavascript(focusStyleScript(), null)
                        view.evaluateJavascript(focusEventsDebugScript(), null)
                    }

                    override fun onReceivedError(
                        view: WebView,
                        request: WebResourceRequest,
                        error: WebResourceError,
                    ) {
                        Log.d(
                            TAG,
                            "onReceivedError mainFrame=${request.isForMainFrame} url=${redactUrl(
                                request.url.toString(),
                            )} detail=${error.description}",
                        )
                        if (request.isForMainFrame) {
                            val detail = error.description?.toString().orEmpty()
                            currentOnMainFrameError(detail.ifBlank { "Network error" })
                        }
                    }

                    override fun onReceivedSslError(
                        view: WebView,
                        handler: SslErrorHandler,
                        error: SslError,
                    ) {
                        Log.d(TAG, "onReceivedSslError error=$error")
                        handler.cancel()
                        currentOnMainFrameError("SSL certificate error")
                    }

                    override fun onRenderProcessGone(
                        view: WebView,
                        detail: RenderProcessGoneDetail,
                    ): Boolean {
                        Log.d(TAG, "onRenderProcessGone didCrash=${detail.didCrash()}")
                        currentOnMainFrameError("Web page renderer stopped")
                        return true
                    }
                }
                webChromeClient = object : WebChromeClient() {
                    override fun onConsoleMessage(consoleMessage: ConsoleMessage): Boolean {
                        val message = consoleMessage.message()
                        if (message.startsWith("[TVNAV]") ||
                            consoleMessage.messageLevel() == ConsoleMessage.MessageLevel.ERROR
                        ) {
                            Log.d(
                                TAG,
                                "JS console level=${consoleMessage.messageLevel()} ${consoleMessage.sourceId()}:${consoleMessage.lineNumber()} $message",
                            )
                            return true
                        }
                        return super.onConsoleMessage(consoleMessage)
                    }
                }
                loadUrl(url)
                post {
                    val focused = requestFocus()
                    Log.d(TAG, "post-load requestFocus result=$focused")
                }
            }
        },
    )
}

private fun spatialNavScript(dx: Int, dy: Int): String {
    val template = """
        (function(dx, dy) {
          function describeEl(el) {
            if (!el) return 'null';
            if (el === document.body) return 'body';
            if (el === document.documentElement) return 'html';
            var tag = (el.tagName || '').toLowerCase();
            var id = el.id ? '#' + el.id : '';
            var cls = typeof el.className === 'string' ? el.className.replace(/\s+/g, ' ').trim().slice(0, 60) : '';
            var name = el.getAttribute ? (el.getAttribute('name') || '') : '';
            var type = el.getAttribute ? (el.getAttribute('type') || '') : '';
            var ph = el.getAttribute ? (el.getAttribute('placeholder') || '') : '';
            var aria = el.getAttribute ? (el.getAttribute('aria-label') || '') : '';
            var text = (el.innerText || '').replace(/\s+/g, ' ').trim().slice(0, 40);
            var r = el.getBoundingClientRect ? el.getBoundingClientRect() : null;
            var rect = r ? 'rect=' + Math.round(r.left) + ',' + Math.round(r.top) + ' ' + Math.round(r.width) + 'x' + Math.round(r.height) : 'rect=n/a';
            var center = r ? 'center=' + Math.round(r.left + r.width / 2) + ',' + Math.round(r.top + r.height / 2) : 'center=n/a';
            return tag + id + (cls ? '.' + cls : '') + '[type=' + type + ',name=' + name + ',ph=' + ph + ',aria=' + aria + ',text="' + text + '",' + rect + ',' + center + ']';
          }
          console.log('[TVNAV] NAV dx=' + dx + ' dy=' + dy + ' viewport=' + window.innerWidth + 'x' + window.innerHeight + ' scroll=' + window.scrollX + ',' + window.scrollY);
          var tagged = document.querySelectorAll('[data-tv-focus]');
          console.log('[TVNAV] clearing tagged count=' + tagged.length);
          for (var t = 0; t < tagged.length; t++) tagged[t].removeAttribute('data-tv-focus');
          var sel = 'a[href],button,input,select,textarea,[role="button"],[tabindex]:not([tabindex="-1"])';
          var baseEls = Array.prototype.slice.call(document.querySelectorAll(sel));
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
          console.log('[TVNAV] clickable extras base=' + baseEls.length + ' extra=' + leafExtras.length);
          function isEditable(el) {
            if (!el) return false;
            var tag = el.tagName;
            if (tag === 'TEXTAREA') return true;
            if (tag === 'INPUT') {
              var t = (el.getAttribute('type') || 'text').toLowerCase();
              return ['text','email','password','search','tel','url','number'].indexOf(t) >= 0;
            }
            return !!el.isContentEditable;
          }
          function visible(el) {
            if (el.disabled) return false;
            var r = el.getBoundingClientRect();
            if (r.width < 2 || r.height < 2) return false;
            var s = getComputedStyle(el);
            if (s.display === 'none' || s.visibility === 'hidden') return false;
            if (r.bottom <= 0 || r.top >= window.innerHeight || r.right <= 0 || r.left >= window.innerWidth) return false;
            return true;
          }
          var els = all.filter(visible);
          console.log('[TVNAV] candidates all=' + all.length + ' visible=' + els.length + (els.length > 40 ? ' (showing first 40)' : ''));
          for (var vi = 0; vi < els.length && vi < 40; vi++) {
            console.log('[TVNAV] visible[' + vi + '] ' + describeEl(els[vi]) + (isEditable(els[vi]) ? ' EDITABLE' : ''));
          }
          if (els.length === 0) {
            console.log('[TVNAV] no visible candidates -> scrollBy dx*0.5w dy*0.5h');
            window.scrollBy(dx * window.innerWidth * 0.5, dy * window.innerHeight * 0.5);
            return 'other';
          }
          var cur = document.activeElement;
          var curValid = cur && cur !== document.body && els.indexOf(cur) >= 0;
          console.log('[TVNAV] active=' + describeEl(cur) + ' valid=' + curValid + ' inVisibleList=' + (els.indexOf(cur) >= 0) + ' isEditable=' + isEditable(cur));
          var best = null;
          if (!curValid) {
            for (var i = 0; i < els.length; i++) {
              if (isEditable(els[i])) { best = els[i]; break; }
            }
            if (!best) best = els[0];
            console.log('[TVNAV] initial selection (no valid active) best=' + describeEl(best));
          } else {
            var cr = cur.getBoundingClientRect();
            var ccx = cr.left + cr.width / 2;
            var ccy = cr.top + cr.height / 2;
            console.log('[TVNAV] current center=' + Math.round(ccx) + ',' + Math.round(ccy) + ' rect=' + Math.round(cr.left) + ',' + Math.round(cr.top) + ' ' + Math.round(cr.width) + 'x' + Math.round(cr.height));
            var bestScore = Infinity;
            for (var j = 0; j < els.length; j++) {
              var el = els[j];
              if (el === cur || el.contains(cur) || cur.contains(el)) {
                console.log('[TVNAV] candidate[' + j + '] ' + describeEl(el) + ' skip=contains/self');
                continue;
              }
              var r = el.getBoundingClientRect();
              var ex = r.left + r.width / 2;
              var ey = r.top + r.height / 2;
              var ddx = ex - ccx;
              var ddy = ey - ccy;
              if (dx > 0 && ddx <= 2) {
                console.log('[TVNAV] candidate[' + j + '] ' + describeEl(el) + ' ddx=' + Math.round(ddx) + ' ddy=' + Math.round(ddy) + ' reject=direction dx=' + dx);
                continue;
              }
              if (dx < 0 && ddx >= -2) {
                console.log('[TVNAV] candidate[' + j + '] ' + describeEl(el) + ' ddx=' + Math.round(ddx) + ' ddy=' + Math.round(ddy) + ' reject=direction dx=' + dx);
                continue;
              }
              if (dy > 0 && ddy <= 2) {
                console.log('[TVNAV] candidate[' + j + '] ' + describeEl(el) + ' ddx=' + Math.round(ddx) + ' ddy=' + Math.round(ddy) + ' reject=direction dy=' + dy);
                continue;
              }
              if (dy < 0 && ddy >= -2) {
                console.log('[TVNAV] candidate[' + j + '] ' + describeEl(el) + ' ddx=' + Math.round(ddx) + ' ddy=' + Math.round(ddy) + ' reject=direction dy=' + dy);
                continue;
              }
              var primary = dx !== 0 ? Math.abs(ddx) : Math.abs(ddy);
              var cross = dx !== 0 ? Math.abs(ddy) : Math.abs(ddx);
              var score = primary + cross * 2.5;
              var improves = score < bestScore;
              console.log('[TVNAV] candidate[' + j + '] ' + describeEl(el) + ' ddx=' + Math.round(ddx) + ' ddy=' + Math.round(ddy) + ' primary=' + Math.round(primary) + ' cross=' + Math.round(cross) + ' score=' + Math.round(score) + ' improves=' + improves);
              if (improves) { bestScore = score; best = el; }
            }
            if (!best) {
              console.log('[TVNAV] no directional candidate -> scrollBy dx*0.5w dy*0.5h');
              window.scrollBy(dx * window.innerWidth * 0.5, dy * window.innerHeight * 0.5);
              return 'other';
            }
            console.log('[TVNAV] BEST ' + describeEl(best) + ' score=' + Math.round(bestScore));
          }
          best.setAttribute('data-tv-focus', '1');
          var addedTabindex = false;
          if (best.tabIndex < 0) {
            best.setAttribute('tabindex', '-1');
            addedTabindex = true;
          }
          var scrollBeforeX = window.scrollX;
          var scrollBeforeY = window.scrollY;
          best.focus();
          var activeAfter = document.activeElement;
          try { best.scrollIntoView({block: 'center', inline: 'center'}); } catch (e) { best.scrollIntoView(); }
          var kind = isEditable(best) ? 'editable' : 'other';
          console.log('[TVNAV] FOCUS best=' + describeEl(best) + ' addedTabindex=' + addedTabindex + ' focusWorked=' + (activeAfter === best) + ' activeAfter=' + describeEl(activeAfter) + ' kind=' + kind + ' dataTvFocusCount=' + document.querySelectorAll('[data-tv-focus="1"]').length + ' scroll=' + scrollBeforeX + ',' + scrollBeforeY + '->' + window.scrollX + ',' + window.scrollY);
          return kind;
        })(__DX__, __DY__);
    """.trimIndent()
    return template
        .replace("__DX__", dx.toString())
        .replace("__DY__", dy.toString())
}

private fun focusStyleScript(): String = """
    (function() {
      if (document.getElementById('__tv_focus_style')) return;
      var s = document.createElement('style');
      s.id = '__tv_focus_style';
      s.innerHTML = '*:focus, [data-tv-focus="1"] { outline: 3px solid #7cb3ff !important; outline-offset: 3px !important; }';
      (document.head || document.documentElement).appendChild(s);
    })();
""".trimIndent()

private fun focusEventsDebugScript(): String = """
    (function() {
      if (window.__tvFocusDebugInstalled) return;
      window.__tvFocusDebugInstalled = true;
      function d(el) {
        if (!el) return 'null';
        if (el === document.body) return 'body';
        if (el === document.documentElement) return 'html';
        var tag = (el.tagName || '').toLowerCase();
        var id = el.id ? '#' + el.id : '';
        var type = el.getAttribute ? (el.getAttribute('type') || '') : '';
        var name = el.getAttribute ? (el.getAttribute('name') || '') : '';
        var ph = el.getAttribute ? (el.getAttribute('placeholder') || '') : '';
        return tag + id + '[type=' + type + ',name=' + name + ',ph=' + ph + ']';
      }
      document.addEventListener('focusin', function(e) {
        console.log('[TVNAV] EVENT focusin target=' + d(e.target) + ' active=' + d(document.activeElement));
      }, true);
      document.addEventListener('focusout', function(e) {
        console.log('[TVNAV] EVENT focusout target=' + d(e.target) + ' related=' + d(e.relatedTarget) + ' active=' + d(document.activeElement));
      }, true);
      console.log('[TVNAV] focus event listeners installed url=' + window.location.host + window.location.pathname);
    })();
""".trimIndent()

private fun redactUrl(url: String?): String {
    if (url == null) return "null"
    return runCatching {
        val uri = Uri.parse(url)
        val suffix = if (!uri.query.isNullOrEmpty() ||
            !uri.encodedFragment.isNullOrEmpty()
        ) {
            " (query/fragment redacted)"
        } else {
            ""
        }
        "${uri.scheme}://${uri.authority}${uri.path.orEmpty()}$suffix"
    }.getOrDefault("<unparseable>")
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun TvWebPageScreen(
    title: String,
    url: String,
    onBack: () -> Unit,
) {
    BackHandler(onBack = onBack)
    var pageError by remember { mutableStateOf<String?>(null) }
    var webKey by remember { mutableIntStateOf(0) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 32.dp, vertical = 24.dp),
    ) {
        Text(
            text = title,
            style = TvMaterialTheme.typography.headlineMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = composeStringResource(R.string.tv_web_page_hint),
            style = TvMaterialTheme.typography.bodyMedium,
            color = TvMaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 6.dp),
        )
        Spacer(modifier = Modifier.height(12.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
        ) {
            val error = pageError
            if (error != null) {
                TvWebErrorPanel(
                    title = composeStringResource(R.string.tv_web_page_error_title),
                    message = composeStringResource(R.string.tv_web_page_error_body),
                    detail = error,
                    onRetry = {
                        pageError = null
                        webKey++
                    },
                    onBack = onBack,
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                key(webKey) {
                    TvWebViewContent(
                        url = url,
                        modifier = Modifier.fillMaxSize(),
                        onMainFrameError = { pageError = it },
                    )
                }
            }
        }
    }
}

@Composable
fun TvOAuthScreen(
    trackerId: Long,
    title: String,
    authUrl: String,
    onDone: () -> Unit,
) {
    BackHandler(onBack = onDone)
    val context = LocalContext.current
    val trackerManager = remember { context.appGraph.trackerManager }
    val tracker = remember(trackerId) { trackerManager.trackers.firstOrNull { it.id == trackerId } }
    val scope = rememberCoroutineScope()
    var pageError by remember { mutableStateOf<String?>(null) }
    var authError by remember { mutableStateOf<String?>(null) }
    var completing by remember { mutableStateOf(false) }
    var webKey by remember { mutableIntStateOf(0) }
    val failedMessage = composeStringResource(R.string.tv_oauth_auth_failed)
    val completingLabel = composeStringResource(R.string.tv_oauth_completing)

    if (tracker == null) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(32.dp),
        ) {
            TvWebErrorPanel(
                title = composeStringResource(R.string.tv_oauth_unsupported_title),
                message = composeStringResource(R.string.tv_oauth_unsupported_body),
                detail = null,
                onRetry = null,
                onBack = onDone,
                modifier = Modifier.fillMaxSize(),
            )
        }
        return
    }

    fun handleAuthUri(uri: Uri): Boolean {
        val expectedHost = expectedOAuthHost(trackerManager, tracker)
        if (expectedHost != null && uri.host == expectedHost) {
            if (!completing && authError == null) {
                completing = true
                scope.launch {
                    val ok = runCatching { completeTrackerOAuth(trackerManager, tracker, uri) }
                        .getOrDefault(false)
                    completing = false
                    if (ok) {
                        val name = tracker.getDisplayUsername().ifBlank { tracker.getUsername() }
                        Toast.makeText(
                            context,
                            context.getString(R.string.tv_oauth_success, name),
                            Toast.LENGTH_SHORT,
                        ).show()
                        onDone()
                    } else {
                        authError = failedMessage
                    }
                }
            }
            return true
        }
        return uri.scheme == "animiru"
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 32.dp, vertical = 24.dp),
    ) {
        Text(
            text = composeStringResource(R.string.tv_oauth_title, title),
            style = TvMaterialTheme.typography.headlineMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = composeStringResource(R.string.tv_oauth_hint),
            style = TvMaterialTheme.typography.bodyMedium,
            color = TvMaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 6.dp),
        )
        Spacer(modifier = Modifier.height(12.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
        ) {
            val currentAuthError = authError
            val currentPageError = pageError
            when {
                currentAuthError != null -> TvWebErrorPanel(
                    title = currentAuthError,
                    message = null,
                    detail = null,
                    onRetry = {
                        authError = null
                        pageError = null
                        webKey++
                    },
                    onBack = onDone,
                    modifier = Modifier.fillMaxSize(),
                )
                currentPageError != null -> TvWebErrorPanel(
                    title = composeStringResource(R.string.tv_oauth_page_error_title),
                    message = composeStringResource(R.string.tv_oauth_page_error_body),
                    detail = currentPageError,
                    onRetry = {
                        pageError = null
                        webKey++
                    },
                    onBack = onDone,
                    modifier = Modifier.fillMaxSize(),
                )
                else -> {
                    key(webKey) {
                        TvWebViewContent(
                            url = authUrl,
                            modifier = Modifier.fillMaxSize(),
                            onUrlOverride = ::handleAuthUri,
                            onMainFrameError = { pageError = it },
                        )
                    }
                    if (completing) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color.Black.copy(alpha = 0.78f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = completingLabel,
                                style = TvMaterialTheme.typography.headlineSmall,
                                color = Color.White,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TvWebErrorPanel(
    title: String,
    message: String?,
    detail: String?,
    onRetry: (() -> Unit)?,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val primaryFocusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) {
        runCatching { primaryFocusRequester.requestFocus() }
    }
    Column(
        modifier = modifier.padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = title,
            style = TvMaterialTheme.typography.headlineSmall,
            textAlign = TextAlign.Center,
        )
        if (!message.isNullOrBlank()) {
            Text(
                text = message,
                style = TvMaterialTheme.typography.bodyMedium,
                color = TvMaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 48.dp),
            )
        }
        if (!detail.isNullOrBlank()) {
            Text(
                text = detail,
                style = TvMaterialTheme.typography.bodySmall,
                color = TvMaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 48.dp),
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            if (onRetry != null) {
                TvActionButton(
                    text = composeStringResource(R.string.tv_retry),
                    onClick = onRetry,
                    modifier = Modifier.focusRequester(primaryFocusRequester),
                )
                TvActionButton(
                    text = composeStringResource(R.string.tv_back),
                    onClick = onBack,
                )
            } else {
                TvActionButton(
                    text = composeStringResource(R.string.tv_back),
                    onClick = onBack,
                    modifier = Modifier.focusRequester(primaryFocusRequester),
                )
            }
        }
    }
}

private fun expectedOAuthHost(trackerManager: TrackerManager, tracker: Tracker): String? = when (tracker) {
    trackerManager.aniList -> "anilist-auth"
    trackerManager.myAnimeList -> "myanimelist-auth"
    trackerManager.shikimori -> "shikimori-auth"
    trackerManager.simkl -> "simkl-auth"
    trackerManager.bangumi -> "bangumi-auth"
    trackerManager.hikka -> "hikka-auth"
    else -> null
}

private fun parseOAuthParams(uri: Uri): Map<String, String> {
    val raw = uri.encodedFragment?.takeIf { it.isNotBlank() } ?: uri.encodedQuery
    if (raw.isNullOrBlank()) return emptyMap()
    return raw.split("&")
        .filter { it.isNotBlank() }
        .associate { part ->
            val pieces = part.split("=", limit = 2)
            Uri.decode(pieces[0]) to Uri.decode(pieces.getOrElse(1) { "" })
        }
}

private suspend fun completeTrackerOAuth(
    trackerManager: TrackerManager,
    tracker: Tracker,
    uri: Uri,
): Boolean {
    val params = parseOAuthParams(uri)
    if (params["error"] != null) return false
    when (tracker) {
        trackerManager.aniList -> {
            val token = params["access_token"]?.takeIf { it.isNotBlank() } ?: return false
            trackerManager.aniList.login(token)
        }
        trackerManager.myAnimeList -> {
            val code = params["code"]?.takeIf { it.isNotBlank() } ?: return false
            trackerManager.myAnimeList.login(code)
        }
        trackerManager.shikimori -> {
            val code = params["code"]?.takeIf { it.isNotBlank() } ?: return false
            trackerManager.shikimori.login(code)
        }
        trackerManager.simkl -> {
            val code = params["code"]?.takeIf { it.isNotBlank() } ?: return false
            trackerManager.simkl.login(code)
        }
        trackerManager.bangumi -> {
            val code = params["code"]?.takeIf { it.isNotBlank() } ?: return false
            trackerManager.bangumi.login(code)
        }
        trackerManager.hikka -> {
            val reference = params["reference"]?.takeIf { it.isNotBlank() } ?: return false
            trackerManager.hikka.login(reference)
        }
        else -> return false
    }
    return tracker.isLoggedIn
}
