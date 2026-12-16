package com.petya.mywidgets

import android.graphics.Paint
import java.util.Calendar
import kotlin.math.ceil
import kotlin.math.min
import kotlin.math.max

/** Календарь, 10 вариантов. */
object DrawCalendar {

    private fun monthGrid(
        q: Q, cal: Calendar, l: Float, t: Float, w: Float, h: Float,
        title: Boolean, today: Int, scale: Float
    ) {
        val c = q.c
        val fg = q.t.fg
        val cc = cal.clone() as Calendar
        cc.set(Calendar.DAY_OF_MONTH, 1)
        val first = dowMon(cc)
        val days = cc.getActualMaximum(Calendar.DAY_OF_MONTH)
        val rows = ceil((first + days) / 7.0).toInt()
        val cw = w / 7f

        // Дни месяца рисуются в ячейках, близких к квадратным. Если сам виджет
        // высокий, свободная высота остаётся полями, а не растягивает календарь.
        val titleUnits = if (title) 0.82f else 0f
        val weekdayUnits = 0.62f
        val cellH = min(cw, h / (rows + titleUnits + weekdayUnits))
        val th = cellH * titleUnits
        val hh = cellH * weekdayUnits
        val totalH = th + hh + cellH * rows
        val top = t + (h - totalH) / 2f

        if (title) {
            c.txt(
                "${MONTHS[cc.get(Calendar.MONTH)]} ${cc.get(Calendar.YEAR)}",
                l + w / 2f, top + th / 2f,
                textP(fg, th * 0.58f * scale, 2), w * 0.94f
            )
        }
        val hp = textP(alphaOf(fg, 0.6f), hh * 0.55f * scale)
        for (i in 0 until 7) {
            c.txt(DAYS_SHORT[i], l + cw * (i + 0.5f), top + th + hh / 2f, hp, cw * 0.88f)
        }

        val textSize = min(cw * 0.46f, cellH * 0.46f) * scale
        val dp = textP(fg, textSize)
        val tp = textP(0xFFFFFFFF.toInt(), textSize, 3)
        for (d in 1..days) {
            val idx = first + d - 1
            val x = l + cw * (idx % 7 + 0.5f)
            val y = top + th + hh + cellH * (idx / 7 + 0.5f)
            if (d == today) {
                c.drawCircle(x, y, min(cw, cellH) * 0.42f, fillP(q.t.accent))
                c.txt("$d", x, y, tp, cw * 0.88f)
            } else {
                c.txt("$d", x, y, dp, cw * 0.88f)
            }
        }
    }

