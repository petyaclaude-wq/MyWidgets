package com.petya.mywidgets

import android.graphics.RectF
import kotlin.math.min

/** Папки с приложениями, 20 разных раскладок. Иконки рисуются в картинку, нажатия вешаются на сетку поверх. */
object DrawFolder {

    private val SAMPLE = intArrayOf(
        0xFFFB7185.toInt(), 0xFF60A5FA.toInt(), 0xFF34D399.toInt(), 0xFFFBBF24.toInt(),
        0xFFA78BFA.toInt(), 0xFFF472B6.toInt(), 0xFF22D3EE.toInt(), 0xFFF97316.toInt()
    )

    private fun cell(cx: Float, cy: Float, s: Float) = RectF(cx - s / 2, cy - s / 2, cx + s / 2, cy + s / 2)

    private fun grid(l: Float, t: Float, r: Float, b: Float, cols: Int, rows: Int, fill: Float): List<RectF> {
        val cw = (r - l) / cols
        val ch = (b - t) / rows
        val s = min(cw, ch) * (fill * 1.10f).coerceAtMost(0.92f)
        val out = ArrayList<RectF>()
        for (i in 0 until rows) for (j in 0 until cols) out.add(cell(l + cw * (j + 0.5f), t + ch * (i + 0.5f), s))
        return out
    }

    /** Крупные места определяются тем же порогом, что и подпись в редакторе папки. */
    fun isLargeSlot(index: Int, rects: List<RectF>): Boolean {
        val smallest = rects.minOfOrNull { it.width() } ?: return false
        return (rects.getOrNull(index)?.width() ?: 0f) > smallest * 1.20f
    }

    /** Места иконок в пикселях. Порядок = порядок выбранных приложений. */
    fun layout(v: Int, w: Float, h: Float): List<RectF> {
        val m = min(w, h)
        val pad = m * 0.09f
        val cx = w / 2f
        val cy = h / 2f
        return when (v) {
            // Авторская компоновка по наброску: две крупные иконки слева,
            // восемь компактных справа. Все десять позиций имеют отдельные hit-area.
            10 -> {
                if (w > h * 1.12f) {
                    // Закреплённый альбомный профиль папки: 4 колонки × 2 ряда.
                    // Порядок ячеек — слева направо, затем следующий ряд.
                    grid(w * 0.05f, h * 0.08f, w * 0.95f, h * 0.92f, 4, 2, 0.78f)
                } else {
                    val big = min(h * 0.36f, w * 0.21f)
                    // Между тремя рядами нужны физические промежутки, а не соприкасающиеся
                    // квадратные иконки (при широком профиле прежний размер был 0.25h).
                    val small = min(h * 0.20f, w * 0.12f)
                    val left = w * 0.17f
                    val rightStart = w * 0.39f
                    val rightEnd = w * 0.88f
                    val xs = (0..2).map { rightStart + (rightEnd-rightStart) * it / 2f }
                    val ys = listOf(h*0.25f, h*0.50f, h*0.75f)
                    val bottomXs = listOf(w * 0.52f, w * 0.76f)
                    listOf(cell(left, h*0.28f, big), cell(left, h*0.72f, big)) +
                        listOf(cell(xs[0],ys[0],small),cell(xs[1],ys[0],small),cell(xs[2],ys[0],small),
                            cell(xs[0],ys[1],small),cell(xs[1],ys[1],small),cell(xs[2],ys[1],small),
                            cell(bottomXs[0],ys[2],small),cell(bottomXs[1],ys[2],small))
                }
            }
            11 -> grid(pad, pad, w-pad, h-pad, 5, 2, 0.66f)
            12 -> grid(pad, h*0.16f, w-pad, h*0.84f, 4, 2, 0.72f)
            13 -> grid(w*0.12f, h*0.14f, w*0.88f, h*0.86f, 3, 3, 0.64f)
            14 -> {
                val side = min(w*0.23f, h*0.34f)
                listOf(cell(w*.25f,h*.28f,side),cell(w*.75f,h*.28f,side),
                    cell(w*.25f,h*.72f,side),cell(w*.75f,h*.72f,side))
            }
            15 -> grid(w*0.08f,h*0.18f,w*0.92f,h*0.82f,5,1,0.72f)
            16 -> (0 until 8).map { val angle = -90f + it*45f; val p = pol(cx,cy,m*.34f,angle); cell(p.x,p.y,m*.19f) }
            17 -> grid(w*.06f,h*.14f,w*.94f,h*.86f,4,2,0.70f)
            18 -> {
                val side=min(w*.24f,h*.32f)
                listOf(cell(w*.22f,h*.25f,side),cell(w*.50f,h*.25f,side),cell(w*.78f,h*.25f,side),
                    cell(w*.22f,h*.75f,side),cell(w*.50f,h*.75f,side),cell(w*.78f,h*.75f,side))
            }
            19 -> grid(w*.10f,h*.12f,w*.90f,h*.88f,3,3,0.58f)
            0 -> {
                val gap = pad * 0.6f
                val lw = (w - 2 * pad) * 0.33f
                grid(pad, pad, pad + lw, h - pad, 1, 2, 0.82f) +
                    grid(pad + lw + gap, pad, w - pad, h - pad, 3, 3, 0.72f)
            }
            1 -> grid(pad, pad, w - pad, h - pad, 4, 2, 0.74f)
            2 -> grid(pad, pad, w - pad, h - pad, 3, 3, 0.72f)
            3 -> grid(pad, pad, w - pad, h - pad, 2, 2, 0.78f)
            4 -> grid(pad, h * 0.28f, w - pad, h * 0.72f, 5, 1, 0.78f)
            5 -> grid(pad, pad, w / 2f, h - pad, 1, 1, 0.9f) + grid(w / 2f, pad, w - pad, h - pad, 2, 2, 0.72f)
            6 -> (0 until 8).map { val p = pol(cx, cy, m * 0.33f, it * 45f); cell(p.x, p.y, m * 0.2f) }
            7 -> {
                // Диагональная композиция из трёх иконок. Раньше стороны были 0.46m,
                // а центры отстояли лишь на 0.28m по диагонали — иконки перекрывали
                // друг друга. Уменьшаем их и раздвигаем, сохраняя общий ритм макета.
                val side = m * 0.30f
                listOf(
                    cell(cx - m * 0.28f, cy - m * 0.28f, side),
                    cell(cx, cy, side),
                    cell(cx + m * 0.28f, cy + m * 0.28f, side)
                )
            }
            8 -> grid(w * 0.2f, h * 0.2f, w * 0.8f, h * 0.8f, 3, 3, 0.8f)
            else -> {
                val s = m * 0.27f
                listOf(
                    cell(cx - m * 0.15f, cy - m * 0.27f, s), cell(cx + m * 0.15f, cy - m * 0.27f, s),
                    cell(cx - m * 0.3f, cy, s), cell(cx, cy, s), cell(cx + m * 0.3f, cy, s),
                    cell(cx - m * 0.15f, cy + m * 0.27f, s), cell(cx + m * 0.15f, cy + m * 0.27f, s)
                )
            }
        }
    }

