package com.petya.mywidgets

import android.graphics.Paint
import android.graphics.Path
import java.time.LocalDate
import java.time.Period
import java.time.temporal.ChronoUnit
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

/** Счётчик дней, 10 вариантов. Дата и название задаются кнопкой «Настроить». */
object DrawDays {
    fun draw(q: Q, v: Int) {
        val today = LocalDate.now()
        val epoch = if (q.id == 0) 0L else Store.long(q.ctx, "dd_${q.id}", 0L)
        val target = if (epoch == 0L) today.plusDays(120) else LocalDate.ofEpochDay(epoch)
        val startE = if (q.id == 0) 0L else Store.long(q.ctx, "ds_${q.id}", 0L)
        val start = if (startE == 0L) today.minusDays(60) else LocalDate.ofEpochDay(startE)
        val title = (if (q.id == 0) "" else Store.str(q.ctx, "dt_${q.id}")).ifBlank { "Мой день" }
        val signed = ChronoUnit.DAYS.between(today, target).toInt()
        val n = abs(signed)
        val label = Library.plural(n, "день", "дня", "дней")
        val cap = if (signed >= 0) "до" else "прошло"
        val total = max(1L, ChronoUnit.DAYS.between(start, target))
        val prog = if (signed < 0) 1f else (ChronoUnit.DAYS.between(start, today).toFloat() / total).coerceIn(0f, 1f)

        val c = q.c
        val m = q.m
        val fg = q.t.fg
        val acc = q.t.accent
        val dim = alphaOf(fg, 0.65f)
        val white = 0xFFFFFFFF.toInt()
        val pad = m * 0.08f
        val left = Paint.Align.LEFT

        when (v) {
            0 -> { // крупное число
                c.txt("$n", q.cx, q.h * 0.4f, textP(fg, min(q.w * 0.3f, q.h * 0.42f), 1))
                c.txt("$label $cap", q.cx, q.h * 0.66f, textP(dim, m * 0.09f))
                c.txt(title, q.cx, q.h * 0.84f, textP(acc, m * 0.1f, 2))
            }
            1 -> { // число и линии вокруг названия
                c.txt("$n", q.cx - m * 0.06f, q.h * 0.34f, textP(fg, m * 0.3f, 1))
                c.txt(label, q.cx + m * 0.28f, q.h * 0.22f, textP(dim, m * 0.07f, 2, left))
                val ly = q.h * 0.62f
                val tw = textP(fg, m * 0.11f, 2).measureText(title)
                val lp = strokeP(alphaOf(fg, 0.5f), m * 0.006f)
                c.drawLine(pad, ly, q.cx - tw / 2 - m * 0.04f, ly, lp)
                c.drawLine(q.cx + tw / 2 + m * 0.04f, ly, q.w - pad, ly, lp)
                c.txt(title, q.cx, ly, textP(fg, m * 0.11f, 2))
                c.txt(if (signed >= 0) "осталось" else "прошло", q.cx, q.h * 0.8f, textP(dim, m * 0.08f))
            }
            2 -> { // кольцо прогресса
                val r = m * 0.34f
                ring(c, q.cx, q.cy - m * 0.04f, r, r * 0.16f, prog, acc, fg)
                c.txt("$n", q.cx, q.cy - m * 0.08f, textP(fg, m * 0.22f, 1))
                c.txt(label, q.cx, q.cy + m * 0.09f, textP(dim, m * 0.07f))
                c.txt(title, q.cx, q.h - m * 0.06f, textP(fg, m * 0.075f, 2))
            }
            3 -> { // годы, месяцы, дни
                val a = if (signed >= 0) today else target
                val b = if (signed >= 0) target else today
                val p = Period.between(a, b)
                val cols = listOf(p.years to "лет", p.months to "мес.", p.days to "дн.")
                c.txt(title, q.cx, q.h * 0.16f, textP(acc, m * 0.1f, 2))
                val col = q.w / 3f
                for ((i, it) in cols.withIndex()) {
                    val x = col * (i + 0.5f)
                    c.rrect(col * i + pad * 0.5f, q.h * 0.3f, col * (i + 1) - pad * 0.5f, q.h * 0.82f, m * 0.08f, fillP(alphaOf(fg, 0.1f)))
                    c.txt("${it.first}", x, q.h * 0.5f, textP(fg, m * 0.22f, 1))
                    c.txt(it.second, x, q.h * 0.7f, textP(dim, m * 0.08f))
                }
            }
            4 -> { // плитки-цифры
                val s = n.toString()
                val count = s.length
                val tw = min(m * 0.26f, (q.w - 2 * pad) / count - m * 0.03f)
                val th = tw * 1.35f
                val total0 = count * tw + (count - 1) * m * 0.03f
                var x = q.cx - total0 / 2f
                for (ch in s) {
                    c.rrect(x, q.cy - th * 0.7f, x + tw, q.cy + th * 0.3f, tw * 0.15f, fillP(alphaOf(fg, 0.14f)))
                    c.drawLine(x, q.cy - th * 0.2f, x + tw, q.cy - th * 0.2f, strokeP(q.t.bg, m * 0.008f))
                    c.txt("$ch", x + tw / 2, q.cy - th * 0.2f, textP(fg, tw * 0.9f, 3))
                    x += tw + m * 0.03f
                }
                c.txt("$label $cap: $title", q.cx, q.h * 0.82f, textP(dim, m * 0.08f))
            }
            5 -> { // круглый значок
                q.circleBg()
                c.txt("$n", q.cx, q.cy - m * 0.06f, textP(fg, m * 0.26f, 1))
                c.txt(label, q.cx, q.cy + m * 0.12f, textP(dim, m * 0.08f))
                c.txt(title.take(14), q.cx, q.cy + m * 0.25f, textP(acc, m * 0.075f, 2))
            }
            6 -> { // сердце
                val s = m * 0.42f
                val cy0 = q.cy - m * 0.04f
                val p = Path()
                p.moveTo(q.cx, cy0 + s * 0.55f)
                p.cubicTo(q.cx - s * 1.1f, cy0 - s * 0.1f, q.cx - s * 0.5f, cy0 - s * 0.8f, q.cx, cy0 - s * 0.25f)
                p.cubicTo(q.cx + s * 0.5f, cy0 - s * 0.8f, q.cx + s * 1.1f, cy0 - s * 0.1f, q.cx, cy0 + s * 0.55f)
                p.close()
                c.drawPath(p, fillP(acc))
                c.txt("$n", q.cx, cy0 - s * 0.02f, textP(white, m * 0.22f, 2))
                c.txt(title, q.cx, q.h - m * 0.07f, textP(fg, m * 0.085f, 2))
            }
            7 -> { // полоса прогресса
                c.txt(title, pad, q.h * 0.15f, textP(fg, m * 0.1f, 2, left))
                c.txt("$n", pad, q.h * 0.48f, textP(fg, m * 0.32f, 1, left))
                val labelX = pad + m * 0.04f + textP(fg, m * 0.32f, 1).measureText("$n")
                c.txt(label, labelX, q.h * 0.58f, textP(dim, m * 0.09f, 0, left), q.w - labelX - pad)
                val bw = q.w - 2 * pad
                val bh = m * 0.07f
                val y = q.h * 0.8f
                c.rrect(pad, y, pad + bw, y + bh, bh / 2, fillP(alphaOf(fg, 0.15f)))
                c.rrect(pad, y, pad + max(bh, bw * prog), y + bh, bh / 2, fillP(acc))
                c.txt("${(prog * 100).toInt()}%", q.w - pad, q.h * 0.7f, textP(dim, m * 0.075f, 0, Paint.Align.RIGHT))
            }
            8 -> { // 30 точек
                c.txt("$n", q.cx, q.h * 0.26f, textP(fg, m * 0.28f, 1))
                c.txt("$label $cap", q.cx, q.h * 0.46f, textP(dim, m * 0.08f))
                val cols = 10
                val sp = (q.w - 2 * pad) / cols
                val filled = min(30, if (signed >= 0) max(0, 30 - n) else 30)
                for (i in 0 until 30) {
                    val x = pad + sp * (i % cols + 0.5f)
                    val y = q.h * 0.6f + sp * (i / cols)
                    c.drawCircle(x, y, sp * 0.28f, fillP(if (i < filled) acc else alphaOf(fg, 0.15f)))
                }
            }
            else -> { // штамп с датой
                c.rrect(pad, pad, pad + m * 0.5f, pad + m * 0.17f, m * 0.05f, fillP(acc))
                c.txt("${target.dayOfMonth} ${MONTHS_GEN[target.monthValue - 1].take(3)} ${target.year}", pad + m * 0.25f, pad + m * 0.085f, textP(white, m * 0.075f, 2), m * 0.40f)
                c.txt("$n", pad, q.h * 0.56f, textP(fg, m * 0.34f, 1, left))
                c.txt("$label $cap", pad, q.h * 0.78f, textP(dim, m * 0.09f, 0, left))
                c.txt(title, pad, q.h * 0.9f, textP(fg, m * 0.095f, 2, left))
            }
        }
    }
}
