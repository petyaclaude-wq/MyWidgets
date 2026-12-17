package com.petya.mywidgets

import android.content.Context
import java.io.File

object Store {
    val DEF_FOLDER: Int = 0xCC2B2F3A.toInt()
    val DEF_PHOTO: Int = 0x00000000

    private fun p(c: Context) = c.getSharedPreferences("mw", Context.MODE_PRIVATE)

    // ---- фото для фото-виджета ----
    fun photosDir(c: Context): File = File(c.filesDir, "photos").apply { mkdirs() }
    fun photos(c: Context): List<File> = photosDir(c).listFiles()?.sortedBy { it.name } ?: emptyList()

    fun resetIndex(c: Context) = p(c).edit().putInt("idx", 0).apply()

    fun next(c: Context) {
        val n = photos(c).size
        if (n > 0) p(c).edit().putInt("idx", (p(c).getInt("idx", 0) + 1) % n).apply()
    }

    fun currentPhoto(c: Context): File? {
        val l = photos(c)
        return if (l.isEmpty()) null else l[p(c).getInt("idx", 0) % l.size]
    }

    // ---- геолокация и погода ----
    fun saveLoc(c: Context, lat: Double, lon: Double) {
        if (!lat.isFinite() || !lon.isFinite() || lat !in -90.0..90.0 || lon !in -180.0..180.0) return
        val roundedLat = kotlin.math.round(lat * 100.0) / 100.0
        val roundedLon = kotlin.math.round(lon * 100.0) / 100.0
        p(c).edit().putString("lat", roundedLat.toString()).putString("lon", roundedLon.toString()).apply()
    }

    fun normalizeSavedLocation(c: Context) {
        val prefs = p(c)
        val lat = prefs.getString("lat", null)?.toDoubleOrNull() ?: return
        val lon = prefs.getString("lon", null)?.toDoubleOrNull() ?: return
        if (!lat.isFinite() || !lon.isFinite() || lat !in -90.0..90.0 || lon !in -180.0..180.0) return
        val roundedLat = kotlin.math.round(lat * 100.0) / 100.0
        val roundedLon = kotlin.math.round(lon * 100.0) / 100.0
        if (lat != roundedLat || lon != roundedLon) {
            prefs.edit().putString("lat", roundedLat.toString()).putString("lon", roundedLon.toString()).apply()
        }
    }

    fun lat(c: Context): Double? {
        normalizeSavedLocation(c)
        return p(c).getString("lat", null)?.toDoubleOrNull()
    }

    fun lon(c: Context): Double? {
        normalizeSavedLocation(c)
        return p(c).getString("lon", null)?.toDoubleOrNull()
    }

    fun saveWeather(c: Context, city: String, temp: String, desc: String) =
        p(c).edit().putString("city", city).putString("temp", temp).putString("desc", desc)
            .putLong("weather_updated_at", System.currentTimeMillis()).apply()

    fun weatherUpdateDue(c: Context, intervalMs: Long = 30L * 60L * 1000L): Boolean {
        val updated = p(c).getLong("weather_updated_at", 0L)
        return System.currentTimeMillis() - updated >= intervalMs
    }

    fun weatherLine(c: Context): String {
        val city = p(c).getString("city", null)
        val temp = p(c).getString("temp", null) ?: return ""
        val desc = p(c).getString("desc", "") ?: ""
        return listOfNotNull(city?.takeIf { it.isNotBlank() }, "$temp $desc".trim()).joinToString(" · ")
    }

    // ---- настройки отдельных виджетов ----
    fun colorOf(c: Context, id: Int, def: Int): Int = p(c).getInt("color_$id", def)
    fun setColor(c: Context, id: Int, color: Int) = p(c).edit().putInt("color_$id", color).apply()
    fun clearColor(c: Context, id: Int) = p(c).edit().remove("color_$id").apply()
    fun removeKey(c: Context, key: String) = p(c).edit().remove(key).apply()

    fun apps(c: Context, id: Int): List<String> =
        (p(c).getString("apps_$id", "") ?: "").split(",").filter { it.isNotBlank() }

    fun setApps(c: Context, id: Int, list: List<String>) =
        p(c).edit().putString("apps_$id", list.joinToString(",")).apply()

    fun bgFile(c: Context, id: Int): File =
        File(File(c.filesDir, "bg").apply { mkdirs() }, "$id.jpg")

    // ---- виджеты из библиотеки ----
    class Preset(val type: Int, val variant: Int)

    fun preset(c: Context, id: Int): Preset? {
        val t = p(c).getInt("lt_$id", -1)
        return if (t < 0) null else Preset(t, p(c).getInt("lv_$id", 0))
    }

    fun setPreset(c: Context, id: Int, type: Int, variant: Int) =
        p(c).edit().putInt("lt_$id", type).putInt("lv_$id", variant).apply()

    fun setPending(c: Context, type: Int, variant: Int) =
        p(c).edit().putInt("lt_pending", type).putInt("lv_pending", variant).apply()

