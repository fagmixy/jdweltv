package com.jdwel.tv

import android.annotation.SuppressLint
import android.content.Intent
import android.os.Bundle
import android.view.KeyEvent
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.webkit.*
import android.widget.FrameLayout
import androidx.appcompat.app.AppCompatActivity
import androidx.webkit.WebViewCompat
import androidx.webkit.WebViewFeature
import java.io.ByteArrayInputStream

class MainActivity : AppCompatActivity() {

    private lateinit var webView: WebView
    private var customView: View? = null
    private var customViewCallback: WebChromeClient.CustomViewCallback? = null

    private val startUrl = "https://jdwel.com/"

    private val blockedHosts = listOf(
        "doubleclick.net", "googletagservices.com", "googletagmanager.com",
        "googlesyndication.com", "google-analytics.com", "googleadservices.com",
        "adservice.google.com", "amazon-adsystem.com", "taboola.com",
        "outbrain.com", "criteo.com", "adsrvr.org", "rubiconproject.com",
        "pubmatic.com", "openx.net", "appnexus.com", "smartadserver.com",
        "adnxs.com", "scorecardresearch.com", "quantserve.com", "adsafeprotected.com"
    )

    private val blockedPathPrefixes = listOf("/image/ads/")

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.setFlags(
            WindowManager.LayoutParams.FLAG_FULLSCREEN,
            WindowManager.LayoutParams.FLAG_FULLSCREEN
        )
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        val root = FrameLayout(this).apply { setBackgroundColor(0xFF0E0E0E.toInt()) }
        webView = WebView(this).apply {
            layoutParams = FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
            setBackgroundColor(0xFF0E0E0E.toInt())
            isFocusable = true
            isFocusableInTouchMode = true
            requestFocus()
        }
        root.addView(webView)
        setContentView(root)

