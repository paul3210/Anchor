package com.example.service

import android.content.ComponentName
import android.content.Context
import android.graphics.drawable.Icon
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import com.example.R
import com.example.data.local.AnchorPrefsRepository
import com.example.ui.model.formatTimerMmSs
import com.example.widget.AnchorWidgetProvider

class AnchorQuickTileService : TileService() {

    override fun onStartListening() {
        super.onStartListening()
        syncTileState()
    }

    override fun onClick() {
        super.onClick()
        val appContext = applicationContext
        val repo = AnchorPrefsRepository(appContext)
        repo.reloadFromPrefs()

        if (repo.isFocusTimerRunningNow() || repo.isRestTimerRunningNow()) {
            // Stop active session cleanly (or preserve Ulysses safety if desired via toggle stop)
            if (repo.isUlyssesPactTimerActiveNow()) {
                // Keep active state synced; Ulysses Pact cannot be bypassed casually from QS tile
                syncTileState()
                return
            }
            repo.clearBreakTimer()
            repo.clearActiveTimer()
            AnchorFocusService.stop(appContext)
        } else {
            repo.clearBreakTimer()
            repo.selectPreset(25, isCustom = false)
            repo.syncActiveTimer(
                isRunning = true,
                isPaused = false,
                totalSeconds = 25 * 60,
                remainingSeconds = 25 * 60,
            )
            AnchorFocusService.startForUlyssesSession(appContext)
        }

        syncTileState()
        AnchorWidgetProvider.refreshAllWidgets(appContext)
    }

    private fun syncTileState() {
        val tile = qsTile ?: return
        val repo = AnchorPrefsRepository(applicationContext)
        repo.reloadFromPrefs()

        val isFocusing = repo.isFocusTimerRunningNow()
        val isResting = repo.isRestTimerRunningNow()
        val remainingSeconds = repo.remainingTimerSecondsNow()

        tile.label = getString(R.string.quick_tile_label)
        tile.icon = Icon.createWithResource(this, R.drawable.ic_tile_anchor)
        tile.state = if (isFocusing || isResting) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            tile.subtitle = when {
                isFocusing -> "${formatTimerMmSs(remainingSeconds)} left"
                isResting -> "Rest ${formatTimerMmSs(remainingSeconds)}"
                else -> "Start 25m"
            }
        }
        runCatching { tile.updateTile() }
    }

    companion object {
        fun requestTileSync(context: Context) {
            val appContext = context.applicationContext
            runCatching {
                requestListeningState(
                    appContext,
                    ComponentName(appContext, AnchorQuickTileService::class.java),
                )
            }
        }
    }
}
