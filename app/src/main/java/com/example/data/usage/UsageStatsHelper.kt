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
import android.view.inputmethod.InputMethodManager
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
            val excludedPackages = resolveExcludedSystemPackages(context, pm)

            val now = System.currentTimeMillis()
            val startMs = Calendar.getInstance().apply {
                timeInMillis = now
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
                if (isWeekly) add(Calendar.DAY_OF_YEAR, -6)
            }.timeInMillis

            // 1. Aggregate foreground duration from UsageStatsManager buckets
            val bucketDurationsMs = mutableMapOf<String, Long>()
            val aggregatedStats = runCatching { usm.queryAndAggregateUsageStats(startMs, now) }
                .getOrDefault(emptyMap())
            for ((pkg, usageStats) in aggregatedStats) {
                if (pkg in excludedPackages) continue
                val fg = usageStats.totalTimeInForeground
                if (fg > 0L) {
                    bucketDurationsMs[pkg] = (bucketDurationsMs[pkg] ?: 0L) + fg
                }
            }

            // 2. Inspect UsageEvents for ACTIVITY_RESUMED / KEYGUARD_HIDDEN pickup counts and exact session durations
            val events = usm.queryEvents(startMs, now)
            val event = UsageEvents.Event()
            val resumeTimestamps = mutableMapOf<String, Long>()
            val eventDurationsMs = mutableMapOf<String, Long>()
            var pickupEventsCount = 0
            var shortPickups = 0

            while (events.hasNextEvent()) {
                events.getNextEvent(event)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P &&
                    event.eventType == UsageEvents.Event.KEYGUARD_HIDDEN
                ) {
                    pickupEventsCount += 1
                    continue
                }

                val pkg = event.packageName ?: continue
                if (pkg in excludedPackages) continue

                when (event.eventType) {
                    UsageEvents.Event.ACTIVITY_RESUMED -> {
                        resumeTimestamps[pkg] = event.timeStamp
                        pickupEventsCount += 1
                    }

                    UsageEvents.Event.ACTIVITY_PAUSED,
                    UsageEvents.Event.ACTIVITY_STOPPED,
                    -> {
                        val resumedAt = resumeTimestamps.remove(pkg)
                        if (resumedAt != null) {
                            val sessionMs = (event.timeStamp - resumedAt).coerceIn(0L, 4 * 60 * 60 * 1000L)
                            if (sessionMs > 0L) {
                                eventDurationsMs[pkg] = (eventDurationsMs[pkg] ?: 0L) + sessionMs
                            }
                            if (sessionMs in 2_000L..120_000L) {
                                shortPickups += 1
                            }
                        }
                    }
                }
            }

            val resolvedDurationsMs = if (eventDurationsMs.values.sum() > 0L) {
                eventDurationsMs
            } else {
                bucketDurationsMs
            }

            val totalMs = resolvedDurationsMs.values.sum()
            val entries = resolvedDurationsMs.entries
                .filter { it.value >= 30_000L }
                .sortedByDescending { it.value }
                .take(8)
                .map { (pkg, fgMs) ->
                    AppUsageEntry(
                        packageName = pkg,
                        appLabel = resolveAppLabel(pm, pkg),
                        durationMinutes = (fgMs / 60_000L).toInt().coerceAtLeast(1),
                        icon = resolveAppIconBitmap(pm, pkg),
                    )
                }

            UsageInsightsSnapshot(
                isPermissionGranted = true,
                totalScreenTimeMinutes = (totalMs / 60_000L).toInt(),
                totalPickups = pickupEventsCount,
                shortCompulsivePickups = shortPickups,
                perAppUsage = entries,
            )
        }.getOrElse {
            UsageInsightsSnapshot.fallbackPreview(isWeekly)
        }
    }

    private fun resolveExcludedSystemPackages(context: Context, pm: PackageManager): Set<String> {
        val excluded = mutableSetOf(
            context.packageName,
            "android",
            "com.android.systemui",
            "com.android.launcher",
            "com.android.launcher3",
            "com.google.android.apps.nexuslauncher",
            "com.sec.android.app.launcher",
            "com.miui.home",
            "com.oppo.launcher",
            "com.oneplus.launcher",
            "com.android.permissioncontroller",
            "com.google.android.permissioncontroller",
        )

        val homeIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
        runCatching {
            pm.resolveActivity(homeIntent, PackageManager.MATCH_DEFAULT_ONLY)
                ?.activityInfo?.packageName
                ?.let { excluded += it }
        }
        runCatching {
            pm.queryIntentActivities(homeIntent, 0).forEach { resolveInfo ->
                resolveInfo.activityInfo?.packageName?.let { excluded += it }
            }
        }
        runCatching {
            val imm = context.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
            imm?.inputMethodList?.forEach { imi ->
                imi.packageName?.let { excluded += it }
            }
        }
        return excluded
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
