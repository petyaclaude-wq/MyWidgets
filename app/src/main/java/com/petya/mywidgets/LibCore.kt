package com.petya.mywidgets

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.PointF
import android.graphics.PorterDuff
import android.graphics.RectF
import android.graphics.Typeface
import android.os.BatteryManager
import java.util.Calendar
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.cos

/** Per-widget text scale for one synchronous bitmap render. */
object WidgetTextScale {
    private val local = ThreadLocal<Float>()

    fun current(): Float = (local.get() ?: 1f).coerceIn(0.75f, 1.35f)

    fun enter(value: Float): Float {
        val previous = current()
        local.set(value.coerceIn(0.75f, 1.35f))
        return previous
    }

    fun restore(previous: Float) {
        local.set(previous)
    }
}

class Theme(val bg: Int, val fg: Int, val accent: Int)

/** Всё, что нужно рисовальщику одного виджета. */
class Q(
    val ctx: Context, val id: Int, val c: Canvas,
    val w: Float, val h: Float, val t: Theme,
    val reservedBottom: Float = 0f
) {
    val contentH = (h - reservedBottom).coerceAtLeast(1f)
    val m = min(w, contentH)
    val cx = w / 2f
    val cy = contentH / 2f

    fun clear() = c.drawColor(0, PorterDuff.Mode.CLEAR)

    fun circleBg() {
        clear()
        c.drawCircle(cx, cy, m / 2f, fillP(t.bg))
    }
}

fun fillP(color: Int): Paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color }

fun strokeP(color: Int, w: Float): Paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
    style = Paint.Style.STROKE
    strokeWidth = w
    this.color = color
    strokeCap = Paint.Cap.ROUND
    strokeJoin = Paint.Join.ROUND
}

/** weight: 0 обычный, 1 тонкий, 2 средний, 3 жирный */
fun textP(color: Int, size: Float, weight: Int = 0, align: Paint.Align = Paint.Align.CENTER): Paint =
    Paint(Paint.ANTI_ALIAS_FLAG).apply {
        this.color = color
        textSize = size * WidgetTextScale.current()
        textAlign = align
        typeface = when (weight) {
            1 -> Typeface.create("sans-serif-light", Typeface.NORMAL)
            2 -> Typeface.create("sans-serif-medium", Typeface.NORMAL)
            3 -> Typeface.create("sans-serif", Typeface.BOLD)
            else -> Typeface.create("sans-serif", Typeface.NORMAL)
        }
    }

/** Текст, вертикально центрированный по y; длинные подписи автоматически вписываются в макет. */
fun Canvas.txt(s: String, x: Float, y: Float, p: Paint, requestedMaxWidth: Float? = null) {
    if (s.isEmpty()) return
    val paint = Paint(p)
    val cw = width.toFloat().coerceAtLeast(1f)
    val ch = height.toFloat().coerceAtLeast(1f)
    val margin = cw * 0.035f
    val hardMaxWidth = (cw - margin * 2f).coerceAtLeast(1f)
    val automaticMaxWidth = when (paint.textAlign) {
        Paint.Align.LEFT -> cw - x - margin
        Paint.Align.RIGHT -> x - margin
        else -> {
            // Ограничиваем центрированный текст свободным местом по обе стороны от якоря.
            2f * minOf(x - margin, cw - x - margin)
        }
    }.coerceAtLeast(1f).coerceAtMost(hardMaxWidth)
    // Запрошенная ширина не должна выводить текст за границы его реальной области.
    val maxWidth = minOf(requestedMaxWidth?.coerceAtLeast(1f) ?: automaticMaxWidth, automaticMaxWidth)
        .coerceAtLeast(1f)
    var text = s
    val originalSize = paint.textSize
    var measured = paint.measureText(text)
    if (measured > maxWidth && measured > 0f) {
        paint.textSize = (originalSize * (maxWidth / measured)).coerceAtLeast(7f)
        measured = paint.measureText(text)
        while (measured > maxWidth && text.length > 1) {
            text = text.dropLast(1).trimEnd() + "…"
            measured = paint.measureText(text)
        }
        if (measured > maxWidth) {
            val ellipsisWidth = paint.measureText("…").coerceAtLeast(1f)
            paint.textSize = (paint.textSize * maxWidth / ellipsisWidth).coerceAtLeast(1f)
            text = "…"
            measured = paint.measureText(text)
        }
    }
    val fm = paint.fontMetrics
    val centerOffset = -(fm.ascent + fm.descent) / 2f
    val topOffset = centerOffset + fm.ascent
    val bottomOffset = centerOffset + fm.descent
    val minY = 1f - topOffset
    val maxY = ch - 1f - bottomOffset
    val safeY = if (minY <= maxY) y.coerceIn(minY, maxY) else ch / 2f
    // Сохраняем заданную дизайнером точку выравнивания; ширину уже ограничили выше.
    val safeX = x.coerceIn(margin, cw - margin)
    drawText(text, safeX, safeY + centerOffset, paint)
}

