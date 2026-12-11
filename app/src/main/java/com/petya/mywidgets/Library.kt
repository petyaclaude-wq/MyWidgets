package com.petya.mywidgets

object Library {
    // Идентификаторы объявлены до списков, которые на них ссылаются.
    const val T_BATTERY = 0
    const val T_CLOCK = 1
    const val T_ANALOG = 2
    const val T_WEATHER = 3
    const val T_CALENDAR = 4
    const val T_PHOTO = 5
    const val T_NOTE = 6
    const val T_DAYS = 7
    const val T_FOLDER = 8
    const val T_APPS = 9
    const val T_STORAGE = 10
    const val T_MEMORY = 11
    const val T_CONNECTIVITY = 12
    const val T_FOCUS = 13

    // T_APPS оставлен только для совместимости со старыми сохранёнными виджетами.
    // В новой библиотеке запуск приложений является режимом папки, а не отдельной категорией.
    val types = listOf(
        "Батарея", "Часы", "Аналоговые", "Погода", "Календарь", "Фото", "Заметка", "Счётчик дней", "Папки",
        "Хранилище", "Оперативная память", "Подключение", "Фокус дня"
    )
    val typeIds = listOf(T_BATTERY, T_CLOCK, T_ANALOG, T_WEATHER, T_CALENDAR, T_PHOTO, T_NOTE, T_DAYS,
        T_FOLDER, T_STORAGE, T_MEMORY, T_CONNECTIVITY, T_FOCUS)
    const val VARIANTS = 20

    private fun t(bg: Long, fg: Long, ac: Long) = Theme(bg.toInt(), fg.toInt(), ac.toInt())

