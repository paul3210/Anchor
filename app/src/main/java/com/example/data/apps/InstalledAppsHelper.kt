package com.example.data.apps

import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.drawable.Drawable
import android.os.Build
import android.util.LruCache
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.graphics.drawable.toBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

enum class GatewayQuickPreset(val label: String) {
    SOCIAL_MEDIA("Social Media"),
    SHORT_VIDEO("Short Video"),
    GAMES("Games"),
}

data class LaunchableAppInfo(
    val packageName: String,
    val appLabel: String,
    val icon: ImageBitmap?,
    val isGame: Boolean = false,
)

object InstalledAppsHelper {

    private const val MAX_ICON_CACHE_ENTRIES = 64
    private const val MAX_ICON_BITMAP_PX = 128
    private val iconCache = LruCache<String, ImageBitmap>(MAX_ICON_CACHE_ENTRIES)

    val defaultEntries: List<LaunchableAppInfo> = listOf(
        LaunchableAppInfo("com.google.android.youtube", "YouTube", null),
        LaunchableAppInfo("com.instagram.android", "Instagram", null),
        LaunchableAppInfo("com.zhiliaoapp.musically", "TikTok", null),
    )

    private val socialMediaTokens = listOf(
        "instagram", "facebook", "katana", "orca", "twitter", "com.x.android",
        "reddit", "snapchat", "threads", "barcelona", "discord", "pinterest",
        "tumblr", "bsky", "mastodon", "linkedin", "whatsapp", "telegram",
    )

    private val shortVideoTokens = listOf(
        "youtube", "musically", "tiktok", "trill", "twitch", "netflix",
        "vimeo", "bilibili", "snackvideo", "likee", "reels", "shorts",
    )

    private val gameTokens = listOf(
        "game", "playgames", "roblox", "supercell", "clash", "brawlstars",
        "minecraft", "pubg", "genshin", "candycrush", "king.", "mojang",
        "niantic", "pokemon", "chess", "solitaire", "sudoku", "zynga",
        "ea.gp", "gameloft", "rovio", "miniclip", "fortnite",
    )

    fun matchesPreset(app: LaunchableAppInfo, preset: GatewayQuickPreset): Boolean {
        val pkg = app.packageName.lowercase()
        val label = app.appLabel.lowercase()
        return when (preset) {
            GatewayQuickPreset.SOCIAL_MEDIA -> socialMediaTokens.any { token ->
                pkg.contains(token) || label.contains(token)
            }
            GatewayQuickPreset.SHORT_VIDEO -> shortVideoTokens.any { token ->
                pkg.contains(token) || label.contains(token)
            }
            GatewayQuickPreset.GAMES -> app.isGame || gameTokens.any { token ->
                pkg.contains(token) || label.contains(token)
            }
        }
    }

    fun getCachedAppIcon(packageName: String, appName: String = ""): ImageBitmap? {
        for (pkg in candidatePackages(packageName, appName)) {
            val cached = synchronized(iconCache) { iconCache.get(pkg) }
            if (cached != null) return cached
        }
        return null
    }

    fun putCachedAppIcon(packageName: String, icon: ImageBitmap) {
        val cleanPkg = packageName.trim()
        if (cleanPkg.isEmpty()) return
        synchronized(iconCache) {
            iconCache.put(cleanPkg, icon)
        }
    }

    suspend fun loadAppIconBitmapAsync(
        context: Context,
        packageName: String,
        appName: String = "",
    ): ImageBitmap? {
        getCachedAppIcon(packageName, appName)?.let { return it }
        val appContext = context.applicationContext
        return withContext(Dispatchers.IO) {
            loadAppIconBitmap(appContext, packageName, appName)
        }
    }

    fun loadAppIconBitmap(
        context: Context,
        packageName: String,
        appName: String = "",
    ): ImageBitmap? {
        getCachedAppIcon(packageName, appName)?.let { return it }
        val pm = context.packageManager
        val candidates = candidatePackages(packageName, appName)
        for (pkg in candidates) {
            val icon = runCatching {
                drawableToImageBitmap(pm.getApplicationIcon(pkg))
            }.getOrNull()
            if (icon != null) {
                putCachedAppIcon(pkg, icon)
                val primaryKey = packageName.trim()
                if (primaryKey.isNotEmpty() && primaryKey != pkg) {
                    putCachedAppIcon(primaryKey, icon)
                }
                return icon
            }
        }
        return null
    }

    private fun candidatePackages(packageName: String, appName: String): List<String> = buildList {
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

    fun knownPackageForAppName(appName: String): String = when (appName.trim().lowercase()) {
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
                val appInfo = ri.activityInfo?.applicationInfo
                val isGameApp = isApplicationGame(appInfo)
                val icon = getCachedAppIcon(pkg, label) ?: runCatching {
                    val drawable = runCatching { pm.getApplicationIcon(pkg) }
                        .getOrElse { ri.loadIcon(pm) }
                    drawableToImageBitmap(drawable).also { putCachedAppIcon(pkg, it) }
                }.getOrNull()
                installedMap[pkg] = LaunchableAppInfo(
                    packageName = pkg,
                    appLabel = label,
                    icon = icon,
                    isGame = isGameApp,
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

    private fun isApplicationGame(appInfo: ApplicationInfo?): Boolean {
        if (appInfo == null) return false
        @Suppress("DEPRECATION")
        val legacyFlag = (appInfo.flags and ApplicationInfo.FLAG_IS_GAME) != 0
        val categoryGame = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            appInfo.category == ApplicationInfo.CATEGORY_GAME
        } else {
            false
        }
        return legacyFlag || categoryGame
    }

    internal fun drawableToImageBitmap(drawable: Drawable): ImageBitmap {
        val rawWidth = drawable.intrinsicWidth
        val rawHeight = drawable.intrinsicHeight
        return if (rawWidth > 0 && rawHeight > 0) {
            val scale = minOf(
                1f,
                MAX_ICON_BITMAP_PX.toFloat() / maxOf(rawWidth, rawHeight).toFloat(),
            )
            val width = (rawWidth * scale).toInt().coerceAtLeast(1)
            val height = (rawHeight * scale).toInt().coerceAtLeast(1)
            drawable.toBitmap(width = width, height = height, config = Bitmap.Config.ARGB_8888).asImageBitmap()
        } else {
            drawable.toBitmap(width = 96, height = 96, config = Bitmap.Config.ARGB_8888).asImageBitmap()
        }
    }
}
