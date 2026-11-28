package com.petya.mywidgets

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.media.ExifInterface
import android.net.Uri
import android.os.Bundle
import android.os.Looper
import android.provider.Settings
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.core.content.FileProvider
import org.json.JSONObject
import java.io.File
import kotlin.math.max

@Suppress("DEPRECATION", "MissingPermission")
class MainActivity : Activity() {

    private lateinit var statusView: TextView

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

        root.addView(btn("Выбрать фото для виджета") { pickPhotos() })
        root.addView(btn("Определить город и погоду") { requestLocation() })
        root.addView(btn("Обновить виджеты") { refreshWidgets() })
        root.addView(btn("Обновить приложение") { checkUpdate() })
        root.addView(TextView(this).apply {
            text = "Как добавить виджет: долгий тап по пустому месту рабочего стола → " +
                "Виджеты → My Widgets. Тап по виджету меняет фото."
            textSize = 13f
            setPadding(0, dp(16), 0, 0)
        })

        setContentView(ScrollView(this).apply { addView(root) })
        refreshStatus()
    }

    // ---------- UI helpers ----------

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    private fun btn(t: String, a: () -> Unit) = Button(this).apply {
        text = t
        isAllCaps = false
        setOnClickListener { a() }
    }

    private fun say(msg: String) = runOnUiThread { statusView.text = msg }

    private fun refreshStatus() {
        val cur = packageManager.getPackageInfo(packageName, 0).versionCode
        val w = Store.weatherLine(this).ifEmpty { "ещё нет" }
        say("Сборка: $cur\nФото: ${Store.photos(this).size}\nПогода: $w")
    }

    // ---------- Фото ----------

    private fun pickPhotos() {
        val i = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            type = "image/*"
            addCategory(Intent.CATEGORY_OPENABLE)
            putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true)
        }
        startActivityForResult(i, 1)
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode != 1 || resultCode != RESULT_OK || data == null) return
        val uris = mutableListOf<Uri>()
        val clip = data.clipData
        if (clip != null) for (k in 0 until clip.itemCount) uris.add(clip.getItemAt(k).uri)
        else data.data?.let { uris.add(it) }
        importPhotos(uris)
    }

    private fun importPhotos(uris: List<Uri>) {
        say("Загружаю фото…")
        Thread {
            val dir = Store.photosDir(this)
            dir.listFiles()?.forEach { it.delete() }
            var n = 0
            for (u in uris) {
                try {
                    val bmp = loadScaled(u) ?: continue
                    File(dir, "p%03d.jpg".format(n)).outputStream().use {
                        bmp.compress(Bitmap.CompressFormat.JPEG, 88, it)
                    }
                    n++
                } catch (_: Exception) {
                }
            }
            Store.resetIndex(this)
            WidgetUpdater.render(this)
            runOnUiThread { refreshStatus() }
        }.start()
    }

    private fun loadScaled(u: Uri): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        contentResolver.openInputStream(u)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        var s = 1
        while (max(bounds.outWidth, bounds.outHeight) / s > 1100) s *= 2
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
        val k = 560f / max(bmp.width, bmp.height)
        val m = Matrix()
        if (k < 1f) m.postScale(k, k)
        if (deg != 0f) m.postRotate(deg)
        if (!m.isIdentity) bmp = Bitmap.createBitmap(bmp, 0, 0, bmp.width, bmp.height, m, true)
        return bmp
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
        refreshWidgets()
    }

    private fun refreshWidgets() {
        say("Обновляю погоду…")
        Thread {
            try {
                if (!WidgetUpdater.fetchWeather(this)) {
                    say("Сначала нажми «Определить город и погоду»")
                    return@Thread
                }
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
