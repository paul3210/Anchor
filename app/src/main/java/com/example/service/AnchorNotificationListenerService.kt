package com.example.service

import android.content.ComponentName
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import com.example.data.local.AnchorPrefsRepository

/**
 * Privacy-first notification silencer that holds distracting Impulse Gateway alerts
 * during active Ulysses Pact focus blocks or active Attention Rhythm windows.
 *
 * Inspects ONLY [StatusBarNotification.getPackageName] and [StatusBarNotification.isOngoing];
 * never reads or stores notification titles, message bodies, or extras.
 */
class AnchorNotificationListenerService : NotificationListenerService() {

    private var prefsRepository: AnchorPrefsRepository? = null

    override fun onListenerConnected() {
        super.onListenerConnected()
        prefsRepository = AnchorPrefsRepository(applicationContext)
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        val pkgName = sbn?.packageName?.takeIf { it.isNotBlank() } ?: return
        val isOngoing = sbn.isOngoing

        if (pkgName == applicationContext.packageName || isOngoing) {
            return
        }

        val repo = prefsRepository ?: AnchorPrefsRepository(applicationContext).also {
            prefsRepository = it
        }
        repo.reloadFromPrefs()

        val isBoundaryActive = repo.isUlyssesPactTimerActiveNow() ||
            repo.findAnyActiveRhythmNow() != null
        if (!isBoundaryActive || repo.isBreakTimerActiveNow()) {
            return
        }

        val appLabel = resolveAppLabel(pkgName)
        val gateway = repo.findGatewayForApp(pkgName, appLabel) ?: return
        if (repo.hasActivePassForPackage(pkgName, gateway.appName)) {
            return
        }

        val notificationKey = sbn.key ?: return
        val canceled = runCatching {
            cancelNotification(notificationKey)
            true
        }.getOrDefault(false)

        if (canceled) {
            repo.incrementHeldNotificationCount(pkgName)
        }
    }

    override fun onListenerDisconnected() {
        super.onListenerDisconnected()
        runCatching {
            requestRebind(ComponentName(this, AnchorNotificationListenerService::class.java))
        }
    }

    private fun resolveAppLabel(pkgName: String): String {
        return runCatching {
            val info = packageManager.getApplicationInfo(pkgName, 0)
            packageManager.getApplicationLabel(info).toString()
        }.getOrDefault("")
    }
}
