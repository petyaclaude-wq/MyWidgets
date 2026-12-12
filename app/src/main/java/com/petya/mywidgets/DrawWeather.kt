package com.petya.mywidgets

import android.graphics.Paint
import android.graphics.RectF
import java.util.Calendar
import kotlin.math.max
import kotlin.math.min

/** Погода, 10 вариантов. */
object DrawWeather {
    fun draw(q: Q, v: Int) {
        val w = Data.weather(q.ctx)
        val c = q.c
        val m = q.m
        val fg = q.t.fg
        val acc = q.t.accent
        val dim = alphaOf(fg, 0.7f)
        val kind = WxIcon.kind(w.code)
        val t = degs(w.temp)
        val left = Paint.Align.LEFT

        when (v) {
            0 -> { // город, крупный градус, иконка и описание
                val p = m * 0.1f
                c.txt(w.city, p, p + m * 0.05f, textP(fg, m * 0.1f, 2, left))
                c.txt("${w.temp}°", p, q.h * 0.42f, textP(fg, m * 0.36f, 1, left))
                WxIcon.draw(c, kind, p + m * 0.08f, q.h * 0.68f, m * 0.1f, q.t.bg)
                c.txt(w.desc, p + m * 0.22f, q.h * 0.66f, textP(dim, m * 0.085f, 0, left))
                c.txt("Макс ${w.hi}°  Мин ${w.lo}°", p, q.h * 0.85f, textP(dim, m * 0.085f, 0, left))
            }
            1 -> { // градус слева, иконка справа
                c.txt(t, q.w * 0.08f, q.h * 0.38f, textP(fg, m * 0.34f, 1, left), q.w * 0.52f)
                WxIcon.draw(c, kind, q.w * 0.76f, q.h * 0.36f, m * 0.22f, q.t.bg)
                c.txt(w.desc, q.w * 0.08f, q.h * 0.64f, textP(fg, m * 0.095f, 2, left))
                c.txt("${w.hi}° / ${w.lo}°   ${w.city}", q.w * 0.08f, q.h * 0.8f, textP(dim, m * 0.085f, 0, left), q.w * 0.82f)
            }
            2 -> { // почасовой прогноз
                c.txt(w.city, q.w * 0.07f, q.h * 0.14f, textP(dim, m * 0.09f, 2, left))
                c.txt(t, q.w * 0.07f, q.h * 0.34f, textP(fg, m * 0.22f, 1, left))
                WxIcon.draw(c, kind, q.w * 0.88f, q.h * 0.26f, m * 0.12f, q.t.bg)
                val hours = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
                val n = min(5, min(w.hTemp.size, w.hCode.size))
                val col = q.w / max(n, 1)
                for (i in 0 until n) {
                    val x = col * (i + 0.5f)
                    c.txt(two((hours + i + 1) % 24), x, q.h * 0.58f, textP(dim, m * 0.075f))
                    WxIcon.draw(c, WxIcon.kind(w.hCode[i]), x, q.h * 0.74f, min(col * 0.28f, m * 0.09f), q.t.bg)
                    c.txt("${w.hTemp[i]}°", x, q.h * 0.9f, textP(fg, m * 0.085f, 2))
                }
            }
            3 -> { // круг с иконкой
                q.circleBg()
                WxIcon.draw(c, kind, q.cx, q.h * 0.33f, m * 0.17f, q.t.bg)
                c.txt(t, q.cx, q.h * 0.58f, textP(fg, m * 0.22f, 1))
                c.txt(w.desc, q.cx, q.h * 0.76f, textP(dim, m * 0.07f))
            }
            4 -> { // минимализм
                c.txt(w.city, q.cx, q.h * 0.2f, textP(dim, m * 0.09f, 2))
                c.txt("${w.temp}°", q.cx, q.cy, textP(fg, m * 0.46f, 1))
                c.txt(w.desc, q.cx, q.h * 0.8f, textP(dim, m * 0.09f))
            }
            5 -> { // температура и три показателя
                c.txt(t, q.w * 0.08f, q.h * 0.3f, textP(fg, m * 0.3f, 1, left), q.w * 0.56f)
                WxIcon.draw(c, kind, q.w * 0.8f, q.h * 0.28f, m * 0.17f, q.t.bg)
                val col = q.w / 3f
                val items = listOf("ощущ." to "${w.feels}°", "влажн." to "${w.hum}%", "ветер" to "${w.wind} м/с")
                for ((i, it) in items.withIndex()) {
                    val x = col * (i + 0.5f)
                    c.rrect(col * i + m * 0.03f, q.h * 0.55f, col * (i + 1) - m * 0.03f, q.h * 0.9f, m * 0.08f, fillP(alphaOf(fg, 0.1f)))
                    c.txt(it.first, x, q.h * 0.64f, textP(dim, m * 0.065f))
                    c.txt(it.second, x, q.h * 0.78f, textP(fg, m * 0.1f, 2))
                }
            }
            6 -> { // большая иконка
                WxIcon.draw(c, kind, q.cx, q.h * 0.36f, m * 0.28f, q.t.bg)
                c.txt(t, q.cx, q.h * 0.72f, textP(fg, m * 0.24f, 1))
                c.txt(w.city, q.cx, q.h * 0.9f, textP(dim, m * 0.085f, 2))
            }
            7 -> { // цветная панель слева
                val pw = q.w * 0.42f
                c.rrect(m * 0.05f, m * 0.05f, pw, q.h - m * 0.05f, m * 0.12f, fillP(acc))
                WxIcon.draw(c, kind, pw / 2f, q.h * 0.36f, m * 0.17f, acc)
                c.txt(t, pw / 2f, q.h * 0.7f, textP(0xFFFFFFFF.toInt(), m * 0.2f, 2))
                val x = pw + m * 0.08f
                c.txt(w.city, x, q.h * 0.3f, textP(fg, m * 0.1f, 2, left), q.w - x - m * 0.06f)
                c.txt(w.desc, x, q.h * 0.46f, textP(dim, m * 0.08f, 0, left), q.w - x - m * 0.06f)
                c.txt("макс ${w.hi}°", x, q.h * 0.64f, textP(fg, m * 0.085f, 0, left), q.w - x - m * 0.06f)
                c.txt("мин ${w.lo}°", x, q.h * 0.78f, textP(fg, m * 0.085f, 0, left), q.w - x - m * 0.06f)
            }
            8 -> { // шкала от мин до макс
                c.txt(w.city, q.cx, q.h * 0.16f, textP(dim, m * 0.09f, 2))
                c.txt(t, q.cx, q.h * 0.4f, textP(fg, m * 0.3f, 1))
                val bw = q.w * 0.74f
                val l = q.cx - bw / 2
                val y = q.h * 0.68f
                val bh = m * 0.06f
                c.rrect(l, y - bh / 2, l + bw, y + bh / 2, bh / 2, fillP(alphaOf(fg, 0.15f)))
                val span = max(1, w.hi - w.lo)
                val pos = ((w.temp - w.lo).toFloat() / span).coerceIn(0f, 1f)
                c.drawCircle(l + bw * pos, y, bh * 0.9f, fillP(acc))
                c.txt("${w.lo}°", l, y + m * 0.14f, textP(dim, m * 0.08f))
                c.txt("${w.hi}°", l + bw, y + m * 0.14f, textP(dim, m * 0.08f))
            }
            else -> { // дата и погода
                val cal = Calendar.getInstance()
                c.txt("${cal.get(Calendar.DAY_OF_MONTH)}", q.w * 0.08f, q.h * 0.4f, textP(fg, m * 0.42f, 1, left))
                c.txt(DAYS_FULL[dowMon(cal)], q.w * 0.08f, q.h * 0.72f, textP(acc, m * 0.1f, 2, left), q.w * 0.48f)
                WxIcon.draw(c, kind, q.w * 0.76f, q.h * 0.32f, m * 0.17f, q.t.bg)
                c.txt(t, q.w * 0.76f, q.h * 0.64f, textP(fg, m * 0.2f, 2))
                c.txt(w.city, q.w * 0.76f, q.h * 0.82f, textP(dim, m * 0.07f))
            }
        }
    }
}
