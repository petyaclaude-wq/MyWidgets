package com.petya.mywidgets

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Path
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/** Twenty intentionally different music-player compositions (not color-only variants). */
object DrawMusic {
    fun draw(q: Q, variant: Int, state: MusicSnapshot) {
        val c = q.c; val w = q.w; val h = q.contentH; val m = min(w, h)
        val fg = q.t.fg; val accent = q.t.accent
        val title = state.title.take(24)
        val artist = state.artist.take(30)
        val progress = if (state.duration > 0) (state.position.toFloat() / state.duration).coerceIn(0f, 1f) else 0.28f
        val scale = (Store.num(q.ctx, "elem_text_scale_${q.id}", 100) / 100f).coerceIn(.75f, 1.35f)
        fun txt(
            s: String, x: Float, y: Float, size: Float, color: Int = fg,
            weight: Int = 0, align: Paint.Align = Paint.Align.CENTER, maxWidth: Float? = null
        ) {
            c.txt(s, x, y, textP(color, size * scale, weight, align), maxWidth)
        }
        fun art(l: Float, t: Float, r: Float, b: Float, radius: Float = m * .07f) {
            val dst = RectF(l, t, r, b)
            c.save()
            val p = Path().apply { addRoundRect(dst, radius, radius, Path.Direction.CW) }
            c.clipPath(p)
            val image = state.artwork
            if (image != null && !image.isRecycled) {
                val src = Rect(0, 0, image.width, image.height)
                val sx = max(dst.width() / image.width, dst.height() / image.height)
                val cropW = (dst.width() / sx).toInt().coerceAtLeast(1)
                val cropH = (dst.height() / sx).toInt().coerceAtLeast(1)
                val left = (image.width - cropW) / 2
                val top = (image.height - cropH) / 2
                val crop = Rect(left, top, left + cropW, top + cropH)
                c.drawBitmap(image, crop, dst, fillP(Color.WHITE).apply { isFilterBitmap = true })
            } else {
                c.drawRect(dst, PaintCompat.gradient(l, t, r, b, accent, q.t.bg))
                c.drawCircle((l + r) / 2f, (t + b) / 2f, min(dst.width(), dst.height()) * .26f, fillP(alphaOf(Color.WHITE, .16f)))
                c.drawCircle(l + dst.width() * .28f, t + dst.height() * .25f, min(dst.width(), dst.height()) * .12f, fillP(alphaOf(accent, .72f)))
            }
            c.drawRect(dst, fillP(alphaOf(Color.BLACK, .10f)))
            c.restore()
        }
        fun trackLine(y: Float, left: Float = w * .12f, right: Float = w * .88f, thick: Float = m * .018f) {
            val x = left + (right - left) * progress
            c.drawLine(left, y, right, y, strokeP(alphaOf(fg, .20f), thick))
            c.drawLine(left, y, x, y, strokeP(accent, thick * 1.35f))
            c.drawCircle(x, y, thick * 1.7f, fillP(accent))
        }
        fun waveform(y: Float, left: Float, right: Float, bars: Int, maxHeight: Float, seed: Int = variant) {
            val gap = (right - left) / (bars * 1.7f)
            val bw = (right - left - gap * (bars - 1)) / bars
            for (i in 0 until bars) {
                val f = (0.18f + 0.82f * (0.5f + 0.5f * sin((i * .84 + seed * .61).toDouble())).toFloat())
                val bh = maxHeight * f
                val x = left + i * (bw + gap)
                c.rrect(x, y - bh / 2f, x + bw, y + bh / 2f, bw / 2f, fillP(if (i < bars * progress) accent else alphaOf(fg, .25f)))
            }
        }
        when (variant.coerceIn(0, 19)) {
            0 -> { // album cover left, title/artist, timeline and transport: the reference mockup
                art(w * .07f, h * .16f, w * .34f, h * .84f)
                txt(title, w * .40f, h * .34f, m * .115f, fg, 2, Paint.Align.LEFT, w * .50f)
                txt(artist, w * .40f, h * .49f, m * .078f, alphaOf(fg, .66f), 1, Paint.Align.LEFT, w * .50f)
                trackLine(h * .66f, w * .40f, w * .93f, m * .014f)
            }
            1 -> { // vinyl disc on left and text stack on right
                c.drawCircle(w * .31f, h * .52f, m * .37f, fillP(0xFF090B13.toInt()))
                for (i in 1..5) c.drawCircle(w * .31f, h * .52f, m * (.30f - i * .035f), strokeP(alphaOf(Color.WHITE, .13f), m * .008f))
                c.drawCircle(w * .31f, h * .52f, m * .12f, fillP(accent))
                c.drawCircle(w * .31f, h * .52f, m * .035f, fillP(fg))
                txt(title, w * .72f, h * .33f, m * .105f, fg, 2, Paint.Align.CENTER, w * .40f)
                txt(artist, w * .72f, h * .48f, m * .07f, alphaOf(fg, .65f), 0, Paint.Align.CENTER, w * .40f)
                trackLine(h * .88f, w * .56f, w * .89f, m * .012f)
            }
            2 -> { // large square cover, title footer
                art(w * .24f, h * .06f, w * .76f, h * .61f, m * .045f)
                txt(title, w * .50f, h * .70f, m * .10f, fg, 2)
                txt(artist, w * .50f, h * .81f, m * .068f, alphaOf(fg, .62f))
                trackLine(h * .91f, w * .18f, w * .82f, m * .012f)
            }
            3 -> { // equalizer dominates the upper half
                txt(title, w * .10f, h * .18f, m * .11f, fg, 2, Paint.Align.LEFT)
                txt(artist, w * .10f, h * .31f, m * .07f, alphaOf(fg, .66f), 0, Paint.Align.LEFT)
                waveform(h * .57f, w * .10f, w * .90f, 29, h * .28f)
            }
            4 -> { // oversized play disc, offset track details
                art(w * .07f, h * .15f, w * .39f, h * .85f)
                c.drawCircle(w * .72f, h * .48f, m * .22f, fillP(alphaOf(accent, .24f)))
                c.drawCircle(w * .72f, h * .48f, m * .16f, fillP(accent))
                txt(if (state.playing) "Ⅱ" else "▶", w * .72f, h * .48f, m * .13f, Color.WHITE, 3)
                txt(title, w * .72f, h * .20f, m * .085f, fg, 2)
                txt(artist, w * .72f, h * .79f, m * .065f, alphaOf(fg, .7f))
                trackLine(h * .92f, w * .48f, w * .94f, m * .012f)
            }
            5 -> { // edge-to-edge art with dark title band
                art(0f, 0f, w, h)
                c.drawRect(0f, h * .52f, w, h, fillP(alphaOf(Color.BLACK, .55f)))
                txt(title, w * .08f, h * .66f, m * .12f, Color.WHITE, 2, Paint.Align.LEFT)
                txt(artist, w * .08f, h * .79f, m * .08f, 0xFFD1D5DB.toInt(), 0, Paint.Align.LEFT)
                trackLine(h * .91f, w * .08f, w * .92f, m * .012f)
            }
            6 -> { // glassy pill with waveform center
                c.rrect(w * .06f, h * .20f, w * .94f, h * .80f, m * .18f, fillP(alphaOf(accent, .18f)))
                txt("♫", w * .17f, h * .43f, m * .20f, accent, 3)
                txt(title, w * .34f, h * .38f, m * .09f, fg, 2, Paint.Align.LEFT)
                txt(artist, w * .34f, h * .52f, m * .065f, alphaOf(fg, .65f), 0, Paint.Align.LEFT)
                waveform(h * .66f, w * .34f, w * .83f, 18, h * .13f)
            }
            7 -> { // minimal typography, giant elapsed time on right
                txt("NOW PLAYING", w * .11f, h * .20f, m * .065f, accent, 3, Paint.Align.LEFT)
                txt(title, w * .10f, h * .43f, m * .15f, fg, 2, Paint.Align.LEFT)
                txt(artist, w * .10f, h * .60f, m * .08f, alphaOf(fg, .66f), 0, Paint.Align.LEFT)
                txt(if (state.duration > 0) "%02d:%02d".format(state.position / 60000, state.position / 1000 % 60) else "♫", w * .79f, h * .48f, m * .11f, accent, 2)
                trackLine(h * .80f, w * .10f, w * .90f, m * .014f)
            }
            8 -> { // narrow vertical artwork strip and horizontal sound meter
                art(w * .07f, h * .13f, w * .32f, h * .87f)
                txt(title, w * .38f, h * .30f, m * .11f, fg, 2, Paint.Align.LEFT, w * .52f)
                txt(artist, w * .38f, h * .44f, m * .07f, alphaOf(fg, .65f), 0, Paint.Align.LEFT, w * .52f)
                waveform(h * .62f, w * .39f, w * .91f, 21, h * .20f)
            }
            9 -> { // concentric playback ring around a compact album thumbnail
                val r = min(w, h) * .34f
                c.drawArc(RectF(w * .16f, h * .12f, w * .84f, h * .88f), -90f, 360f, false, strokeP(alphaOf(fg, .18f), m * .035f))
                c.drawArc(RectF(w * .16f, h * .12f, w * .84f, h * .88f), -90f, 360f * progress, false, strokeP(accent, m * .035f))
                art(w * .39f, h * .26f, w * .61f, h * .55f, m * .035f)
                txt(title, w * .50f, h * .68f, m * .09f, fg, 2)
                txt(artist, w * .50f, h * .79f, m * .06f, alphaOf(fg, .65f))
            }
            10 -> { // horizontal two-line spectrum with tiny art badge
                art(w * .08f, h * .12f, w * .27f, h * .50f)
                txt(title, w * .34f, h * .27f, m * .10f, fg, 2, Paint.Align.LEFT, w * .56f)
                txt(artist, w * .34f, h * .40f, m * .07f, alphaOf(fg, .65f), 0, Paint.Align.LEFT, w * .56f)
                waveform(h * .66f, w * .09f, w * .91f, 36, h * .30f)
                trackLine(h * .91f, w * .09f, w * .91f, m * .010f)
            }
            11 -> { // album tile, separate two info blocks
                art(w * .08f, h * .15f, w * .43f, h * .85f)
                c.rrect(w * .50f, h * .17f, w * .92f, h * .47f, m * .06f, fillP(alphaOf(accent, .16f)))
                c.rrect(w * .50f, h * .54f, w * .92f, h * .83f, m * .06f, fillP(alphaOf(fg, .07f)))
                txt(title, w * .71f, h * .30f, m * .085f, fg, 2, Paint.Align.CENTER, w * .38f)
                txt(artist, w * .71f, h * .66f, m * .072f, alphaOf(fg, .68f), 0, Paint.Align.CENTER, w * .38f)
                txt(if (state.playing) "ИГРАЕТ" else "ПАУЗА", w * .71f, h * .77f, m * .052f, accent, 3, Paint.Align.CENTER, w * .38f)
            }
            12 -> { // diagonal gradient ribbons and large control strip
                c.drawLine(w * .05f, h * .18f, w * .95f, h * .82f, strokeP(alphaOf(accent, .26f), m * .13f))
                c.drawLine(w * .05f, h * .30f, w * .95f, h * .94f, strokeP(alphaOf(fg, .09f), m * .08f))
                txt("PLAYING FROM", w * .10f, h * .20f, m * .06f, accent, 3, Paint.Align.LEFT)
                txt(title, w * .10f, h * .44f, m * .16f, fg, 2, Paint.Align.LEFT)
                txt(artist, w * .10f, h * .58f, m * .08f, alphaOf(fg, .7f), 0, Paint.Align.LEFT)
            }
            13 -> { // artwork block at right, oversized title on left
                txt(title, w * .08f, h * .36f, m * .12f, fg, 2, Paint.Align.LEFT, w * .54f)
                txt(artist, w * .08f, h * .51f, m * .075f, alphaOf(fg, .67f), 0, Paint.Align.LEFT, w * .54f)
                trackLine(h * .68f, w * .08f, w * .57f, m * .014f)
                art(w * .66f, h * .15f, w * .92f, h * .85f)
                txt("♫", w * .31f, h * .85f, m * .15f, accent, 2)
            }
            14 -> { // compact timeline-first player
                txt("МУЗЫКА", w * .09f, h * .18f, m * .06f, accent, 3, Paint.Align.LEFT)
                txt(title, w * .09f, h * .37f, m * .10f, fg, 2, Paint.Align.LEFT)
                txt(artist, w * .09f, h * .50f, m * .065f, alphaOf(fg, .65f), 0, Paint.Align.LEFT)
                trackLine(h * .67f, w * .09f, w * .91f, m * .018f)
            }
            15 -> { // cassette tape metaphor
                c.rrect(w * .09f, h * .17f, w * .91f, h * .83f, m * .08f, fillP(alphaOf(Color.BLACK, .28f)))
                c.rrect(w * .15f, h * .30f, w * .85f, h * .70f, m * .055f, fillP(alphaOf(fg, .10f)))
                c.drawCircle(w * .36f, h * .50f, m * .13f, strokeP(fg, m * .014f))
                c.drawCircle(w * .64f, h * .50f, m * .13f, strokeP(fg, m * .014f))
                c.drawLine(w * .36f, h * .50f, w * .64f, h * .50f, strokeP(accent, m * .03f))
                txt(title, w * .50f, h * .24f, m * .085f, fg, 2)
                txt(artist, w * .50f, h * .76f, m * .07f, alphaOf(fg, .7f))
            }
            16 -> { // micro player with left-aligned text and compact controls
                txt(title, w * .08f, h * .34f, m * .115f, fg, 2, Paint.Align.LEFT, w * .68f)
                txt(artist, w * .08f, h * .51f, m * .075f, alphaOf(fg, .67f), 0, Paint.Align.LEFT, w * .68f)
                waveform(h * .72f, w * .08f, w * .92f, 24, h * .16f)
                c.drawCircle(w * .88f, h * .26f, m * .10f, fillP(accent))
                txt(if (state.playing) "Ⅱ" else "▶", w * .88f, h * .26f, m * .07f, Color.WHITE, 3)
            }
            17 -> { // album artwork in centre of a four-corner info panel
                c.rrect(w * .06f, h * .10f, w * .94f, h * .90f, m * .07f, fillP(alphaOf(accent, .11f)))
                art(w * .40f, h * .20f, w * .60f, h * .58f, m * .03f)
                txt(title, w * .50f, h * .70f, m * .085f, fg, 2)
                txt(artist, w * .50f, h * .80f, m * .06f, alphaOf(fg, .65f))
                trackLine(h * .88f, w * .17f, w * .83f, m * .009f)
            }
            18 -> { // audio waveform ribbon with large decorative music note
                txt("♫", w * .20f, h * .51f, m * .36f, accent, 3)
                txt(title, w * .40f, h * .34f, m * .105f, fg, 2, Paint.Align.LEFT, w * .50f)
                txt(artist, w * .40f, h * .49f, m * .075f, alphaOf(fg, .64f), 0, Paint.Align.LEFT, w * .50f)
                waveform(h * .70f, w * .38f, w * .92f, 18, h * .26f)
                trackLine(h * .90f, w * .38f, w * .92f, m * .01f)
            }
            else -> { // 19: portrait-like album mosaic and progress halo
                art(w * .08f, h * .13f, w * .52f, h * .87f)
                c.drawArc(RectF(w * .63f, h * .20f, w * .91f, h * .72f), -90f, 360f * progress, false, strokeP(accent, m * .035f))
                c.drawArc(RectF(w * .63f, h * .20f, w * .91f, h * .72f), -90f, 360f, false, strokeP(alphaOf(fg, .16f), m * .025f))
                txt(if (state.playing) "Ⅱ" else "▶", w * .77f, h * .46f, m * .10f, fg, 3)
                txt(title, w * .70f, h * .82f, m * .078f, fg, 2)
            }
        }
    }
}

