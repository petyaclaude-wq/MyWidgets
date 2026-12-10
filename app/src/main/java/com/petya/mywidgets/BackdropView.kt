package com.petya.mywidgets

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RenderEffect
import android.graphics.Shader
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

    fun set(base: Int, glass: Boolean, t: Float) {
        val hsv = FloatArray(3)
        Color.colorToHSV(base, hsv)
        val k = (hsv[1] / 0.6f).coerceIn(0f, 1f)
        val h = hsv[0]
        fun col(dh: Float, s: Float, v: Float, a: Int): Int =
            Color.HSVToColor(a, floatArrayOf((h + dh + 360f) % 360f, (s * k).coerceIn(0f, 1f), v))
        val g = if (glass) t else 0f
        glassOn = glass
        bg = col(0f, 0.07f, 1f, 255)
        b1 = col(0f, 0.42f + 0.40f * g, 1f, 0xB3)
        b2 = col(35f, 0.38f + 0.45f * g, 1f, 0x99)
        b3 = col(-35f, 0.38f + 0.45f * g, 1f, 0x90)
        if (Build.VERSION.SDK_INT >= 31) {
            val r = 30f + 90f * t
            setRenderEffect(if (glass) RenderEffect.createBlurEffect(r, r, Shader.TileMode.MIRROR) else null)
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
        }
    }
}
