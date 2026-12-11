package com.petya.mywidgets

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

/** Рисует виджет из библиотеки: тип + номер варианта (0..19). */
object LibRender {
    private const val MAX_PIXELS = 450_000f

    fun theme(ctx: Context, id: Int, type: Int, v: Int): Theme {
        val base = Library.theme(type, v)
        if (id == 0 || !Store.has(ctx, "color_$id")) return base
        val bg = Store.colorOf(ctx, id, base.bg)
        val solid = Color.alpha(bg) >= 0x80
        val fg = if (!solid || lum(bg) >= 0.5f) 0xFF1F2937.toInt() else 0xFFFFFFFF.toInt()
        return Theme(bg, fg, base.accent)
    }

    fun pixelSize(ctx: Context, wdp: Int, hdp: Int): Pair<Int, Int> {
        val d = ctx.resources.displayMetrics.density
        val w0 = wdp * d
        val h0 = hdp * d
        val s = min(1f, sqrt(MAX_PIXELS / (w0 * h0)))
        return max(2, (w0 * s).toInt()) to max(2, (h0 * s).toInt())
    }

    private fun applySecondStyle(q: Q, style: Int) {
        val c = q.c; val m = q.m; val fg = q.t.fg; val a = q.t.accent
        val inset = m * (0.035f + (style % 3) * 0.012f)
        when (style % 10) {
            0 -> c.rrect(inset,inset,q.w-inset,q.h-inset,m*0.11f,strokeP(alphaOf(fg,0.42f),m*0.018f))
            1 -> { for (i in 0..2) c.drawCircle(q.w-inset-m*0.08f, inset+m*0.08f+i*m*0.09f, m*0.018f, fillP(a)) }
            2 -> { c.rrect(inset,inset,q.w*0.28f,inset+m*0.045f,m*0.02f,fillP(a)); c.rrect(q.w*0.72f,q.h-inset-m*0.045f,q.w-inset,q.h-inset,m*0.02f,fillP(a)) }
            3 -> { c.drawCircle(inset+m*0.09f,inset+m*0.09f,m*0.055f,fillP(alphaOf(a,0.22f))); c.drawCircle(q.w-inset-m*0.09f,q.h-inset-m*0.09f,m*0.055f,fillP(alphaOf(a,0.22f))) }
            4 -> c.rrect(inset,q.h-inset-m*0.055f,q.w-inset,q.h-inset,m*0.025f,fillP(a))
            5 -> c.rrect(inset,inset,q.w-inset,q.h-inset,m*0.14f,strokeP(alphaOf(a,0.55f),m*0.035f))
            6 -> { c.drawLine(inset,inset+m*0.06f,q.w-inset,inset+m*0.06f,strokeP(alphaOf(fg,0.25f),m*0.012f)); c.drawLine(inset,q.h-inset-m*0.06f,q.w-inset,q.h-inset-m*0.06f,strokeP(alphaOf(fg,0.25f),m*0.012f)) }
            7 -> { val r=m*0.025f; for(i in 0..4) c.drawCircle(inset+r+i*r*2,inset+r,r,fillP(a)) }
            8 -> c.rrect(inset,inset,q.w*0.38f,inset+m*0.035f,m*0.02f,fillP(a))
            else -> { c.rrect(inset,inset,q.w-inset,q.h-inset,m*0.08f,strokeP(alphaOf(fg,0.2f),m*0.008f)); c.drawCircle(q.w-inset-m*0.05f,q.h-inset-m*0.05f,m*0.025f,fillP(a)) }
        }
    }

    fun render(ctx: Context, id: Int, type: Int, v: Int, wdp: Int, hdp: Int): Bitmap {
        val d = ctx.resources.displayMetrics.density
        val (wi, hi) = pixelSize(ctx, wdp, hdp)
        val s = wi / (wdp * d)
        val bmp = Bitmap.createBitmap(wi, hi, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val th = theme(ctx, id, type, v)
        val q = Q(ctx, id, c, wi.toFloat(), hi.toFloat(), th)
        c.rrect(0f, 0f, q.w, q.h, 22f * d * s, fillP(th.bg))
        when (type) {
            Library.T_BATTERY -> DrawBattery.draw(q, v % 10)
            Library.T_CLOCK -> DrawClock.draw(q, v % 10)
            Library.T_ANALOG -> DrawAnalog.draw(q, v % 10)
            Library.T_WEATHER -> DrawWeather.draw(q, v % 10)
            Library.T_CALENDAR -> DrawCalendar.draw(q, v % 10)
            Library.T_PHOTO -> DrawPhoto.draw(q, v % 10)
            Library.T_NOTE -> DrawNote.draw(q, v % 10)
            Library.T_DAYS -> DrawDays.draw(q, v % 10)
            Library.T_FOLDER -> DrawFolder.draw(q, v)
            in Library.T_APPS..Library.T_FOCUS -> DrawExtra.draw(q, type, v % 10)
        }
        if (v >= 10 && type != Library.T_FOLDER) applySecondStyle(q, v - 10)
        return bmp
    }
}
