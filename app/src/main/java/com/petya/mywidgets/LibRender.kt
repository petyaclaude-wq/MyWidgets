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

    fun render(ctx: Context, id: Int, type: Int, v: Int, wdp: Int, hdp: Int): Bitmap {
        val d = ctx.resources.displayMetrics.density
        val (wi, hi) = pixelSize(ctx, wdp, hdp)
        val s = wi / (wdp * d)
        val bmp = Bitmap.createBitmap(wi, hi, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val th = theme(ctx, id, type, v)
        val q = Q(ctx, id, c, wi.toFloat(), hi.toFloat(), th)
        c.rrect(0f, 0f, q.w, q.h, 22f * d * s, fillP(th.bg))
        when {
            type == Library.T_FOLDER -> DrawFolder.draw(q, v.coerceIn(0, 19))
            type == Library.T_APPS -> DrawExtra.draw(q, type, v.coerceIn(0, 19)) // совместимость со старыми виджетами
            type in Library.T_STORAGE..Library.T_FOCUS -> DrawExtended.draw(q, type, v.coerceIn(0, 19))
            v in 10..19 -> DrawExtended.draw(q, type, v)
            type == Library.T_BATTERY -> DrawBattery.draw(q, v.coerceIn(0, 9))
            type == Library.T_CLOCK -> DrawClock.draw(q, v.coerceIn(0, 9))
            type == Library.T_ANALOG -> DrawAnalog.draw(q, v.coerceIn(0, 9))
            type == Library.T_WEATHER -> DrawWeather.draw(q, v.coerceIn(0, 9))
            type == Library.T_CALENDAR -> DrawCalendar.draw(q, v.coerceIn(0, 9))
            type == Library.T_PHOTO -> DrawPhoto.draw(q, v.coerceIn(0, 9))
            type == Library.T_NOTE -> DrawNote.draw(q, v.coerceIn(0, 9))
            type == Library.T_DAYS -> DrawDays.draw(q, v.coerceIn(0, 9))
        }
        return bmp
    }
}
