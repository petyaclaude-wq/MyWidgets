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
    fun saveLoc(c: Context, lat: Double, lon: Double) =
        p(c).edit().putString("lat", lat.toString()).putString("lon", lon.toString()).apply()

    fun lat(c: Context): Double? = p(c).getString("lat", null)?.toDoubleOrNull()
    fun lon(c: Context): Double? = p(c).getString("lon", null)?.toDoubleOrNull()

    fun saveWeather(c: Context, city: String, temp: String, desc: String) =
        p(c).edit().putString("city", city).putString("temp", temp).putString("desc", desc).apply()

    fun weatherLine(c: Context): String {
        val city = p(c).getString("city", null)
        val temp = p(c).getString("temp", null) ?: return ""
        val desc = p(c).getString("desc", "") ?: ""
        return listOfNotNull(city?.takeIf { it.isNotBlank() }, "$temp $desc".trim()).joinToString(" · ")
    }

    // ---- настройки отдельных виджетов ----
    fun colorOf(c: Context, id: Int, def: Int): Int = p(c).getInt("color_$id", def)
    fun setColor(c: Context, id: Int, color: Int) = p(c).edit().putInt("color_$id", color).apply()

    fun apps(c: Context, id: Int): List<String> =
        (p(c).getString("apps_$id", "") ?: "").split(",").filter { it.isNotBlank() }

    fun setApps(c: Context, id: Int, list: List<String>) =
        p(c).edit().putString("apps_$id", list.joinToString(",")).apply()

    fun bgFile(c: Context, id: Int): File =
        File(File(c.filesDir, "bg").apply { mkdirs() }, "$id.jpg")

    fun clearWidget(c: Context, id: Int) {
        p(c).edit().remove("color_$id").remove("apps_$id").apply()
        bgFile(c, id).delete()
    }
}
