package com.petya.mywidgets

import android.graphics.Color
import java.util.Calendar

object Library {
    class Pal(val bg: Int, val fg: Int)

    // Индексы типов используются в Store, WidgetUpdater и LibRender. Новые типы только в конец.
    val types = listOf(
        "Часы", "Погода", "Дата", "Часы+погода",
        "Календарь", "Батарея", "Память", "День", "Год", "Луна", "Неделя",
        "Цитата", "Новый год", "Счётчик дней", "Заметка", "Счётчик тапов", "Список дел", "Стрелки"
    )

    const val T_CALENDAR = 4
    const val T_BATTERY = 5
    const val T_STORAGE = 6
    const val T_DAY = 7
    const val T_YEAR = 8
    const val T_MOON = 9
    const val T_WEEK = 10
    const val T_QUOTE = 11
    const val T_NEWYEAR = 12
    const val T_DAYS = 13
    const val T_NOTE = 14
    const val T_TALLY = 15
    const val T_TODO = 16
    const val T_ANALOG = 17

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

    private val quotes = listOf(
        "Терпение и труд всё перетрут.",
        "Тише едешь, дальше будешь.",
        "Без труда не вытащишь и рыбку из пруда.",
        "Глаза боятся, руки делают.",
        "Вода камень точит.",
        "Семь раз отмерь, один раз отрежь.",
        "Лучше поздно, чем никогда.",
        "Утро вечера мудренее.",
        "Один в поле не воин.",
        "Повторение мать учения.",
        "Дорогу осилит идущий.",
        "Что посеешь, то и пожнёшь.",
        "Не откладывай на завтра то, что можно сделать сегодня.",
        "Начал дело, доводи до конца.",
        "Под лежачий камень вода не течёт.",
        "Не боги горшки обжигают.",
        "Кто рано встаёт, тому бог подаёт.",
        "Работа не волк, в лес не убежит.",
        "Аппетит приходит во время еды.",
        "Куй железо, пока горячо."
    )

    fun quote(): String = quotes[Calendar.getInstance().get(Calendar.DAY_OF_YEAR) % quotes.size]

    fun plural(n: Int, one: String, few: String, many: String): String {
        val a = n % 100
        val b = n % 10
        return if (a in 11..19) many else when (b) {
            1 -> one
            2, 3, 4 -> few
            else -> many
        }
    }
}
