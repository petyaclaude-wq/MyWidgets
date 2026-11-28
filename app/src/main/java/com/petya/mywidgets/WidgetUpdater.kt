package com.petya.mywidgets

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.widget.RemoteViews
import org.json.JSONObject

object WidgetUpdater {

    fun render(ctx: Context) {
        val mgr = AppWidgetManager.getInstance(ctx)
        val ids = mgr.getAppWidgetIds(ComponentName(ctx, MyWidget::class.java))
        if (ids.isEmpty()) return

        val rv = RemoteViews(ctx.packageName, R.layout.widget)

        val photo = Store.currentPhoto(ctx)
        if (photo != null) {
            val opts = BitmapFactory.Options().apply { inPreferredConfig = Bitmap.Config.RGB_565 }
            val bmp = BitmapFactory.decodeFile(photo.path, opts)
            if (bmp != null) rv.setImageViewBitmap(R.id.photo, bmp)
        }

        val line = Store.weatherLine(ctx)
        rv.setTextViewText(R.id.weather, if (line.isEmpty()) "Погода: открой приложение" else line)

        val i = Intent(ctx, MyWidget::class.java).setAction(MyWidget.ACTION_NEXT)
        val pi = PendingIntent.getBroadcast(
            ctx, 0, i, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        rv.setOnClickPendingIntent(R.id.root, pi)

        mgr.updateAppWidget(ids, rv)
    }

    /** Возвращает true, если погоду удалось обновить. Вызывать не из главного потока. */
    fun fetchWeather(ctx: Context): Boolean {
        val lat = Store.lat(ctx) ?: return false
        val lon = Store.lon(ctx) ?: return false

        val w = JSONObject(
            Net.get(
                "https://api.open-meteo.com/v1/forecast?latitude=$lat&longitude=$lon" +
                    "&current=temperature_2m,weather_code&timezone=auto"
            )
        ).getJSONObject("current")
        val t = Math.round(w.getDouble("temperature_2m")).toInt()
        val temp = if (t > 0) "+$t°" else "$t°"
        val desc = describe(w.getInt("weather_code"))

        var city = ""
        try {
            val g = JSONObject(
                Net.get(
                    "https://api.bigdatacloud.net/data/reverse-geocode-client" +
                        "?latitude=$lat&longitude=$lon&localityLanguage=ru"
                )
            )
            city = g.optString("city").ifBlank { g.optString("locality") }
        } catch (_: Exception) {
        }

        Store.saveWeather(ctx, city, temp, desc)
        return true
    }

    private fun describe(code: Int) = when (code) {
        0 -> "ясно"
        1, 2 -> "малооблачно"
        3 -> "пасмурно"
        45, 48 -> "туман"
        in 51..57 -> "морось"
        in 61..67 -> "дождь"
        in 71..77 -> "снег"
        in 80..82 -> "ливень"
        85, 86 -> "снегопад"
        in 95..99 -> "гроза"
        else -> ""
    }
}
