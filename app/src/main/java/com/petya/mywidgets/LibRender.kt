package com.petya.mywidgets

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.RectF
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

/** Рисует виджет из библиотеки: тип + номер варианта (0..19). */
object LibRender {
    private const val MAX_PIXELS = 450_000f

    fun theme(ctx: Context, id: Int, type: Int, v: Int): Theme {
        val base = Library.theme(type, v)
        if (id == 0) return base
        val globalBg = Store.colorOf(ctx, id, base.bg)
        val bg = Store.num(ctx, "elem_bg_color_$id", globalBg)
        val hasCustomBg = Store.has(ctx, "elem_bg_color_$id") || Store.has(ctx, "color_$id")
        val solid = Color.alpha(bg) >= 0x80
        val contrastFg = if (!solid || lum(bg) >= 0.5f) 0xFF1F2937.toInt() else 0xFFFFFFFF.toInt()
        val defaultFg = if (hasCustomBg) contrastFg else base.fg
        val fg = Store.num(ctx, "elem_text_color_$id", defaultFg)
        val accent = Store.num(ctx, "elem_icon_color_$id", base.accent)
        val opacity = Store.num(ctx, "elem_bg_alpha_$id", 100).coerceIn(15, 100) / 100f
        return Theme(alphaOf(bg, opacity), fg, accent)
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
        // Music uses a separate 42dp remote-control strip at the bottom of its widget layout.
        val reservedBottom = if (type == Library.T_MUSIC) min(42f * d * s, hi * 0.38f) else 0f
        val q = Q(ctx, id, c, wi.toFloat(), hi.toFloat(), th, reservedBottom)
        val radius = Store.num(ctx, "elem_radius_$id", 22).coerceIn(6, 40) * d * s
        if (Store.num(ctx, "elem_shadow_$id", 0) == 1) {
            val shadow = fillP(alphaOf(Color.BLACK, .32f)).apply {
                setShadowLayer(7f * d * s, 0f, 2.5f * d * s, alphaOf(Color.BLACK, .28f))
            }
            c.drawRoundRect(RectF(3f * d * s, 3f * d * s, q.w - 3f * d * s, q.h - 3f * d * s), radius, radius, shadow)
            shadow.clearShadowLayer()
        }
        c.rrect(0f, 0f, q.w, q.h, radius, fillP(th.bg))
        val previousTextScale = WidgetTextScale.enter(
            Store.num(ctx, "elem_text_scale_$id", 100).coerceIn(75, 135) / 100f
        )
        try {
            when {
                type == Library.T_MUSIC -> DrawMusic.draw(q, v.coerceIn(0, 19), MusicSessions.snapshot(ctx))
                type == Library.T_INTERNET -> DrawNetwork.draw(q, v.coerceIn(0, 19), NetworkStats.snapshot(ctx))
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
        } finally {
            WidgetTextScale.restore(previousTextScale)
        }
        val border = Store.num(ctx, "elem_border_width_$id", 0).coerceIn(0, 6) * d * s
        if (border > 0f) {
            val borderColor = Store.num(ctx, "elem_border_color_$id", th.accent)
            c.drawRoundRect(RectF(border / 2f, border / 2f, q.w - border / 2f, q.h - border / 2f),
                max(0f, radius - border / 2f), max(0f, radius - border / 2f),
                android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                    color = borderColor
                    style = android.graphics.Paint.Style.STROKE
                    strokeWidth = border
                })
        }
        return bmp
    }
}
