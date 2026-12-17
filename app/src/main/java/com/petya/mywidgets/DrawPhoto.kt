package com.petya.mywidgets

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RadialGradient
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import java.util.Calendar
import kotlin.math.max
import kotlin.math.min

/** Фотовиджет, 10 вариантов. Фото берётся кнопкой «Фото» у виджета. */
object DrawPhoto {

    private fun photoInto(
        q: Q, bmp: Bitmap?, l: Float, t: Float, r: Float, b: Float, rad: Float, circle: Boolean = false
    ) {
        val w = (r - l).toInt().coerceAtLeast(2)
        val h = (b - t).toInt().coerceAtLeast(2)
        val layer = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val lc = Canvas(layer)
        val mask = Paint(Paint.ANTI_ALIAS_FLAG)
        if (circle) lc.drawCircle(w / 2f, h / 2f, min(w, h) / 2f, mask)
        else lc.drawRoundRect(RectF(0f, 0f, w.toFloat(), h.toFloat()), rad, rad, mask)
        mask.xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC_IN)
        if (bmp != null) {
            val k = max(w / bmp.width.toFloat(), h / bmp.height.toFloat())
            val sw = w / k
            val sh = h / k
            val sx = (bmp.width - sw) / 2f
            val sy = (bmp.height - sh) / 2f
            lc.drawBitmap(bmp, Rect(sx.toInt(), sy.toInt(), (sx + sw).toInt(), (sy + sh).toInt()), RectF(0f, 0f, w.toFloat(), h.toFloat()), mask)
        } else {
            mask.shader = LinearGradient(0f, 0f, w.toFloat(), h.toFloat(), 0xFF6D83C4.toInt(), 0xFFE8A4C9.toInt(), Shader.TileMode.CLAMP)
            lc.drawRect(0f, 0f, w.toFloat(), h.toFloat(), mask)
        }
        q.c.drawBitmap(layer, l, t, null)
        layer.recycle()
    }

    fun draw(q: Q, v: Int) {
        val f = Store.bgFile(q.ctx, q.id)
        val bmp: Bitmap? = if (q.id != 0 && f.exists()) SafeBitmap.decodeSampled(f, 1600) else null
        val c = q.c
        val m = q.m
        val fg = q.t.fg
        val white = 0xFFFFFFFF.toInt()
        val pad = m * 0.07f
        val cal = Calendar.getInstance()
        val day = cal.get(Calendar.DAY_OF_MONTH)
        val dateText = "$day ${MONTHS_GEN[cal.get(Calendar.MONTH)]}"
        val big = m * 0.14f

        when (v) {
            0 -> { q.clear(); photoInto(q, bmp, 0f, 0f, q.w, q.h, big) }
            1 -> { // полароид
                photoInto(q, bmp, pad, pad, q.w - pad, q.h * 0.78f, m * 0.04f)
                c.txt(dateText, q.cx, q.h * 0.89f, textP(fg, m * 0.1f, 1))
            }
            2 -> photoInto(q, bmp, q.cx - m * 0.42f, q.cy - m * 0.42f, q.cx + m * 0.42f, q.cy + m * 0.42f, 0f, true)
            3 -> photoInto(q, bmp, m * 0.09f, m * 0.09f, q.w - m * 0.09f, q.h - m * 0.09f, m * 0.08f)
            4 -> { // фото и панель с датой
                photoInto(q, bmp, pad, pad, q.w * 0.6f, q.h - pad, m * 0.09f)
                val x = q.w * 0.8f
                c.txt("$day", x, q.h * 0.42f, textP(fg, m * 0.3f, 1))
                c.txt(MONTHS_GEN[cal.get(Calendar.MONTH)], x, q.h * 0.64f, textP(q.t.accent, m * 0.09f, 2))
                c.txt(DAYS_SHORT[dowMon(cal)], x, q.h * 0.76f, textP(alphaOf(fg, 0.6f), m * 0.09f))
            }
            5 -> { // фото и плашка с временем
                q.clear()
                photoInto(q, bmp, 0f, 0f, q.w, q.h, big)
                val tw = m * 0.42f
                c.rrect(pad, q.h - pad - m * 0.18f, pad + tw, q.h - pad, m * 0.09f, fillP(0x66000000))
                c.txt("${two(cal.get(Calendar.HOUR_OF_DAY))}:${two(cal.get(Calendar.MINUTE))}", pad + tw / 2, q.h - pad - m * 0.09f, textP(white, m * 0.11f, 2))
            }
            6 -> { // плёнка
                q.clear()
                c.rrect(0f, 0f, q.w, q.h, big, fillP(0xFF141414.toInt()))
                val holes = 9
                val hs = q.w / holes
                for (i in 0 until holes) {
                    c.rrect(i * hs + hs * 0.3f, q.h * 0.04f, i * hs + hs * 0.7f, q.h * 0.04f + q.h * 0.07f, 3f, fillP(0xFFE5E5E5.toInt()))
                    c.rrect(i * hs + hs * 0.3f, q.h * 0.89f, i * hs + hs * 0.7f, q.h * 0.96f, 3f, fillP(0xFFE5E5E5.toInt()))
                }
                photoInto(q, bmp, q.w * 0.06f, q.h * 0.16f, q.w * 0.94f, q.h * 0.84f, m * 0.03f)
            }
            7 -> { // наклонённая карточка со скотчем
                c.save()
                c.rotate(-6f, q.cx, q.cy)
                c.rrect(m * 0.1f, m * 0.1f, q.w - m * 0.1f, q.h - m * 0.1f, m * 0.04f, fillP(white))
                photoInto(q, bmp, m * 0.14f, m * 0.14f, q.w - m * 0.14f, q.h - m * 0.14f - m * 0.1f, m * 0.02f)
                c.rrect(q.cx - m * 0.14f, m * 0.04f, q.cx + m * 0.14f, m * 0.14f, 3f, fillP(alphaOf(q.t.accent, 0.75f)))
                c.restore()
            }
            8 -> { // марка с зубчиками
                c.rrect(pad, pad, q.w - pad, q.h - pad, 4f, fillP(white))
                val n = 12
                val rr = m * 0.022f
                for (i in 0..n) {
                    val x = pad + (q.w - 2 * pad) * i / n
                    c.drawCircle(x, pad, rr, fillP(q.t.bg))
                    c.drawCircle(x, q.h - pad, rr, fillP(q.t.bg))
                    val y = pad + (q.h - 2 * pad) * i / n
                    c.drawCircle(pad, y, rr, fillP(q.t.bg))
                    c.drawCircle(q.w - pad, y, rr, fillP(q.t.bg))
                }
                photoInto(q, bmp, pad * 2f, pad * 2f, q.w - pad * 2f, q.h - pad * 2f, 2f)
            }
            else -> { // виньетка с датой
                q.clear()
                photoInto(q, bmp, 0f, 0f, q.w, q.h, big)
                val vp = Paint(Paint.ANTI_ALIAS_FLAG)
                vp.shader = RadialGradient(q.cx, q.cy, max(q.w, q.h) * 0.7f, 0x00000000, 0xAA000000.toInt(), Shader.TileMode.CLAMP)
                c.drawRoundRect(RectF(0f, 0f, q.w, q.h), big, big, vp)
                c.txt(dateText, q.cx, q.h * 0.82f, textP(white, m * 0.12f, 1))
            }
        }
        if (bmp == null && q.id != 0) {
            c.txt("Выбери фото", q.cx, q.cy, textP(alphaOf(white, 0.9f), m * 0.09f, 2))
        }
        bmp?.recycle()
    }
}
