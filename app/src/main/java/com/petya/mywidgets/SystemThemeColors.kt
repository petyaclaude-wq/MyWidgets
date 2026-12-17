package com.petya.mywidgets

import android.app.WallpaperManager
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.drawable.Drawable
import android.os.Build

/**
 * Reads Android's dynamic color palette for the app icon and its widgets.
 * Older or customized Android builds fall back to wallpaper-derived colors.
 */
object SystemThemeColors {

    private fun wallpaperAccent(ctx: Context): Int? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O_MR1) return null
        return try {
            WallpaperManager.getInstance(ctx)
                .getWallpaperColors(WallpaperManager.FLAG_SYSTEM)
                ?.primaryColor?.toArgb()
        } catch (_: Exception) {
            null
        }
    }

    fun accent(ctx: Context, fallback: Int): Int {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            try {
                return ctx.getColor(android.R.color.system_accent1_500)
            } catch (_: Exception) {
            }
        }
        return wallpaperAccent(ctx) ?: fallback
    }

    /**
     * Applies one system-derived light/dark scheme across all default widget
     * templates. The original template only decides whether its surface is light
     * or dark; custom colors are applied later by LibRender and take precedence.
     */
    fun theme(ctx: Context, fallback: Theme): Theme {
        val dark = (
            0.2126f * Color.red(fallback.bg) +
            0.7152f * Color.green(fallback.bg) +
            0.0722f * Color.blue(fallback.bg)
        ) / 255f < 0.48f

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            try {
                val bgId = if (dark) android.R.color.system_neutral1_900
                    else android.R.color.system_neutral1_50
                val fgId = if (dark) android.R.color.system_neutral1_100
                    else android.R.color.system_neutral1_900
                val accentId = if (dark) android.R.color.system_accent1_200
                    else android.R.color.system_accent1_600
                return Theme(ctx.getColor(bgId), ctx.getColor(fgId), ctx.getColor(accentId))
            } catch (_: Exception) {
            }
        }

        val seed = wallpaperAccent(ctx)
        if (seed != null) {
            val hsv = FloatArray(3)
            Color.colorToHSV(seed, hsv)
            val bg = Color.HSVToColor(
                floatArrayOf(hsv[0], hsv[1] * 0.14f, if (dark) 0.17f else 0.97f)
            )
            val fg = if (dark) 0xFFF8FAFC.toInt() else 0xFF1F2937.toInt()
            return Theme(bg, fg, seed)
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
