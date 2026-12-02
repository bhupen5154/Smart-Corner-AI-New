package com.example.efps

import android.content.Intent
import android.content.res.ColorStateList
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.LayoutInflater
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
import com.example.utils.RewardedAdManager
import com.google.android.material.appbar.MaterialToolbar
import com.google.android.material.button.MaterialButton
import com.google.android.material.card.MaterialCardView
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.navigation.NavigationView

/**
 * Standalone Activity providing a mobile-friendly full-screen WebView interface
 * for the Gujarat eFPS Portal (eFPS Lite) with a native Android Navigation Drawer (Side Menu),
 * Toolbar Quick Actions (Bill, Phone View, Desktop View, Refresh),
 * Chrome Extension style [Smart] Auto Clicker button & controls,
 * and seamless Mantra MFS110 L1 RD Service integration.
 */
class EfpsSmartActivity : AppCompatActivity() {

    private lateinit var mantraRDServiceManager: MantraRDServiceManager
    private lateinit var smartSettingsManager: SmartSettingsManager
    private lateinit var profileCredentialsManager: ProfileCredentialsManager
    private lateinit var webViewManager: WebViewManager

    // UI View References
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

    // Drawer Header View References
    private var tvNavHeaderStatus: TextView? = null
    private var tvNavHeaderPremiumBadge: TextView? = null

    // Double-back-to-exit handling
    private var doubleBackToExitPressedOnce = false
    private val exitHandler = Handler(Looper.getMainLooper())

    companion object {
        @Volatile
        var isEfpsSessionOpen: Boolean = false
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        isEfpsSessionOpen = true
        // Pre-resolve DNS on background thread so WebView connects immediately
        Thread {
            runCatching { java.net.InetAddress.getAllByName("efps.gujarat.gov.in") }
        }.start()
        setContentView(R.layout.activity_efps_smart)

        smartSettingsManager = SmartSettingsManager(this)
        profileCredentialsManager = ProfileCredentialsManager(this)

        // Sync Card 00 Premium state immediately from cached prefs so Smart ON activates right away
        smartSettingsManager.syncWithSubscription(this)

        initViews()
        setupNavigationDrawer()
        setupMantraManager()
        setupWebView(savedInstanceState)
        setupBackNavigation()

        // Initialize Smart Extension button UI state, Drawer Subscription UI & View Mode
        updateSmartButtonUi()
        updateDrawerSubscriptionUi()
        updateViewModeIcons(false)

        // Verify active Google Play subscription for Card 00 (eFPS)
        EfpsSubscriptionManager.initAndSync(this) { isPremium ->
            if (!isFinishing) {
                smartSettingsManager.syncWithSubscription(this)
                updateSmartButtonUi()
                updateDrawerSubscriptionUi()
                if (::webViewManager.isInitialized) {
                    webViewManager.updateSmartSettings()
                }
                if (!isPremium && !RewardedAdManager.isAdLoaded()) {
                    RewardedAdManager.loadAd(this)
                }
            }
        }

        // Detect Mantra MFS110 RD Service status seamlessly without forcing activity popups
        mantraRDServiceManager.initStatus()
        // Preload Rewarded Ad ONLY if Card 00 is NOT on the 6-Month Premium plan
        exitHandler.postDelayed({
            if (!isFinishing &&
                !EfpsSubscriptionManager.isEfpsPremiumActive(this) &&
                !RewardedAdManager.isAdLoaded()
            ) {
                RewardedAdManager.loadAd(this)
            }
        }, 2500L)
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

        // Setup Toolbar Hamburger Menu Click
        toolbar.setNavigationOnClickListener {
            drawerLayout.openDrawer(GravityCompat.START)
        }

        // Bill Quick Action Button Click ("બિલ")
        btnToolbarBill.setOnClickListener {
            val billUrl = getString(R.string.bill_page_url)
            webViewManager.loadUrl(billUrl)
            Toast.makeText(this, getString(R.string.loading_bill_page), Toast.LENGTH_SHORT).show()
        }

        // Phone View Button Click (Default is Phone View)
        btnToolbarPhoneView.setOnClickListener {
            if (webViewManager.isDesktopMode()) {
                webViewManager.setDesktopMode(false)
                updateViewModeIcons(false)
            }
            Toast.makeText(this, getString(R.string.mode_phone_view_active), Toast.LENGTH_SHORT).show()
        }

        // Desktop View Button Click (Only when clicked, switch to Desktop View)
        btnToolbarDesktopView.setOnClickListener {
            if (!webViewManager.isDesktopMode()) {
                webViewManager.setDesktopMode(true)
                updateViewModeIcons(true)
            }
            Toast.makeText(this, getString(R.string.mode_desktop_view_active), Toast.LENGTH_SHORT).show()
        }

        // Toolbar Refresh Button Click
        btnToolbarRefresh.setOnClickListener {
            webViewManager.reload()
            mantraRDServiceManager.initStatus()
            Toast.makeText(this, getString(R.string.action_page_refresh), Toast.LENGTH_SHORT).show()
        }

        // Chrome Extension [Smart] Button Click
        btnSmartExtension.setOnClickListener {
            showSmartSettingsDialog()
        }

        // Retry button on error screen
        btnRetry.setOnClickListener {
            layoutError.visibility = View.GONE
            swipeRefreshLayout.visibility = View.VISIBLE
            webViewManager.reload()
            mantraRDServiceManager.initStatus()
        }

        // Swipe-to-refresh listener
        swipeRefreshLayout.setColorSchemeResources(
            R.color.primary,
            R.color.accent,
            R.color.status_ready
        )
        swipeRefreshLayout.setOnRefreshListener {
            webViewManager.reload()
            mantraRDServiceManager.initStatus()
        }
    }

