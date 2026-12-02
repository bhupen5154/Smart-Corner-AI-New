package com.example.efps

import android.app.Activity
import android.content.Context
import android.os.Handler
import android.os.Looper
import android.util.Log
import com.android.billingclient.api.AcknowledgePurchaseParams
import com.android.billingclient.api.BillingClient
import com.android.billingclient.api.BillingClientStateListener
import com.android.billingclient.api.BillingFlowParams
import com.android.billingclient.api.BillingResult
import com.android.billingclient.api.PendingPurchasesParams
import com.android.billingclient.api.ProductDetails
import com.android.billingclient.api.Purchase
import com.android.billingclient.api.PurchasesUpdatedListener
import com.android.billingclient.api.QueryProductDetailsParams
import com.android.billingclient.api.QueryPurchasesParams
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.CopyOnWriteArrayList
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Manages the Google Play Subscription specifically and ONLY for Card 00 (eFPS Smart Portal).
 *
 * Subscription Plan: ₹300 / 6 Months (Product ID: [PRODUCT_ID_EFPS_6M])
 * Benefits (Card 00 ONLY):
 * 1. Removes all ads on Card 00 (EfpsLauncherScreen MREC/Banner & Rewarded Ads).
 * 2. Keeps eFPS Smart Auto Clicker unlocked & ON for 6 months without watching Rewarded Ads.
 *
 * Ads on all other Studio cards remain completely untouched.
 */
object EfpsSubscriptionManager {

    private const val TAG = "EfpsSubscriptionMgr"

    /**
     * Create this exact Subscription Product ID in Google Play Console -> Monetize -> Subscriptions
     * with a 6-month Base Plan priced at ₹300.
     */
    const val PRODUCT_ID_EFPS_6M = "efps_premium_6_months"
    const val DEFAULT_PRICE_DISPLAY = "₹300 / 6 Months"

    private const val PREFS_NAME = "efps_subscription_prefs"
    private const val KEY_IS_PREMIUM = "is_efps_premium"
    private const val KEY_PURCHASE_TIME = "purchase_time_millis"
    private const val KEY_EXPIRY_TIME = "expiry_time_millis"
    private const val KEY_ORDER_ID = "order_id"
    private const val KEY_AUTO_RENEWING = "is_auto_renewing"

    private const val SIX_MONTHS_MILLIS = 183L * 24L * 60L * 60L * 1000L

    private val mainHandler = Handler(Looper.getMainLooper())

    private val _isPremiumFlow = MutableStateFlow(false)
    val isPremiumFlow: StateFlow<Boolean> = _isPremiumFlow.asStateFlow()

    private val _formattedPriceFlow = MutableStateFlow(DEFAULT_PRICE_DISPLAY)
    val formattedPriceFlow: StateFlow<String> = _formattedPriceFlow.asStateFlow()

    @Volatile
    private var initializedFromPrefs = false

    @Volatile
    private var appContext: Context? = null

    @Volatile
    private var billingClient: BillingClient? = null

    @Volatile
    private var isConnecting = false

    private val pendingConnectCallbacks = CopyOnWriteArrayList<(Boolean) -> Unit>()

    @Volatile
    private var onPurchaseFlowResult: ((success: Boolean, message: String) -> Unit)? = null

    private val purchasesUpdatedListener = PurchasesUpdatedListener { billingResult, purchases ->
        val ctx = appContext ?: return@PurchasesUpdatedListener
        when (billingResult.responseCode) {
            BillingClient.BillingResponseCode.OK -> {
                if (!purchases.isNullOrEmpty()) {
                    handlePurchases(ctx, purchases, fromUserPurchase = true)
                } else {
                    notifyPurchaseResult(false, "Purchase was not completed.")
                }
            }
            BillingClient.BillingResponseCode.USER_CANCELED -> {
                notifyPurchaseResult(false, "Subscription cancelled.")
            }
            BillingClient.BillingResponseCode.ITEM_ALREADY_OWNED -> {
                syncEntitlement(ctx) { active ->
                    if (active) {
                        notifyPurchaseResult(true, "Your eFPS 6-Month Premium is already active!")
                    } else {
                        notifyPurchaseResult(false, "Item owned on Play account. Try Restore Purchase.")
                    }
                }
            }
            BillingClient.BillingResponseCode.ITEM_UNAVAILABLE -> {
                notifyPurchaseResult(
                    false,
                    "Subscription plan ($PRODUCT_ID_EFPS_6M) is not available on Play Store yet."
                )
            }
            else -> {
                val msg = billingResult.debugMessage.takeIf { it.isNotBlank() }
                    ?: "Google Play Billing unavailable (code ${billingResult.responseCode})."
                notifyPurchaseResult(false, msg)
            }
        }
    }

