package com.petya.mywidgets

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.PorterDuffColorFilter
import android.graphics.RectF
import android.graphics.RenderEffect
import android.graphics.Shader
import android.os.Build
import android.view.View
import kotlin.math.max

/** Фоновая поверхность приложения с выбираемыми абстрактными фактурами. */
class BackdropView(ctx: Context) : View(ctx) {
    companion object {
        const val STYLE_PLAIN = 0
        const val STYLE_SAMPLE = 1
        const val STYLE_TOPO = 2
        const val STYLE_CARBON = 4
        const val STYLE_FACETS = 6
        const val STYLE_CUSTOM = 7
    }

    private var bg = 0xFFFEFCE8.toInt()
    private var style = STYLE_SAMPLE
    private var wallpaper: Bitmap? = null

    fun setWallpaper(bitmap: Bitmap?) {
        wallpaper = bitmap
        invalidate()
    }

    fun setStyle(value: Int) {
        style = when (value) {
            STYLE_PLAIN, STYLE_SAMPLE, STYLE_TOPO, STYLE_CARBON, STYLE_FACETS, STYLE_CUSTOM -> value
            else -> STYLE_SAMPLE
        }
        invalidate()
    }

    fun set(base: Int, glass: Boolean, t: Float, blurDp: Float = 10f) {
        bg = base
        // Размытие не должно размывать встроенные фактуры: стекло применяется к поверхностям.
        if (Build.VERSION.SDK_INT >= 31) {
            val blurPx = blurDp.coerceIn(0f, 30f) * resources.displayMetrics.density
            setRenderEffect(
                if (glass && style == STYLE_CUSTOM && wallpaper != null && blurPx > 0f) {
                    RenderEffect.createBlurEffect(blurPx, blurPx, Shader.TileMode.MIRROR)
                } else null
            )
        }
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (width <= 0 || height <= 0) return
        if (style == STYLE_PLAIN) {
            canvas.drawColor(bg)
            return
        }
        if (style == STYLE_CUSTOM && wallpaper != null) {
            drawBitmapCover(canvas, wallpaper!!)
            return
        }
        WallpaperArt.draw(canvas, width, height, style, bg)
    }

    private fun drawBitmapCover(canvas: Canvas, image: Bitmap) {
        if (image.width <= 0 || image.height <= 0) return
        val scale = max(width.toFloat() / image.width, height.toFloat() / image.height)
        val drawWidth = image.width * scale
        val drawHeight = image.height * scale
        val left = (width - drawWidth) / 2f
        val top = (height - drawHeight) / 2f
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        canvas.drawBitmap(image, null, RectF(left, top, left + drawWidth, top + drawHeight), paint)
    }
}

/** Мини-превью фоновой фактуры в разделе «Дизайн». */
class BackdropPreviewView(
    context: Context,
    val style: Int,
    var tintColor: Int
) : View(context) {
    var isActiveStyle = false
    private val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG)

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        WallpaperArt.draw(canvas, width, height, style, tintColor)
        borderPaint.style = Paint.Style.STROKE
        borderPaint.strokeWidth = resources.displayMetrics.density * if (isActiveStyle) 2.2f else 0.8f
        borderPaint.color = if (isActiveStyle) 0xFFF9FAFB.toInt() else 0x668A93A5
        val inset = borderPaint.strokeWidth / 2f
        canvas.drawRoundRect(
            RectF(inset, inset, width - inset, height - inset),
            resources.displayMetrics.density * 9f,
            resources.displayMetrics.density * 9f,
            borderPaint
        )
    }
}

/**
 * Графические фактуры строятся в оттенках серого и умножаются на выбранный цвет обоев.
 * Светотень, контуры и рельеф остаются на месте при любой перекраске.
 */
private object WallpaperArt {
    private const val W = 1000f
    private const val H = 1800f

