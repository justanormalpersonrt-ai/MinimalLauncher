package com.aether.launcher.system

import android.app.WallpaperManager
import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.os.Build
import android.util.LruCache
import androidx.core.content.ContextCompat

data class InstalledAppInfo(
    val packageName: String,
    val className: String,
    val label: String,
    val componentName: ComponentName
)

class AppRepository(private val context: Context) {

    private var iconCache = LruCache<String, Bitmap>(128)
    private var maxCacheEntries = 128

    fun configureCacheSize(maxEntries: Int) {
        val safeSize = maxEntries.coerceIn(32, 360)
        if (safeSize != maxCacheEntries) {
            maxCacheEntries = safeSize
            val old = iconCache
            iconCache = LruCache(safeSize)
            old.snapshot().forEach { (k, v) ->
                if (iconCache.size() < safeSize && !v.isRecycled) {
                    iconCache.put(k, v)
                }
            }
        }
    }

    fun clearCache() {
        iconCache.evictAll()
    }

    fun queryInstalledApps(): List<InstalledAppInfo> {
        return try {
            val pm = context.packageManager
            val mainIntent = Intent(Intent.ACTION_MAIN, null).apply {
                addCategory(Intent.CATEGORY_LAUNCHER)
            }
            val resolveInfos = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.queryIntentActivities(mainIntent, PackageManager.ResolveInfoFlags.of(0L))
            } else {
                @Suppress("DEPRECATION")
                pm.queryIntentActivities(mainIntent, 0)
            }

            val myPkg = context.packageName
            resolveInfos
                .filter { it.activityInfo != null && it.activityInfo.packageName != myPkg }
                .mapNotNull { info ->
                    val pkg = info.activityInfo.packageName
                    val cls = info.activityInfo.name
                    val label = info.loadLabel(pm)?.toString()?.trim().orEmpty().ifEmpty { pkg }
                    InstalledAppInfo(
                        packageName = pkg,
                        className = cls,
                        label = label,
                        componentName = ComponentName(pkg, cls)
                    )
                }
                .distinctBy { "${it.packageName}/${it.className}" }
                .sortedBy { it.label.lowercase() }
        } catch (_: Throwable) {
            emptyList()
        }
    }

    fun getAppIconBitmap(packageName: String, className: String? = null, targetPx: Int = 128): Bitmap? {
        val safeTarget = targetPx.coerceIn(48, 192)
        val key = "$packageName:${className ?: ""}:$safeTarget"
        iconCache.get(key)?.let { cached ->
            if (!cached.isRecycled) return cached
        }

        return try {
            val drawable: Drawable = if (!className.isNullOrBlank()) {
                try {
                    context.packageManager.getActivityIcon(ComponentName(packageName, className))
                } catch (_: Throwable) {
                    context.packageManager.getApplicationIcon(packageName)
                }
            } else {
                context.packageManager.getApplicationIcon(packageName)
            }

            val bmp = drawableToBitmap(drawable, safeTarget)
            if (bmp != null && !bmp.isRecycled) {
                iconCache.put(key, bmp)
            }
            bmp
        } catch (_: Throwable) {
            try {
                ContextCompat.getDrawable(context, android.R.drawable.sym_def_app_icon)?.let {
                    val bmp = drawableToBitmap(it, safeTarget)
                    if (bmp != null && !bmp.isRecycled) {
                        iconCache.put(key, bmp)
                    }
                    bmp
                }
            } catch (_: Throwable) {
                null
            }
        }
    }

    fun getSystemWallpaperBitmap(): Bitmap? {
        return try {
            val wm = WallpaperManager.getInstance(context)
            val drawable = wm.drawable ?: return null
            drawableToBitmap(drawable, 480)
        } catch (_: SecurityException) {
            null
        } catch (_: OutOfMemoryError) {
            clearCache()
            null
        } catch (_: Throwable) {
            null
        }
    }

    fun getWidgetProviders(): List<AppWidgetProviderInfo> {
        return try {
            val mgr = AppWidgetManager.getInstance(context)
            mgr.installedProviders
        } catch (_: Throwable) {
            emptyList()
        }
    }

    fun createWidgetHost(hostId: Int = 1024): AppWidgetHost {
        return AppWidgetHost(context, hostId)
    }

    fun buildLaunchIntent(packageName: String, className: String?): Intent? {
        return try {
            if (!className.isNullOrBlank()) {
                Intent(Intent.ACTION_MAIN).apply {
                    addCategory(Intent.CATEGORY_LAUNCHER)
                    component = ComponentName(packageName, className)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            } else {
                context.packageManager.getLaunchIntentForPackage(packageName)?.apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            }
        } catch (_: Throwable) {
            null
        }
    }

    private fun drawableToBitmap(drawable: Drawable, maxDim: Int): Bitmap? {
        return try {
            val safeMax = maxDim.coerceIn(32, 720)
            if (drawable is BitmapDrawable) {
                val src = drawable.bitmap ?: return null
                if (src.isRecycled) return null
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && src.config == Bitmap.Config.HARDWARE) {
                    val softwareCopy = src.copy(Bitmap.Config.ARGB_8888, false) ?: return null
                    return scaleBitmapIfNeeded(softwareCopy, safeMax)
                }
                return scaleBitmapIfNeeded(src, safeMax)
            }
            val intrinsicW = drawable.intrinsicWidth.takeIf { it in 1..2048 } ?: safeMax
            val intrinsicH = drawable.intrinsicHeight.takeIf { it in 1..2048 } ?: safeMax
            val ratio = intrinsicW.toFloat() / intrinsicH.toFloat().coerceAtLeast(1f)
            val w = if (ratio >= 1f) safeMax else (safeMax * ratio).toInt().coerceIn(1, safeMax)
            val h = if (ratio >= 1f) (safeMax / ratio).toInt().coerceIn(1, safeMax) else safeMax
            val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)
            drawable.setBounds(0, 0, canvas.width, canvas.height)
            drawable.draw(canvas)
            bitmap
        } catch (_: OutOfMemoryError) {
            clearCache()
            null
        } catch (_: Throwable) {
            null
        }
    }

    private fun scaleBitmapIfNeeded(src: Bitmap, maxDim: Int): Bitmap {
        val scale = minOf(
            maxDim.toFloat() / src.width.coerceAtLeast(1),
            maxDim.toFloat() / src.height.coerceAtLeast(1),
            1f
        )
        val w = (src.width * scale).toInt().coerceAtLeast(1)
        val h = (src.height * scale).toInt().coerceAtLeast(1)
        return if (w == src.width && h == src.height) {
            src
        } else {
            Bitmap.createScaledBitmap(src, w, h, true)
        }
    }
}