fun Canvas.rrect(l: Float, t: Float, r: Float, b: Float, rad: Float, p: Paint) {
    drawRoundRect(RectF(l, t, r, b), rad, rad, p)
}

fun alphaOf(color: Int, a: Float): Int =
    (color and 0x00FFFFFF) or ((a.coerceIn(0f, 1f) * 255f).toInt() shl 24)

fun lum(color: Int): Float =
    (0.299f * Color.red(color) + 0.587f * Color.green(color) + 0.114f * Color.blue(color)) / 255f

/** Точка на окружности: 0 градусов вверх, по часовой стрелке. */
fun pol(cx: Float, cy: Float, r: Float, deg: Float): PointF {
    val a = Math.toRadians(deg.toDouble())
    return PointF(cx + r * sin(a).toFloat(), cy - r * cos(a).toFloat())
}

fun ring(c: Canvas, cx: Float, cy: Float, r: Float, sw: Float, f: Float, color: Int, track: Int) {
    val rect = RectF(cx - r, cy - r, cx + r, cy + r)
    c.drawArc(rect, 0f, 360f, false, strokeP(alphaOf(track, 0.18f), sw))
    if (f > 0f) c.drawArc(rect, -90f, 360f * f.coerceIn(0f, 1f), false, strokeP(color, sw))
}

val MONTHS = listOf(
    "Январь", "Февраль", "Март", "Апрель", "Май", "Июнь",
    "Июль", "Август", "Сентябрь", "Октябрь", "Ноябрь", "Декабрь"
)
val MONTHS_GEN = listOf(
    "января", "февраля", "марта", "апреля", "мая", "июня",
    "июля", "августа", "сентября", "октября", "ноября", "декабря"
)
val DAYS_SHORT = listOf("Пн", "Вт", "Ср", "Чт", "Пт", "Сб", "Вс")
val DAYS_FULL = listOf("Понедельник", "Вторник", "Среда", "Четверг", "Пятница", "Суббота", "Воскресенье")

/** Понедельник = 0. */
fun dowMon(cal: Calendar): Int = (cal.get(Calendar.DAY_OF_WEEK) + 5) % 7

fun two(n: Int): String = "%02d".format(n)

/** Данные для виджетов. */
object Data {
    fun battery(ctx: Context): Pair<Int, Boolean> {
        val i = ctx.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val level = i?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = i?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
        val status = i?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
        val charging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
            status == BatteryManager.BATTERY_STATUS_FULL
        val pct = if (level >= 0 && scale > 0) level * 100 / scale else 50
        return pct to charging
    }

    class Wx(
        val temp: Int, val code: Int, val desc: String, val city: String,
        val hi: Int, val lo: Int, val hum: Int, val wind: Int, val feels: Int,
        val hTemp: List<Int>, val hCode: List<Int>
    )

    fun weather(ctx: Context): Wx {
        if (!Store.has(ctx, "wt")) {
            return Wx(5, 2, "малооблачно", "Город", 7, 1, 70, 3, 3, listOf(5, 6, 6, 5, 4), listOf(2, 2, 3, 3, 1))
        }
        fun ints(key: String): List<Int> =
            Store.str(ctx, key).split(",").mapNotNull { it.toIntOrNull() }
        return Wx(
            Store.num(ctx, "wt"), Store.num(ctx, "wc"), Store.str(ctx, "wd"), Store.str(ctx, "wcity"),
            Store.num(ctx, "whi"), Store.num(ctx, "wlo"), Store.num(ctx, "whum"), Store.num(ctx, "wwind"),
            Store.num(ctx, "wfeels"), ints("wht"), ints("whc")
        )
    }
}

