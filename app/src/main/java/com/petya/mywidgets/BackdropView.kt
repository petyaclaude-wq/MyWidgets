package com.petya.mywidgets

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RenderEffect
import android.graphics.Shader
import android.graphics.RectF
import android.os.Build
import android.view.View

/** Фон приложения: мягкие круги цвета оформления. При «жидком стекле» круги ярче и размыты. */
class BackdropView(ctx: Context) : View(ctx) {
    private val p = Paint(Paint.ANTI_ALIAS_FLAG)
    private var bg = 0xFFFEFCE8.toInt()
    private var b1 = 0xB3FEF08A.toInt()
    private var b2 = 0x99FDE68A.toInt()
    private var b3 = 0x90FEF08A.toInt()
    private var glassOn = false
    private var glassStrength = 0f

    fun set(base: Int, glass: Boolean, t: Float, blurDp: Float = 10f) {
        val hsv = FloatArray(3)
        Color.colorToHSV(base, hsv)
        val k = (hsv[1] / 0.6f).coerceIn(0f, 1f)
        val h = hsv[0]
        fun col(dh: Float, s: Float, v: Float, a: Int): Int =
            Color.HSVToColor(a, floatArrayOf((h + dh + 360f) % 360f, (s * k).coerceIn(0f, 1f), v))
        val g = if (glass) t.coerceIn(0f, 1f) else 0f
        glassOn = glass
        glassStrength = g
        bg = col(0f, 0.07f, 1f, 255)
        // Strength controls the luminous color and glass reflections, not an ever-growing blur.
        b1 = col(0f, 0.34f + 0.52f * g, 1f, (0x88 + 0x55 * g).toInt())
        b2 = col(35f, 0.30f + 0.55f * g, 1f, (0x70 + 0x65 * g).toInt())
        b3 = col(-35f, 0.30f + 0.55f * g, 1f, (0x68 + 0x60 * g).toInt())
        if (Build.VERSION.SDK_INT >= 31) {
            val blurPx = blurDp.coerceIn(0f, 30f) * resources.displayMetrics.density
            setRenderEffect(if (glass && blurPx > 0f) RenderEffect.createBlurEffect(blurPx, blurPx, Shader.TileMode.MIRROR) else null)
        }
        invalidate()
    }

    override fun onDraw(c: Canvas) {
        val w = width.toFloat()
        val h = height.toFloat()
        c.drawColor(bg)
        p.color = b1
        c.drawCircle(w * 0.9f, h * 0.10f, w * 0.50f, p)
        p.color = b2
        c.drawCircle(w * 0.05f, h * 0.55f, w * 0.55f, p)
        p.color = b3
        c.drawCircle(w * 0.85f, h * 0.92f, w * 0.45f, p)
        if (glassOn) {
            p.color = b2
            c.drawCircle(w * 0.5f, h * 0.35f, w * 0.28f, p)
            // Broad soft reflection bands make the material read as glass even at low blur.
            p.style = Paint.Style.FILL
            p.shader = android.graphics.LinearGradient(
                0f, 0f, w, h,
                intArrayOf(
                    Color.argb((18 + 52 * glassStrength).toInt(), 255, 255, 255),
                    Color.argb((4 + 16 * glassStrength).toInt(), 255, 255, 255),
                    Color.argb((20 + 48 * glassStrength).toInt(), 255, 255, 255)
                ),
                floatArrayOf(0f, 0.52f, 1f),
                Shader.TileMode.CLAMP
            )
            c.drawRoundRect(RectF(w * 0.06f, h * 0.04f, w * 0.94f, h * 0.96f), w * 0.08f, w * 0.08f, p)
            p.shader = null
        }
    }
}
