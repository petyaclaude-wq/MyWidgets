package com.petya.mywidgets

import android.graphics.Paint
import android.graphics.Path
import android.graphics.Typeface
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import android.text.TextUtils
import kotlin.math.max

/** Заметка, 10 вариантов. Текст задаётся кнопкой «Настроить». */
object DrawNote {

    private fun build(
        text: String, w: Float, h: Float, size: Float, color: Int,
        align: Layout.Alignment = Layout.Alignment.ALIGN_NORMAL, italic: Boolean = false
    ): StaticLayout {
        val tp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color
            textSize = size
            typeface = Typeface.create("sans-serif", if (italic) Typeface.ITALIC else Typeface.NORMAL)
        }
        val lines = max(1, (h / (size * 1.25f)).toInt())
        return StaticLayout.Builder.obtain(text, 0, text.length, tp, w.toInt().coerceAtLeast(10))
            .setAlignment(align)
            .setMaxLines(lines)
            .setEllipsize(TextUtils.TruncateAt.END)
            .build()
    }

    private fun place(q: Q, sl: StaticLayout, l: Float, t: Float) {
        q.c.save()
        q.c.translate(l, t)
        sl.draw(q.c)
        q.c.restore()
    }

    fun draw(q: Q, v: Int) {
        val note = if (q.id == 0) "" else Store.str(q.ctx, "note_${q.id}")
        val text = note.ifBlank { "Твоя заметка. Её текст меняется кнопкой «Настроить» в приложении." }
        val c = q.c
        val m = q.m
        val fg = q.t.fg
        val acc = q.t.accent
        val pad = m * 0.09f
        val size = m * 0.095f

        when (v) {
            0 -> { // цветная шапка и пунктир
                val top = q.h * 0.2f
                c.drawRoundRect(0f, 0f, q.w, top + m * 0.1f, m * 0.1f, m * 0.1f, fillP(acc))
                c.rrect(0f, top - m * 0.02f, q.w, top + m * 0.2f, 0f, fillP(q.t.bg))
                val dp = fillP(alphaOf(fg, 0.25f))
                var x = pad
                while (x < q.w - pad) { c.drawCircle(x, top + m * 0.06f, m * 0.008f, dp); x += m * 0.04f }
                val sl = build(text, q.w - 2 * pad, q.h - top - m * 0.2f, size, fg)
                place(q, sl, pad, top + m * 0.13f)
            }
            1 -> { // линованная бумага
                val sl = build(text, q.w - pad * 3.4f, q.h - 2 * pad, size, fg)
                val lh = (sl.getLineBottom(0) - sl.getLineTop(0)).toFloat()
                var y = pad + lh
                val lp = strokeP(alphaOf(0xFF3B82F6.toInt(), 0.35f), m * 0.008f)
                while (y < q.h - pad * 0.5f) { c.drawLine(pad * 0.6f, y, q.w - pad * 0.6f, y, lp); y += lh }
                c.drawLine(pad * 2.6f, 0f, pad * 2.6f, q.h, strokeP(alphaOf(0xFFEF4444.toInt(), 0.5f), m * 0.008f))
                place(q, sl, pad * 3f, pad)
            }
            2 -> { // стикер с загнутым углом
                val fold = m * 0.2f
                val p = Path()
                p.moveTo(q.w, q.h - fold)
                p.lineTo(q.w - fold, q.h)
                p.lineTo(q.w - fold, q.h - fold)
                p.close()
                c.drawPath(p, fillP(alphaOf(0xFF000000.toInt(), 0.12f)))
                // Загнутый угол занимает нижнюю правую часть карточки — не кладём
                // последнюю строку заметки под декоративный сгиб.
                val fold = m * 0.2f
                val sl = build(text, q.w - 2 * pad, q.h - 2 * pad - fold * 0.75f, size * 1.05f, fg)
                place(q, sl, pad, pad)
            }
            3 -> { // тёмная карточка с заголовком
                c.txt("ЗАМЕТКА", pad, pad + m * 0.04f, textP(acc, m * 0.075f, 3, Paint.Align.LEFT))
                c.rrect(pad, pad + m * 0.1f, pad + m * 0.12f, pad + m * 0.115f, m * 0.008f, fillP(acc))
                val sl = build(text, q.w - 2 * pad, q.h - 2 * pad - m * 0.18f, size, fg)
                place(q, sl, pad, pad + m * 0.18f)
            }
            4 -> { // блокнот на пружине
                val x0 = pad * 1.2f
                var y = pad
                while (y < q.h - pad) {
                    c.drawCircle(x0, y, m * 0.022f, strokeP(alphaOf(fg, 0.5f), m * 0.012f))
                    y += m * 0.11f
                }
                val sl = build(text, q.w - pad * 3.4f, q.h - 2 * pad, size, fg)
                val lh = (sl.getLineBottom(0) - sl.getLineTop(0)).toFloat()
                var ly = pad + lh
                val lp = strokeP(alphaOf(fg, 0.12f), m * 0.006f)
                while (ly < q.h - pad * 0.5f) { c.drawLine(pad * 2.4f, ly, q.w - pad, ly, lp); ly += lh }
                place(q, sl, pad * 2.6f, pad)
            }
            5 -> { // каточка с красной линией
                val sl = build(text, q.w - 2 * pad, q.h - 2 * pad - m * 0.22f, size, fg)
                val lh = (sl.getLineBottom(0) - sl.getLineTop(0)).toFloat()
                c.drawLine(0f, pad + m * 0.1f, q.w, pad + m * 0.1f, strokeP(0xFFEF4444.toInt(), m * 0.01f))
                // Первая строка начинается ниже красной разделительной линии.
                var ly = pad + m * 0.1f + lh
                val lp = strokeP(alphaOf(0xFF3B82F6.toInt(), 0.3f), m * 0.006f)
                while (ly < q.h - pad * 0.5f) { c.drawLine(0f, ly, q.w, ly, lp); ly += lh }
                place(q, sl, pad, pad + m * 0.1f)
            }
            6 -> { // облачко
                q.clear()
                val bh = q.h * 0.8f
                c.rrect(0f, 0f, q.w, bh, m * 0.14f, fillP(q.t.bg))
                val tail = Path()
                tail.moveTo(q.w * 0.18f, bh - 1f)
                tail.lineTo(q.w * 0.12f, q.h)
                tail.lineTo(q.w * 0.34f, bh - 1f)
                tail.close()
                c.drawPath(tail, fillP(q.t.bg))
                val sl = build(text, q.w - 2 * pad, bh - 2 * pad, size, fg)
                place(q, sl, pad, pad)
            }
            7 -> { // рваный край
                q.clear()
                val bh = q.h * 0.9f
                c.rrect(0f, 0f, q.w, bh, m * 0.1f, fillP(q.t.bg))
                val z = Path()
                val steps = 14
                z.moveTo(0f, bh - 1f)
                for (i in 0 until steps) {
                    z.lineTo(q.w * (i + 0.5f) / steps, q.h)
                    z.lineTo(q.w * (i + 1f) / steps, bh - 1f)
                }
                z.close()
                c.drawPath(z, fillP(q.t.bg))
                val sl = build(text, q.w - 2 * pad, bh - 2 * pad, size, fg)
                place(q, sl, pad, pad)
            }
            8 -> { // скотч и лёгкий наклон
                c.save()
                c.rotate(-3f, q.cx, q.cy)
                c.rrect(q.cx - m * 0.16f, 0f, q.cx + m * 0.16f, m * 0.14f, 3f, fillP(alphaOf(acc, 0.7f)))
                val sl = build(text, q.w - 2 * pad, q.h - 2 * pad - m * 0.08f, size, fg)
                place(q, sl, pad, pad + m * 0.1f)
                c.restore()
            }
            else -> { // цитата с кавычкой
                // Кавычка вынесена в отдельную верхнюю строку. Раньше она была
                // огромной и рисовалась поверх первой строки самой заметки.
                c.txt("\u201C", pad * 1.4f, q.h * 0.22f, textP(alphaOf(acc, 0.5f), m * 0.22f, 3, Paint.Align.LEFT))
                val sl = build(text, q.w - 2 * pad, q.h * 0.54f, size, fg, Layout.Alignment.ALIGN_CENTER, true)
                place(q, sl, pad, q.h * 0.38f)
            }
        }
    }
}
