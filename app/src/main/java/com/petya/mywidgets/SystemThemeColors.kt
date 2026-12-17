package com.petya.mywidgets

import android.app.WallpaperManager
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.drawable.Drawable
import android.os.Build

/**
 * Reads the accent selected by the device's dynamic color system.
 * Keeps the widget's own palette as a fallback on older or customized Android builds.
 */
object SystemThemeColors {

    fun accent(ctx: Context, fallback: Int): Int {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            try {
                return ctx.getColor(android.R.color.system_accent1_500)
            } catch (_: Exception) {
            }
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            try {
                val colors = WallpaperManager.getInstance(ctx)
                    .getWallpaperColors(WallpaperManager.FLAG_SYSTEM)
                val wallpaperColor = colors?.primaryColor?.toArgb()
                if (wallpaperColor != null) return wallpaperColor
            } catch (_: Exception) {
            }
        }
        return fallback
    }

    /**
     * Uses an app's supplied monochrome adaptive-icon layer when one exists.
     * Apps without such a layer keep their original icon instead of being flattened.
     */
    fun appIcon(ctx: Context, packageName: String): Drawable? {
        val original = try {
            ctx.packageManager.getApplicationIcon(packageName)
        } catch (_: Exception) {
            return null
        }

        val monochrome = if (
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            original is AdaptiveIconDrawable
        ) {
            original.monochrome
        } else {
            null
        }

        return monochrome?.mutate()?.apply {
            setTint(accent(ctx, Color.WHITE))
        } ?: original
    }

    fun appIconBitmap(ctx: Context, packageName: String, size: Int): Bitmap? =
        appIcon(ctx, packageName)?.toFitBitmap(size)
}
