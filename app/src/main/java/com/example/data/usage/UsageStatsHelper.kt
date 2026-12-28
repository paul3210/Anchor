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
import com.example.data.apps.InstalledAppsHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Calendar

data class AppUsageEntry(
    val packageName: String,
    val appLabel: String,
    val durationMinutes: Int,
    val icon: ImageBitmap?,
)

data class DailyUsageBucket(
    val dayLabel: String,
    val dateKey: String,
    val screenTimeMinutes: Int,
)

data class UsageInsightsSnapshot(
    val isPermissionGranted: Boolean,
    val totalScreenTimeMinutes: Int,
    val totalPickups: Int,
    val shortCompulsivePickups: Int,
    val perAppUsage: List<AppUsageEntry>,
    val topAppsToday: List<AppUsageEntry> = emptyList(),
    val dailyBuckets: List<DailyUsageBucket> = emptyList(),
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
        private val dayLabels = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")

        fun currentWeekDays(nowMs: Long = System.currentTimeMillis()): List<Pair<String, String>> {
            val cal = Calendar.getInstance().apply {
                timeInMillis = nowMs
                firstDayOfWeek = Calendar.MONDAY
                set(Calendar.DAY_OF_WEEK, Calendar.MONDAY)
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            return (0..6).map { idx ->
                val key = formatDateKey(cal)
                val label = dayLabels[idx]
                cal.add(Calendar.DAY_OF_YEAR, 1)
                label to key
            }
        }

        fun formatDateKey(cal: Calendar): String = "%04d-%02d-%02d".format(
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH) + 1,
            cal.get(Calendar.DAY_OF_MONTH),
        )

        fun dateKeyForTimestamp(timestampMs: Long): String {
            val cal = Calendar.getInstance().apply { timeInMillis = timestampMs }
            return formatDateKey(cal)
        }

        fun fallbackPreview(isWeekly: Boolean): UsageInsightsSnapshot {
            val multiplier = if (isWeekly) 6 else 1
            val weekDays = currentWeekDays()
            val sampleScreenMinutes = listOf(112, 94, 128, 86, 104, 62, 56)
            val sampleTopToday = listOf(
                AppUsageEntry("com.google.android.youtube", "YouTube", 36, null),
                AppUsageEntry("com.zhiliaoapp.musically", "TikTok", 29, null),
                AppUsageEntry("com.instagram.android", "Instagram", 24, null),
            )
            return UsageInsightsSnapshot(
                isPermissionGranted = false,
                totalScreenTimeMinutes = if (isWeekly) sampleScreenMinutes.sum() else 98,
                totalPickups = if (isWeekly) 194 else 31,
                shortCompulsivePickups = if (isWeekly) 78 else 12,
                perAppUsage = sampleTopToday.map { it.copy(durationMinutes = it.durationMinutes * multiplier) },
                topAppsToday = sampleTopToday,
                dailyBuckets = weekDays.mapIndexed { idx, (label, key) ->
                    DailyUsageBucket(
                        dayLabel = label,
                        dateKey = key,
                        screenTimeMinutes = sampleScreenMinutes.getOrElse(idx) { 80 },
                    )
                },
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

    fun getTodayUsageMinutesForPackage(context: Context, packageName: String): Int {
        if (packageName.isBlank() || !hasUsageAccessPermission(context)) return 0
        return runCatching {
            val usm = context.getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager
            val now = System.currentTimeMillis()
            val startOfToday = Calendar.getInstance().apply {
                timeInMillis = now
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }.timeInMillis

            val events = usm.queryEvents(startOfToday, now)
            val event = UsageEvents.Event()
            var resumedAt = 0L
            var totalMs = 0L
            while (events.hasNextEvent()) {
                events.getNextEvent(event)
                if (event.packageName != packageName) continue
                when (event.eventType) {
                    UsageEvents.Event.ACTIVITY_RESUMED -> {
                        resumedAt = event.timeStamp
                    }
                    UsageEvents.Event.ACTIVITY_PAUSED,
                    UsageEvents.Event.ACTIVITY_STOPPED,
                    -> {
                        if (resumedAt > 0L) {
                            totalMs += (event.timeStamp - resumedAt).coerceIn(0L, 4 * 60 * 60 * 1000L)
                            resumedAt = 0L
                        }
                    }
                }
            }
            if (totalMs <= 0L) {
                val stats = usm.queryAndAggregateUsageStats(startOfToday, now)[packageName]
                totalMs = stats?.totalTimeInForeground ?: 0L
            }
            (totalMs / 60_000L).toInt().coerceAtLeast(0)
        }.getOrDefault(0)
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
            val todayStartMs = Calendar.getInstance().apply {
                timeInMillis = now
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }.timeInMillis

            val mondayStartMs = Calendar.getInstance().apply {
                timeInMillis = now
                firstDayOfWeek = Calendar.MONDAY
                set(Calendar.DAY_OF_WEEK, Calendar.MONDAY)
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }.timeInMillis

            val periodStartMs = if (isWeekly) mondayStartMs else todayStartMs

            val periodStats = queryRangeStats(usm, pm, excludedPackages, periodStartMs, now)
            val todayStats = if (isWeekly) {
                queryRangeStats(usm, pm, excludedPackages, todayStartMs, now)
            } else {
                periodStats
            }

            val weekDays = UsageInsightsSnapshot.currentWeekDays(now)
            val dailyEventMs = mutableMapOf<String, Long>()
            if (isWeekly) {
                periodStats.dailyDurationsMs.forEach { (k, v) -> dailyEventMs[k] = v }
                if (dailyEventMs.values.sum() == 0L) {
                    val dailyBuckets = runCatching {
                        usm.queryUsageStats(UsageStatsManager.INTERVAL_DAILY, mondayStartMs, now)
                    }.getOrDefault(emptyList())
                    for (stat in dailyBuckets) {
                        val pkg = stat.packageName ?: continue
                        if (pkg in excludedPackages) continue
                        val fg = stat.totalTimeInForeground
                        if (fg > 0L) {
                            val key = UsageInsightsSnapshot.dateKeyForTimestamp(stat.lastTimeStamp)
                            dailyEventMs[key] = (dailyEventMs[key] ?: 0L) + fg
                        }
                    }
                }
            } else {
                val todayKey = UsageInsightsSnapshot.dateKeyForTimestamp(now)
                dailyEventMs[todayKey] = periodStats.totalMs
            }

            val dailyBuckets = weekDays.map { (dayLabel, dateKey) ->
                DailyUsageBucket(
                    dayLabel = dayLabel,
                    dateKey = dateKey,
                    screenTimeMinutes = ((dailyEventMs[dateKey] ?: 0L) / 60_000L).toInt().coerceAtLeast(0),
                )
            }

            UsageInsightsSnapshot(
                isPermissionGranted = true,
                totalScreenTimeMinutes = (periodStats.totalMs / 60_000L).toInt(),
                totalPickups = periodStats.pickupCount,
                shortCompulsivePickups = periodStats.shortPickups,
                perAppUsage = periodStats.topEntries,
                topAppsToday = todayStats.topEntries.take(5),
                dailyBuckets = dailyBuckets,
            )
        }.getOrElse {
            UsageInsightsSnapshot.fallbackPreview(isWeekly)
        }
    }

    private data class RangeQueryResult(
        val totalMs: Long,
        val pickupCount: Int,
        val shortPickups: Int,
        val topEntries: List<AppUsageEntry>,
        val dailyDurationsMs: Map<String, Long>,
    )

    private fun queryRangeStats(
        usm: UsageStatsManager,
        pm: PackageManager,
        excludedPackages: Set<String>,
        startMs: Long,
        endMs: Long,
    ): RangeQueryResult {
        val bucketDurationsMs = mutableMapOf<String, Long>()
        val aggregatedStats = runCatching { usm.queryAndAggregateUsageStats(startMs, endMs) }
            .getOrDefault(emptyMap())
        for ((pkg, usageStats) in aggregatedStats) {
            if (pkg in excludedPackages) continue
            val fg = usageStats.totalTimeInForeground
            if (fg > 0L) {
                bucketDurationsMs[pkg] = (bucketDurationsMs[pkg] ?: 0L) + fg
            }
        }

        val events = usm.queryEvents(startMs, endMs)
        val event = UsageEvents.Event()
        val resumeTimestamps = mutableMapOf<String, Long>()
        val eventDurationsMs = mutableMapOf<String, Long>()
        val dailyDurationsMs = mutableMapOf<String, Long>()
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
                            val dayKey = UsageInsightsSnapshot.dateKeyForTimestamp(event.timeStamp)
                            dailyDurationsMs[dayKey] = (dailyDurationsMs[dayKey] ?: 0L) + sessionMs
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

        return RangeQueryResult(
            totalMs = totalMs,
            pickupCount = pickupEventsCount,
            shortPickups = shortPickups,
            topEntries = entries,
            dailyDurationsMs = dailyDurationsMs,
        )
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

    fun getCachedKnownAppIcon(appName: String): ImageBitmap? {
        val pkg = InstalledAppsHelper.knownPackageForAppName(appName)
        if (pkg.isEmpty()) return null
        return InstalledAppsHelper.getCachedAppIcon(pkg, appName)
    }

    suspend fun resolveKnownAppIconAsync(context: Context, appName: String): ImageBitmap? {
        val pkg = InstalledAppsHelper.knownPackageForAppName(appName)
        if (pkg.isEmpty()) return null
        return InstalledAppsHelper.loadAppIconBitmapAsync(context, pkg, appName)
    }

    fun resolveKnownAppIcon(context: Context, appName: String): ImageBitmap? {
        val pkg = InstalledAppsHelper.knownPackageForAppName(appName)
        if (pkg.isEmpty()) return null
        return InstalledAppsHelper.loadAppIconBitmap(context, pkg, appName)
    }

    private fun resolveAppLabel(pm: PackageManager, packageName: String): String = runCatching {
        val info = pm.getApplicationInfo(packageName, 0)
        pm.getApplicationLabel(info).toString()
    }.getOrDefault(packageName.substringAfterLast('.').replaceFirstChar { it.uppercase() })

    private fun resolveAppIconBitmap(pm: PackageManager, packageName: String): ImageBitmap? {
        InstalledAppsHelper.getCachedAppIcon(packageName)?.let { return it }
        return runCatching {
            val drawable = pm.getApplicationIcon(packageName)
            drawableToImageBitmap(drawable).also {
                InstalledAppsHelper.putCachedAppIcon(packageName, it)
            }
        }.getOrNull()
    }

    private fun drawableToImageBitmap(drawable: Drawable): ImageBitmap {
        val size = 96
        val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        drawable.setBounds(0, 0, canvas.width, canvas.height)
        drawable.draw(canvas)
        return bitmap.asImageBitmap()
    }
}