    fun adoptPending(c: Context, id: Int) {
        if (preset(c, id) != null) return
        val t = p(c).getInt("lt_pending", -1)
        if (t < 0) return
        setPreset(c, id, t, p(c).getInt("lv_pending", 0))
        p(c).edit().remove("lt_pending").remove("lv_pending").apply()
    }

    fun has(c: Context, key: String): Boolean = p(c).contains(key)

    // ---- произвольные данные виджетов (заметка, список, счётчики) ----
    fun str(c: Context, key: String, def: String = ""): String = p(c).getString(key, def) ?: def
    fun setStr(c: Context, key: String, v: String) = p(c).edit().putString(key, v).apply()
    fun num(c: Context, key: String, def: Int = 0): Int = p(c).getInt(key, def)
    fun setNum(c: Context, key: String, v: Int) = p(c).edit().putInt(key, v).apply()
    fun long(c: Context, key: String, def: Long = 0L): Long = p(c).getLong(key, def)
    fun setLong(c: Context, key: String, v: Long) = p(c).edit().putLong(key, v).apply()

    fun todoItems(c: Context, id: Int): List<String> {
        val l = str(c, "todo_$id").split("\u0001").toMutableList()
        while (l.size < 4) l.add("")
        return l.take(4)
    }

    fun temp(c: Context): String = p(c).getString("temp", "") ?: ""

    fun place(c: Context): String {
        val city = p(c).getString("city", "") ?: ""
        val desc = p(c).getString("desc", "") ?: ""
        return listOf(city, desc).filter { it.isNotBlank() }.joinToString(" · ")
    }


    /**
     * Если резервная копия была восстановлена до повторного добавления виджета,
     * переносит первый ожидающий набор настроек на новый Android AppWidget ID.
     */
    fun adoptRestoredWidget(c: Context, id: Int, group: String) {
        val prefs = p(c)
        // Если есть отложенная копия, она имеет приоритет над временным выбором
        // макета, который библиотека сохраняет до создания Android-виджета.
        val pendingKey = "__restore_pending_$group"
        val pendingIds = prefs.getString(pendingKey, "").orEmpty()
            .split(',').mapNotNull { it.trim().toIntOrNull() }.filter { it >= 0 }
        if (id in pendingIds) {
            val remaining = pendingIds.filterNot { it == id }
            val editor = prefs.edit()
            if (remaining.isEmpty()) editor.remove(pendingKey)
            else editor.putString(pendingKey, remaining.joinToString(","))
            if (group.startsWith("library_")) editor.remove("lt_pending").remove("lv_pending")
            editor.commit()
            return
        }
        val oldId = pendingIds.firstOrNull() ?: return
        val all = prefs.all
        val editor = prefs.edit()

        fun targetKey(key: String): String? {
            val prefixes = listOf(
                "lt_", "lv_", "note_", "todo_", "done_", "tally_", "dd_", "dt_", "ds_",
                "color_", "apps_", "folder_icon_size_large_", "folder_icon_size_small_", "folder_icon_size_"
            )
            val prefix = prefixes.firstOrNull { key.startsWith(it) }
            if (prefix != null) {
                val suffix = key.substring(prefix.length)
                if (suffix == oldId.toString()) return "$prefix$id"
                return null
            }
            if (key.startsWith("elem_")) {
                val split = key.lastIndexOf('_')
                if (key.substring(split + 1).toIntOrNull() == oldId) {
                    return key.substring(0, split + 1) + id
                }
            }
            return null
        }

        for ((key, value) in all) {
            val newKey = targetKey(key) ?: continue
            when (value) {
                is Boolean -> editor.putBoolean(newKey, value)
                is Int -> editor.putInt(newKey, value)
                is Long -> editor.putLong(newKey, value)
                is Float -> editor.putFloat(newKey, value)
                is String -> editor.putString(newKey, value)
                is Set<*> -> editor.putStringSet(newKey, value.filterIsInstance<String>().toSet())
            }
            editor.remove(key)
        }

        val remaining = pendingIds.drop(1)
        if (remaining.isEmpty()) editor.remove(pendingKey)
        else editor.putString(pendingKey, remaining.joinToString(","))
        if (group.startsWith("library_")) editor.remove("lt_pending").remove("lv_pending")

        val oldBackground = bgFile(c, oldId)
        if (oldBackground.isFile) {
            val newBackground = bgFile(c, id)
            if (newBackground.exists()) newBackground.delete()
            val moved = oldBackground.renameTo(newBackground)
            if (!moved) {
                oldBackground.copyTo(newBackground, overwrite = true)
                oldBackground.delete()
            }
        }
        editor.commit()
    }

    fun clearWidget(c: Context, id: Int) {
        p(c).edit().remove("lt_$id").remove("lv_$id").apply()
        p(c).edit().remove("note_$id").remove("todo_$id").remove("done_$id")
            .remove("tally_$id").remove("dd_$id").remove("dt_$id").remove("ds_$id").apply()
        p(c).edit().remove("color_$id").remove("apps_$id")
            .remove("folder_icon_size_$id")
            .remove("folder_icon_size_large_$id")
            .remove("folder_icon_size_small_$id").apply()
        bgFile(c, id).delete()
    }
}
