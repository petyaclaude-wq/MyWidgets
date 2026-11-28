package com.petya.mywidgets

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RectF
import android.view.View
import android.widget.RemoteViews
import androidx.core.graphics.drawable.toBitmap
import org.json.JSONObject

object WidgetUpdater {

    private val slots = intArrayOf(
        R.id.i0, R.id.i1, R.id.i2, R.id.i3, R.id.i4, R.id.i5,
        R.id.i6, R.id.i7, R.id.i8, R.id.i9, R.id.i10, R.id.i11
    )

    fun render(ctx: Context) {
        renderPhoto(ctx)
        renderFolders(ctx)
    }

    // ---------------- Фото и часы ----------------

    private fun renderPhoto(ctx: Context) {
        val mgr = AppWidgetManager.getInstance(ctx)
        val ids = mgr.getAppWidgetIds(ComponentName(ctx, MyWidget::class.java))
        if (ids.isEmpty()) return

        var bmp: Bitmap? = null
        val photo = Store.currentPhoto(ctx)
        if (photo != null) {
            val opts = BitmapFactory.Options().apply { inPreferredConfig = Bitmap.Config.RGB_565 }
            bmp = BitmapFactory.decodeFile(photo.path, opts)
        }
        val line = Store.weatherLine(ctx)

        for (id in ids) {
            val rv = RemoteViews(ctx.packageName, R.layout.widget)
            if (bmp != null) rv.setImageViewBitmap(R.id.photo, bmp)
            rv.setTextViewText(R.id.weather, if (line.isEmpty()) "Погода: открой приложение" else line)

            val col = Store.colorOf(ctx, id, 0xFFFFFFFF.toInt()) or 0xFF000000.toInt()
            rv.setTextColor(R.id.clock, col)
            rv.setTextColor(R.id.date, col)
            rv.setTextColor(R.id.weather, col)

            val i = Intent(ctx, MyWidget::class.java).setAction(MyWidget.ACTION_NEXT)
            val pi = PendingIntent.getBroadcast(
                ctx, 0, i, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            rv.setOnClickPendingIntent(R.id.root, pi)
            mgr.updateAppWidget(id, rv)
        }
    }

    // ---------------- Папка с приложениями ----------------

    fun renderFolders(ctx: Context) {
        val mgr = AppWidgetManager.getInstance(ctx)
        val ids = mgr.getAppWidgetIds(ComponentName(ctx, FolderWidget::class.java))
        for (id in ids) mgr.updateAppWidget(id, buildFolder(ctx, mgr, id))
    }

    private fun buildFolder(ctx: Context, mgr: AppWidgetManager, id: Int): RemoteViews {
        val rv = RemoteViews(ctx.packageName, R.layout.folder_widget)

        val o = mgr.getAppWidgetOptions(id)
        val land = ctx.resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
        var wdp = o.getInt(
            if (land) AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH else AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 0
        )
        var hdp = o.getInt(
            if (land) AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT else AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, 0
        )
        if (wdp <= 0) wdp = 250
        if (hdp <= 0) hdp = 120
        rv.setImageViewBitmap(R.id.bg, background(ctx, id, wdp, hdp))

        val pm = ctx.packageManager
        val apps = Store.apps(ctx, id)
        var shown = 0
        for (k in slots.indices) {
            val pkg = apps.getOrNull(k)
            val intent = if (pkg == null) null else pm.getLaunchIntentForPackage(pkg)
            val icon = if (pkg == null) null else try {
                pm.getApplicationIcon(pkg).toBitmap(72, 72)
            } catch (_: Exception) {
                null
            }
            if (pkg == null || intent == null || icon == null) {
                rv.setViewVisibility(slots[k], View.INVISIBLE)
                continue
            }
            shown++
            rv.setViewVisibility(slots[k], View.VISIBLE)
            rv.setImageViewBitmap(slots[k], icon)
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            rv.setOnClickPendingIntent(
                slots[k],
                PendingIntent.getActivity(
                    ctx, id * 20 + k, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
            )
        }
        rv.setViewVisibility(R.id.hint, if (shown == 0) View.VISIBLE else View.GONE)

        // тап по фону открывает настройки
        val open = Intent(ctx, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        rv.setOnClickPendingIntent(
            R.id.root,
            PendingIntent.getActivity(
                ctx, id * 20 + 19, open, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        )
        return rv
    }

    /** Скруглённая подложка: картинка (если есть) + цвет сверху. */
    private fun background(ctx: Context, id: Int, wdp: Int, hdp: Int): Bitmap {
        val d = ctx.resources.displayMetrics.density
        var w = wdp * d
        var h = hdp * d
        val s = minOf(1f, 420f / maxOf(w, h))
        w *= s
        h *= s
        val wi = w.toInt().coerceAtLeast(2)
        val hi = h.toInt().coerceAtLeast(2)

        val content = Bitmap.createBitmap(wi, hi, Bitmap.Config.ARGB_8888)
        val c = Canvas(content)
        val f = Store.bgFile(ctx, id)
        if (f.exists()) {
            val img = BitmapFactory.decodeFile(f.path)
            if (img != null) {
                val k = maxOf(wi.toFloat() / img.width, hi.toFloat() / img.height)
                val m = Matrix().apply {
                    postScale(k, k)
                    postTranslate((wi - img.width * k) / 2f, (hi - img.height * k) / 2f)
                }
                c.drawBitmap(img, m, Paint(Paint.FILTER_BITMAP_FLAG))
                img.recycle()
            }
        }
        c.drawColor(Store.colorOf(ctx, id, Store.DEF_FOLDER))

        val out = Bitmap.createBitmap(wi, hi, Bitmap.Config.ARGB_8888)
        val oc = Canvas(out)
        val r = 22f * d * s
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        oc.drawRoundRect(RectF(0f, 0f, wi.toFloat(), hi.toFloat()), r, r, p)
        p.xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC_IN)
        oc.drawBitmap(content, 0f, 0f, p)
        content.recycle()
        return out
    }

    // ---------------- Погода ----------------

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
