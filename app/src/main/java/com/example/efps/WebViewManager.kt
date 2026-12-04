package com.example.efps

import android.annotation.SuppressLint
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.http.SslError
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.util.Base64
import android.webkit.CookieManager
import android.webkit.JavascriptInterface
import android.webkit.SslErrorHandler
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import java.net.HttpURLConnection
import java.net.URL
import java.nio.charset.StandardCharsets
import java.util.concurrent.Executors
import java.util.concurrent.ScheduledExecutorService
import java.util.concurrent.TimeUnit

class WebViewManager(
    private val activity: AppCompatActivity,
    private val webView: WebView,
    private val mantraManager: MantraRDServiceManager,
    private val smartSettingsManager: SmartSettingsManager,
    private val profileCredentialsManager: ProfileCredentialsManager,
    private val onPageLoadingChanged: (isLoading: Boolean, progress: Int) -> Unit,
    private val onNetworkError: (isError: Boolean, message: String?) -> Unit
) {

    companion object {
        private const val DESKTOP_USER_AGENT =
            "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36"
        private const val DEFAULT_KEEP_ALIVE_URL =
            "https://efps.gujarat.gov.in/webBillingApp6/Home/UserHome"
    }

    private val mainHandler = Handler(Looper.getMainLooper())
    private var keepAliveScheduler: ScheduledExecutorService? = null
    private var keepAliveWakeLock: PowerManager.WakeLock? = null

    private var desktopMode = false
    private var isCaptureRunning = false
    private var isRdQueryRunning = false
    private var lastDeviceInfo = ""
    private var lastRdServiceInfo = ""
    @Volatile
    private var currentActiveUrl: String = DEFAULT_KEEP_ALIVE_URL

    private val rdInfoLauncher: ActivityResultLauncher<Intent> =
        activity.registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            isRdQueryRunning = false
            webView.onResume()
            webView.resumeTimers()

            val data = result.data
            if (result.resultCode == Activity.RESULT_OK && data != null) {
                val rdInfo = data.getStringExtra("RD_SERVICE_INFO")
                val devInfo = data.getStringExtra("DEVICE_INFO")
                if (!rdInfo.isNullOrEmpty()) {
                    lastRdServiceInfo = rdInfo
                }
                if (!devInfo.isNullOrEmpty()) {
                    lastDeviceInfo = devInfo
                }
                val rdB64 = toBase64(lastRdServiceInfo)
                val devB64 = toBase64(lastDeviceInfo)
                webView.evaluateJavascript(
                    "if(window.onAndroidRdInfoB64) window.onAndroidRdInfoB64('$rdB64', '$devB64');",
                    null
                )
                Toast.makeText(activity, "Mantra READY!", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(
                    activity,
                    "Mantra RD Service જવાબ આપતી નથી (OTG ચેક કરો)",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }

    private val rdCaptureLauncher: ActivityResultLauncher<Intent> =
        activity.registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            isCaptureRunning = false
            mainHandler.removeCallbacksAndMessages(null)
            webView.onResume()
            webView.resumeTimers()

            val data = result.data
            if (result.resultCode == Activity.RESULT_OK && data != null) {
                val pidData = data.getStringExtra("PID_DATA")
                if (!pidData.isNullOrEmpty()) {
                    val pidB64 = toBase64(pidData)
                    webView.postDelayed({
                        webView.evaluateJavascript(
                            "if(window.onAndroidRdCaptureB64) window.onAndroidRdCaptureB64('$pidB64');",
                            null
                        )
                    }, 450L)
                } else {
                    webView.evaluateJavascript(
                        "if(window.onAndroidRdCaptureCancel) window.onAndroidRdCaptureCancel();",
                        null
                    )
                    Toast.makeText(
                        activity,
                        "Mantra માંથી ડેટા મળ્યો નથી, ફરી પ્રયાસ કરો.",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            } else {
                webView.evaluateJavascript(
                    "if(window.onAndroidRdCaptureCancel) window.onAndroidRdCaptureCancel();",
                    null
                )
                Toast.makeText(activity, "ફિંગરપ્રિન્ટ રદ થઈ.", Toast.LENGTH_SHORT).show()
            }
        }

    init {
        configureWebView()
        startNativeSessionKeepAlive()
    }

    @SuppressLint("SetJavaScriptEnabled")
    private fun configureWebView() {
        webView.settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
            @Suppress("DEPRECATION")
            databaseEnabled = true
            useWideViewPort = true
            loadWithOverviewMode = desktopMode
            builtInZoomControls = true
            displayZoomControls = false
            mixedContentMode = WebSettings.MIXED_CONTENT_ALWAYS_ALLOW
            userAgentString = DESKTOP_USER_AGENT
        }

        CookieManager.getInstance().apply {
            setAcceptCookie(true)
            setAcceptThirdPartyCookies(webView, true)
        }

        webView.addJavascriptInterface(MantraRdBridge(), "AndroidMantraBridge")

        webView.webViewClient = object : WebViewClient() {
            override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                super.onPageStarted(view, url, favicon)
                if (!url.isNullOrBlank()) {
                    currentActiveUrl = url
                }
                onNetworkError(false, null)
                onPageLoadingChanged(true, 10)
            }

            override fun onPageFinished(view: WebView?, url: String?) {
                super.onPageFinished(view, url)
                if (!url.isNullOrBlank()) {
                    currentActiveUrl = url
                }
                onPageLoadingChanged(false, 100)
                CookieManager.getInstance().flush()
                if (view != null) {
                    injectAndroidRdInterceptor(view)
                    injectAutoClickAndKeepAlive()
                    if (desktopMode) {
                        applyDesktopViewport(view)
                    } else {
                        injectMobileAppUI(view)
                    }
                    autoFillProfileCredentials()
                }
            }

            override fun onReceivedError(
                view: WebView?,
                request: WebResourceRequest?,
                error: WebResourceError?
            ) {
                super.onReceivedError(view, request, error)
                if (request?.isForMainFrame == true) {
                    onPageLoadingChanged(false, 100)
                    onNetworkError(true, error?.description?.toString())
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
                return false
            }
        }

        webView.webChromeClient = object : WebChromeClient() {
            override fun onProgressChanged(view: WebView?, newProgress: Int) {
                onPageLoadingChanged(newProgress < 100, newProgress)
            }
        }
    }

    fun loadUrl(url: String) {
        currentActiveUrl = url
        onNetworkError(false, null)
        webView.loadUrl(url)
    }

    fun reload() {
        lastRdServiceInfo = ""
        lastDeviceInfo = ""
        isRdQueryRunning = false
        isCaptureRunning = false
        mainHandler.removeCallbacksAndMessages(null)
        onNetworkError(false, null)
        webView.reload()
    }

    fun clearCacheAndReload() {
        webView.clearCache(true)
        webView.clearHistory()
        reload()
    }

    fun canGoBack(): Boolean = webView.canGoBack()

    fun goBack() {
        if (webView.canGoBack()) {
            webView.goBack()
        }
    }

    fun isDesktopMode(): Boolean = desktopMode

    fun setDesktopMode(enabled: Boolean) {
        desktopMode = enabled
        webView.settings.apply {
            useWideViewPort = true
            loadWithOverviewMode = enabled
            userAgentString = DESKTOP_USER_AGENT
        }
        webView.setInitialScale(0)
        reload()
    }

    fun updateSmartSettings() {
        val settingsJson = smartSettingsManager.getSettingsJsonString()
        val fullScript = smartSettingsManager.getInjectedScript()
        webView.evaluateJavascript(
            "if (typeof window._efps_update_settings === 'function') { window._efps_update_settings($settingsJson); } else { $fullScript }",
            null
        )
    }

    fun autoFillProfileCredentials() {
        if (profileCredentialsManager.hasCredentials()) {
            webView.evaluateJavascript(profileCredentialsManager.buildAutoFillScript(), null)
        }
    }

    fun onResume() {
        webView.onResume()
        webView.resumeTimers()
        acquireWakeLock()
    }

    fun onPause() {
        releaseWakeLock()
    }

    fun onDestroy() {
        mainHandler.removeCallbacksAndMessages(null)
        keepAliveScheduler?.shutdownNow()
        releaseWakeLock()
        try {
            webView.stopLoading()
            webView.removeJavascriptInterface("AndroidMantraBridge")
            (webView.parent as? android.view.ViewGroup)?.removeView(webView)
            webView.destroy()
        } catch (_: Exception) {
        }
    }

    private fun acquireWakeLock() {
        try {
            if (keepAliveWakeLock == null) {
                val powerManager = activity.getSystemService(Context.POWER_SERVICE) as? PowerManager
                keepAliveWakeLock = powerManager?.newWakeLock(
                    PowerManager.PARTIAL_WAKE_LOCK,
                    "eFPS::SessionKeepAlive"
                )
            }
            keepAliveWakeLock?.let {
                if (!it.isHeld) {
                    it.acquire(10 * 60 * 60 * 1000L)
                }
            }
        } catch (_: Exception) {
        }
    }

    private fun releaseWakeLock() {
        try {
            keepAliveWakeLock?.let {
                if (it.isHeld) {
                    it.release()
                }
            }
        } catch (_: Exception) {
        }
    }

    private fun triggerRdDiscovery() {
        if (isRdQueryRunning) return
        isRdQueryRunning = true
        try {
            val intent = mantraManager.buildMantraIntent("in.gov.uidai.rdservice.fp.INFO")
            rdInfoLauncher.launch(intent)
        } catch (_: Exception) {
            isRdQueryRunning = false
            Toast.makeText(activity, "Mantra L1 RD Service એપ મળી નથી!", Toast.LENGTH_LONG).show()
        }
    }

    private fun startNativeSessionKeepAlive() {
        acquireWakeLock()
        if (keepAliveScheduler != null && !keepAliveScheduler!!.isShutdown) return

        keepAliveScheduler = Executors.newSingleThreadScheduledExecutor()
        keepAliveScheduler?.scheduleWithFixedDelay({
            if (!smartSettingsManager.isMasterEnabled ||
                !smartSettingsManager.getBoolean(SmartSettingsManager.KEY_AUTO_REFRESH_5MIN, true)
            ) {
                return@scheduleWithFixedDelay
            }
            try {
                val targetPingUrl = resolveKeepAliveUrl(currentActiveUrl)
                val cookieManager = CookieManager.getInstance()
                val cookie = cookieManager.getCookie(targetPingUrl) ?: return@scheduleWithFixedDelay
                if (cookie.trim().isEmpty()) return@scheduleWithFixedDelay

                val url = URL(targetPingUrl)
                val conn = (url.openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    setRequestProperty("Cookie", cookie)
                    setRequestProperty("User-Agent", DESKTOP_USER_AGENT)
                    connectTimeout = 10000
                    readTimeout = 10000
                    instanceFollowRedirects = false
                }
                if (conn.responseCode == 200) {
                    val setCookies = conn.headerFields["Set-Cookie"]
                    if (setCookies != null) {
                        for (c in setCookies) {
                            cookieManager.setCookie(targetPingUrl, c)
                        }
                        cookieManager.flush()
                    }
                }
                conn.disconnect()
            } catch (_: Exception) {
            }
        }, 60L, 60L, TimeUnit.SECONDS)
    }

    private fun resolveKeepAliveUrl(activeUrl: String): String {
        val match = Regex("https?://[^/]+/(webBillingApp\\d+)", RegexOption.IGNORE_CASE)
            .find(activeUrl)
        return if (match != null) {
            "https://efps.gujarat.gov.in/${match.groupValues[1]}/Home/UserHome"
        } else {
            DEFAULT_KEEP_ALIVE_URL
        }
    }

    private fun injectAutoClickAndKeepAlive() {
        webView.evaluateJavascript(smartSettingsManager.getInjectedScript(), null)
    }

    private fun applyDesktopViewport(targetWebView: WebView) {
        val js = """
            (function() {
              var css = document.getElementById('efpsMobileAppCss');
              if (css) css.remove();
              var meta = document.querySelector('meta[name="viewport"]');
              if (!meta) { meta = document.createElement('meta'); meta.name = 'viewport'; document.head.appendChild(meta); }
              meta.content = 'width=1200, initial-scale=0.35, minimum-scale=0.2, maximum-scale=3.0, user-scalable=yes';
            })();
        """.trimIndent()
        targetWebView.evaluateJavascript(js, null)
    }

    private fun injectAndroidRdInterceptor(targetWebView: WebView) {
        val rdB64 = toBase64(lastRdServiceInfo)
        val devB64 = toBase64(lastDeviceInfo)
        val js = """
            (function() {
              if (window._efpsRdInjected) return;
              window._efpsRdInjected = true;
              function b64Decode(str) {
                if (!str) return '';
                try { return decodeURIComponent(escape(window.atob(str))); } catch(e) { return window.atob(str); }
              }
              window._cachedRdInfo = b64Decode('$rdB64');
              window._cachedDevInfo = b64Decode('$devB64');
              let pendingQueue = [];
              let pendingCaptureResolve = null;
              const fakeRdInfo = "<?xml version='1.0'?><RDService status='READY' info='Mantra Authentication Vendor Device Manager'><Interface id='DEVICEINFO' path='/rd/info'/><Interface id='CAPTURE' path='/rd/capture'/></RDService>";
              const fakeDeviceInfo = "<?xml version='1.0'?><DeviceInfo dpId='MANTRA' rdsId='MANTRA.WIN.001' rdsVer='1.0.4' dc='MANTRA' mi='MFS110' mc='MANTRA'><additional_info><Param name='srno' value='0000000'/></additional_info></DeviceInfo>";
              function sendXhrResponse(xhr, xml) {
                Object.defineProperty(xhr, 'readyState', { value: 4, configurable: true });
                Object.defineProperty(xhr, 'status', { value: 200, configurable: true });
                Object.defineProperty(xhr, 'statusText', { value: 'OK', configurable: true });
                Object.defineProperty(xhr, 'responseText', { value: xml, configurable: true });
                Object.defineProperty(xhr, 'response', { value: xml, configurable: true });
                xhr.getAllResponseHeaders = function() { return ''; };
                xhr.getResponseHeader = function() { return null; };
                try { xhr.dispatchEvent(new Event('readystatechange')); } catch(e) {}
                try { xhr.dispatchEvent(new Event('load')); } catch(e) {}
                try { xhr.dispatchEvent(new Event('loadend')); } catch(e) {}
              }
              function ensureDropdownReady() {
                let portEl = document.getElementById('DevicePort');
                if (portEl && (portEl.value === '0' || portEl.value === '') && typeof window.discoverAvdm === 'function') {
                  try { window.discoverAvdm(); } catch(e) {}
                }
                let ddl = document.getElementById('ddlAVDM');
                if (ddl) {
                  let hasReady = false;
                  for (let i = 0; i < ddl.options.length; i++) {
                    if (ddl.options[i].text.includes('READY')) { hasReady = true; break; }
                  }
                  if (!hasReady) {
                    ddl.innerHTML = '';
                    let opt = document.createElement('option');
                    opt.value = '11100';
                    opt.text = '(READY)Mantra Authentication Vendor Device Manager';
                    ddl.appendChild(opt);
                    ddl.selectedIndex = 0;
                    ddl.dispatchEvent(new Event('change', { bubbles: true }));
                  }
                }
                let chk = document.querySelector("input[type='checkbox']");
                if (chk && !chk.checked) { chk.click(); }
              }
              window.onAndroidRdInfoB64 = function(rdB64, devB64) {
                window._cachedRdInfo = b64Decode(rdB64);
                window._cachedDevInfo = b64Decode(devB64);
                while (pendingQueue.length > 0) {
                  let item = pendingQueue.shift();
                  let resp = (item.type === 'DEVICEINFO') ? (window._cachedDevInfo || fakeDeviceInfo) : (window._cachedRdInfo || fakeRdInfo);
                  sendXhrResponse(item.xhr, resp);
                }
                ensureDropdownReady();
              };
              window.onAndroidRdCaptureB64 = function(pidB64) {
                let pidXml = b64Decode(pidB64);
                if (pendingCaptureResolve) {
                  let fn = pendingCaptureResolve;
                  pendingCaptureResolve = null;
                  fn(pidXml);
                }
                let errMatch = pidXml.match(/errCode=["']([^"']+)["']/);
                let errCode = errMatch ? errMatch[1] : '';
                let infoMatch = pidXml.match(/errInfo=["']([^"']+)["']/);
                let errInfo = infoMatch ? infoMatch[1] : '';
                if (errCode === '0') {
                  let frm = document.getElementById('MyfrmAuth');
                  if (frm) {
                    let g = document.getElementById('Gleichheit');
                    if (g) g.value = pidXml;
                    let dsb = document.getElementById('DeviceStatusBio');
                    if (dsb) dsb.value = (window.DeviceStatus || 'READY');
                    if (window.jQuery) {
                      try { window.jQuery('#myModal1').modal('hide'); } catch(e) {}
                      try { window.jQuery('#loading').fadeIn(); } catch(e) {}
                    }
                    frm.submit();
                  }
                } else {
                  window._efpsFingerClicked = false;
                  if (window.jQuery) {
                    try { window.jQuery('#myModal1').modal('hide'); } catch(e) {}
                    try { window.jQuery('#loading').fadeOut(); } catch(e) {}
                  }
                  if (errInfo && window.AndroidMantraBridge && AndroidMantraBridge.showToast) {
                    AndroidMantraBridge.showToast('Mantra Error (' + errCode + '): ' + errInfo);
                  }
                }
              };
              window.onAndroidRdCaptureCancel = function() {
                pendingCaptureResolve = null;
                window._efpsFingerClicked = false;
                if (window.jQuery) {
                  try { window.jQuery('#myModal1').modal('hide'); } catch(e) {}
                  try { window.jQuery('#loading').fadeOut(); } catch(e) {}
                }
              };
              const origOpen = XMLHttpRequest.prototype.open;
              const origSend = XMLHttpRequest.prototype.send;
              XMLHttpRequest.prototype.open = function(method, url) {
                this._method = method; this._url = url; return origOpen.apply(this, arguments);
              };
              XMLHttpRequest.prototype.send = function(body) {
                if (this._url && (this._url.includes('127.0.0.1') || this._url.includes('localhost'))) {
                  const xhr = this;
                  const u = this._url.toUpperCase();
                  const m = (this._method || '').toUpperCase();
                  if (m === 'CAPTURE' || u.includes('CAPTURE')) {
                    pendingCaptureResolve = function(xml) { sendXhrResponse(xhr, xml); };
                    AndroidMantraBridge.captureFinger(body || '');
                    return;
                  } else if (m === 'RDSERVICE' || u.includes('RDSERVICE')) {
                    sendXhrResponse(xhr, window._cachedRdInfo || fakeRdInfo);
                    return;
                  } else if (m === 'DEVICEINFO' || u.includes('DEVICEINFO') || u.includes('INFO')) {
                    sendXhrResponse(xhr, window._cachedDevInfo || fakeDeviceInfo);
                    return;
                  } else {
                    sendXhrResponse(xhr, window._cachedRdInfo || fakeRdInfo);
                    return;
                  }
                }
                return origSend.apply(this, arguments);
              };
              const origFetch = window.fetch;
              window.fetch = function(url, options) {
                let urlStr = (typeof url === 'string') ? url : (url ? url.url : '');
                if (urlStr && (urlStr.includes('127.0.0.1') || urlStr.includes('localhost'))) {
                  return new Promise((resolve) => {
                    const u = urlStr.toUpperCase();
                    const m = (options && options.method ? options.method : '').toUpperCase();
                    if (m === 'CAPTURE' || u.includes('CAPTURE')) {
                      pendingCaptureResolve = function(xml) { resolve(new Response(xml, { status: 200 })); };
                      let body = options && options.body ? options.body : '';
                      AndroidMantraBridge.captureFinger(body);
                    } else if (m === 'RDSERVICE' || u.includes('RDSERVICE')) {
                      resolve(new Response(window._cachedRdInfo || fakeRdInfo, { status: 200 }));
                    } else if (m === 'DEVICEINFO' || u.includes('DEVICEINFO') || u.includes('INFO')) {
                      resolve(new Response(window._cachedDevInfo || fakeDeviceInfo, { status: 200 }));
                    } else {
                      resolve(new Response(window._cachedRdInfo || fakeRdInfo, { status: 200 }));
                    }
                  });
                }
                return origFetch.apply(this, arguments);
              };
              if (!window._mantraWatchdog) {
                window._mantraWatchdog = setInterval(function() {
                  let ddl = document.getElementById('ddlAVDM');
                  if (ddl) {
                    if (ddl.options.length === 0 || ddl.options[0].text.includes('--Select--') || (ddl.options.length === 1 && !ddl.options[0].text.includes('READY'))) {
                      ensureDropdownReady();
                    }
                  }
                }, 1000);
              }
              setTimeout(function() { ensureDropdownReady(); }, 500);
            })();
        """.trimIndent()
        targetWebView.evaluateJavascript(js, null)
    }

    private fun injectMobileAppUI(targetWebView: WebView) {
        val js = """
            (function() {
              var meta = document.querySelector('meta[name="viewport"]');
              if (!meta) { meta = document.createElement('meta'); meta.name = 'viewport'; document.head.appendChild(meta); }
              meta.content = 'width=device-width, initial-scale=1.0, minimum-scale=1.0, maximum-scale=2.0, user-scalable=yes';
              if (!document.getElementById('efpsMobileAppCss')) {
                var style = document.createElement('style');
                style.id = 'efpsMobileAppCss';
                style.innerHTML = `
                  html, body {
                    width: 100% !important; min-width: 100% !important; max-width: 100% !important;
                    margin: 0 !important; padding: 0 0 95px 0 !important;
                    overflow-x: hidden !important;
                    background-color: #f4f6f9 !important;
                    background-image: none !important;
                    font-size: 15px !important;
                    box-sizing: border-box !important;
                  }
                  body::before, body::after, .body-content::before, .body-content::after {
                    display: none !important; background-image: none !important; content: none !important;
                  }
                  .container, .body-content, #aadhaarauthcard {
                    background-image: none !important;
                    width: 100% !important; min-width: 100% !important; max-width: 100% !important;
                    margin-left: 0 !important; margin-right: 0 !important;
                    padding-left: 10px !important; padding-right: 10px !important;
                    box-sizing: border-box !important;
                  }
                  #divnav, .navbar, .navbar-fixed-top { position: relative !important; width: 100% !important; max-width: 100% !important; margin: 0 0 8px 0 !important; }
                  #divnav .container { width: 100% !important; padding: 4px 8px !important; }
                  .navbar-toggle { display: none !important; }
                  .navbar-header { float: none !important; display: flex !important; align-items: center !important; padding: 4px 0 !important; }
                  .navbar-brand { font-size: 18px !important; font-weight: bold !important; padding: 10px 8px !important; height: auto !important; }
                  .navbar-collapse, .navbar-collapse.collapse { display: block !important; visibility: visible !important; height: auto !important; max-height: none !important; overflow: visible !important; border-top: 1px solid rgba(255,255,255,0.2) !important; padding: 6px 0 !important; }
                  .navbar-nav { float: none !important; margin: 0 !important; display: flex !important; flex-wrap: wrap !important; gap: 6px !important; align-items: center !important; }
                  .navbar-nav > li { float: none !important; display: inline-block !important; position: relative !important; }
                  .navbar-nav > li > a { padding: 7px 11px !important; font-size: 14px !important; font-weight: bold !important; color: #ffffff !important; background: rgba(255,255,255,0.14) !important; border-radius: 6px !important; line-height: 1.3 !important; }
                  .navbar-nav > li.open > a, .navbar-nav > li > a:active { background: #2563eb !important; }
                  .navbar-nav .dropdown-menu { position: absolute !important; top: 100% !important; left: 0 !important; z-index: 99999 !important; background: #ffffff !important; min-width: 210px !important; border-radius: 8px !important; box-shadow: 0 6px 20px rgba(0,0,0,0.28) !important; padding: 6px 0 !important; }
                  .navbar-nav .dropdown-menu > li > a { color: #1e293b !important; font-size: 15px !important; font-weight: 600 !important; padding: 11px 14px !important; white-space: normal !important; border-bottom: 1px solid #f1f5f9 !important; }
                  .navbar-nav.pull-right { margin-top: 6px !important; float: none !important; }
                  .container.body-content { margin-top: 8px !important; }
                  .row { margin-left: 0 !important; margin-right: 0 !important; width: 100% !important; }
                  div[class*='col-'] { width: 100% !important; max-width: 100% !important; float: none !important; padding-left: 4px !important; padding-right: 4px !important; box-sizing: border-box !important; }
                  div[style*='1024'], div[style*='width:'], table[style*='width:'] { max-width: 100% !important; }
                  .card, .panel, .well { width: 100% !important; max-width: 100% !important; margin: 8px 0 !important; padding: 12px !important; border-radius: 12px !important; box-shadow: 0 2px 10px rgba(0,0,0,0.08) !important; background: #ffffff !important; box-sizing: border-box !important; }
                  input[type='text'], input[type='tel'], input[type='number'], input[type='password'], select, .form-control, .form-Control {
                    width: 100% !important; max-width: 100% !important; min-height: 48px !important; font-size: 17px !important; padding: 10px 12px !important; border-radius: 8px !important; border: 1.5px solid #94a3b8 !important; box-sizing: border-box !important;
                  }
                  #txtuserRationCard {
                    font-size: 21px !important; font-weight: 800 !important; letter-spacing: 1px !important; height: 54px !important; border: 2px solid #2563eb !important; background: #f8fafc !important;
                  }
                  .btn, button, input[type='submit'], input[type='button'] {
                    min-height: 46px !important; font-size: 16px !important; font-weight: bold !important; border-radius: 8px !important; padding: 10px 16px !important; margin-top: 6px !important;
                  }
                  #btnrationsearch, #btnreprintbill { width: 100% !important; display: block !important; margin-top: 10px !important; }
                  table { width: 100% !important; font-size: 14px !important; }
                  .efps-table-wrap { width: 100% !important; max-width: 100% !important; overflow-x: auto !important; -webkit-overflow-scrolling: touch !important; }
                  td, th { padding: 8px 6px !important; word-break: break-word !important; }
                  label { font-size: 15px !important; font-weight: bold !important; float: none !important; display: block !important; margin-top: 8px !important; }
                  img#imgbio, img#imgotp, img#imgiris { padding-right: 0 !important; margin: 10px !important; }
                `;
                document.head.appendChild(style);
              }
              var imgs = document.querySelectorAll('img');
              for (var k = 0; k < imgs.length; k++) {
                var s = (imgs[k].getAttribute('src') || '').toLowerCase();
                if (s.includes('watermark') || s.includes('tpds') || s.includes('back') || s.includes('bg')) {
                  imgs[k].style.display = 'none';
                }
              }
              var tables = document.querySelectorAll('table');
              for (var i = 0; i < tables.length; i++) {
                var t = tables[i];
                if (t.closest('#billreceiptdetails') || t.id === 'table1') continue;
                if (t.parentElement && !t.parentElement.classList.contains('efps-table-wrap')) {
                  var wrap = document.createElement('div');
                  wrap.className = 'efps-table-wrap';
                  t.parentNode.insertBefore(wrap, t);
                  wrap.appendChild(t);
                }
              }
              function setNumericKeypad() {
                var numInputs = document.querySelectorAll('#txtuserRationCard, #txtAadhaarOTP, input[name*="RationCard" i], input[id*="RationCard" i], input[id*="OTP" i]');
                for (var j = 0; j < numInputs.length; j++) {
                  var inp = numInputs[j];
                  if (inp.getAttribute('type') === 'text') { inp.setAttribute('type', 'tel'); }
                  inp.setAttribute('inputmode', 'numeric');
                  inp.setAttribute('pattern', '[0-9]*');
                }
              }
              setNumericKeypad();
              setTimeout(setNumericKeypad, 800);
            })();
        """.trimIndent()
        targetWebView.evaluateJavascript(js, null)
    }

    private fun toBase64(text: String?): String {
        if (text.isNullOrEmpty()) return ""
        return Base64.encodeToString(text.toByteArray(StandardCharsets.UTF_8), Base64.NO_WRAP)
    }

    inner class MantraRdBridge {

        @JavascriptInterface
        fun captureFinger(pidOptions: String?) {
            activity.runOnUiThread {
                if (isCaptureRunning) return@runOnUiThread
                isCaptureRunning = true
                mainHandler.removeCallbacksAndMessages(null)
                mainHandler.postDelayed({
                    if (isCaptureRunning) {
                        isCaptureRunning = false
                        webView.evaluateJavascript(
                            "if(window.onAndroidRdCaptureCancel) window.onAndroidRdCaptureCancel();",
                            null
                        )
                        Toast.makeText(
                            activity,
                            "Mantra RD Service જવાબ આપતી નથી, OTG ચેક કરીને ફરી ક્લિક કરો.",
                            Toast.LENGTH_LONG
                        ).show()
                    }
                }, 25000L)

                CookieManager.getInstance().flush()
                val options = if (!pidOptions.isNullOrBlank() && pidOptions.contains("<PidOptions")) {
                    pidOptions.replace("undefined", "").trim()
                } else {
                    """<?xml version="1.0"?><PidOptions ver="1.0"><Opts fCount="1" fType="2" iCount="0" pCount="0" format="0" pidVer="2.0" timeout="20000" posh="UNKNOWN" env="P" /><CustOpts></CustOpts></PidOptions>"""
                }

                try {
                    val intent = mantraManager.buildMantraIntent("in.gov.uidai.rdservice.fp.CAPTURE").apply {
                        putExtra("PID_OPTIONS", options)
                    }
                    rdCaptureLauncher.launch(intent)
                } catch (_: Exception) {
                    isCaptureRunning = false
                    mainHandler.removeCallbacksAndMessages(null)
                    webView.evaluateJavascript(
                        "if(window.onAndroidRdCaptureCancel) window.onAndroidRdCaptureCancel();",
                        null
                    )
                    Toast.makeText(
                        activity,
                        "Mantra RD Service Capture એરર! એપ ઇન્સ્ટોલ છે કે નહીં તે ચેક કરો.",
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
        }

        @JavascriptInterface
        fun discoverDevice() {
            activity.runOnUiThread {
                triggerRdDiscovery()
            }
        }

        @JavascriptInterface
        fun showToast(msg: String?) {
            if (msg.isNullOrBlank()) return
            activity.runOnUiThread {
                Toast.makeText(activity, msg, Toast.LENGTH_LONG).show()
            }
        }
    }
}
