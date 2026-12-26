package com.example.data.repository

import androidx.room.withTransaction
import com.example.data.local.AnchorDatabase
import com.example.data.local.AnchorPreferencesStore
import com.example.data.local.AnchorSeedData
import com.example.data.local.AnchorUserPreferences
import com.example.data.local.ThemeMode
import com.example.data.local.entity.AttentionRhythmEntity
import com.example.data.local.entity.FocusSessionEntity
import com.example.data.local.entity.ImpulseGatewayEntity
import com.example.data.local.entity.TriggerLogEntity
import com.example.data.local.entity.UserProgressEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext

sealed interface GatewayToggleResult {
    data object Updated : GatewayToggleResult
    data object FreeTierCapReached : GatewayToggleResult
}

class AnchorRepository(
    private val database: AnchorDatabase,
    private val preferencesStore: AnchorPreferencesStore,
) {
    private val focusSessionDao = database.focusSessionDao()
    private val attentionRhythmDao = database.attentionRhythmDao()
    private val impulseGatewayDao = database.impulseGatewayDao()
    private val triggerLogDao = database.triggerLogDao()
    private val userProgressDao = database.userProgressDao()

    val userPreferences: Flow<AnchorUserPreferences> = preferencesStore.preferences
    val focusSessions: Flow<List<FocusSessionEntity>> = focusSessionDao.observeAll()
    val attentionRhythms: Flow<List<AttentionRhythmEntity>> = attentionRhythmDao.observeAll()
    val impulseGateways: Flow<List<ImpulseGatewayEntity>> = impulseGatewayDao.observeAll()
    val protectedGatewayCount: Flow<Int> = impulseGatewayDao.observeProtectedCount()
    val triggerLogs: Flow<List<TriggerLogEntity>> = triggerLogDao.observeAll()
    val userProgress: Flow<UserProgressEntity?> = userProgressDao.observe()

    suspend fun ensureSeeded() = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        database.withTransaction {
            if (userProgressDao.getSnapshot() == null) {
                userProgressDao.upsert(AnchorSeedData.userProgress(now))
            }
            if (impulseGatewayDao.count() == 0) {
                impulseGatewayDao.insertAll(AnchorSeedData.impulseGateways(now))
            }
            if (attentionRhythmDao.count() == 0) {
                attentionRhythmDao.insertAll(AnchorSeedData.attentionRhythms())
            }
            if (focusSessionDao.count() == 0) {
                focusSessionDao.insertAll(AnchorSeedData.focusSessions(now))
            }
            if (triggerLogDao.count() == 0) {
                triggerLogDao.insertAll(AnchorSeedData.triggerLogs(now))
            }
        }
    }

    suspend fun completeOnboarding(budgetMinutes: Int, primaryTrigger: String) {
        preferencesStore.completeOnboarding(budgetMinutes, primaryTrigger)
    }

    suspend fun setThemeMode(themeMode: ThemeMode) {
        preferencesStore.setThemeMode(themeMode)
    }

    suspend fun updateDailyBudget(budgetMinutes: Int) {
        preferencesStore.updateDailyBudget(budgetMinutes)
    }

    suspend fun logFocusSession(
        title: String,
        category: String,
        durationMinutes: Int,
        completedMinutes: Int,
    ) = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val xp = completedMinutes.coerceAtLeast(1)
        database.withTransaction {
            focusSessionDao.insert(
                FocusSessionEntity(
                    title = title,
                    category = category,
                    durationMinutes = durationMinutes,
                    completedMinutes = completedMinutes,
                    startedAtEpochMs = now - completedMinutes * 60_000L,
                    completedAtEpochMs = now,
                    status = FocusSessionEntity.STATUS_COMPLETED,
                    clarityXpAwarded = xp,
                ),
            )
            val current = userProgressDao.getSnapshot() ?: AnchorSeedData.userProgress(now)
            userProgressDao.upsert(
                current.copy(
                    clarityXp = current.clarityXp + xp,
                    lastActiveEpochMs = now,
                ),
            )
        }
    }

    suspend fun logTrigger(
        triggerType: String,
        gatewayAppName: String,
        pausedBeforeOpen: Boolean,
        intensityLevel: Int,
        reflectionNote: String,
    ) = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val xpBonus = if (pausedBeforeOpen) 15 else 5
        database.withTransaction {
            triggerLogDao.insert(
                TriggerLogEntity(
                    triggerType = triggerType,
                    gatewayAppName = gatewayAppName,
                    pausedBeforeOpen = pausedBeforeOpen,
                    intensityLevel = intensityLevel.coerceIn(1, 5),
                    reflectionNote = reflectionNote.trim(),
                    createdAtEpochMs = now,
                ),
            )
            val current = userProgressDao.getSnapshot() ?: AnchorSeedData.userProgress(now)
            userProgressDao.upsert(
                current.copy(
                    clarityXp = current.clarityXp + xpBonus,
                    lastActiveEpochMs = now,
                ),
            )
        }
    }

    /**
     * Toggles protection on an Impulse Gateway while respecting the 3-app free tier cap
     * for non-Pro users.
     */
    suspend fun toggleGatewayProtection(gatewayId: Long): GatewayToggleResult =
        withContext(Dispatchers.IO) {
            database.withTransaction {
                val gateway = impulseGatewayDao.getById(gatewayId) ?: return@withTransaction GatewayToggleResult.Updated
                if (gateway.isProtected) {
                    impulseGatewayDao.update(gateway.copy(isProtected = false, isFreeTierSlot = false))
                    return@withTransaction GatewayToggleResult.Updated
                }
                val progress = userProgressDao.getSnapshot() ?: AnchorSeedData.userProgress()
                val protectedCount = impulseGatewayDao.getProtectedCount()
                if (!progress.isProSubscriber && protectedCount >= ImpulseGatewayEntity.FREE_TIER_CAP) {
                    return@withTransaction GatewayToggleResult.FreeTierCapReached
                }
                impulseGatewayDao.update(
                    gateway.copy(
                        isProtected = true,
                        isFreeTierSlot = !progress.isProSubscriber,
                    ),
                )
                GatewayToggleResult.Updated
            }
        }
}
