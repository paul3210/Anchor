package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.apps.InstalledAppsHelper
import com.example.ui.theme.AnchorTheme

/**
 * Leaf composable that displays an installed app icon using the shared in-memory LruCache
 * and loads uncached icons asynchronously on Dispatchers.IO so scrolling never blocks the UI thread.
 */
@Composable
fun CachedAppIcon(
    packageName: String,
    appName: String,
    size: Dp,
    cornerRadius: Dp,
    preloadedIcon: ImageBitmap? = null,
    fallbackContainerColor: Color = MaterialTheme.colorScheme.primaryContainer,
    fallbackTextColor: Color = MaterialTheme.colorScheme.primary,
    fallbackTextStyle: TextStyle = MaterialTheme.typography.titleMedium,
    showFallbackBorder: Boolean = true,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var bitmap by remember(packageName, appName, preloadedIcon) {
        mutableStateOf(
            preloadedIcon ?: InstalledAppsHelper.getCachedAppIcon(packageName, appName),
        )
    }

    LaunchedEffect(packageName, appName, preloadedIcon) {
        if (bitmap == null && (packageName.isNotBlank() || appName.isNotBlank())) {
            bitmap = InstalledAppsHelper.loadAppIconBitmapAsync(
                context = context,
                packageName = packageName,
                appName = appName,
            )
        }
    }

    val shape = RoundedCornerShape(cornerRadius)
    val resolvedBitmap = bitmap
    if (resolvedBitmap != null) {
        Image(
            bitmap = resolvedBitmap,
            contentDescription = "$appName icon",
            modifier = modifier
                .size(size)
                .clip(shape),
        )
    } else {
        Box(
            modifier = modifier
                .size(size)
                .clip(shape)
                .background(fallbackContainerColor)
                .then(
                    if (showFallbackBorder) {
                        Modifier.border(
                            BorderStroke(1.dp, AnchorTheme.extendedColors.hairlineBorder),
                            shape,
                        )
                    } else {
                        Modifier
                    },
                ),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = appName.take(1).uppercase(),
                style = fallbackTextStyle,
                color = fallbackTextColor,
            )
        }
    }
}
