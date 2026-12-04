package com.example.efps

import android.content.Intent
import android.content.res.ColorStateList
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.View
import android.webkit.WebView
import android.widget.Button
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.GravityCompat
import androidx.drawerlayout.widget.DrawerLayout
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout
import com.example.R
import com.google.android.material.appbar.MaterialToolbar
import com.google.android.material.card.MaterialCardView
import com.google.android.material.navigation.NavigationView

class EfpsSmartActivity : AppCompatActivity() {

    private lateinit var mantraRDServiceManager: MantraRDServiceManager
    private lateinit var smartSettingsManager: SmartSettingsManager
    private lateinit var profileCredentialsManager: ProfileCredentialsManager
    private lateinit var webViewManager: WebViewManager

    private lateinit var drawerLayout: DrawerLayout
    private lateinit var toolbar: MaterialToolbar
    private lateinit var btnToolbarBill: MaterialCardView
    private lateinit var btnToolbarPhoneView: ImageView
    private lateinit var btnToolbarDesktopView: ImageView
    private lateinit var btnToolbarRefresh: ImageView
    private lateinit var btnSmartExtension: MaterialCardView
    private lateinit var tvSmartBadge: TextView
    private lateinit var ivSmartIcon: ImageView
    private lateinit var navigationView: NavigationView
    private lateinit var progressBar: ProgressBar
    private lateinit var swipeRefreshLayout: SwipeRefreshLayout
    private lateinit var webView: WebView
    private lateinit var layoutError: LinearLayout
    private lateinit var btnRetry: Button

    private var tvNavHeaderStatus: TextView? = null