        setupWebView()
        webView.loadUrl(startUrl)
    }

    @SuppressLint("SetJavaScriptEnabled")
    private fun setupWebView() {
        val blockAds = Prefs.getBlockAds(this)
        val textZoom = Prefs.getTextZoom(this)

        webView.settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
            databaseEnabled = true
            mediaPlaybackRequiresUserGesture = false
            useWideViewPort = true
            loadWithOverviewMode = true
            builtInZoomControls = false
            displayZoomControls = false
            setSupportZoom(false)
            cacheMode = WebSettings.LOAD_DEFAULT
            mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
            this.textZoom = textZoom
            userAgentString = userAgentString + " JdwelTV/1.0"
        }

        installDocumentStartScripts(blockAds)

        webView.webViewClient = object : WebViewClient() {
            override fun shouldInterceptRequest(
                view: WebView?, request: WebResourceRequest?
            ): WebResourceResponse? {
                if (!Prefs.getBlockAds(this@MainActivity)) return null
                val url = request?.url ?: return null
                val host = url.host ?: ""
                val path = url.path ?: ""
                if (blockedHosts.any { host == it || host.endsWith(".$it") }) return emptyResponse()
                if (blockedPathPrefixes.any { path.startsWith(it) }) return emptyResponse()
                return super.shouldInterceptRequest(view, request)
            }

            override fun onPageFinished(view: WebView?, url: String?) {
                super.onPageFinished(view, url)
                injectRuntimeScripts()
            }

            override fun shouldOverrideUrlLoading(
                view: WebView?, request: WebResourceRequest?
            ): Boolean {
                val url = request?.url?.toString() ?: return false
                val externalHosts = listOf(
                    "play.google.com", "apps.apple.com",
                    "facebook.com", "x.com", "twitter.com"
                )
                if (externalHosts.any { url.contains(it) }) {
                    try {
                        startActivity(Intent(Intent.ACTION_VIEW, android.net.Uri.parse(url)))
                        return true
                    } catch (e: Exception) { return false }
                }
                return false
            }
        }

        webView.webChromeClient = object : WebChromeClient() {
            override fun onConsoleMessage(cm: ConsoleMessage?): Boolean {
                android.util.Log.d("JdwelTV", cm?.message() ?: "")
                return true
            }

            override fun onShowCustomView(view: View?, callback: CustomViewCallback?) {
                if (customView != null) { callback?.onCustomViewHidden(); return }
                customView = view
                customViewCallback = callback
                (window.decorView as FrameLayout).addView(view)
                webView.visibility = View.GONE
            }

            override fun onHideCustomView() {
                (window.decorView as FrameLayout).removeView(customView)
                customView = null
                webView.visibility = View.VISIBLE
                customViewCallback?.onCustomViewHidden()
            }
        }
    }

    private fun emptyResponse() =
        WebResourceResponse("text/plain", "utf-8", ByteArrayInputStream(ByteArray(0)))

    private fun installDocumentStartScripts(blockAds: Boolean) {
        if (!WebViewFeature.isFeatureSupported(WebViewFeature.DOCUMENT_START_SCRIPT)) return

        val theme = Prefs.getTheme(this)
        val themeScript = """
            (function(){
              try { localStorage.setItem('jd_theme', '$theme'); } catch(e) {}
              function forceDark() {
                var h = document.documentElement; if (!h) return;
                h.setAttribute('data-theme', 'dark');
                h.setAttribute('data-theme-mode', '$theme');
                h.style.colorScheme = 'dark';
              }
              forceDark();
              document.addEventListener('DOMContentLoaded', forceDark);
              new MutationObserver(forceDark).observe(document.documentElement,
                { attributes: true, attributeFilter: ['data-theme'] });
            })();
        """.trimIndent()

        val adsCss = if (blockAds) """
            #ad-top, #ad-landing, #ad-between-banner, #ad-between-boxed,
            #ad-boxed, #ad-between-2, #ad-between-3, #ad-between-4,
            #ad-between-5, #ad-between-6, #ad-between-rectangle,
            .ad_slot, .jd-ad, .landing_ad_row, .landing_ad, .ad_cover,
            .house_ad, [id^="ad-"] {
              display: none !important; visibility: hidden !important;
              height: 0 !important; padding: 0 !important; margin: 0 !important;
            }
        """ else ""

        val styleScript = """
            (function(){
              var css = `
                $adsCss
                html, html[data-theme], html[data-theme="light"] { color-scheme: dark !important; }
                body { background-color: #0e0e0e !important; overflow-x: hidden !important; }
                a:focus, button:focus, [role="button"]:focus,
                [tabindex]:focus, input:focus, select:focus {
                  outline: 4px solid #00ffe6 !important; outline-offset: 4px !important;
                  border-radius: 10px !important;
                  box-shadow: 0 0 0 10px rgba(0,255,230,.22) !important;
                  transition: outline-offset .1s ease, box-shadow .1s ease !important;
                }
                a, button { cursor: pointer; }
              `;
              function addStyle() {
                if (!document.head) { setTimeout(addStyle, 10); return; }
                if (document.getElementById('jd-tv-style')) return;
                var s = document.createElement('style');
                s.id = 'jd-tv-style'; s.textContent = css;
                document.head.appendChild(s);
              }
              addStyle();
            })();
        """.trimIndent()

        WebViewCompat.addDocumentStartJavaScript(webView, themeScript, setOf("*"))
        WebViewCompat.addDocumentStartJavaScript(webView, styleScript, setOf("*"))
    }

    private fun injectRuntimeScripts() {
        val blockAds = Prefs.getBlockAds(this)
        val js = """
            (function(){
              if (window.__jdTvInit) return;
              window.__jdTvInit = true;

              ${if (blockAds) """
              if (!window.googletag) {
                window.googletag = {
                  cmd: { push: function(){} },
                  pubads: function(){ return { addEventListener: function(){}, setConfig: function(){}, enableSingleRequest: function(){} };},
                  sizeMapping: function(){ return { addSize: function(){ return this; }, build: function(){ return []; } };},
                  defineSlot: function(){ return { defineSizeMapping: function(){ return this; }, addService: function(){ return this; } };},
                  enableServices: function(){}, setConfig: function(){}, display: function(){}
                };
              }
              if (!window.gtag) window.gtag = function(){};

              function nukeAds() {
                var ids = ['ad-top','ad-landing','ad-between-banner','ad-between-boxed',
                           'ad-boxed','ad-between-2','ad-between-3','ad-between-4',
                           'ad-between-5','ad-between-6','ad-between-rectangle'];
                ids.forEach(function(id){ var el = document.getElementById(id); if (el) el.remove(); });
                document.querySelectorAll('.ad_slot,.jd-ad,.landing_ad_row,.landing_ad,.ad_cover,.house_ad')
                  .forEach(function(el){ el.remove(); });
              }
              nukeAds();
              new MutationObserver(nukeAds).observe(document.body, { childList: true, subtree: true });
              """ else ""}

              var SEL = 'a[href],button:not([disabled]),input:not([disabled]),select:not([disabled]),textarea:not([disabled]),[tabindex]:not([tabindex="-1"])';
              function focusables() {
                return Array.prototype.slice.call(document.querySelectorAll(SEL))
                  .filter(function(el){
                    var r = el.getBoundingClientRect();
                    if (r.width <= 0 || r.height <= 0) return false;
                    var cs = getComputedStyle(el);
                    return cs.visibility !== 'hidden' && cs.display !== 'none' && cs.opacity !== '0';
                  });
              }
              function focusElement(el) {
                el.focus();
                try { el.scrollIntoView({ block: 'center', inline: 'center', behavior: 'smooth' }); }
                catch(e) { el.scrollIntoView(); }
              }
              function moveFocus(dir) {
                var cur = document.activeElement;
                var all = focusables();
                if (!cur || cur === document.body || all.indexOf(cur) === -1) {
                  if (all.length) { focusElement(all[0]); return true; }
                  return false;
                }
                var cr = cur.getBoundingClientRect();
                var cx = cr.left + cr.width / 2, cy = cr.top + cr.height / 2;
                var best = null, bestScore = Infinity;
                all.forEach(function(el){
                  if (el === cur) return;
                  var r = el.getBoundingClientRect();
                  var dx = (r.left + r.width / 2) - cx;
                  var dy = (r.top + r.height / 2) - cy;
                  var valid = false, primary = 0, secondary = 0;
                  if (dir === 'up'    && dy < -5) { valid = true; primary = -dy; secondary = Math.abs(dx); }
                  else if (dir === 'down'  && dy > 5)  { valid = true; primary = dy;  secondary = Math.abs(dx); }
                  else if (dir === 'left'  && dx < -5) { valid = true; primary = -dx; secondary = Math.abs(dy); }
                  else if (dir === 'right' && dx > 5)  { valid = true; primary = dx;  secondary = Math.abs(dy); }
                  if (!valid) return;
                  var score = primary + secondary * 0.6;
                  if (score < bestScore) { bestScore = score; best = el; }
                });
                if (best) { focusElement(best); return true; }
                return false;
              }
              function scrollPage(dir) {
                var step = Math.round(window.innerHeight * 0.75);
                if (dir === 'up')    window.scrollBy({ top: -step, behavior: 'smooth' });
                if (dir === 'down')  window.scrollBy({ top: step,  behavior: 'smooth' });
                if (dir === 'left')  window.scrollBy({ left: -step, behavior: 'smooth' });
                if (dir === 'right') window.scrollBy({ left: step,  behavior: 'smooth' });
              }
              window.addEventListener('keydown', function(e){
                var kc = e.keyCode, dir = null;
                if (kc === 38 || e.key === 'ArrowUp')    dir = 'up';
                else if (kc === 40 || e.key === 'ArrowDown')  dir = 'down';
                else if (kc === 37 || e.key === 'ArrowLeft')  dir = 'left';
                else if (kc === 39 || e.key === 'ArrowRight') dir = 'right';
                if (!dir) return;
                var moved = moveFocus(dir);
                if (!moved) scrollPage(dir);
                e.preventDefault(); e.stopPropagation();
              }, true);

              function tryFocusInitial() {
                var sels = ['nav#main_nav a[href]', 'main a[href]', 'header a[href]', 'main button'];
                for (var i = 0; i < sels.length; i++) {
                  var el = document.querySelector(sels[i]);
                  if (el) {
                    var r = el.getBoundingClientRect();
                    if (r.width > 0 && r.height > 0) { focusElement(el); return true; }
                  }
                }
                return false;
              }
              if (!tryFocusInitial()) {
                var tries = 0;
                var iv = setInterval(function(){
                  if (tryFocusInitial() || ++tries > 30) clearInterval(iv);
                }, 200);
              }
            })();
        """.trimIndent()
        webView.evaluateJavascript(js, null)
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (event.action == KeyEvent.ACTION_DOWN) {
            when (event.keyCode) {
                KeyEvent.KEYCODE_BACK -> {
                    if (webView.canGoBack()) { webView.goBack(); return true }
                }
                KeyEvent.KEYCODE_MENU -> {
                    startActivity(Intent(this, SettingsActivity::class.java))
                    return true
                }
            }
        }
        return super.dispatchKeyEvent(event)
    }

    override fun onResume() {
        super.onResume()
        webView.settings.textZoom = Prefs.getTextZoom(this)
    }

    override fun onDestroy() {
        webView.destroy()
        super.onDestroy()
    }
}
