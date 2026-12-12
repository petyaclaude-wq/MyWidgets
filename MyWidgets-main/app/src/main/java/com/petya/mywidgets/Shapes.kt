package com.petya.mywidgets

import android.graphics.Path
import android.graphics.RectF
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sign
import kotlin.math.sin

object Shapes {
    val names = listOf("Скруглённый", "Круг", "Таблетка", "Суперэллипс", "Скошенный", "Цветок")

    /** Доля отступа для содержимого, чтобы оно не вылезало за форму. */
    val inset = floatArrayOf(0.06f, 0.15f, 0.08f, 0.08f, 0.10f, 0.17f)

    fun path(shape: Int, w: Float, h: Float, r: Float): Path {
        val p = Path()
        val m = minOf(w, h)
        val ox = (w - m) / 2f
        val oy = (h - m) / 2f
        when (shape) {
            1 -> p.addOval(RectF(ox, oy, ox + m, oy + m), Path.Direction.CW)
            2 -> p.addRoundRect(RectF(0f, 0f, w, h), m / 2f, m / 2f, Path.Direction.CW)
            3 -> {
                val steps = 120
                for (i in 0..steps) {
                    val t = 2.0 * Math.PI * i / steps
                    val c = cos(t)
                    val s = sin(t)
                    val x = (w / 2f + w / 2f * sign(c) * abs(c).pow(0.5)).toFloat()
                    val y = (h / 2f + h / 2f * sign(s) * abs(s).pow(0.5)).toFloat()
                    if (i == 0) p.moveTo(x, y) else p.lineTo(x, y)
                }
                p.close()
            }
            4 -> {
                val c = m * 0.22f
                p.moveTo(c, 0f); p.lineTo(w - c, 0f); p.lineTo(w, c); p.lineTo(w, h - c)
                p.lineTo(w - c, h); p.lineTo(c, h); p.lineTo(0f, h - c); p.lineTo(0f, c)
                p.close()
            }
            5 -> {
                val steps = 180
                for (i in 0..steps) {
                    val t = 2.0 * Math.PI * i / steps
                    val k = 0.90 + 0.10 * cos(8.0 * t)
                    val x = (ox + m / 2f + m / 2f * k * cos(t)).toFloat()
                    val y = (oy + m / 2f + m / 2f * k * sin(t)).toFloat()
                    if (i == 0) p.moveTo(x, y) else p.lineTo(x, y)
                }
                p.close()
            }
            else -> p.addRoundRect(RectF(0f, 0f, w, h), r, r, Path.Direction.CW)
        }
        return p
    }
}
