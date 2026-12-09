package com.petya.mywidgets

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.view.View

/** Плитка-превью стиля: рисует выбранную форму нужным цветом. */
class ShapeTile(ctx: Context, private val shape: Int, private val color: Int) : View(ctx) {
    private val d = ctx.resources.displayMetrics.density
    private val fill = Paint(Paint.ANTI_ALIAS_FLAG)
    private val line = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = d
        this.color = 0x22000000
    }

    override fun onDraw(c: Canvas) {
        val p = Shapes.path(shape, width.toFloat(), height.toFloat(), 16f * d)
        fill.color = color
        c.drawPath(p, fill)
        c.drawPath(p, line)
    }
}
