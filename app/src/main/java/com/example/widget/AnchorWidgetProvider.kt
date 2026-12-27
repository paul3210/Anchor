package com.example.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.example.MainActivity
import com.example.R
import com.example.data.local.AnchorPrefsRepository
import com.example.service.AnchorFocusService
import com.example.service.AnchorQuickTileService
import com.example.ui.model.formatBudgetDuration
import com.example.ui.model.formatTimerMmSs

class AnchorWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray,
    ) {
        updateWidgets(context.applicationContext, appWidgetManager, appWidgetIds)
    }

    override fun onReceive(context: Context, intent: Intent?) {
        super.onReceive(context, intent)
        val appContext = context.applicationContext
        val action = intent?.action ?: return
        when (action) {
            ACTION_START_25M -> {
                val repo = AnchorPrefsRepository(appContext)
                if (!repo.isFocusTimerRunningNow()) {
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
                refreshAllWidgets(appContext)
                AnchorQuickTileService.requestTileSync(appContext)
            }
            ACTION_STOP_FOCUS -> {
                val repo = AnchorPrefsRepository(appContext)
                if (!repo.isFocusTimerRunningNow() || !repo.isUlyssesPactTimerActiveNow()) {
                    repo.clearBreakTimer()
                    repo.clearActiveTimer()
                    AnchorFocusService.stop(appContext)
                    refreshAllWidgets(appContext)
                    AnchorQuickTileService.requestTileSync(appContext)
                } else {
                    // Ulysses Pact active: route user into Anchor to complete mindful break
                    val openIntent = Intent(appContext, MainActivity::class.java).apply {
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                    }
                    runCatching { appContext.startActivity(openIntent) }
                }
            }
        }
    }

    companion object {
        const val ACTION_START_25M = "com.example.widget.ACTION_START_25M"
        const val ACTION_STOP_FOCUS = "com.example.widget.ACTION_STOP_FOCUS"

        fun refreshAllWidgets(context: Context) {
            val appContext = context.applicationContext
            val manager = AppWidgetManager.getInstance(appContext) ?: return
            val ids = manager.getAppWidgetIds(
                ComponentName(appContext, AnchorWidgetProvider::class.java),
            )
            if (ids.isNotEmpty()) {
                updateWidgets(appContext, manager, ids)
            }
        }

        private fun updateWidgets(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetIds: IntArray,
        ) {
            val repo = AnchorPrefsRepository(context)
            repo.reloadFromPrefs()

            val remainingBudget = repo.getRemainingBudgetMinutesSnapshot()
            val budgetLabel = "Budget: ${formatBudgetDuration(remainingBudget)} left"
            val isFocusing = repo.isFocusTimerRunningNow()
            val isResting = repo.isRestTimerRunningNow()
            val remSeconds = repo.remainingTimerSecondsNow()

            val statusLabel = when {
                isFocusing -> "${formatTimerMmSs(remSeconds)} · Focusing"
                isResting -> "${formatTimerMmSs(remSeconds)} · Screen-Free Rest"
                else -> "Ready to Focus"
            }

            val isActive = isFocusing || isResting
            val actionLabel = if (isActive) {
                if (isFocusing && repo.isUlyssesPactTimerActiveNow()) "Open Pact" else "Stop"
            } else {
                "Start 25m"
            }

            val pendingFlags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE

            val openAppIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val openAppPending = PendingIntent.getActivity(context, 4101, openAppIntent, pendingFlags)

            val buttonIntent = Intent(context, AnchorWidgetProvider::class.java).apply {
                action = if (isActive) ACTION_STOP_FOCUS else ACTION_START_25M
            }
            val buttonPending = PendingIntent.getBroadcast(
                context,
                if (isActive) 4103 else 4102,
                buttonIntent,
                pendingFlags,
            )

            appWidgetIds.forEach { widgetId ->
                val views = RemoteViews(context.packageName, R.layout.widget_anchor_4x1).apply {
                    setTextViewText(R.id.widget_budget_text, budgetLabel)
                    setTextViewText(R.id.widget_status_text, statusLabel)
                    setTextViewText(R.id.widget_action_button, actionLabel)
                    setOnClickPendingIntent(R.id.widget_root, openAppPending)
                    setOnClickPendingIntent(R.id.widget_action_button, buttonPending)
                }
                runCatching { appWidgetManager.updateAppWidget(widgetId, views) }
            }
        }
    }
}
