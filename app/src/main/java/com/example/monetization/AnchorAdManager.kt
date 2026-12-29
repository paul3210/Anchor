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
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File
import kotlin.concurrent.thread

enum class AdStatus { IDLE, LOADING, READY, UNAVAILABLE }

/** Voluntary rewarded ads only, plus the 24-hour soundscape pass they unlock. */
class AnchorAdManager(context: Context) {

    private val appContext = context.applicationContext
    private val mainHandler = Handler(Looper.getMainLooper())
    private val prefs = appContext.getSharedPreferences("anchor_rewards", Context.MODE_PRIVATE)

    private var rewardedAd: RewardedAd? = null
    private var isInitialized = false

    private val _status = MutableStateFlow(AdStatus.IDLE)
    val status: StateFlow<AdStatus> = _status.asStateFlow()

    private val _soundscapeUnlockedUntil = MutableStateFlow(prefs.getLong(KEY_UNLOCKED_UNTIL, 0L))
    val soundscapeUnlockedUntil: StateFlow<Long> = _soundscapeUnlockedUntil.asStateFlow()

    fun grantSoundscapeDayPass() {
        val until = System.currentTimeMillis() + DAY_MS
        prefs.edit().putLong(KEY_UNLOCKED_UNTIL, until).apply()
        _soundscapeUnlockedUntil.value = until
    }

    /** Call from the main thread. Does nothing if an ad is loading or ready. */
    fun load() {
        if (_status.value == AdStatus.LOADING || _status.value == AdStatus.READY) return
        _status.value = AdStatus.LOADING
        if (isInitialized) {
            requestAd()
            return
        }
        thread {
            runCatching {
                File(appContext.cacheDir, "WebView/Default/HTTP Cache/Code Cache/js").mkdirs()
                File(appContext.cacheDir, "WebView/Default/HTTP Cache/Code Cache/wasm").mkdirs()
                MobileAds.initialize(appContext) {
                    mainHandler.post {
                        isInitialized = true
                        requestAd()
                    }
                }
            }.onFailure {
                Log.w(TAG, "Ads initialization failed", it)
                _status.value = AdStatus.UNAVAILABLE
            }
        }
    }

    private fun requestAd() {
        RewardedAd.load(
            appContext,
            REWARDED_AD_UNIT_ID,
            AdRequest.Builder().build(),
            object : RewardedAdLoadCallback() {
                override fun onAdLoaded(ad: RewardedAd) {
                    rewardedAd = ad
                    _status.value = AdStatus.READY
                }

                override fun onAdFailedToLoad(error: LoadAdError) {
                    Log.d(TAG, "Ad failed to load: ${error.code} ${error.message}")
                    rewardedAd = null
                    _status.value = AdStatus.UNAVAILABLE
                }
            },
        )
    }

    /** [onRewardEarned] runs only when AdMob reports the reward. */
    fun show(activity: Activity?, onRewardEarned: () -> Unit, onClosedAfterReward: () -> Unit = {}) {
        val ad = rewardedAd
        if (ad == null || activity == null || activity.isFinishing) {
            load()
            return
        }
        rewardedAd = null
        _status.value = AdStatus.IDLE
        var rewarded = false
        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() {
                if (rewarded) onClosedAfterReward()
                load()
            }

            override fun onAdFailedToShowFullScreenContent(adError: AdError) {
                Log.d(TAG, "Ad failed to show: ${adError.message}")
                _status.value = AdStatus.UNAVAILABLE
            }
        }
        ad.show(activity) { _ ->
            rewarded = true
            onRewardEarned()
        }
    }

    companion object {
        private const val TAG = "AnchorAds"
        private const val KEY_UNLOCKED_UNTIL = "soundscape_unlocked_until"
        private const val DAY_MS = 24L * 60L * 60L * 1000L

        // Google's official TEST unit. Replace before publishing.
        const val REWARDED_AD_UNIT_ID = "ca-app-pub-3940256099942544/5224354917"
    }
}

tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
