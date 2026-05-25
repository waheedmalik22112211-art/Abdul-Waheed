package com.example.ads

import android.app.Activity
import android.content.Context
import android.util.Log
import com.google.android.gms.ads.*
import com.google.android.gms.ads.interstitial.InterstitialAd
import com.google.android.gms.ads.interstitial.InterstitialAdLoadCallback
import com.google.android.gms.ads.rewarded.RewardedAd
import com.google.android.gms.ads.rewarded.RewardedAdLoadCallback
import java.util.concurrent.atomic.AtomicBoolean

object AdManager {
    private const val TAG = "AdManager"

    // User's Production AdMob Identifiers
    const val LIVE_APP_ID = "ca-app-pub-4671164883848201~8067470549"
    const val LIVE_BANNER_ID = "ca-app-pub-4671164883848201/1111179958"
    const val LIVE_INTERSTITIAL_ID = "ca-app-pub-4671164883848201/2198928129"
    const val LIVE_REWARDED_INTERSTITIAL_ID = "ca-app-pub-4671164883848201/4858853272"
    const val LIVE_REWARDED_ID = "ca-app-pub-4671164883848201/3854104813"
    const val LIVE_NATIVE_ID = "ca-app-pub-4671164883848201/3076895525"
    const val LIVE_APP_OPEN_ID = "ca-app-pub-4671164883848201/8137650515"

    // Standard Google AdMob Test Ad Unit IDs (essential to load ads inside emulators!)
    const val TEST_BANNER_ID = "ca-app-pub-3940256099942544/6300978111"
    const val TEST_INTERSTITIAL_ID = "ca-app-pub-3940256099942544/1033173712"
    const val TEST_REWARDED_ID = "ca-app-pub-3940256099942544/5224354917"
    const val TEST_REWARDED_INTERSTITIAL_ID = "ca-app-pub-3940256099942544/5354046379"

    private val isInitialized = AtomicBoolean(false)

    // Cached ads to eliminate latency
    private var mInterstitialAd: InterstitialAd? = null
    private var mRewardedAd: RewardedAd? = null

    var isAdLoading = false
        private set

    fun initialize(context: Context, onInitializationComplete: () -> Unit = {}) {
        if (isInitialized.getAndSet(true)) {
            onInitializationComplete()
            return
        }

        try {
            // Apply Mobile Ads configuration if needed or initialize directly
            MobileAds.initialize(context) { status ->
                Log.d(TAG, "AdMob MobileAds initialized successfully: $status")
                onInitializationComplete()
            }
        } catch (e: Exception) {
            Log.e(TAG, "AdMob initialization failed gracefully: ${e.message}")
            onInitializationComplete()
        }
    }

    fun getBannerAdUnitId(isTestMode: Boolean): String {
        return if (isTestMode) TEST_BANNER_ID else LIVE_BANNER_ID
    }

    fun getInterstitialAdUnitId(isTestMode: Boolean): String {
        return if (isTestMode) TEST_INTERSTITIAL_ID else LIVE_INTERSTITIAL_ID
    }

    fun getRewardedAdUnitId(isTestMode: Boolean): String {
        return if (isTestMode) TEST_REWARDED_ID else LIVE_REWARDED_ID
    }

    /**
     * Loads and immediately displays an interstitial ad on the main thread safely.
     * Fallbacks to the callback if network state is down or loading fails.
     */
    fun showInterstitial(
        activity: Activity,
        isTestMode: Boolean,
        onDismissed: () -> Unit
    ) {
        if (isAdLoading) {
            onDismissed()
            return
        }

        val adUnitId = getInterstitialAdUnitId(isTestMode)
        Log.d(TAG, "Attempting to show Interstitial ad using ID: $adUnitId")
        isAdLoading = true

        val adRequest = AdRequest.Builder().build()
        InterstitialAd.load(
            activity,
            adUnitId,
            adRequest,
            object : InterstitialAdLoadCallback() {
                override fun onAdLoaded(interstitialAd: InterstitialAd) {
                    isAdLoading = false
                    mInterstitialAd = interstitialAd
                    mInterstitialAd?.fullScreenContentCallback = object : FullScreenContentCallback() {
                        override fun onAdDismissedFullScreenContent() {
                            Log.d(TAG, "Interstitial ad was dismissed.")
                            mInterstitialAd = null
                            onDismissed()
                        }

                        override fun onAdFailedToShowFullScreenContent(adError: AdError) {
                            Log.e(TAG, "Interstitial ad failed to show: ${adError.message}")
                            mInterstitialAd = null
                            onDismissed()
                        }
                    }
                    mInterstitialAd?.show(activity)
                }

                override fun onAdFailedToLoad(loadAdError: LoadAdError) {
                    Log.e(TAG, "Interstitial ad failed to load: ${loadAdError.message}")
                    isAdLoading = false
                    mInterstitialAd = null
                    onDismissed() // Skip and proceed gracefully
                }
            }
        )
    }

    /**
     * Loads and displays a Rewarded Video ad dynamically.
     */
    fun showRewardedAd(
        activity: Activity,
        isTestMode: Boolean,
        onEarnedReward: () -> Unit,
        onFailure: () -> Unit
    ) {
        if (isAdLoading) {
            onFailure()
            return
        }

        val adUnitId = getRewardedAdUnitId(isTestMode)
        Log.d(TAG, "Attempting to show Rewarded ad using ID: $adUnitId")
        isAdLoading = true

        val adRequest = AdRequest.Builder().build()
        RewardedAd.load(
            activity,
            adUnitId,
            adRequest,
            object : RewardedAdLoadCallback() {
                override fun onAdLoaded(rewardedAd: RewardedAd) {
                    isAdLoading = false
                    mRewardedAd = rewardedAd
                    var rewardedEarned = false

                    mRewardedAd?.fullScreenContentCallback = object : FullScreenContentCallback() {
                        override fun onAdDismissedFullScreenContent() {
                            Log.d(TAG, "Rewarded ad dismissed.")
                            mRewardedAd = null
                            if (rewardedEarned) {
                                onEarnedReward()
                            } else {
                                onFailure()
                            }
                        }

                        override fun onAdFailedToShowFullScreenContent(adError: AdError) {
                            Log.e(TAG, "Rewarded ad failed to show: ${adError.message}")
                            mRewardedAd = null
                            onFailure()
                        }
                    }

                    mRewardedAd?.show(activity) { rewardItem ->
                        rewardedEarned = true
                        Log.d(TAG, "Rewarded earned: amount = ${rewardItem.amount}, type = ${rewardItem.type}")
                    }
                }

                override fun onAdFailedToLoad(loadAdError: LoadAdError) {
                    Log.e(TAG, "Rewarded ad failed to load: ${loadAdError.message}")
                    isAdLoading = false
                    mRewardedAd = null
                    onFailure()
                }
            }
        )
    }
}