    /**
     * Shows the lightweight, fast Profile Credentials popup dialog.
     */
    private fun showProfileCredentialsDialog() {
        val dialog = ProfileCredentialsDialog(profileCredentialsManager) {
            webViewManager.autoFillProfileCredentials()
        }
        dialog.show(supportFragmentManager, "ProfileCredentialsDialog")
    }

    /**
     * Updates visual state of Phone View vs Desktop View icons.
     */
    private fun updateViewModeIcons(isDesktop: Boolean) {
        if (isDesktop) {
            btnToolbarDesktopView.alpha = 1.0f
            btnToolbarPhoneView.alpha = 0.5f
        } else {
            btnToolbarPhoneView.alpha = 1.0f
            btnToolbarDesktopView.alpha = 0.5f
        }
    }

    /**
     * Updates the Toolbar [Smart] extension button style:
     * Green when Master switch is ON, Red when Master switch is OFF.
     */
    private fun updateSmartButtonUi() {
        val isMasterOn = smartSettingsManager.isMasterEnabled
        if (isMasterOn) {
            btnSmartExtension.setCardBackgroundColor(Color.parseColor("#16A34A"))
            tvSmartBadge.text = getString(R.string.smart_status_on)
            ivSmartIcon.imageTintList = ColorStateList.valueOf(Color.WHITE)
        } else {
            btnSmartExtension.setCardBackgroundColor(Color.parseColor("#DC2626"))
            tvSmartBadge.text = getString(R.string.smart_status_off)
            ivSmartIcon.imageTintList = ColorStateList.valueOf(Color.WHITE)
        }
    }

    /**
     * Displays the mobile-friendly BottomSheet containing Master and 13 individual feature switches.
     */
    private fun showSmartSettingsDialog() {
        val sheet = SmartSettingsBottomSheet(
            smartSettingsManager = smartSettingsManager,
            onSettingsChanged = {
                updateSmartButtonUi()
                webViewManager.updateSmartSettings()
            },
            onOpenSubscription = {
                showEfpsSubscriptionDialog()
            }
        )
        sheet.show(supportFragmentManager, "SmartSettingsBottomSheet")
    }

