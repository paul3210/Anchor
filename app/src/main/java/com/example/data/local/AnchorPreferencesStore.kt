package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.anchorDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "anchor_preferences",
)

enum class ThemeMode {
    SYSTEM,
    LIGHT,
    DARK,
}

data class AnchorUserPreferences(
    val onboardingCompleted: Boolean = false,
    val dailyAttentionBudgetMinutes: Int = DEFAULT_BUDGET_MINUTES,
    val primaryTrigger: String = "",
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
) {
    companion object {
        const val DEFAULT_BUDGET_MINUTES = 150 // 2h 30m
        const val MIN_BUDGET_MINUTES = 30
        const val MAX_BUDGET_MINUTES = 360
    }
}

class AnchorPreferencesStore(private val context: Context) {

    private object Keys {
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        val DAILY_BUDGET_MINUTES = intPreferencesKey("daily_attention_budget_minutes")
        val PRIMARY_TRIGGER = stringPreferencesKey("primary_trigger")
        val THEME_MODE = stringPreferencesKey("theme_mode")
    }

    val preferences: Flow<AnchorUserPreferences> = context.anchorDataStore.data.map { prefs ->
        val rawTheme = prefs[Keys.THEME_MODE] ?: ThemeMode.SYSTEM.name
        val themeMode = ThemeMode.entries.firstOrNull { it.name == rawTheme } ?: ThemeMode.SYSTEM
        AnchorUserPreferences(
            onboardingCompleted = prefs[Keys.ONBOARDING_COMPLETED] ?: false,
            dailyAttentionBudgetMinutes = prefs[Keys.DAILY_BUDGET_MINUTES]
                ?: AnchorUserPreferences.DEFAULT_BUDGET_MINUTES,
            primaryTrigger = prefs[Keys.PRIMARY_TRIGGER] ?: "",
            themeMode = themeMode,
        )
    }

    suspend fun completeOnboarding(budgetMinutes: Int, primaryTrigger: String) {
        context.anchorDataStore.edit { prefs ->
            prefs[Keys.ONBOARDING_COMPLETED] = true
            prefs[Keys.DAILY_BUDGET_MINUTES] = budgetMinutes.coerceIn(
                AnchorUserPreferences.MIN_BUDGET_MINUTES,
                AnchorUserPreferences.MAX_BUDGET_MINUTES,
            )
            prefs[Keys.PRIMARY_TRIGGER] = primaryTrigger
        }
    }

    suspend fun updateDailyBudget(budgetMinutes: Int) {
        context.anchorDataStore.edit { prefs ->
            prefs[Keys.DAILY_BUDGET_MINUTES] = budgetMinutes.coerceIn(
                AnchorUserPreferences.MIN_BUDGET_MINUTES,
                AnchorUserPreferences.MAX_BUDGET_MINUTES,
            )
        }
    }

    suspend fun updatePrimaryTrigger(trigger: String) {
        context.anchorDataStore.edit { prefs ->
            prefs[Keys.PRIMARY_TRIGGER] = trigger
        }
    }

    suspend fun setThemeMode(themeMode: ThemeMode) {
        context.anchorDataStore.edit { prefs ->
            prefs[Keys.THEME_MODE] = themeMode.name
        }
    }
}
