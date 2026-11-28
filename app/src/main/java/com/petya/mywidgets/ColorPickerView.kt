package com.petya.mywidgets

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.view.MotionEvent
import android.view.View

/**
 * Большая палитра: по горизонтали оттенок, сверху белый, посередине чистый цвет, снизу чёрный.
 * Тыкай или води пальцем.
 */
class ColorPickerView(ctx: Context) : View(ctx) {

    var onPick: ((Int) -> Unit)? = null

    private var bmp: Bitmap? = null
    private var px = -1f
    private var py = -1f
    private val d = ctx.resources.displayMetrics.density
    private val hsv = FloatArray(3)

    private val white = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 3f * d
        color = Color.WHITE
    }
    private val black = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 3f * d
        color = Color.BLACK
    }

    private fun colorAtNorm(x: Float, y: Float): Int {
        hsv[0] = (x * 359.9f).coerceIn(0f, 359.9f)
        hsv[1] = 1f
        hsv[2] = 1f
        if (y < 0.5f) hsv[1] = (y / 0.5f).coerceIn(0f, 1f)
        else hsv[2] = (1f - (y - 0.5f) / 0.5f).coerceIn(0f, 1f)
        return Color.HSVToColor(hsv)
    }

    override fun onSizeChanged(w: Int, h: Int, ow: Int, oh: Int) {
        super.onSizeChanged(w, h, ow, oh)
        if (w <= 0 || h <= 0) return
        val b = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val row = IntArray(w)
        val wd = (w - 1f).coerceAtLeast(1f)
        val hd = (h - 1f).coerceAtLeast(1f)
        for (y in 0 until h) {
            val ty = y / hd
            for (x in 0 until w) row[x] = colorAtNorm(x / wd, ty)
            b.setPixels(row, 0, w, 0, y, w, 1)
        }
        bmp = b
    }

    override fun onDraw(canvas: Canvas) {
        bmp?.let { canvas.drawBitmap(it, 0f, 0f, null) }
        if (px >= 0f) {
            canvas.drawCircle(px, py, 11f * d, black)
            canvas.drawCircle(px, py, 9f * d, white)
        }
    }

    override fun onTouchEvent(e: MotionEvent): Boolean {
        if (e.actionMasked == MotionEvent.ACTION_DOWN || e.actionMasked == MotionEvent.ACTION_MOVE) {
            parent?.requestDisallowInterceptTouchEvent(true)
            px = e.x.coerceIn(0f, width.toFloat())
            py = e.y.coerceIn(0f, height.toFloat())
            invalidate()
            onPick?.invoke(colorAtNorm(px / width, py / height))
        }
        return true
    }
}
