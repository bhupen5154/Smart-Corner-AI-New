package com.example.utils

import android.app.Activity
import android.content.Context
import android.util.Log
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.rewarded.RewardedAd
import com.google.android.gms.ads.rewarded.RewardedAdLoadCallback

object RewardedAdManager {

    private const val TAG = "RewardedAdManager"
    // Google Test Rewarded Ad Unit ID
    private const val TEST_REWARDED_AD_UNIT_ID = "ca-app-pub-3940256099942544/5224354917"

    private var rewardedAd: RewardedAd? = null
    private var isLoading = false

    fun loadAd(context: Context, onLoaded: (() -> Unit)? = null) {
        if (rewardedAd != null || isLoading) return
        isLoading = true

        val adRequest = AdRequest.Builder().build()
        RewardedAd.load(
            context,
            TEST_REWARDED_AD_UNIT_ID,
            adRequest,
            object : RewardedAdLoadCallback() {
                override fun onAdLoaded(ad: RewardedAd) {
                    Log.d(TAG, "Rewarded Ad loaded successfully.")
                    rewardedAd = ad
                    isLoading = false
                    onLoaded?.invoke()
                }

                override fun onAdFailedToLoad(error: LoadAdError) {
                    Log.w(TAG, "Rewarded Ad failed to load: ${error.message}")
                    rewardedAd = null
                    isLoading = false
                }
            }
        )
    }

    fun isAdLoaded(): Boolean = rewardedAd != null

    fun showAd(activity: Activity, onRewardEarned: (() -> Unit)? = null) {
        val ad = rewardedAd
        if (ad != null) {
            rewardedAd = null // Consume loaded ad
            var rewardEarned = false

            ad.fullScreenContentCallback = object : FullScreenContentCallback() {
                override fun onAdDismissedFullScreenContent() {
                    Log.d(TAG, "Rewarded Ad dismissed.")
                    loadAd(activity)
                    // If reward was earned (or by default in test), proceed with action
                    if (rewardEarned) {
                        onRewardEarned?.invoke()
                    }
                }

                override fun onAdFailedToShowFullScreenContent(error: AdError) {
                    Log.w(TAG, "Failed to show Rewarded Ad: ${error.message}")
                    loadAd(activity)
                    onRewardEarned?.invoke() // Fallback gracefully so user isn't stuck
                }
            }

            ad.show(activity) { rewardItem ->
                Log.d(TAG, "User earned reward: ${rewardItem.amount} ${rewardItem.type}")
                rewardEarned = true
            }
        } else {
            Log.i(TAG, "Ad not ready yet. Proceeding with fallback.")
            // Graceful fallback so user isn't stuck if ad fails to load in test container
            onRewardEarned?.invoke()
            loadAd(activity)
        }
    }
}
