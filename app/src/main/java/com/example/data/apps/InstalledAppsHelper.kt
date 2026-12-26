package com.example.data.apps

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.Drawable
import android.os.Build
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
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
                val icon = runCatching { drawableToBitmap(ri.loadIcon(pm)) }.getOrNull()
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
                ordered.add(match ?: def)
            }

            ordered.addAll(installedMap.values.sortedBy { it.appLabel.lowercase() })
            ordered
        }.getOrElse { defaultEntries }
    }

    private fun drawableToBitmap(drawable: Drawable): ImageBitmap {
        val size = 84
        val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        drawable.setBounds(0, 0, canvas.width, canvas.height)
        drawable.draw(canvas)
        return bitmap.asImageBitmap()
    }
}
