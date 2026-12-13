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
    const val T_MUSIC = 14
    const val T_INTERNET = 15
    const val T_QR = 16

    // T_APPS оставлен только для совместимости со старыми сохранёнными виджетами.
    // В новой библиотеке запуск приложений является режимом папки, а не отдельной категорией.
    // В каталоге вместо отдельного типа «Подключение» показывается один полноценный
    // интернет-виджет. T_CONNECTIVITY оставлен только для уже созданных старых экземпляров.
    val types = listOf(
        "Батарея", "Часы", "Аналоговые", "Погода", "Календарь", "Фото", "Заметка", "Счётчик дней", "Папки",
        "Хранилище", "Оперативная память", "Интернет", "Фокус дня", "Музыкальный плеер", "Сканер QR"
    )
    val typeIds = listOf(T_BATTERY, T_CLOCK, T_ANALOG, T_WEATHER, T_CALENDAR, T_PHOTO, T_NOTE, T_DAYS,
        T_FOLDER, T_STORAGE, T_MEMORY, T_INTERNET, T_FOCUS, T_MUSIC, T_QR)
    const val VARIANTS = 21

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

    // Палитры четырёх системных категорий: отдельные наборы, а не повтор цветов папок.
    private val extraThemes: List<List<Theme>> = listOf(
        // Хранилище
        listOf(
            t(0xFF0F172A,0xFFF8FAFC,0xFF38BDF8),t(0xFFF0F9FF,0xFF0C4A6E,0xFF0284C7),
            t(0xFF172554,0xFFE0E7FF,0xFF818CF8),t(0xFFF0FDF4,0xFF14532D,0xFF16A34A),
            t(0xFF292524,0xFFFFF7ED,0xFFFB923C),t(0xFFF5F3FF,0xFF4C1D95,0xFF8B5CF6),
            t(0xFF1F2937,0xFFF9FAFB,0xFF2DD4BF),t(0xFFFFF1F2,0xFF881337,0xFFE11D48),
            t(0xFF082F49,0xFFE0F2FE,0xFF0EA5E9),t(0xFF27272A,0xFFFAFAFA,0xFFA3E635)
        ),
        // Оперативная память
        listOf(
            t(0xFF111827,0xFFF9FAFB,0xFFA78BFA),t(0xFFF5F3FF,0xFF4C1D95,0xFF7C3AED),
            t(0xFF052E16,0xFFDCFCE7,0xFF4ADE80),t(0xFFECFEFF,0xFF164E63,0xFF06B6D4),
            t(0xFF312E81,0xFFEEF2FF,0xFFC4B5FD),t(0xFFFFF7ED,0xFF7C2D12,0xFFEA580C),
            t(0xFF18181B,0xFFF4F4F5,0xFFFB7185),t(0xFFF0FDFA,0xFF134E4A,0xFF14B8A6),
            t(0xFF172554,0xFFDBEAFE,0xFF3B82F6),t(0xFFFFF1F2,0xFF881337,0xFFFB7185)
        ),
        // Старая категория «Подключение» для уже сохранённых виджетов
        listOf(
            t(0xFF082F49,0xFFE0F2FE,0xFF38BDF8),t(0xFFF0FDFA,0xFF134E4A,0xFF0D9488),
            t(0xFF111827,0xFFF9FAFB,0xFF34D399),t(0xFFFFF7ED,0xFF7C2D12,0xFFF97316),
            t(0xFF1E1B4B,0xFFE0E7FF,0xFF6366F1),t(0xFFFAFAFA,0xFF18181B,0xFF64748B),
            t(0xFF450A0A,0xFFFFE4E6,0xFFFB7185),t(0xFF172554,0xFFDBEAFE,0xFF60A5FA),
            t(0xFF052E16,0xFFDCFCE7,0xFF22C55E),t(0xFFFDF4FF,0xFF701A75,0xFFD946EF)
        ),
        // Фокус дня
        listOf(
            t(0xFF1E1B4B,0xFFEEF2FF,0xFFA5B4FC),t(0xFFFFFBEB,0xFF78350F,0xFFF59E0B),
            t(0xFF0F172A,0xFFE2E8F0,0xFF38BDF8),t(0xFFF0FDF4,0xFF14532D,0xFF16A34A),
            t(0xFF3B0764,0xFFF3E8FF,0xFFC084FC),t(0xFFFFF1F2,0xFF881337,0xFFFB7185),
            t(0xFF134E4A,0xFFCCFBF1,0xFF2DD4BF),t(0xFF292524,0xFFFFF7ED,0xFFFB923C),
            t(0xFF172554,0xFFDBEAFE,0xFF60A5FA),t(0xFF27272A,0xFFFAFAFA,0xFFD4D4D8)
        )
    )

    // Отдельные палитры музыкального плеера и интернета.
    private val mediaThemes = listOf(
        listOf(
            t(0xFF101827,0xFFF8FAFC,0xFF38BDF8), t(0xFF171329,0xFFF5F3FF,0xFFA78BFA),
            t(0xFFFFF7ED,0xFF292524,0xFFEA580C), t(0xFF111827,0xFFFFFFFF,0xFFEC4899),
            t(0xFFE0F2FE,0xFF0C4A6E,0xFF0284C7), t(0xFF1F2937,0xFFF9FAFB,0xFF34D399),
            t(0xFF2E1065,0xFFF5F3FF,0xFFC084FC), t(0xFFFDF2F8,0xFF831843,0xFFDB2777),
            t(0xFF0F172A,0xFFE2E8F0,0xFF22D3EE), t(0xFFFFFBEB,0xFF422006,0xFFF59E0B)
        ),
        listOf(
            t(0xFF071426,0xFFE0F2FE,0xFF0EA5E9), t(0xFFF0FDFA,0xFF134E4A,0xFF14B8A6),
            t(0xFF111827,0xFFF9FAFB,0xFF38BDF8), t(0xFF172554,0xFFDBEAFE,0xFF60A5FA),
            t(0xFF052E16,0xFFDCFCE7,0xFF22C55E), t(0xFFFFF7ED,0xFF7C2D12,0xFFF97316),
            t(0xFF1E1B4B,0xFFEEF2FF,0xFF818CF8), t(0xFF27272A,0xFFFAFAFA,0xFFA3E635),
            t(0xFFFDF4FF,0xFF701A75,0xFFD946EF), t(0xFF082F49,0xFFE0F2FE,0xFF38BDF8)
        )
    )

    // Вторая десятка использует полноценные новые оттеночные схемы.
    private val secondThemes = listOf(
        t(0xFF0B132B,0xFFE0FBFC,0xFF5BC0BE),
        t(0xFFFFF1E6,0xFF472D30,0xFFE07A5F),
        t(0xFF14213D,0xFFFFFFFF,0xFFFCA311),
        t(0xFFEEF4ED,0xFF344E41,0xFF588157),
        t(0xFF2B193D,0xFFF6EAFB,0xFFE0A6C8),
        t(0xFFECFDF5,0xFF064E3B,0xFF059669),
        t(0xFF1F2937,0xFFF9FAFB,0xFFF472B6),
        t(0xFFFFF7ED,0xFF7C2D12,0xFFEA580C),
        t(0xFF172554,0xFFE0E7FF,0xFF818CF8),
        t(0xFF18181B,0xFFFAFAFA,0xFFA3E635)
    )

    fun theme(type: Int, v: Int): Theme {
        val index = v.coerceIn(0, VARIANTS - 1)
        val row = when (type) {
            T_STORAGE -> extraThemes[0]
            T_MEMORY -> extraThemes[1]
            T_CONNECTIVITY -> extraThemes[2]
            T_FOCUS -> extraThemes[3]
            T_MUSIC -> mediaThemes[0]
            T_QR -> themes[0]
            T_INTERNET -> mediaThemes[1]
            else -> themes[type.coerceIn(0, themes.lastIndex)]
        }
        return if (index < 10) row[index] else secondThemes[(index - 10).coerceAtMost(secondThemes.lastIndex)]
    }

    /** Предпочтительный профиль выбирается самим приложением по форме макета. */
    fun preferredProfile(type: Int, variant: Int): String {
        val v = variant.coerceIn(0, VARIANTS - 1)
        return when (type) {
            // Профиль выбирается по форме, чтобы композиция не сжималась.
            T_FOLDER -> when (v) {
                2, 16, 19 -> "tall"
                0, 4, 7, 17 -> "square"
                10 -> "folder42"
                20 -> "folder24portrait"
                else -> "wide"
            }
            T_APPS -> "wide"
            T_QR -> "square"
            T_WEATHER -> if (v in listOf(2, 3, 5, 6, 10, 12, 13, 16, 18)) "wide" else "square"
            T_PHOTO -> if (v in listOf(0, 1, 2, 4, 5, 6, 10, 12, 14, 16, 19)) "wide" else "square"
            T_CALENDAR -> when (v) { in listOf(2, 3, 7, 10, 11, 14, 18, 19) -> "wide"; in listOf(5, 6, 12, 16) -> "tall"; else -> "square" }
            T_NOTE -> if (v in listOf(1, 4, 6, 7, 11, 14, 17, 19)) "tall" else "square"
            T_DAYS -> if (v in listOf(3, 4, 7, 11, 14, 18)) "tall" else "square"
            T_BATTERY -> when (v) { in listOf(2, 3, 10, 13, 16) -> "wide"; 4, 14 -> "tall"; else -> "square" }
            T_CLOCK, T_ANALOG -> if (v in listOf(0, 4, 6, 10, 13, 16)) "wide" else "square"
            T_STORAGE, T_MEMORY, T_CONNECTIVITY, T_FOCUS -> if (v in listOf(3, 4, 6, 10, 12, 14, 17)) "wide" else "square"
            T_MUSIC -> if (v in listOf(0, 1, 3, 4, 6, 8, 9, 10, 12, 14, 16, 18)) "wide" else "square"
            T_INTERNET -> if (v in listOf(0, 1, 2, 4, 7, 9, 10, 12, 15, 17, 19)) "wide" else "square"
            else -> "square"
        }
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