    private fun drawIconFrame(q: Q, rect: RectF) {
        val side = min(rect.width(), rect.height())
        if (side <= 0f) return

        // Neutral, low-opacity frame separates monochrome/system-tinted glyphs
        // from a similarly coloured folder background without hiding the icon.
        val frameTone = if (lum(q.t.bg) >= 0.48f) 0xFF263244.toInt() else 0xFFF8FAFC.toInt()
        val inset = -side * 0.025f
        val frame = RectF(rect).apply { inset(inset, inset) }
        val radius = side * 0.24f
        q.c.drawRoundRect(frame, radius, radius, fillP(alphaOf(frameTone, 0.07f)))
        q.c.drawRoundRect(
            frame, radius, radius,
            strokeP(alphaOf(frameTone, 0.42f), (side * 0.018f).coerceAtLeast(1f))
        )
    }

    /** Точные прямоугольники иконок после применения сохранённых настроек размера. */
    fun displayRects(ctx: android.content.Context, id: Int, v: Int, w: Float, h: Float): List<RectF> {
        val baseRects = layout(v, w, h)
        val legacyScale = if (id == 0) 100 else
            Store.num(ctx, "folder_icon_size_${id}", 100).coerceIn(60, 120)
        val largeScale = if (id == 0) 1f else
            Store.num(ctx, "folder_icon_size_large_${id}", legacyScale).coerceIn(60, 120) / 100f
        val smallScale = if (id == 0) 1f else
            Store.num(ctx, "folder_icon_size_small_${id}", legacyScale).coerceIn(60, 120) / 100f
        return baseRects.mapIndexed { index, r ->
            val scale = if (isLargeSlot(index, baseRects)) largeScale else smallScale
            val iconW = r.width() * scale
            val iconH = r.height() * scale
            RectF(
                r.centerX() - iconW / 2f, r.centerY() - iconH / 2f,
                r.centerX() + iconW / 2f, r.centerY() + iconH / 2f
            )
        }
    }

    fun draw(q: Q, v: Int) {
        val rects = displayRects(q.ctx, q.id, v, q.w, q.h)
        val c = q.c
        val fg = q.t.fg
        val m = q.m
        val pm = q.ctx.packageManager
        val apps = if (q.id == 0) emptyList() else Store.apps(q.ctx, q.id)
        val plate = fillP(alphaOf(fg, 0.09f))

        when (v) {
            1, 3 -> for (r in rects) {
                val e = r.width() * 0.14f
                c.rrect(r.left - e, r.top - e, r.right + e, r.bottom + e, r.width() * 0.34f, plate)
            }
            2, 9 -> for (r in rects) c.drawCircle(r.centerX(), r.centerY(), r.width() * 0.66f, plate)
            4 -> if (rects.isNotEmpty()) {
                val e = m * 0.06f
                val top = rects[0].top - e
                val bot = rects[0].bottom + e
                c.rrect(rects.first().left - e, top, rects.last().right + e, bot, (bot - top) / 2f, fillP(alphaOf(fg, 0.12f)))
            }
            6 -> c.drawCircle(q.cx, q.cy, m * 0.33f, strokeP(alphaOf(fg, 0.12f), m * 0.012f))
            8 -> c.rrect(q.w * 0.12f, q.h * 0.12f, q.w * 0.88f, q.h * 0.88f, m * 0.16f, fillP(alphaOf(fg, 0.12f)))
        }

        for ((k, r) in rects.withIndex()) {
            val pkg = apps.getOrNull(k)
            var drawn = false
            if (pkg != null) {
                try {
                    val icon = SystemThemeColors.appIcon(q.ctx, pkg)
                        ?: throw IllegalStateException("Application icon is unavailable")
                    drawIconFrame(q, r)
                    icon.drawFitted(c, r)
                    drawn = true
                } catch (_: Exception) {
                }
            }
            if (!drawn) {
                val col = if (q.id == 0) SAMPLE[k % SAMPLE.size] else alphaOf(fg, 0.1f)
                c.rrect(r.left, r.top, r.right, r.bottom, r.width() * 0.24f, fillP(col))
            }
        }
        if (q.id != 0 && apps.isEmpty()) {
            c.txt("Выбери приложения", q.cx, q.h - m * 0.05f, textP(alphaOf(fg, 0.6f), m * 0.065f))
        }
    }
}
