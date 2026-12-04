package zed.rainxch.core.presentation.components

import android.content.pm.PackageManager
import android.graphics.drawable.Drawable
import android.os.Build
import android.util.Log
import androidx.compose.foundation.Image
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.core.graphics.drawable.toBitmap

private const val TAG = "InstalledAppIcon"
private const val MAX_ICON_PX = 512

@Composable
actual fun InstalledAppIcon(
    packageName: String,
    appName: String,
    modifier: Modifier,
    apkFilePath: String?,
    avatarFallbackUrl: String?,
) {
    val packageManager = LocalContext.current.packageManager
    val iconBitmap =
        remember(packageName, apkFilePath, packageManager) {
            resolveInstalledIcon(packageManager, packageName)
                ?: apkFilePath?.let { resolveApkIcon(packageManager, it) }
        }

    if (iconBitmap != null) {
        Image(
            bitmap = iconBitmap,
            contentDescription = appName,
            modifier = modifier,
        )
    } else {
        FallbackAppIcon(appName = appName, avatarFallbackUrl = avatarFallbackUrl, modifier = modifier)
    }
}

internal fun resolveInstalledIcon(
    packageManager: PackageManager,
    packageName: String,
): ImageBitmap? =
    try {
        packageManager
            .getApplicationIcon(packageName)
            .toIconBitmap()
    } catch (t: Throwable) {
        Log.w(TAG, "failed to load installed icon for $packageName", t)
        null
    }

private fun resolveApkIcon(
    packageManager: PackageManager,
    apkFilePath: String,
): ImageBitmap? =
    try {
        val info = getPackageArchiveInfoCompat(packageManager, apkFilePath)
        val appInfo = info?.applicationInfo ?: return null
        appInfo.sourceDir = apkFilePath
        appInfo.publicSourceDir = apkFilePath
        appInfo
            .loadIcon(packageManager)
            ?.toIconBitmap()
    } catch (t: Throwable) {
        Log.w(TAG, "failed to load icon from APK at $apkFilePath", t)
        null
    }

// Some apps ship huge launcher icons, and drawing a bitmap over about 100 MB crashes the Canvas.
private fun Drawable.toIconBitmap(): ImageBitmap =
    toBitmap(
        width = intrinsicWidth.coerceAtMost(MAX_ICON_PX),
        height = intrinsicHeight.coerceAtMost(MAX_ICON_PX),
    ).asImageBitmap()

private fun getPackageArchiveInfoCompat(
    packageManager: PackageManager,
    apkFilePath: String,
) = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
    packageManager.getPackageArchiveInfo(
        apkFilePath,
        PackageManager.PackageInfoFlags.of(0L),
    )
} else {
    @Suppress("DEPRECATION")
    packageManager.getPackageArchiveInfo(apkFilePath, 0)
}
