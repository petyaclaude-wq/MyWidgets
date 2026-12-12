package com.petya.mywidgets

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.RenderEffect
import android.graphics.Shader
import android.os.Build
import android.view.View
import kotlin.math.max

/** Ровный цветной фон или выбранные пользователем обои. Декоративные круги не рисуются. */
class BackdropView(ctx: Context) : View(ctx) {
    private var bg = 0xFFFEFCE8.toInt()
    private var wallpaper: Bitmap? = null
    private val imagePaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    private val destination = RectF()

    fun setWallpaper(bitmap: Bitmap?) {
        wallpaper = bitmap
        invalidate()
    }

    fun set(base: Int, glass: Boolean, t: Float, blurDp: Float = 10f) {
        bg = base
        // Размытие применяется только к выбранной картинке, а не к цветным фигурам.
        if (Build.VERSION.SDK_INT >= 31) {
            val blurPx = blurDp.coerceIn(0f, 30f) * resources.displayMetrics.density
            setRenderEffect(
                if (glass && wallpaper != null && blurPx > 0f) {
                    RenderEffect.createBlurEffect(blurPx, blurPx, Shader.TileMode.MIRROR)
                } else {
                    null
                }
            )
        }
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        canvas.drawColor(bg)
        val image = wallpaper ?: return
        if (image.width <= 0 || image.height <= 0 || width <= 0 || height <= 0) return

        // Центрированное заполнение: обои занимают весь экран без пустых полос.
        val scale = max(width.toFloat() / image.width, height.toFloat() / image.height)
        val drawWidth = image.width * scale
        val drawHeight = image.height * scale
        val left = (width - drawWidth) / 2f
        val top = (height - drawHeight) / 2f
        destination.set(left, top, left + drawWidth, top + drawHeight)
        canvas.drawBitmap(image, null, destination, imagePaint)
    }
}