fun degs(n: Int): String = if (n > 0) "+$n°" else "$n°"

/** Иконки погоды, нарисованные кодом. kind: 0 ясно, 1 переменная, 2 облачно, 3 туман, 4 дождь, 5 снег, 6 гроза */
object WxIcon {
    fun kind(code: Int): Int = when (code) {
        0 -> 0
        1, 2 -> 1
        3 -> 2
        45, 48 -> 3
        in 51..67, in 80..82 -> 4
        in 71..77, 85, 86 -> 5
        in 95..99 -> 6
        else -> 2
    }

    private val SUN = 0xFFFBBF24.toInt()

    fun cloudColor(bg: Int): Int = if (lum(bg) > 0.6f) 0xFF94A3B8.toInt() else 0xFFF1F5F9.toInt()

    private fun sun(c: Canvas, cx: Float, cy: Float, r: Float) {
        c.drawCircle(cx, cy, r * 0.5f, fillP(SUN))
        val p = strokeP(SUN, r * 0.1f)
        for (i in 0 until 8) {
            val a = pol(cx, cy, r * 0.68f, i * 45f)
            val b = pol(cx, cy, r * 0.92f, i * 45f)
            c.drawLine(a.x, a.y, b.x, b.y, p)
        }
    }

    private fun cloud(c: Canvas, cx: Float, cy: Float, r: Float, col: Int) {
        val p = fillP(col)
        c.rrect(cx - 0.55f * r, cy + 0.05f * r, cx + 0.55f * r, cy + 0.4f * r, 0.175f * r, p)
        c.drawCircle(cx - 0.25f * r, cy + 0.07f * r, 0.28f * r, p)
        c.drawCircle(cx + 0.08f * r, cy - 0.1f * r, 0.36f * r, p)
        c.drawCircle(cx + 0.36f * r, cy + 0.14f * r, 0.22f * r, p)
    }

    fun draw(c: Canvas, kind: Int, cx: Float, cy: Float, r: Float, bg: Int) {
        val cc = cloudColor(bg)
        when (kind) {
            0 -> sun(c, cx, cy, r)
            1 -> {
                sun(c, cx + 0.22f * r, cy - 0.22f * r, r * 0.8f)
                cloud(c, cx - 0.08f * r, cy + 0.1f * r, r * 0.85f, cc)
            }
            2 -> cloud(c, cx, cy, r, cc)
            3 -> {
                val p = strokeP(cc, r * 0.12f)
                for (i in -1..1) c.drawLine(cx - 0.6f * r, cy + i * 0.3f * r, cx + 0.6f * r, cy + i * 0.3f * r, p)
            }
            4 -> {
                cloud(c, cx, cy - 0.2f * r, r, cc)
                val p = strokeP(0xFF38BDF8.toInt(), r * 0.09f)
                for (i in -1..1) c.drawLine(cx + i * 0.3f * r, cy + 0.5f * r, cx + i * 0.3f * r - 0.1f * r, cy + 0.8f * r, p)
            }
            5 -> {
                cloud(c, cx, cy - 0.2f * r, r, cc)
                val p = fillP(0xFFBAE6FD.toInt())
                for (i in -1..1) c.drawCircle(cx + i * 0.3f * r, cy + 0.62f * r, r * 0.07f, p)
            }
            else -> {
                cloud(c, cx, cy - 0.2f * r, r, cc)
                val b = android.graphics.Path()
                b.moveTo(cx + 0.05f * r, cy + 0.3f * r)
                b.lineTo(cx - 0.18f * r, cy + 0.62f * r)
                b.lineTo(cx, cy + 0.62f * r)
                b.lineTo(cx - 0.1f * r, cy + 0.95f * r)
                b.lineTo(cx + 0.22f * r, cy + 0.52f * r)
                b.lineTo(cx + 0.04f * r, cy + 0.52f * r)
                b.close()
                c.drawPath(b, fillP(SUN))
            }
        }
    }
}
