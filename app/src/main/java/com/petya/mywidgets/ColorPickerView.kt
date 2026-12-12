package com.petya.mywidgets

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.view.MotionEvent
import android.view.View
import kotlin.math.abs

/**
 * Палитра оттенков: строки — цветовые семейства, столбцы — оттенки от светлого к тёмному.
 * Последняя строка содержит нейтральные цвета, включая чистый чёрный.
 */
class ColorPickerView(ctx: Context) : View(ctx) {

    var onPick: ((Int) -> Unit)? = null

    var selectedColor: Int = Color.YELLOW
        set(value) {
            field = value
            invalidate()
        }

    private val d = ctx.resources.displayMetrics.density
    private val hues = floatArrayOf(0f, 28f, 52f, 112f, 168f, 205f, 258f, 325f)
    private val saturations = floatArrayOf(.18f, .34f, .58f, .90f, .94f, .96f, .90f)
    private val values = floatArrayOf(1f, 1f, .98f, .94f, .78f, .58f, .36f)
    private val neutrals = intArrayOf(
        0xFFFFFFFF.toInt(),
        0xFFE5E7EB.toInt(),
        0xFFBFC5CE.toInt(),
        0xFF8A929E.toInt(),
        0xFF626B78.toInt(),
        0xFF333B49.toInt(),
        0xFF000000.toInt()
    )

    private val fill = Paint(Paint.ANTI_ALIAS_FLAG)
    private val whiteStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 3f * d
        color = Color.WHITE
    }
    private val darkStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 1.2f * d
        color = Color.BLACK
    }
    private val rect = RectF()

    private val rows: Int get() = hues.size + 1
    private val columns: Int get() = neutrals.size

    private fun colorAt(row: Int, column: Int): Int {
        if (row == hues.size) return neutrals[column]
        return Color.HSVToColor(floatArrayOf(hues[row], saturations[column], values[column]))
    }

    private fun nearestCell(): Pair<Int, Int> {
        var bestRow = 0
        var bestColumn = 0
        var bestDistance = Long.MAX_VALUE
        for (r in 0 until rows) for (c in 0 until columns) {
            val candidate = colorAt(r, c)
            val dr = Color.red(candidate) - Color.red(selectedColor)
            val dg = Color.green(candidate) - Color.green(selectedColor)
            val db = Color.blue(candidate) - Color.blue(selectedColor)
            val distance = dr.toLong() * dr + dg.toLong() * dg + db.toLong() * db
            if (distance < bestDistance) {
                bestDistance = distance
                bestRow = r
                bestColumn = c
            }
        }
        return bestRow to bestColumn
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (width <= 0 || height <= 0) return
        val cellW = width.toFloat() / columns
        val cellH = height.toFloat() / rows
        val inset = 2.2f * d
        val selected = nearestCell()

        for (r in 0 until rows) {
            for (c in 0 until columns) {
                rect.set(
                    c * cellW + inset,
                    r * cellH + inset,
                    (c + 1) * cellW - inset,
                    (r + 1) * cellH - inset
                )
                fill.color = colorAt(r, c)
                canvas.drawRoundRect(rect, 5f * d, 5f * d, fill)
                if (r == selected.first && c == selected.second) {
                    canvas.drawRoundRect(rect, 5f * d, 5f * d, whiteStroke)
                    val inner = RectF(rect).apply { inset(2f * d, 2f * d) }
                    canvas.drawRoundRect(inner, 3f * d, 3f * d, darkStroke)
                }
            }
        }
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (!isEnabled) return false
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN, MotionEvent.ACTION_MOVE, MotionEvent.ACTION_UP -> {
                parent?.requestDisallowInterceptTouchEvent(true)
                if (width <= 0 || height <= 0) return true
                val row = (event.y / height * rows).toInt().coerceIn(0, rows - 1)
                val column = (event.x / width * columns).toInt().coerceIn(0, columns - 1)
                selectedColor = colorAt(row, column)
                onPick?.invoke(selectedColor)
                return true
            }
            MotionEvent.ACTION_CANCEL -> return true
        }
        return true
    }
}