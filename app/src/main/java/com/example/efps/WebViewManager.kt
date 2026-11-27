package com.example.efps

import android.annotation.SuppressLint
import android.app.Activity
import android.graphics.Bitmap
import android.net.http.SslError
import android.os.Build
import android.os.Bundle
import android.util.Log
import android.view.View
import android.webkit.CookieManager
import android.webkit.JavascriptInterface
import android.webkit.SslErrorHandler
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import org.json.JSONObject
import java.io.BufferedReader
import java.io.ByteArrayInputStream
import java.io.InputStreamReader
import java.io.OutputStream
import java.net.InetAddress
import java.net.ServerSocket
import java.net.Socket
import java.nio.charset.StandardCharsets
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

/**
 * Manages the Android WebView for the Gujarat eFPS Portal.
 * Handles DOM storage, JavaScript execution, cookie persistence,
 * network error handling, and seamlessly bridges web calls (Fetch, XHR, and HTTP 127.0.0.1:11100-11120)
 * to the genuine Mantra MFS110 RD Service Manager without forcing or interrupting the user.
 */
class WebViewManager(
    private val activity: Activity,
    private val webView: WebView,
    private val mantraManager: MantraRDServiceManager,
    private val smartSettingsManager: SmartSettingsManager,
    private val profileCredentialsManager: ProfileCredentialsManager,
    private val onPageLoadingChanged: (Boolean, Int) -> Unit,
    private val onNetworkError: (Boolean, String) -> Unit
) {
    companion object {
        private const val TAG = "WebViewManager"
        const val RD_DEFAULT_PORT = 11100
        const val JAVASCRIPT_INTERFACE_NAME = "AndroidRDBridge"

        // Pure standard Desktop PC User Agent (Windows 10 Chrome Desktop)
        const val DESKTOP_USER_AGENT =
            "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0.0.0 Safari/537.36"

        // Pure standard Mobile Phone User Agent (Chrome Android Mobile)
        const val MOBILE_USER_AGENT =
            "Mozilla/5.0 (Linux; Android 10; K; Mobile) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0.0.0 Mobile Safari/537.36"

        private val LITE_REQUEST_HEADERS = mapOf(
            "Save-Data" to "on",
            "DPR" to "1"
        )

        // Valid 1x1 transparent GIF (43 bytes) to instantly short-circuit heavy decorative/3rd-party images
        private val TINY_1X1_GIF = byteArrayOf(
            0x47, 0x49, 0x46, 0x38, 0x39, 0x61, 0x01, 0x00, 0x01, 0x00,
            0x80.toByte(), 0x00, 0x00, 0x00, 0x00, 0x00, 0xFF.toByte(), 0xFF.toByte(), 0xFF.toByte(),
            0x21, 0xF9.toByte(), 0x04, 0x01, 0x00, 0x00, 0x00, 0x00, 0x2C, 0x00, 0x00,
            0x00, 0x00, 0x01, 0x00, 0x01, 0x00, 0x00, 0x02, 0x02, 0x44, 0x01, 0x00, 0x3B
        )

        private val BLOCKED_EXTENSIONS = listOf(
            ".woff2", ".woff", ".ttf", ".otf", ".eot",
            ".mp4", ".m4v", ".webm", ".mkv", ".avi", ".mov", ".m3u8", ".ts",
            ".mp3", ".wav", ".ogg", ".aac", ".flac",
            ".map", ".ico", ".swf", ".lottie", ".webmanifest"
        )

        private val IMAGE_EXTENSIONS = listOf(
            ".jpg", ".jpeg", ".png", ".webp", ".gif", ".avif", ".bmp", ".jfif"
        )

        private val ESSENTIAL_IMAGE_KEYWORDS = listOf(
            "captcha", "otp", "qr", "barcode", "verify", "challenge",
            "security", "mantra", "thumb", "finger", "biometric", "bill", "print", "receipt"
        )

        private val DECORATIVE_IMAGE_KEYWORDS = listOf(
            "banner", "slider", "carousel", "hero", "wallpaper",
            "background", "bg-", "bg_", "promo", "ads/", "/ads", "avatar",
            "thumbnail", "poster", "emblem", "photo", "gallery", "cover",
            "splash", "loader", "spinner", "header", "footer", "flag", "social", "share"
        )

        private val BLOCKED_TRACKER_HOSTS = listOf(
            "fonts.googleapis.com",
            "fonts.gstatic.com",
            "use.typekit.net",
            "use.fontawesome.com",
            "kit.fontawesome.com",
            "maps.googleapis.com",
            "maps.gstatic.com",
            "youtube.com",
            "youtu.be",
            "ytimg.com",
            "doubleclick.net",
            "googlesyndication.com",
            "google-analytics.com",
            "googletagmanager.com",
            "googleadservices.com",
            "adservice.google.",
            "connect.facebook.net",
            "facebook.com",
            "platform.twitter.com",
            "ads-twitter.com",
            "platform.linkedin.com",
            "hotjar.com",
            "clarity.ms",
            "intercom.io",
            "tawk.to",
            "crisp.chat",
            "onesignal.com",
            "onesignal.",
            "sentry.io",
            "mixpanel.com",
            "segment.io",
            "amplitude.",
            "newrelic.com",
            "nr-data.net",
            "datadoghq.",
            "fullstory.com",
            "mouseflow.com",
            "luckyorange.com",
            "zopim.com",
            "zendesk.com",
            "freshchat.com",
            "hubspot.com",
            "scorecardresearch.com",
            "quantserve.com",
            "taboola.com",
            "outbrain.com",
            "criteo.",
            "pubmatic.",
            "rubiconproject.",
            "openx.",
            "adnxs.",
            "mc.yandex.ru",
            "yandex.ru",
            "bat.bing.com",
            "gravatar.com",
            "lottiefiles.com",
            "branch.io",
            "appsflyer.com",
            "adjust.com",
            "bugsnag.com",
            "rollbar.com",
            "snapchat.com",
            "tiktok.com",
            "vk.com",
            "player.vimeo.com"
        )
    }

    private var localHttpServer: LocalRdHttpServer? = null
    private val executor = Executors.newCachedThreadPool()
    private var isDesktopMode = false
    private var mobileUserAgent: String = MOBILE_USER_AGENT
    private var lastEarlySpeedUrl: String? = null
    @Volatile
    private var currentMainHost: String = "efps.gujarat.gov.in"

    init {
        configureWebView()
        startLocalHttpServer()
    }

    @SuppressLint("SetJavaScriptEnabled")
    private fun configureWebView() {
        val settings = webView.settings

        // Enable hardware acceleration layer & skip expensive overscroll/fading edge overdraw
        webView.setLayerType(View.LAYER_TYPE_HARDWARE, null)
        webView.overScrollMode = View.OVER_SCROLL_NEVER
        webView.isVerticalFadingEdgeEnabled = false
        webView.isHorizontalFadingEdgeEnabled = false
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            webView.setRendererPriorityPolicy(WebView.RENDERER_PRIORITY_IMPORTANT, false)
        }

        // Ultra-fast & low-data Lite rendering optimizations
        @Suppress("DEPRECATION")
        settings.setRenderPriority(WebSettings.RenderPriority.HIGH)
        settings.cacheMode = WebSettings.LOAD_DEFAULT
        settings.layoutAlgorithm = WebSettings.LayoutAlgorithm.NORMAL
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            settings.safeBrowsingEnabled = false
        }
        settings.offscreenPreRaster = false
        settings.setNeedInitialFocus(false)
        settings.javaScriptCanOpenWindowsAutomatically = false
        settings.setSupportMultipleWindows(false)
        settings.mediaPlaybackRequiresUserGesture = true
        @Suppress("DEPRECATION")
        settings.saveFormData = false
        settings.setGeolocationEnabled(false)

        // Enable core web capabilities required by Gujarat eFPS portal
        settings.javaScriptEnabled = true
        settings.domStorageEnabled = true
        @Suppress("DEPRECATION")
        settings.databaseEnabled = true
        settings.loadsImagesAutomatically = true
        settings.blockNetworkImage = false

        // Zoom controls
        settings.setSupportZoom(true)
        settings.builtInZoomControls = true
        settings.displayZoomControls = false

        // Cache and Network settings
        settings.allowFileAccess = false
        settings.allowContentAccess = true

        // Mixed content: Essential for allowing HTTPS efps.gujarat.gov.in to call http://127.0.0.1:11100
        settings.mixedContentMode = WebSettings.MIXED_CONTENT_ALWAYS_ALLOW

        mobileUserAgent = MOBILE_USER_AGENT

        // DEFAULT IS STRICTLY PHONE VIEW (Mobile Mode)
        isDesktopMode = false
        applyPhoneView()

        // Cookie management
        val cookieManager = CookieManager.getInstance()
        cookieManager.setAcceptCookie(true)
        cookieManager.setAcceptThirdPartyCookies(webView, true)

        // Register native JavaScript Interface bridge
        val bridge = RDJavascriptBridge()
        webView.addJavascriptInterface(bridge, JAVASCRIPT_INTERFACE_NAME)
        webView.addJavascriptInterface(bridge, "Android")
        webView.addJavascriptInterface(bridge, "MantraRD")

        // Setup custom WebViewClient
        webView.webViewClient = object : WebViewClient() {
            override fun shouldInterceptRequest(
                view: WebView?,
                request: WebResourceRequest?
            ): WebResourceResponse? {
                if (request == null || request.isForMainFrame) {
                    return super.shouldInterceptRequest(view, request)
                }
                if (!request.method.equals("GET", ignoreCase = true)) {
                    return super.shouldInterceptRequest(view, request)
                }
                val rawUrl = request.url?.toString() ?: return super.shouldInterceptRequest(view, request)
                val lowerUrl = rawUrl.lowercase()

                // Never intercept local Mantra RD Service requests
                if (lowerUrl.contains("127.0.0.1") || lowerUrl.contains("localhost")) {
                    return super.shouldInterceptRequest(view, request)
                }

                // Block heavy third-party fonts, analytics, ads, maps, video, and chat widgets on any website
                val host = request.url?.host?.lowercase() ?: ""
                if (host.isNotEmpty() && BLOCKED_TRACKER_HOSTS.any { host.contains(it) }) {
                    return WebResourceResponse(
                        "text/plain",
                        "utf-8",
                        ByteArrayInputStream(ByteArray(0))
                    )
                }

                // Strip query string to inspect clean file extension
                val cleanPath = lowerUrl.substringBefore('?').substringBefore('#')
                if (BLOCKED_EXTENSIONS.any { cleanPath.endsWith(it) } ||
                    cleanPath.contains("animate.min.css") ||
                    cleanPath.contains("animate.css")
                ) {
                    return WebResourceResponse(
                        "text/plain",
                        "utf-8",
                        ByteArrayInputStream(ByteArray(0))
                    )
                }

                // Ultra-Lite Image Filter: block 3rd-party, decorative, and non-essential heavy images
                // (never touch CAPTCHA/OTP/QR/Barcode/Biometric/Bill/Print/Receipt)
                val isImageReq = IMAGE_EXTENSIONS.any { cleanPath.endsWith(it) } ||
                    request.requestHeaders["Accept"]?.lowercase()?.startsWith("image/") == true
                if (isImageReq && !ESSENTIAL_IMAGE_KEYWORDS.any { lowerUrl.contains(it) }) {
                    val mainHost = currentMainHost
                    val isThirdParty = host.isNotEmpty() && mainHost.isNotEmpty() &&
                        host != mainHost && !host.endsWith(".$mainHost") && !mainHost.endsWith(".$host")
                    val isDecorative = DECORATIVE_IMAGE_KEYWORDS.any { lowerUrl.contains(it) }
                    val isNonGovGeneralSite = mainHost.isNotEmpty() && !mainHost.contains("gujarat.gov.in")
                    if (isThirdParty || isDecorative || isNonGovGeneralSite) {
                        return WebResourceResponse(
                            "image/gif",
                            null,
                            ByteArrayInputStream(TINY_1X1_GIF)
                        )
                    }
                }

                return super.shouldInterceptRequest(view, request)
            }

            override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                super.onPageStarted(view, url, favicon)
                runCatching {
                    val parsedHost = android.net.Uri.parse(url)?.host?.lowercase()
                    if (!parsedHost.isNullOrBlank()) {
                        currentMainHost = parsedHost
                    }
                }
                onPageLoadingChanged(true, 10)
                onNetworkError(false, "")
                injectSpeedOptimizations(view)
                injectViewportMode(view)
                injectMantraRdBridge(view)
                injectSmartClicker(view)
            }

            override fun onPageCommitVisible(view: WebView?, url: String?) {
                super.onPageCommitVisible(view, url)
                injectSpeedOptimizations(view)
                injectViewportMode(view)
                injectMantraRdBridge(view)
            }

            override fun onPageFinished(view: WebView?, url: String?) {
                super.onPageFinished(view, url)
                onPageLoadingChanged(false, 100)
                injectSpeedOptimizations(view)
                injectViewportMode(view)
                injectMantraRdBridge(view)
                injectSmartClicker(view)
                injectProfileCredentials(view)
                CookieManager.getInstance().flush()
            }

            override fun onReceivedError(
                view: WebView?,
                request: WebResourceRequest?,
                error: WebResourceError?
            ) {
                super.onReceivedError(view, request, error)
                if (request?.isForMainFrame == true) {
                    val desc = error?.description?.toString() ?: "Network connection failed"
                    Log.e(TAG, "WebView main frame error: $desc")
                    onNetworkError(true, desc)
                }
            }

            @SuppressLint("WebViewClientOnReceivedSslError")
            override fun onReceivedSslError(
                view: WebView?,
                handler: SslErrorHandler?,
                error: SslError?
            ) {
                super.onReceivedSslError(view, handler, error)
            }

            override fun shouldOverrideUrlLoading(
                view: WebView?,
                request: WebResourceRequest?
            ): Boolean {
                val url = request?.url?.toString() ?: return false
                return !(url.startsWith("http://") || url.startsWith("https://"))
            }
        }

        // Setup custom WebChromeClient
        webView.webChromeClient = object : WebChromeClient() {
            override fun onProgressChanged(view: WebView?, newProgress: Int) {
                super.onProgressChanged(view, newProgress)
                if (newProgress in 20..85) {
                    val currentUrl = view?.url
                    if (!currentUrl.isNullOrBlank() && currentUrl != lastEarlySpeedUrl) {
                        lastEarlySpeedUrl = currentUrl
                        injectSpeedOptimizations(view)
                    }
                } else if (newProgress >= 100) {
                    lastEarlySpeedUrl = null
                }
                onPageLoadingChanged(newProgress < 100, newProgress)
            }
        }
    }

    fun loadUrl(url: String) {
        webView.loadUrl(url, LITE_REQUEST_HEADERS)
    }

    fun saveState(outState: Bundle): Boolean {
        return webView.saveState(outState) != null
    }

    fun restoreState(savedInstanceState: Bundle): Boolean {
        return webView.restoreState(savedInstanceState) != null
    }

    fun reload() {
        onNetworkError(false, "")
        webView.reload()
    }

    fun clearCacheAndReload() {
        webView.clearCache(true)
        val cookieManager = CookieManager.getInstance()
        cookieManager.removeAllCookies(null)
        cookieManager.flush()
        reload()
    }

    fun canGoBack(): Boolean = webView.canGoBack()

    fun goBack() {
        if (webView.canGoBack()) {
            webView.goBack()
        }
    }

    fun applyPhoneView() {
        val settings = webView.settings
        settings.userAgentString = MOBILE_USER_AGENT
        settings.useWideViewPort = true
        settings.loadWithOverviewMode = true
        settings.setSupportZoom(true)
        settings.builtInZoomControls = true
        settings.displayZoomControls = false
    }

    fun applyDesktopView() {
        val settings = webView.settings
        settings.userAgentString = DESKTOP_USER_AGENT
        settings.useWideViewPort = true
        settings.loadWithOverviewMode = true
        settings.setSupportZoom(true)
        settings.builtInZoomControls = true
        settings.displayZoomControls = false
    }

    fun setDesktopMode(enabled: Boolean) {
        if (isDesktopMode == enabled) return
        isDesktopMode = enabled
        if (enabled) {
            applyDesktopView()
        } else {
            applyPhoneView()
        }
        injectViewportMode(webView)
        reload()
    }

    fun isDesktopMode(): Boolean = isDesktopMode

    private fun injectViewportMode(view: WebView?) {
        val js = if (isDesktopMode) {
            """
                (function() {
                    try {
                        let meta = document.querySelector('meta[name="viewport"]');
                        if (!meta) {
                            meta = document.createElement('meta');
                            meta.name = 'viewport';
                            (document.head || document.documentElement).appendChild(meta);
                        }
                        meta.setAttribute('content', 'width=1200, initial-scale=0.32, user-scalable=yes');
                        if (document.body) {
                            document.body.style.minWidth = '1200px';
                        }
                    } catch(e) {}
                })();
            """.trimIndent()
        } else {
            """
                (function() {
                    try {
                        let meta = document.querySelector('meta[name="viewport"]');
                        if (meta) {
                            meta.setAttribute('content', 'width=device-width, initial-scale=1.0, user-scalable=yes');
                        }
                        if (document.body) {
                            document.body.style.minWidth = '';
                        }
                    } catch(e) {}
                })();
            """.trimIndent()
        }
        view?.evaluateJavascript(js, null)
    }

    private fun injectSpeedOptimizations(view: WebView?) {
        val speedJs = """
            (function() {
                try {
                    if (!document.getElementById('_efps_ultra_speed')) {
                        const style = document.createElement('style');
                        style.id = '_efps_ultra_speed';
                        style.textContent = `
                            * {
                                text-rendering: optimizeSpeed !important;
                                image-rendering: pixelated !important;
                                -webkit-tap-highlight-color: transparent !important;
                                box-shadow: none !important;
                                text-shadow: none !important;
                                backdrop-filter: none !important;
                                -webkit-backdrop-filter: none !important;
                                filter: none !important;
                                will-change: auto !important;
                                scroll-behavior: auto !important;
                            }
                            body, header, footer, section, aside, nav, .hero, .banner, .carousel, .slider, .card, .panel, .jumbotron {
                                background-image: none !important;
                            }
                            *, *::before, *::after {
                                animation: none !important;
                                animation-duration: 0s !important;
                                transition: none !important;
                                transition-duration: 0s !important;
                            }
                            video, audio, source, track, iframe[src*="doubleclick"], iframe[src*="googlesyndication"], iframe[src*="youtube.com"], iframe[src*="vimeo.com"], iframe[src*="facebook.com"], iframe[src*="twitter.com"] {
                                display: none !important;
                            }
                        `;
                        (document.head || document.documentElement).appendChild(style);
                    }

                    const applyLiteDomPass = () => {
                        try {
                            document.querySelectorAll('link[rel="prefetch"], link[rel="prerender"], link[rel="preload"], link[rel="dns-prefetch"], link[rel="icon"], link[rel="shortcut icon"], link[rel="apple-touch-icon"], link[rel="manifest"]').forEach((l) => {
                                l.remove();
                            });
                            document.querySelectorAll('link[rel="stylesheet"]').forEach((l) => {
                                const href = (l.getAttribute('href') || '').toLowerCase();
                                if (href.includes('fonts.googleapis.com') || href.includes('fonts.gstatic.com') || href.includes('animate')) {
                                    l.remove();
                                }
                            });
                            document.querySelectorAll('picture source').forEach((s) => s.remove());

                            document.querySelectorAll('img, source').forEach((el) => {
                                if (el.hasAttribute('srcset')) el.removeAttribute('srcset');
                                if (el.hasAttribute('sizes')) el.removeAttribute('sizes');
                                if (el.tagName === 'IMG') {
                                    const src = (el.getAttribute('src') || '').toLowerCase();
                                    const alt = (el.getAttribute('alt') || '').toLowerCase();
                                    const cls = (el.className || '').toString().toLowerCase();
                                    const id = (el.id || '').toLowerCase();
                                    const isEssential = src.includes('captcha') || src.includes('otp') || src.includes('qr') ||
                                        src.includes('barcode') || src.includes('verify') || src.includes('bill') ||
                                        src.includes('print') || src.includes('receipt') ||
                                        alt.includes('captcha') || cls.includes('captcha') || id.includes('captcha');
                                    if (!isEssential) {
                                        el.setAttribute('loading', 'lazy');
                                        el.setAttribute('decoding', 'async');
                                        try { el.fetchPriority = 'low'; } catch(e) {}

                                        if (!el.dataset.efpsLiteDone) {
                                            const downscaleImg = () => {
                                                if (el.dataset.efpsLiteDone) return;
                                                el.dataset.efpsLiteDone = '1';
                                                try {
                                                    if (el.naturalWidth > 80 || el.naturalHeight > 80) {
                                                        const cw = Math.max(24, Math.floor(el.naturalWidth * 0.20));
                                                        const ch = Math.max(24, Math.floor(el.naturalHeight * 0.20));
                                                        const canvas = document.createElement('canvas');
                                                        canvas.width = cw;
                                                        canvas.height = ch;
                                                        const ctx = canvas.getContext('2d');
                                                        if (ctx) {
                                                            ctx.imageSmoothingEnabled = false;
                                                            ctx.drawImage(el, 0, 0, cw, ch);
                                                            const lowRes = canvas.toDataURL('image/jpeg', 0.15);
                                                            if (lowRes && lowRes.length > 32) {
                                                                el.src = lowRes;
                                                            }
                                                        }
                                                    }
                                                } catch(e) {}
                                            };
                                            if (el.complete && el.naturalWidth > 0) {
                                                downscaleImg();
                                            } else {
                                                el.addEventListener('load', downscaleImg, { once: true });
                                            }
                                        }
                                    }
                                }
                            });
                            document.querySelectorAll('video, audio').forEach((m) => {
                                try { m.preload = 'none'; m.pause(); m.removeAttribute('src'); } catch(e) {}
                            });
                        } catch(e) {}
                    };

                    applyLiteDomPass();

                    if (!window._efps_speed_observer && window.MutationObserver) {
                        let speedTimer = null;
                        window._efps_speed_observer = new MutationObserver(() => {
                            if (speedTimer) clearTimeout(speedTimer);
                            speedTimer = setTimeout(applyLiteDomPass, 250);
                        });
                        window._efps_speed_observer.observe(document.documentElement || document.body, {
                            childList: true,
                            subtree: true
                        });
                    }
                } catch(e) {}
            })();
        """.trimIndent()
        view?.evaluateJavascript(speedJs, null)
    }

    private fun injectSmartClicker(view: WebView?) {
        val script = smartSettingsManager.getInjectedScript()
        view?.evaluateJavascript(script, null)
    }

    private fun injectProfileCredentials(view: WebView?) {
        if (profileCredentialsManager.hasSavedCredentials()) {
            val script = profileCredentialsManager.getAutoFillScript()
            view?.evaluateJavascript(script, null)
        }
    }

    fun autoFillProfileCredentials() {
        val script = profileCredentialsManager.getAutoFillScript()
        activity.runOnUiThread {
            webView.evaluateJavascript(script, null)
        }
    }

    fun updateSmartSettings() {
        val settingsJson = smartSettingsManager.getSettingsJsonString()
        val js = """
            if (typeof window._efps_update_settings === 'function') {
                window._efps_update_settings($settingsJson);
            } else if (typeof window._efps_run_smart === 'function') {
                window._efps_smart_settings = $settingsJson;
                window._efps_run_smart();
            } else {
                ${smartSettingsManager.getInjectedScript()}
            }
        """.trimIndent()
        activity.runOnUiThread {
            webView.evaluateJavascript(js, null)
        }
    }

    private fun injectMantraRdBridge(view: WebView?) {
        val js = """
            (function() {
                if (window._mantra_rd_injected) return;
                window._mantra_rd_injected = true;

                window._rdCallbacks = {};
                window.resolveRdCapture = function(id, responseXml) {
                    if (window._rdCallbacks && window._rdCallbacks[id]) {
                        window._rdCallbacks[id](responseXml);
                        delete window._rdCallbacks[id];
                    }
                };

                function isRdServiceUrl(url) {
                    if (!url) return false;
                    return url.includes('127.0.0.1') || url.includes('localhost');
                }

                // Intercept Fetch API
                const _origFetch = window.fetch;
                window.fetch = async function(...args) {
                    const input = args[0];
                    const init = args[1] || {};
                    const url = typeof input === 'string' ? input : (input && input.url ? input.url : '');
                    const method = (init.method || 'GET').toUpperCase();

                    if (isRdServiceUrl(url)) {
                        if (method === 'CAPTURE' || url.includes('/rd/capture') || url.includes('/capture')) {
                            const pidOptions = init.body || '';
                            return new Promise((resolve) => {
                                const cbId = 'rd_fetch_' + Date.now() + '_' + Math.random().toString(36).substr(2, 6);
                                window._rdCallbacks[cbId] = function(capturedXml) {
                                    resolve(new Response(capturedXml, {
                                        status: 200,
                                        headers: { 'Content-Type': 'text/xml', 'Access-Control-Allow-Origin': '*' }
                                    }));
                                };
                                window.AndroidRDBridge.capture(pidOptions, cbId);
                            });
                        }

                        if (method === 'DEVICEINFO' || url.includes('/rd/info') || url.includes('/info')) {
                            const xml = window.AndroidRDBridge.getDeviceInfo();
                            return new Response(xml, {
                                status: 200,
                                headers: { 'Content-Type': 'text/xml', 'Access-Control-Allow-Origin': '*' }
                            });
                        }

                        const discoveryXml = window.AndroidRDBridge.getRdServiceDiscovery();
                        return new Response(discoveryXml, {
                            status: 200,
                            headers: { 'Content-Type': 'text/xml', 'Access-Control-Allow-Origin': '*' }
                        });
                    }
                    return _origFetch.apply(this, args);
                };

                // Intercept XMLHttpRequest
                const _OrigXHR = window.XMLHttpRequest;
                window.XMLHttpRequest = function() {
                    const xhr = new _OrigXHR();
                    let _reqMethod = 'GET';
                    let _reqUrl = '';

                    const _origOpen = xhr.open;
                    xhr.open = function(method, url, async, user, password) {
                        _reqMethod = (method || 'GET').toUpperCase();
                        _reqUrl = url || '';
                        return _origOpen.apply(xhr, arguments);
                    };

                    const _origSend = xhr.send;
                    xhr.send = function(body) {
                        if (isRdServiceUrl(_reqUrl)) {
                            if (_reqMethod === 'CAPTURE' || _reqUrl.includes('/rd/capture') || _reqUrl.includes('/capture')) {
                                const cbId = 'rd_xhr_' + Date.now() + '_' + Math.random().toString(36).substr(2, 6);
                                window._rdCallbacks[cbId] = function(capturedXml) {
                                    Object.defineProperty(xhr, 'status', { value: 200, configurable: true });
                                    Object.defineProperty(xhr, 'responseText', { value: capturedXml, configurable: true });
                                    Object.defineProperty(xhr, 'responseXML', { value: new DOMParser().parseFromString(capturedXml, 'text/xml'), configurable: true });
                                    Object.defineProperty(xhr, 'readyState', { value: 4, configurable: true });
                                    xhr.dispatchEvent(new Event('readystatechange'));
                                    xhr.dispatchEvent(new Event('load'));
                                };
                                window.AndroidRDBridge.capture(body || '', cbId);
                                return;
                            }

                            if (_reqMethod === 'DEVICEINFO' || _reqUrl.includes('/rd/info') || _reqUrl.includes('/info')) {
                                const xml = window.AndroidRDBridge.getDeviceInfo();
                                setTimeout(() => {
                                    Object.defineProperty(xhr, 'status', { value: 200, configurable: true });
                                    Object.defineProperty(xhr, 'responseText', { value: xml, configurable: true });
                                    Object.defineProperty(xhr, 'responseXML', { value: new DOMParser().parseFromString(xml, 'text/xml'), configurable: true });
                                    Object.defineProperty(xhr, 'readyState', { value: 4, configurable: true });
                                    xhr.dispatchEvent(new Event('readystatechange'));
                                    xhr.dispatchEvent(new Event('load'));
                                }, 5);
                                return;
                            }

                            const xml = window.AndroidRDBridge.getRdServiceDiscovery();
                            setTimeout(() => {
                                Object.defineProperty(xhr, 'status', { value: 200, configurable: true });
                                Object.defineProperty(xhr, 'responseText', { value: xml, configurable: true });
                                Object.defineProperty(xhr, 'responseXML', { value: new DOMParser().parseFromString(xml, 'text/xml'), configurable: true });
                                Object.defineProperty(xhr, 'readyState', { value: 4, configurable: true });
                                xhr.dispatchEvent(new Event('readystatechange'));
                                xhr.dispatchEvent(new Event('load'));
                            }, 5);
                            return;
                        }
                        return _origSend.apply(xhr, arguments);
                    };
                    return xhr;
                };

                // Direct Portal API Object
                window.MantraRD = {
                    getDiscovery: function() { return window.AndroidRDBridge.getRdServiceDiscovery(); },
                    getInfo: function() { return window.AndroidRDBridge.getDeviceInfo(); },
                    capture: function(pidOptions, callback) {
                        const cbId = 'rd_direct_' + Date.now();
                        window._rdCallbacks[cbId] = callback;
                        window.AndroidRDBridge.capture(pidOptions || '', cbId);
                    }
                };
            })();
        """.trimIndent()

        view?.evaluateJavascript(js, null)
    }

    inner class RDJavascriptBridge {
        @JavascriptInterface
        fun getRdServiceDiscovery(): String {
            return mantraManager.getRdServiceDiscoveryXml()
        }

        @JavascriptInterface
        fun getDeviceInfo(): String {
            return mantraManager.getDeviceInfoXml()
        }

        @JavascriptInterface
        fun getStatus(): String {
            return mantraManager.getCurrentStatus().name
        }

        @JavascriptInterface
        fun capture(pidOptions: String, callbackId: String) {
            mantraManager.captureFingerprint(pidOptions) { resultXml ->
                activity.runOnUiThread {
                    val quotedXml = JSONObject.quote(resultXml)
                    val js = "window.resolveRdCapture('$callbackId', $quotedXml);"
                    webView.evaluateJavascript(js, null)
                }
            }
        }
    }

    private fun startLocalHttpServer() {
        try {
            localHttpServer = LocalRdHttpServer(RD_DEFAULT_PORT, mantraManager)
            executor.execute(localHttpServer)
        } catch (e: Exception) {
            Log.i(TAG, "Local RD HTTP server skipped (handled via JS Bridge or external service)")
        }
    }

    private class LocalRdHttpServer(
        private val port: Int,
        private val mantraManager: MantraRDServiceManager
    ) : Runnable {
        private var serverSocket: ServerSocket? = null
        private var isRunning = true

        override fun run() {
            try {
                serverSocket = ServerSocket(port, 50, InetAddress.getByName("127.0.0.1"))
                Log.i(TAG, "Local fallback server listening on 127.0.0.1:$port")
                while (isRunning && serverSocket != null && !serverSocket!!.isClosed) {
                    val clientSocket = serverSocket!!.accept()
                    handleClient(clientSocket)
                }
            } catch (e: Exception) {
                Log.i(TAG, "Port $port active by official Mantra service or system; bridge will handle via WebView JS.")
            }
        }

        private fun handleClient(socket: Socket) {
            Thread {
                try {
                    socket.soTimeout = 15000
                    val reader = BufferedReader(InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8))
                    val out = socket.getOutputStream()

                    val requestLine = reader.readLine() ?: return@Thread
                    val tokens = requestLine.split(" ")
                    if (tokens.size < 2) return@Thread

                    val method = tokens[0].uppercase()
                    val path = tokens[1]

                    var contentLength = 0
                    var line = reader.readLine()
                    while (!line.isNullOrBlank()) {
                        if (line.lowercase().startsWith("content-length:")) {
                            contentLength = line.substring(15).trim().toIntOrNull() ?: 0
                        }
                        line = reader.readLine()
                    }

                    val body = if (contentLength > 0) {
                        val bodyChars = CharArray(contentLength)
                        var read = 0
                        while (read < contentLength) {
                            val r = reader.read(bodyChars, read, contentLength - read)
                            if (r == -1) break
                            read += r
                        }
                        String(bodyChars, 0, read)
                    } else {
                        ""
                    }

                    if (method == "OPTIONS") {
                        sendHttpResponse(out, 200, "OK", "text/plain", "")
                        socket.close()
                        return@Thread
                    }

                    if (method == "RDSERVICE" || path == "/" || path == "/rd/status") {
                        val xml = mantraManager.getRdServiceDiscoveryXml()
                        sendHttpResponse(out, 200, "OK", "text/xml", xml)
                        socket.close()
                        return@Thread
                    }

                    if (method == "DEVICEINFO" || path.startsWith("/rd/info")) {
                        val xml = mantraManager.getDeviceInfoXml()
                        sendHttpResponse(out, 200, "OK", "text/xml", xml)
                        socket.close()
                        return@Thread
                    }

                    if (method == "CAPTURE" || path.startsWith("/rd/capture")) {
                        val latch = CountDownLatch(1)
                        var captureResultXml = ""

                        mantraManager.captureFingerprint(body) { resultXml ->
                            captureResultXml = resultXml
                            latch.countDown()
                        }

                        latch.await(30, TimeUnit.SECONDS)

                        if (captureResultXml.isNotBlank()) {
                            sendHttpResponse(out, 200, "OK", "text/xml", captureResultXml)
                        } else {
                            val timeoutXml =
                                """<PidData><Resp errCode="-1" errInfo="Biometric capture timeout" /></PidData>"""
                            sendHttpResponse(out, 200, "OK", "text/xml", timeoutXml)
                        }
                        socket.close()
                        return@Thread
                    }

                    sendHttpResponse(out, 404, "Not Found", "text/plain", "Not Found")
                    socket.close()
                } catch (e: Exception) {
                    Log.e(TAG, "Error handling client request", e)
                    try { socket.close() } catch (_: Exception) {}
                }
            }.start()
        }

        private fun sendHttpResponse(
            out: OutputStream,
            statusCode: Int,
            statusText: String,
            contentType: String,
            body: String
        ) {
            val bodyBytes = body.toByteArray(StandardCharsets.UTF_8)
            val header = buildString {
                append("HTTP/1.1 $statusCode $statusText\r\n")
                append("Content-Type: $contentType; charset=utf-8\r\n")
                append("Content-Length: ${bodyBytes.size}\r\n")
                append("Access-Control-Allow-Origin: *\r\n")
                append("Access-Control-Allow-Methods: GET, POST, OPTIONS, RDSERVICE, DEVICEINFO, CAPTURE\r\n")
                append("Access-Control-Allow-Headers: *\r\n")
                append("Connection: close\r\n")
                append("\r\n")
            }
            out.write(header.toByteArray(StandardCharsets.UTF_8))
            if (bodyBytes.isNotEmpty()) {
                out.write(bodyBytes)
            }
            out.flush()
        }

        fun stop() {
            isRunning = false
            try {
                serverSocket?.close()
            } catch (_: Exception) {}
            serverSocket = null
        }
    }

    fun onDestroy() {
        localHttpServer?.stop()
        executor.shutdownNow()
        webView.stopLoading()
        webView.clearHistory()
        webView.removeAllViews()
        webView.destroy()
    }
}