/** Twenty distinct layouts for live network state; variant 0 matches the reference concept. */
object DrawNetwork {
    fun draw(q: Q, variant: Int, data: NetworkSnapshot) {
        val c = q.c; val w = q.w; val h = q.h; val m = q.m
        val fg = q.t.fg; val accent = q.t.accent
        val scale = (Store.num(q.ctx, "elem_text_scale_${q.id}", 100) / 100f).coerceIn(.75f, 1.35f)
        val status = when { !data.connected -> "Нет подключения"; data.validated -> "Интернет доступен"; else -> "Подключено · без проверки" }
        val down = if (data.downloadMbps <= 0.001) "0.0" else "%.1f".format(data.downloadMbps)
        val up = if (data.uploadMbps <= 0.001) "0.0" else "%.1f".format(data.uploadMbps)
        fun txt(
            s: String, x: Float, y: Float, size: Float, color: Int = fg,
            weight: Int = 0, align: Paint.Align = Paint.Align.CENTER, maxWidth: Float? = null
        ) {
            c.txt(s, x, y, textP(color, size * scale, weight, align), maxWidth)
        }
        fun barSignal(x: Float, bottom: Float, scale: Float = 1f) {
            for (i in 0..3) {
                val bh = m * (.055f + i * .045f) * scale
                val col = if (data.signal >= i + 1) accent else alphaOf(fg, .17f)
                c.rrect(x + i * m * .075f * scale, bottom - bh, x + i * m * .075f * scale + m * .045f * scale, bottom, m * .012f, fillP(col))
            }
        }
        fun wifi(cx: Float, cy: Float, r: Float, color: Int = accent) {
            val p = strokeP(if (data.connected) color else alphaOf(fg, .25f), r * .09f)
            for (factor in listOf(.84f, .58f, .32f)) {
                val rr = r * factor
                val rect = RectF(cx - rr, cy - rr, cx + rr, cy + rr)
                c.drawArc(rect, 225f, 90f, false, p)
            }
            c.drawCircle(cx, cy + r * .58f, r * .09f, fillP(if (data.connected) color else alphaOf(fg, .25f)))
        }
        fun graph(y: Float, left: Float, right: Float, amp: Float) {
            val path = Path()
            val steps = 42
            val history = data.history
            val peak = (history.maxOrNull() ?: 0f).coerceAtLeast(0.05f)
            for (i in 0..steps) {
                val x = left + (right - left) * i / steps
                val sample = if (history.isEmpty()) 0f else {
                    val index = if (history.size == 1) 0 else (i * (history.size - 1) / steps)
                    history[index].coerceAtLeast(0f)
                }
                // The line is driven by stored traffic samples, not a decorative random waveform.
                val f = if (history.isEmpty()) 0.10f else (0.10f + 0.86f * (sample / peak).coerceIn(0f, 1f))
                val yy = y - f * amp
                if (i == 0) path.moveTo(x, yy) else path.lineTo(x, yy)
            }
            c.drawPath(path, strokeP(accent, m * .012f))
        }
        fun statsRow(y: Float, left: Float = w * .10f, right: Float = w * .90f, size: Float = m * .11f) {
            val columnWidth = (right - left) * 0.44f
            // В двух колонках оставляем только направление и число. Единица
            // измерения вынесена над строкой, иначе длинные подписи сходились
            // в центре и перекрывали друг друга.
            txt("Мбит/с", (left + right) / 2f, y - size * 0.9f, size * 0.58f, alphaOf(fg, .62f))
            txt("↓ $down", left, y, size, fg, 2, Paint.Align.LEFT, columnWidth)
            txt("↑ $up", right, y, size, fg, 2, Paint.Align.RIGHT, columnWidth)
        }
        when (variant.coerceIn(0, 19)) {
            0 -> { // reference mockup: Wi-Fi identity, two real-time rates and live line
                wifi(w * .15f, h * .30f, m * .15f)
                txt(data.kind, w * .28f, h * .29f, m * .11f, fg, 2, Paint.Align.LEFT, w * .20f)
                c.drawCircle(w * .51f, h * .29f, m * .022f, fillP(if (data.validated) 0xFF22C55E.toInt() else 0xFFF59E0B.toInt()))
                barSignal(w * .79f, h * .38f)
                statsRow(h * .55f, w * .10f, w * .90f, m * .08f)
                graph(h * .90f, w * .08f, w * .92f, h * .29f)
            }
            1 -> { // signal bars and two vertical metric cards
                txt("СЕТЬ", w * .12f, h * .17f, m * .07f, accent, 3, Paint.Align.LEFT)
                wifi(w * .50f, h * .38f, m * .24f)
                // Полосы сигнала вынесены вправо от Wi-Fi: прежняя точка была
                // прямо под дугами, из-за чего индикаторы пересекались.
                barSignal(w * .76f, h * .69f, 1f)
                c.rrect(w * .07f, h * .73f, w * .48f, h * .92f, m * .06f, fillP(alphaOf(accent, .16f)))
                c.rrect(w * .52f, h * .73f, w * .93f, h * .92f, m * .06f, fillP(alphaOf(fg, .08f)))
                txt("↓ $down", w * .275f, h * .83f, m * .095f, fg, 2)
                txt("↑ $up", w * .725f, h * .83f, m * .095f, fg, 2)
            }
            2 -> { // dark dual-speed dashboard
                txt("DOWNLOAD", w * .27f, h * .22f, m * .07f, accent, 3)
                txt("$down", w * .27f, h * .49f, m * .28f, fg, 1)
                txt("Мбит/с", w * .27f, h * .65f, m * .07f, alphaOf(fg, .62f))
                txt("UPLOAD", w * .73f, h * .22f, m * .07f, accent, 3)
                txt("$up", w * .73f, h * .49f, m * .28f, fg, 1)
                txt("Мбит/с", w * .73f, h * .65f, m * .07f, alphaOf(fg, .62f))
                c.drawLine(w * .50f, h * .18f, w * .50f, h * .78f, strokeP(alphaOf(fg, .18f), m * .008f))
                txt(status, w * .50f, h * .88f, m * .065f, alphaOf(fg, .67f))
            }
            3 -> { // circular gauge for signal level
                val f = data.signal / 4f
                c.drawArc(RectF(w * .27f, h * .12f, w * .73f, h * .78f), 135f, 270f, false, strokeP(alphaOf(fg, .16f), m * .07f))
                c.drawArc(RectF(w * .27f, h * .12f, w * .73f, h * .78f), 135f, 270f * f, false, strokeP(accent, m * .07f))
                txt("${data.signal * 25}%", w * .50f, h * .43f, m * .20f, fg, 2)
                txt("СИГНАЛ", w * .50f, h * .61f, m * .07f, alphaOf(fg, .62f), 2)
                statsRow(h * .90f, w * .10f, w * .90f, m * .08f)
            }
            4 -> { // top status line, horizontal throughput bars
                txt(data.kind, w * .10f, h * .19f, m * .11f, fg, 2, Paint.Align.LEFT, w * .36f)
                txt(if (data.validated) "ONLINE" else "CHECKING", w * .90f, h * .19f, m * .07f, accent, 3, Paint.Align.RIGHT, w * .30f)
                txt("Загрузка", w * .10f, h * .43f, m * .07f, alphaOf(fg, .7f), 0, Paint.Align.LEFT)
                c.rrect(w * .10f, h * .50f, w * .90f, h * .59f, m * .025f, fillP(alphaOf(fg, .12f)))
                c.rrect(w * .10f, h * .50f, w * (.10f + .8f * (data.downloadMbps / 100.0).coerceIn(.02, 1.0)).toFloat(), h * .59f, m * .025f, fillP(accent))
                txt("Отдача", w * .10f, h * .72f, m * .07f, alphaOf(fg, .7f), 0, Paint.Align.LEFT)
                c.rrect(w * .10f, h * .79f, w * .90f, h * .88f, m * .025f, fillP(alphaOf(fg, .12f)))
                c.rrect(w * .10f, h * .79f, w * (.10f + .8f * (data.uploadMbps / 100.0).coerceIn(.02, 1.0)).toFloat(), h * .88f, m * .025f, fillP(0xFF22C55E.toInt()))
            }
            5 -> { // vertical status strip and two numeric speed panels
                c.rrect(w * .08f, h * .12f, w * .31f, h * .88f, m * .08f, fillP(alphaOf(accent, .18f)))
                wifi(w * .195f, h * .35f, m * .13f)
                barSignal(w * .105f, h * .74f, 1.3f)
                txt("↓ $down", w * .63f, h * .38f, m * .18f, fg, 2)
                txt("Мбит/с загрузка", w * .63f, h * .52f, m * .065f, alphaOf(fg, .62f))
                txt("↑ $up", w * .63f, h * .70f, m * .16f, accent, 2)
                txt("Мбит/с отдача", w * .63f, h * .83f, m * .065f, alphaOf(fg, .62f))
            }
            6 -> { // full-width neon graph and a network badge
                c.rrect(w * .06f, h * .12f, w * .94f, h * .89f, m * .08f, fillP(alphaOf(Color.BLACK, .18f)))
                txt("LIVE TRAFFIC", w * .12f, h * .24f, m * .07f, accent, 3, Paint.Align.LEFT)
                statsRow(h * .42f, w * .12f, w * .88f, m * .08f)
                graph(h * .80f, w * .11f, w * .89f, h * .36f)
            }
            7 -> { // wifi arcs on top and stacked up/down rows
                wifi(w * .50f, h * .32f, m * .23f)
                txt(status, w * .50f, h * .58f, m * .075f, fg, 2)
                c.drawLine(w * .12f, h * .69f, w * .88f, h * .69f, strokeP(alphaOf(fg, .14f), m * .008f))
                txt("↓  $down Мбит/с", w * .50f, h * .79f, m * .09f, accent, 2)
                txt("↑  $up Мбит/с", w * .50f, h * .91f, m * .08f, fg, 1)
            }
            8 -> { // segmented signal spectrum
                txt("СОСТОЯНИЕ СЕТИ", w * .10f, h * .18f, m * .065f, alphaOf(fg, .66f), 2, Paint.Align.LEFT)
                for (i in 0..7) {
                    val x = w * .10f + i * w * .105f
                    val ht = h * (.18f + (i % 4) * .07f)
                    c.rrect(x, h * .61f - ht, x + w * .07f, h * .61f, m * .02f, fillP(if (i < data.signal * 2) accent else alphaOf(fg, .13f)))
                }
                statsRow(h * .79f, w * .12f, w * .88f, m * .08f)
                txt(data.kind, w * .50f, h * .91f, m * .065f, alphaOf(fg, .62f))
            }
            9 -> { // two giant metric circles
                ring(c, w * .25f, h * .47f, m * .21f, m * .04f, (data.downloadMbps / 100.0).toFloat().coerceIn(0f, 1f), accent, fg)
                ring(c, w * .75f, h * .47f, m * .21f, m * .04f, (data.uploadMbps / 100.0).toFloat().coerceIn(0f, 1f), 0xFF22C55E.toInt(), fg)
                txt(down, w * .25f, h * .46f, m * .12f, fg, 2, Paint.Align.CENTER, w * .36f)
                txt(up, w * .75f, h * .46f, m * .12f, fg, 2, Paint.Align.CENTER, w * .36f)
                txt("↓ Мбит/с", w * .25f, h * .75f, m * .065f, alphaOf(fg, .7f))
                txt("↑ Мбит/с", w * .75f, h * .75f, m * .065f, alphaOf(fg, .7f))
            }
            10 -> { // left icon, right stacked value labels
                wifi(w * .21f, h * .48f, m * .20f)
                barSignal(w * .11f, h * .80f, .9f)
                txt("Загрузка", w * .43f, h * .27f, m * .07f, alphaOf(fg, .65f), 0, Paint.Align.LEFT)
                txt("$down Мбит/с", w * .43f, h * .42f, m * .12f, fg, 2, Paint.Align.LEFT)
                txt("Отдача", w * .43f, h * .61f, m * .07f, alphaOf(fg, .65f), 0, Paint.Align.LEFT)
                txt("$up Мбит/с", w * .43f, h * .76f, m * .12f, accent, 2, Paint.Align.LEFT)
            }
            11 -> { // status pill and a simple live waveform
                c.rrect(w * .08f, h * .15f, w * .92f, h * .39f, m * .12f, fillP(alphaOf(accent, .18f)))
                c.drawCircle(w * .18f, h * .27f, m * .035f, fillP(if (data.validated) 0xFF22C55E.toInt() else 0xFFF59E0B.toInt()))
                txt(status, w * .55f, h * .27f, m * .08f, fg, 2)
                statsRow(h * .55f, w * .10f, w * .90f, m * .08f)
                graph(h * .88f, w * .10f, w * .90f, h * .22f)
            }
            12 -> { // diagonal split with rates in opposite corners
                c.drawLine(w * .10f, h * .88f, w * .90f, h * .12f, strokeP(alphaOf(accent, .25f), m * .12f))
                txt("↓", w * .25f, h * .31f, m * .24f, accent, 3)
                txt("$down", w * .25f, h * .52f, m * .17f, fg, 2)
                txt("Мбит/с", w * .25f, h * .67f, m * .06f, alphaOf(fg, .62f))
                txt("↑", w * .75f, h * .31f, m * .24f, 0xFF22C55E.toInt(), 3)
                txt("$up", w * .75f, h * .52f, m * .17f, fg, 2)
                txt("Мбит/с", w * .75f, h * .67f, m * .06f, alphaOf(fg, .62f))
            }
            13 -> { // small connection map with network nodes
                val pts = listOf(w * .20f to h * .50f, w * .50f to h * .27f, w * .80f to h * .50f)
                c.drawLine(pts[0].first, pts[0].second, pts[1].first, pts[1].second, strokeP(alphaOf(accent, .55f), m * .015f))
                c.drawLine(pts[1].first, pts[1].second, pts[2].first, pts[2].second, strokeP(alphaOf(accent, .55f), m * .015f))
                pts.forEachIndexed { i, p -> c.drawCircle(p.first, p.second, m * if (i == 1) .11f else .08f, fillP(if (i == 1 && data.validated) 0xFF22C55E.toInt() else accent)) }
                txt(data.kind, w * .50f, h * .72f, m * .08f, fg, 2)
                txt("↓ $down  ·  ↑ $up Мбит/с", w * .50f, h * .88f, m * .065f, alphaOf(fg, .68f))
            }
            14 -> { // compact table layout
                txt("ТРАФИК", w * .10f, h * .19f, m * .075f, accent, 3, Paint.Align.LEFT)
                txt("Сейчас", w * .90f, h * .19f, m * .065f, alphaOf(fg, .62f), 0, Paint.Align.RIGHT)
                c.drawLine(w * .10f, h * .34f, w * .90f, h * .34f, strokeP(alphaOf(fg, .16f), m * .008f))
                txt("↓ Входящий", w * .12f, h * .53f, m * .058f, fg, 1, Paint.Align.LEFT, w * .34f)
                txt("$down", w * .88f, h * .53f, m * .11f, accent, 2, Paint.Align.RIGHT, w * .24f)
                c.drawLine(w * .10f, h * .68f, w * .90f, h * .68f, strokeP(alphaOf(fg, .16f), m * .008f))
                txt("↑ Исходящий", w * .12f, h * .82f, m * .058f, fg, 1, Paint.Align.LEFT, w * .34f)
                txt("$up", w * .88f, h * .82f, m * .11f, 0xFF22C55E.toInt(), 2, Paint.Align.RIGHT, w * .24f)
            }
            15 -> { // signal as a row of outlined nodes
                txt(data.kind, w * .50f, h * .22f, m * .10f, fg, 2)
                for (i in 0..4) {
                    val x = w * .18f + i * w * .16f
                    c.drawCircle(x, h * .47f, m * .045f, fillP(if (i < data.signal) accent else alphaOf(fg, .14f)))
                }
                txt("Качество сигнала", w * .50f, h * .64f, m * .07f, alphaOf(fg, .62f))
                statsRow(h * .84f, w * .12f, w * .88f, m * .08f)
            }
            16 -> { // stacked mini-bars like a router dashboard
                txt("NETWORK", w * .10f, h * .18f, m * .07f, accent, 3, Paint.Align.LEFT)
                for (i in 0..5) {
                    val x = w * .10f + i * w * .14f
                    val hh = h * (.15f + ((i * 3 + variant) % 6) * .06f)
                    c.rrect(x, h * .65f - hh, x + w * .09f, h * .65f, m * .015f, fillP(if (i < data.signal + 1) accent else alphaOf(fg, .14f)))
                }
                txt("↓ $down", w * .30f, h * .84f, m * .10f, fg, 2)
                txt("↑ $up", w * .72f, h * .84f, m * .10f, fg, 2)
            }
            17 -> { // large connection state on the left, live bars on right
                c.drawCircle(w * .22f, h * .47f, m * .19f, fillP(alphaOf(if (data.validated) 0xFF22C55E.toInt() else accent, .18f)))
                c.drawCircle(w * .22f, h * .47f, m * .10f, fillP(if (data.validated) 0xFF22C55E.toInt() else accent))
                txt(if (data.validated) "ONLINE" else "OFFLINE", w * .22f, h * .77f, m * .06f, fg, 3)
                txt("↓ $down Мбит/с", w * .47f, h * .36f, m * .10f, fg, 2, Paint.Align.LEFT)
                txt("↑ $up Мбит/с", w * .47f, h * .54f, m * .10f, accent, 2, Paint.Align.LEFT)
                graph(h * .83f, w * .47f, w * .91f, h * .16f)
            }
            18 -> { // circular router icon + segmented throughput timeline
                wifi(w * .50f, h * .38f, m * .22f)
                txt(status, w * .50f, h * .64f, m * .075f, fg, 2)
                for (i in 0..11) {
                    val x = w * .10f + i * w * .068f
                    c.rrect(x, h * .78f, x + w * .045f, h * (.78f + .08f + ((i * 7) % 4) * .025f), w * .02f, fillP(if (i < (data.signal * 3)) accent else alphaOf(fg, .15f)))
                }
                txt("↓ $down   ↑ $up", w * .50f, h * .94f, m * .058f, alphaOf(fg, .7f))
            }
            else -> { // 19: broad live line, split speed panels and a narrow header
                txt("МОНИТОР СОЕДИНЕНИЯ", w * .10f, h * .15f, m * .06f, fg, 2, Paint.Align.LEFT)
                graph(h * .48f, w * .09f, w * .91f, h * .30f)
                c.rrect(w * .08f, h * .62f, w * .48f, h * .91f, m * .05f, fillP(alphaOf(accent, .17f)))
                c.rrect(w * .52f, h * .62f, w * .92f, h * .91f, m * .05f, fillP(alphaOf(fg, .07f)))
                txt("↓ $down", w * .28f, h * .77f, m * .10f, fg, 2)
                txt("↑ $up", w * .72f, h * .77f, m * .10f, fg, 2)
                txt("Мбит/с", w * .28f, h * .86f, m * .06f, alphaOf(fg, .62f))
                txt("Мбит/с", w * .72f, h * .86f, m * .06f, alphaOf(fg, .62f))
            }
        }
    }
}

private object PaintCompat {
    fun gradient(l: Float, t: Float, r: Float, b: Float, a: Int, z: Int): android.graphics.Paint =
        android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
            shader = android.graphics.LinearGradient(l, t, r, b, a, z, android.graphics.Shader.TileMode.CLAMP)
        }
}