    private val themes: List<List<Theme>> = listOf(
        // Батарея
        listOf(
            t(0xFFF3F4F6, 0xFF1F2937, 0xFF34C759), t(0xFF1F2937, 0xFFF9FAFB, 0xFF34D399),
            t(0xFFFFFFFF, 0xFF111827, 0xFF3B82F6), t(0xFF111827, 0xFFF9FAFB, 0xFFF59E0B),
            t(0xFFECFDF5, 0xFF064E3B, 0xFF10B981), t(0xFF0F172A, 0xFFE2E8F0, 0xFF38BDF8),
            t(0xFFFFF7ED, 0xFF7C2D12, 0xFFF97316), t(0xFF18181B, 0xFFFAFAFA, 0xFFA78BFA),
            t(0xFFFDF2F8, 0xFF831843, 0xFFEC4899), t(0xFF0B3B5B, 0xFFE0F2FE, 0xFF22D3EE)
        ),
        // Часы
        listOf(
            t(0xFF1E293B, 0xFFF8FAFC, 0xFF6366F1), t(0xFFFFFFFF, 0xFF111827, 0xFFEF4444),
            t(0xFF111827, 0xFFF9FAFB, 0xFFFBBF24), t(0xFFEFF6FF, 0xFF1E3A8A, 0xFF3B82F6),
            t(0xFF1F2937, 0xFFF3F4F6, 0xFF34D399), t(0xFFFEF3C7, 0xFF78350F, 0xFFF59E0B),
            t(0xFF0F766E, 0xFFF0FDFA, 0xFF99F6E4), t(0xFF27272A, 0xFFFAFAFA, 0xFFF472B6),
            t(0xFFFCE7F3, 0xFF831843, 0xFFDB2777), t(0xFF312E81, 0xFFEEF2FF, 0xFFA5B4FC)
        ),
        // Аналоговые
        listOf(
            t(0xFF1C1C1E, 0xFFFFFFFF, 0xFFFF9500), t(0xFFFFFFFF, 0xFF111827, 0xFFEF4444),
            t(0xFFC7D2FE, 0xFFFFFFFF, 0xFF6366F1), t(0xFFFEF3C7, 0xFF451A03, 0xFFB45309),
            t(0xFF111827, 0xFFE5E7EB, 0xFF22D3EE), t(0xFFF1F5F9, 0xFF0F172A, 0xFFF97316),
            t(0xFFF1F5F9, 0xFF0F172A, 0xFF3B82F6), t(0xFF0F172A, 0xFFF1F5F9, 0xFFFB7185),
            t(0xFF27272A, 0xFFFAFAFA, 0xFF4ADE80), t(0xFFFFFFFF, 0xFF1F2937, 0xFF8B5CF6)
        ),
        // Погода
        listOf(
            t(0xFF3B82B8, 0xFFFFFFFF, 0xFF1D4ED8), t(0xFF1E3A8A, 0xFFEFF6FF, 0xFF60A5FA),
            t(0xFF0F172A, 0xFFE2E8F0, 0xFF38BDF8), t(0xFF7DD3FC, 0xFF0C4A6E, 0xFF0284C7),
            t(0xFFF8FAFC, 0xFF0F172A, 0xFF3B82F6), t(0xFF475569, 0xFFF8FAFC, 0xFFFBBF24),
            t(0xFFFEF9C3, 0xFF713F12, 0xFFF59E0B), t(0xFF134E4A, 0xFFF0FDFA, 0xFF2DD4BF),
            t(0xFF312E81, 0xFFEEF2FF, 0xFFFBBF24), t(0xFFFFEDD5, 0xFF7C2D12, 0xFFEA580C)
        ),
        // Календарь
        listOf(
            t(0xFFFFFFFF, 0xFF111827, 0xFFEF4444), t(0xFFFAFAFA, 0xFF111827, 0xFFF97316),
            t(0xFF111827, 0xFFF9FAFB, 0xFFEF4444), t(0xFFFFFFFF, 0xFF1F2937, 0xFF3B82F6),
            t(0xFFFFF1F2, 0xFF1F2937, 0xFFE11D48), t(0xFF1E293B, 0xFFF1F5F9, 0xFF38BDF8),
            t(0xFFF0FDF4, 0xFF14532D, 0xFF16A34A), t(0xFFFFFFFF, 0xFF111827, 0xFF8B5CF6),
            t(0xFFFEF3C7, 0xFF451A03, 0xFFD97706), t(0xFF18181B, 0xFFFAFAFA, 0xFFFB923C)
        ),
        // Фото
        listOf(
            t(0xFFFFFFFF, 0xFF111827, 0xFFEF4444), t(0xFFFAFAFA, 0xFF111827, 0xFFF97316),
            t(0xFFE0F2FE, 0xFF0C4A6E, 0xFF0284C7), t(0xFFFFFFFF, 0xFF1F2937, 0xFF3B82F6),
            t(0xFFFFFFFF, 0xFF111827, 0xFFEC4899), t(0xFF1E293B, 0xFFF1F5F9, 0xFF38BDF8),
            t(0xFF141414, 0xFFFFFFFF, 0xFFFBBF24), t(0xFFFEF3C7, 0xFF451A03, 0xFFD97706),
            t(0xFFFDF2F8, 0xFF831843, 0xFFDB2777), t(0xFF111827, 0xFFF9FAFB, 0xFF34D399)
        ),
        // Заметка
        listOf(
            t(0xFFFFFFFF, 0xFF1F2937, 0xFFFACC15), t(0xFFFFFFFF, 0xFF1F2937, 0xFFEF4444),
            t(0xFFFEF08A, 0xFF422006, 0xFFEAB308), t(0xFF1F2937, 0xFFF3F4F6, 0xFFFACC15),
            t(0xFFFFFBEB, 0xFF1F2937, 0xFFF59E0B), t(0xFFFFFFFF, 0xFF1F2937, 0xFF3B82F6),
            t(0xFFDCFCE7, 0xFF14532D, 0xFF16A34A), t(0xFFFCE7F3, 0xFF831843, 0xFFDB2777),
            t(0xFFFFFFFF, 0xFF1F2937, 0xFFF472B6), t(0xFFEDE9FE, 0xFF3B0764, 0xFF8B5CF6)
        ),
        // Счётчик дней
        listOf(
            t(0xFFFFFFFF, 0xFF111827, 0xFFEF4444), t(0xFF1F2937, 0xFFF9FAFB, 0xFFF472B6),
            t(0xFF0F172A, 0xFFE2E8F0, 0xFF38BDF8), t(0xFFEFF6FF, 0xFF1E3A8A, 0xFF3B82F6),
            t(0xFF18181B, 0xFFFAFAFA, 0xFFFBBF24), t(0xFFFDF2F8, 0xFF831843, 0xFFEC4899),
            t(0xFFFFF1F2, 0xFF881337, 0xFFE11D48), t(0xFFF0FDF4, 0xFF14532D, 0xFF16A34A),
            t(0xFF312E81, 0xFFEEF2FF, 0xFFA5B4FC), t(0xFFFEF3C7, 0xFF451A03, 0xFFD97706)
        ),
        // Папки
        listOf(
            t(0xFFF3F4F6, 0xFF1F2937, 0xFF3B82F6), t(0xFF1F2937, 0xFFF9FAFB, 0xFF34D399),
            t(0xFFFFFFFF, 0xFF111827, 0xFFEF4444), t(0xFF0F172A, 0xFFE2E8F0, 0xFF38BDF8),
            t(0xFFE0F2FE, 0xFF0C4A6E, 0xFF0284C7), t(0xFF18181B, 0xFFFAFAFA, 0xFFA78BFA),
            t(0xFFFEF3C7, 0xFF451A03, 0xFFD97706), t(0xFFFDF2F8, 0xFF831843, 0xFFEC4899),
            t(0xFFE5E7EB, 0xFF111827, 0xFF6B7280), t(0xFF134E4A, 0xFFF0FDFA, 0xFF2DD4BF)
        )
    )

    fun theme(type: Int, v: Int): Theme {
        val base = themes[type.coerceIn(0, themes.size - 1)][v % 10]
        if (v < 10) return base
        // The second half uses a coordinated alternate palette, not a duplicate swatch.
        fun shift(color: Int, amount: Int): Int {
            val r = (android.graphics.Color.red(color) + amount).coerceIn(0, 255)
            val g = (android.graphics.Color.green(color) + amount / 2).coerceIn(0, 255)
            val b = (android.graphics.Color.blue(color) - amount / 3).coerceIn(0, 255)
            return android.graphics.Color.argb(android.graphics.Color.alpha(color), r, g, b)
        }
        val delta = if (lum(base.bg) > 0.55f) -22 else 24
        return Theme(shift(base.bg, delta), shift(base.fg, -delta), shift(base.accent, if (v % 2 == 0) 28 else -24))
    }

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