    fun draw(target: Canvas, width: Int, height: Int, style: Int, tint: Int) {
        if (width <= 0 || height <= 0) return
        val save = target.save()
        target.scale(width / W, height / H)
        val filter = PorterDuffColorFilter(tint, PorterDuff.Mode.MULTIPLY)
        val base = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = darken(tint, 0.055f)
        }
        target.drawColor(Color.BLACK)
        target.drawRect(0f, 0f, W, H, base)
        when (style) {
            BackdropView.STYLE_TOPO -> drawTopography(target, filter)
            BackdropView.STYLE_CARBON -> drawCarbon(target, filter)
            BackdropView.STYLE_FACETS -> drawFacets(target, filter)
            else -> drawSampleWaves(target, filter)
        }
        target.restoreToCount(save)
    }

    private fun darken(color: Int, amount: Float): Int = Color.rgb(
        (Color.red(color) * amount).toInt().coerceIn(0, 255),
        (Color.green(color) * amount).toInt().coerceIn(0, 255),
        (Color.blue(color) * amount).toInt().coerceIn(0, 255)
    )

    private fun fill(filter: PorterDuffColorFilter, alpha: Int = 255): Paint =
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            color = Color.WHITE
            this.alpha = alpha
            colorFilter = filter
        }

    private fun stroke(filter: PorterDuffColorFilter, width: Float, shade: Int = 0xFF9A9A9A.toInt(), alpha: Int = 180): Paint =
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = width
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
            color = shade
            this.alpha = alpha
            colorFilter = filter
        }

    private fun ribbonGradient(filter: PorterDuffColorFilter, alpha: Int = 255): Paint =
        fill(filter, alpha).apply {
            shader = LinearGradient(
                0f, 0f, W, H,
                intArrayOf(0xFF242424.toInt(), 0xFF929292.toInt(), 0xFF303030.toInt(), 0xFF111111.toInt()),
                floatArrayOf(0f, 0.35f, 0.72f, 1f),
                Shader.TileMode.CLAMP
            )
        }

    private fun drawSampleWaves(c: Canvas, f: PorterDuffColorFilter) {
        val band1 = Path().apply {
            moveTo(300f, -100f)
            cubicTo(470f, 40f, 500f, 220f, 640f, 250f)
            cubicTo(770f, 285f, 800f, 60f, 1000f, 20f)
            lineTo(1000f, 460f)
            cubicTo(820f, 520f, 760f, 700f, 610f, 680f)
            cubicTo(430f, 660f, 410f, 480f, 245f, 500f)
            close()
        }
        c.drawPath(band1, ribbonGradient(f))
        val band2 = Path().apply {
            moveTo(-100f, 300f)
            cubicTo(120f, 350f, 200f, 600f, 390f, 610f)
            cubicTo(570f, 620f, 610f, 820f, 820f, 800f)
            cubicTo(910f, 790f, 970f, 730f, 1100f, 710f)
            lineTo(1100f, 980f)
            cubicTo(880f, 1020f, 780f, 1160f, 590f, 1110f)
            cubicTo(380f, 1060f, 340f, 860f, 170f, 880f)
            cubicTo(20f, 900f, -20f, 1010f, -100f, 1040f)
            close()
        }
        c.drawPath(band2, ribbonGradient(f, 210))
        val band3 = Path().apply {
            moveTo(1100f, 1120f)
            cubicTo(860f, 1170f, 790f, 1380f, 650f, 1410f)
            cubicTo(480f, 1450f, 360f, 1270f, 180f, 1320f)
            cubicTo(50f, 1355f, 20f, 1530f, -80f, 1600f)
            lineTo(-80f, 1800f)
            cubicTo(190f, 1660f, 260f, 1510f, 440f, 1550f)
            cubicTo(660f, 1600f, 740f, 1760f, 920f, 1680f)
            cubicTo(1020f, 1630f, 1060f, 1510f, 1100f, 1480f)
            close()
        }
        c.drawPath(band3, ribbonGradient(f, 230))

        val linePaint = stroke(f, 2.2f, 0xFFB8B8B8.toInt(), 175)
        for (i in 0..15) {
            val d = i * 14f
            val p = Path().apply {
                moveTo(-100f, 285f + d)
                cubicTo(130f, 330f + d, 165f, 520f + d, 365f, 540f + d)
                cubicTo(545f, 555f + d, 600f, 720f + d, 805f, 715f + d)
                cubicTo(920f, 710f + d, 970f, 655f + d, 1100f, 650f + d)
            }
            c.drawPath(p, linePaint)
        }
        for (i in 0..13) {
            val d = i * 13f
            val p = Path().apply {
                moveTo(110f, 1290f + d)
                cubicTo(280f, 1180f + d, 390f, 1320f + d, 560f, 1350f + d)
                cubicTo(770f, 1390f + d, 815f, 1200f + d, 1000f, 1160f + d)
            }
            c.drawPath(p, linePaint)
        }
        for (i in 0..9) {
            val d = i * 12f
            val p = Path().apply {
                moveTo(270f + d, -80f)
                cubicTo(245f + d, 150f, 430f + d, 250f, 580f + d, 260f)
                cubicTo(760f + d, 270f, 805f + d, 100f, 990f + d, 0f)
            }
            c.drawPath(p, stroke(f, 1.8f, 0xFFB0B0B0.toInt(), 150))
        }
        // Тонкая тёмная кромка под объёмными лентами.
        c.drawPath(band1, stroke(f, 5f, 0xFF171717.toInt(), 220))
        c.drawPath(band3, stroke(f, 4f, 0xFF171717.toInt(), 190))
    }

    private fun drawTopography(c: Canvas, f: PorterDuffColorFilter) {
        val p = stroke(f, 2.0f, 0xFFB7B7B7.toInt(), 190)
        // Две большие «впадины» с плотными линиями высот.
        for (i in 0..18) {
            val d = i * 15f
            val a = Path().apply {
                moveTo(-120f, 250f + d)
                cubicTo(120f, 210f + d, 150f, 40f + d, 370f, 70f + d)
                cubicTo(570f, 100f + d, 590f, 360f + d, 800f, 350f + d)
                cubicTo(930f, 340f + d, 980f, 230f + d, 1120f, 200f + d)
            }
            c.drawPath(a, p)
            val b = Path().apply {
                moveTo(-100f, 1160f + d)
                cubicTo(100f, 1100f + d, 180f, 900f + d, 400f, 940f + d)
                cubicTo(610f, 980f + d, 620f, 1200f + d, 850f, 1190f + d)
                cubicTo(990f, 1180f + d, 1040f, 1070f + d, 1120f, 1030f + d)
            }
            c.drawPath(b, p)
        }
        val glow = ribbonGradient(f, 80)
        val swell1 = Path().apply {
            moveTo(-100f, 200f); cubicTo(120f, 120f, 170f, -20f, 380f, 0f)
            cubicTo(600f, 20f, 620f, 310f, 850f, 310f); lineTo(850f, 430f)
            cubicTo(590f, 470f, 510f, 180f, 360f, 170f); cubicTo(150f, 140f, 80f, 340f, -100f, 360f); close()
        }
        c.drawPath(swell1, glow)
    }

    private fun drawCarbon(c: Canvas, f: PorterDuffColorFilter) {
        val surfaces = listOf(
            floatArrayOf(-150f, 80f, 420f, -160f, 650f, 120f, 40f, 440f),
            floatArrayOf(310f, 690f, 880f, 340f, 1120f, 600f, 560f, 970f),
            floatArrayOf(-120f, 1300f, 440f, 1040f, 690f, 1300f, 90f, 1620f)
        )
        for ((idx, a) in surfaces.withIndex()) {
            val path = Path().apply {
                moveTo(a[0], a[1]); lineTo(a[2], a[3]); lineTo(a[4], a[5]); lineTo(a[6], a[7]); close()
            }
            c.drawPath(path, ribbonGradient(f, 125 + idx * 25))
            c.drawPath(path, stroke(f, 3f, 0xFFAAAAAA.toInt(), 120))
        }
        val rib = stroke(f, 1.7f, 0xFF999999.toInt(), 115)
        for (i in -12..28) {
            val x = i * 58f
            val path = Path().apply {
                moveTo(x, 0f)
                lineTo(x - 430f, H)
            }
            c.drawPath(path, rib)
        }
        val highlight = stroke(f, 4f, 0xFFE0E0E0.toInt(), 120)
        for (i in -5..11) {
            val x = i * 130f
            c.drawLine(x, 0f, x - 650f, H, highlight)
        }
        // Мелкая техническая штриховка создаёт ощущение обработанного материала.
        val micro = stroke(f, 0.8f, 0xFF777777.toInt(), 65)
        for (i in -25..30) {
            val x = i * 42f
            c.drawLine(x, 0f, x - 360f, H, micro)
        }
    }

    private fun drawFacets(c: Canvas, f: PorterDuffColorFilter) {
        val pts = arrayOf(
            floatArrayOf(0f,0f, 310f,0f, 160f,270f, 0f,390f),
            floatArrayOf(310f,0f, 650f,0f, 520f,300f, 160f,270f),
            floatArrayOf(650f,0f, 1000f,0f, 830f,360f, 520f,300f),
            floatArrayOf(0f,390f, 160f,270f, 430f,560f, 120f,760f),
            floatArrayOf(160f,270f, 520f,300f, 430f,560f, 430f,560f),
            floatArrayOf(520f,300f, 830f,360f, 700f,700f, 430f,560f),
            floatArrayOf(830f,360f, 1000f,0f, 1120f,630f, 700f,700f),
            floatArrayOf(0f,760f, 430f,560f, 420f,960f, 80f,1120f),
            floatArrayOf(430f,560f, 700f,700f, 760f,1030f, 420f,960f),
            floatArrayOf(700f,700f, 1120f,630f, 1000f,1090f, 760f,1030f),
            floatArrayOf(80f,1120f, 420f,960f, 470f,1390f, 0f,1510f),
            floatArrayOf(420f,960f, 760f,1030f, 730f,1400f, 470f,1390f),
            floatArrayOf(760f,1030f, 1000f,1090f, 1100f,1460f, 730f,1400f),
            floatArrayOf(0f,1510f, 470f,1390f, 500f,1800f, 0f,1800f),
            floatArrayOf(470f,1390f, 730f,1400f, 1000f,1800f, 500f,1800f),
            floatArrayOf(730f,1400f, 1100f,1460f, 1100f,1800f, 1000f,1800f)
        )
        val shades = intArrayOf(
            0xFF505050.toInt(),0xFF242424.toInt(),0xFF777777.toInt(),0xFF303030.toInt(),
            0xFF555555.toInt(),0xFF202020.toInt(),0xFF666666.toInt(),0xFF353535.toInt()
        )
        for (i in pts.indices) {
            val a = pts[i]
            val path = Path().apply {
                moveTo(a[0],a[1]); lineTo(a[2],a[3]); lineTo(a[4],a[5]); lineTo(a[6],a[7]); close()
            }
            val paint = fill(f, 135).apply { color = shades[i % shades.size] }
            c.drawPath(path, paint)
            c.drawPath(path, stroke(f, 2.0f, 0xFFB0B0B0.toInt(), 105))
        }
        val fine = stroke(f, 1f, 0xFFD0D0D0.toInt(), 65)
        for (i in 0..8) {
            val y = i * 220f
            c.drawPath(Path().apply {
                moveTo(-50f, y + 100f); cubicTo(280f, y - 120f, 600f, y + 220f, 1050f, y - 40f)
            }, fine)
        }
    }
}