    fun draw(q: Q, v: Int) {
        val cal = Calendar.getInstance()
        val today = cal.get(Calendar.DAY_OF_MONTH)
        val dow = dowMon(cal)
        val month = cal.get(Calendar.MONTH)
        val year = cal.get(Calendar.YEAR)
        val c = q.c
        val m = q.m
        val fg = q.t.fg
        val acc = q.t.accent
        val dim = alphaOf(fg, 0.65f)
        val left = Paint.Align.LEFT
        val white = 0xFFFFFFFF.toInt()
        val pad = m * 0.07f

        when (v) {
            0 -> monthGrid(q, cal, pad, pad, q.w - 2 * pad, q.h - 2 * pad, true, today, 1f)
            1 -> { // крупный день и месяц
                c.txt(DAYS_FULL[dow].uppercase(), q.w * 0.09f, q.h * 0.17f, textP(acc, m * 0.095f, 2, left))
                c.txt("$today", q.w * 0.09f, q.h * 0.5f, textP(fg, m * 0.42f, 1, left))
                c.rrect(q.w * 0.09f, q.h * 0.74f, q.w * 0.09f + m * 0.04f, q.h * 0.9f, m * 0.02f, fillP(acc))
                c.txt("${MONTHS[month]}", q.w * 0.09f + m * 0.09f, q.h * 0.78f, textP(fg, m * 0.09f, 2, left))
                c.txt("$year", q.w * 0.09f + m * 0.09f, q.h * 0.89f, textP(dim, m * 0.08f, 0, left))
            }
            2 -> { // неделя
                val cc = Calendar.getInstance()
                cc.add(Calendar.DAY_OF_MONTH, -dow)
                val cell = (q.w - 2 * pad) / 7f
                val r = min(cell * 0.42f, q.h * 0.2f)
                c.txt("${MONTHS[month]} $year", q.cx, q.h * 0.17f, textP(fg, m * 0.1f, 2))
                for (i in 0 until 7) {
                    val x = pad + cell * (i + 0.5f)
                    val isToday = i == dow
                    c.txt(DAYS_SHORT[i], x, q.h * 0.4f, textP(dim, r * 0.55f))
                    if (isToday) c.drawCircle(x, q.h * 0.64f, r, fillP(acc))
                    c.txt("${cc.get(Calendar.DAY_OF_MONTH)}", x, q.h * 0.64f, textP(if (isToday) white else fg, r * 0.85f, if (isToday) 3 else 0))
                    cc.add(Calendar.DAY_OF_MONTH, 1)
                }
            }
            3 -> { // сетка с компактной цветной шапкой
                val headerH = min(q.h * 0.2f, m * 0.24f)
                c.rrect(0f, 0f, q.w, headerH, m * 0.0f, fillP(acc))
                c.txt("${MONTHS[month]} $year", q.cx, headerH * 0.5f, textP(white, min(m * 0.1f, headerH * 0.42f), 2), q.w * 0.92f)
                monthGrid(q, cal, pad, headerH, q.w - 2 * pad, q.h - headerH, false, today, 1f)
            }
            4 -> { // карточка даты
                val top = q.h * 0.28f
                c.rrect(pad, pad, q.w - pad, top, m * 0.08f, fillP(acc))
                c.txt(MONTHS[month].uppercase(), q.cx, (pad + top) / 2f, textP(white, m * 0.1f, 3))
                c.txt("$today", q.cx, q.h * 0.62f, textP(fg, m * 0.38f, 2))
                c.txt(DAYS_FULL[dow], q.cx, q.h * 0.88f, textP(dim, m * 0.1f))
            }
            5 -> { // семь дней вокруг сегодня
                val cc = Calendar.getInstance()
                cc.add(Calendar.DAY_OF_MONTH, -3)
                val cell = q.w / 7.4f
                for (i in 0 until 7) {
                    val x = q.cx + (i - 3) * cell
                    val isToday = i == 3
                    val r = if (isToday) cell * 0.5f else cell * 0.36f
                    if (isToday) c.drawCircle(x, q.cy, r, fillP(acc)) else c.drawCircle(x, q.cy, r, fillP(alphaOf(fg, 0.1f)))
                    c.txt("${cc.get(Calendar.DAY_OF_MONTH)}", x, q.cy, textP(if (isToday) white else fg, r * 0.9f, if (isToday) 3 else 0))
                    c.txt(DAYS_SHORT[dowMon(cc)], x, q.cy - cell * 0.85f, textP(dim, cell * 0.25f))
                    cc.add(Calendar.DAY_OF_MONTH, 1)
                }
                c.txt("${MONTHS[month]}", q.cx, q.h * 0.85f, textP(dim, m * 0.09f, 2))
            }
            6 -> { // точки дней месяца
                val days = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
                val cols = 7
                val rows = ceil(days / 7.0).toInt()
                val gw = q.w - 2 * pad
                val gh = q.h * 0.66f
                val sp = min(gw / cols, gh / rows)
                val x0 = q.cx - sp * (cols - 1) / 2f
                val y0 = q.h * 0.3f + max(0f, (gh - sp * rows) / 2f)
                c.txt("${MONTHS[month]}", q.cx, q.h * 0.13f, textP(fg, m * 0.1f, 2))
                for (d in 1..days) {
                    val x = x0 + ((d - 1) % cols) * sp
                    val y = y0 + ((d - 1) / cols) * sp
                    val col = when {
                        d == today -> acc
                        d < today -> alphaOf(fg, 0.55f)
                        else -> alphaOf(fg, 0.15f)
                    }
                    c.drawCircle(x, y, if (d == today) sp * 0.36f else sp * 0.24f, fillP(col))
                }
            }
            7 -> { // два месяца рядом
                val nx = cal.clone() as Calendar
                nx.add(Calendar.MONTH, 1)
                val hw = (q.w - 3 * pad) / 2
                monthGrid(q, cal, pad, pad, hw, q.h - 2 * pad, true, today, 0.9f)
                monthGrid(q, nx, 2 * pad + hw, pad, hw, q.h - 2 * pad, true, -1, 0.9f)
            }
            8 -> { // «Сб 27»
                c.txt("${DAYS_SHORT[dow]} $today", q.cx, q.h * 0.46f, textP(fg, min(q.w * 0.3f, q.h * 0.42f), 1))
                c.txt("${MONTHS_GEN[month]} $year", q.cx, q.h * 0.76f, textP(acc, m * 0.1f, 2))
            }
            else -> { // вертикальный список недели
                val cc = Calendar.getInstance()
                cc.add(Calendar.DAY_OF_MONTH, -dow)
                // Не растягиваем строки на всю высоту слишком высокого виджета.
                val rh = min((q.h - 2 * pad) / 7f, m * 0.17f)
                val listTop = (q.h - rh * 7f) / 2f
                for (i in 0 until 7) {
                    val y = listTop + rh * (i + 0.5f)
                    if (i == dow) c.rrect(pad, y - rh * 0.46f, q.w - pad, y + rh * 0.46f, rh * 0.3f, fillP(acc))
                    val col = if (i == dow) white else fg
                    c.txt(DAYS_FULL[i], pad * 1.6f, y,
                        textP(col, min(rh * 0.46f, m * 0.10f), if (i == dow) 2 else 0, left), q.w * 0.62f)
                    c.txt("${cc.get(Calendar.DAY_OF_MONTH)}", q.w - pad * 1.6f, y,
                        textP(col, min(rh * 0.5f, m * 0.11f), 2, Paint.Align.RIGHT), q.w * 0.18f)
                    cc.add(Calendar.DAY_OF_MONTH, 1)
                }
            }
        }
    }
}
