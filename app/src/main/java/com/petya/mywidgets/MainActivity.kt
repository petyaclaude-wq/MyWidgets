package com.petya.mywidgets

import android.Manifest
import android.app.Activity
import android.app.AlertDialog
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.Matrix
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.media.ExifInterface
import android.net.Uri
import android.os.Bundle
import android.os.Looper
import android.provider.Settings
import android.text.Editable
import android.text.TextWatcher
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.SeekBar
import android.widget.TextView
import android.widget.Toast
import androidx.core.content.FileProvider
import org.json.JSONObject
import java.io.File
import kotlin.math.max

@Suppress("DEPRECATION", "MissingPermission")
class MainActivity : Activity() {

    private lateinit var statusView: TextView
    private lateinit var listBox: LinearLayout
    private var pendingBgId = 0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(40), dp(20), dp(20))
        }
        root.addView(TextView(this).apply { text = "My Widgets"; textSize = 28f })
        statusView = TextView(this).apply {
            textSize = 15f
            setPadding(0, dp(12), 0, dp(16))
        }
        root.addView(statusView)

        root.addView(btn("Цвет всех виджетов сразу") { allColorDialog() })
        root.addView(btn("Определить город и погоду") { requestLocation() })
        root.addView(btn("Обновить приложение") { checkUpdate() })

        root.addView(TextView(this).apply {
            text = "Мои виджеты"
            textSize = 20f
            setPadding(0, dp(24), 0, dp(4))
        })
        listBox = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        root.addView(listBox)

        root.addView(TextView(this).apply {
            text = "Как добавить виджет: долгий тап по пустому месту рабочего стола → " +
                "Виджеты → My Widgets. Потом вернись сюда и настрой."
            textSize = 13f
            setPadding(0, dp(16), 0, 0)
        })

        setContentView(ScrollView(this).apply { addView(root) })
    }

    override fun onResume() {
        super.onResume()
        refreshStatus()
        rebuildList()
    }

    // ---------- UI helpers ----------

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    private fun btn(t: String, a: () -> Unit) = Button(this).apply {
        text = t
        isAllCaps = false
        setOnClickListener { a() }
    }

    private fun say(msg: String) = runOnUiThread { statusView.text = msg }

    private fun toast(msg: String) = Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()

    private fun refreshStatus() {
        val cur = packageManager.getPackageInfo(packageName, 0).versionCode
        val w = Store.weatherLine(this).ifEmpty { "ещё нет" }
        say("Сборка: $cur\nПогода: $w")
    }

    private fun widgetIds(cls: Class<*>): IntArray =
        AppWidgetManager.getInstance(this).getAppWidgetIds(ComponentName(this, cls))

    private fun defFor(id: Int): Int =
        if (widgetIds(MyWidget::class.java).contains(id)) Store.DEF_PHOTO else Store.DEF_FOLDER

    // ---------- Список виджетов ----------

    private fun rebuildList() {
        listBox.removeAllViews()
        val folders = widgetIds(FolderWidget::class.java)
        val photos = widgetIds(MyWidget::class.java)
        if (folders.isEmpty() && photos.isEmpty()) {
            listBox.addView(TextView(this).apply {
                text = "Виджетов на рабочем столе пока нет."
                textSize = 14f
            })
            return
        }
        for (id in folders) {
            listBox.addView(
                row(
                    "Папка #$id",
                    listOf<Pair<String, () -> Unit>>(
                        "Цвет" to { colorDialog(id) },
                        "Фото" to { bgDialog(id) },
                        "Приложения" to { appsDialog(id) }
                    )
                )
            )
        }
        for (id in photos) {
            listBox.addView(
                row(
                    "Фото и часы #$id",
                    listOf<Pair<String, () -> Unit>>(
                        "Цвет" to { colorDialog(id) },
                        "Фото" to { bgDialog(id) }
                    )
                )
            )
        }
    }

    private fun row(title: String, acts: List<Pair<String, () -> Unit>>): LinearLayout {
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(0, dp(10), 0, dp(4))
        }
        box.addView(TextView(this).apply { text = title; textSize = 16f })
        val line = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        for ((t, a) in acts) {
            line.addView(
                btn(t, a).apply { textSize = 12f },
                LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            )
        }
        box.addView(line)
        return box
    }

    // ---------- Цвет виджета ----------

    private fun colorDialog(id: Int) {
        val def = defFor(id)
        showColorDialog("Цвет виджета", Store.colorOf(this, id, def)) { c ->
            Store.setColor(this, id, c)
            WidgetUpdater.render(this)
        }
    }

    private fun allColorDialog() {
        showColorDialog("Цвет всех виджетов", Store.DEF_FOLDER) { c ->
            for (id in widgetIds(FolderWidget::class.java)) Store.setColor(this, id, c)
            for (id in widgetIds(MyWidget::class.java)) Store.setColor(this, id, c)
            WidgetUpdater.render(this)
        }
    }

    private fun showColorDialog(title: String, initial: Int, onPick: (Int) -> Unit) {
        var rgb = initial and 0xFFFFFF
        var alpha = Color.alpha(initial).let { if (it == 0) 128 else it }
        alpha = Math.round(Math.round(alpha * 20f / 255f) * 255f / 20f)

        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(10), dp(20), dp(4))
        }

        val preview = View(this)
        fun repaint() {
            preview.setBackgroundColor(Color.argb(alpha, Color.red(rgb), Color.green(rgb), Color.blue(rgb)))
        }
        repaint()
        box.addView(preview, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(40)))

        val hex = EditText(this).apply {
            setSingleLine()
            hint = "#RRGGBB"
            setText(String.format("#%06X", rgb))
        }
        var updating = false

        val picker = ColorPickerView(this)
        picker.onPick = { c ->
            rgb = c and 0xFFFFFF
            repaint()
            updating = true
            hex.setText(String.format("#%06X", rgb))
            updating = false
        }
        box.addView(
            picker,
            LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(220)).apply {
                topMargin = dp(10)
            }
        )

        hex.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
            override fun onTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
            override fun afterTextChanged(s: Editable?) {
                if (updating) return
                val t = s.toString().trim().removePrefix("#")
                if (t.length == 6) {
                    try {
                        rgb = t.toInt(16)
                        repaint()
                    } catch (_: Exception) {
                    }
                }
            }
        })
        box.addView(hex)

        val label = TextView(this).apply {
            setPadding(0, dp(10), 0, 0)
            text = "Непрозрачность: ${Math.round(alpha * 20f / 255f) * 5}%"
        }
        val seek = SeekBar(this).apply {
            max = 20
            progress = Math.round(alpha * 20f / 255f)
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(s: SeekBar?, p: Int, fromUser: Boolean) {
                    alpha = Math.round(p * 255f / 20f)
                    label.text = "Непрозрачность: ${p * 5}%"
                    repaint()
                }

                override fun onStartTrackingTouch(s: SeekBar?) {}
                override fun onStopTrackingTouch(s: SeekBar?) {}
            })
        }
        box.addView(label)
        box.addView(seek)

        AlertDialog.Builder(this)
            .setTitle(title)
            .setView(ScrollView(this).apply { addView(box) })
            .setPositiveButton("Готово") { _, _ ->
                onPick(Color.argb(alpha, Color.red(rgb), Color.green(rgb), Color.blue(rgb)))
            }
            .setNegativeButton("Отмена", null)
            .show()
    }

    // ---------- Фото виджета ----------

    private fun bgDialog(id: Int) {
        AlertDialog.Builder(this)
            .setTitle("Фото виджета")
            .setItems(arrayOf("Выбрать фото", "Убрать фото")) { _, which ->
                if (which == 0) {
                    pendingBgId = id
                    val i = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
                        type = "image/*"
                        addCategory(Intent.CATEGORY_OPENABLE)
                    }
                    startActivityForResult(i, 3)
                } else {
                    Store.bgFile(this, id).delete()
                    Store.setColor(this, id, defFor(id))
                    WidgetUpdater.render(this)
                }
            }
            .show()
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode != 3 || resultCode != RESULT_OK || data == null) return
        val u = data.data ?: return
        val id = pendingBgId
        Thread {
            try {
                val bmp = loadScaled(u, 600)
                if (bmp != null) {
                    Store.bgFile(this, id).outputStream().use {
                        bmp.compress(Bitmap.CompressFormat.JPEG, 90, it)
                    }
                    // фото без подкраски; цвет можно добавить сверху кнопкой «Цвет»
                    Store.setColor(this, id, Store.colorOf(this, id, defFor(id)) and 0x00FFFFFF)
                    WidgetUpdater.render(this)
                }
            } catch (_: Exception) {
            }
        }.start()
    }

    private fun loadScaled(u: Uri, maxSide: Int): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        contentResolver.openInputStream(u)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        var s = 1
        while (max(bounds.outWidth, bounds.outHeight) / s > maxSide * 2) s *= 2
        val opts = BitmapFactory.Options().apply {
            inSampleSize = s
            inPreferredConfig = Bitmap.Config.RGB_565
        }
        var bmp = contentResolver.openInputStream(u)?.use { BitmapFactory.decodeStream(it, null, opts) }
            ?: return null

        val orient = try {
            contentResolver.openInputStream(u)?.use {
                ExifInterface(it).getAttributeInt(ExifInterface.TAG_ORIENTATION, 1)
            } ?: 1
        } catch (_: Exception) {
            1
        }
        val deg = when (orient) { 6 -> 90f; 3 -> 180f; 8 -> 270f; else -> 0f }
        val k = maxSide.toFloat() / max(bmp.width, bmp.height)
        val m = Matrix()
        if (k < 1f) m.postScale(k, k)
        if (deg != 0f) m.postRotate(deg)
        if (!m.isIdentity) bmp = Bitmap.createBitmap(bmp, 0, 0, bmp.width, bmp.height, m, true)
        return bmp
    }

    // ---------- Приложения в папке ----------

    private fun appLabel(pkg: String): String = try {
        packageManager.getApplicationLabel(packageManager.getApplicationInfo(pkg, 0)).toString()
    } catch (_: Exception) {
        pkg
    }

    private fun appsDialog(id: Int) {
        val sel = Store.apps(this, id).toMutableList()
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(12), dp(8), dp(12), dp(8))
        }

        fun save() = Store.setApps(this, id, sel)

        fun small(t: String, on: Boolean, a: () -> Unit) = Button(this).apply {
            text = t
            isEnabled = on
            minWidth = 0
            minimumWidth = 0
            setPadding(0, 0, 0, 0)
            setOnClickListener { a() }
        }

        fun redraw() {
            box.removeAllViews()
            box.addView(TextView(this).apply {
                text = "Занято ${sel.size} из 11. Места 1 и 2 большие."
                textSize = 13f
                setPadding(0, 0, 0, dp(8))
            })
            for (i in sel.indices) {
                val pkg = sel[i]
                val line = LinearLayout(this).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = Gravity.CENTER_VERTICAL
                    setPadding(0, dp(4), 0, dp(4))
                }
                line.addView(
                    TextView(this).apply { text = "${i + 1}"; textSize = 16f; gravity = Gravity.CENTER },
                    LinearLayout.LayoutParams(dp(24), LinearLayout.LayoutParams.WRAP_CONTENT)
                )
                val icon = ImageView(this)
                try {
                    icon.setImageDrawable(packageManager.getApplicationIcon(pkg))
                } catch (_: Exception) {
                }
                line.addView(icon, LinearLayout.LayoutParams(dp(36), dp(36)).apply {
                    setMargins(dp(6), 0, dp(8), 0)
                })
                line.addView(
                    TextView(this).apply {
                        text = appLabel(pkg) + if (i < 2) " · большое" else ""
                        textSize = 14f
                        maxLines = 2
                    },
                    LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
                )
                line.addView(small("▲", i > 0) {
                    java.util.Collections.swap(sel, i, i - 1); save(); redraw()
                }, LinearLayout.LayoutParams(dp(40), dp(40)))
                line.addView(small("▼", i < sel.size - 1) {
                    java.util.Collections.swap(sel, i, i + 1); save(); redraw()
                }, LinearLayout.LayoutParams(dp(40), dp(40)))
                line.addView(small("✕", true) {
                    sel.removeAt(i); save(); redraw()
                }, LinearLayout.LayoutParams(dp(40), dp(40)))
                box.addView(line)
            }
            if (sel.size < 11) {
                box.addView(btn("+ Добавить приложения") { pickApps(sel) { save(); redraw() } })
            } else {
                box.addView(TextView(this).apply {
                    text = "Папка заполнена. Убери приложение крестиком, чтобы добавить другое."
                    textSize = 13f
                    setPadding(0, dp(8), 0, 0)
                })
            }
        }

        redraw()
        AlertDialog.Builder(this)
            .setTitle("Приложения в папке")
            .setView(ScrollView(this).apply { addView(box) })
            .setPositiveButton("Готово", null)
            .setOnDismissListener { WidgetUpdater.render(this) }
            .show()
    }

    private fun pickApps(sel: MutableList<String>, onDone: () -> Unit) {
        val pm = packageManager
        val room = 11 - sel.size
        val list = pm.queryIntentActivities(
            Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER), 0
        )
            .map { it.activityInfo.packageName to it.loadLabel(pm).toString() }
            .filter { it.first != packageName && it.first !in sel }
            .distinctBy { it.first }
            .sortedBy { it.second.lowercase() }

        val labels = list.map { it.second }.toTypedArray()
        val picked = mutableListOf<String>()

        AlertDialog.Builder(this)
            .setTitle("Можно добавить ещё $room")
            .setMultiChoiceItems(labels, BooleanArray(list.size)) { dlg, which, isChecked ->
                val pkg = list[which].first
                if (isChecked) {
                    if (picked.size >= room) {
                        (dlg as AlertDialog).listView.setItemChecked(which, false)
                        toast("Мест больше нет")
                    } else {
                        picked.add(pkg)
                    }
                } else {
                    picked.remove(pkg)
                }
            }
            .setPositiveButton("Добавить") { _, _ ->
                sel.addAll(picked)
                onDone()
            }
            .setNegativeButton("Отмена", null)
            .show()
    }

    // ---------- Геолокация и погода ----------

    private fun requestLocation() {
        if (checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(Manifest.permission.ACCESS_COARSE_LOCATION), 2)
        } else {
            getLocation()
        }
    }

    override fun onRequestPermissionsResult(code: Int, perms: Array<out String>, res: IntArray) {
        super.onRequestPermissionsResult(code, perms, res)
        if (code == 2 && res.isNotEmpty() && res[0] == PackageManager.PERMISSION_GRANTED) getLocation()
        else say("Без разрешения на геолокацию город не определить")
    }

    private fun getLocation() {
        say("Определяю местоположение…")
        val lm = getSystemService(LOCATION_SERVICE) as LocationManager
        var best: Location? = null
        for (p in listOf(
            LocationManager.NETWORK_PROVIDER,
            LocationManager.PASSIVE_PROVIDER,
            LocationManager.GPS_PROVIDER
        )) {
            try {
                val l = lm.getLastKnownLocation(p)
                if (l != null && (best == null || l.time > best!!.time)) best = l
            } catch (_: Exception) {
            }
        }
        if (best != null) {
            onLocation(best!!)
            return
        }
        try {
            lm.requestSingleUpdate(LocationManager.NETWORK_PROVIDER, object : LocationListener {
                override fun onLocationChanged(l: Location) = onLocation(l)
                override fun onStatusChanged(p: String?, s: Int, e: Bundle?) {}
                override fun onProviderEnabled(p: String) {}
                override fun onProviderDisabled(p: String) {}
            }, Looper.getMainLooper())
        } catch (e: Exception) {
            say("Не получилось. Включи геолокацию в шторке телефона и попробуй снова")
        }
    }

    private fun onLocation(l: Location) {
        Store.saveLoc(this, l.latitude, l.longitude)
        say("Обновляю погоду…")
        Thread {
            try {
                WidgetUpdater.fetchWeather(this)
            } catch (e: Exception) {
                say("Погода не загрузилась: ${e.message}")
                return@Thread
            }
            WidgetUpdater.render(this)
            runOnUiThread { refreshStatus() }
        }.start()
    }

    // ---------- Обновление приложения ----------

    private fun checkUpdate() {
        say("Проверяю обновление…")
        Thread {
            try {
                val j = JSONObject(
                    Net.get("https://api.github.com/repos/petyaclaude-wq/MyWidgets/releases/latest")
                )
                val remote = j.getString("tag_name").removePrefix("build-").toInt()
                val cur = packageManager.getPackageInfo(packageName, 0).versionCode
                if (remote <= cur) {
                    say("Стоит последняя версия (сборка $cur)")
                    return@Thread
                }
                val url = j.getJSONArray("assets").getJSONObject(0).getString("browser_download_url")
                say("Качаю сборку $remote…")
                val dir = File(cacheDir, "updates").apply { mkdirs() }
                val f = File(dir, "update.apk")
                Net.download(url, f)
                runOnUiThread { install(f) }
            } catch (e: Exception) {
                say("Не получилось: ${e.message}")
            }
        }.start()
    }

    private fun install(f: File) {
        if (!packageManager.canRequestPackageInstalls()) {
            say("Разреши установку из этого приложения и нажми «Обновить приложение» ещё раз")
            startActivity(
                Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:$packageName"))
            )
            return
        }
        val uri = FileProvider.getUriForFile(this, "$packageName.fileprovider", f)
        startActivity(
            Intent(Intent.ACTION_VIEW)
                .setDataAndType(uri, "application/vnd.android.package-archive")
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        )
    }
}
