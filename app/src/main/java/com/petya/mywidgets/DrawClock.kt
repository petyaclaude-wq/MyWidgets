package com.petya.mywidgets

import android.graphics.Paint
import java.util.Calendar
import kotlin.math.min

/** Цифровые цветные часы, 10 вариантов. */
object DrawClock {
    fun draw(q: Q, v: Int) {
        val cal = Calendar.getInstance()
        val h24 = cal.get(Calendar.HOUR_OF_DAY)
        val hh = two(h24)
        val mm = two(cal.get(Calendar.MINUTE))
        val dow = dowMon(cal)
        val day = cal.get(Calendar.DAY_OF_MONTH)
        val date = "${DAYS_FULL[dow]}, $day ${MONTHS_GEN[cal.get(Calendar.MONTH)]}"
        val c = q.c
        val m = q.m
        val fg = q.t.fg
        val acc = q.t.accent
        val dim = alphaOf(fg, 0.65f)
        val white = 0xFFFFFFFF.toInt()
        val frac = (h24 * 60 + cal.get(Calendar.MINUTE)) / 1440f

        when (v) {
            0 -> { // две плитки
                val tw = q.w * 0.38f
                val th = q.h * 0.46f
                val gap = q.w * 0.04f
                val top = q.h * 0.12f
                val l1 = q.cx - gap / 2 - tw
                val l2 = q.cx + gap / 2
                c.rrect(l1, top, l1 + tw, top + th, th * 0.18f, fillP(acc))
                c.rrect(l2, top, l2 + tw, top + th, th * 0.18f, fillP(alphaOf(acc, 0.75f)))
                c.txt(hh, l1 + tw / 2, top + th / 2, textP(white, min(th * 0.7f, tw * 0.58f), 3), tw * 0.86f)
                c.txt(mm, l2 + tw / 2, top + th / 2, textP(white, min(th * 0.7f, tw * 0.58f), 3), tw * 0.86f)
                c.txt(date, q.cx, q.h * 0.82f, textP(dim, m * 0.085f), q.w * 0.92f)
            }
            1 -> { // крупное время и дата
                val s = min(q.w * 0.3f, q.h * 0.42f)
                c.txt("$hh:$mm", q.cx, q.h * 0.42f, textP(fg, s, 1), q.w * 0.90f)
                c.txt(date, q.cx, q.h * 0.74f, textP(dim, m * 0.09f), q.w * 0.90f)
            }
            2 -> { // час над минутой, прижато влево
                val s = q.h * 0.4f
                c.txt(hh, q.w * 0.1f, q.h * 0.3f, textP(fg, s, 3, Paint.Align.LEFT), q.w * 0.78f)
                c.txt(mm, q.w * 0.1f, q.h * 0.72f, textP(acc, s, 3, Paint.Align.LEFT), q.w * 0.78f)
                c.txt("${DAYS_SHORT[dow]}", q.w * 0.9f, q.h * 0.12f, textP(dim, m * 0.1f, 2, Paint.Align.RIGHT))
            }
            3 -> { // время и прогресс дня
                c.txt("$hh:$mm", q.cx, q.h * 0.34f, textP(fg, min(q.w * 0.26f, q.h * 0.36f), 2), q.w * 0.90f)
                val bw = q.w * 0.76f
                val bh = m * 0.06f
                val l = q.cx - bw / 2
                val t = q.h * 0.66f
                c.rrect(l, t, l + bw, t + bh, bh / 2, fillP(alphaOf(fg, 0.15f)))
                c.rrect(l, t, l + bw * frac.coerceAtLeast(0.02f), t + bh, bh / 2, fillP(acc))
                c.txt("день прошёл на ${(frac * 100).toInt()}%", q.cx, q.h * 0.84f, textP(dim, m * 0.085f), q.w * 0.90f)
            }
            4 -> { // время и точки недели
                c.txt("$hh:$mm", q.cx, q.h * 0.4f, textP(fg, min(q.w * 0.27f, q.h * 0.38f), 1))
                val sp = q.w * 0.09f
                for (i in 0 until 7) {
                    val x = q.cx + (i - 3) * sp
                    c.drawCircle(x, q.h * 0.72f, m * 0.035f, fillP(if (i == dow) acc else alphaOf(fg, 0.2f)))
                }
                c.txt(DAYS_FULL[dow], q.cx, q.h * 0.86f, textP(dim, m * 0.085f), q.w * 0.90f)
            }
            5 -> { // контурные цифры
                val s = min(q.w * 0.3f, q.h * 0.46f)
                val p = textP(fg, s, 3)
                p.style = Paint.Style.STROKE
                p.strokeWidth = m * 0.014f
                c.txt("$hh:$mm", q.cx, q.cy - m * 0.04f, p, q.w * 0.90f)
                c.txt(date, q.cx, q.h * 0.8f, textP(dim, m * 0.085f), q.w * 0.90f)
            }
            6 -> { // вертикальная полоса слева
                c.rrect(q.w * 0.08f, q.h * 0.2f, q.w * 0.08f + m * 0.03f, q.h * 0.8f, m * 0.015f, fillP(acc))
                c.txt("$hh:$mm", q.w * 0.16f, q.h * 0.4f, textP(fg, min(q.w * 0.25f, q.h * 0.36f), 2, Paint.Align.LEFT), q.w * 0.78f)
                c.txt("${DAYS_FULL[dow]}", q.w * 0.16f, q.h * 0.64f, textP(acc, m * 0.1f, 2, Paint.Align.LEFT), q.w * 0.78f)
                c.txt("$day ${MONTHS_GEN[cal.get(Calendar.MONTH)]}", q.w * 0.16f, q.h * 0.78f, textP(dim, m * 0.09f, 0, Paint.Align.LEFT), q.w * 0.78f)
            }
            7 -> { // 12-часовой формат с AM/PM
                val h12 = if (h24 % 12 == 0) 12 else h24 % 12
                // Время занимает левую колонку, AM/PM — отдельную правую.
                // Прежний размер .30m и позиция q.cx + 1.25s накладывали
                // обозначение периода на последние цифры времени.
                val s = m * 0.25f
                c.txt("$h12:$mm", q.w * 0.40f, q.h * 0.4f, textP(fg, s, 1), q.w * 0.56f)
                c.txt(if (h24 < 12) "AM" else "PM", q.w * 0.85f, q.h * 0.3f, textP(acc, m * 0.08f, 3), q.w * 0.22f)
                c.txt(DAYS_FULL[dow], q.cx, q.h * 0.74f, textP(dim, m * 0.1f), q.w * 0.90f)
            }
            8 -> { // две большие панели
                val pad = m * 0.07f
                val tw = (q.w - 3 * pad) / 2
                val th = q.h - 2 * pad
                c.rrect(pad, pad, pad + tw, pad + th, m * 0.12f, fillP(acc))
                c.rrect(2 * pad + tw, pad, 2 * pad + 2 * tw, pad + th, m * 0.12f, fillP(alphaOf(fg, 0.12f)))
                val s = min(tw * 0.8f, th * 0.6f)
                c.txt(hh, pad + tw / 2, q.cy, textP(white, s, 3))
                c.txt(mm, 2 * pad + tw * 1.5f, q.cy, textP(fg, s, 3))
            }
            else -> { // время и мини-неделя
                c.txt("$hh:$mm", q.cx, q.h * 0.34f, textP(fg, min(q.w * 0.26f, q.h * 0.34f), 2))
                val cc = Calendar.getInstance()
                cc.add(Calendar.DAY_OF_MONTH, -dowMon(cc))
                val sp = q.w / 8f
                for (i in 0 until 7) {
                    val x = q.cx + (i - 3) * sp
                    val today = i == dow
                    if (today) c.drawCircle(x, q.h * 0.74f, sp * 0.4f, fillP(acc))
                    c.txt("${cc.get(Calendar.DAY_OF_MONTH)}", x, q.h * 0.74f,
                        textP(if (today) 0xFFFFFFFF.toInt() else fg, sp * 0.38f, if (today) 3 else 0))
                    c.txt(DAYS_SHORT[i], x, q.h * 0.57f, textP(dim, sp * 0.3f))
                    cc.add(Calendar.DAY_OF_MONTH, 1)
                }
            }
        }
    }
}
