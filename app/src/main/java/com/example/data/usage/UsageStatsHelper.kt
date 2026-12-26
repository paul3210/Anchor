package com.example.data.usage

import android.app.AppOpsManager
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.Drawable
import android.os.Build
import android.os.Process
import android.provider.Settings
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Calendar

data class AppUsageEntry(
    val packageName: String,
    val appLabel: String,
    val durationMinutes: Int,
    val icon: ImageBitmap?,
)

data class UsageInsightsSnapshot(
    val isPermissionGranted: Boolean,
    val totalScreenTimeMinutes: Int,
    val totalPickups: Int,
    val shortCompulsivePickups: Int,
    val perAppUsage: List<AppUsageEntry>,
) {
    val fragmentationLevel: String
        get() {
            if (totalPickups == 0) return "Low"
            val shortRatio = shortCompulsivePickups.toFloat() / totalPickups.toFloat()
            return when {
                shortRatio >= 0.55f || totalPickups >= 55 -> "High"
                shortRatio >= 0.30f || totalPickups >= 25 -> "Moderate"
                else -> "Low"
            }
        }

    companion object {
        fun fallbackPreview(isWeekly: Boolean): UsageInsightsSnapshot {
            val multiplier = if (isWeekly) 6 else 1
            return UsageInsightsSnapshot(
                isPermissionGranted = false,
                totalScreenTimeMinutes = if (isWeekly) 642 else 98,
                totalPickups = if (isWeekly) 194 else 31,
                shortCompulsivePickups = if (isWeekly) 78 else 12,
                perAppUsage = listOf(
                    AppUsageEntry("com.google.android.youtube", "YouTube", 36 * multiplier, null),
                    AppUsageEntry("com.instagram.android", "Instagram", 24 * multiplier, null),
                    AppUsageEntry("com.zhiliaoapp.musically", "TikTok", 29 * multiplier, null),
                ),
            )
        }
    }
}

object UsageStatsHelper {

    fun hasUsageAccessPermission(context: Context): Boolean {
        return runCatching {
            val appOps = context.getSystemService(Context.APP_OPS_SERVICE) as AppOpsManager
            val mode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                appOps.unsafeCheckOpNoThrow(
                    AppOpsManager.OPSTR_GET_USAGE_STATS,
                    Process.myUid(),
                    context.packageName,
                )
            } else {
                @Suppress("DEPRECATION")
                appOps.checkOpNoThrow(
                    AppOpsManager.OPSTR_GET_USAGE_STATS,
                    Process.myUid(),
                    context.packageName,
                )
            }
            mode == AppOpsManager.MODE_ALLOWED
        }.getOrDefault(false)
    }

    fun openUsageAccessSettings(context: Context) {
        val intent = Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
    }

    suspend fun loadUsageInsights(
        context: Context,
        isWeekly: Boolean,
    ): UsageInsightsSnapshot = withContext(Dispatchers.IO) {
        if (!hasUsageAccessPermission(context)) {
            return@withContext UsageInsightsSnapshot.fallbackPreview(isWeekly)
        }

        runCatching {
            val usm = context.getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager
            val pm = context.packageManager
            val now = System.currentTimeMillis()
            val startMs = Calendar.getInstance().apply {
                timeInMillis = now
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
                if (isWeekly) add(Calendar.DAY_OF_YEAR, -6)
            }.timeInMillis

            val stats = usm.queryUsageStats(
                if (isWeekly) UsageStatsManager.INTERVAL_WEEKLY else UsageStatsManager.INTERVAL_DAILY,
                startMs,
                now,
            ).orEmpty()

            val aggregatedByPkg = mutableMapOf<String, Long>()
            for (s in stats) {
                val fg = s.totalTimeInForeground
                if (fg > 60_000L && s.packageName != context.packageName) {
                    aggregatedByPkg[s.packageName] = (aggregatedByPkg[s.packageName] ?: 0L) + fg
                }
            }

            // Count foreground pickups and short (< 2 min) compulsive sessions
            val events = usm.queryEvents(startMs, now)
            val event = UsageEvents.Event()
            val resumeTimestamps = mutableMapOf<String, Long>()
            var totalPickups = 0
            var shortPickups = 0

            while (events.hasNextEvent()) {
                events.getNextEvent(event)
                val pkg = event.packageName ?: continue
                if (pkg == context.packageName) continue
                when (event.eventType) {
                    UsageEvents.Event.ACTIVITY_RESUMED -> {
                        resumeTimestamps[pkg] = event.timeStamp
                        totalPickups += 1
                    }
                    UsageEvents.Event.ACTIVITY_PAUSED -> {
                        val resumedAt = resumeTimestamps.remove(pkg)
                        if (resumedAt != null) {
                            val sessionMs = event.timeStamp - resumedAt
                            if (sessionMs in 2_000L..120_000L) {
                                shortPickups += 1
                            }
                        }
                    }
                }
            }

            val totalMs = aggregatedByPkg.values.sum()
            val entries = aggregatedByPkg.entries
                .sortedByDescending { it.value }
                .take(8)
                .map { (pkg, fgMs) ->
                    val label = resolveAppLabel(pm, pkg)
                    val icon = resolveAppIconBitmap(pm, pkg)
                    AppUsageEntry(
                        packageName = pkg,
                        appLabel = label,
                        durationMinutes = (fgMs / 60_000L).toInt().coerceAtLeast(1),
                        icon = icon,
                    )
                }

            UsageInsightsSnapshot(
                isPermissionGranted = true,
                totalScreenTimeMinutes = (totalMs / 60_000L).toInt(),
                totalPickups = totalPickups,
                shortCompulsivePickups = shortPickups,
                perAppUsage = entries.ifEmpty { UsageInsightsSnapshot.fallbackPreview(isWeekly).perAppUsage },
            )
        }.getOrElse {
            UsageInsightsSnapshot.fallbackPreview(isWeekly)
        }
    }

    fun resolveKnownAppIcon(context: Context, appName: String): ImageBitmap? {
        val pkg = when (appName.trim().lowercase()) {
            "youtube" -> "com.google.android.youtube"
            "instagram" -> "com.instagram.android"
            "tiktok" -> "com.zhiliaoapp.musically"
            "reddit" -> "com.reddit.frontpage"
            "x / twitter", "twitter", "x" -> "com.twitter.android"
            else -> return null
        }
        return resolveAppIconBitmap(context.packageManager, pkg)
    }

    private fun resolveAppLabel(pm: PackageManager, packageName: String): String = runCatching {
        val info = pm.getApplicationInfo(packageName, 0)
        pm.getApplicationLabel(info).toString()
    }.getOrDefault(packageName.substringAfterLast('.').replaceFirstChar { it.uppercase() })

    private fun resolveAppIconBitmap(pm: PackageManager, packageName: String): ImageBitmap? = runCatching {
        val drawable = pm.getApplicationIcon(packageName)
        drawableToImageBitmap(drawable)
    }.getOrNull()

    private fun drawableToImageBitmap(drawable: Drawable): ImageBitmap {
        val size = 96
        val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        drawable.setBounds(0, 0, canvas.width, canvas.height)
        drawable.draw(canvas)
        return bitmap.asImageBitmap()
    }
}
