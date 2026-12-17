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
import org.json.JSONObject

object WidgetUpdater {

    /** Восемь слотов папки: сетка 4×2 для горизонтального профиля. */
    private val slots = intArrayOf(
        R.id.i0, R.id.i1, R.id.i2, R.id.i3,
        R.id.i4, R.id.i5, R.id.i6, R.id.i7
    )

    fun render(ctx: Context) {
        renderPhoto(ctx)
        renderFolders(ctx)
        renderLibrary(ctx)
        QrWidget.render(ctx)
    }

    private fun openApp(ctx: Context, id: Int): PendingIntent {
        val open = Intent(ctx, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return PendingIntent.getActivity(
            ctx, id * 20 + 19, open, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun musicAction(ctx: Context, id: Int, action: String): PendingIntent =
        PendingIntent.getBroadcast(
            ctx, id * 31 + action.hashCode(), Intent(ctx, MusicControlReceiver::class.java).setAction(action),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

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
        val systemFolderTheme = SystemThemeColors.theme(ctx, systemThemeFallback(ctx))
        val defaultFolderBg = if (Store.has(ctx, "color_$id")) {
            Store.colorOf(ctx, id, Store.DEF_FOLDER)
        } else {
            systemFolderTheme.bg
        }
        rv.setImageViewBitmap(R.id.bg, background(ctx, id, wdp, hdp, defaultFolderBg, false))

        val pm = ctx.packageManager
        val apps = Store.apps(ctx, id)
        var shown = 0
        for (k in slots.indices) {
            val pkg = apps.getOrNull(k)
            val intent = if (pkg == null) null else pm.getLaunchIntentForPackage(pkg)
            val icon = if (pkg == null) null else try {
                SystemThemeColors.appIconBitmap(ctx, pkg, 96)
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

    fun renderLibrary(ctx: Context, tickOnly: Boolean = false) {
        val mgr = AppWidgetManager.getInstance(ctx)
        val ids = LibraryWidget.allIds(ctx)
        for (id in ids) {
            val pr = Store.preset(ctx, id)
            val type = pr?.type ?: 0
            val variant = pr?.variant ?: 0
            // по таймеру перерисовываем только «живые» типы: батарея, часы, аналоговые
            if (tickOnly && type !in setOf(Library.T_BATTERY, Library.T_CLOCK, Library.T_ANALOG, Library.T_STORAGE, Library.T_MEMORY, Library.T_CONNECTIVITY, Library.T_FOCUS, Library.T_MUSIC, Library.T_INTERNET)) continue
            val folder = type == Library.T_FOLDER || type == Library.T_APPS
            val music = type == Library.T_MUSIC
            val layout = when { folder -> R.layout.lib_folder; music -> R.layout.music_widget; else -> R.layout.lib_widget }
            val rv = RemoteViews(ctx.packageName, layout)
            val (w, h) = sizeDp(ctx, mgr, id)
            val bmp = try {
                LibRender.render(ctx, id, type, variant, w, h)
            } catch (e: Exception) {
                null
            }
            if (bmp != null) {
                rv.setImageViewBitmap(if (music) R.id.music_bg else R.id.lib_bg, bmp)
            }
            if (music) {
                val state = MusicSessions.snapshot(ctx)
                rv.setTextViewText(R.id.music_toggle, if (state.playing) "Ⅱ" else "▶")
                rv.setOnClickPendingIntent(R.id.music_prev, musicAction(ctx, id, MusicSessions.ACTION_PREVIOUS))
                rv.setOnClickPendingIntent(R.id.music_toggle, musicAction(ctx, id, MusicSessions.ACTION_TOGGLE))
                rv.setOnClickPendingIntent(R.id.music_next, musicAction(ctx, id, MusicSessions.ACTION_NEXT))
                rv.setOnClickPendingIntent(R.id.music_root, openApp(ctx, id))
            } else {
                rv.setOnClickPendingIntent(R.id.lib_root, openApp(ctx, id))
            }
            if (type == Library.T_APPS) bindApps(ctx, rv, id, w, h) // legacy widgets
            else if (type == Library.T_FOLDER) bindFolder(ctx, rv, id, variant, w, h)
            mgr.updateAppWidget(id, rv)
        }
    }

    /**
     * Сетка 16×16 уменьшает погрешность зон нажатия.
     * Обе папки используют те же координаты, что и отрисованные иконки.
     */
    private const val FOLDER_HIT_GRID = 16

    private fun hitOwners(rects: List<RectF>, pw: Int, ph: Int, appCount: Int): IntArray {
        val n = FOLDER_HIT_GRID
        val owner = IntArray(n * n) { -1 }
        val cellW = pw.toFloat() / n
        val cellH = ph.toFloat() / n
        val cellArea = cellW * cellH

        for (idx in owner.indices) {
            val row = idx / n
            val col = idx % n
            val left = col * cellW
            val top = row * cellH
            val right = left + cellW
            val bottom = top + cellH
            var bestApp = -1
            var bestCoverage = 0.08f

            for (k in 0 until minOf(rects.size, appCount)) {
                val r = rects[k]
                val overlapW = (minOf(right, r.right) - maxOf(left, r.left)).coerceAtLeast(0f)
                val overlapH = (minOf(bottom, r.bottom) - maxOf(top, r.top)).coerceAtLeast(0f)
                val coverage = overlapW * overlapH / cellArea
                if (coverage > bestCoverage) {
                    bestCoverage = coverage
                    bestApp = k
                }
            }
            owner[idx] = bestApp
        }

        // Гарантируем отдельную точку нажатия в центре каждой иконки.
        for (k in 0 until minOf(rects.size, appCount)) {
            val r = rects[k]
            val col = (r.centerX() / pw * n).toInt().coerceIn(0, n - 1)
            val row = (r.centerY() / ph * n).toInt().coerceIn(0, n - 1)
            val idx = row * n + col
            val current = owner[idx]
            if (current == -1) {
                owner[idx] = k
            } else if (current != k) {
                val other = rects.getOrNull(current)
                if (other == null) {
                    owner[idx] = k
                } else {
                    val cellCenterX = (col + 0.5f) * cellW
                    val cellCenterY = (row + 0.5f) * cellH
                    val dx = r.centerX() - cellCenterX
                    val dy = r.centerY() - cellCenterY
                    val odx = other.centerX() - cellCenterX
                    val ody = other.centerY() - cellCenterY
                    if (dx * dx + dy * dy < odx * odx + ody * ody) owner[idx] = k
                }
            }
        }
        return owner
    }

    private fun bindFolder(ctx: Context, rv: RemoteViews, id: Int, variant: Int, wdp: Int, hdp: Int) {
        val apps = Store.apps(ctx, id)
        if (apps.isEmpty()) return
        val (pw, ph) = LibRender.pixelSize(ctx, wdp, hdp)
        val rects = DrawFolder.displayRects(ctx, id, variant, pw.toFloat(), ph.toFloat())
        bindFolderClicks(ctx, rv, id, apps, rects, pw, ph)
    }

    /** Привязывает рассчитанные зоны к пакетам приложений. */
    private fun bindFolderClicks(
        ctx: Context, rv: RemoteViews, id: Int, apps: List<String>,
        rects: List<RectF>, pw: Int, ph: Int
    ) {
        val owner = hitOwners(rects, pw, ph, apps.size)
        val pm = ctx.packageManager
        val intents = HashMap<Int, PendingIntent?>()
        for (idx in owner.indices) {
            val k = owner[idx]
            if (k < 0) continue
            val pi = intents.getOrPut(k) {
                val launch = pm.getLaunchIntentForPackage(apps[k]) ?: return@getOrPut null
                launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                PendingIntent.getActivity(
                    ctx, (id and 0x7FFF) * 64 + k, launch,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
            } ?: continue
            val cellId = ctx.resources.getIdentifier("g$idx", "id", ctx.packageName)
            if (cellId != 0) rv.setOnClickPendingIntent(cellId, pi)
        }
    }

    private fun bindApps(ctx: Context, rv: RemoteViews, id: Int, wdp: Int, hdp: Int) {
        val apps = Store.apps(ctx, id)
        if (apps.isEmpty()) return
        val (pw, ph) = LibRender.pixelSize(ctx, wdp, hdp)
        val rects = DrawExtra.appRects(pw.toFloat(), ph.toFloat())
        bindFolderClicks(ctx, rv, id, apps, rects, pw, ph)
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
            val photoTheme = SystemThemeColors.theme(ctx, systemThemeFallback(ctx))
            val p = Paint().apply {
                shader = LinearGradient(
                    0f, 0f, wi.toFloat(), hi.toFloat(),
                    mixColor(photoTheme.bg, photoTheme.accent, 0.62f),
                    mixColor(photoTheme.bg, photoTheme.accent, 0.86f),
                    Shader.TileMode.CLAMP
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

    private fun systemThemeFallback(ctx: Context): Theme {
        val night = (ctx.resources.configuration.uiMode and
            Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES
        return if (night) {
            Theme(0xFF171923.toInt(), 0xFFF9FAFB.toInt(), 0xFF9CA3AF.toInt())
        } else {
            Theme(0xFFF8FAFC.toInt(), 0xFF111827.toInt(), 0xFF64748B.toInt())
        }
    }

    private fun mixColor(from: Int, to: Int, amount: Float): Int {
        val a = amount.coerceIn(0f, 1f)
        val b = 1f - a
        return android.graphics.Color.rgb(
            (android.graphics.Color.red(from) * b + android.graphics.Color.red(to) * a).toInt(),
            (android.graphics.Color.green(from) * b + android.graphics.Color.green(to) * a).toInt(),
            (android.graphics.Color.blue(from) * b + android.graphics.Color.blue(to) * a).toInt()
        )
    }

    // ---------------- Погода ----------------

    /** Возвращает true, если погоду удалось обновить. Вызывать не из главного потока. */
    @Synchronized
    fun fetchWeather(ctx: Context, force: Boolean = false): Boolean {
        if (!force && !Store.weatherUpdateDue(ctx)) return false
        // округляем до сотых (около километра): точный адрес серверам погоды знать незачем
        val lat = Math.round((Store.lat(ctx) ?: return false) * 100.0) / 100.0
        val lon = Math.round((Store.lon(ctx) ?: return false) * 100.0) / 100.0

        val j = JSONObject(
            Net.get(
                "https://api.open-meteo.com/v1/forecast?latitude=$lat&longitude=$lon" +
                    "&current=temperature_2m,apparent_temperature,relative_humidity_2m,weather_code,wind_speed_10m" +
                    "&daily=temperature_2m_max,temperature_2m_min" +
                    "&hourly=temperature_2m,weather_code&forecast_days=2&timezone=auto&wind_speed_unit=ms"
            )
        )
        val w = j.getJSONObject("current")
        val t = Math.round(w.getDouble("temperature_2m")).toInt()
        val code = w.getInt("weather_code")
        val temp = if (t > 0) "+$t°" else "$t°"
        val desc = describe(code)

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

        try {
            val daily = j.getJSONObject("daily")
            val hi = Math.round(daily.getJSONArray("temperature_2m_max").getDouble(0)).toInt()
            val lo = Math.round(daily.getJSONArray("temperature_2m_min").getDouble(0)).toInt()
            val hourly = j.getJSONObject("hourly")
            val times = hourly.getJSONArray("time")
            val temps = hourly.getJSONArray("temperature_2m")
            val codes = hourly.getJSONArray("weather_code")
            val prefix = w.getString("time").substring(0, 13)
            var idx = 0
            for (i in 0 until times.length()) {
                if (times.getString(i).startsWith(prefix)) { idx = i; break }
            }
            val ht = mutableListOf<Int>()
            val hc = mutableListOf<Int>()
            var k = idx + 1
            while (k < times.length() && ht.size < 5) {
                ht.add(Math.round(temps.getDouble(k)).toInt())
                hc.add(codes.getInt(k))
                k++
            }
            Store.setNum(ctx, "wt", t)
            Store.setNum(ctx, "wc", code)
            Store.setStr(ctx, "wd", desc)
            Store.setStr(ctx, "wcity", city)
            Store.setNum(ctx, "whi", hi)
            Store.setNum(ctx, "wlo", lo)
            Store.setNum(ctx, "whum", Math.round(w.getDouble("relative_humidity_2m")).toInt())
            Store.setNum(ctx, "wwind", Math.round(w.getDouble("wind_speed_10m")).toInt())
            Store.setNum(ctx, "wfeels", Math.round(w.getDouble("apparent_temperature")).toInt())
            Store.setStr(ctx, "wht", ht.joinToString(","))
            Store.setStr(ctx, "whc", hc.joinToString(","))
        } catch (_: Exception) {
        }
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
