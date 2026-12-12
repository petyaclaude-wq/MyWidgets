package com.petya.mywidgets

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RectF
import kotlin.math.max
import kotlin.math.sin

object DrawBattery {
    fun draw(q: Q, v: Int) {
        val (pct, charging) = Data.battery(q.ctx)
        val f = pct / 100f
        val col = if (pct <= 20 && !charging) 0xFFEF4444.toInt() else q.t.accent
        val c = q.c
        val m = q.m
        val fg = q.t.fg
        val label = if (charging) "зарядка" else "заряд"
        val dim = alphaOf(fg, 0.6f)
        val track = alphaOf(fg, 0.15f)

        when (v) {
            0 -> { // кольцо с телефоном и крупные проценты
                val p = m * 0.12f
                val r = m * 0.2f
                val rx = p + r
                val ry = p + r
                ring(c, rx, ry, r, r * 0.22f, f, col, fg)
                val pw = r * 0.55f
                val ph = r * 0.95f
                c.rrect(rx - pw / 2, ry - ph / 2, rx + pw / 2, ry + ph / 2, pw * 0.2f, strokeP(fg, r * 0.1f))
                c.txt("$pct%", p, q.h - p - m * 0.17f, textP(fg, m * 0.3f, 1, Paint.Align.LEFT))
            }
            1 -> { // проценты и полоса
                c.txt("$pct%", q.cx, q.h * 0.36f, textP(fg, m * 0.36f, 1))
                val bw = q.w * 0.7f
                val bh = m * 0.09f
                val l = q.cx - bw / 2
                val t = q.h * 0.66f
                c.rrect(l, t, l + bw, t + bh, bh / 2, fillP(track))
                c.rrect(l, t, l + max(bh, bw * f), t + bh, bh / 2, fillP(col))
                c.txt(label, q.cx, q.h * 0.85f, textP(dim, m * 0.1f))
            }
            2 -> { // горизонтальная батарейка
                val bw = q.w * 0.62f
                val bh = m * 0.34f
                val l = q.cx - bw / 2 - m * 0.03f
                val t = q.cy - bh / 2 - m * 0.08f
                c.rrect(l, t, l + bw, t + bh, bh * 0.25f, strokeP(fg, m * 0.03f))
                c.rrect(l + bw + m * 0.02f, t + bh * 0.3f, l + bw + m * 0.06f, t + bh * 0.7f, m * 0.015f, fillP(fg))
                val pad = m * 0.05f
                c.rrect(l + pad, t + pad, l + pad + (bw - 2 * pad) * f, t + bh - pad, bh * 0.15f, fillP(col))
                c.txt("$pct%", q.cx, t + bh + m * 0.17f, textP(fg, m * 0.2f, 2))
            }
            3 -> { // 10 сегментов
                c.txt("$pct%", q.cx, q.h * 0.3f, textP(fg, m * 0.3f, 2))
                val n = 10
                val gap = q.w * 0.02f
                val sw = (q.w * 0.8f - gap * (n - 1)) / n
                val x0 = q.w * 0.1f
                val t = q.h * 0.55f
                val sh = q.h * 0.22f
                val filled = Math.ceil(pct / 10.0).toInt()
                for (i in 0 until n) {
                    val l = x0 + i * (sw + gap)
                    c.rrect(l, t, l + sw, t + sh, sw * 0.3f, fillP(if (i < filled) col else track))
                }
                c.txt(label, q.cx, q.h * 0.86f, textP(dim, m * 0.1f))
            }
            4 -> { // вертикальная батарейка
                // Keep the cell inside its own column in tall, narrow widget profiles.
                val bw = minOf(q.w * 0.34f, q.h * 0.48f * 0.45f)
                val bh = bw / 0.45f
                val l = q.w * 0.10f
                val t = q.cy - bh / 2
                c.rrect(l + bw * 0.3f, t - m * 0.04f, l + bw * 0.7f, t, m * 0.015f, fillP(fg))
                c.rrect(l, t, l + bw, t + bh, bw * 0.2f, strokeP(fg, m * 0.03f))
                val pad = m * 0.04f
                val fh = (bh - 2 * pad) * f
                c.rrect(l + pad, t + bh - pad - fh, l + bw - pad, t + bh - pad, bw * 0.12f, fillP(col))
                c.txt("$pct%", q.w * 0.72f, q.cy - m * 0.06f, textP(fg, minOf(m * 0.30f, q.w * 0.30f), 1), q.w * 0.44f)
                c.txt(label, q.w * 0.72f, q.cy + m * 0.18f, textP(dim, minOf(m * 0.09f, q.w * 0.09f)), q.w * 0.44f)
            }
            5 -> { // круг и тонкое кольцо
                q.circleBg()
                val r = m * 0.38f
                ring(c, q.cx, q.cy, r, m * 0.04f, f, col, fg)
                c.txt("$pct", q.cx, q.cy - m * 0.02f, textP(fg, m * 0.3f, 1))
                c.txt(if (charging) "зарядка" else "%", q.cx, q.cy + m * 0.2f, textP(dim, m * 0.1f))
            }
            6 -> { // полукруглый датчик
                val r = m * 0.36f
                val cy0 = q.h * 0.64f
                val rect = RectF(q.cx - r, cy0 - r, q.cx + r, cy0 + r)
                c.drawArc(rect, 180f, 180f, false, strokeP(track, r * 0.22f))
                c.drawArc(rect, 180f, 180f * f, false, strokeP(col, r * 0.22f))
                c.txt("$pct%", q.cx, cy0 - r * 0.15f, textP(fg, m * 0.26f, 1))
                c.txt(label, q.cx, cy0 + m * 0.14f, textP(dim, m * 0.1f))
            }
            7 -> { // 20 точек
                c.txt("$pct%", q.cx, q.h * 0.3f, textP(fg, m * 0.3f, 1))
                val cols = 10
                val sp = q.w * 0.8f / cols
                val rr0 = sp * 0.3f
                val x0 = q.w * 0.1f + sp / 2
                val y0 = q.h * 0.58f
                val on = Math.round(pct / 5f)
                for (i in 0 until 20) {
                    c.drawCircle(x0 + (i % cols) * sp, y0 + (i / cols) * sp, rr0, fillP(if (i < on) col else track))
                }
            }
            8 -> { // капсула
                val bw = q.w * 0.84f
                val bh = m * 0.42f
                val l = q.cx - bw / 2
                val t = q.cy - bh / 2
                c.rrect(l, t, l + bw, t + bh, bh / 2, fillP(alphaOf(fg, 0.12f)))
                c.rrect(l, t, l + max(bh, bw * f), t + bh, bh / 2, fillP(col))
                c.txt("$pct%", q.cx, q.cy, textP(if (f > 0.5f) 0xFFFFFFFF.toInt() else fg, m * 0.22f, 2))
            }
            else -> { // жидкость в круге
                q.circleBg()
                val r = m * 0.4f
                val lvl = q.cy + r - 2 * r * f
                val layer = Bitmap.createBitmap(q.w.toInt().coerceAtLeast(2), q.h.toInt().coerceAtLeast(2), Bitmap.Config.ARGB_8888)
                val lc = Canvas(layer)
                val path = Path()
                path.moveTo(0f, q.h)
                path.lineTo(0f, lvl)
                var x = 0f
                while (x <= q.w) {
                    path.lineTo(x, lvl + sin((x / q.w * 3f * Math.PI.toFloat()).toDouble()).toFloat() * m * 0.025f)
                    x += 4f
                }
                path.lineTo(q.w, q.h)
                path.close()
                lc.drawPath(path, fillP(col))
                val mask = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_IN)
                    color = 0xFFFFFFFF.toInt()
                }
                lc.drawCircle(q.cx, q.cy, r, mask)
                c.drawBitmap(layer, 0f, 0f, null)
                layer.recycle()
                c.drawCircle(q.cx, q.cy, r, strokeP(alphaOf(fg, 0.5f), m * 0.015f))
                c.txt("$pct%", q.cx, q.cy, textP(fg, m * 0.22f, 2))
            }
        }
    }
}