    private fun notifyPurchaseResult(success: Boolean, message: String) {
        val callback = onPurchaseFlowResult
        onPurchaseFlowResult = null
        if (callback != null) {
            mainHandler.post { callback(success, message) }
        }
    }

    private fun ensurePrefsLoaded(context: Context) {
        val appCtx = context.applicationContext
        appContext = appCtx
        if (!initializedFromPrefs) {
            val prefs = appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val saved = prefs.getBoolean(KEY_IS_PREMIUM, false)
            _isPremiumFlow.value = saved
            initializedFromPrefs = true
        }
    }

    /**
     * Synchronous check for whether Card 00 (eFPS) 6-Month Premium is currently active.
     */
    fun isEfpsPremiumActive(context: Context): Boolean {
        ensurePrefsLoaded(context)
        return _isPremiumFlow.value
    }

    fun getFormattedExpiryDate(context: Context): String? {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val expiryMillis = prefs.getLong(KEY_EXPIRY_TIME, 0L)
        if (expiryMillis <= 0L) return null
        val formatter = SimpleDateFormat("dd MMM yyyy", Locale.getDefault())
        return formatter.format(Date(expiryMillis))
    }

    fun isAutoRenewing(context: Context): Boolean {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getBoolean(KEY_AUTO_RENEWING, true)
    }

    fun initAndSync(context: Context, onSynced: ((Boolean) -> Unit)? = null) {
        ensurePrefsLoaded(context)
        syncEntitlement(context, onSynced)
    }

    private fun getOrCreateBillingClient(context: Context): BillingClient {
        val appCtx = context.applicationContext
        appContext = appCtx
        val existing = billingClient
        if (existing != null) return existing

        val created = BillingClient.newBuilder(appCtx)
            .setListener(purchasesUpdatedListener)
            .enablePendingPurchases(
                PendingPurchasesParams.newBuilder()
                    .enableOneTimeProducts()
                    .enablePrepaidPlans()
                    .build()
            )
            .build()
        billingClient = created
        return created
    }

    private fun ensureConnected(context: Context, onReady: (Boolean) -> Unit) {
        val client = getOrCreateBillingClient(context)
        if (client.isReady) {
            onReady(true)
            return
        }

        pendingConnectCallbacks.add(onReady)
        if (isConnecting) return
        isConnecting = true

        try {
            client.startConnection(object : BillingClientStateListener {
                override fun onBillingSetupFinished(billingResult: BillingResult) {
                    isConnecting = false
                    val ok = billingResult.responseCode == BillingClient.BillingResponseCode.OK
                    val callbacks = ArrayList(pendingConnectCallbacks)
                    pendingConnectCallbacks.clear()
                    mainHandler.post {
                        callbacks.forEach { it(ok) }
                    }
                }

                override fun onBillingServiceDisconnected() {
                    isConnecting = false
                    val callbacks = ArrayList(pendingConnectCallbacks)
                    pendingConnectCallbacks.clear()
                    mainHandler.post {
                        callbacks.forEach { it(false) }
                    }
                }
            })
        } catch (t: Throwable) {
            Log.w(TAG, "Failed to start BillingClient connection: ${t.message}")
            isConnecting = false
            val callbacks = ArrayList(pendingConnectCallbacks)
            pendingConnectCallbacks.clear()
            mainHandler.post {
                callbacks.forEach { it(false) }
            }
        }
    }

