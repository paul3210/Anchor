package com.example.di

import android.content.Context
import com.example.audio.SoundscapeEngine
import com.example.data.local.AnchorDatabase
import com.example.data.local.AnchorPreferencesStore
import com.example.data.local.AnchorPrefsRepository
import com.example.data.repository.AnchorRepository
import com.example.monetization.AnchorAdManager
import com.example.monetization.AnchorBillingManager
import com.example.monetization.MonetizationLocator

class AnchorAppContainer(context: Context) {
    private val database: AnchorDatabase = AnchorDatabase.getInstance(context)
    private val preferencesStore: AnchorPreferencesStore = AnchorPreferencesStore(context)
    val prefsRepository: AnchorPrefsRepository = AnchorPrefsRepository(context)
    val soundscapeEngine: SoundscapeEngine = SoundscapeEngine()
    val adManager: AnchorAdManager = AnchorAdManager(context)
    val billingManager: AnchorBillingManager = AnchorBillingManager(context, prefsRepository)
    val repository: AnchorRepository = AnchorRepository(
        database = database,
        preferencesStore = preferencesStore,
    )

    init {
        MonetizationLocator.adManager = adManager
        MonetizationLocator.billingManager = billingManager
    }

    companion object {
        @Volatile
        private var instance: AnchorAppContainer? = null

        /** One per process, so billing and the ViewModel share one repository. */
        fun get(context: Context): AnchorAppContainer = instance ?: synchronized(this) {
            instance ?: AnchorAppContainer(context.applicationContext).also { instance = it }
        }
    }
}
