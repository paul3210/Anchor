package com.example.di

import android.content.Context
import com.example.audio.SoundscapeEngine
import com.example.data.local.AnchorDatabase
import com.example.data.local.AnchorPreferencesStore
import com.example.data.local.AnchorPrefsRepository
import com.example.data.repository.AnchorRepository
import com.example.monetization.BillingManager
import com.example.monetization.MonetizationLocator
import com.example.monetization.RewardedAdManager

class AnchorAppContainer(context: Context) {
    private val database: AnchorDatabase = AnchorDatabase.getInstance(context)
    private val preferencesStore: AnchorPreferencesStore = AnchorPreferencesStore(context)
    val prefsRepository: AnchorPrefsRepository = AnchorPrefsRepository(context)
    val soundscapeEngine: SoundscapeEngine = SoundscapeEngine()
    val rewardedAdManager: RewardedAdManager = RewardedAdManager(context)
    val billingManager: BillingManager = BillingManager(
        context = context,
        prefsRepository = prefsRepository,
        onProEntitlementChanged = { isPro ->
            rewardedAdManager.updateProStatus(isPro)
        },
    )
    val repository: AnchorRepository = AnchorRepository(
        database = database,
        preferencesStore = preferencesStore,
    )

    init {
        MonetizationLocator.rewardedAdManager = rewardedAdManager
        MonetizationLocator.billingManager = billingManager
    }
}
