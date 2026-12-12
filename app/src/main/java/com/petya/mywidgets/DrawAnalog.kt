package com.petya.mywidgets

import android.graphics.Canvas
import android.graphics.RectF
import java.util.Calendar
import java.util.TimeZone
import kotlin.math.min

/** Аналоговые часы и мировое время, 10 вариантов. */
object DrawAnalog {

    private val ROMAN = listOf("XII", "I", "II", "III", "IIII", "V", "VI", "VII", "VIII", "IX", "X", "XI")

    private fun hands(
        c: Canvas, cal: Calendar, cx: Float, cy: Float, r: Float,
        hc: Int, mc: Int, hw: Float, mw: Float, dot: Int
    ) {
        val hd = ((cal.get(Calendar.HOUR) % 12) + cal.get(Calendar.MINUTE) / 60f) * 30f
        val md = cal.get(Calendar.MINUTE) * 6f
        val h1 = pol(cx, cy, r * 0.43f, hd)
        val m1 = pol(cx, cy, r * 0.68f, md)
        c.drawLine(cx, cy, h1.x, h1.y, strokeP(hc, hw))
        c.drawLine(cx, cy, m1.x, m1.y, strokeP(mc, mw))
        c.drawCircle(cx, cy, hw * 0.8f, fillP(dot))
    }

    private fun numbers(c: Canvas, cx: Float, cy: Float, r: Float, color: Int, size: Float) {
        val p = textP(color, size, 2)
        for (i in 1..12) {
            val pt = pol(cx, cy, r * 0.78f, i * 30f)
            c.txt("$i", pt.x, pt.y, p)
        }
    }

    private fun ticks(c: Canvas, cx: Float, cy: Float, r: Float, color: Int, count: Int, longEvery: Int, wLong: Float, wShort: Float, lenLong: Float, lenShort: Float) {
        for (i in 0 until count) {
            val long = i % longEvery == 0
            val a = pol(cx, cy, r * (1f - (if (long) lenLong else lenShort)), i * 360f / count)
            val b = pol(cx, cy, r, i * 360f / count)
            c.drawLine(a.x, a.y, b.x, b.y, strokeP(color, if (long) wLong else wShort))
        }
    }

    private fun smallDial(q: Q, cal: Calendar, cx: Float, cy: Float, r: Float, label: String) {
        val c = q.c
        c.drawCircle(cx, cy, r, fillP(alphaOf(q.t.fg, 0.08f)))
        ticks(c, cx, cy, r * 0.95f, q.t.fg, 12, 3, r * 0.05f, r * 0.03f, 0.16f, 0.09f)
        hands(c, cal, cx, cy, r, q.t.fg, q.t.accent, r * 0.07f, r * 0.05f, q.t.accent)
        c.txt(label, cx, cy + r * 1.35f, textP(alphaOf(q.t.fg, 0.7f), r * 0.28f, 2))
    }

