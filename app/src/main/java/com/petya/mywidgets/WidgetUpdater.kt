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
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RectF
import android.graphics.Shader
import android.view.View
import android.widget.RemoteViews
import androidx.core.graphics.drawable.toBitmap
import org.json.JSONObject

object WidgetUpdater {

    /** Первые два слота большие, остальные девять маленькие. */
    private val slots = intArrayOf(
        R.id.i0, R.id.i1, R.id.i2, R.id.i3, R.id.i4, R.id.i5,
        R.id.i6, R.id.i7, R.id.i8, R.id.i9, R.id.i10
    )

    fun render(ctx: Context) {
        renderPhoto(ctx)
        renderFolders(ctx)
        renderLibrary(ctx)
    }

    private fun openApp(ctx: Context, id: Int): PendingIntent {
        val open = Intent(ctx, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return PendingIntent.getActivity(
            ctx, id * 20 + 19, open, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun sizeDp(ctx: Context, mgr: AppWidgetManager, id: Int): Pair<Int, Int> {
        val o = mgr.getAppWidgetOptions(id)
        val land = ctx.resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
        var w = o.getInt(
            if (land) AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH else AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 0
        )
        var h = o.getInt(
            if (land) AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT else AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, 0
        )
        if (w <= 0) w = 250
        if (h <= 0) h = 120
        return w to h
    }

    // ---------------- Фото и часы ----------------

    private fun renderPhoto(ctx: Context) {
        val mgr = AppWidgetManager.getInstance(ctx)
        val ids = mgr.getAppWidgetIds(ComponentName(ctx, MyWidget::class.java))
        if (ids.isEmpty()) return
        val line = Store.weatherLine(ctx)

        for (id in ids) {
            val rv = RemoteViews(ctx.packageName, R.layout.widget)
            val (w, h) = sizeDp(ctx, mgr, id)
            rv.setImageViewBitmap(R.id.photo, background(ctx, id, w, h, Store.DEF_PHOTO, true))
            rv.setTextViewText(R.id.weather, if (line.isEmpty()) "Погода: открой приложение" else line)
            rv.setOnClickPendingIntent(R.id.root, openApp(ctx, id))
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
        val (wdp, hdp) = sizeDp(ctx, mgr, id)
        rv.setImageViewBitmap(R.id.bg, background(ctx, id, wdp, hdp, Store.DEF_FOLDER, false))

        val pm = ctx.packageManager
        val apps = Store.apps(ctx, id)
        var shown = 0
        for (k in slots.indices) {
            val pkg = apps.getOrNull(k)
            val intent = if (pkg == null) null else pm.getLaunchIntentForPackage(pkg)
            val icon = if (pkg == null) null else try {
                pm.getApplicationIcon(pkg).toBitmap(96, 96)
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
        rv.setOnClickPendingIntent(R.id.root, openApp(ctx, id))
        return rv
    }

    // ---------------- Виджеты из библиотеки ----------------

    private val libAll = intArrayOf(
        R.id.lib_time, R.id.lib_daynum, R.id.lib_temp, R.id.lib_date, R.id.lib_date2, R.id.lib_line,
        R.id.lib_note, R.id.lib_todo0, R.id.lib_todo1, R.id.lib_todo2, R.id.lib_todo3,
        R.id.lib_analog_dark, R.id.lib_analog_light
    )
    private val libTexts = intArrayOf(
        R.id.lib_time, R.id.lib_daynum, R.id.lib_temp, R.id.lib_date, R.id.lib_date2, R.id.lib_line,
        R.id.lib_note, R.id.lib_todo0, R.id.lib_todo1, R.id.lib_todo2, R.id.lib_todo3
    )
    private val todoIds = intArrayOf(R.id.lib_todo0, R.id.lib_todo1, R.id.lib_todo2, R.id.lib_todo3)

    private fun libAction(ctx: Context, action: String, id: Int, i: Int): PendingIntent {
        val intent = Intent(ctx, LibraryWidget::class.java)
            .setAction(action).putExtra("wid", id).putExtra("i", i)
        return PendingIntent.getBroadcast(
            ctx, id * 10 + i, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    fun renderLibrary(ctx: Context) {
        val mgr = AppWidgetManager.getInstance(ctx)
        val ids = mgr.getAppWidgetIds(ComponentName(ctx, LibraryWidget::class.java))
        if (ids.isEmpty()) return
        val temp = Store.temp(ctx)
        val place = Store.place(ctx)
        val line = Store.weatherLine(ctx)
        val noWeather = "Погода: открой приложение"

        for (id in ids) {
            val pr = Store.preset(ctx, id)
            val type = pr?.type ?: 0
            val pal = Library.palettes[(pr?.pal ?: 0).coerceIn(0, Library.palettes.size - 1)]
            val shape = pr?.shape ?: 0
            val rv = RemoteViews(ctx.packageName, R.layout.lib_widget)
            val (w, h) = sizeDp(ctx, mgr, id)
            rv.setImageViewBitmap(R.id.lib_bg, LibRender.bitmap(ctx, type, shape, pal, w, h))

            val show = mutableListOf<Int>()
            var click = openApp(ctx, id)
            when (type) {
                0 -> show += listOf(R.id.lib_time, R.id.lib_date)
                1 -> {
                    show += listOf(R.id.lib_temp, R.id.lib_line)
                    rv.setTextViewText(R.id.lib_temp, if (temp.isEmpty()) "--" else temp)
                    rv.setTextViewText(R.id.lib_line, if (place.isEmpty()) noWeather else place)
                }
                2 -> show += listOf(R.id.lib_daynum, R.id.lib_date2)
                3 -> {
                    show += listOf(R.id.lib_time, R.id.lib_line)
                    rv.setTextViewText(R.id.lib_line, if (line.isEmpty()) noWeather else line)
                }
                Library.T_QUOTE -> {
                    show += R.id.lib_note
                    rv.setTextViewText(R.id.lib_note, Library.quote())
                }
                Library.T_NEWYEAR -> {
                    val now = java.util.Calendar.getInstance()
                    val ny = java.util.Calendar.getInstance().apply {
                        set(now.get(java.util.Calendar.YEAR) + 1, 0, 1, 0, 0, 0)
                    }
                    val days = Math.ceil((ny.timeInMillis - now.timeInMillis) / 86400000.0).toInt()
                    show += listOf(R.id.lib_temp, R.id.lib_line)
                    rv.setTextViewText(R.id.lib_temp, "$days")
                    rv.setTextViewText(
                        R.id.lib_line, Library.plural(days, "день", "дня", "дней") + " до Нового года"
                    )
                }
                Library.T_DAYS -> {
                    show += listOf(R.id.lib_temp, R.id.lib_line)
                    val epoch = Store.long(ctx, "dd_$id", 0L)
                    if (epoch == 0L) {
                        rv.setTextViewText(R.id.lib_temp, "?")
                        rv.setTextViewText(R.id.lib_line, "Выбери дату в приложении")
                    } else {
                        val d = java.time.temporal.ChronoUnit.DAYS.between(
                            java.time.LocalDate.now(), java.time.LocalDate.ofEpochDay(epoch)
                        ).toInt()
                        val n = Math.abs(d)
                        val title = Store.str(ctx, "dt_$id").ifBlank { "события" }
                        rv.setTextViewText(R.id.lib_temp, "$n")
                        rv.setTextViewText(
                            R.id.lib_line,
                            Library.plural(n, "день", "дня", "дней") +
                                (if (d >= 0) " до: " else " со дня: ") + title
                        )
                    }
                }
                Library.T_NOTE -> {
                    show += R.id.lib_note
                    val t = Store.str(ctx, "note_$id")
                    rv.setTextViewText(R.id.lib_note, t.ifBlank { "Напиши заметку в приложении" })
                }
                Library.T_TALLY -> {
                    show += listOf(R.id.lib_temp, R.id.lib_line)
                    rv.setTextViewText(R.id.lib_temp, "${Store.num(ctx, "tally_$id")}")
                    rv.setTextViewText(R.id.lib_line, "тапни, чтобы +1")
                    click = libAction(ctx, LibraryWidget.ACTION_TALLY, id, 0)
                }
                Library.T_TODO -> {
                    val items = Store.todoItems(ctx, id)
                    val done = Store.num(ctx, "done_$id")
                    var any = false
                    for (i in 0 until 4) {
                        if (items[i].isBlank()) continue
                        any = true
                        show += todoIds[i]
                        rv.setTextViewText(
                            todoIds[i], (if (((done shr i) and 1) == 1) "☑ " else "☐ ") + items[i]
                        )
                        rv.setOnClickPendingIntent(todoIds[i], libAction(ctx, LibraryWidget.ACTION_TODO, id, i))
                    }
                    if (!any) {
                        show += R.id.lib_note
                        rv.setTextViewText(R.id.lib_note, "Добавь пункты в приложении")
                    }
                }
                Library.T_ANALOG -> {
                    val lum = (android.graphics.Color.red(pal.fg) * 299 +
                        android.graphics.Color.green(pal.fg) * 587 +
                        android.graphics.Color.blue(pal.fg) * 114) / 1000
                    show += if (lum < 128) R.id.lib_analog_dark else R.id.lib_analog_light
                }
            }
            for (v in libAll) rv.setViewVisibility(v, if (v in show) View.VISIBLE else View.GONE)
            for (v in libTexts) rv.setTextColor(v, pal.fg)
            rv.setOnClickPendingIntent(R.id.lib_root, click)
            mgr.updateAppWidget(id, rv)
        }
    }

    // ---------------- Общая скруглённая подложка ----------------

    /**
     * Картинка виджета (если выбрана) + цвет виджета сверху, всё со скруглёнными углами.
     * photoMode: для «Фото и часы» — запасной градиент без картинки и затемнение снизу под текст.
     */
    private fun background(ctx: Context, id: Int, wdp: Int, hdp: Int, def: Int, photoMode: Boolean): Bitmap {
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

        var hasImage = false
        val f = Store.bgFile(ctx, id)
        if (f.exists()) {
            val img = BitmapFactory.decodeFile(f.path)
            if (img != null) {
                hasImage = true
                val k = maxOf(wi.toFloat() / img.width, hi.toFloat() / img.height)
                val m = Matrix().apply {
                    postScale(k, k)
                    postTranslate((wi - img.width * k) / 2f, (hi - img.height * k) / 2f)
                }
                c.drawBitmap(img, m, Paint(Paint.FILTER_BITMAP_FLAG))
                img.recycle()
            }
        }
        if (photoMode && !hasImage) {
            val p = Paint().apply {
                shader = LinearGradient(
                    0f, 0f, wi.toFloat(), hi.toFloat(),
                    0xFF3A4A6B.toInt(), 0xFF8E5BA8.toInt(), Shader.TileMode.CLAMP
                )
            }
            c.drawPaint(p)
        }

        c.drawColor(Store.colorOf(ctx, id, def))

        if (photoMode) {
            val top = hi * 0.35f
            val p = Paint().apply {
                shader = LinearGradient(
                    0f, top, 0f, hi.toFloat(), 0x00000000, 0xCC000000.toInt(), Shader.TileMode.CLAMP
                )
            }
            c.drawRect(0f, top, wi.toFloat(), hi.toFloat(), p)
        }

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
