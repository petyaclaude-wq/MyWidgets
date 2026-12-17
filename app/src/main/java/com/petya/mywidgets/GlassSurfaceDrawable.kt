package com.petya.mywidgets

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorFilter
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PixelFormat
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.drawable.Drawable
import kotlin.math.max

/** Полупрозрачная стеклянная поверхность с бликом, внутренней кромкой и отражением. */
class GlassSurfaceDrawable(
    private val radius: Float,
    private val tint: Int,
    strength: Float,
    private val borderWidth: Float,
    transparency: Float = 0.62f,
    private val highlights: Boolean = true,
    private val reflections: Boolean = true,
    private val edgeEnabled: Boolean = true,
    overallAlpha: Float = 1f
) : Drawable() {
    private val amount = strength.coerceIn(0f, 1f)
    private val surfaceAlpha = overallAlpha.coerceIn(0f, 1f)
    private fun scaledAlpha(alpha: Int): Int = (alpha * surfaceAlpha).toInt().coerceIn(0, 255)
    private val transparencyAmount = transparency.coerceIn(0.08f, 0.95f)
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private var filter: ColorFilter? = null

    override fun draw(canvas: Canvas) {
        val b = RectF(bounds)
        if (b.width() <= 0f || b.height() <= 0f) return
        val r = radius.coerceAtMost(minOf(b.width(), b.height()) / 2f)
        val save = canvas.save()
        val clip = Path().apply { addRoundRect(b, r, r, Path.Direction.CW) }
        canvas.clipPath(clip)

        // Очень лёгкая тонировка оставляет фон видимым через поверхность.
        val baseA = scaledAlpha(((1f - transparencyAmount) * 112f + 7f + 12f * amount).toInt().coerceIn(8, 120))
        paint.style = Paint.Style.FILL
        paint.color = Color.WHITE
        paint.shader = LinearGradient(
            b.left, b.top, b.right, b.bottom,
            intArrayOf(
                Color.argb(scaledAlpha(26 + (58 * amount).toInt()), 255, 255, 255),
                Color.argb(scaledAlpha(10 + (25 * amount).toInt()), 255, 255, 255),
                Color.argb(baseA, Color.red(tint), Color.green(tint), Color.blue(tint))
            ),
            floatArrayOf(0f, 0.48f, 1f),
            Shader.TileMode.CLAMP
        )
        paint.colorFilter = filter
        canvas.drawRoundRect(b, r, r, paint)
        paint.shader = null

        // Широкая верхняя засветка: с ростом силы становится заметнее и мягче.
        if (highlights) {
        val shine = RectF(b.left + borderWidth, b.top + borderWidth, b.right - borderWidth, b.top + b.height() * (0.36f + 0.08f * amount))
        paint.shader = LinearGradient(
            0f, shine.top, 0f, shine.bottom,
            intArrayOf(
                Color.argb(scaledAlpha(20 + (70 * amount).toInt()), 255, 255, 255),
                Color.argb(scaledAlpha(5 + (24 * amount).toInt()), 255, 255, 255),
                Color.TRANSPARENT
            ),
            null,
            Shader.TileMode.CLAMP
        )
        canvas.drawRoundRect(shine, r * 0.86f, r * 0.86f, paint)
        paint.shader = null
        }

        // Диагональное отражение на стекле.
        if (reflections) {
        val stripe = Path().apply {
            moveTo(b.left + b.width() * 0.02f, b.top + b.height() * 0.04f)
            lineTo(b.left + b.width() * (0.24f + 0.05f * amount), b.top + b.height() * 0.04f)
            lineTo(b.left + b.width() * 0.70f, b.bottom - b.height() * 0.04f)
            lineTo(b.left + b.width() * 0.56f, b.bottom - b.height() * 0.04f)
            close()
        }
        paint.shader = LinearGradient(
            b.left, b.top, b.right, b.bottom,
            intArrayOf(Color.TRANSPARENT, Color.argb(scaledAlpha((10 + 48 * amount).toInt()), 255, 255, 255), Color.TRANSPARENT),
            floatArrayOf(0.10f, 0.52f, 0.92f),
            Shader.TileMode.CLAMP
        )
        canvas.drawPath(stripe, paint)
        paint.shader = null
        }

        // Тонкая дуга отражённого света около верхнего края.
        if (edgeEnabled) {
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = max(0.7f, borderWidth * (0.7f + amount * 0.8f))
        paint.strokeCap = Paint.Cap.ROUND
        paint.color = Color.argb(scaledAlpha((20 + 92 * amount).toInt()), 255, 255, 255)
        canvas.drawLine(b.left + r * 0.55f, b.top + borderWidth, b.right - r * 0.55f, b.top + borderWidth, paint)

        // Внешняя кромка и слабая внутренняя грань создают ощущение толщины стекла.
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = max(0.8f, borderWidth * (0.9f + amount))
        paint.color = Color.argb(scaledAlpha((45 + 155 * amount).toInt()), 255, 255, 255)
        canvas.drawRoundRect(b, r, r, paint)
        val inset = max(1f, borderWidth * 1.8f)
        val inner = RectF(b.left + inset, b.top + inset, b.right - inset, b.bottom - inset)
        if (inner.width() > 0f && inner.height() > 0f) {
            paint.strokeWidth = max(0.5f, borderWidth * 0.45f)
            paint.color = Color.argb(scaledAlpha((12 + 48 * amount).toInt()), 255, 255, 255)
            canvas.drawRoundRect(inner, max(0f, r - inset), max(0f, r - inset), paint)
        }
        }
        canvas.restoreToCount(save)
    }

    override fun setAlpha(alpha: Int) { invalidateSelf() }
    override fun setColorFilter(colorFilter: ColorFilter?) { filter = colorFilter; invalidateSelf() }
    @Deprecated("Deprecated in Android")
    override fun getOpacity(): Int = PixelFormat.TRANSLUCENT
}