    /**
     * Queries Google Play Store for active Card 00 eFPS subscriptions and reconciles entitlement.
     * Also prefetches the formatted product price if available.
     */
    fun syncEntitlement(context: Context, onSynced: ((Boolean) -> Unit)? = null) {
        ensurePrefsLoaded(context)
        val appCtx = context.applicationContext

        ensureConnected(appCtx) { connected ->
            if (!connected) {
                // Keep offline cached state on transient connection failure
                onSynced?.invoke(_isPremiumFlow.value)
                return@ensureConnected
            }

            val client = billingClient ?: run {
                onSynced?.invoke(_isPremiumFlow.value)
                return@ensureConnected
            }

            // Refresh formatted price asynchronously
            prefetchSubscriptionPrice(appCtx)

            val params = QueryPurchasesParams.newBuilder()
                .setProductType(BillingClient.ProductType.SUBS)
                .build()

            client.queryPurchasesAsync(params) { billingResult, purchasesList ->
                if (billingResult.responseCode == BillingClient.BillingResponseCode.OK) {
                    val activeSub = purchasesList.firstOrNull { purchase ->
                        purchase.products.contains(PRODUCT_ID_EFPS_6M) &&
                            purchase.purchaseState == Purchase.PurchaseState.PURCHASED
                    }
                    if (activeSub != null) {
                        handlePurchases(appCtx, listOf(activeSub), fromUserPurchase = false)
                        mainHandler.post { onSynced?.invoke(true) }
                    } else {
                        saveEntitlementState(appCtx, active = false, purchase = null)
                        mainHandler.post { onSynced?.invoke(false) }
                    }
                } else {
                    mainHandler.post { onSynced?.invoke(_isPremiumFlow.value) }
                }
            }
        }
    }

    fun prefetchSubscriptionPrice(context: Context, onPriceLoaded: ((String) -> Unit)? = null) {
        ensureConnected(context.applicationContext) { connected ->
            if (!connected) {
                onPriceLoaded?.invoke(_formattedPriceFlow.value)
                return@ensureConnected
            }
            queryEfpsProductDetails { productDetails ->
                val price = extractDisplayPrice(productDetails)
                if (price != null) {
                    _formattedPriceFlow.value = price
                }
                mainHandler.post { onPriceLoaded?.invoke(_formattedPriceFlow.value) }
            }
        }
    }

    /**
     * Launches the official Google Play Billing subscription sheet for ₹300 / 6 Months (Card 00 eFPS).
     */
    fun launchSubscriptionFlow(
        activity: Activity,
        onResult: (success: Boolean, message: String) -> Unit
    ) {
        val appCtx = activity.applicationContext
        ensurePrefsLoaded(appCtx)

        ensureConnected(appCtx) { connected ->
            if (!connected) {
                mainHandler.post {
                    onResult(false, "Unable to connect to Google Play Store. Please check internet & Play Store login.")
                }
                return@ensureConnected
            }

            queryEfpsProductDetails { productDetails ->
                if (productDetails == null) {
                    mainHandler.post {
                        onResult(
                            false,
                            "Subscription plan ($PRODUCT_ID_EFPS_6M) not found on Google Play yet. Please activate it in Play Console."
                        )
                    }
                    return@queryEfpsProductDetails
                }

                val offer = pickBestSixMonthOffer(productDetails)
                if (offer == null) {
                    mainHandler.post {
                        onResult(false, "No active 6-month base plan offer found in Google Play Console.")
                    }
                    return@queryEfpsProductDetails
                }

                extractDisplayPrice(productDetails)?.let { _formattedPriceFlow.value = it }

                val productDetailsParams = BillingFlowParams.ProductDetailsParams.newBuilder()
                    .setProductDetails(productDetails)
                    .setOfferToken(offer.offerToken)
                    .build()

                val billingFlowParams = BillingFlowParams.newBuilder()
                    .setProductDetailsParamsList(listOf(productDetailsParams))
                    .build()

                onPurchaseFlowResult = onResult
                mainHandler.post {
                    val client = billingClient
                    if (client == null || activity.isFinishing) {
                        notifyPurchaseResult(false, "Unable to open Google Play checkout.")
                        return@post
                    }
                    val result = client.launchBillingFlow(activity, billingFlowParams)
                    if (result.responseCode != BillingClient.BillingResponseCode.OK) {
                        val errMsg = result.debugMessage.takeIf { it.isNotBlank() }
                            ?: "Could not launch Google Play payment (code ${result.responseCode})."
                        notifyPurchaseResult(false, errMsg)
                    }
                }
            }
        }
    }

    private fun queryEfpsProductDetails(onResult: (ProductDetails?) -> Unit) {
        val client = billingClient ?: run {
            onResult(null)
            return
        }
        val productList = listOf(
            QueryProductDetailsParams.Product.newBuilder()
                .setProductId(PRODUCT_ID_EFPS_6M)
                .setProductType(BillingClient.ProductType.SUBS)
                .build()
        )
        val params = QueryProductDetailsParams.newBuilder()
            .setProductList(productList)
            .build()

        client.queryProductDetailsAsync(params) { billingResult, queryProductDetailsResult ->
            if (billingResult.responseCode == BillingClient.BillingResponseCode.OK) {
                val productDetails = queryProductDetailsResult.productDetailsList
                    .firstOrNull { it.productId == PRODUCT_ID_EFPS_6M }
                onResult(productDetails)
            } else {
                Log.w(TAG, "queryProductDetailsAsync failed: ${billingResult.responseCode} ${billingResult.debugMessage}")
                onResult(null)
            }
        }
    }

