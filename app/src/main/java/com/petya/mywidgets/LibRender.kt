package com.petya.mywidgets

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import android.os.BatteryManager
import android.os.Environment
import android.os.StatFs
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import kotlin.math.PI
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

/** Рисует подложку виджета нужной формы и, для «рисованных» типов, ещё и содержимое. */
object LibRender {

    private const val MAX_PIXELS = 450_000f

    fun bitmap(
        ctx: Context, type: Int, shape: Int, pal: Library.Pal, wdp: Int, hdp: Int
    ): Bitmap {
        val d = ctx.resources.displayMetrics.density
        val w0 = wdp * d
        val h0 = hdp * d
        val s = min(1f, sqrt(MAX_PIXELS / (w0 * h0)))
        val wi = (w0 * s).toInt().coerceAtLeast(2)
        val hi = (h0 * s).toInt().coerceAtLeast(2)

        val bmp = Bitmap.createBitmap(wi, hi, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        p.color = pal.bg
        c.drawPath(Shapes.path(shape, wi.toFloat(), hi.toFloat(), 22f * d * s), p)

        val ins = Shapes.inset[shape.coerceIn(0, Shapes.inset.size - 1)]
        val m = min(wi, hi).toFloat()
        val area = if (shape == 1 || shape == 5) {
            val side = m * (1f - 2f * ins)
            RectF((wi - side) / 2f, (hi - side) / 2f, (wi + side) / 2f, (hi + side) / 2f)
        } else {
            RectF(wi * ins, hi * ins, wi * (1f - ins), hi * (1f - ins))
        }
        val inv = pal.bg or 0xFF000000.toInt()
        when (type) {
            Library.T_CALENDAR -> calendar(c, area, pal.fg, inv)
            Library.T_BATTERY -> battery(ctx, c, area, pal.fg)
            Library.T_STORAGE -> storage(c, area, pal.fg)
            Library.T_DAY -> dayRing(c, area, pal.fg)
            Library.T_YEAR -> yearBar(c, area, pal.fg)
            Library.T_MOON -> moon(c, area, pal.fg)
            Library.T_WEEK -> week(c, area, pal.fg, inv)
            Library.T_ANALOG -> ticks(c, area, pal.fg)
        }
        return bmp
    }

    // ---------- помощники ----------

    private fun txt(color: Int, size: Float, light: Boolean = false, alpha: Int = 255): Paint =
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = (color and 0x00FFFFFF) or (alpha shl 24)
            textSize = size
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(if (light) "sans-serif-light" else "sans-serif", Typeface.NORMAL)
        }

    private fun Canvas.textAt(t: String, cx: Float, cy: Float, p: Paint) {
        drawText(t, cx, cy - (p.ascent() + p.descent()) / 2f, p)
    }