    fun draw(q: Q, v: Int) {
        val cal = Calendar.getInstance()
        val c = q.c
        val m = q.m
        val fg = q.t.fg
        val acc = q.t.accent
        val cx = q.cx
        val cy = q.cy
        val r = m * 0.44f
        val city = TimeZone.getDefault().id.substringAfter('/').replace('_', ' ')
        val white = 0xFFFFFFFF.toInt()

        when (v) {
            0 -> { // тёмный циферблат с числами и городом
                numbers(c, cx, cy, r, fg, r * 0.2f)
                c.txt(city.uppercase().take(10), cx, cy - r * 0.36f, textP(alphaOf(fg, 0.6f), r * 0.12f, 2))
                hands(c, cal, cx, cy, r, fg, acc, r * 0.05f, r * 0.035f, acc)
            }
            1 -> { // минимализм: риски
                ticks(c, cx, cy, r, fg, 12, 3, r * 0.045f, r * 0.025f, 0.14f, 0.07f)
                hands(c, cal, cx, cy, r, fg, fg, r * 0.05f, r * 0.03f, acc)
            }
            2 -> { // арт: огромные цифры
                val p = textP(alphaOf(fg, 0.92f), r * 0.78f, 3)
                c.txt("12", cx, cy - r * 0.62f, p)
                c.txt("6", cx, cy + r * 0.62f, p)
                c.txt("9", cx - r * 0.7f, cy, p)
                c.txt("3", cx + r * 0.7f, cy, p)
                hands(c, cal, cx, cy, r, acc, acc, r * 0.045f, r * 0.03f, acc)
            }
            3 -> { // римские цифры
                val p = textP(fg, r * 0.17f, 2)
                for (i in 0 until 12) {
                    val pt = pol(cx, cy, r * 0.8f, i * 30f)
                    c.txt(ROMAN[i], pt.x, pt.y, p)
                }
                hands(c, cal, cx, cy, r, fg, acc, r * 0.04f, r * 0.028f, acc)
            }
            4 -> { // точки
                for (i in 0 until 12) {
                    val pt = pol(cx, cy, r * 0.9f, i * 30f)
                    val big = i % 3 == 0
                    c.drawCircle(pt.x, pt.y, if (big) r * 0.07f else r * 0.035f, fillP(if (big) acc else alphaOf(fg, 0.5f)))
                }
                hands(c, cal, cx, cy, r, fg, fg, r * 0.055f, r * 0.04f, acc)
            }
            5 -> { // 60 рисок
                ticks(c, cx, cy, r, fg, 60, 5, r * 0.03f, r * 0.015f, 0.12f, 0.05f)
                hands(c, cal, cx, cy, r, fg, acc, r * 0.05f, r * 0.03f, acc)
            }
            6 -> { // цветной циферблат с окошком даты
                c.drawCircle(cx, cy, r * 1.02f, fillP(acc))
                ticks(c, cx, cy, r * 0.96f, white, 12, 3, r * 0.04f, r * 0.02f, 0.12f, 0.06f)
                val wx = cx + r * 0.5f
                c.rrect(wx - r * 0.2f, cy - r * 0.13f, wx + r * 0.2f, cy + r * 0.13f, r * 0.05f, fillP(white))
                c.txt("${cal.get(Calendar.DAY_OF_MONTH)}", wx, cy, textP(acc, r * 0.18f, 3))
                hands(c, cal, cx, cy, r, white, white, r * 0.055f, r * 0.035f, white)
            }
            7 -> { // сектор 12 часов
                val hd = ((cal.get(Calendar.HOUR) % 12) + cal.get(Calendar.MINUTE) / 60f) * 30f
                c.drawArc(RectF(cx - r, cy - r, cx + r, cy + r), -90f, hd, true, fillP(alphaOf(acc, 0.45f)))
                ticks(c, cx, cy, r, fg, 12, 3, r * 0.04f, r * 0.02f, 0.12f, 0.06f)
                hands(c, cal, cx, cy, r, fg, fg, r * 0.05f, r * 0.03f, fg)
            }
            8 -> { // мировое время с цифрами
                val cy2 = q.h * 0.4f
                val r2 = min(q.w * 0.3f, q.h * 0.3f)
                ticks(c, cx, cy2, r2, fg, 12, 3, r2 * 0.05f, r2 * 0.03f, 0.14f, 0.07f)
                hands(c, cal, cx, cy2, r2, fg, acc, r2 * 0.06f, r2 * 0.04f, acc)
                c.txt(city.uppercase().take(12), cx, q.h * 0.78f, textP(alphaOf(fg, 0.6f), m * 0.08f, 2))
                c.txt("${two(cal.get(Calendar.HOUR_OF_DAY))}:${two(cal.get(Calendar.MINUTE))}", cx, q.h * 0.9f, textP(fg, m * 0.13f, 3))
            }
            else -> { // два циферблата: местное и UTC
                val rr = min(q.w * 0.22f, q.h * 0.3f)
                smallDial(q, cal, q.w * 0.27f, q.h * 0.42f, rr, city.uppercase().take(8))
                val utc = Calendar.getInstance(TimeZone.getTimeZone("UTC"))
                smallDial(q, utc, q.w * 0.73f, q.h * 0.42f, rr, "UTC")
            }
        }
    }
}