    private var doubleBackToExitPressedOnce = false
    private val exitHandler = Handler(Looper.getMainLooper())

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_efps_smart)

        smartSettingsManager = SmartSettingsManager(this)
        profileCredentialsManager = ProfileCredentialsManager(this)

        initViews()
        setupNavigationDrawer()
        setupMantraManager()
        setupWebView()
        setupBackNavigation()

        updateSmartButtonUi()
        updateViewModeIcons(false)

        mantraRDServiceManager.initStatus()
    }

    private fun initViews() {
        drawerLayout = findViewById(R.id.drawerLayout)
        toolbar = findViewById(R.id.toolbar)
        btnToolbarBill = findViewById(R.id.btnToolbarBill)
        btnToolbarPhoneView = findViewById(R.id.btnToolbarPhoneView)
        btnToolbarDesktopView = findViewById(R.id.btnToolbarDesktopView)
        btnToolbarRefresh = findViewById(R.id.btnToolbarRefresh)
        btnSmartExtension = findViewById(R.id.btnSmartExtension)
        tvSmartBadge = findViewById(R.id.tvSmartBadge)
        ivSmartIcon = findViewById(R.id.ivSmartIcon)
        navigationView = findViewById(R.id.navigationView)
        progressBar = findViewById(R.id.progressBar)
        swipeRefreshLayout = findViewById(R.id.swipeRefreshLayout)
        webView = findViewById(R.id.webView)
        layoutError = findViewById(R.id.layoutError)
        btnRetry = findViewById(R.id.btnRetry)

        toolbar.setNavigationOnClickListener {
            drawerLayout.openDrawer(GravityCompat.START)
        }

        btnToolbarBill.setOnClickListener {
            val billUrl = getString(R.string.bill_page_url)
            webViewManager.loadUrl(billUrl)
            Toast.makeText(this, getString(R.string.loading_bill_page), Toast.LENGTH_SHORT).show()
        }

        btnToolbarPhoneView.setOnClickListener {
            if (webViewManager.isDesktopMode()) {
                webViewManager.setDesktopMode(false)
                updateViewModeIcons(false)
            }
            Toast.makeText(this, getString(R.string.mode_phone_view_active), Toast.LENGTH_SHORT).show()
        }

        btnToolbarDesktopView.setOnClickListener {
            if (!webViewManager.isDesktopMode()) {
                webViewManager.setDesktopMode(true)
                updateViewModeIcons(true)
            }
            Toast.makeText(this, getString(R.string.mode_desktop_view_active), Toast.LENGTH_SHORT).show()
        }

        btnToolbarRefresh.setOnClickListener {
            webViewManager.reload()
            mantraRDServiceManager.initStatus()
            Toast.makeText(this, getString(R.string.action_page_refresh), Toast.LENGTH_SHORT).show()
        }

        btnSmartExtension.setOnClickListener {
            showSmartSettingsDialog()
        }

        btnRetry.setOnClickListener {
            layoutError.visibility = View.GONE
            swipeRefreshLayout.visibility = View.VISIBLE
            webViewManager.reload()
            mantraRDServiceManager.initStatus()
        }

        swipeRefreshLayout.setColorSchemeResources(
            R.color.primary,
            R.color.accent,
            R.color.status_ready
        )
        swipeRefreshLayout.setOnChildScrollUpCallback { _, _ -> webView.scrollY > 0 }
        swipeRefreshLayout.setOnRefreshListener {
            webViewManager.reload()
            mantraRDServiceManager.initStatus()
        }
    }

    private fun showProfileCredentialsDialog() {
        val dialog = ProfileCredentialsDialog(profileCredentialsManager) {
            webViewManager.autoFillProfileCredentials()
        }
        dialog.show(supportFragmentManager, "ProfileCredentialsDialog")
    }

    private fun updateViewModeIcons(isDesktop: Boolean) {
        if (isDesktop) {
            btnToolbarDesktopView.alpha = 1.0f
            btnToolbarPhoneView.alpha = 0.5f
        } else {
            btnToolbarPhoneView.alpha = 1.0f
            btnToolbarDesktopView.alpha = 0.5f
        }
    }

    private fun updateSmartButtonUi() {
        val isMasterOn = smartSettingsManager.isMasterEnabled
        if (isMasterOn) {
            btnSmartExtension.setCardBackgroundColor(Color.parseColor("#16A34A"))
            btnSmartExtension.strokeColor = Color.parseColor("#FFFFFF")
            tvSmartBadge.text = getString(R.string.smart_extension_btn)
            tvSmartBadge.setTextColor(Color.parseColor("#FFFFFF"))
            ivSmartIcon.imageTintList = ColorStateList.valueOf(Color.parseColor("#FFFFFF"))
        } else {
            btnSmartExtension.setCardBackgroundColor(Color.parseColor("#DC2626"))
            btnSmartExtension.strokeColor = Color.parseColor("#FFFFFF")
            tvSmartBadge.text = "Smart OFF"
            tvSmartBadge.setTextColor(Color.parseColor("#FFFFFF"))
            ivSmartIcon.imageTintList = ColorStateList.valueOf(Color.parseColor("#FFFFFF"))
        }
    }

    private fun showSmartSettingsDialog() {
        val sheet = SmartSettingsBottomSheet(smartSettingsManager) {
            updateSmartButtonUi()
            webViewManager.updateSmartSettings()
        }
        sheet.show(supportFragmentManager, "SmartSettingsBottomSheet")
    }

    private fun setupNavigationDrawer() {
        val headerView = navigationView.getHeaderView(0)
        if (headerView != null) {
            tvNavHeaderStatus = headerView.findViewById(R.id.tvNavHeaderStatus)
        }

        navigationView.setNavigationItemSelectedListener { menuItem ->
            when (menuItem.itemId) {
                R.id.nav_home -> {
                    val portalUrl = getString(R.string.portal_url)
                    webViewManager.loadUrl(portalUrl)
                    drawerLayout.closeDrawer(GravityCompat.START)
                    true
                }
                R.id.nav_profile -> {
                    drawerLayout.closeDrawer(GravityCompat.START)
                    showProfileCredentialsDialog()
                    true
                }
                R.id.nav_refresh -> {
                    webViewManager.reload()
                    mantraRDServiceManager.initStatus()
                    drawerLayout.closeDrawer(GravityCompat.START)
                    true
                }
                R.id.nav_smart_settings -> {
                    drawerLayout.closeDrawer(GravityCompat.START)
                    showSmartSettingsDialog()
                    true
                }
                R.id.nav_mantra_status -> {
                    val statusText = tvNavHeaderStatus?.text ?: getString(R.string.rd_status_ready)
                    Toast.makeText(this, statusText, Toast.LENGTH_SHORT).show()
                    drawerLayout.closeDrawer(GravityCompat.START)
                    true
                }
                R.id.nav_open_mantra -> {
                    openMantraAppOrPlayStore()
                    drawerLayout.closeDrawer(GravityCompat.START)
                    true
                }
                R.id.nav_clear_cache -> {
                    webViewManager.clearCacheAndReload()
                    mantraRDServiceManager.initStatus()
                    Toast.makeText(this, getString(R.string.cache_cleared), Toast.LENGTH_SHORT).show()
                    drawerLayout.closeDrawer(GravityCompat.START)
                    true
                }
                R.id.nav_exit -> {
                    drawerLayout.closeDrawer(GravityCompat.START)
                    finish()
                    true
                }
                else -> false
            }
        }
    }

    private fun setupMantraManager() {
        mantraRDServiceManager = MantraRDServiceManager(this) { _, message ->
            runOnUiThread {
                updateStatusUi(message)
            }
        }
    }

    private fun setupWebView() {
        val portalUrl = getString(R.string.portal_url)
        webViewManager = WebViewManager(
            activity = this,
            webView = webView,
            mantraManager = mantraRDServiceManager,
            smartSettingsManager = smartSettingsManager,
            profileCredentialsManager = profileCredentialsManager,
            onPageLoadingChanged = { isLoading, progress ->
                runOnUiThread {
                    if (isLoading) {
                        progressBar.visibility = View.VISIBLE
                        progressBar.progress = progress
                    } else {
                        progressBar.visibility = View.GONE
                        swipeRefreshLayout.isRefreshing = false
                    }
                }
            },
            onNetworkError = { isError, _ ->
                runOnUiThread {
                    if (isError) {
                        swipeRefreshLayout.visibility = View.GONE
                        layoutError.visibility = View.VISIBLE
                    } else {
                        layoutError.visibility = View.GONE
                        swipeRefreshLayout.visibility = View.VISIBLE
                    }
                }
            }
        )

        webViewManager.loadUrl(portalUrl)
    }

    private fun updateStatusUi(message: String) {
        tvNavHeaderStatus?.text = message
        val menuStatusItem = navigationView.menu.findItem(R.id.nav_mantra_status)
        menuStatusItem?.title = message
    }

    private fun openMantraAppOrPlayStore() {
        val pm = packageManager
        val pkg = mantraRDServiceManager.getInstalledMantraPackage()
        if (pkg != null) {
            val launchIntent = pm.getLaunchIntentForPackage(pkg)
            if (launchIntent != null) {
                startActivity(launchIntent)
                return
            }
        }

        try {
            val marketIntent = Intent(
                Intent.ACTION_VIEW,
                Uri.parse("market://details?id=${MantraRDServiceManager.PKG_MANTRA_MFS110}")
            )
            startActivity(marketIntent)
        } catch (_: Exception) {
            val webIntent = Intent(
                Intent.ACTION_VIEW,
                Uri.parse("https://play.google.com/store/apps/details?id=${MantraRDServiceManager.PKG_MANTRA_MFS110}")
            )
            startActivity(webIntent)
        }
    }

    private fun setupBackNavigation() {
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (drawerLayout.isDrawerOpen(GravityCompat.START)) {
                    drawerLayout.closeDrawer(GravityCompat.START)
                    return
                }

                if (webViewManager.canGoBack()) {
                    webViewManager.goBack()
                    return
                }

                if (doubleBackToExitPressedOnce) {
                    finish()
                    return
                }

                doubleBackToExitPressedOnce = true
                Toast.makeText(this@EfpsSmartActivity, "Press BACK again to exit", Toast.LENGTH_SHORT).show()

                exitHandler.postDelayed({
                    doubleBackToExitPressedOnce = false
                }, 2000)
            }
        })
    }

    override fun onResume() {
        super.onResume()
        webViewManager.onResume()
    }

    override fun onPause() {
        super.onPause()
        webViewManager.onPause()
    }

    override fun onDestroy() {
        super.onDestroy()
        exitHandler.removeCallbacksAndMessages(null)
        mantraRDServiceManager.onDestroy()
        webViewManager.onDestroy()
    }
}
