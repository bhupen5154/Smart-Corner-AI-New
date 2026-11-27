package com.example.efpssmart

import android.annotation.SuppressLint
import android.app.Activity
import android.graphics.Bitmap
import android.net.http.SslError
import android.util.Log
import android.view.View
import android.webkit.CookieManager
import android.webkit.JavascriptInterface
import android.webkit.SslErrorHandler
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import org.json.JSONObject
import java.io.BufferedReader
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
    }

    private var localHttpServer: LocalRdHttpServer? = null
    private val executor = Executors.newCachedThreadPool()
    private var isDesktopMode = false
    private var mobileUserAgent: String = MOBILE_USER_AGENT

    init {
        configureWebView()
        startLocalHttpServer()
    }

    @SuppressLint("SetJavaScriptEnabled")
    private fun configureWebView() {
        val settings = webView.settings

        // Enable hardware acceleration layer for fast 60fps rendering and smooth scrolling
        webView.setLayerType(View.LAYER_TYPE_HARDWARE, null)

        // Ultra-fast rendering optimizations
        @Suppress("DEPRECATION")
        settings.setRenderPriority(WebSettings.RenderPriority.HIGH)
        settings.cacheMode = WebSettings.LOAD_DEFAULT
        settings.offscreenPreRaster = true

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

        // Cache and Network settings - LOAD_DEFAULT uses HTTP cache headers for faster navigation
        settings.allowFileAccess = false
        settings.allowContentAccess = true

        // Mixed content: Essential for allowing HTTPS efps.gujarat.gov.in to call http://127.0.0.1:11100
        settings.mixedContentMode = WebSettings.MIXED_CONTENT_ALWAYS_ALLOW

        // Construct standard Mobile Phone User Agent
        mobileUserAgent = MOBILE_USER_AGENT

        // DEFAULT IS STRICTLY PHONE VIEW (Mobile Mode):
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
            override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                super.onPageStarted(view, url, favicon)
                onPageLoadingChanged(true, 10)
                onNetworkError(false, "")
                injectSpeedOptimizations(view)
                injectViewportMode(view)
                injectMantraRdBridge(view)
                injectSmartClicker(view)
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
                return if (url.startsWith("http://") || url.startsWith("https://")) {
                    false
                } else {
                    true
                }
            }
        }

        // Setup custom WebChromeClient
        webView.webChromeClient = object : WebChromeClient() {
            override fun onProgressChanged(view: WebView?, newProgress: Int) {
                super.onProgressChanged(view, newProgress)
                onPageLoadingChanged(newProgress < 100, newProgress)
            }
        }
    }

    /**
     * Loads the target portal URL.
     */
    fun loadUrl(url: String) {
        webView.loadUrl(url)
    }

    /**
     * Reloads current page.
     */
    fun reload() {
        onNetworkError(false, "")
        webView.reload()
    }

    /**
     * Clears cache and cookies, then reloads the portal.
     */
    fun clearCacheAndReload() {
        webView.clearCache(true)
        val cookieManager = CookieManager.getInstance()
        cookieManager.removeAllCookies(null)
        cookieManager.flush()
        reload()
    }

    /**
     * Navigates back in WebView history if possible.
     */
    fun canGoBack(): Boolean = webView.canGoBack()

    fun goBack() {
        if (webView.canGoBack()) {
            webView.goBack()
        }
    }

    /**
     * Applies standard Phone View (true mobile responsive layout & mobile UA).
     */
    fun applyPhoneView() {
        val settings = webView.settings
        settings.userAgentString = MOBILE_USER_AGENT
        settings.useWideViewPort = true
        settings.loadWithOverviewMode = true
        settings.setSupportZoom(true)
        settings.builtInZoomControls = true
        settings.displayZoomControls = false
    }

    /**
     * Applies Desktop PC View (desktop Chrome UA & wide 1200px viewport overview).
     */
    fun applyDesktopView() {
        val settings = webView.settings
        settings.userAgentString = DESKTOP_USER_AGENT
        settings.useWideViewPort = true
        settings.loadWithOverviewMode = true
        settings.setSupportZoom(true)
        settings.builtInZoomControls = true
        settings.displayZoomControls = false
    }

    /**
     * Toggles Desktop View vs Phone View.
     */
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

    /**
     * Enforces the true layout width in the DOM:
     * - Desktop Mode: width=1200px (forces full desktop PC layout with tables, columns, sidebars)
     * - Phone Mode: width=device-width (forces mobile responsive layout)
     */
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

    /**
     * Injects ultra-fast rendering styles to eliminate animation/transition delays
     * and optimize image/text layout for maximum browsing speed.
     */
    private fun injectSpeedOptimizations(view: WebView?) {
        val speedJs = """
            (function() {
                try {
                    if (document.getElementById('_efps_ultra_speed')) return;
                    const style = document.createElement('style');
                    style.id = '_efps_ultra_speed';
                    style.textContent = `
                        * {
                            text-rendering: optimizeSpeed !important;
                            image-rendering: optimizeSpeed !important;
                            -webkit-tap-highlight-color: transparent !important;
                        }
                        *, *::before, *::after {
                            animation-duration: 0.05s !important;
                            transition-duration: 0.05s !important;
                        }
                    `;
                    (document.head || document.documentElement).appendChild(style);
                } catch(e) {}
            })();
        """.trimIndent()
        view?.evaluateJavascript(speedJs, null)
    }

    /**
     * Injects the eFPS Smart Auto Clicker script into the WebView.
     */
    private fun injectSmartClicker(view: WebView?) {
        val script = smartSettingsManager.getInjectedScript()
        view?.evaluateJavascript(script, null)
    }

    /**
     * Injects auto-fill script for Login ID, Password, and FPSUID.
     */
    private fun injectProfileCredentials(view: WebView?) {
        if (profileCredentialsManager.hasSavedCredentials()) {
            val script = profileCredentialsManager.getAutoFillScript()
            view?.evaluateJavascript(script, null)
        }
    }

    /**
     * Explicitly triggers auto-fill of saved credentials on the current page.
     */
    fun autoFillProfileCredentials() {
        val script = profileCredentialsManager.getAutoFillScript()
        activity.runOnUiThread {
            webView.evaluateJavascript(script, null)
        }
    }

    /**
     * Dynamically updates the Smart Auto Clicker settings in real time inside the loaded page.
     */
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

    /**
     * Injects JavaScript monkey-patches for Fetch and XMLHttpRequest to route
     * any 127.0.0.1 / localhost RD Service requests directly to our native bridge.
     */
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
                        // Capture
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

                        // Device Info
                        if (method === 'DEVICEINFO' || url.includes('/rd/info') || url.includes('/info')) {
                            const xml = window.AndroidRDBridge.getDeviceInfo();
                            return new Response(xml, {
                                status: 200,
                                headers: { 'Content-Type': 'text/xml', 'Access-Control-Allow-Origin': '*' }
                            });
                        }

                        // RDSERVICE Discovery (Default for root and status checks)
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
                            // Capture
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

                            // Device Info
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

                            // RDSERVICE Discovery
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

    /**
     * Native JavaScript Interface exposed to WebView scripts.
     */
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

    /**
     * Starts the embedded HTTP Server on 127.0.0.1:11100 to serve localhost requests.
     */
    private fun startLocalHttpServer() {
        try {
            localHttpServer = LocalRdHttpServer(RD_DEFAULT_PORT, mantraManager)
            executor.execute(localHttpServer)
        } catch (e: Exception) {
            Log.i(TAG, "Local RD HTTP server skipped (handled via JS Bridge or external service)")
        }
    }

    /**
     * Embedded ServerSocket HTTP server listening on 127.0.0.1:11100.
     * Complies with the UIDAI RD Service HTTP REST specification.
     */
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
                // If port is already in use by Mantra MFS110 official app service, do not interfere!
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

                    // CORS preflight
                    if (method == "OPTIONS") {
                        sendHttpResponse(out, 200, "OK", "text/plain", "")
                        socket.close()
                        return@Thread
                    }

                    // Discovery
                    if (method == "RDSERVICE" || path == "/" || path == "/rd/status") {
                        val xml = mantraManager.getRdServiceDiscoveryXml()
                        sendHttpResponse(out, 200, "OK", "text/xml", xml)
                        socket.close()
                        return@Thread
                    }

                    // Device Info
                    if (method == "DEVICEINFO" || path.startsWith("/rd/info")) {
                        val xml = mantraManager.getDeviceInfoXml()
                        sendHttpResponse(out, 200, "OK", "text/xml", xml)
                        socket.close()
                        return@Thread
                    }

                    // Capture
                    if (method == "CAPTURE" || path.startsWith("/rd/capture")) {
                        val latch = CountDownLatch(1)
                        var captureResultXml = ""

                        mantraManager.captureFingerprint(body) { resultXml ->
                            captureResultXml = resultXml
                            latch.countDown()
                        }

                        // Wait for biometric fingerprint capture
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

    /**
     * Cleans up resources.
     */
    fun onDestroy() {
        localHttpServer?.stop()
        executor.shutdownNow()
        webView.stopLoading()
        webView.clearHistory()
        webView.removeAllViews()
        webView.destroy()
    }
}
