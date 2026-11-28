package com.petya.mywidgets

import android.content.Context
import java.io.File

object Store {
    private fun p(c: Context) = c.getSharedPreferences("mw", Context.MODE_PRIVATE)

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

    fun saveLoc(c: Context, lat: Double, lon: Double) =
        p(c).edit().putString("lat", lat.toString()).putString("lon", lon.toString()).apply()

    fun lat(c: Context): Double? = p(c).getString("lat", null)?.toDoubleOrNull()
    fun lon(c: Context): Double? = p(c).getString("lon", null)?.toDoubleOrNull()

    fun saveWeather(c: Context, city: String, temp: String, desc: String) =
        p(c).edit().putString("city", city).putString("temp", temp).putString("desc", desc).apply()

    fun saveCity(c: Context, city: String) = p(c).edit().putString("city", city).apply()

    fun weatherLine(c: Context): String {
        val city = p(c).getString("city", null)
        val temp = p(c).getString("temp", null) ?: return ""
        val desc = p(c).getString("desc", "") ?: ""
        return listOfNotNull(city?.takeIf { it.isNotBlank() }, "$temp $desc".trim()).joinToString(" · ")
    }
}