    private fun setupNavigationDrawer() {
        val headerView = navigationView.getHeaderView(0)
        if (headerView != null) {
            tvNavHeaderStatus = headerView.findViewById(R.id.tvNavHeaderStatus)
            tvNavHeaderPremiumBadge = headerView.findViewById(R.id.tvNavHeaderPremiumBadge)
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
                R.id.nav_efps_subscription -> {
                    drawerLayout.closeDrawer(GravityCompat.START)
                    showEfpsSubscriptionDialog()
                    true
                }
                R.id.nav_mantra_status -> {
                    val statusText = tvNavHeaderStatus?.text ?: getString(R.string.rd_status_ready)
                    Toast.makeText(this, statusText, Toast.LENGTH_SHORT).show()
                    drawerLayout.closeDrawer(GravityCompat.START)
                    true
                }
                R.id.nav_open_mantra -> {
                    openOrInstallMantraApp()
                    drawerLayout.closeDrawer(GravityCompat.START)
                    true
                }
                R.id.nav_clear_cache -> {
                    webViewManager.clearCacheAndReload()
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

    private fun updateDrawerSubscriptionUi() {
        val isPremium = EfpsSubscriptionManager.isEfpsPremiumActive(this)
        tvNavHeaderPremiumBadge?.visibility = if (isPremium) View.VISIBLE else View.GONE
        val subItem = navigationView.menu.findItem(R.id.nav_efps_subscription)
        subItem?.title = if (isPremium) {
            getString(R.string.nav_menu_efps_subscription_active)
        } else {
            getString(R.string.nav_menu_efps_subscription)
        }
    }

    internal fun showEfpsSubscriptionDialog() {
        val dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_efps_subscription, null)
        val dialog = MaterialAlertDialogBuilder(this)
            .setView(dialogView)
            .setCancelable(true)
            .create()
        dialog.window?.setBackgroundDrawable(android.graphics.drawable.ColorDrawable(Color.TRANSPARENT))

        val btnClose = dialogView.findViewById<ImageView>(R.id.btnSubClose)
        val tvPrice = dialogView.findViewById<TextView>(R.id.tvSubPrice)
        val tvStrikePrice = dialogView.findViewById<TextView>(R.id.tvStrikethroughPrice)
        tvStrikePrice?.paintFlags = tvStrikePrice?.paintFlags?.or(android.graphics.Paint.STRIKE_THRU_TEXT_FLAG) ?: 0
        val tvStatusPill = dialogView.findViewById<TextView>(R.id.tvSubStatusPill)
        val cardActiveBanner = dialogView.findViewById<MaterialCardView>(R.id.cardSubActiveBanner)
        val tvActiveDetail = dialogView.findViewById<TextView>(R.id.tvSubActiveDetail)
        val progressBarSub = dialogView.findViewById<ProgressBar>(R.id.progressSubLoading)
        val btnPrimary = dialogView.findViewById<MaterialButton>(R.id.btnSubPrimary)
        val btnRestore = dialogView.findViewById<MaterialButton>(R.id.btnSubRestore)

        fun refreshDialogUi() {
            val active = EfpsSubscriptionManager.isEfpsPremiumActive(this)
            val priceText = EfpsSubscriptionManager.formattedPriceFlow.value
            tvPrice.text = priceText
            if (active) {
                cardActiveBanner.visibility = View.VISIBLE
                val expiry = EfpsSubscriptionManager.getFormattedExpiryDate(this)
                tvActiveDetail.text = if (expiry != null) {
                    "All Card 00 ads removed & Smart Auto Clicker ON (Valid until ~$expiry)."
                } else {
                    getString(R.string.efps_sub_active_desc)
                }
                tvStatusPill.text = "ACTIVE"
                btnPrimary.text = getString(R.string.efps_sub_btn_manage)
                btnRestore.visibility = View.GONE
            } else {
                cardActiveBanner.visibility = View.GONE
                tvStatusPill.text = "AD-FREE + SMART ON"
                btnPrimary.text = getString(R.string.efps_sub_btn_subscribe, priceText)
                btnRestore.visibility = View.VISIBLE
            }
        }

        fun setLoading(loading: Boolean) {
            progressBarSub.visibility = if (loading) View.VISIBLE else View.GONE
            btnPrimary.isEnabled = !loading
            btnRestore.isEnabled = !loading
        }

        btnClose.setOnClickListener { dialog.dismiss() }

        btnPrimary.setOnClickListener {
            if (EfpsSubscriptionManager.isEfpsPremiumActive(this)) {
                val url =
                    "https://play.google.com/store/account/subscriptions?sku=${EfpsSubscriptionManager.PRODUCT_ID_EFPS_6M}&package=$packageName"
                runCatching {
                    startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                }.onFailure {
                    Toast.makeText(this, "Open Google Play -> Payments & subscriptions", Toast.LENGTH_SHORT).show()
                }
                dialog.dismiss()
                return@setOnClickListener
            }

            setLoading(true)
            EfpsSubscriptionManager.launchSubscriptionFlow(this) { success, message ->
                if (!isFinishing) {
                    setLoading(false)
                    Toast.makeText(this, message, Toast.LENGTH_LONG).show()
                    if (success) {
                        smartSettingsManager.syncWithSubscription(this)
                        updateSmartButtonUi()
                        updateDrawerSubscriptionUi()
                        if (::webViewManager.isInitialized) {
                            webViewManager.updateSmartSettings()
                        }
                        if (dialog.isShowing) {
                            refreshDialogUi()
                        }
                    }
                }
            }
        }

        btnRestore.setOnClickListener {
            setLoading(true)
            EfpsSubscriptionManager.syncEntitlement(this) { active ->
                if (!isFinishing) {
                    setLoading(false)
                    smartSettingsManager.syncWithSubscription(this)
                    updateSmartButtonUi()
                    updateDrawerSubscriptionUi()
                    if (::webViewManager.isInitialized) {
                        webViewManager.updateSmartSettings()
                    }
                    if (dialog.isShowing) {
                        refreshDialogUi()
                    }
                    if (active) {
                        Toast.makeText(
                            this,
                            "eFPS 6-Month Premium Restored! Smart ON & Ad-Free.",
                            Toast.LENGTH_LONG
                        ).show()
                    } else {
                        Toast.makeText(
                            this,
                            "No active Card 00 subscription found on this Google account.",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                }
            }
        }

        refreshDialogUi()
        EfpsSubscriptionManager.prefetchSubscriptionPrice(this) {
            if (!isFinishing && dialog.isShowing) {
                refreshDialogUi()
            }
        }
        dialog.show()
    }

    private fun setupMantraManager() {
        mantraRDServiceManager = MantraRDServiceManager(this) { status, message ->
            runOnUiThread {
                updateStatusUi(status, message)
            }
        }
    }

    private fun setupWebView(savedInstanceState: Bundle?) {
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

        val restored = savedInstanceState != null && webViewManager.restoreState(savedInstanceState)
        if (!restored) {
            val defaultUrl = getString(R.string.default_efps_url)
            webViewManager.loadUrl(defaultUrl)
        }
    }

    /**
     * Updates the status inside the Navigation Drawer header and menu.
     */
    private fun updateStatusUi(status: MantraRDServiceManager.Status, message: String) {
        tvNavHeaderStatus?.text = message
        val menuItem = navigationView.menu.findItem(R.id.nav_mantra_status)
        menuItem?.title = message
    }

    /**
     * Launches the installed Mantra MFS110 RD Service or redirects to Google Play Store to install it.
     */
    private fun openOrInstallMantraApp() {
        val installedPkg = mantraRDServiceManager.getInstalledMantraPackage()
        if (installedPkg != null) {
            val launchIntent = packageManager.getLaunchIntentForPackage(installedPkg)
            if (launchIntent != null) {
                startActivity(launchIntent)
                return
            }
        }

        // Direct user to Google Play Store to install official Mantra MFS110 L1 RD Service
        try {
            startActivity(
                Intent(
                    Intent.ACTION_VIEW,
                    Uri.parse("market://details?id=${MantraRDServiceManager.PKG_MANTRA_MFS110}")
                )
            )
        } catch (_: Exception) {
            startActivity(
                Intent(
                    Intent.ACTION_VIEW,
                    Uri.parse("https://play.google.com/store/apps/details?id=${MantraRDServiceManager.PKG_MANTRA_MFS110}")
                )
            )
        }
    }

    /**
     * Handles Android Back Navigation:
     * 1. If Drawer is open, closes the drawer.
     * 2. Navigates back in WebView history if possible.
     * 3. Requires double-tap back to exit.
     */
    private fun setupBackNavigation() {
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (drawerLayout.isDrawerOpen(GravityCompat.START)) {
                    drawerLayout.closeDrawer(GravityCompat.START)
                } else if (webViewManager.canGoBack()) {
                    webViewManager.goBack()
                } else {
                    if (doubleBackToExitPressedOnce) {
                        finish()
                        return
                    }

                    doubleBackToExitPressedOnce = true
                    Toast.makeText(
                        this@EfpsSmartActivity,
                        getString(R.string.exit_press_again),
                        Toast.LENGTH_SHORT
                    ).show()

                    exitHandler.postDelayed({
                        doubleBackToExitPressedOnce = false
                    }, 2000)
                }
            }
        })
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        if (::webViewManager.isInitialized) {
            webViewManager.saveState(outState)
        }
    }

    override fun onResume() {
        super.onResume()
        if (!isFinishing) {
            isEfpsSessionOpen = true
        }
        smartSettingsManager.syncWithSubscription(this)
        updateSmartButtonUi()
        updateDrawerSubscriptionUi()
        updateViewModeIcons(webViewManager.isDesktopMode())
        // Seamlessly update status without interrupting user
        mantraRDServiceManager.initStatus()
        EfpsSubscriptionManager.syncEntitlement(this) {
            if (!isFinishing) {
                smartSettingsManager.syncWithSubscription(this)
                updateSmartButtonUi()
                updateDrawerSubscriptionUi()
                if (::webViewManager.isInitialized) {
                    webViewManager.updateSmartSettings()
                }
            }
        }
    }

    override fun finish() {
        isEfpsSessionOpen = false
        super.finish()
    }

    override fun onDestroy() {
        if (isFinishing) {
            isEfpsSessionOpen = false
        }
        exitHandler.removeCallbacksAndMessages(null)
        mantraRDServiceManager.onDestroy()
        webViewManager.onDestroy()
        super.onDestroy()
    }
}