    private fun pickBestSixMonthOffer(productDetails: ProductDetails): ProductDetails.SubscriptionOfferDetails? {
        val offers = productDetails.subscriptionOfferDetails ?: return null
        return offers.firstOrNull {
            it.basePlanId.contains("6m", ignoreCase = true) ||
                it.basePlanId.contains("6month", ignoreCase = true) ||
                it.basePlanId.contains("six", ignoreCase = true)
        } ?: offers.firstOrNull()
    }

    private fun extractDisplayPrice(productDetails: ProductDetails?): String? {
        val offer = productDetails?.let { pickBestSixMonthOffer(it) } ?: return null
        val phase = offer.pricingPhases.pricingPhaseList.lastOrNull { it.priceAmountMicros > 0 }
            ?: offer.pricingPhases.pricingPhaseList.firstOrNull()
            ?: return null
        return "${phase.formattedPrice} / 6 Months"
    }

    private fun handlePurchases(
        context: Context,
        purchases: List<Purchase>,
        fromUserPurchase: Boolean
    ) {
        val efpsPurchase = purchases.firstOrNull { it.products.contains(PRODUCT_ID_EFPS_6M) }
        if (efpsPurchase == null) {
            if (fromUserPurchase) {
                notifyPurchaseResult(false, "No matching Card 00 eFPS subscription found.")
            }
            return
        }

        when (efpsPurchase.purchaseState) {
            Purchase.PurchaseState.PURCHASED -> {
                saveEntitlementState(context, active = true, purchase = efpsPurchase)
                SmartSettingsManager(context).syncWithSubscription(context)
                acknowledgeIfNeeded(efpsPurchase)
                if (fromUserPurchase) {
                    notifyPurchaseResult(
                        true,
                        "eFPS 6-Month Premium Activated! Card 00 Ads Removed & Smart ON!"
                    )
                }
            }
            Purchase.PurchaseState.PENDING -> {
                if (fromUserPurchase) {
                    notifyPurchaseResult(
                        false,
                        "Payment pending in Google Play. Premium will unlock automatically once confirmed."
                    )
                }
            }
            else -> {
                if (fromUserPurchase) {
                    notifyPurchaseResult(false, "Subscription status: ${efpsPurchase.purchaseState}")
                }
            }
        }
    }

    private fun acknowledgeIfNeeded(purchase: Purchase) {
        if (purchase.isAcknowledged) return
        val client = billingClient ?: return
        val params = AcknowledgePurchaseParams.newBuilder()
            .setPurchaseToken(purchase.purchaseToken)
            .build()
        client.acknowledgePurchase(params) { billingResult ->
            if (billingResult.responseCode != BillingClient.BillingResponseCode.OK) {
                Log.w(TAG, "acknowledgePurchase failed: ${billingResult.responseCode} ${billingResult.debugMessage}")
            }
        }
    }

    private fun saveEntitlementState(context: Context, active: Boolean, purchase: Purchase?) {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val editor = prefs.edit().putBoolean(KEY_IS_PREMIUM, active)
        if (active && purchase != null) {
            val purchaseTime = purchase.purchaseTime
            val estimatedExpiry = if (purchaseTime > 0L) purchaseTime + SIX_MONTHS_MILLIS else 0L
            editor
                .putLong(KEY_PURCHASE_TIME, purchaseTime)
                .putLong(KEY_EXPIRY_TIME, estimatedExpiry)
                .putString(KEY_ORDER_ID, purchase.orderId ?: "")
                .putBoolean(KEY_AUTO_RENEWING, purchase.isAutoRenewing)
        } else if (!active) {
            editor
                .remove(KEY_PURCHASE_TIME)
                .remove(KEY_EXPIRY_TIME)
                .remove(KEY_ORDER_ID)
                .remove(KEY_AUTO_RENEWING)
        }
        editor.apply()
        initializedFromPrefs = true
        _isPremiumFlow.value = active
    }
}
