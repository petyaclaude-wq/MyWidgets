package com.petya.mywidgets

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.view.View

/** Фон приложения: кремовый тон и мягкие круги того же оттенка, сквозь которые «просвечивает» стекло карточек. */
class BackdropView(ctx: Context) : View(ctx) {
    private val p = Paint(Paint.ANTI_ALIAS_FLAG)

    override fun onDraw(c: Canvas) {
        val w = width.toFloat()
        val h = height.toFloat()
        c.drawColor(0xFFFEFCE8.toInt())
        p.color = 0xB3FEF08A.toInt()
        c.drawCircle(w * 0.9f, h * 0.10f, w * 0.50f, p)
        p.color = 0x80FDE68A.toInt()
        c.drawCircle(w * 0.05f, h * 0.55f, w * 0.55f, p)
        p.color = 0x99FEF08A.toInt()
        c.drawCircle(w * 0.85f, h * 0.92f, w * 0.45f, p)
    }
}
