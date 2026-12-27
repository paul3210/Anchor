package com.example.data.apps

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.drawable.Drawable
import android.os.Build
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.graphics.drawable.toBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class LaunchableAppInfo(
    val packageName: String,
    val appLabel: String,
    val icon: ImageBitmap?,
)

object InstalledAppsHelper {

    val defaultEntries: List<LaunchableAppInfo> = listOf(
        LaunchableAppInfo("com.google.android.youtube", "YouTube", null),
        LaunchableAppInfo("com.instagram.android", "Instagram", null),
        LaunchableAppInfo("com.zhiliaoapp.musically", "TikTok", null),
    )

    fun loadAppIconBitmap(
        context: Context,
        packageName: String,
        appName: String = "",
    ): ImageBitmap? {
        val candidates = buildList {
            val cleanPkg = packageName.trim()
            if (cleanPkg.isNotEmpty()) add(cleanPkg)
            val knownPkg = knownPackageForAppName(appName)
            if (knownPkg.isNotEmpty() && knownPkg != cleanPkg) add(knownPkg)
            if (cleanPkg.equals("com.zhiliaoapp.musically", ignoreCase = true) ||
                appName.equals("TikTok", ignoreCase = true)
            ) {
                add("com.ss.android.ugc.trill")
            }
            if (cleanPkg.equals("com.twitter.android", ignoreCase = true) ||
                appName.contains("twitter", ignoreCase = true)
            ) {
                add("com.x.android")
            }
        }
        val pm = context.packageManager
        for (pkg in candidates) {
            val icon = runCatching {
                drawableToImageBitmap(pm.getApplicationIcon(pkg))
            }.getOrNull()
            if (icon != null) return icon
        }
        return null
    }

    private fun knownPackageForAppName(appName: String): String = when (appName.trim().lowercase()) {
        "youtube" -> "com.google.android.youtube"
        "instagram" -> "com.instagram.android"
        "tiktok" -> "com.zhiliaoapp.musically"
        "reddit" -> "com.reddit.frontpage"
        "x / twitter", "twitter", "x" -> "com.twitter.android"
        "facebook" -> "com.facebook.katana"
        "snapchat" -> "com.snapchat.android"
        "threads" -> "com.instagram.barcelona"
        else -> ""
    }

    /**
     * Queries PackageManager for real launchable user apps (with icons and package names),
     * always ensuring YouTube, Instagram, and TikTok remain available as defaults.
     */
    suspend fun loadLaunchableApps(context: Context): List<LaunchableAppInfo> = withContext(Dispatchers.IO) {
        runCatching {
            val pm = context.packageManager
            val intent = Intent(Intent.ACTION_MAIN, null).apply {
                addCategory(Intent.CATEGORY_LAUNCHER)
            }
            val resolved = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.queryIntentActivities(intent, PackageManager.ResolveInfoFlags.of(0))
            } else {
                @Suppress("DEPRECATION")
                pm.queryIntentActivities(intent, 0)
            }

            val selfPkg = context.packageName
            val installedMap = linkedMapOf<String, LaunchableAppInfo>()

            for (ri in resolved) {
                val pkg = ri.activityInfo?.packageName ?: continue
                if (pkg == selfPkg) continue
                if (installedMap.containsKey(pkg)) continue
                val label = ri.loadLabel(pm)?.toString()?.takeIf { it.isNotBlank() } ?: continue
                val icon = runCatching {
                    val drawable = runCatching { pm.getApplicationIcon(pkg) }
                        .getOrElse { ri.loadIcon(pm) }
                    drawableToImageBitmap(drawable)
                }.getOrNull()
                installedMap[pkg] = LaunchableAppInfo(
                    packageName = pkg,
                    appLabel = label,
                    icon = icon,
                )
            }

            // Ensure default YouTube, Instagram, TikTok entries always exist at the top
            val ordered = mutableListOf<LaunchableAppInfo>()
            for (def in defaultEntries) {
                val match = installedMap.remove(def.packageName)
                    ?: installedMap.entries.firstOrNull {
                        it.value.appLabel.equals(def.appLabel, ignoreCase = true)
                    }?.let { installedMap.remove(it.key) }
                if (match != null) {
                    ordered.add(match)
                } else {
                    val directIcon = loadAppIconBitmap(context, def.packageName, def.appLabel)
                    ordered.add(def.copy(icon = directIcon))
                }
            }

            ordered.addAll(installedMap.values.sortedBy { it.appLabel.lowercase() })
            ordered
        }.getOrElse {
            defaultEntries.map { def ->
                def.copy(icon = loadAppIconBitmap(context, def.packageName, def.appLabel))
            }
        }
    }

    private fun drawableToImageBitmap(drawable: Drawable): ImageBitmap {
        return if (drawable.intrinsicWidth > 0 && drawable.intrinsicHeight > 0) {
            drawable.toBitmap(config = Bitmap.Config.ARGB_8888).asImageBitmap()
        } else {
            drawable.toBitmap(width = 96, height = 96, config = Bitmap.Config.ARGB_8888).asImageBitmap()
        }
    }
}