    private fun ring(c: Canvas, cx: Float, cy: Float, r: Float, stroke: Float, frac: Float, color: Int) {
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = stroke
            strokeCap = Paint.Cap.ROUND
        }
        val rect = RectF(cx - r, cy - r, cx + r, cy + r)
        p.color = (color and 0x00FFFFFF) or (0x33 shl 24)
        c.drawArc(rect, 0f, 360f, false, p)
        p.color = color
        if (frac > 0f) c.drawArc(rect, -90f, 360f * frac.coerceIn(0f, 1f), false, p)
    }

    private fun ringWidget(c: Canvas, a: RectF, fg: Int, frac: Float, big: String, small: String) {
        val r = min(a.width(), a.height()) * 0.40f
        ring(c, a.centerX(), a.centerY(), r, r * 0.17f, frac, fg)
        c.textAt(big, a.centerX(), a.centerY() - r * 0.08f, txt(fg, r * 0.58f, true))
        c.textAt(small, a.centerX(), a.centerY() + r * 0.45f, txt(fg, r * 0.2f, false, 0xAA))
    }

    // ---------- батарея, память, день ----------

    private fun battery(ctx: Context, c: Canvas, a: RectF, fg: Int) {
        val i = ctx.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val level = i?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = i?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
        val status = i?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
        val charging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
            status == BatteryManager.BATTERY_STATUS_FULL
        val pct = if (level >= 0 && scale > 0) level * 100 / scale else 0
        ringWidget(c, a, fg, pct / 100f, "$pct%", if (charging) "зарядка" else "заряд")
    }

    private fun storage(c: Canvas, a: RectF, fg: Int) {
        val st = StatFs(Environment.getDataDirectory().path)
        val total = st.blockCountLong * st.blockSizeLong
        val free = st.availableBlocksLong * st.blockSizeLong
        val used = if (total > 0) 1f - free.toFloat() / total else 0f
        val gb = free / 1_073_741_824L
        ringWidget(c, a, fg, used, "$gb ГБ", "свободно")
    }

    private fun dayRing(c: Canvas, a: RectF, fg: Int) {
        val cal = Calendar.getInstance()
        val sec = cal.get(Calendar.HOUR_OF_DAY) * 3600 + cal.get(Calendar.MINUTE) * 60
        val frac = sec / 86400f
        ringWidget(c, a, fg, frac, "${(frac * 100).toInt()}%", "дня прошло")
    }

    // ---------- год ----------

    private fun yearBar(c: Canvas, a: RectF, fg: Int) {
        val cal = Calendar.getInstance()
        val frac = cal.get(Calendar.DAY_OF_YEAR).toFloat() / cal.getActualMaximum(Calendar.DAY_OF_YEAR)
        val big = min(a.width() * 0.3f, a.height() * 0.42f)
        c.textAt("${(frac * 100).toInt()}%", a.centerX(), a.centerY() - a.height() * 0.12f, txt(fg, big, true))
        c.textAt("${cal.get(Calendar.YEAR)} год", a.centerX(), a.centerY() + a.height() * 0.12f, txt(fg, big * 0.3f, false, 0xAA))
        val bh = a.height() * 0.07f
        val left = a.left + a.width() * 0.06f
        val right = a.right - a.width() * 0.06f
        val y = a.centerY() + a.height() * 0.30f
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        p.color = (fg and 0x00FFFFFF) or (0x33 shl 24)
        c.drawRoundRect(RectF(left, y - bh, right, y + bh), bh, bh, p)
        p.color = fg
        c.drawRoundRect(RectF(left, y - bh, left + (right - left) * frac, y + bh), bh, bh, p)
    }

    // ---------- луна ----------

    private fun moon(c: Canvas, a: RectF, fg: Int) {
        val days = (System.currentTimeMillis() - 947182440000L) / 86400000.0
        val syn = 29.530588853
        val ph = ((days % syn) + syn) % syn / syn
        val cx = a.centerX()
        val cy = a.centerY()
        val r = min(a.width(), a.height()) * 0.42f

        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        p.color = (fg and 0x00FFFFFF) or (0x40 shl 24)
        c.drawCircle(cx, cy, r, p)

        val s = if (ph < 0.5) 1f else -1f
        val k = cos(2 * PI * ph).toFloat()
        val path = Path()
        val steps = 60
        for (i in 0..steps) {
            val t = -PI / 2 + PI * i / steps
            val x = cx + s * r * cos(t).toFloat()
            val y = cy + r * sin(t).toFloat()
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        for (i in steps downTo 0) {
            val t = -PI / 2 + PI * i / steps
            path.lineTo(cx + s * r * k * cos(t).toFloat(), cy + r * sin(t).toFloat())
        }
        path.close()
        p.color = fg
        c.drawPath(path, p)
    }

    // ---------- календарь ----------

    private fun calendar(c: Canvas, a: RectF, fg: Int, inv: Int) {
        val cal = Calendar.getInstance()
        val today = cal.get(Calendar.DAY_OF_MONTH)
        val title = SimpleDateFormat("LLLL yyyy", Locale.getDefault()).format(cal.time)
            .replaceFirstChar { it.uppercase() }
        cal.set(Calendar.DAY_OF_MONTH, 1)
        val first = (cal.get(Calendar.DAY_OF_WEEK) + 5) % 7
        val days = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
        val rows = ceil((first + days) / 7.0).toInt()

        val th = a.height() * 0.15f
        val hh = a.height() * 0.11f
        val cw = a.width() / 7f
        val ch = (a.height() - th - hh) / rows
        c.textAt(title, a.centerX(), a.top + th / 2f, txt(fg, th * 0.62f))
        val heads = listOf("Пн", "Вт", "Ср", "Чт", "Пт", "Сб", "Вс")
        val hp = txt(fg, hh * 0.62f, false, 0x99)
        for (i in 0 until 7) c.textAt(heads[i], a.left + cw * (i + 0.5f), a.top + th + hh / 2f, hp)

        val dp = txt(fg, min(cw, ch) * 0.5f)
        val tp = txt(inv, min(cw, ch) * 0.5f)
        val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = fg }
        for (d in 1..days) {
            val idx = first + d - 1
            val cx = a.left + cw * (idx % 7 + 0.5f)
            val cy = a.top + th + hh + ch * (idx / 7 + 0.5f)
            if (d == today) {
                c.drawCircle(cx, cy, min(cw, ch) * 0.46f, fill)
                c.textAt("$d", cx, cy, tp)
            } else {
                c.textAt("$d", cx, cy, dp)
            }
        }
    }

    // ---------- неделя ----------

    private fun week(c: Canvas, a: RectF, fg: Int, inv: Int) {
        val cal = Calendar.getInstance()
        val today = cal.get(Calendar.DAY_OF_YEAR)
        cal.add(Calendar.DAY_OF_MONTH, -((cal.get(Calendar.DAY_OF_WEEK) + 5) % 7))
        val letters = listOf("Пн", "Вт", "Ср", "Чт", "Пт", "Сб", "Вс")
        val cell = a.width() / 7f
        val r = min(cell * 0.42f, a.height() * 0.22f)
        val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = fg }
        for (i in 0 until 7) {
            val cx = a.left + cell * (i + 0.5f)
            val isToday = cal.get(Calendar.DAY_OF_YEAR) == today
            c.textAt(letters[i], cx, a.centerY() - r * 1.25f, txt(fg, r * 0.6f, false, 0x99))
            val cy = a.centerY() + r * 0.55f
            if (isToday) {
                c.drawCircle(cx, cy, r, fill)
                c.textAt("${cal.get(Calendar.DAY_OF_MONTH)}", cx, cy, txt(inv, r * 0.9f))
            } else {
                c.textAt("${cal.get(Calendar.DAY_OF_MONTH)}", cx, cy, txt(fg, r * 0.9f))
            }
            cal.add(Calendar.DAY_OF_MONTH, 1)
        }
    }

    // ---------- циферблат под стрелки ----------

    private fun ticks(c: Canvas, a: RectF, fg: Int) {
        val cx = a.centerX()
        val cy = a.centerY()
        val r = min(a.width(), a.height()) / 2f * 0.96f
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = fg
            strokeCap = Paint.Cap.ROUND
        }
        for (k in 0 until 12) {
            val ang = PI * 2 * k / 12
            val long = k % 3 == 0
            val r1 = if (long) r * 0.80f else r * 0.88f
            p.strokeWidth = if (long) r * 0.045f else r * 0.025f
            c.drawLine(
                cx + (r1 * sin(ang)).toFloat(), cy - (r1 * cos(ang)).toFloat(),
                cx + (r * sin(ang)).toFloat(), cy - (r * cos(ang)).toFloat(), p
            )
        }
    }
}
