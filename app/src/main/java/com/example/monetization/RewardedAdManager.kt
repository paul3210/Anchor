package com.example.monetization

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.os.Handler
import android.os.Looper
import android.util.Log
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.MobileAds
import com.google.android.gms.ads.rewarded.RewardedAd
import com.google.android.gms.ads.rewarded.RewardedAdLoadCallback
import com.google.android.gms.common.ConnectionResult
import com.google.android.gms.common.GoogleApiAvailability
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.io.File

/**
 * Manages optional, voluntary Rewarded Ads using Google's official Android test
 * Rewarded Ad Unit ID. Strictly NO banner ads and NO automatic interstitials.
 *
 * Gracefully falls back to a calm 30-second countdown preview if offline or
 * running on an emulator without Play Services.
 */
class RewardedAdManager(context: Context) {

    private val appContext = context.applicationContext
    private val mainHandler = Handler(Looper.getMainLooper())
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private var isInitialized = false
    private var isLoading = false
    private var rewardedAd: RewardedAd? = null
    private var lastKnownProStatus = false

    private val _isAdReady = MutableStateFlow(false)
    val isAdReady: StateFlow<Boolean> = _isAdReady.asStateFlow()

    fun initializeAsync(isProUnlocked: Boolean) {
        lastKnownProStatus = isProUnlocked
        if (isProUnlocked) {
            return
        }
        if (isInitialized) {
            preloadIfNeeded()
            return
        }
        scope.launch {
            runCatching {
                val playServicesStatus = GoogleApiAvailability.getInstance()
                    .isGooglePlayServicesAvailable(appContext)
                if (playServicesStatus != ConnectionResult.SUCCESS) {
                    Log.d(TAG, "Play Services unavailable ($playServicesStatus); using offline fallback countdown.")
                    return@launch
                }
                ensureWebViewCacheDirs()
                MobileAds.initialize(appContext) {
                    isInitialized = true
                    if (!lastKnownProStatus) {
                        preloadIfNeeded()
                    }
                }
            }.onFailure { err ->
                Log.w(TAG, "MobileAds initialize skipped: ${err.message}")
            }
        }
    }

    private fun ensureWebViewCacheDirs() {
        runCatching {
            val baseCache = File(appContext.cacheDir, "WebView/Default/HTTP Cache/Code Cache")
            File(baseCache, "js").mkdirs()
            File(baseCache, "wasm").mkdirs()
        }
    }

    fun updateProStatus(isProUnlocked: Boolean) {
        lastKnownProStatus = isProUnlocked
        if (isProUnlocked) {
            rewardedAd = null
            _isAdReady.value = false
        } else if (!isInitialized) {
            initializeAsync(isProUnlocked = false)
        } else {
            preloadIfNeeded()
        }
    }

    fun preloadIfNeeded() {
        if (!isInitialized || lastKnownProStatus || isLoading || rewardedAd != null) return
        mainHandler.post {
            if (lastKnownProStatus || isLoading || rewardedAd != null) return@post
            isLoading = true
            runCatching {
                RewardedAd.load(
                    appContext,
                    TEST_REWARDED_AD_UNIT_ID,
                    AdRequest.Builder().build(),
                    object : RewardedAdLoadCallback() {
                        override fun onAdLoaded(ad: RewardedAd) {
                            isLoading = false
                            if (lastKnownProStatus) {
                                rewardedAd = null
                                _isAdReady.value = false
                                return
                            }
                            rewardedAd = ad
                            _isAdReady.value = true
                        }

                        override fun onAdFailedToLoad(error: LoadAdError) {
                            isLoading = false
                            rewardedAd = null
                            _isAdReady.value = false
                            Log.d(TAG, "Rewarded ad unavailable (${error.code}): ${error.message}")
                        }
                    },
                )
            }.onFailure { err ->
                isLoading = false
                rewardedAd = null
                _isAdReady.value = false
                Log.w(TAG, "RewardedAd.load fallback: ${err.message}")
            }
        }
    }

    /**
     * Shows a real loaded RewardedAd when available; otherwise invokes
     * [onFallbackCountdown] so the calm 30-second countdown preview runs without stalling.
     */
    fun showRewardedOrFallback(
        activity: Activity?,
        onRewardEarned: () -> Unit,
        onFallbackCountdown: () -> Unit,
    ) {
        val loadedAd = rewardedAd
        if (loadedAd == null || activity == null || activity.isFinishing || activity.isDestroyed) {
            preloadIfNeeded()
            onFallbackCountdown()
            return
        }

        rewardedAd = null
        _isAdReady.value = false
        var rewardGranted = false

        loadedAd.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() {
                preloadIfNeeded()
            }

            override fun onAdFailedToShowFullScreenContent(adError: AdError) {
                preloadIfNeeded()
                if (!rewardGranted) {
                    onFallbackCountdown()
                }
            }
        }

        runCatching {
            loadedAd.show(activity) {
                rewardGranted = true
                onRewardEarned()
            }
        }.onFailure { err ->
            Log.w(TAG, "RewardedAd.show failed: ${err.message}")
            preloadIfNeeded()
            onFallbackCountdown()
        }
    }

    companion object {
        private const val TAG = "AnchorRewardedAds"
        const val TEST_REWARDED_AD_UNIT_ID = "ca-app-pub-3940256099942544/5224354917"
    }
}

tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
