package com.petya.mywidgets

import android.graphics.Color

object Library {
    class Pal(val bg: Int, val fg: Int)

    val types = listOf("Часы", "Погода", "Дата", "Часы+погода")

    val palettes: List<Pal> by lazy { build() }

    private fun hsv(h: Float, s: Float, v: Float, a: Int = 255): Int =
        Color.HSVToColor(a, floatArrayOf(h, s, v))

    private fun build(): List<Pal> {
        val dark = 0xFF1F2937.toInt()
        val white = 0xFFFFFFFF.toInt()
        val l = mutableListOf<Pal>()
        l += Pal(0xFFFFFFFF.toInt(), dark)
        l += Pal(0xFFF3F4F6.toInt(), dark)
        l += Pal(0xFF374151.toInt(), white)
        l += Pal(0xFF000000.toInt(), white)
        l += Pal(0x80FFFFFF.toInt(), dark)
        l += Pal(0x80000000.toInt(), white)
        for (i in 0 until 24) l += Pal(hsv(i * 15f, 0.30f, 1f), dark)
        for (i in 0 until 24) l += Pal(hsv(i * 15f, 0.75f, 0.38f), white)
        for (i in 0 until 24) l += Pal(hsv(i * 15f, 0.45f, 1f, 0x99), dark)
        return l
    }
}
